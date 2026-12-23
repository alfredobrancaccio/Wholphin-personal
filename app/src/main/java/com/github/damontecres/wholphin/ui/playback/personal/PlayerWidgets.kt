package com.github.damontecres.wholphin.ui.playback.personal

/*
 * Wholphin-Personal: the building blocks of the playback overlay & Thumbnail Scrubbing. See docs/PLAYBACK_UI.md
 */

import android.text.format.DateUtils
import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.R

internal val OverlayHorizontalPadding = PlayerTheme.ScreenPadding

@Composable
internal fun playerButtonColors(containerColor: Color = Color.Transparent) =
    ClickableSurfaceDefaults.colors(
        containerColor = containerColor,
        contentColor = PlayerTheme.Content,
        focusedContainerColor = PlayerTheme.FocusContainer,
        focusedContentColor = PlayerTheme.FocusContent,
        pressedContainerColor = PlayerTheme.FocusContainer,
        pressedContentColor = PlayerTheme.FocusContent,
    )

/**
 * A round button: [containerColor] until focused, then a white circle with a dark icon, with a soft transition
 */
@Composable
private fun RoundButton(
    onClick: () -> Unit,
    modifier: Modifier,
    containerColor: Color,
    focusedScale: Float,
    content: @Composable () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val container by animateColorAsState(
        if (focused) PlayerTheme.FocusContainer else containerColor,
        tween(PlayerTheme.FOCUS_MS),
        label = "container",
    )
    val foreground by animateColorAsState(
        if (focused) PlayerTheme.FocusContent else PlayerTheme.Content,
        tween(PlayerTheme.FOCUS_MS),
        label = "content",
    )
    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = ClickableSurfaceDefaults.shape(CircleShape),
        colors =
            ClickableSurfaceDefaults.colors(
                containerColor = container,
                contentColor = foreground,
                focusedContainerColor = container,
                focusedContentColor = foreground,
                pressedContainerColor = container,
                pressedContentColor = foreground,
            ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = focusedScale),
        modifier = modifier,
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { content() }
    }
}

/** A round icon button, without a background until focused */
@Composable
fun CircleButton(
    @DrawableRes iconRes: Int,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = PlayerTheme.IconButtonSize,
    containerColor: Color = Color.Transparent,
) {
    RoundButton(onClick, modifier.size(size), containerColor, focusedScale = 1.08f) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = contentDescription,
            modifier = Modifier.size(size * .58f),
        )
    }
}

/**
 * Play/pause: the translucent surface of the capsule, a full white circle only while focused
 */
@Composable
fun PlayButton(
    showPlay: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    RoundButton(onClick, modifier.size(PlayerTheme.PlayButtonSize), PlayerTheme.ControlSurface, focusedScale = 1.1f) {
        Icon(
            painter = painterResource(if (showPlay) R.drawable.baseline_play_arrow_24 else R.drawable.baseline_pause_24),
            contentDescription = stringResource(R.string.player_play_pause),
            modifier = Modifier.size(28.dp),
        )
    }
}

/**
 * A button of the top row, showing its [label] below while focused
 */
@Composable
fun TopActionButton(
    @DrawableRes iconRes: Int,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var focused by remember { mutableStateOf(false) }
    Box {
        CircleButton(
            iconRes = iconRes,
            contentDescription = label,
            onClick = onClick,
            size = 42.dp,
            modifier = modifier.onFocusChanged { focused = it.isFocused },
        )
        if (focused) {
            FloatingLabel(label, Modifier.align(Alignment.BottomCenter).offset(y = 6.dp))
        }
    }
}

/** A label drawn below its anchor without taking any space in the layout */
@Composable
fun FloatingLabel(
    text: String,
    modifier: Modifier = Modifier,
) {
    val alpha = remember { Animatable(0f) }
    LaunchedEffect(Unit) { alpha.animateTo(1f, tween(PlayerTheme.LABEL_MS)) }
    Box(modifier = modifier.size(width = 0.dp, height = 0.dp).graphicsLayer { this.alpha = alpha.value }) {
        Text(
            text = text,
            color = PlayerTheme.Content,
            fontSize = PlayerTheme.CaptionSize,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.wrapContentSize(align = Alignment.TopCenter, unbounded = true),
        )
    }
}

/** A labelled action above the timeline, such as skipping the intro */
@Composable
fun OptionPill(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = ClickableSurfaceDefaults.shape(CircleShape),
        colors = playerButtonColors(PlayerTheme.SurfaceSoft),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.04f),
        modifier = modifier,
    ) {
        Text(
            text = text,
            fontSize = PlayerTheme.BodySize,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp),
        )
    }
}

fun formatTimecode(positionMs: Long): String = DateUtils.formatElapsedTime(positionMs.coerceAtLeast(0L) / 1000)

/** A read only progress bar */
@Composable
fun TimelineBar(
    progress: Float,
    modifier: Modifier = Modifier,
    bufferedProgress: Float = 0f,
    focused: Boolean = false,
) {
    val color = MaterialTheme.colorScheme.border
    Canvas(modifier.height(14.dp)) {
        // Focus is shown only by the thickness: there is no thumb
        val barHeight = (if (focused) 8.dp else 4.dp).toPx()
        val top = (size.height - barHeight) / 2
        val radius = CornerRadius(barHeight / 2)

        fun bar(
            fraction: Float,
            barColor: Color,
        ) {
            val width = size.width * if (fraction.isNaN()) 0f else fraction.coerceIn(0f, 1f)
            drawRoundRect(barColor, Offset(0f, top), Size(width, barHeight), radius)
        }
        bar(1f, Color.White.copy(alpha = .35f))
        bar(bufferedProgress, Color.White.copy(alpha = .6f))
        // No thumb/playhead, on purpose: the end of the colored part is the position.
        // Keep it this way, see docs/PLAYBACK_UI.md
        bar(progress, color)
    }
}

/**
 * Position, progress bar & remaining time. Always left to right, like the D-Pad seeking
 *
 * [leading] is placed before the position, such as the play button
 */
@Composable
fun TimelineRow(
    positionMs: Long,
    durationMs: Long,
    modifier: Modifier = Modifier,
    bufferedMs: Long = 0L,
    focused: Boolean = false,
    barModifier: Modifier = Modifier,
    leading: @Composable () -> Unit = {},
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(
            modifier = modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            leading()
            val duration = durationMs.coerceAtLeast(0L)
            Text(text = formatTimecode(positionMs), color = Color.White, fontSize = 15.sp)
            TimelineBar(
                progress = if (duration > 0) (positionMs.toDouble() / duration).toFloat() else 0f,
                bufferedProgress = if (duration > 0) (bufferedMs.toDouble() / duration).toFloat() else 0f,
                focused = focused,
                modifier = barModifier.weight(1f),
            )
            Text(
                text = if (duration > 0) formatTimecode(duration - positionMs) else "--:--",
                color = Color.White,
                fontSize = 15.sp,
            )
        }
    }
}
