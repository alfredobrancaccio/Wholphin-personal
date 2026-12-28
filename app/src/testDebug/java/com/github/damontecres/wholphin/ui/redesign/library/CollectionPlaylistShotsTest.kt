package com.github.damontecres.wholphin.ui.redesign.library

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.SurfaceDefaults
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.annotation.DelicateCoilApi
import coil3.asImage
import coil3.decode.DataSource
import coil3.intercept.Interceptor
import coil3.request.SuccessResult
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.preferences.AppPreferences
import com.github.damontecres.wholphin.preferences.UserPreferences
import com.github.damontecres.wholphin.services.ImageUrlService
import com.github.damontecres.wholphin.services.MusicServiceState
import com.github.damontecres.wholphin.ui.LocalImageUrlService
import com.github.damontecres.wholphin.ui.components.CollectionFolderState
import com.github.damontecres.wholphin.ui.components.CollectionFolderViewModel
import com.github.damontecres.wholphin.ui.components.ViewOptions
import com.github.damontecres.wholphin.ui.components.ViewOptionsType
import com.github.damontecres.wholphin.ui.data.SortAndDirection
import com.github.damontecres.wholphin.ui.detail.PlaylistDetailsState
import com.github.damontecres.wholphin.ui.detail.PlaylistViewModel
import com.github.damontecres.wholphin.ui.detail.collection.CollectionState
import com.github.damontecres.wholphin.ui.detail.collection.CollectionViewModel
import com.github.damontecres.wholphin.ui.main.settings.MoveDirection
import com.github.damontecres.wholphin.ui.nav.Destination
import com.github.damontecres.wholphin.ui.redesign.NewLook
import com.github.damontecres.wholphin.ui.redesign.menu.pagePadding
import com.github.damontecres.wholphin.ui.theme.WholphinTheme
import com.github.damontecres.wholphin.ui.util.StringStringProvider
import com.github.damontecres.wholphin.util.DataLoadingState
import com.github.damontecres.wholphin.util.HomeRowLoadingState
import com.github.damontecres.wholphin.util.LoadingState
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import java.io.File
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import org.jellyfin.sdk.model.api.BaseItemDto
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.ImageType
import org.jellyfin.sdk.model.api.ItemSortBy
import org.jellyfin.sdk.model.api.MediaType
import org.jellyfin.sdk.model.api.SortOrder
import org.jellyfin.sdk.model.api.UserItemDataDto
import org.junit.After
import org.junit.Assume.assumeNotNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog

