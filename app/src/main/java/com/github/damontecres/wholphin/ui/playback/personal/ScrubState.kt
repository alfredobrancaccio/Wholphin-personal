package com.github.damontecres.wholphin.ui.playback.personal

import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.jellyfin.sdk.model.api.TrickplayInfoDto

/** Minimum time between two adjacent previews */
internal const val SCRUB_MIN_STEP_MS = 10_000L

/** Seconds of video covered by every second a direction is held */
internal const val SCRUB_SPEED = 180f

/** Time between two adjacent previews while a direction is held, about 6 of them go by every second */
internal const val SCRUB_FAST_STEP_MS = 30_000L

/** A held direction without key repeats for this long is considered released, in case the key up is lost */
internal const val SCRUB_RELEASE_TIMEOUT_MS = 500L

/** Longest time a single frame can account for, so a stalled UI does not jump ahead */
private const val SCRUB_MAX_FRAME_MS = 250L

private const val NANOS_PER_MS = 1_000_000L

/**
 * The time between two adjacent previews: a multiple of the trickplay interval, so every preview is a different image
 */
internal fun scrubStepMs(trickplayInfo: TrickplayInfoDto?): Long {
    val interval = trickplayInfo?.interval?.toLong() ?: 0L
    if (interval <= 0L) return SCRUB_MIN_STEP_MS
    return interval * ((SCRUB_MIN_STEP_MS + interval - 1) / interval)
}

/** The time between two previews of the fast scrolling: the multiple of [stepMs] closest to [SCRUB_FAST_STEP_MS] */
internal fun scrubFastStepMs(stepMs: Long): Long = stepMs * ((SCRUB_FAST_STEP_MS + stepMs / 2) / stepMs).coerceAtLeast(1L)

/**
 * State of Thumbnail Scrubbing
 *
 * Holds the preview position, which is independent from the playback position: the player is only seeked
 * when the selection is confirmed by the caller. Scrubbing never ends by itself.
 *
 * A single press moves to the next preview. While a direction is held the position moves at [SCRUB_SPEED],
 * following the time between frames passed to [onFrame], whatever the key repeat rate of the remote is.
 */
@Stable
class ScrubState {
    var isActive by mutableStateOf(false)
        private set

    /** The position currently selected, not necessarily the playback position */
    var previewPositionMs by mutableLongStateOf(0L)
        private set

    /** Direction being held, true is forward, null if none */
    var holding by mutableStateOf<Boolean?>(null)
        private set

    /** How many times a held direction was released */
    var releases by mutableIntStateOf(0)
        private set

    var stepMs = SCRUB_MIN_STEP_MS
        private set
    var durationMs = 0L
        private set
    var maxIndex = 0
        private set

    /** Index of the preview closest to the selected position, on a grid of [stepMs] */
    val index: Int by derivedStateOf {
        ((previewPositionMs + stepMs / 2) / stepMs).toInt().coerceIn(0, maxIndex)
    }

    /** Whether playback was running & controls were visible when scrubbing started, to restore on cancel */
    var wasPlaying = false
        private set
    var controlsWereVisible = false
        private set

    private var exactPositionMs = 0.0
    private var keyEvents = 0
    private var seenKeyEvents = 0
    private var lastKeyNanos = 0L
    private var lastFrameNanos: Long? = null

    /**
     * Enter scrubbing with a direction held, moving to the next preview from [positionMs] towards [forward]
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
        holding = null
        select(target.toInt())
        isActive = true
        hold(forward)
        return true
    }

    /** A new press: move to the adjacent preview */
    fun step(forward: Boolean) {
        if (!isActive) return
        release()
        select(index + if (forward) 1 else -1)
    }

    /** The key of a direction was repeated: it is still held */
    fun hold(forward: Boolean) {
        if (!isActive) return
        if (holding != forward) {
            holding = forward
            lastFrameNanos = null
        }
        keyEvents++
    }

    /** The held direction was released: stop on the closest preview */
    fun release() {
        if (holding == null) return
        holding = null
        select(index)
        releases++
    }

    /** Release, only if [forward] is the direction held */
    fun release(forward: Boolean) {
        if (holding == forward) release()
    }

    /** Move the held direction by the time passed since the previous frame */
    fun onFrame(frameNanos: Long) {
        val forward = holding ?: return
        val previous = lastFrameNanos
        lastFrameNanos = frameNanos
        if (previous == null || keyEvents != seenKeyEvents) {
            seenKeyEvents = keyEvents
            lastKeyNanos = frameNanos
        } else if (frameNanos - lastKeyNanos > SCRUB_RELEASE_TIMEOUT_MS * NANOS_PER_MS) {
            release()
            return
        }
        if (previous == null) return
        val elapsedMs = ((frameNanos - previous).toDouble() / NANOS_PER_MS).coerceAtMost(SCRUB_MAX_FRAME_MS.toDouble())
        val delta = elapsedMs * SCRUB_SPEED
        exactPositionMs =
            (exactPositionMs + if (forward) delta else -delta).coerceIn(0.0, (maxIndex * stepMs).toDouble())
        previewPositionMs = exactPositionMs.toLong()
    }

    fun finish() {
        holding = null
        isActive = false
    }

    private fun select(newIndex: Int) {
        previewPositionMs = newIndex.coerceIn(0, maxIndex) * stepMs
        exactPositionMs = previewPositionMs.toDouble()
    }
}
