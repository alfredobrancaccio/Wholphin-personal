package com.github.damontecres.wholphin.ui.redesign

/*
 * Wholphin-Personal redesign: a picture with the curve of the covers. It is not clipped to it: before
 * Android 9, as on the Fire TV Stick 4K, such a clip has jagged edges. The picture is the fill of the
 * shape, drawn with smooth edges & without a layer of its own
 */

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Shader
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.asAndroidColorFilter
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.IntSize
import coil3.BitmapImage
import coil3.compose.AsyncImage
import coil3.compose.AsyncImagePainter
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import com.github.damontecres.wholphin.ui.playback.personal.path
import kotlin.math.roundToInt

/** As [AsyncImage], with the curve of the covers around what is seen of the picture */
@Composable
fun CoverImage(
    model: Any?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Fit,
    alignment: Alignment = Alignment.Center,
    alpha: Float = 1f,
    onSuccess: ((AsyncImagePainter.State.Success) -> Unit)? = null,
    onError: ((AsyncImagePainter.State.Error) -> Unit)? = null,
) {
    val transform =
        remember(contentScale, alignment) {
            { state: AsyncImagePainter.State ->
                val bitmap = ((state as? AsyncImagePainter.State.Success)?.result?.image as? BitmapImage)?.bitmap
                if (bitmap == null) {
                    state
                } else {
                    (state as AsyncImagePainter.State.Success).copy(painter = CurvedPainter(bitmap, contentScale, alignment))
                }
            }
        }
    AsyncImage(
        model = model,
        contentDescription = contentDescription,
        modifier = modifier,
        transform = transform,
        onState = {
            when (it) {
                is AsyncImagePainter.State.Success -> onSuccess?.invoke(it)
                is AsyncImagePainter.State.Error -> onError?.invoke(it)
                else -> Unit
            }
        },
        alignment = alignment,
        contentScale = contentScale,
        alpha = alpha,
    )
}

/**
 * [bitmap] as [contentScale] & [alignment] put it in the room it is given, with the curve around the
 * part of it which is there. It has no size of its own: it is drawn over all of that room
 */
internal class CurvedPainter(
    private val bitmap: Bitmap,
    private val contentScale: ContentScale,
    private val alignment: Alignment,
) : Painter() {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val shader = BitmapShader(bitmap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
    private val matrix = Matrix()
    private var opacity = 1f
    private var filter: ColorFilter? = null

    override val intrinsicSize: Size get() = Size.Unspecified

    override fun applyAlpha(alpha: Float): Boolean {
        opacity = alpha
        return true
    }

    override fun applyColorFilter(colorFilter: ColorFilter?): Boolean {
        filter = colorFilter
        return true
    }

    override fun DrawScope.onDraw() {
        if (size.minDimension <= 0f) return
        val source = Size(bitmap.width.toFloat(), bitmap.height.toFloat())
        val scale = contentScale.computeScaleFactor(source, size)
        val width = source.width * scale.scaleX
        val height = source.height * scale.scaleY
        val at =
            alignment.align(
                IntSize(width.roundToInt(), height.roundToInt()),
                IntSize(size.width.roundToInt(), size.height.roundToInt()),
                layoutDirection,
            )
        val left = at.x.coerceAtLeast(0).toFloat()
        val top = at.y.coerceAtLeast(0).toFloat()
        val seen =
            Size(
                minOf(at.x + width, size.width) - left,
                minOf(at.y + height, size.height) - top,
            )
        if (seen.width <= 0f || seen.height <= 0f) return
        matrix.setScale(scale.scaleX, scale.scaleY)
        matrix.postTranslate(at.x - left, at.y - top)
        shader.setLocalMatrix(matrix)
        paint.shader = shader
        paint.alpha = (opacity * 255).roundToInt()
        paint.colorFilter = filter?.asAndroidColorFilter()
        val path = PlayerTheme.ImageShape.createOutline(seen, layoutDirection, this).path()
        translate(left, top) {
            drawIntoCanvas { it.nativeCanvas.drawPath(path.asAndroidPath(), paint) }
        }
    }
}
