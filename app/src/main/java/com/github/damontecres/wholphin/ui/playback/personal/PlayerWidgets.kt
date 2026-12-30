package com.github.damontecres.wholphin.ui.playback.personal

/*
 * Wholphin-Personal: the building blocks of the playback overlay & Thumbnail Scrubbing. See personal/docs/PLAYBACK_UI.md
 */

import java.time.LocalDateTime
import java.time.Duration
import com.github.damontecres.wholphin.ui.redesign.livetv.LocalLiveNow
import com.github.damontecres.wholphin.ui.redesign.livetv.LiveNow
import com.github.damontecres.wholphin.ui.formatTime
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.layout.RowScope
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.LocalTextStyle
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.ui.redesign.AppText
import com.github.damontecres.wholphin.ui.redesign.MainKeySurface

internal val OverlayHorizontalPadding = PlayerTheme.ScreenPadding

/** A focused key does not grow: it turns white */
private const val FOCUS_SCALE = 1f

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
 * A key, square with round corners unless it has another [shape]: [containerColor] until focused, then white with a dark icon, with a soft transition
 */
@Composable
private fun KeyButton(
    onClick: () -> Unit,
    modifier: Modifier,
    containerColor: Color,
    shape: Shape = PlayerTheme.RowShape,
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
        shape = ClickableSurfaceDefaults.shape(shape),
        colors =
            ClickableSurfaceDefaults.colors(
                containerColor = container,
                contentColor = foreground,
                focusedContainerColor = container,
                focusedContentColor = foreground,
                pressedContainerColor = container,
                pressedContentColor = foreground,
            ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = FOCUS_SCALE),
        modifier = modifier,
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { content() }
    }
}

/** An icon button, without a background until focused */
@Composable
fun SquareButton(
    @DrawableRes iconRes: Int,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = PlayerTheme.IconButtonSize,
    containerColor: Color = Color.Transparent,
) {
    KeyButton(onClick, modifier.size(size), containerColor) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = contentDescription,
            modifier = Modifier.size(24.dp),
        )
    }
}

private val PlayShift = 1.dp

/**
 * Play/pause: a circle with the surface of the main keys, full white only while focused. It is a little
 * larger than the room it takes, so the timeline beside it is where it would be
 */
@Composable
fun PlayButton(
    showPlay: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(Modifier.size(PlayerTheme.PlayButtonSize)) {
        KeyButton(onClick, modifier.requiredSize(PlayerTheme.PlayButtonDiameter), MainKeySurface, CircleShape) {
            PlayIcon(showPlay)
        }
    }
}

@Composable
internal fun PlayIcon(
    showPlay: Boolean,
    tint: Color = LocalContentColor.current,
) {
    Icon(
        painter = painterResource(if (showPlay) R.drawable.baseline_play_arrow_24 else R.drawable.baseline_pause_24),
        contentDescription = stringResource(R.string.player_play_pause),
        tint = tint,
        // The weight of the triangle is on its left: this way it looks in the middle
        modifier =
            Modifier
                .offset(x = if (showPlay) PlayShift else 0.dp)
                .size(28.dp)
                .testTag(if (showPlay) "icon_play" else "icon_pause"),
    )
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
        SquareButton(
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
            fontSize = AppText.Note,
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
        shape = ClickableSurfaceDefaults.shape(PlayerTheme.RowShape),
        colors = playerButtonColors(MainKeySurface),
        scale = ClickableSurfaceDefaults.scale(focusedScale = FOCUS_SCALE),
        modifier = modifier,
    ) {
        Text(
            text = text,
            fontSize = AppText.Body,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp),
        )
    }
}

fun formatTimecode(positionMs: Long): String = DateUtils.formatElapsedTime(positionMs.coerceAtLeast(0L) / 1000)

/** The digits all have the same width, so the bar does not move with them */
private val TimeStyle = TextStyle(color = Color.White, fontSize = AppText.Body, lineHeight = AppText.BodyLine, fontFeatureSettings = "tnum")

/** A read only progress bar */
@Composable
fun TimelineBar(
    progress: Float,
    modifier: Modifier = Modifier,
    bufferedProgress: Float = 0f,
    focused: Boolean = false,
) {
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
        bar(1f, Color.White.copy(alpha = .25f))
        // Over the track: together about half as bright as what has been watched
        bar(bufferedProgress, Color.White.copy(alpha = .3f))
        // No thumb/playhead, on purpose: the end of the white part is the position.
        // Keep it this way, see personal/docs/PLAYBACK_UI.md
        bar(progress, Color.White)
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
            // A live channel: where the stream is says nothing, what is on air does
            val live = LocalLiveNow.current
            if (live != null) {
                LiveTimeline(live, focused, barModifier.weight(1f))
                return@Row
            }
            val duration = durationMs.coerceAtLeast(0L)
            Text(text = formatTimecode(positionMs), style = LocalTextStyle.current.merge(TimeStyle))
            TimelineBar(
                progress = if (duration > 0) (positionMs.toDouble() / duration).toFloat() else 0f,
                bufferedProgress = if (duration > 0) (bufferedMs.toDouble() / duration).toFloat() else 0f,
                focused = focused,
                modifier = barModifier.weight(1f),
            )
            Text(
                text = if (duration > 0) formatTimecode(duration - positionMs) else "--:--",
                style = LocalTextStyle.current.merge(TimeStyle),
            )
        }
    }
}

/** Wholphin-Personal: "Live", how far the program on air is & when it ends */
@Composable
private fun RowScope.LiveTimeline(
    live: LiveNow,
    focused: Boolean,
    modifier: Modifier,
) {
    val now = LocalDateTime.now()
    val start = live.start
    val end = live.end
    val progress =
        if (start != null && end != null && end.isAfter(start)) {
            (Duration.between(start, now).seconds.toFloat() / Duration.between(start, end).seconds).coerceIn(0f, 1f)
        } else {
            0f
        }
    Text(
        text = stringResource(R.string.personal_livetv_live),
        style = LocalTextStyle.current.merge(TimeStyle),
        modifier = Modifier.testTag("live_label"),
    )
    TimelineBar(progress = progress, bufferedProgress = 0f, focused = focused, modifier = modifier)
    if (end != null) {
        Text(text = formatTime(LocalContext.current, end), style = LocalTextStyle.current.merge(TimeStyle))
    }
}
