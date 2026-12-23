package com.github.damontecres.wholphin.ui.playback.personal

import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import android.view.PixelCopy
import android.view.SurfaceView
import android.view.View
import android.view.ViewGroup
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.core.graphics.createBitmap
import com.github.damontecres.wholphin.ui.components.CircularProgress
import kotlinx.coroutines.suspendCancellableCoroutine
import timber.log.Timber
import java.util.UUID
import kotlin.coroutines.resume

/** The Up Next screen as it was, to cross fade from it to the next movie */
data class CrossfadeRequest(
    /** The last frame of the video being left, when it could be copied */
    val frame: ImageBitmap?,
    /** Where the video was, relative to the page */
    val videoBounds: Rect,
    /** The next item's preview & texts */
    val card: ImageBitmap?,
    val cardBounds: Rect,
    /** The item being left */
    val previousItemId: UUID?,
)

/**
 * A still of the whole Up Next screen which fades into the video of the next movie once it plays
 *
 * Videos are drawn by a SurfaceView with a single player, so two videos cannot be cross faded.
 *
 * @param ready whether the new video is showing frames
 */
@Composable
fun FilmCrossfade(
    request: CrossfadeRequest,
    ready: () -> Boolean,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val opacity = remember { Animatable(1f) }
    var waiting by remember { mutableStateOf(false) }
    val currentReady by rememberUpdatedState(ready)
    LaunchedEffect(request) {
        awaitNextVideo({ currentReady() }) { waiting = it }
        opacity.animateTo(0f, tween(PlayerTheme.CROSSFADE_MS, easing = LinearEasing))
        onFinished()
    }
    Box(modifier.fillMaxSize().testTag("film_crossfade").graphicsLayer { alpha = opacity.value }) {
        Canvas(Modifier.fillMaxSize()) {
            drawRect(PlayerTheme.Stage)
            val video = request.videoBounds
            if (!video.isEmpty) {
                val corners = Path().apply { addRoundRect(RoundRect(video, CornerRadius(PlayerTheme.StageRadius.toPx()))) }
                clipPath(corners) {
                    drawRect(Color.Black, video.topLeft, video.size)
                    request.frame?.let {
                        drawImage(
                            it,
                            dstOffset = IntOffset(video.left.toInt(), video.top.toInt()),
                            dstSize = IntSize(video.width.toInt(), video.height.toInt()),
                        )
                    }
                }
            }
            request.card?.let { drawImage(it, Offset(request.cardBounds.left, request.cardBounds.top)) }
        }
        if (waiting) {
            CircularProgress(Modifier.align(Alignment.Center).size(40.dp))
        }
    }
}

/**
 * The picture currently on the video surface & its position within this view, null when there is none
 *
 * Only reads the surface, the player is not involved.
 */
suspend fun View.copyVideoFrame(): Pair<ImageBitmap?, Rect>? {
    val surface = findSurfaceView() ?: return null
    if (surface.width <= 0 || surface.height <= 0) return null
    val origin = IntArray(2).also { getLocationInWindow(it) }
    val location = IntArray(2).also { surface.getLocationInWindow(it) }
    val left = (location[0] - origin[0]).toFloat()
    val top = (location[1] - origin[1]).toFloat()
    val bounds = Rect(left, top, left + surface.width, top + surface.height)
    if (surface.holder.surface?.isValid != true) return null to bounds
    val bitmap = createBitmap(surface.width, surface.height, Bitmap.Config.ARGB_8888)
    val frame =
        try {
            suspendCancellableCoroutine<ImageBitmap?> { continuation ->
                PixelCopy.request(
                    surface,
                    bitmap,
                    { result -> continuation.resume(bitmap.takeIf { result == PixelCopy.SUCCESS }?.asImageBitmap()) },
                    Handler(Looper.getMainLooper()),
                )
            }
        } catch (ex: IllegalArgumentException) {
            Timber.w(ex, "Could not copy the video frame")
            null
        }
    return frame to bounds
}

private fun View.findSurfaceView(): SurfaceView? =
    when (this) {
        is SurfaceView -> this
        is ViewGroup -> (0 until childCount).firstNotNullOfOrNull { getChildAt(it).findSurfaceView() }
        else -> null
    }
