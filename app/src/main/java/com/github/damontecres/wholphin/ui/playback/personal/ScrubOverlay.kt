package com.github.damontecres.wholphin.ui.playback.personal

/*
 * Wholphin-Personal: the Thumbnail Filmstrip shown while scrubbing. See docs/PLAYBACK_UI.md
 */

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.toBitmap
import org.jellyfin.sdk.model.api.TrickplayInfoDto
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sign
import coil3.size.Size as CoilSize

/** Width of a thumbnail relative to the screen */
private const val THUMBNAIL_WIDTH_FRACTION = .25f

/** Thumbnails considered on each side of the selected one */
private const val VISIBLE_EACH_SIDE = 3

/** Where a trickplay thumbnail lives: the sheet (image) and the tile within it */
internal data class TrickplayTile(
    val sheet: Int,
    val column: Int,
    val row: Int,
)

internal fun trickplayTile(
    positionMs: Long,
    info: TrickplayInfoDto,
): TrickplayTile {
    val last = (info.thumbnailCount - 1).coerceAtLeast(0)
    val thumbnail = (positionMs / info.interval.coerceAtLeast(1)).toInt().coerceIn(0, last)
    val perSheet = (info.tileWidth * info.tileHeight).coerceAtLeast(1)
    val tile = thumbnail % perSheet
    return TrickplayTile(thumbnail / perSheet, tile % info.tileWidth, tile / info.tileWidth)
}

/**
 * Loads the trickplay sheets in [sheets], keeping only those in memory
 *
 * Every thumbnail is drawn from the same few bitmaps, so moving along the strip does not reload or flicker
 */
@Composable
private fun rememberTrickplaySheets(
    sheets: List<Int>,
    urlFor: (Int) -> String?,
): Map<Int, ImageBitmap> {
    val context = LocalContext.current
    val loaded = remember { mutableStateMapOf<Int, ImageBitmap>() }
    LaunchedEffect(sheets) {
        loaded.keys.retainAll(sheets.toSet())
        sheets.filterNot { it in loaded }.forEach { sheet ->
            val url = urlFor(sheet) ?: return@forEach
            val request =
                ImageRequest
                    .Builder(context)
                    .data(url)
                    .size(CoilSize.ORIGINAL)
                    .build()
            val result = context.imageLoader.execute(request)
            if (result is SuccessResult) loaded[sheet] = result.image.toBitmap().asImageBitmap()
        }
    }
    return loaded
}

@Composable
private fun ThumbnailFilmstrip(
    scrubState: ScrubState,
    info: TrickplayInfoDto,
    urlFor: (Int) -> String?,
    modifier: Modifier = Modifier,
) {
    val index = scrubState.index
    val stepMs = scrubState.stepMs
    val maxIndex = scrubState.maxIndex
    val sheets =
        remember(index, info) {
            // Visible thumbnails first, then a margin for the next moves
            listOf(0, -VISIBLE_EACH_SIDE, VISIBLE_EACH_SIDE, -VISIBLE_EACH_SIDE * 4, VISIBLE_EACH_SIDE * 4)
                .map { trickplayTile((index + it).coerceIn(0, maxIndex) * stepMs, info).sheet }
                .distinct()
        }
    val bitmaps = rememberTrickplaySheets(sheets, urlFor)

    val center = remember { Animatable(index.toFloat()) }
    LaunchedEffect(index) {
        // Do not scroll across far away thumbnails after a big jump
        if (abs(index - center.value) > VISIBLE_EACH_SIDE) {
            center.snapTo(index - VISIBLE_EACH_SIDE * sign(index - center.value))
        }
        center.animateTo(index.toFloat(), tween(SCRUB_REPEAT_THROTTLE_MS.toInt(), easing = LinearEasing))
    }

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val height = maxWidth * THUMBNAIL_WIDTH_FRACTION * (info.height.toFloat() / info.width.coerceAtLeast(1))
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(height),
        ) {
            val width = size.width * THUMBNAIL_WIDTH_FRACTION
            val gap = 4.dp.toPx()
            val radius = CornerRadius(8.dp.toPx())
            // Read while drawing so that scrolling does not recompose
            val current = center.value
            val first = (floor(current).toInt() - VISIBLE_EACH_SIDE).coerceAtLeast(0)
            val last = (floor(current).toInt() + VISIBLE_EACH_SIDE).coerceAtMost(maxIndex)
            for (i in first..last) {
                val left = (size.width - width) / 2 + (i - current) * (width + gap)
                if (left + width < 0 || left > size.width) continue
                val tile = trickplayTile(i * stepMs, info)
                val bitmap = bitmaps[tile.sheet]
                val path = Path().apply { addRoundRect(RoundRect(left, 0f, left + width, size.height, radius)) }
                clipPath(path) {
                    drawRect(Color(0xFF202020), Offset(left, 0f), Size(width, size.height))
                    if (bitmap != null) {
                        val scale = bitmap.width / (info.width * info.tileWidth).toFloat()
                        val tileWidth = info.width * scale
                        val tileHeight = info.height * scale
                        drawImage(
                            image = bitmap,
                            srcOffset = IntOffset((tile.column * tileWidth).roundToInt(), (tile.row * tileHeight).roundToInt()),
                            srcSize = IntSize(tileWidth.roundToInt(), tileHeight.roundToInt()),
                            dstOffset = IntOffset(left.roundToInt(), 0),
                            dstSize = IntSize(width.roundToInt(), size.height.roundToInt()),
                        )
                    }
                }
            }
            // The selection frame stays in the center, the strip scrolls below it
            drawRoundRect(
                color = Color.White,
                topLeft = Offset((size.width - width) / 2, 0f),
                size = Size(width, size.height),
                cornerRadius = radius,
                style = Stroke(3.dp.toPx()),
            )
        }
    }
}

/**
 * Filmstrip & timeline of the preview position. Without trickplay images, only the timeline is shown
 */
@Composable
fun ScrubOverlay(
    scrubState: ScrubState,
    trickplayInfo: TrickplayInfoDto?,
    trickplayUrlFor: (Int) -> String?,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier =
            modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(.45f to Color.Transparent, 1f to Color.Black.copy(alpha = .85f)))
                .testTag("scrub_overlay"),
    ) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            Column(
                verticalArrangement = Arrangement.spacedBy(24.dp),
                modifier =
                    Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = maxHeight * .17f),
            ) {
                if (trickplayInfo != null) {
                    ThumbnailFilmstrip(
                        scrubState = scrubState,
                        info = trickplayInfo,
                        urlFor = trickplayUrlFor,
                        modifier = Modifier.testTag("filmstrip"),
                    )
                }
                TimelineRow(
                    positionMs = scrubState.previewPositionMs,
                    durationMs = scrubState.durationMs,
                    modifier = Modifier.padding(horizontal = OverlayHorizontalPadding),
                )
            }
        }
    }
}
