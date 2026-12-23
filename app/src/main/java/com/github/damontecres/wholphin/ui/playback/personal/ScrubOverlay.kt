package com.github.damontecres.wholphin.ui.playback.personal

/*
 * Wholphin-Personal: the Thumbnail Filmstrip shown while scrubbing. See personal/docs/PLAYBACK_UI.md
 */

import android.graphics.Bitmap
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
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
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import coil3.BitmapImage
import coil3.Image
import coil3.imageLoader
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.request.bitmapConfig
import coil3.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jellyfin.sdk.model.api.TrickplayInfoDto
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sign
import coil3.size.Size as CoilSize

/** Width of a thumbnail relative to the screen */
private const val THUMBNAIL_WIDTH_FRACTION = .25f

/** Thumbnails considered on each side of the selected one */
internal const val VISIBLE_EACH_SIDE = 3

/** Sheets of 100 thumbnails of 320x180 take about 11 MB each, in RGB_565 */
private const val MAX_SHEETS = 3

/** Sheets no longer needed stay this long, while the filmstrip fades out */
private const val UNUSED_SHEETS_KEPT_MS = 1_000L

/** Opacity of the previews beside the selected one while a direction is held */
internal const val SCRUB_SIDE_ALPHA = .45f

/** Scroll to the adjacent preview after a single press, and the neighbours coming back after a release */
private const val STEP_MS = 120
private const val RELEASE_FADE_MS = 150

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
 * Every thumbnail is drawn from the same few bitmaps. They are decoded in RGB_565, half the memory, away from the main
 * thread & sent to the GPU before they are drawn.
 *
 * @param key the video the sheets belong to, everything is dropped when it changes
 */
@Composable
internal fun rememberTrickplaySheets(
    key: Any?,
    sheets: () -> List<Int>,
    urlFor: (Int) -> String?,
): Map<Int, ImageBitmap> {
    val context = LocalContext.current
    val loaded = remember(key) { mutableStateMapOf<Int, ImageBitmap>() }
    val currentSheets by rememberUpdatedState(sheets)
    val currentUrlFor by rememberUpdatedState(urlFor)
    LaunchedEffect(key) {
        // One job per sheet, so a change of the list does not restart the loading of the sheets staying in it
        val jobs = mutableMapOf<Int, Job>()
        snapshotFlow { currentSheets() }.distinctUntilChanged().collectLatest { wanted ->
            if (wanted.isEmpty()) delay(UNUSED_SHEETS_KEPT_MS)
            jobs.keys.filterNot { it in wanted }.forEach { jobs.remove(it)?.cancel() }
            loaded.keys.retainAll(wanted.toSet())
            wanted.filterNot { it in loaded || jobs[it]?.isActive == true }.forEach { sheet ->
                jobs[sheet] =
                    this@LaunchedEffect.launch {
                        val url = currentUrlFor(sheet) ?: return@launch
                        val request =
                            ImageRequest
                                .Builder(context)
                                .data(url)
                                .size(CoilSize.ORIGINAL)
                                .bitmapConfig(Bitmap.Config.RGB_565)
                                .allowHardware(false)
                                // The sheets are large: only those kept here stay in memory
                                .memoryCachePolicy(CachePolicy.DISABLED)
                                .build()
                        val result = context.imageLoader.execute(request)
                        if (result is SuccessResult) {
                            loaded[sheet] = withContext(Dispatchers.Default) { result.image.toSheet() }
                        }
                    }
            }
        }
    }
    return loaded
}

private fun Image.toSheet(): ImageBitmap {
    val decoded = (this as? BitmapImage)?.bitmap ?: toBitmap()
    // The decoder may not have followed the requested format
    val bitmap =
        if (decoded.config == Bitmap.Config.RGB_565) decoded else decoded.copy(Bitmap.Config.RGB_565, false) ?: decoded
    bitmap.prepareToDraw()
    return bitmap.asImageBitmap()
}

/**
 * The sheets to keep in memory, at most [MAX_SHEETS]: the one of the selected preview, the next one in the direction
 * of travel & the one of the neighbors left behind
 */
internal fun trickplaySheets(
    positionMs: Long,
    stepMs: Long,
    forward: Boolean,
    info: TrickplayInfoDto,
): List<Int> {
    val direction = if (forward) 1 else -1
    val current = trickplayTile(positionMs.coerceAtLeast(0L), info).sheet
    val lastSheet = trickplayTile(Long.MAX_VALUE / 2, info).sheet
    val behind = (positionMs - VISIBLE_EACH_SIDE * stepMs * direction).coerceAtLeast(0L)
    return listOf(
        current,
        (current + direction).coerceIn(0, lastSheet),
        trickplayTile(behind, info).sheet,
    ).distinct().take(MAX_SHEETS)
}

/**
 * Which preview is at the center, a fraction while scrolling to the adjacent one after a single press. While a direction
 * is held, and as soon as it is released, it is exactly the selected one: nothing moves horizontally
 */
internal fun filmstripCenter(
    holding: Boolean,
    released: Boolean,
    index: Int,
    scrolled: Float,
): Float = if (holding || released) index.toFloat() else scrolled

/** The previews to draw around [center] & their distance from it, in thumbnails */
internal inline fun forEachThumbnail(
    center: Float,
    maxIndex: Int,
    block: (index: Int, offset: Float) -> Unit,
) {
    val first = (floor(center).toInt() - VISIBLE_EACH_SIDE).coerceAtLeast(0)
    val last = (floor(center).toInt() + VISIBLE_EACH_SIDE).coerceAtMost(maxIndex)
    for (i in first..last) block(i, i - center)
}

