package com.github.damontecres.wholphin.ui.playback.personal

/*
 * Wholphin-Personal: what short presses of left & right show with the controls hidden, according to the "D-Pad seek bar
 * mode" preference. See personal/docs/PLAYBACK_UI.md
 */

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.github.damontecres.wholphin.preferences.DpadSeekMode
import com.github.damontecres.wholphin.ui.redesign.Veil
import org.jellyfin.sdk.model.api.TrickplayInfoDto
import kotlin.math.roundToInt

private const val BOTTOM_FRACTION = .17f
private val PreviewGap = 16.dp

/** The times beside the bar */
private val TimelineHeight = 22.dp

/** How far the seconds go up not to be under the preview, which passes there near both ends of the video */
internal fun seekPreviewLift(
    mode: DpadSeekMode,
    info: TrickplayInfoDto?,
    screen: DpSize,
): Dp {
    if (mode != DpadSeekMode.SEEKBAR_TRICKPLAY || info == null) return 0.dp
    val preview = screen.width * THUMBNAIL_WIDTH_FRACTION * (info.height.toFloat() / info.width.coerceAtLeast(1))
    val top = screen.height * (1f - BOTTOM_FRACTION) - TimelineHeight - PreviewGap - preview
    return (screen.height / 2 + SkipHeight / 2 + PreviewGap - top).coerceIn(0.dp, screen.height / 2 - SkipHeight)
}

/** Draws nothing for [DpadSeekMode.SEEKBAR_NONE] */
@Composable
internal fun DpadSeekPreview(
    mode: DpadSeekMode,
    positionMs: Long,
    durationMs: Long,
    trickplayInfo: TrickplayInfoDto?,
    sheets: Map<Int, ImageBitmap>,
    fade: SkipFade,
) {
    if (durationMs <= 0 || mode == DpadSeekMode.SEEKBAR_NONE) return
    val progress = (positionMs.toDouble() / durationMs).toFloat().coerceIn(0f, 1f)
    // Left to right in every language, like the timeline
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        // It comes & goes with the seconds
        Box(Modifier.fillMaxSize().fadesWith(fade)) {
            if (mode == DpadSeekMode.SEEKBAR_TRICKPLAY) {
                TrickplaySeek(positionMs, durationMs, progress, trickplayInfo, sheets)
            } else {
                MinimalSeek(progress)
            }
        }
    }
}

/** A thin line along the bottom edge of the screen */
@Composable
private fun MinimalSeek(progress: Float) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        Spacer(
            Modifier
                .fillMaxWidth()
                .height(3.dp)
                .testTag("dpad_seek_line")
                .drawBehind {
                    drawRect(Color.White.copy(alpha = .25f))
                    drawRect(Color.White, size = size.copy(width = size.width * progress))
                },
        )
    }
}

/** The timeline, with a single preview above the arrival position */
@Composable
private fun TrickplaySeek(
    positionMs: Long,
    durationMs: Long,
    progress: Float,
    info: TrickplayInfoDto?,
    sheets: Map<Int, ImageBitmap>,
) {
    // Where the bar is, between the two times
    var barLeft by remember { mutableFloatStateOf(0f) }
    var barWidth by remember { mutableFloatStateOf(0f) }
    var rowLeft by remember { mutableFloatStateOf(0f) }
    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(.45f to Color.Transparent, 1f to Veil.copy(alpha = .9f))),
    ) {
        val screenWidth = constraints.maxWidth
        val screenHeight = maxHeight
        val previewWidth = maxWidth * THUMBNAIL_WIDTH_FRACTION
        Column(
            verticalArrangement = Arrangement.spacedBy(PreviewGap),
            modifier =
                Modifier
                    .align(Alignment.BottomStart)
                    // The same place as while scrubbing
                    .padding(bottom = screenHeight * BOTTOM_FRACTION),
        ) {
            if (info != null) {
                val width = previewWidth
                val widthPx = with(LocalDensity.current) { width.toPx() }
                val marginPx = with(LocalDensity.current) { OverlayHorizontalPadding.toPx() }
                SinglePreview(
                    positionMs = positionMs,
                    info = info,
                    sheets = sheets,
                    modifier =
                        Modifier
                            .offset {
                                val center = rowLeft + barLeft + barWidth * progress
                                val max = (screenWidth - marginPx - widthPx).coerceAtLeast(marginPx)
                                IntOffset((center - widthPx / 2).coerceIn(marginPx, max).roundToInt(), 0)
                            }.width(width)
                            .height(width * (info.height.toFloat() / info.width.coerceAtLeast(1)))
                            .testTag("dpad_seek_preview"),
                )
            }
            TimelineRow(
                positionMs = positionMs,
                durationMs = durationMs,
                barModifier =
                    Modifier.onGloballyPositioned {
                        barLeft = it.boundsInParent().left
                        barWidth = it.size.width.toFloat()
                    },
                modifier =
                    Modifier
                        .padding(horizontal = OverlayHorizontalPadding)
                        .onGloballyPositioned { rowLeft = it.boundsInParent().left }
                        .testTag("dpad_seek_bar"),
            )
        }
    }
}

/** The thumbnail of [positionMs], with the corners of the filmstrip */
@Composable
private fun SinglePreview(
    positionMs: Long,
    info: TrickplayInfoDto,
    sheets: Map<Int, ImageBitmap>,
    modifier: Modifier,
) {
    // Shown while the sheet of the next one is not ready
    val last = remember { arrayOfNulls<Pair<ImageBitmap, TrickplayTile>>(1) }
    Spacer(
        modifier.drawWithCache {
            val radius = CornerRadius(PlayerTheme.StageRadius.toPx())
            val corners = Path().apply { addRoundRect(RoundRect(0f, 0f, size.width, size.height, radius)) }
            val drawnSize = IntSize(size.width.roundToInt(), size.height.roundToInt())
            onDrawBehind {
                val tile = trickplayTile(positionMs, info)
                sheets[tile.sheet]?.let { last[0] = it to tile }
                clipPath(corners) {
                    val shown = last[0]
                    if (shown == null) {
                        drawRect(Color(0xFF202020), size = Size(size.width, size.height))
                    } else {
                        drawTrickplayTile(shown.first, shown.second, info, drawnSize)
                    }
                }
            }
        },
    )
}
