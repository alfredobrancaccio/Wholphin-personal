package com.github.damontecres.wholphin.ui.playback.personal

/*
 * Wholphin-Personal: the seconds skipped with a short press. See personal/docs/PLAYBACK_UI.md
 */

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawStyle
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.ui.redesign.AppText
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.floor

/** How long it stays after the last press, the time it takes to fade included */
private const val SKIP_SECONDS_MS = 800
private const val SKIP_ENTER_MS = 120
private const val SKIP_EXIT_MS = 200

/** The chevrons light one after the other, then the wave rests until the next press */
private const val WAVE_MS = 440
private const val CHEVRON_STEP = .22f
private const val CHEVRON_WIDTH = .5f
private const val CHEVRON_UNLIT = .3f

/** As wide as the longest total: the chevrons stay where they are while it grows */
private val SkipWidth = 120.dp
private val EdgeRoom = 4.dp

/** Of the chevrons & the total, half of it is below the middle of the screen */
internal val SkipHeight = 60.dp

/**
 * How much is seen of the seconds, and of the line & the preview which go with them: they come & go as
 * one thing. Read while drawing only
 */
@Stable
internal class SkipFade {
    internal val alpha = Animatable(0f)

    /** Waves of the chevrons so far. It goes on from where it is, it never starts again */
    internal val waves = Animatable(0f)
}

internal fun Modifier.fadesWith(fade: SkipFade): Modifier = graphicsLayer { alpha = fade.alpha.value }

/** How lit a chevron is, from 0 to 1. In the first wave they come on, in the next ones the light dips & comes back */
internal fun chevronLight(
    waves: Float,
    order: Int,
): Float {
    val wave = floor(waves)
    val part = ((waves - wave - order * CHEVRON_STEP) / CHEVRON_WIDTH).coerceIn(0f, 1f)
    return if (wave == 0f) part else abs(2 * part - 1)
}

/** The total skipped, such as "+30 s", as read on screen */
internal fun skippedSecondsText(durationMs: Long): String = "${if (durationMs < 0) "−" else "+"}${abs(durationMs / 1000)} s"

/**
 * Three chevrons towards where the video went, with a light which goes through them at every press, above
 * the total. On the side of the screen of the direction: changing it, the other side leaves while this comes
 *
 * @param fade a new one each time it appears
 * @param onFinish called when it has been on screen long enough
 * @param lift how far above the middle of the screen, see [seekPreviewLift]
 */
@Composable
internal fun SkipSeconds(
    durationMs: Long,
    fade: SkipFade,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier,
    lift: Dp = 0.dp,
) {
    val finish by rememberUpdatedState(onFinish)
    LaunchedEffect(fade, durationMs) {
        launch { fade.alpha.animateTo(1f, tween(SKIP_ENTER_MS)) }
        launch {
            val now = fade.waves.value
            // Pressed again in the second half of a wave, one more follows it
            val to = floor(now) + if (now - floor(now) < .5f) 1f else 2f
            fade.waves.animateTo(to, tween(((to - now) * WAVE_MS).toInt(), easing = LinearEasing))
        }
        delay((SKIP_SECONDS_MS - SKIP_EXIT_MS).toLong())
        fade.alpha.animateTo(0f, tween(SKIP_EXIT_MS))
        finish()
    }
    val back = durationMs < 0
    Box(
        modifier
            .fillMaxSize()
            .fadesWith(fade)
            .padding(horizontal = 62.dp)
            .offset(y = -lift),
    ) {
        Side(durationMs.takeIf { back }, fade, Modifier.align(Alignment.CenterStart))
        Side(durationMs.takeIf { !back }, fade, Modifier.align(Alignment.CenterEnd))
    }
}

/** @param durationMs null while the direction is the other one: it leaves with the total it had */
@Composable
private fun Side(
    durationMs: Long?,
    fade: SkipFade,
    modifier: Modifier = Modifier,
) {
    val last = remember { longArrayOf(0L) }
    if (durationMs != null) last[0] = durationMs
    val shown = last[0]
    if (shown == 0L) return
    val here = remember { Animatable(1f) }
    LaunchedEffect(durationMs != null) {
        val to = if (durationMs != null) 1f else 0f
        here.animateTo(to, tween(SKIP_ENTER_MS))
    }
    val gone by remember { derivedStateOf { here.value == 0f } }
    if (gone && durationMs == null) return
    val backward = shown < 0
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier =
            modifier
                .width(SkipWidth)
                .graphicsLayer { alpha = here.value }
                // Room for the dark edge, which the layer would cut
                .padding(vertical = EdgeRoom)
                .then(if (durationMs != null) Modifier.testTag("skip_seconds") else Modifier.clearAndSetSemantics {}),
    ) {
        Spacer(
            Modifier
                .size(52.dp, 24.dp)
                .drawWithCache {
                    val width = 8.dp.toPx()
                    val height = 18.dp.toPx()
                    val gap = 8.dp.toPx()
                    val left = (size.width - 3 * width - 2 * gap) / 2
                    val top = (size.height - height) / 2
                    val chevron =
                        Path().apply {
                            moveTo(if (backward) width else 0f, 0f)
                            lineTo(if (backward) 0f else width, height / 2)
                            lineTo(if (backward) width else 0f, height)
                        }
                    val line = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    // A still dark edge, for bright pictures
                    val edge = Stroke(5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    onDrawBehind {
                        repeat(3) { i ->
                            // The first one lit is the furthest from where the video is going
                            val order = if (backward) 2 - i else i
                            val lit = chevronLight(fade.waves.value, order)
                            val alpha = CHEVRON_UNLIT + (1f - CHEVRON_UNLIT) * lit
                            translate(left + i * (width + gap), top) {
                                drawPath(chevron, Color.Black.copy(alpha = .7f * alpha), style = edge)
                                drawPath(chevron, Color.White.copy(alpha = alpha), style = line)
                            }
                        }
                    }
                },
        )
        // The same dark edge as the chevrons, not a shadow: it is cut at the edges of the text
        val edge = with(LocalDensity.current) { 3.dp.toPx() }
        Box {
            Total(shown, Color.Black.copy(alpha = .6f), Stroke(edge, join = StrokeJoin.Round), Modifier.clearAndSetSemantics {})
            Total(shown, PlayerTheme.Content, Fill)
        }
    }
}

@Composable
private fun Total(
    durationMs: Long,
    color: Color,
    drawStyle: DrawStyle,
    modifier: Modifier = Modifier,
) {
    Text(
        text = skippedSecondsText(durationMs),
        color = color,
        fontSize = AppText.Heading,
        fontWeight = FontWeight.SemiBold,
        softWrap = false,
        overflow = TextOverflow.Visible,
        // Digits all as wide: they do not move while the total grows
        style = TextStyle(drawStyle = drawStyle, fontFeatureSettings = "tnum"),
        modifier = modifier,
    )
}
