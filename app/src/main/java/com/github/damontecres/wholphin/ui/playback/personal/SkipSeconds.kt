package com.github.damontecres.wholphin.ui.playback.personal

/*
 * Wholphin-Personal: the seconds skipped with a short press. See personal/docs/PLAYBACK_UI.md
 */

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import kotlin.math.abs

/** How long it stays after the last press */
private const val SKIP_SECONDS_MS = 800

/** Part of that time between the lighting of one chevron and the next */
private const val CHEVRON_STEP = .18f
private const val CHEVRON_UNLIT = .3f

/** The total skipped, such as "+30 s", as read on screen */
internal fun skippedSecondsText(durationMs: Long): String = "${if (durationMs < 0) "−" else "+"}${abs(durationMs / 1000)} s"

/**
 * Three chevrons towards where the video went, lighting one after the other at every press, above the total
 *
 * @param onFinish called when it has been on screen long enough
 */
@Composable
internal fun SkipSeconds(
    durationMs: Long,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val backward = durationMs < 0
    val progress = remember { Animatable(0f) }
    LaunchedEffect(durationMs, onFinish) {
        progress.snapTo(0f)
        progress.animateTo(1f, tween(SKIP_SECONDS_MS, easing = LinearEasing))
        onFinish()
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.testTag("skip_seconds"),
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
                            val lit = ((progress.value - order * CHEVRON_STEP) / CHEVRON_STEP).coerceIn(0f, 1f)
                            val alpha = CHEVRON_UNLIT + (1f - CHEVRON_UNLIT) * lit
                            translate(left + i * (width + gap), top) {
                                drawPath(chevron, Color.Black.copy(alpha = .7f * alpha), style = edge)
                                drawPath(chevron, Color.White.copy(alpha = alpha), style = line)
                            }
                        }
                    }
                },
        )
        Text(
            text = skippedSecondsText(durationMs),
            color = PlayerTheme.Content,
            fontSize = 20.sp,
            fontWeight = FontWeight.SemiBold,
            style = TextStyle(shadow = Shadow(Color.Black.copy(alpha = .85f), Offset(0f, 2f), 12f)),
        )
    }
}
