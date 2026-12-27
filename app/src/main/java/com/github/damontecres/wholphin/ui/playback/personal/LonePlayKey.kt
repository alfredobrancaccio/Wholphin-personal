package com.github.damontecres.wholphin.ui.playback.personal

/*
 * Wholphin-Personal: the circle of Play/Pause without the rest of the controls, in place of upstream's
 * PauseIndicator. See personal/docs/PLAYBACK_UI.md
 */

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.github.damontecres.wholphin.ui.redesign.MainKeySurface
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first

/** How long it stays after a pause, & after playing again */
private const val PAUSED_MS = 2_000L
private const val PLAYING_MS = 1_300L

/** It covers the key of the controls until they are in their place & that key is white too */
private const val HANDOVER_MS = PlayerTheme.OVERLAY_IN_MS + PlayerTheme.FOCUS_MS + 40L

@Stable
internal class LonePlayKey {
    internal var transition by mutableStateOf(MutableTransitionState(false))
        private set

    /** A new time on screen starts each time it changes */
    internal var presses by mutableIntStateOf(0)
        private set

    /** The controls are opening around it */
    internal var handingOver by mutableStateOf(false)

    /** Gone without leaving: something else is in its place */
    internal var cut by mutableStateOf(false)
        private set

    /** Also while it leaves: it can still be pressed, and comes back */
    val onScreen get() = transition.targetState || transition.currentState

    /** Shows it, or keeps it for as long again */
    fun show() {
        cut = false
        presses++
        transition.targetState = true
    }

    fun hide(atOnce: Boolean = false) {
        cut = atOnce
        handingOver = false
        transition.targetState = false
    }

    /** Nothing moves it on once it is out of the composition */
    internal fun reset() {
        transition = MutableTransitionState(false)
        handingOver = false
    }

    internal fun stay() {
        cut = false
        handingOver = true
        transition.targetState = true
    }
}

/**
 * @param controlsVisible it becomes the key of the controls, which must not be drawn while [LonePlayKey.onScreen]
 * @param allowed false when something else has the screen: it leaves at once
 * @param focused whether the key of the controls has the focus or is getting it
 */
@Composable
internal fun LonePlayButton(
    state: LonePlayKey,
    showPlay: Boolean,
    controlsVisible: Boolean,
    allowed: Boolean,
    focused: Boolean,
    motion: ControlsMotion,
    modifier: Modifier = Modifier,
) {
    DisposableEffect(state) { onDispose { state.reset() } }
    LaunchedEffect(state, allowed, controlsVisible) {
        if (!allowed) {
            state.hide(atOnce = true)
        } else if (controlsVisible) {
            if (state.onScreen) {
                state.stay()
                delay(HANDOVER_MS)
                // Taken while it was leaving, it settles a little later
                snapshotFlow { state.transition.isIdle }.first { it }
                state.hide(atOnce = true)
            }
        } else if (state.handingOver) {
            state.hide()
        }
    }
    LaunchedEffect(state, state.presses, showPlay, controlsVisible) {
        if (!controlsVisible && state.transition.targetState) {
            delay(if (showPlay) PAUSED_MS else PLAYING_MS)
            state.hide()
        }
    }
    AnimatedVisibility(
        visibleState = state.transition,
        // As the controls at the bottom, but it is there in half the time
        enter = fadeIn(tween(PlayerTheme.OVERLAY_IN_MS / 2)) + motion.enter,
        exit = if (state.cut) ExitTransition.None else fadeOut(tween(PlayerTheme.OVERLAY_OUT_MS)) + motion.exit,
        modifier = modifier,
    ) {
        val white = focused || !controlsVisible
        val container by animateColorAsState(
            if (white) PlayerTheme.FocusContainer else MainKeySurface,
            tween(PlayerTheme.FOCUS_MS),
            label = "container",
        )
        val icon by animateColorAsState(
            if (white) PlayerTheme.FocusContent else PlayerTheme.Content,
            tween(PlayerTheme.FOCUS_MS),
            label = "icon",
        )
        // As large as it is drawn: fading, whatever is outside of its room would be cut
        Box(
            contentAlignment = Alignment.Center,
            modifier =
                Modifier
                    .size(PlayerTheme.PlayButtonDiameter)
                    .background(container, CircleShape)
                    .testTag("lone_play_pause"),
        ) {
            PlayIcon(showPlay, icon)
        }
    }
}
