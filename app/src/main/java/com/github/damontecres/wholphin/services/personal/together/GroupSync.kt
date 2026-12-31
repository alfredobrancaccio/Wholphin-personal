package com.github.damontecres.wholphin.services.personal.together

/*
 * Wholphin-Personal: keeps the player in step with the group.
 *
 * Adapted from Tally (https://github.com/Scdouglas1999/Tally) by Scdouglas1999, GPL-2.0,
 * "together/TogetherPlayerSync.kt". Unlike it, the player is never listened to for the user's commands:
 * they come in through [PlayerCommands], so a pause of the system is never sent to the group
 */

import androidx.media3.common.Player
import com.github.damontecres.wholphin.ui.playback.personal.ResumeStep
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.jellyfin.sdk.model.api.SendCommandType
import timber.log.Timber
import java.time.Duration
import java.time.Instant
import java.util.UUID
import kotlin.math.abs

/** The player page, as the group sees it */
interface GroupHost {
    val groupPlayer: Player?

    /** The item the player has been given */
    val loadedItemId: UUID?

    val canChangeSpeed: Boolean

    /** The group plays something else: false to stay where this TV is & leave the group */
    fun openGroupItem(queue: GroupQueue): Boolean

    /** The group's queue changed, not what plays */
    fun onGroupQueue(queue: GroupQueue)
}

