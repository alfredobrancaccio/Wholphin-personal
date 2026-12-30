package com.github.damontecres.wholphin.ui.redesign.photos

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import androidx.test.core.app.ApplicationProvider
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.annotation.DelicateCoilApi
import coil3.asImage
import coil3.decode.DataSource
import coil3.intercept.Interceptor
import coil3.request.SuccessResult
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.data.model.VideoFilter
import com.github.damontecres.wholphin.ui.slideshow.ImageState
import org.jellyfin.sdk.model.DateTime
import org.jellyfin.sdk.model.api.BaseItemDto
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.MediaType
import java.util.UUID

/** An invented evening by the sea */
internal fun evening(
    width: Int,
    height: Int,
    seed: Int = 0,
): Bitmap {
    val skies = listOf(0xFF1D3557 to 0xFF8D7260, 0xFF134E5E to 0xFF71B280, 0xFF2B2A4C to 0xFFB31312)
    val (top, bottom) = skies[seed.mod(skies.size)]
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val w = width.toFloat()
    val h = height.toFloat()
    canvas.drawPaint(Paint().apply { shader = LinearGradient(0f, 0f, 0f, h * .7f, top.toInt(), bottom.toInt(), Shader.TileMode.CLAMP) })
    canvas.drawCircle(
        w * .64f,
        h * .54f,
        w * .2f,
        Paint().apply {
            shader = RadialGradient(w * .64f, h * .54f, w * .2f, 0xCCFFE3B0.toInt(), 0x00FFE3B0, Shader.TileMode.CLAMP)
        },
    )
    canvas.drawCircle(w * .64f, h * .54f, w * .044f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFE3B0.toInt() })

    fun hill(
        level: Float,
        color: Long,
    ) = canvas.drawPath(
        Path().apply {
            moveTo(0f, h * level)
            cubicTo(w * .2f, h * (level - .12f), w * .3f, h * (level + .08f), w * .5f, h * (level - .06f))
            cubicTo(w * .75f, h * (level - .22f), w * .85f, h * (level + .12f), w, h * (level - .08f))
            lineTo(w, h)
            lineTo(0f, h)
            close()
        },
        Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color.toInt() },
    )
    hill(.69f, 0xFF2C2740)
    hill(.84f, 0xFF0F1120)
    return bitmap
}

@OptIn(DelicateCoilApi::class)
internal fun fakeImages() {
    SingletonImageLoader.setUnsafe(
        ImageLoader
            .Builder(ApplicationProvider.getApplicationContext())
            .components {
                add(
                    Interceptor { chain ->
                        val url = chain.request.data.toString()
                        SuccessResult(evening(960, 540, url.hashCode()).asImage(), chain.request, DataSource.MEMORY)
                    },
                )
            }.build(),
    )
}

internal fun picture(
    type: MediaType = MediaType.PHOTO,
    title: String = "Tramonto al porto",
): ImageState {
    val item =
        BaseItem(
            BaseItemDto(
                id = UUID(0, 12),
                type = if (type == MediaType.VIDEO) BaseItemKind.VIDEO else BaseItemKind.PHOTO,
                mediaType = type,
                name = title,
                overview = "La barca rientra poco prima di cena.",
                premiereDate = DateTime.of(2025, 8, 12, 19, 30),
                width = 4032,
                height = 3024,
            ),
        )
    return ImageState(item, "photo/12", null, null)
}

internal open class FakeActions : PhotoActions {
    val calls = mutableListOf<String>()
    var filter: VideoFilter? = null
    var canMove = true

    override fun previous(): Boolean = canMove.also { calls += "previous" }

    override fun next(): Boolean = canMove.also { calls += "next" }

    override fun start() {
        calls += "start"
    }

    override fun stop() {
        calls += "stop"
    }

    override fun pause() {
        calls += "pause"
    }

    override fun unpause() {
        calls += "unpause"
    }

    override fun pulse() {}

    override fun hold() {}

    override fun playPauseVideo() {
        calls += "playPause"
    }

    override fun changeFilter(filter: VideoFilter) {
        this.filter = filter
    }

    override fun saveForImage() {
        calls += "saveImage"
    }

    override fun saveForAlbum() {
        calls += "saveAlbum"
    }
}
