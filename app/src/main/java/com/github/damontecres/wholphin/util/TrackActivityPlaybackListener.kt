package com.github.damontecres.wholphin.util

import androidx.annotation.OptIn
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import com.github.damontecres.wholphin.ui.launchIO
import com.github.damontecres.wholphin.ui.playback.CurrentPlayback
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jellyfin.sdk.api.client.ApiClient
import org.jellyfin.sdk.api.client.extensions.libraryApi
import org.jellyfin.sdk.api.client.extensions.sessionApi
import org.jellyfin.sdk.model.api.PlayMethod
import org.jellyfin.sdk.model.api.PlaybackOrder
import org.jellyfin.sdk.model.api.PlaybackProgressInfo
import org.jellyfin.sdk.model.api.PlaybackStartInfo
import org.jellyfin.sdk.model.api.PlaybackStopInfo
import org.jellyfin.sdk.model.api.RepeatMode
import org.jellyfin.sdk.model.extensions.inWholeTicks
import timber.log.Timber
import java.util.Timer
import java.util.TimerTask
import java.util.UUID
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/**
 * Listens to playback and periodically saves playback activity to the server
 */
@OptIn(UnstableApi::class)
class TrackActivityPlaybackListener(
    private val api: ApiClient,
    private val player: Player,
    /** Wholphin-Personal: where the playback was asked to start */
    private val startPositionMs: Long = 0,
    private val getState: () -> PlaybackItemState?,
) : Player.Listener {
    private val coroutineScope = CoroutineScope(WholphinDispatchers.Main)
    private val task: TimerTask =
        object : TimerTask() {
            override fun run() {
                // The player is only read on its thread
                coroutineScope.launch { saveActivity(-1L) }
            }
        }

    private var initialized = false
    private var released = false
    private var seekJob: Job? = null

    /** The last position the player gave, for when it can no longer say */
    private var lastPosition: Long? = null

    /** Where this playback is, if the player cannot say: the last point it gave, else its start */
    val knownPosition: Long? get() = lastPosition ?: startPositionMs.takeIf { it > 0 }

    fun init() {
        if (initialized || released) return
        val state = getState() ?: return
        initialized = true
        PlaybackReports.opened(this, state.itemId)
        val isPaused = !player.isPlaying
        PlaybackReports.report(this, progress = false) {
            Timber.v("reportPlaybackStart for ${state.itemId}")
            api.sessionApi.reportPlaybackStart(
                PlaybackStartInfo(
                    canSeek = true,
                    itemId = state.itemId,
                    mediaSourceId = state.mediaSourceId,
                    isPaused = isPaused,
                    playMethod = state.playMethod,
                    repeatMode = RepeatMode.REPEAT_NONE,
                    playbackOrder = PlaybackOrder.DEFAULT,
                    isMuted = false,
                    audioStreamIndex = state.audioStreamIndex,
                    subtitleStreamIndex = state.subtitleStreamIndex,
                    playSessionId = state.playSessionId,
                    liveStreamId = state.liveStreamId,
                ),
            )
        }
        // Every x seconds, also if the start could not be reported
        val delay = 5.seconds.inWholeMilliseconds
        TIMER.schedule(task, delay, delay)
    }

    /** Wholphin-Personal: whose activity is reported */
    val itemId: UUID? get() = getState()?.itemId

    /**
     * @param afterStop Wholphin-Personal: run once the server has answered to the end of the
     * playback, even if that failed, & even if whoever asked is gone
     */
    fun release(afterStop: (suspend () -> Unit)? = null) {
//        player.removeListener(this)
        val state = getState()
        // A second time the player may be another, with nothing to say
        if (released || state == null) {
            if (afterStop != null) coroutineScope.launchIO { afterStop() }
            return
        }
        released = true
        task.cancel()
        TIMER.purge()
        seekJob?.cancel()
        val position = player.currentPosition.takeIf { it >= 0 } ?: knownPosition
        if (!initialized) PlaybackReports.opened(this, state.itemId)
        Timber.v("reportPlaybackStopped for ${state.itemId} at $position")
        PlaybackReports.ended(
            session = this,
            itemId = state.itemId,
            seriesId = state.seriesId,
            positionMs = position,
            send = {
                api.sessionApi.reportPlaybackStopped(
                    PlaybackStopInfo(
                        itemId = state.itemId,
                        mediaSourceId = state.mediaSourceId,
                        positionTicks = position?.milliseconds?.inWholeTicks,
                        // Without a position the server would take it as watched to the end:
                        // a failed playback closes the session & leaves the point alone
                        failed = position == null,
                        playSessionId = state.playSessionId,
                        liveStreamId = state.liveStreamId,
                    ),
                )
            },
            read = {
                api.libraryApi
                    .getItem(state.itemId)
                    .content.userData
            },
            then = afterStop,
        )
    }

    override fun onIsPlayingChanged(isPlaying: Boolean) {
        if (initialized) {
            saveActivity(-1)
        } else if (isPlaying) {
            init()
        }
    }

    override fun onPlaybackStateChanged(playbackState: Int) {
        if (playbackState == Player.STATE_ENDED) {
            Timber.v("onPlaybackStateChanged STATE_ENDED")
            saveActivity(player.duration)
        }
    }

    override fun onPositionDiscontinuity(
        oldPosition: Player.PositionInfo,
        newPosition: Player.PositionInfo,
        reason: Int,
    ) {
        if (reason != Player.DISCONTINUITY_REASON_SEEK || !initialized) return
        val position = newPosition.positionMs
        lastPosition = position
        // Of many seeks close together only the last one
        seekJob?.cancel()
        seekJob =
            coroutineScope.launch {
                delay(SEEK_SETTLE_MS)
                saveActivity(position)
            }
    }

    private fun saveActivity(position: Long) {
        if (released) return
        val state = getState() ?: return
        val calcPosition = if (position >= 0) position else player.currentPosition
        if (calcPosition <= 0) return
        lastPosition = calcPosition
        val isPaused = !player.isPlaying
        PlaybackReports.report(this, progress = true) {
            Timber.v("saveActivity: itemId=${state.itemId}, pos=$calcPosition")
            api.sessionApi.reportPlaybackProgress(
                PlaybackProgressInfo(
                    itemId = state.itemId,
                    mediaSourceId = state.mediaSourceId,
                    positionTicks = calcPosition.milliseconds.inWholeTicks,
                    canSeek = true,
                    isPaused = isPaused,
                    isMuted = false,
                    playMethod = state.playMethod,
                    repeatMode = RepeatMode.REPEAT_NONE,
                    playbackOrder = PlaybackOrder.DEFAULT,
                    audioStreamIndex = state.audioStreamIndex,
                    subtitleStreamIndex = state.subtitleStreamIndex,
                    playSessionId = state.playSessionId,
                    liveStreamId = state.liveStreamId,
                ),
            )
        }
    }

    companion object {
        private const val SEEK_SETTLE_MS = 500L
        private const val TAG = "TrackActivityPlaybackListener"

        private val TIMER by lazy { Timer("$TAG-timer", true) }
    }
}

data class PlaybackItemState(
    val itemId: UUID,
    val playMethod: PlayMethod,
    val audioStreamIndex: Int? = null,
    val subtitleStreamIndex: Int? = null,
    val playSessionId: String? = null,
    val liveStreamId: String? = null,
    val seriesId: UUID? = null,
    /** The version really played: the server keeps a point for each */
    val mediaSourceId: String? = null,
) {
    constructor(
        playback: CurrentPlayback,
    ) : this(
        itemId = playback.item.id,
        playMethod = playback.playMethod,
        audioStreamIndex = playback.audioIndex.takeIf { it >= 0 },
        subtitleStreamIndex = playback.subtitleIndex.takeIf { it >= 0 },
        playSessionId = playback.playSessionId,
        liveStreamId = playback.liveStreamId,
        seriesId = playback.item.data.seriesId,
        mediaSourceId = playback.mediaSourceInfo.id.takeIf { playback.liveStreamId == null },
    )
}
