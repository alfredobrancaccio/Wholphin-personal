package com.github.damontecres.wholphin.ui.playback.personal

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.github.damontecres.wholphin.ui.playback.calculateSeekAccelerationMultiplier
import org.jellyfin.sdk.model.api.TrickplayInfoDto

/** Minimum time between two adjacent previews */
internal const val SCRUB_MIN_STEP_MS = 10_000L

/** Minimum time between two moves while a direction is held */
internal const val SCRUB_REPEAT_THROTTLE_MS = 120L

/**
 * The time between two adjacent previews: a multiple of the trickplay interval, so every preview is a different image
 */
internal fun scrubStepMs(trickplayInfo: TrickplayInfoDto?): Long {
    val interval = trickplayInfo?.interval?.toLong() ?: 0L
    if (interval <= 0L) return SCRUB_MIN_STEP_MS
    return interval * ((SCRUB_MIN_STEP_MS + interval - 1) / interval)
}

/**
 * State of Thumbnail Scrubbing
 *
 * Holds the preview position, which is independent from the playback position: the player is only seeked
 * when the selection is confirmed by the caller. Nothing here depends on time, so scrubbing never ends by itself.
 */
@Stable
class ScrubState {
    var isActive by mutableStateOf(false)
        private set

    /** Index of the selected preview, on a grid of [stepMs] */
    var index by mutableIntStateOf(0)
        private set
    var stepMs = SCRUB_MIN_STEP_MS
        private set
    var durationMs = 0L
        private set
    var maxIndex = 0
        private set

    /** Whether playback was running & controls were visible when scrubbing started, to restore on cancel */
    var wasPlaying = false
        private set
    var controlsWereVisible = false
        private set

    private var lastMoveTimeMs = 0L

    /** The position currently selected, not necessarily the playback position */
    val previewPositionMs: Long get() = index * stepMs

    /**
     * Enter scrubbing, moving one step from [positionMs] towards [forward]
     *
     * @return false if the content cannot be scrubbed, such as when its duration is unknown
     */
    fun start(
        positionMs: Long,
        durationMs: Long,
        stepMs: Long,
        forward: Boolean,
        wasPlaying: Boolean,
        controlsWereVisible: Boolean,
        eventTimeMs: Long = 0L,
    ): Boolean {
        if (durationMs <= 0L || stepMs <= 0L) return false
        this.durationMs = durationMs
        this.stepMs = stepMs
        this.maxIndex = ((durationMs - 1) / stepMs).toInt()
        this.wasPlaying = wasPlaying
        this.controlsWereVisible = controlsWereVisible
        val position = positionMs.coerceIn(0L, durationMs)
        val target =
            if (forward) {
                position / stepMs + 1
            } else {
                (position + stepMs - 1) / stepMs - 1
            }
        index = target.toInt().coerceIn(0, maxIndex)
        lastMoveTimeMs = eventTimeMs
        isActive = true
        return true
    }

    /**
     * Move the selection. A new press ([repeatCount] is 0) always moves, a held key is throttled & accelerates
     */
    fun move(
        forward: Boolean,
        repeatCount: Int,
        eventTimeMs: Long,
    ) {
        if (!isActive) return
        if (repeatCount > 0 && eventTimeMs - lastMoveTimeMs < SCRUB_REPEAT_THROTTLE_MS) return
        lastMoveTimeMs = eventTimeMs
        val steps = calculateSeekAccelerationMultiplier(repeatCount, durationMs)
        index = (index + if (forward) steps else -steps).coerceIn(0, maxIndex)
    }

    fun finish() {
        isActive = false
    }
}