class GroupSync(
    private val server: GroupServer,
    private val clock: ServerClock,
    private val scope: CoroutineScope,
    private val now: () -> Instant = Instant::now,
    private val onSeek: (positionMs: Long, forward: Boolean) -> Unit = { _, _ -> },
    private val onFailure: () -> Unit = {},
) {
    var host: GroupHost? = null

    var queue: GroupQueue? = null
        private set

    private val playlistItemId: UUID? get() = queue?.playlistItemId

    private var lastCommand: GroupCommand? = null

    /** The group is playing, as far as this TV was told */
    private var expectedPlaying = false

    /** Where to start the item being loaded */
    private var pendingStartTicks: Long? = null

    /**
     * The position the server asked for, said back with Ready instead of where the player landed: the
     * server asks again when they differ, & a player which cannot reach it exactly would loop forever
     */
    private var readyAtTicks: Long? = null
    private var held = false
    private var reloading = false
    private var waitingForGroup = false

    /** What the server was last told: the others go on without waiting for this TV */
    private var ignored = false
    private var tellJob: Job? = null

    private var commandJob: Job? = null
    private var readyJob: Job? = null
    private var bufferingJob: Job? = null
    private var driftJob: Job? = null
    private var speedJob: Job? = null
    private var seekJob: Job? = null
    private var reloadJob: Job? = null
    private var jumps = 0
    private var lastJump: Instant = Instant.EPOCH

    private val player: Player? get() = host?.groupPlayer

    private fun serverNow() = clock.serverNow(now())

    fun onQueue(
        queue: GroupQueue,
        changesVideo: Boolean,
    ) {
        this.queue = queue
        val itemId = queue.itemId ?: return
        if (!changesVideo) {
            host?.onGroupQueue(queue)
            return
        }
        stopJobs()
        expectedPlaying = false
        held = false
        tellWaiting()
        lastCommand = null
        pendingStartTicks = queue.startPositionTicks
        val host = host ?: return
        if (host.loadedItemId == itemId) {
            host.onGroupQueue(queue)
            enterItem()
        } else if (!host.openGroupItem(queue)) {
            pendingStartTicks = null
        }
    }

    /** The host has given [itemId] to the player, paused */
    fun onItemLoaded(itemId: UUID) {
        if (itemId == queue?.itemId && pendingStartTicks != null) enterItem()
    }

    private fun enterItem() {
        val ticks = pendingStartTicks ?: return
        if (player == null) return
        pendingStartTicks = null
        goTo(ticks)
    }

    /** Paused at [ticks], then says when it is ready */
    private fun goTo(ticks: Long) {
        val player = player ?: return
        expectedPlaying = false
        player.pause()
        jump(player, ticks / SyncPolicy.TICKS_PER_MS, SETTLE_MS)
        readyAtTicks = ticks
        awaitReady(sayBuffering = true)
    }

    /** A jump the group asked: it is not a rewind of who watches */
    private fun jump(
        player: Player,
        positionMs: Long,
        tolerance: Long,
    ) {
        if (abs(player.currentPosition - positionMs) > tolerance) {
            ResumeStep.run { player.seekTo(positionMs) }
        }
    }

    private fun awaitReady(sayBuffering: Boolean) {
        val id = playlistItemId ?: return
        readyJob?.cancel()
        readyJob =
            scope.launch {
                val player = player ?: return@launch
                if (sayBuffering) {
                    val ticks = readyAtTicks ?: (player.currentPosition * SyncPolicy.TICKS_PER_MS)
                    request { server.buffering(id, ticks, false, serverNow()) }
                }
                // Asked again & again: not every player says when it is ready
                while (isActive) {
                    delay(READY_CHECK_MS)
                    val current = this@GroupSync.player ?: return@launch
                    if (current.playbackState == Player.STATE_READY) break
                }
                val current = this@GroupSync.player ?: return@launch
                val ticks = readyAtTicks ?: (current.currentPosition * SyncPolicy.TICKS_PER_MS)
                readyAtTicks = null
                request { server.ready(id, ticks, expectedPlaying, serverNow()) }
            }
    }

    /** The player started or stopped loading */
    fun onPlayerState(state: Int) {
        if (state != Player.STATE_BUFFERING) return
        if (!expectedPlaying || held || reloading || bufferingJob?.isActive == true) return
        val id = playlistItemId ?: return
        bufferingJob =
            scope.launch {
                // A short stop is not worth stopping everyone
                delay(BUFFERING_WAIT_MS)
                val player = player ?: return@launch
                if (!expectedPlaying || player.playbackState != Player.STATE_BUFFERING) return@launch
                request { server.buffering(id, player.currentPosition * SyncPolicy.TICKS_PER_MS, true, serverNow()) }
                awaitReady(sayBuffering = false)
            }
    }

    fun onCommand(command: GroupCommand) {
        if (command.type != SendCommandType.STOP && command.playlistItemId != playlistItemId) return
        Timber.d("Group command %s at %s ms", command.type, command.positionMs)
        lastCommand = command
        // Not while the user chooses where to go: their choice comes next
        if (held || reloading || seekJob?.isActive == true || pendingStartTicks != null) return
        apply(command)
    }

    private fun apply(command: GroupCommand) {
        commandJob?.cancel()
        when (command.type) {
            SendCommandType.UNPAUSE -> {
                at(command) { unpause(command) }
            }

            SendCommandType.PAUSE -> {
                at(command) { paused(command.positionMs) }
            }

            SendCommandType.SEEK -> {
                stopDrift()
                val player = player ?: return
                val from = player.currentPosition
                if (abs(command.positionMs - from) > NOTICE_SEEK_MS) {
                    onSeek(command.positionMs, command.positionMs > from)
                }
                goTo(command.positionMs * SyncPolicy.TICKS_PER_MS)
            }

            SendCommandType.STOP -> {
                paused(null)
            }
        }
    }

    private fun at(
        command: GroupCommand,
        block: () -> Unit,
    ) {
        commandJob =
            scope.launch {
                val wait = Duration.between(now(), clock.toLocal(command.whenAt)).toMillis()
                if (wait > 0) delay(wait)
                block()
            }
    }

    private fun unpause(command: GroupCommand) {
        val player = player ?: return
        expectedPlaying = true
        stopDrift()
        jumps = 0
        jump(
            player,
            SyncPolicy.expectedPositionMs(command.positionMs, command.whenAt, serverNow()),
            SETTLE_MS,
        )
        player.play()
        startDrift(command)
    }

    private fun paused(positionMs: Long?) {
        expectedPlaying = false
        stopDrift()
        bufferingJob?.cancel()
        val player = player ?: return
        player.pause()
        positionMs?.let { jump(player, it, SETTLE_MS) }
    }

    private fun startDrift(command: GroupCommand) {
        driftJob =
            scope.launch {
                while (isActive && expectedPlaying) {
                    delay(SyncPolicy.CHECK_INTERVAL_MS)
                    val player = player ?: return@launch
                    // Stopped by the system, or loading: it is caught up once it plays
                    if (player.playbackState != Player.STATE_READY || !player.isPlaying) continue
                    if (speedJob?.isActive == true) continue
                    val expected = SyncPolicy.expectedPositionMs(command.positionMs, command.whenAt, serverNow())
                    val correction = SyncPolicy.correction(player.currentPosition, expected, host?.canChangeSpeed == true)
                    when (correction) {
                        SyncPolicy.Correction.None -> {
                            jumps = 0
                        }

                        is SyncPolicy.Correction.Speed -> {
                            player.setPlaybackSpeed(correction.speed)
                            speedJob =
                                scope.launch {
                                    delay(correction.forMs)
                                    this@GroupSync.player?.setPlaybackSpeed(1f)
                                }
                        }

                        is SyncPolicy.Correction.Seek -> {
                            // A player which cannot follow is left alone instead of jumping forever
                            if (jumps < MAX_JUMPS && Duration.between(lastJump, now()).toMillis() >= JUMP_EVERY_MS) {
                                jumps++
                                lastJump = now()
                                Timber.d("Group drift %s ms, jump %s", correction.toMs - player.currentPosition, jumps)
                                ResumeStep.run { player.seekTo(correction.toMs) }
                            }
                        }
                    }
                }
            }
    }

    private fun stopDrift() {
        driftJob?.cancel()
        if (speedJob?.isActive == true) {
            speedJob?.cancel()
            player?.setPlaybackSpeed(1f)
        }
    }

    private fun stopJobs() {
        stopDrift()
        commandJob?.cancel()
        readyJob?.cancel()
        bufferingJob?.cancel()
        seekJob?.cancel()
        reloadJob?.cancel()
        reloading = false
        readyAtTicks = null
    }

    // The user's commands

    fun play() {
        endHold()
        scope.launch {
            told()
            request { server.unpause() }
        }
    }

    fun pause() {
        endHold()
        commandJob?.cancel()
        paused(null)
        scope.launch {
            told()
            request { server.pause() }
        }
    }

    fun seek(positionMs: Long) {
        val player = player ?: return
        endHold()
        commandJob?.cancel()
        stopDrift()
        expectedPlaying = false
        player.seekTo(positionMs)
        player.pause()
        seekJob?.cancel()
        // Several presses are one seek of the group
        seekJob =
            scope.launch {
                delay(SEEK_WAIT_MS)
                told()
                request { server.seek(positionMs) }
            }
    }

    /** While this TV looks elsewhere the others do not wait for it */
    fun hold() {
        held = true
        tellWaiting()
        commandJob?.cancel()
        stopDrift()
        player?.pause()
    }

    /** Counted by the group again, & back to where it is */
    fun release() {
        endHold()
        if (!reloading && seekJob?.isActive != true && pendingStartTicks == null) lastCommand?.let { apply(it) }
    }

    private fun endHold() {
        held = false
        tellWaiting()
    }

    /** Joined again after the connection was lost: the server may still think this TV ignores the wait */
    fun rejoined() {
        if (ignored || held || reloading) tellWaiting(again = true)
    }

    /** Tells the server whether to wait for this TV, one request after the other */
    private fun tellWaiting(again: Boolean = false) {
        val ignore = held || reloading
        if (ignore == ignored && !again) return
        ignored = ignore
        val before = tellJob
        tellJob =
            scope.launch {
                before?.join()
                request { server.ignoreWait(ignore) }
            }
    }

    private suspend fun told() {
        tellJob?.join()
    }

    fun next(localUpcoming: List<UUID>) {
        move(localUpcoming, { it.index < it.itemIds.lastIndex }) { server.nextItem(it) }
    }

    fun previous(localItems: List<UUID>) {
        move(localItems, { it.index > 0 }) { server.previousItem(it) }
    }

    private fun move(
        localItems: List<UUID>,
        hasIt: (GroupQueue) -> Boolean,
        ask: suspend (UUID) -> Unit,
    ) {
        val queue = queue ?: return
        val id = queue.playlistItemId ?: return
        scope.launch {
            request {
                // Naming the item being left: asked by several TVs, it happens once
                if (hasIt(queue)) {
                    ask(id)
                } else if (localItems.isNotEmpty()) {
                    server.newQueue(localItems, 0)
                }
            }
        }
    }

    /** [itemId] chosen in the queue, followed there by [following] */
    fun select(
        itemId: UUID,
        following: List<UUID>,
    ) {
        val queue = queue ?: return
        val playlistItem = queue.playlistItemIds.getOrNull(queue.itemIds.indexOf(itemId))
        scope.launch {
            request {
                if (playlistItem != null) {
                    server.selectItem(playlistItem)
                } else {
                    server.newQueue(listOf(itemId) + following, 0)
                }
            }
        }
    }

    /** The video of this TV is loaded again, for its own tracks or quality: the others do not wait */
    fun reload() {
        if (pendingStartTicks != null || playlistItemId == null) return
        stopJobs()
        reloading = true
        tellWaiting()
        reloadJob =
            scope.launch {
                // In case the end of the reload is never said
                delay(RELOAD_LIMIT_MS)
                reloadEnded()
            }
    }

    /** The new video has been given to the player */
    fun reloaded() {
        if (!reloading) return
        reloadJob?.cancel()
        reloadJob =
            scope.launch {
                do {
                    delay(RELOAD_CHECK_MS)
                } while (player?.playbackState == Player.STATE_BUFFERING)
                reloadEnded()
            }
    }

    private suspend fun reloadEnded() {
        reloading = false
        tellWaiting()
        told()
        if (!held) lastCommand?.let { apply(it) }
    }

    /** The connection is gone: the video never stays stopped waiting for the group */
    fun free(waiting: Boolean) {
        waitingForGroup = waiting || expectedPlaying
        stopJobs()
        expectedPlaying = false
        held = false
        if (waitingForGroup) player?.play()
    }

    /** Out of the group: the player is as it was */
    fun reset() {
        stopJobs()
        expectedPlaying = false
        held = false
        // Out of the group, or in a new one: the server starts from zero
        ignored = false
        pendingStartTicks = null
        lastCommand = null
        queue = null
    }

    private suspend fun request(block: suspend () -> Unit) {
        try {
            block()
        } catch (ex: CancellationException) {
            throw ex
        } catch (ex: Exception) {
            // Only its kind: the message may hold the server's address
            Timber.w("Group request failed: %s", ex.javaClass.simpleName)
            onFailure()
        }
    }

    private companion object {
        const val SETTLE_MS = 500L
        const val NOTICE_SEEK_MS = 2_000L
        const val SEEK_WAIT_MS = 400L
        const val READY_CHECK_MS = 200L
        const val BUFFERING_WAIT_MS = 1_000L
        const val RELOAD_CHECK_MS = 500L
        const val RELOAD_LIMIT_MS = 30_000L
        const val MAX_JUMPS = 4
        const val JUMP_EVERY_MS = 3_000L
    }
}