@Composable
private fun ThumbnailFilmstrip(
    scrubState: ScrubState,
    info: TrickplayInfoDto,
    bitmaps: Map<Int, ImageBitmap>,
    modifier: Modifier = Modifier,
) {
    val center = remember { Animatable(scrubState.index.toFloat()) }
    val sides = remember { Animatable(if (scrubState.holding != null) SCRUB_SIDE_ALPHA else 1f) }
    var seenReleases by remember { mutableIntStateOf(scrubState.releases) }
    // Not read while composing: the preview changes many times a second while a direction is held
    LaunchedEffect(Unit) {
        snapshotFlow { Triple(scrubState.holding != null, scrubState.index, scrubState.releases) }
            .collectLatest { (holding, index, releases) ->
                if (holding) {
                    center.snapTo(index.toFloat())
                    sides.snapTo(SCRUB_SIDE_ALPHA)
                    return@collectLatest
                }
                if (releases != seenReleases) {
                    center.snapTo(index.toFloat())
                    seenReleases = releases
                }
                coroutineScope {
                    launch { sides.animateTo(1f, tween(RELEASE_FADE_MS)) }
                    // Do not scroll across far away thumbnails after a big jump
                    if (abs(index - center.value) > VISIBLE_EACH_SIDE) {
                        center.snapTo(index - VISIBLE_EACH_SIDE * sign(index - center.value))
                    }
                    center.animateTo(index.toFloat(), tween(STEP_MS, easing = LinearEasing))
                }
            }
    }
    // The last image drawn in each place, shown while the sheet of the next one is not ready
    val lastSheets = remember { arrayOfNulls<ImageBitmap>(2 * VISIBLE_EACH_SIDE + 1) }
    val lastTiles = remember { arrayOfNulls<TrickplayTile>(2 * VISIBLE_EACH_SIDE + 1) }

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val height = maxWidth * THUMBNAIL_WIDTH_FRACTION * (info.height.toFloat() / info.width.coerceAtLeast(1))
        Spacer(
            Modifier
                .fillMaxWidth()
                .height(height)
                .drawWithCache {
                    val width = size.width * THUMBNAIL_WIDTH_FRACTION
                    val gap = 4.dp.toPx()
                    val radius = CornerRadius(8.dp.toPx())
                    val thumbnailSize = Size(width, size.height)
                    val drawnSize = IntSize(width.roundToInt(), size.height.roundToInt())
                    // A single path for every thumbnail, moved into place: nothing is allocated while scrolling
                    val corners = Path().apply { addRoundRect(RoundRect(0f, 0f, width, size.height, radius)) }
                    val frame = Stroke(3.dp.toPx())
                    onDrawBehind {
                        // Read while drawing so that scrolling does not recompose
                        val holding = scrubState.holding != null
                        val released = scrubState.releases != seenReleases
                        val selected = scrubState.index
                        val current = filmstripCenter(holding, released, selected, center.value)
                        val sideAlpha = if (holding || released) SCRUB_SIDE_ALPHA else sides.value
                        forEachThumbnail(current, scrubState.maxIndex) { i, offset ->
                            val left = (size.width - width) / 2 + offset * (width + gap)
                            if (left + width >= 0 && left <= size.width) {
                                val alpha = if (i == selected) 1f else sideAlpha
                                val slot = i - floor(current).toInt() + VISIBLE_EACH_SIDE
                                var tile = trickplayTile(i * scrubState.stepMs, info)
                                var bitmap = bitmaps[tile.sheet]
                                if (bitmap != null) {
                                    lastSheets[slot] = bitmap
                                    lastTiles[slot] = tile
                                } else {
                                    bitmap = lastSheets[slot]
                                    tile = lastTiles[slot] ?: tile
                                }
                                translate(left = left) {
                                    clipPath(corners) {
                                        if (bitmap == null) {
                                            drawRect(Color(0xFF202020), size = thumbnailSize, alpha = alpha)
                                        } else {
                                            val scale = bitmap.width / (info.width * info.tileWidth).toFloat()
                                            val tileWidth = info.width * scale
                                            val tileHeight = info.height * scale
                                            drawImage(
                                                image = bitmap,
                                                srcOffset =
                                                    IntOffset(
                                                        (tile.column * tileWidth).roundToInt(),
                                                        (tile.row * tileHeight).roundToInt(),
                                                    ),
                                                srcSize = IntSize(tileWidth.roundToInt(), tileHeight.roundToInt()),
                                                dstSize = drawnSize,
                                                alpha = alpha,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        // The selection frame stays in the center
                        drawRoundRect(
                            color = Color.White,
                            topLeft = Offset((size.width - width) / 2, 0f),
                            size = thumbnailSize,
                            cornerRadius = radius,
                            style = frame,
                        )
                    }
                },
        )
    }
}

/**
 * Filmstrip & timeline of the preview position. Without trickplay images, only the timeline is shown
 */
@Composable
fun ScrubOverlay(
    scrubState: ScrubState,
    trickplayInfo: TrickplayInfoDto?,
    sheets: Map<Int, ImageBitmap>,
    modifier: Modifier = Modifier,
) {
    // Moves the held direction, with or without trickplay images
    val held = scrubState.holding != null
    LaunchedEffect(held) {
        while (held && scrubState.holding != null) withFrameNanos(scrubState::onFrame)
    }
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
                        bitmaps = sheets,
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
