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

/**
 * Seconds of video covered by every second a direction is held: with a preview every 10 s, 18 of them are shown
 * each second, one after the other, always at the center of the screen
 */
internal const val SCRUB_SPEED = 180f

/** A held direction without key repeats for this long is considered released, in case the key up is lost */
internal const val SCRUB_RELEASE_TIMEOUT_MS = 500L

private const val NANOS_PER_MS = 1_000_000L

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
 * when the selection is confirmed by the caller. Scrubbing never ends by itself.
 *
 * A single press moves to the next preview. While a direction is held every preview is selected in turn, at
 * [SCRUB_SPEED]. It follows the time of the frames passed to [onFrame], whatever the key repeat rate of the remote is,
 * moving at most one preview per frame, so none is ever skipped: after a late frame it catches up one at a time.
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

    /** The last direction of travel, true is forward */
    var forward by mutableStateOf(true)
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

    private var keyEvents = 0
    private var seenKeyEvents = 0
    private var lastKeyNanos = 0L
    private var holdStartNanos: Long? = null
    private var previews = 0L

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
        this.forward = forward
        select(index + if (forward) 1 else -1)
    }

    /** The key of a direction was repeated: it is still held */
    fun hold(forward: Boolean) {
        if (!isActive) return
        if (holding != forward) {
            holding = forward
            this.forward = forward
            holdStartNanos = null
        }
        keyEvents++
    }

    /** The held direction was released: stay on the preview at the center */
    fun release() {
        if (holding == null) return
        holding = null
        releases++
    }

    /** Release, only if [forward] is the direction held */
    fun release(forward: Boolean) {
        if (holding == forward) release()
    }

    /** Move to the next preview when it is due at [frameNanos], while a direction is held */
    fun onFrame(frameNanos: Long) {
        val forward = holding ?: return
        val start = holdStartNanos
        if (start == null) {
            holdStartNanos = frameNanos
            lastKeyNanos = frameNanos
            seenKeyEvents = keyEvents
            previews = 0L
            return
        }
        if (keyEvents != seenKeyEvents) {
            seenKeyEvents = keyEvents
            lastKeyNanos = frameNanos
        } else if (frameNanos - lastKeyNanos > SCRUB_RELEASE_TIMEOUT_MS * NANOS_PER_MS) {
            release()
            return
        }
        // Counted from the start of the hold, so there is no drift
        val due = ((frameNanos - start).toDouble() / NANOS_PER_MS * SCRUB_SPEED / stepMs).toLong()
        if (previews < due) {
            previews++
            select(index + if (forward) 1 else -1)
        }
    }

    fun finish() {
        holding = null
        isActive = false
    }

    private fun select(newIndex: Int) {
        previewPositionMs = newIndex.coerceIn(0, maxIndex) * stepMs
    }
}
