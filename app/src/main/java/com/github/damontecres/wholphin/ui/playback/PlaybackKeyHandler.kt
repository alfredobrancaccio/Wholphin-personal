package com.github.damontecres.wholphin.ui.playback

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.media3.common.Player
import com.github.damontecres.wholphin.services.personal.together.userPlayPause
import com.github.damontecres.wholphin.ui.playback.personal.DirectionalPressDetector
import com.github.damontecres.wholphin.ui.playback.personal.seekBackOnResume
import com.github.damontecres.wholphin.ui.seekBack
import com.github.damontecres.wholphin.ui.seekForward
import kotlin.time.Duration

/**
 * Handles [KeyEvent]s during playback on [PlaybackPage]
 */
class PlaybackKeyHandler(
    private val player: Player,
    private val skipWithLeftRight: Boolean,
    private val seekBack: Duration,
    private val seekForward: Duration,
    private val controllerViewState: ControllerViewState,
    private val updateSkipIndicator: (Long) -> Unit,
    private val clearSkipIndicator: () -> Unit,
    private val skipBackOnResume: Duration?,
    private val oneClickPause: Boolean,
    private val onInteraction: () -> Unit,
    private val onStop: () -> Unit,
    private val onPlaybackDialogTypeClick: (PlaybackDialogType) -> Unit,
    private val onSeekToNext: () -> Unit,
    private val onPSeekToPrevious: () -> Unit,
    private val onLongPressSkip: (forward: Boolean) -> Unit = {},
    private val onHideControlsByBack: () -> Unit = {},
    /** Left or right went down with the controls hidden (true is forward), or was released (null) */
    private val onSkipKey: (forward: Boolean?) -> Unit = {},
    /** Called before a short press of left or right seeks by the given amount, null when another key seeks */
    private val onDpadSkip: (deltaMs: Long?) -> Unit = {},
    /** OK pressed & released with the controls hidden. Null to show the controls, or to pause with [oneClickPause] */
    private val onOk: (() -> Unit)? = null,
) {
    /** Whether OK went down here: it may have been elsewhere, such as on the controls just before they left */
    private var okDown = false

    private val pressDetector =
        DirectionalPressDetector(
            onShortPress = { forward ->
                val duration = if (forward) seekForward else -seekBack
                onDpadSkip(duration.inWholeMilliseconds)
                seekBy(duration)
            },
            onLongPress = { forward -> onLongPressSkip(forward) },
        )

    fun onKeyEvent(it: KeyEvent): Boolean {
        if (it.type == KeyEventType.KeyUp) onInteraction.invoke()
        val okPressed = isEnterKey(it) && it.type == KeyEventType.KeyUp && okDown
        if (isEnterKey(it)) okDown = it.type == KeyEventType.KeyDown && !controllerViewState.controlsVisible

        if (handleHoldSkip(it)) {
            return true
        } else if (it.type != KeyEventType.KeyUp) {
            return false
        }

        var result = true
        if (isDirectionalDpad(it) || isEnterKey(it) || isControllerMedia(it)) {
            if (!controllerViewState.controlsVisible) {
                if (skipWithLeftRight && (isSkipBack(it) || isSkipForward(it))) {
                    // Handled by handleHoldSkip
                } else if (onOk != null && isEnterKey(it)) {
                    if (okPressed) onOk.invoke() else controllerViewState.showControls()
                } else if (oneClickPause && isEnterKey(it)) {
                    clearSkipIndicator.invoke()
                    val wasPlaying = player.isPlaying
                    player.userPlayPause()
                    if (!wasPlaying) {
                        skipBackOnResume?.let {
                            player.seekBackOnResume(it)
                        }
                    }
                } else {
                    controllerViewState.showControls()
                }
            } else {
                // When controller is visible, its buttons will handle pulsing
            }
        } else if (isMedia(it)) {
            when (it.key) {
                Key.MediaPlay, Key.MediaPause, Key.MediaPlayPause -> {
                    // no-op, MediaSession will handle
                }

                Key.MediaFastForward, Key.MediaSkipForward -> {
                    onDpadSkip(null)
                    player.seekForward(seekForward)
                    updateSkipIndicator(seekForward.inWholeMilliseconds)
                }

                Key.MediaRewind, Key.MediaSkipBackward -> {
                    onDpadSkip(null)
                    player.seekBack(seekBack)
                    updateSkipIndicator(-seekBack.inWholeMilliseconds)
                }

                Key.MediaNext -> {
                    onSeekToNext.invoke()
                }

                Key.MediaPrevious -> {
                    onPSeekToPrevious.invoke()
                }

                Key.Captions -> {
                    onPlaybackDialogTypeClick.invoke(PlaybackDialogType.CAPTIONS)
                }

                Key.MediaAudioTrack -> {
                    onPlaybackDialogTypeClick.invoke(PlaybackDialogType.AUDIO)
                }

                Key.MediaStop -> {
                    onStop.invoke()
                }

                else -> {
                    result = false
                }
            }
        } else if (isEnterKey(it) && !controllerViewState.controlsVisible) {
            controllerViewState.showControls()
        } else if (isBackKey(it) && controllerViewState.controlsVisible) {
            // TODO change this to a BackHandler?
            controllerViewState.hideControls()
            onHideControlsByBack()
        } else {
            controllerViewState.pulseControls()
            result = false
        }
        return result
    }

    /**
     * Short press seeks by the configured amount, long press starts Thumbnail Scrubbing
     */
    private fun handleHoldSkip(event: KeyEvent): Boolean {
        if (
            controllerViewState.controlsVisible ||
            !skipWithLeftRight ||
            (!isSkipBack(event) && !isSkipForward(event))
        ) {
            return false
        }
        val forward = isSkipForward(event)
        return when (event.type) {
            KeyEventType.KeyDown -> {
                // Before knowing whether it is a long press, so scrubbing can get ready
                if (event.nativeKeyEvent.repeatCount == 0) onSkipKey(forward)
                pressDetector.onKeyDown(forward, event.nativeKeyEvent.repeatCount)
                true
            }

            KeyEventType.KeyUp -> {
                onSkipKey(null)
                pressDetector.onKeyUp(forward)
                true
            }

            else -> {
                false
            }
        }
    }

    private fun seekBy(duration: Duration) {
        if (duration < Duration.ZERO) {
            player.seekBack(-duration)
        } else {
            player.seekForward(duration)
        }
        updateSkipIndicator(duration.inWholeMilliseconds)
    }
}
