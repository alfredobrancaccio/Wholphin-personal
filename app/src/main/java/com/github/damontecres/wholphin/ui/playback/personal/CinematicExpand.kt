package com.github.damontecres.wholphin.ui.playback.personal

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.github.damontecres.wholphin.ui.components.CircularProgress
import com.github.damontecres.wholphin.ui.playback.CountdownOverlay
import com.github.damontecres.wholphin.ui.playback.NextUpArtwork
import com.github.damontecres.wholphin.ui.playback.NextUpImage
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull
import java.util.UUID

/** A transition to the next item in progress */
data class ExpandRequest(
    val image: NextUpImage,
    /** Where the preview image was, relative to the page */
    val from: Rect,
    /** The item being left */
    val previousItemId: UUID?,
    /** The countdown as it was, which fades out before the image grows */
    val countdownSeconds: Long?,
    val countdownProgress: Float,
)

private const val GROW_DELAY_MS = 150
private const val GROW_MS = 350
private const val REVEAL_MS = PlayerTheme.EXPAND_MS - GROW_DELAY_MS - GROW_MS
private const val SPINNER_AFTER_MS = 400L
private const val GIVE_UP_AFTER_MS = 15_000L

/**
 * The preview of the next item grows to the full screen & is then replaced by its video
 *
 * Playback is not delayed by it: the image simply stays while the video is not ready yet.
 *
 * @param ready whether the new video is showing frames
 * @param onCovered the image covers the screen, so the layout behind can change unseen
 */
@Composable
fun CinematicExpand(
    request: ExpandRequest,
    ready: () -> Boolean,
    onCovered: () -> Unit,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val growth = remember { Animatable(0f) }
    val opacity = remember { Animatable(1f) }
    var waiting by remember { mutableStateOf(false) }
    val countdown = remember { Animatable(1f) }
    LaunchedEffect(request) { countdown.animateTo(0f, tween(GROW_DELAY_MS)) }
    val currentReady by rememberUpdatedState(ready)
    LaunchedEffect(request) {
        growth.animateTo(1f, tween(GROW_MS, delayMillis = GROW_DELAY_MS, easing = FastOutSlowInEasing))
        onCovered()
        awaitNextVideo({ currentReady() }) { waiting = it }
        opacity.animateTo(0f, tween(REVEAL_MS, easing = LinearEasing))
        onFinished()
    }
    Box(modifier.fillMaxSize().testTag("cinematic_expand").graphicsLayer { alpha = opacity.value }) {
        // The previous video fades out behind the growing image
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = growth.value }
                .background(Color.Black),
        )
        Box(
            Modifier
                .layout { measurable, constraints ->
                    val t = growth.value
                    // Without a preview on screen yet (no countdown at all) it only fades in
                    val from =
                        request.from.takeUnless { it.isEmpty }
                            ?: Rect(0f, 0f, constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat())
                    val width = lerp(from.width, constraints.maxWidth.toFloat(), t).toInt()
                    val height = lerp(from.height, constraints.maxHeight.toFloat(), t).toInt()
                    val placeable = measurable.measure(Constraints.fixed(width, height))
                    layout(constraints.maxWidth, constraints.maxHeight) {
                        placeable.place(lerp(from.left, 0f, t).toInt(), lerp(from.top, 0f, t).toInt())
                    }
                }.graphicsLayer {
                    if (request.from.isEmpty) alpha = growth.value
                    shape = RoundedCornerShape(PlayerTheme.StageRadius * (1f - growth.value))
                    clip = true
                },
        ) {
            NextUpArtwork(request.image, Modifier.fillMaxSize())
            CountdownOverlay(
                seconds = request.countdownSeconds,
                progress = { request.countdownProgress },
                modifier = Modifier.graphicsLayer { alpha = countdown.value },
            )
        }
        if (waiting) {
            CircularProgress(Modifier.align(Alignment.Center).size(40.dp))
        }
    }
}

/** Suspends until the next video is [ready], reporting when it takes long enough to show a spinner */
internal suspend fun awaitNextVideo(
    ready: () -> Boolean,
    onWaiting: (Boolean) -> Unit,
) {
    if (withTimeoutOrNull(SPINNER_AFTER_MS) { awaitTrue(ready) } == null) {
        onWaiting(true)
        withTimeoutOrNull(GIVE_UP_AFTER_MS) { awaitTrue(ready) }
        onWaiting(false)
    }
}

private suspend fun awaitTrue(condition: () -> Boolean) {
    // Player values are not observable state, so poll them
    while (!condition()) delay(50)
}
