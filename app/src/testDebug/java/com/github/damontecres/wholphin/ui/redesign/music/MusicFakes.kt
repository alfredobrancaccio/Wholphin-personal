package com.github.damontecres.wholphin.ui.redesign.music

/*
 * Made up music for the tests of the music pages: no server
 */

import android.graphics.Bitmap
import android.view.KeyEvent
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.test.core.app.ApplicationProvider
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.annotation.DelicateCoilApi
import coil3.asImage
import coil3.decode.DataSource
import coil3.intercept.Interceptor
import coil3.request.SuccessResult
import com.github.damontecres.wholphin.data.model.AudioItem
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.services.ImageUrlService
import com.github.damontecres.wholphin.ui.LocalImageUrlService
import com.github.damontecres.wholphin.ui.redesign.Stage
import com.github.damontecres.wholphin.ui.redesign.dialogs.LocalPanelWindows
import com.github.damontecres.wholphin.ui.redesign.scene
import com.github.damontecres.wholphin.ui.theme.WholphinTheme
import io.mockk.every
import io.mockk.mockk
import org.jellyfin.sdk.model.api.BaseItemDto
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.LyricLine
import org.jellyfin.sdk.model.api.UserItemDataDto
import java.util.UUID
import kotlin.time.Duration.Companion.seconds

@OptIn(DelicateCoilApi::class)
internal fun fakeImages() {
    SingletonImageLoader.setUnsafe(
        ImageLoader
            .Builder(ApplicationProvider.getApplicationContext())
            .components {
                add(
                    Interceptor { chain ->
                        SuccessResult(cover(chain.request.data.toString()).asImage(), chain.request, DataSource.MEMORY)
                    },
                )
            }.build(),
    )
}

private fun cover(name: String): Bitmap = scene(name, 400, 400)

internal val imageUrls =
    mockk<ImageUrlService>(relaxed = true) {
        every { getItemImageUrl(any<BaseItem>(), any(), any(), any(), any()) } answers { "cover/${firstArg<BaseItem>().id}" }
    }

@Composable
internal fun MusicStage(
    backdrop: String?,
    content: @Composable () -> Unit,
) {
    WholphinTheme {
        Stage(backdrop) {
            CompositionLocalProvider(
                LocalImageUrlService provides imageUrls,
                LocalPanelWindows provides true,
            ) { content() }
        }
    }
}

private fun item(
    number: Long,
    type: BaseItemKind,
    name: String,
    seconds: Int? = null,
    year: Int? = null,
) = BaseItem(
    BaseItemDto(
        id = UUID(number, type.ordinal.toLong()),
        type = type,
        name = name,
        indexNumber = number.toInt(),
        runTimeTicks = seconds?.let { it * 10_000_000L },
        productionYear = year,
        artists = listOf("I Fari del Nord"),
        userData =
            UserItemDataDto(
                playbackPositionTicks = 0,
                playCount = 0,
                isFavorite = false,
                played = false,
                key = "$number",
                itemId = UUID(number, 0),
            ),
    ),
)

private val songNames =
    listOf(
        "Marea lenta",
        "Lanterne",
        "La strada del sale",
        "Vento di scirocco",
        "Il molo vecchio",
        "Gabbiani",
        "Ritorno a riva",
        "Ultima luce",
    )

internal val songs = songNames.mapIndexed { i, name -> item(i + 1L, BaseItemKind.AUDIO, name, 221 - i * 7, 2019) }

internal val albums =
    listOf("Carte nautiche", "Inverno al porto", "Sale e vento", "La costa", "Notti di quiete", "Alta marea", "Bussola")
        .mapIndexed { i, name -> item(i + 20L, BaseItemKind.MUSIC_ALBUM, name, year = 2024 - i) }

internal val queue =
    songNames.mapIndexed { i, name ->
        AudioItem(
            key = i + 1L,
            id = UUID(i + 1L, 7),
            albumId = null,
            artistId = null,
            title = name,
            albumTitle = "Carte nautiche",
            artistNames = "I Fari del Nord",
            runtime = (221 - i * 7).seconds,
            imageUrl = "cover/nautiche",
            hasLyrics = true,
            playMethod = org.jellyfin.sdk.model.api.PlayMethod.DIRECT_PLAY,
        )
    }

internal val lyrics =
    listOf(
        "Parte la barca quando è ancora scuro",
        "e il faro conta piano",
        "le ore che mancano",
        "Marea lenta, portami a casa",
        "dove la luce resta",
        "accesa sul molo",
    ).mapIndexed { i, text -> LyricLine(text = text, start = i * 100_000_000L) }

/** The controls of the player, without the player: they stay until hidden */
internal class FakeControls : NowPlayingControls {
    override var visible by mutableStateOf(false)
        private set

    var kept = false
    val hiddenKeys = mutableListOf<Int>()

    override fun show() {
        visible = true
    }

    override fun hide() {
        visible = false
    }

    override fun pulse() = Unit

    override fun keep(open: Boolean) {
        kept = open
    }

    override fun onHiddenKey(event: androidx.compose.ui.input.key.KeyEvent): Boolean {
        if (event.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_BACK) return false
        hiddenKeys += event.nativeKeyEvent.keyCode
        show()
        return true
    }
}

@Composable
internal fun FakeBackdrop() {
    Image(scene("porto", 480, 270).asImageBitmap(), null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
}
