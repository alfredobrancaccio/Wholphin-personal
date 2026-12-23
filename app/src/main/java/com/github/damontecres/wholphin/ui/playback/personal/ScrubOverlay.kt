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
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.toBitmap
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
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

/** Sheets of 100 thumbnails of 320x180 take about 23 MB each */
private const val MAX_SHEETS = 3

/** Scroll to the adjacent preview, and cross fade of the neighbours after a release */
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
 * Every thumbnail is drawn from the same few bitmaps, so moving along the strip does not reload or flicker
 */
@Composable
private fun rememberTrickplaySheets(
    sheets: () -> List<Int>,
    urlFor: (Int) -> String?,
): Map<Int, ImageBitmap> {
    val context = LocalContext.current
    val loaded = remember { mutableStateMapOf<Int, ImageBitmap>() }
    val currentSheets by rememberUpdatedState(sheets)
    val currentUrlFor by rememberUpdatedState(urlFor)
    LaunchedEffect(Unit) {
        // One job per sheet, so a change of the list does not restart the loading of the sheets staying in it
        val jobs = mutableMapOf<Int, Job>()
        snapshotFlow { currentSheets() }.distinctUntilChanged().collect { wanted ->
            jobs.keys.filterNot { it in wanted }.forEach { jobs.remove(it)?.cancel() }
            loaded.keys.retainAll(wanted.toSet())
            wanted.filterNot { it in loaded || jobs[it]?.isActive == true }.forEach { sheet ->
                jobs[sheet] =
                    launch {
                        val url = currentUrlFor(sheet) ?: return@launch
                        val request =
                            ImageRequest
                                .Builder(context)
                                .data(url)
                                .size(CoilSize.ORIGINAL)
                                // The sheets are large: only those kept here stay in memory
                                .memoryCachePolicy(CachePolicy.DISABLED)
                                .build()
                        val result = context.imageLoader.execute(request)
                        if (result is SuccessResult) loaded[sheet] = result.image.toBitmap().asImageBitmap()
                    }
            }
        }
    }
    return loaded
}

/**
 * The sheets to keep in memory, at most [MAX_SHEETS]: the one of the selected preview, then the others visible and
 * the one coming next in the direction of travel
 */
internal fun trickplaySheets(
    positionMs: Long,
    stepMs: Long,
    holding: Boolean?,
    info: TrickplayInfoDto,
): List<Int> {
    val spacing = if (holding == null) stepMs else scrubFastStepMs(stepMs)

    fun sheetAt(offsetMs: Long) = trickplayTile((positionMs + offsetMs).coerceAtLeast(0L), info).sheet
    val direction = if (holding == false) -1 else 1
    val reach = spacing * (if (holding == null) VISIBLE_EACH_SIDE else VISIBLE_EACH_SIDE - 1) * direction
    val current = sheetAt(0L)
    val lastSheet = trickplayTile(Long.MAX_VALUE / 2, info).sheet
    return listOf(
        current,
        sheetAt(reach),
        if (holding == null) sheetAt(reach * 4) else (current + direction).coerceIn(0, lastSheet),
        sheetAt(-reach),
    ).distinct().take(MAX_SHEETS)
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
    val bitmaps =
        rememberTrickplaySheets(
            sheets = { trickplaySheets(scrubState.previewPositionMs, stepMs, scrubState.holding, info) },
            urlFor = urlFor,
        )

    val center = remember { Animatable(index.toFloat()) }
    // From the previews of the fast scrolling to the adjacent ones, after a release
    val fade = remember { Animatable(1f) }
    var seenReleases by remember { mutableIntStateOf(scrubState.releases) }
    val releases = scrubState.releases
    LaunchedEffect(index, releases) {
        if (scrubState.holding != null) return@LaunchedEffect
        if (releases != seenReleases) {
            center.snapTo(index.toFloat())
            fade.snapTo(0f)
            seenReleases = releases
            fade.animateTo(1f, tween(RELEASE_FADE_MS))
        } else {
            fade.snapTo(1f)
            // Do not scroll across far away thumbnails after a big jump
            if (abs(index - center.value) > VISIBLE_EACH_SIDE) {
                center.snapTo(index - VISIBLE_EACH_SIDE * sign(index - center.value))
            }
            center.animateTo(index.toFloat(), tween(STEP_MS, easing = LinearEasing))
        }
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

            fun thumbnail(
                positionMs: Long,
                offset: Float,
                alpha: Float = 1f,
            ) {
                val left = (size.width - width) / 2 + offset * (width + gap)
                if (left + width < 0 || left > size.width) return
                val tile = trickplayTile(positionMs, info)
                val bitmap = bitmaps[tile.sheet]
                val path = Path().apply { addRoundRect(RoundRect(left, 0f, left + width, size.height, radius)) }
                clipPath(path) {
                    drawRect(Color(0xFF202020), Offset(left, 0f), Size(width, size.height), alpha = alpha)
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
                            alpha = alpha,
                        )
                    }
                }
            }
            // Read while drawing so that scrolling does not recompose
            val durationMs = scrubState.durationMs
            val fastStepMs = scrubFastStepMs(stepMs)
            if (scrubState.holding != null) {
                // Fewer previews, scrolling continuously with the position
                val current = scrubState.previewPositionMs / fastStepMs.toFloat()
                val last = ((durationMs - 1) / fastStepMs).toInt()
                val first = (floor(current).toInt() - VISIBLE_EACH_SIDE).coerceAtLeast(0)
                for (i in first..(floor(current).toInt() + VISIBLE_EACH_SIDE).coerceAtMost(last)) {
                    thumbnail(i * fastStepMs, i - current)
                }
            } else {
                // Right after a release, before the effect above has run
                val released = scrubState.releases != seenReleases
                val selected = scrubState.index
                val current = if (released) selected.toFloat() else center.value
                val alpha = if (released) 0f else fade.value
                if (alpha < 1f) {
                    val position = selected * stepMs
                    for (i in -VISIBLE_EACH_SIDE..VISIBLE_EACH_SIDE) {
                        val other = position + i * fastStepMs
                        if (i != 0 && other in 0L until durationMs) thumbnail(other, i.toFloat(), 1f - alpha)
                    }
                }
                val first = (floor(current).toInt() - VISIBLE_EACH_SIDE).coerceAtLeast(0)
                val last = (floor(current).toInt() + VISIBLE_EACH_SIDE).coerceAtMost(scrubState.maxIndex)
                for (i in first..last) {
                    thumbnail(i * stepMs, i - current, if (i == selected) 1f else alpha)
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
