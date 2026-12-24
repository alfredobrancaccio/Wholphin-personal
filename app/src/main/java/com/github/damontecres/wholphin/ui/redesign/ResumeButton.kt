package com.github.damontecres.wholphin.ui.redesign

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme

private const val MIN_CONTRAST = 3f

/** The accent if it can be seen on the white focus (WCAG contrast of 3:1), else the dark content color */
fun progressOnFocus(accent: Color): Color {
    val focus = PlayerTheme.FocusContainer
    val contrast = (focus.luminance() + .05f) / (accent.compositeOver(focus).luminance() + .05f)
    return if (contrast >= MIN_CONTRAST) accent else PlayerTheme.FocusContent
}

/**
 * The main action: play or resume, with the watch progress on its bottom edge
 *
 * @param remaining time left, not shown if unknown
 * @param progress from 0 to 1, no bar at 0
 */
@Composable
fun ResumeButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    remaining: String? = null,
    progress: Float = 0f,
) {
    val accent = MaterialTheme.colorScheme.border
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val progressColor = if (focused) progressOnFocus(accent) else accent
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = ClickableSurfaceDefaults.shape(PlayerTheme.RowShape),
        colors =
            ClickableSurfaceDefaults.colors(
                containerColor = PlayerTheme.ControlSurface,
                contentColor = PlayerTheme.Content,
                focusedContainerColor = PlayerTheme.FocusContainer,
                focusedContentColor = PlayerTheme.FocusContent,
                pressedContainerColor = PlayerTheme.FocusContainer,
                pressedContentColor = PlayerTheme.FocusContent,
            ),
        // No growth: from the margin it would stick out of the page's left edge
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
        modifier =
            modifier
                .height(PlayerTheme.CapsuleHeight)
                .widthIn(min = RedesignTokens.ResumeMinWidth)
                .testTag("resume_button"),
    ) {
        Box(
            contentAlignment = Alignment.CenterStart,
            modifier =
                Modifier
                    .fillMaxHeight()
                    .drawWithContent {
                        drawContent()
                        if (progress > 0f) {
                            val height = RedesignTokens.ResumeProgressHeight.toPx()
                            val width = size.width * progress.coerceAtMost(1f)
                            drawRect(
                                color = progressColor,
                                topLeft = Offset(if (rtl) size.width - width else 0f, size.height - height),
                                size = Size(width, height),
                            )
                        }
                    },
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(start = 16.dp, end = 20.dp),
            ) {
                Icon(
                    painter = painterResource(R.drawable.baseline_play_arrow_24),
                    contentDescription = null,
                    modifier = Modifier.size(24.dp),
                )
                Text(text = label, fontSize = PlayerTheme.BodySize, fontWeight = FontWeight.SemiBold, maxLines = 1)
                remaining?.let {
                    Text(
                        text = it,
                        fontSize = PlayerTheme.CaptionSize,
                        color = LocalContentColor.current.copy(alpha = .75f),
                        maxLines = 1,
                        modifier = Modifier.padding(start = 6.dp),
                    )
                }
            }
        }
    }
}
