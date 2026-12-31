package com.github.damontecres.wholphin.services.personal.together

import androidx.media3.common.Player
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.jellyfin.sdk.model.api.SendCommandType
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.util.UUID

/** Invented data only: no server */
@OptIn(ExperimentalCoroutinesApi::class)
class GroupSyncTest {
    private val start = Instant.parse("2026-01-01T20:00:00Z")
    private val item = UUID.randomUUID()
    private val entry = UUID.randomUUID()
    private val queue = GroupQueue(listOf(item), listOf(entry), 0, 0)

    private class FakeServer : GroupServer {
        val asked = mutableListOf<String>()

        override suspend fun unpause() {
            asked += "unpause"
        }

        override suspend fun pause() {
            asked += "pause"
        }

        override suspend fun seek(positionMs: Long) {
            asked += "seek $positionMs"
        }

        override suspend fun buffering(
            playlistItemId: UUID,
            positionTicks: Long,
            playing: Boolean,
            serverNow: Instant,
        ) {
            asked += "buffering"
        }

        override suspend fun ready(
            playlistItemId: UUID,
            positionTicks: Long,
            playing: Boolean,
            serverNow: Instant,
        ) {
            asked += "ready"
        }

        override suspend fun nextItem(playlistItemId: UUID) {
            asked += "next"
        }

        override suspend fun previousItem(playlistItemId: UUID) {
            asked += "previous"
        }

        override suspend fun selectItem(playlistItemId: UUID) {
            asked += "select"
        }

        override suspend fun newQueue(
            itemIds: List<UUID>,
            positionMs: Long,
        ) {
            asked += "newQueue"
        }

        override suspend fun ignoreWait(ignore: Boolean) {
            asked += "ignoreWait $ignore"
        }
    }

    private var position = 0L
    private var playing = false
    private val player =
        mockk<Player>(relaxed = true) {
            every { currentPosition } answers { position }
            every { isPlaying } answers { playing }
            every { playbackState } returns Player.STATE_READY
            every { play() } answers { playing = true }
            every { pause() } answers { playing = false }
            every { seekTo(any<Long>()) } answers { position = firstArg() }
        }
    private val host =
        object : GroupHost {
            override val groupPlayer get() = player
            override val loadedItemId get() = item
            override val canChangeSpeed get() = true

            override fun openGroupItem(queue: GroupQueue) = true

            override fun onGroupQueue(queue: GroupQueue) {}
        }
    private val server = FakeServer()

    private fun TestScope.sync() =
        GroupSync(server, ServerClock(), backgroundScope, now = { start.plusMillis(testScheduler.currentTime) }).also {
            it.host = host
            it.onQueue(queue, true)
            advanceTimeBy(1_000)
            server.asked.clear()
        }

    private fun command(
        type: SendCommandType,
        positionMs: Long,
        whenAt: Instant = start,
        playlistItem: UUID = entry,
    ) = GroupCommand(type, playlistItem, positionMs, whenAt)

    @Test
    fun aNewItemSaysWhenItIsReady() =
        runTest {
            val sync = GroupSync(server, ServerClock(), backgroundScope, now = { start })
            sync.host = host
            sync.onQueue(queue, true)
            advanceTimeBy(1_000)
            assertEquals(listOf("buffering", "ready"), server.asked)
        }

    @Test
    fun theVideoStartsWhenTheServerSays() =
        runTest {
            val sync = sync()
            sync.onCommand(command(SendCommandType.UNPAUSE, 0, start.plusMillis(3_000)))
            advanceTimeBy(1_000)
            assertEquals(false, playing)
            advanceTimeBy(1_100)
            assertEquals(true, playing)
        }

    @Test
    fun anOrderForAnotherItemIsIgnored() =
        runTest {
            val sync = sync()
            sync.onCommand(command(SendCommandType.UNPAUSE, 0, playlistItem = UUID.randomUUID()))
            advanceTimeBy(2_000)
            assertEquals(false, playing)
        }

    @Test
    fun pauseStopsAtOnceAndAsksTheOthers() =
        runTest {
            val sync = sync()
            playing = true
            sync.pause()
            assertEquals(false, playing)
            runCurrent()
            assertEquals(listOf("pause"), server.asked)
        }

