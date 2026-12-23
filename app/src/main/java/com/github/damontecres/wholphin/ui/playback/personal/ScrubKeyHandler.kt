package com.github.damontecres.wholphin.ui.playback.personal

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import com.github.damontecres.wholphin.ui.playback.isBackKey
import com.github.damontecres.wholphin.ui.playback.isDirectionalDpad
import com.github.damontecres.wholphin.ui.playback.isEnterKey
import com.github.damontecres.wholphin.ui.playback.isMedia
import com.github.damontecres.wholphin.ui.playback.isSkipBack
import com.github.damontecres.wholphin.ui.playback.isSkipForward

private fun isScrubBack(event: KeyEvent) = isSkipBack(event) || event.key == Key.MediaRewind || event.key == Key.MediaSkipBackward

private fun isScrubForward(event: KeyEvent) = isSkipForward(event) || event.key == Key.MediaFastForward || event.key == Key.MediaSkipForward

private fun isScrubConfirm(event: KeyEvent) = isEnterKey(event) || event.key == Key.MediaPlay || event.key == Key.MediaPlayPause

/**
 * Takes every relevant key while Thumbnail Scrubbing, so no other component reacts to them
 *
 * Confirm & cancel act on key up, and only if the key down also happened while scrubbing.
 */
class ScrubKeyHandler(
    private val scrubState: ScrubState,
    private val onConfirm: () -> Unit,
    private val onCancel: () -> Unit,
) {
    private var armed: Key? = null

    /** @return whether the event was consumed */
    fun onKeyEvent(event: KeyEvent): Boolean {
        if (!scrubState.isActive) {
            armed = null
            return false
        }
        val down = event.type == KeyEventType.KeyDown
        return when {
            isScrubBack(event) || isScrubForward(event) -> {
                val forward = isScrubForward(event)
                if (!down) {
                    scrubState.release(forward)
                } else if (event.nativeKeyEvent.repeatCount == 0) {
                    scrubState.step(forward)
                } else {
                    scrubState.hold(forward)
                }
                true
            }

            isScrubConfirm(event) || isBackKey(event) -> {
                if (down) {
                    if (event.nativeKeyEvent.repeatCount == 0) armed = event.key
                } else if (armed == event.key) {
                    armed = null
                    if (isBackKey(event)) onCancel() else onConfirm()
                }
                true
            }

            else -> {
                isDirectionalDpad(event) || isMedia(event)
            }
        }
    }
}
