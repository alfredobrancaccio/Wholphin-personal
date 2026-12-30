package com.github.damontecres.wholphin.ui.redesign.photos

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.tv.material3.MaterialTheme
import coil3.SingletonImageLoader
import coil3.annotation.DelicateCoilApi
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.data.model.VideoFilter
import com.github.damontecres.wholphin.preferences.AppPreferences
import com.github.damontecres.wholphin.preferences.UserPreferences
import com.github.damontecres.wholphin.services.ImageUrlService
import com.github.damontecres.wholphin.ui.LocalImageUrlService
import com.github.damontecres.wholphin.ui.components.CollectionFolderState
import com.github.damontecres.wholphin.ui.components.CollectionFolderViewModel
import com.github.damontecres.wholphin.ui.components.ViewOptionsWide
import com.github.damontecres.wholphin.ui.data.SortAndDirection
import com.github.damontecres.wholphin.ui.redesign.NewLook
import com.github.damontecres.wholphin.ui.slideshow.ImageLoadingState
import com.github.damontecres.wholphin.ui.slideshow.ImageState
import com.github.damontecres.wholphin.ui.theme.WholphinTheme
import com.github.damontecres.wholphin.util.DataLoadingState
import com.github.damontecres.wholphin.util.LoadingState
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import org.jellyfin.sdk.model.api.BaseItemDto
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.ItemSortBy
import org.jellyfin.sdk.model.api.MediaType
import org.jellyfin.sdk.model.api.SortOrder
import org.junit.After
import org.junit.Assume.assumeNotNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.util.UUID

/** Screenshots of the photo pages, saved when PHOTOS_SHOTS names a folder */
@OptIn(ExperimentalTestApi::class, DelicateCoilApi::class)
@Config(sdk = [34], qualifiers = "it-w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@RunWith(RobolectricTestRunner::class)
class PhotosShotsTest {
    @get:Rule
    val rule = createComposeRule()

    private val folder = System.getenv("PHOTOS_SHOTS")

    @Before
    fun images() = fakeImages()

    @After
    fun reset() = SingletonImageLoader.reset()

    private fun settle() {
        rule.waitForIdle()
        rule.mainClock.advanceTimeBy(1500)
        rule.waitForIdle()
    }

    private fun press(
        key: Key,
        times: Int = 1,
    ) = repeat(times) {
        val focused = rule.onAllNodes(isFocused())
        focused[focused.fetchSemanticsNodes().size - 1].performKeyInput { pressKey(key) }
        settle()
    }

    private fun save(name: String) {
        File(folder, "$name.png").outputStream().use {
            rule
                .onAllNodes(isRoot())[0]
                .captureToImage()
                .asAndroidBitmap()
                .compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    private var filter by mutableStateOf(VideoFilter())

    private fun photo(image: ImageState) {
        val actions =
            object : FakeActions() {
                override fun changeFilter(filter: VideoFilter) {
                    this@PhotosShotsTest.filter = filter
                }
            }
        rule.setContent {
            WholphinTheme {
                NewLook {
                    PhotoScreen(
                        image = ImageLoadingState.Success(image),
                        position = 11,
                        count = 248,
                        filter = filter,
                        slideshowEnabled = false,
                        canSaveAlbum = true,
                        videoPaused = false,
                        actions = actions,
                        video = { _, _ -> },
                    )
                }
            }
        }
        settle()
    }

    @Test
    fun photoAndAdjust() {
        assumeNotNull(folder)
        filter = VideoFilter(saturation = 110)
        photo(picture())
        save("1_foto")
        press(Key.DirectionCenter)
        save("2_foto_comandi")
        press(Key.DirectionRight, 6)
        press(Key.DirectionCenter)
        save("3_foto_regola")
        press(Key.DirectionDown, 2)
        press(Key.DirectionCenter)
        save("4_foto_regola_rotella")
    }

    @Test
    fun video() {
        assumeNotNull(folder)
        photo(picture(MediaType.VIDEO, "Video al faro"))
        press(Key.DirectionCenter)
        press(Key.DirectionRight)
        save("5_video_comandi")
    }

    @Test
    fun album() {
        assumeNotNull(folder)
        val names = listOf("Mare", "Porto", "IMG_0412", "Video al faro", "Scogli", "La barca", "Cena", "Alba")
        val items =
            List(48) {
                val type =
                    when (it % 8) {
                        0 -> BaseItemKind.PHOTO_ALBUM
                        3 -> BaseItemKind.VIDEO
                        else -> BaseItemKind.PHOTO
                    }
                BaseItem(BaseItemDto(id = UUID(0, it.toLong()), type = type, name = names[it % names.size]))
            }
        val album = BaseItem(BaseItemDto(id = UUID(1, 0), type = BaseItemKind.PHOTO_ALBUM, name = "Vacanze 2025"))
        val viewModel =
            mockk<CollectionFolderViewModel>(relaxed = true) {
                every { state } returns
                    MutableStateFlow(
                        CollectionFolderState(
                            item = DataLoadingState.Success(album),
                            items = DataLoadingState.Success(items),
                            backgroundLoading = LoadingState.Success,
                            sortAndDirection = SortAndDirection(ItemSortBy.SORT_NAME, SortOrder.ASCENDING),
                            viewOptions = ViewOptionsWide,
                        ),
                    )
                every { position } returns 0
            }
        val urls =
            mockk<ImageUrlService>(relaxed = true) {
                every { getItemImageUrl(any<BaseItem>(), any(), any(), any(), any()) } answers {
                    "wide/${firstArg<BaseItem>().id}"
                }
            }
        rule.setContent {
            CompositionLocalProvider(LocalImageUrlService provides urls) {
                WholphinTheme {
                    NewLook {
                        Box(Modifier.background(MaterialTheme.colorScheme.background)) {
                            PhotoAlbumPage(
                                preferences = UserPreferences(AppPreferences.getDefaultInstance(), null),
                                itemId = album.id,
                                recursive = false,
                                viewModel = viewModel,
                                menu = {},
                            )
                        }
                    }
                }
            }
        }
        settle()
        press(Key.DirectionRight)
        save("6_album")
    }
}
