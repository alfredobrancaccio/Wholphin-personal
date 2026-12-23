package com.github.damontecres.wholphin.ui.playback.personal

/*
 * Wholphin-Personal: the loading ring of the player, in place of LoadingPage. See personal/docs/PLAYBACK_UI.md
 */

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.github.damontecres.wholphin.ui.tryRequestFocus
import kotlinx.coroutines.delay

/** Shorter waits show nothing, so the picture does not flash */
internal const val LOADING_DELAY_MS = 400L
private const val LOADING_TICK_MS = 50L

/** How long the current wait has lasted, so it goes on when one loading screen replaces another */
class LoadingWait {
    var elapsedMs by mutableLongStateOf(0L)
}

/** A thin white ring, turned while drawing only */
@Composable
internal fun PlayerSpinner(modifier: Modifier = Modifier) {
    val angle =
        rememberInfiniteTransition(label = "loading").animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing)),
            label = "loading_angle",
        )
    Spacer(
        modifier
            .size(40.dp)
            .testTag("player_spinner")
            .drawBehind {
                val width = 3.dp.toPx()
                val stroke = Stroke(width, cap = StrokeCap.Round)
                // A still dark edge, for bright pictures
                val edge = Stroke(width + 2.dp.toPx())
                val inset =
                    androidx.compose.ui.geometry
                        .Offset(width / 2, width / 2)
                val arc =
                    androidx.compose.ui.geometry
                        .Size(size.width - width, size.height - width)
                drawArc(Color.Black.copy(alpha = .5f), 0f, 360f, false, inset, arc, style = edge)
                drawArc(Color.White.copy(alpha = .2f), 0f, 360f, false, inset, arc, style = stroke)
                drawArc(Color.White, angle.value - 90f, 90f, false, inset, arc, style = stroke)
            },
    )
}

/**
 * Fills the space, showing the ring once the wait is longer than [LOADING_DELAY_MS]
 *
 * @param focusEnabled whether to take the focus, as the page loading screen does
 */
@Composable
internal fun PlayerLoading(
    modifier: Modifier = Modifier,
    wait: LoadingWait = remember { LoadingWait() },
    focusEnabled: Boolean = false,
) {
    val focusRequester = remember { FocusRequester() }
    if (focusEnabled) {
        LaunchedEffect(Unit) { focusRequester.tryRequestFocus() }
    }
    LaunchedEffect(wait) {
        while (wait.elapsedMs < LOADING_DELAY_MS) {
            delay(LOADING_TICK_MS)
            wait.elapsedMs += LOADING_TICK_MS
        }
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier =
            modifier
                .fillMaxSize()
                .focusRequester(focusRequester)
                .focusable(focusEnabled),
    ) {
        if (wait.elapsedMs >= LOADING_DELAY_MS) PlayerSpinner()
    }
}
