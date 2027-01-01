package com.github.damontecres.wholphin.ui.redesign

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import com.github.damontecres.wholphin.ui.playback.personal.path
import kotlinx.coroutines.flow.collectLatest

/** How far the focus is on something, from 0 to 1. To be read while drawing: nothing is composed again */
@Composable
fun rememberFocusProgress(focused: State<Boolean>): () -> Float {
    // Not observed: the card would be composed again at every change
    val progress = remember { Animatable(if (Snapshot.withoutReadObservation { focused.value }) 1f else 0f) }
    LaunchedEffect(focused) {
        snapshotFlow { focused.value }.collectLatest { progress.animateTo(if (it) 1f else 0f, tween(Motion.FOCUS_MS)) }
    }
    return remember(progress) { { progress.value } }
}

/**
 * The focus of a card: it comes forward with a white line around its image. Only drawn: getting the
 * focus does not compose or lay out the card again.
 *
 * To be put on something that does not clip
 *
 * @param imageHeight the line goes around the top part of this height, all of it if unspecified
 */
fun Modifier.focusOutline(
    progress: () -> Float,
    imageHeight: Dp = Dp.Unspecified,
): Modifier =
    graphicsLayer {
        val scale = 1f + (RedesignTokens.CARD_SCALE - 1f) * progress()
        scaleX = scale
        scaleY = scale
    }.drawWithCache {
        // Behind the image & twice as wide: half of it is seen, as thick in the corners, with no gap
        val height = if (imageHeight == Dp.Unspecified) size.height else imageHeight.toPx()
        val path = PlayerTheme.ImageShape.createOutline(Size(size.width, height), layoutDirection, this).path()
        val line = Stroke(RedesignTokens.FocusOutline.toPx() * 2)
        onDrawWithContent {
            val shown = progress()
            if (shown > 0f) drawPath(path, PlayerTheme.FocusContainer, alpha = shown, style = line)
            drawContent()
        }
    }

/** For an image: darker while the focus is on another card of [row] */
@Composable
fun Modifier.dimmedByOthers(
    row: RowScroll?,
    progress: () -> Float,
): Modifier =
    if (row == null) {
        this
    } else {
        val background = LocalPageColors.current.background
        drawWithContent {
            drawContent()
            val dark = (1f - RedesignTokens.CARD_DIMMED) * row.others.value * (1f - progress())
            // The outline is made once, then read
            if (dark > 0f) drawOutline(PlayerTheme.ImageShape.createOutline(size, layoutDirection, this), background, alpha = dark)
        }
    }
