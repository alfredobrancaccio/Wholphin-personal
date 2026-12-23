package com.github.damontecres.wholphin.ui.redesign

import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme

/**
 * The focus of a card: a white outline of the same width on the four sides, just outside the image,
 * with corners concentric to the image's. It neither covers nor shrinks anything, and it is only
 * drawn: getting the focus does not compose or lay out the card again.
 *
 * To be put on something that does not clip, with [RedesignTokens.FocusOutline] of room around it
 *
 * @param imageHeight the outline goes around the top part of this height, all of it if unspecified
 */
fun Modifier.focusOutline(
    focused: State<Boolean>,
    imageHeight: Dp = Dp.Unspecified,
): Modifier =
    drawWithContent {
        drawContent()
        if (focused.value) {
            val width = RedesignTokens.FocusOutline.toPx()
            val height = if (imageHeight == Dp.Unspecified) size.height else imageHeight.toPx()
            val radius = RedesignTokens.ImageRadius.toPx() + width / 2
            drawRoundRect(
                color = PlayerTheme.FocusContainer,
                topLeft = Offset(-width / 2, -width / 2),
                size = Size(size.width + width, height + width),
                cornerRadius = CornerRadius(radius),
                style = Stroke(width),
            )
        }
    }

/**
 * The focus of a person: a white base under the whole card, [RedesignTokens.FocusOutline] around the
 * photo and as tall as the name & role below it. Drawn like [focusOutline], nothing moves
 */
fun Modifier.focusBase(focused: State<Boolean>): Modifier =
    drawWithContent {
        if (focused.value) {
            val width = RedesignTokens.FocusOutline.toPx()
            drawRoundRect(
                color = PlayerTheme.FocusContainer,
                topLeft = Offset(-width, -width),
                size = Size(size.width + width * 2, size.height + width * 2),
                cornerRadius = CornerRadius(RedesignTokens.ImageRadius.toPx() + width),
            )
        }
        drawContent()
    }
