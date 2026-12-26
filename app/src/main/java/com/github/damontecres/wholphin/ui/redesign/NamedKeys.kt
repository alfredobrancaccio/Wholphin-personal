package com.github.damontecres.wholphin.ui.redesign

/*
 * Wholphin-Personal redesign: the commands of an open title & of the player. The icon with its name
 * always under it, nothing around them: only the focus has a background
 */

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme

/** The main command, the only one with a background: it is where the page starts from */
val MainKeySurface = Color(0xD953575D)

/** The command next to it on the featured titles, over an image which can be bright */
val SideKeySurface = Color(0xC72F3338)

val TitleKeyHeight = 56.dp
private val TitleKeyWidth = 84.dp
val PlayerKeyHeight = PlayerTheme.CapsuleHeight
private val PlayerKeyWidth = 62.dp
private val NamedKeyMaxWidth = 132.dp

private const val NAME_ALPHA = .9f
private const val OTHERS_ALPHA = .45f

@Composable
internal fun keyColors(rest: Color = Color.Transparent) =
    ClickableSurfaceDefaults.colors(
        containerColor = rest,
        contentColor = PlayerTheme.Content.copy(alpha = NAME_ALPHA),
        focusedContainerColor = PlayerTheme.FocusContainer,
        focusedContentColor = PlayerTheme.FocusContent,
        pressedContainerColor = PlayerTheme.FocusContainer,
        pressedContentColor = PlayerTheme.FocusContent,
    )

/**
 * The secondary commands of an open title.
 *
 * What is in use has its icon filled, never another color. While the panel of one is open that one
 * stays white and the others step back
 */
@Composable
fun NamedKeys(
    keys: List<ActionKey>,
    modifier: Modifier = Modifier,
    height: Dp = TitleKeyHeight,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(RedesignTokens.KeyGap),
        modifier = modifier.testTag("action_keys"),
    ) {
        val anyOpen = keys.any { it.open }
        keys.forEach { NamedKey(it, height, dimmed = anyOpen && !it.open) }
    }
}

@Composable
fun NamedKey(
    key: ActionKey,
    height: Dp,
    modifier: Modifier = Modifier,
    dimmed: Boolean = false,
) {
    val alpha by animateFloatAsState(if (dimmed) OTHERS_ALPHA else 1f, tween(Motion.FOCUS_MS), label = "others")
    val inPlayer = height < TitleKeyHeight
    Surface(
        onClick = key.onClick,
        shape = ClickableSurfaceDefaults.shape(PlayerTheme.RowShape),
        colors =
            if (key.open) {
                ClickableSurfaceDefaults.colors(
                    containerColor = PlayerTheme.FocusContainer,
                    contentColor = PlayerTheme.FocusContent,
                    focusedContainerColor = PlayerTheme.FocusContainer,
                    focusedContentColor = PlayerTheme.FocusContent,
                )
            } else {
                keyColors()
            },
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
        modifier =
            key.modifier
                .then(modifier)
                .graphicsLayer { this.alpha = alpha }
                .height(height)
                .widthIn(min = if (inPlayer) PlayerKeyWidth else TitleKeyWidth, max = NamedKeyMaxWidth)
                .semantics { contentDescription = key.description ?: key.label }
                .testTag(key.testTag),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (inPlayer) 1.dp else 3.dp, Alignment.CenterVertically),
            modifier =
                Modifier
                    .height(height)
                    .widthIn(min = if (inPlayer) PlayerKeyWidth else TitleKeyWidth)
                    .padding(horizontal = if (inPlayer) 8.dp else 9.dp),
        ) {
            Icon(
                painter = painterResource(key.activeIcon?.takeIf { key.active } ?: key.icon),
                contentDescription = null,
                modifier = Modifier.size(RedesignTokens.KeyIconSize),
            )
            Text(
                text = key.label,
                fontSize = AppText.Note,
                lineHeight = AppText.Note * 1.15f,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Play or resume: the name, the time left under it and how far it is along the bottom, in the color
 * of the text
 *
 * @param progress from 0 to 1, no line at 0
 */
@Composable
fun MainKey(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    remaining: String? = null,
    progress: Float = 0f,
) {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    BackedKey(
        onClick = onClick,
        rest = MainKeySurface,
        height = TitleKeyHeight,
        modifier = modifier.widthIn(min = RedesignTokens.ResumeMinWidth).testTag("resume_button"),
        contentModifier = Modifier.padding(start = 16.dp, end = 22.dp),
        progress = progress,
        rtl = rtl,
    ) {
        PlayIcon()
        Column(Modifier.padding(start = 12.dp)) {
            Text(text = label, fontSize = AppText.Body, lineHeight = AppText.Body * 1.2f, fontWeight = FontWeight.SemiBold, maxLines = 1)
            remaining?.let {
                Text(
                    text = it,
                    fontSize = AppText.Note,
                    lineHeight = AppText.Note * 1.2f,
                    color = LocalContentColor.current.copy(alpha = .72f),
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
internal fun PlayIcon() =
    Icon(
        painter = painterResource(R.drawable.baseline_play_arrow_24),
        contentDescription = null,
        modifier = Modifier.size(RedesignTokens.KeyIconSize),
    )

/** A key with a background of its own at rest */
@Composable
internal fun BackedKey(
    onClick: () -> Unit,
    rest: Color,
    height: Dp,
    modifier: Modifier = Modifier,
    contentModifier: Modifier = Modifier,
    progress: Float = 0f,
    rtl: Boolean = false,
    onLongClick: (() -> Unit)? = null,
    content: @Composable RowScope.() -> Unit,
) {
    Surface(
        onClick = onClick,
        onLongClick = onLongClick,
        shape = ClickableSurfaceDefaults.shape(PlayerTheme.RowShape),
        colors = keyColors(rest),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
        modifier = modifier.height(height),
    ) {
        val line = LocalContentColor.current
        Box(
            contentAlignment = Alignment.CenterStart,
            modifier =
                Modifier.fillMaxHeight().drawWithContent {
                    drawContent()
                    if (progress > 0f) {
                        val thickness = RedesignTokens.ProgressHeight.toPx()
                        val width = size.width * progress.coerceAtMost(1f)
                        drawRect(
                            color = line,
                            topLeft = Offset(if (rtl) size.width - width else 0f, size.height - thickness),
                            size = Size(width, thickness),
                        )
                    }
                },
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = contentModifier, content = content)
        }
    }
}

/** The commands of an open title. [streams], what it is made of, stands above them on the other side */
@Composable
fun CommandRow(
    streams: String?,
    content: @Composable RowScope.() -> Unit,
) {
    Box(Modifier.fillMaxWidth()) {
        streams?.let {
            Text(
                text = it,
                color = PlayerTheme.Content.copy(alpha = .65f),
                fontSize = AppText.Note,
                lineHeight = AppText.NoteLine,
                maxLines = 1,
                modifier = Modifier.align(Alignment.TopEnd).offset(y = -StreamsRise).testTag("title_streams"),
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(RedesignTokens.KeyGap),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}

/** On the last line of the story */
private val StreamsRise = 44.dp