/** Screenshots & a film of the new collection & playlist pages, saved when LIBRARY_SHOTS names a folder */
@OptIn(ExperimentalTestApi::class, DelicateCoilApi::class)
@Config(sdk = [34], qualifiers = "it-w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@RunWith(RobolectricTestRunner::class)
class CollectionPlaylistShotsTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private val folder = System.getenv("LIBRARY_SHOTS")

    @Before
    fun images() {
        SingletonImageLoader.setUnsafe(
            ImageLoader
                .Builder(ApplicationProvider.getApplicationContext())
                .components {
                    add(
                        Interceptor { chain ->
                            SuccessResult(artwork(chain.request.data.toString()).asImage(), chain.request, DataSource.MEMORY)
                        },
                    )
                }.build(),
        )
    }

    @After
    fun reset() {
        SingletonImageLoader.reset()
    }

    private fun artwork(url: String): Bitmap {
        val (width, height) = if ("wide" in url) 320 to 180 else 200 to 300
        val colors = listOf(0xFF2B5876, 0xFF4E4376, 0xFF134E5E, 0xFF71B280, 0xFF603813, 0xFFB29F94)
        val start = (url.hashCode().mod(3)) * 2
        return Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).also {
            Canvas(it).drawPaint(
                Paint().apply {
                    shader =
                        LinearGradient(
                            0f,
                            0f,
                            width.toFloat(),
                            height.toFloat(),
                            colors[start].toInt(),
                            colors[start + 1].toInt(),
                            Shader.TileMode.CLAMP,
                        )
                },
            )
        }
    }

    private val imageUrlService =
        mockk<ImageUrlService>(relaxed = true) {
            every { getItemImageUrl(any<BaseItem>(), any(), any(), any(), any()) } answers {
                val shape = if (secondArg<ImageType>() == ImageType.PRIMARY) "tall" else "wide"
                "$shape/${firstArg<BaseItem>().id}"
            }
        }

    private val titles =
        listOf(
            "La città sospesa",
            "Il faro di ponente",
            "Ritorno a Valdora",
            "Cenere e sale",
            "L'ultima estate",
            "Sotto la neve",
            "Il cartografo",
            "Notte bianca",
        )

    private fun item(
        index: Int,
        type: BaseItemKind = BaseItemKind.MOVIE,
    ): BaseItem {
        val id = UUID(0, index.toLong())
        return BaseItem(
            BaseItemDto(
                id = id,
                type = type,
                name = titles[index % titles.size],
                productionYear = 1998 + index % 27,
                runTimeTicks = (80L + index % 40) * 600_000_000,
                overview = "Una trama di esempio: il racconto in alto segue la scheda con il focus.",
                userData =
                    UserItemDataDto(
                        playbackPositionTicks = 0,
                        playCount = 0,
                        isFavorite = index == 2,
                        played = index == 4,
                        key = "$index",
                        itemId = id,
                    ),
            ),
        )
    }

    private val collectionItem =
        BaseItem(
            BaseItemDto(
                id = UUID(3, 0),
                type = BaseItemKind.BOX_SET,
                name = "La saga del faro",
                genres = listOf("Avventura", "Drammatico"),
                taglines = listOf("Una luce per ogni marea"),
                overview =
                    "Una raccolta di esempio, con la sua trama: tre generazioni di guardiani, " +
                        "una costa che cambia e un archivio di mappe da ritrovare.",
            ),
        )

    private val collectionState =
        MutableStateFlow(
            CollectionState(
                loadingState = LoadingState.Success,
                collection = collectionItem,
                separateItems =
                    mapOf(
                        BaseItemKind.MOVIE to
                            HomeRowLoadingState.Success(StringStringProvider(""), List(8) { item(it) }, showViewMore = false),
                        BaseItemKind.SERIES to
                            HomeRowLoadingState.Success(
                                StringStringProvider(""),
                                List(5) { item(20 + it, BaseItemKind.SERIES) },
                                showViewMore = false,
                            ),
                    ),
                items = List(24) { item(it) },
            ),
        )

    private val playlistItems = mutableStateListOf<BaseItem?>().apply { addAll(List(8) { item(it) }) }

    private fun showCollection() {
        val viewModel =
            mockk<CollectionViewModel>(relaxed = true).also { viewModel ->
                every { viewModel.state } returns collectionState
                every { viewModel.changeViewOptions(any()) } answers {
                    collectionState.value = collectionState.value.copy(viewOptions = firstArg())
                }
            }
        show(pagePadding(Destination.MediaItem(collectionItem.id, BaseItemKind.BOX_SET))) {
            CollectionPage(
                preferences = preferences,
                itemId = collectionItem.id,
                viewModel = viewModel,
                menu = { _, _ -> },
                addToPlaylist = mockk(relaxed = true),
                playlists = {},
            )
        }
    }

    private fun showPlaylist() {
        val flow =
            MutableStateFlow(
                CollectionFolderState(
                    item =
                        DataLoadingState.Success(
                            BaseItem(BaseItemDto(id = UUID(4, 0), type = BaseItemKind.PLAYLIST, name = "Serata film")),
                        ),
                    items = DataLoadingState.Success(playlistItems),
                    backgroundLoading = LoadingState.Success,
                    sortAndDirection = SortAndDirection(ItemSortBy.DEFAULT, SortOrder.ASCENDING),
                    viewOptions = ViewOptions(spacing = 0, showDetails = true, type = ViewOptionsType.LIST),
                ),
            )
        val collectionViewModel = mockk<CollectionFolderViewModel>(relaxed = true) { every { state } returns flow }
        val viewModel =
            mockk<PlaylistViewModel>(relaxed = true).also { viewModel ->
                every { viewModel.state } returns MutableStateFlow(PlaylistDetailsState(mediaType = MediaType.VIDEO, canEdit = true))
                every { viewModel.musicState } returns MutableStateFlow(MusicServiceState.EMPTY)
                val index = slot<Int>()
                val direction = slot<MoveDirection>()
                every { viewModel.onMoveItem(capture(index), any(), capture(direction)) } answers {
                    val other = index.captured + if (direction.captured == MoveDirection.UP) -1 else 1
                    val moved = playlistItems[index.captured]
                    playlistItems[index.captured] = playlistItems[other]
                    playlistItems[other] = moved
                }
            }
        show(PaddingValues(0.dp)) {
            VideoPlaylistPage(
                preferences = preferences,
                destination = Destination.MediaItem(UUID(4, 0), BaseItemKind.PLAYLIST),
                collectionViewModel = collectionViewModel,
                viewModel = viewModel,
                menu = { _, _ -> },
                addToPlaylist = mockk(relaxed = true),
                playlists = {},
                pageMenu = {},
            )
        }
    }

    private val preferences = UserPreferences(AppPreferences.getDefaultInstance(), null)

    /** [room] is what the menu leaves at the sides of the page: none for a collection */
    private fun show(
        room: PaddingValues,
        page: @Composable () -> Unit,
    ) {
        composeTestRule.setContent {
            CompositionLocalProvider(LocalImageUrlService provides imageUrlService) {
                WholphinTheme {
                    NewLook {
                        // The app's surface gives the text its color
                        Surface(
                            shape = RectangleShape,
                            colors = SurfaceDefaults.colors(MaterialTheme.colorScheme.background),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            Box(Modifier.padding(room)) { page() }
                        }
                    }
                }
            }
        }
        settle()
    }

    private fun settle() {
        composeTestRule.waitForIdle()
        composeTestRule.mainClock.advanceTimeBy(1000)
        composeTestRule.waitForIdle()
    }

    private fun send(key: Key) {
        val focused = composeTestRule.onAllNodes(isFocused())
        focused[focused.fetchSemanticsNodes().size - 1].performKeyInput { pressKey(key) }
    }

    private fun press(
        key: Key,
        times: Int = 1,
    ) = repeat(times) {
        send(key)
        settle()
    }

    /** The page, with the panel's window over it when there is one */
    private fun picture(): Bitmap {
        val page =
            composeTestRule
                .onAllNodes(isRoot())[0]
                .captureToImage()
                .asAndroidBitmap()
                .copy(Bitmap.Config.ARGB_8888, true)
        ShadowDialog
            .getLatestDialog()
            ?.takeIf { it.isShowing }
            ?.window
            ?.decorView
            ?.let { it.draw(Canvas(page)) }
        return page
    }

    private fun save(name: String) {
        File(folder, "$name.png").outputStream().use { picture().compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun focused(tag: String) =
        composeTestRule
            .onAllNodesWithTag(tag)
            .fetchSemanticsNodes()
            .any { it.config.getOrElse(SemanticsProperties.Focused) { false } }

    private fun moveTo(
        tag: String,
        key: Key,
    ) {
        var steps = 0
        while (steps++ < 10 && !focused(tag)) press(key)
        check(focused(tag)) { tag }
    }

    @Test
    fun collectionScreenshot() {
        assumeNotNull(folder)
        showCollection()
        save("10_raccolta")
    }

    @Test
    fun collectionRowsAndGridScreenshots() {
        assumeNotNull(folder)
        showCollection()
        press(Key.DirectionDown)
        if (!focused("card_type_MOVIE_0")) press(Key.DirectionDown)
        press(Key.DirectionRight)
        save("11_raccolta_riga")
        press(Key.DirectionUp)
        moveTo("key_view", Key.DirectionRight)
        press(Key.DirectionCenter)
        save("12_raccolta_vista")
        press(Key.DirectionCenter)
        press(Key.Back)
        moveTo("key_play", Key.DirectionLeft)
        save("13_raccolta_griglia_comandi")
        press(Key.DirectionDown)
        if (!focused("card_0")) press(Key.DirectionDown)
        press(Key.DirectionRight)
        save("14_raccolta_griglia")
    }

    @Test
    fun playlistScreenshots() {
        assumeNotNull(folder)
        showPlaylist()
        if (!focused("card_0")) press(Key.DirectionDown)
        save("15_playlist")
        press(Key.DirectionDown)
        moveTo("move_down_1", Key.DirectionRight)
        press(Key.DirectionCenter)
        save("16_playlist_spostamento")
    }

    /** Frames at 25 per second, to be joined with ffmpeg */
    @Test
    fun film() {
        assumeNotNull(folder)
        val frames = File(folder, "frames2").apply { mkdirs() }
        var frame = 0
        showPlaylist()
        press(Key.DirectionDown)

        fun record(millis: Int) {
            repeat(millis / 40) {
                composeTestRule.mainClock.advanceTimeBy(40)
                File(frames, "f%04d.png".format(frame++)).outputStream().use { picture().compress(Bitmap.CompressFormat.PNG, 100, it) }
            }
        }

        composeTestRule.mainClock.autoAdvance = false

        fun act(
            key: Key,
            millis: Int = 640,
        ) {
            send(key)
            record(millis)
        }
        record(800)
        act(Key.DirectionDown)
        act(Key.DirectionRight)
        act(Key.DirectionRight)
        act(Key.DirectionCenter, 1000)
        act(Key.DirectionCenter, 1000)
        act(Key.DirectionRight)
        act(Key.DirectionCenter, 1000)
        act(Key.DirectionLeft)
        act(Key.DirectionLeft)
        act(Key.DirectionLeft)
        act(Key.DirectionUp)
        act(Key.DirectionUp)
        act(Key.DirectionUp, 1000)
    }
}
