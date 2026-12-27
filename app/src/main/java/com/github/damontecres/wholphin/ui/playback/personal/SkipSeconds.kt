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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.tv.material3.LocalTextStyle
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
private const val CHEVRON_UNLIT = .35f

/** As wide as the longest total: the chevrons stay where they are while it grows */
private val SkipWidth = 120.dp
private val EdgeRoom = 4.dp
private val ChevronLine = 2.75.dp

/** The shadow: lines wider & wider, each barely dark. Soft on every Android, where a blur needs the 12th */
private const val SHADOW_LINES = 6
private const val SHADOW_ALPHA = .1f

private fun Density.shadowLines(line: Dp = 0.dp): List<Stroke> =
    List(SHADOW_LINES) { Stroke((line + 1.dp + 1.1.dp * it).toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round) }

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
                    val height = 16.dp.toPx()
                    val step = 13.dp.toPx()
                    val left = (size.width - width - 2 * step) / 2
                    val top = (size.height - height) / 2
                    val chevrons =
                        List(3) { i ->
                            val x = left + i * step
                            Path().apply {
                                moveTo(if (backward) x + width else x, top)
                                lineTo(if (backward) x else x + width, top + height / 2)
                                lineTo(if (backward) x + width else x, top + height)
                            }
                        }
                    // One shadow for the three: it stays still while the light goes through them
                    val all = Path().apply { chevrons.forEach(::addPath) }
                    val line = Stroke(ChevronLine.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    val shadow = shadowLines(ChevronLine)
                    onDrawBehind {
                        shadow.forEach { drawPath(all, Color.Black.copy(alpha = SHADOW_ALPHA), style = it) }
                        chevrons.forEachIndexed { i, chevron ->
                            // The first one lit is the furthest from where the video is going
                            val lit = chevronLight(fade.waves.value, if (backward) 2 - i else i)
                            drawPath(chevron, Color.White.copy(alpha = CHEVRON_UNLIT + (1f - CHEVRON_UNLIT) * lit), style = line)
                        }
                    }
                },
        )
        Total(shown)
    }
}

@Composable
private fun Total(durationMs: Long) {
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    Text(
        text = skippedSecondsText(durationMs),
        color = PlayerTheme.Content,
        fontSize = AppText.Heading,
        fontWeight = FontWeight.SemiBold,
        softWrap = false,
        overflow = TextOverflow.Visible,
        // Digits all as wide: they do not move while the total grows
        style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
        onTextLayout = { layout = it },
        modifier =
            Modifier.drawWithCache {
                val shadow = shadowLines()
                onDrawBehind {
                    layout?.let { text -> shadow.forEach { drawText(text, Color.Black.copy(alpha = SHADOW_ALPHA), drawStyle = it) } }
                }
            },
    )
}