    @Test
    fun severalPressesAreOneSeek() =
        runTest {
            val sync = sync()
            sync.seek(10_000)
            sync.seek(20_000)
            sync.seek(30_000)
            advanceTimeBy(1_000)
            assertEquals(listOf("seek 30000"), server.asked)
        }

    @Test
    fun nothingMovesThisTvWhileItChooses() =
        runTest {
            val sync = sync()
            sync.hold()
            sync.onCommand(command(SendCommandType.UNPAUSE, 90_000))
            advanceTimeBy(2_000)
            assertEquals(false, playing)
            sync.release()
            runCurrent()
            assertEquals(true, playing)
        }

    @Test
    fun aLostConnectionNeverLeavesTheVideoStopped() =
        runTest {
            val sync = sync()
            sync.onCommand(command(SendCommandType.UNPAUSE, 0))
            runCurrent()
            playing = false
            sync.free(waiting = false)
            assertEquals(true, playing)
        }

    @Test
    fun aPausedGroupStaysPausedWhenTheConnectionGoes() =
        runTest {
            val sync = sync()
            sync.free(waiting = false)
            verify(exactly = 0) { player.play() }
        }

    @Test
    fun theOthersDoNotWaitForAReload() =
        runTest {
            val sync = sync()
            sync.reload()
            runCurrent()
            sync.reloaded()
            advanceTimeBy(1_000)
            assertEquals(listOf("ignoreWait true", "ignoreWait false"), server.asked)
        }

    @Test
    fun theLastOfTheQueueIsReplacedByWhatFollows() =
        runTest {
            val sync = sync()
            sync.next(listOf(UUID.randomUUID()))
            runCurrent()
            assertEquals(listOf("newQueue"), server.asked)
        }

    /** Somebody else skips to [to] while this TV is held: the server does not wait for it & plays on */
    private fun TestScope.skippedWhileHeld(to: Long): GroupSync {
        val sync = sync()
        sync.onCommand(command(SendCommandType.UNPAUSE, 0))
        runCurrent()
        sync.hold()
        runCurrent()
        assertEquals(listOf("ignoreWait true"), server.asked)
        sync.onCommand(command(SendCommandType.SEEK, to))
        sync.onCommand(command(SendCommandType.UNPAUSE, to, start.plusMillis(testScheduler.currentTime)))
        advanceTimeBy(2_000)
        assertEquals(false, playing)
        server.asked.clear()
        return sync
    }

    @Test
    fun cancellingCountsAgainAndGoesWhereTheGroupIs() =
        runTest {
            val sync = skippedWhileHeld(600_000)
            sync.release()
            runCurrent()
            assertEquals(listOf("ignoreWait false"), server.asked)
            assertEquals(true, playing)
            assert(position >= 600_000)
        }

    @Test
    fun confirmingCountsAgainBeforeItAsksTheSkip() =
        runTest {
            val sync = skippedWhileHeld(600_000)
            // What confirming a scrub does
            sync.seek(100_000)
            sync.play()
            advanceTimeBy(1_000)
            assertEquals(listOf("ignoreWait false", "unpause", "seek 100000"), server.asked)
        }

    @Test
    fun aVideoLoadedAgainWhileHeldIsNotCountedUntilItIsThere() =
        runTest {
            val sync = skippedWhileHeld(600_000)
            sync.reload()
            sync.release()
            runCurrent()
            assertEquals(emptyList<String>(), server.asked)
            sync.reloaded()
            advanceTimeBy(1_000)
            assertEquals("ignoreWait false", server.asked.first())
            assertEquals(true, playing)
        }

    @Test
    fun anotherItemEndsTheHold() =
        runTest {
            val sync = skippedWhileHeld(600_000)
            sync.onQueue(queue, true)
            runCurrent()
            assertEquals("ignoreWait false", server.asked.first())
        }

    @Test
    fun joiningAgainAfterTheConnectionWasLostSaysToWaitForThisTvAgain() =
        runTest {
            val sync = skippedWhileHeld(600_000)
            sync.free(waiting = false)
            sync.rejoined()
            runCurrent()
            assertEquals(listOf("ignoreWait false"), server.asked)
        }

    @Test
    fun leavingSaysNothingMore() =
        runTest {
            val sync = skippedWhileHeld(600_000)
            sync.reset()
            sync.rejoined()
            runCurrent()
            assertEquals(emptyList<String>(), server.asked)
        }
}
