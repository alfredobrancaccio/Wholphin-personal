package com.github.damontecres.wholphin.ui.redesign.library

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Composer
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.CompositionTracer
import androidx.compose.runtime.InternalComposeTracingApi
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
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
import com.github.damontecres.wholphin.ui.detail.collection.CollectionViewOptions
import com.github.damontecres.wholphin.ui.main.settings.MoveDirection
import com.github.damontecres.wholphin.ui.nav.Destination
import com.github.damontecres.wholphin.ui.redesign.menu.pagePadding
import com.github.damontecres.wholphin.ui.theme.WholphinTheme
import com.github.damontecres.wholphin.ui.util.StringStringProvider
import com.github.damontecres.wholphin.util.DataLoadingState
import com.github.damontecres.wholphin.util.HomeRowLoadingState
import com.github.damontecres.wholphin.util.LoadingState
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.jellyfin.sdk.model.api.BaseItemDto
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.CollectionType
import org.jellyfin.sdk.model.api.ItemSortBy
import org.jellyfin.sdk.model.api.MediaType
import org.jellyfin.sdk.model.api.SortOrder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.UUID
import kotlin.random.Random

/** The new collection & playlist pages, with the remote */
@OptIn(ExperimentalTestApi::class)
@Config(sdk = [34], qualifiers = "it-w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@RunWith(RobolectricTestRunner::class)
class CollectionPlaylistTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private val calls = mutableListOf<String>()
    private val destinations = mutableListOf<Destination>()
    private val preferences = UserPreferences(AppPreferences.getDefaultInstance(), null)

    private fun item(
        index: Int,
        type: BaseItemKind = BaseItemKind.MOVIE,
    ) = BaseItem(
        BaseItemDto(id = UUID(0, index.toLong()), type = type, name = "Titolo $index", runTimeTicks = 72_000_000_000),
    )

    private val collectionItem = BaseItem(BaseItemDto(id = UUID(3, 0), type = BaseItemKind.BOX_SET, name = "Saga"))

    private fun rows(vararg types: Pair<BaseItemKind, List<BaseItem>>) =
        types.associate { (type, items) ->
            type to HomeRowLoadingState.Success(StringStringProvider(type.name), items, showViewMore = false)
        }

    private val collectionState =
        MutableStateFlow(
            CollectionState(
                loadingState = LoadingState.Success,
                collection = collectionItem,
                separateItems =
                    rows(
                        BaseItemKind.MOVIE to List(12) { item(it) },
                        BaseItemKind.EPISODE to List(3) { item(100 + it, BaseItemKind.EPISODE) },
                    ),
            ),
        )

    private fun collectionViewModel() =
        mockk<CollectionViewModel>(relaxed = true).also { viewModel ->
            every { viewModel.state } returns collectionState
            every { viewModel.navigateTo(any()) } answers { destinations += firstArg<Destination>() }
            every { viewModel.changeViewOptions(any()) } answers {
                val options = firstArg<CollectionViewOptions>()
                calls += "view"
                collectionState.value = collectionState.value.copy(viewOptions = options)
            }
            every { viewModel.changeFilter(any()) } answers {
                calls += "filter"
                // As the view model does: empty while the new results arrive
                collectionState.value =
                    collectionState.value.copy(
                        itemFilter = firstArg(),
                        loadingState = LoadingState.Loading,
                        separateItems = emptyMap(),
                        items = emptyList(),
                    )
            }
        }

    private fun content(block: @Composable () -> Unit): @Composable () -> Unit =
        {
            CompositionLocalProvider(LocalImageUrlService provides mockk<ImageUrlService>(relaxed = true)) {
                WholphinTheme {
                    Box(Modifier.background(MaterialTheme.colorScheme.background)) { block() }
                }
            }
        }

    private fun showCollection() {
        val viewModel = collectionViewModel()
        composeTestRule.setContent(content { Collection(viewModel) })
        settle()
    }

    @Composable
    private fun Collection(viewModel: CollectionViewModel) {
        CollectionPage(
            preferences = preferences,
            itemId = collectionItem.id,
            viewModel = viewModel,
            menu = { _, _ -> calls += "menu" },
            addToPlaylist = mockk(relaxed = true),
            playlists = {},
        )
    }

    private val playlistItems = mutableStateListOf<BaseItem?>().apply { addAll(List(5) { item(it) }) }
    private val playlistFlow =
        MutableStateFlow(
            CollectionFolderState(
                item = DataLoadingState.Success(BaseItem(BaseItemDto(id = UUID(4, 0), type = BaseItemKind.PLAYLIST, name = "Lista"))),
                items = DataLoadingState.Success(playlistItems),
                backgroundLoading = LoadingState.Success,
                sortAndDirection = SortAndDirection(ItemSortBy.DEFAULT, SortOrder.ASCENDING),
                viewOptions = ViewOptions(spacing = 0, type = ViewOptionsType.LIST),
            ),
        )
    private val playlistState = MutableStateFlow(PlaylistDetailsState(mediaType = MediaType.VIDEO, canEdit = true))

    private var answer: ((MediaType) -> Unit)? = null

    private fun showPlaylist() {
        val (collectionViewModel, viewModel) = playlistViewModels()
        composeTestRule.setContent(content { Playlist(collectionViewModel, viewModel) })
        settle()
    }

    private fun playlistViewModels(): Pair<CollectionFolderViewModel, PlaylistViewModel> {
        val collectionViewModel =
            mockk<CollectionFolderViewModel>(relaxed = true).also { viewModel ->
                every { viewModel.state } returns playlistFlow
                every { viewModel.navigateTo(any()) } answers { destinations += firstArg<Destination>() }
            }
        val viewModel =
            mockk<PlaylistViewModel>(relaxed = true).also { viewModel ->
                every { viewModel.state } returns playlistState
                every { viewModel.musicState } returns MutableStateFlow(MusicServiceState.EMPTY)
                val index = slot<Int>()
                val direction = slot<MoveDirection>()
                every { viewModel.onMoveItem(capture(index), any(), capture(direction)) } answers {
                    calls += "move ${index.captured} ${direction.captured}"
                    val other = index.captured + if (direction.captured == MoveDirection.UP) -1 else 1
                    val moved = playlistItems[index.captured]
                    playlistItems[index.captured] = playlistItems[other]
                    playlistItems[other] = moved
                }
            }
        return collectionViewModel to viewModel
    }

    @Composable
    private fun Playlist(
        collectionViewModel: CollectionFolderViewModel,
        viewModel: PlaylistViewModel,
    ) {
        VideoPlaylistPage(
            preferences = preferences,
            destination = Destination.MediaItem(UUID(4, 0), BaseItemKind.PLAYLIST),
            collectionViewModel = collectionViewModel,
            viewModel = viewModel,
            menu = { _, _ -> calls += "menu" },
            addToPlaylist = mockk(relaxed = true),
            playlists = {},
            pageMenu = {},
            // The app's dialog never stops measuring under Robolectric
            askType = { onConfirm, _ -> answer = onConfirm },
        )
    }

    private fun settle() {
        composeTestRule.waitForIdle()
        composeTestRule.mainClock.advanceTimeBy(1000)
        composeTestRule.waitForIdle()
    }

    private val keys =
        mapOf(
            "ok" to Key.DirectionCenter,
            "up" to Key.DirectionUp,
            "down" to Key.DirectionDown,
            "left" to Key.DirectionLeft,
            "right" to Key.DirectionRight,
            "back" to Key.Back,
            "play" to Key.MediaPlay,
        )

    private fun press(vararg names: String) =
        names.forEach { name ->
            composeTestRule.onAllNodes(isFocused()).let { focused ->
                focused[focused.fetchSemanticsNodes().size - 1].performKeyInput { pressKey(keys.getValue(name)) }
            }
            settle()
        }

    private fun count(tag: String) = composeTestRule.onAllNodesWithTag(tag).fetchSemanticsNodes().size

    private fun shown(text: String) = composeTestRule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()

    private fun focused(tag: String) = composeTestRule.onNodeWithTag(tag).assertIsFocused()

    private fun isOn(tag: String) = runCatching { focused(tag) }.isSuccess

    /** Right or left along a line until [tag] */
    private fun moveTo(tag: String) {
        repeat(8) { if (!isOn(tag)) press("right") }
        repeat(8) { if (!isOn(tag)) press("left") }
        focused(tag)
    }

    // Collection

    @Test
    fun theCommandsThenARowForEachType() {
        showCollection()
        focused("key_play")
        press("ok")
        assertTrue(destinations.last() is Destination.PlaybackList)
        press("down")
        if (!isOn("card_type_MOVIE_0")) press("down")
        focused("card_type_MOVIE_0")
        // Down in the rows the commands disappear, up brings them back
        assertEquals(1, count("controls_hidden"))
        press("ok")
        assertEquals(UUID(0, 0), (destinations.last() as Destination.MediaItem).itemId)
        press("down")
        focused("card_type_EPISODE_0")
        press("up", "up")
        assertEquals(1, count("controls"))
    }

    @Test
    fun everyCommandOfTheCollectionIsThere() {
        showCollection()
        listOf("key_play", "key_shuffle", "key_favorite", "key_filter", "key_sort", "key_view", "key_more").forEach {
            assertEquals(it, 1, count(it))
        }
        moveTo("key_more")
        press("ok")
        assertEquals("menu", calls.last())
    }

    @Test
    fun noLanguageFiltersInCollectionsAndPlaylists() {
        showCollection()
        moveTo("key_filter")
        press("ok")
        assertTrue(count("filter_0") > 0)
        assertTrue(!shown("Lingua audio") && !shown("Lingua sottotitoli"))
    }

    @Test
    fun panelsCloseToTheirKeyAndStayWhileResultsChange() {
        showCollection()
        moveTo("key_filter")
        press("ok")
        assertTrue(count("filter_0") > 0)
        press("back")
        focused("key_filter")
        press("ok", "left")
        assertEquals(0, count("filter_0"))
        focused("key_filter")
        moveTo("key_sort")
        press("ok", "back")
        focused("key_sort")
    }

    @Test
    fun theViewPanelTurnsTheRowsIntoAGrid() {
        showCollection()
        moveTo("key_view")
        press("ok")
        focused("view_switch")
        collectionState.value = collectionState.value.copy(items = List(12) { item(it) })
        press("ok")
        assertFalse(collectionState.value.viewOptions.separateTypes)
        press("back")
        settle()
        assertEquals(0, count("card_type_MOVIE_0"))
        assertEquals(1, count("card_0"))
    }

    private fun gridState(size: Int) =
        CollectionState(
            loadingState = LoadingState.Success,
            collection = collectionItem,
            viewOptions = CollectionViewOptions(separateTypes = false),
            items = List(size) { item(it) },
        )

    @Test
    fun theGridGivesTheRoomOfTheCommandsToTheTitles() {
        collectionState.value = gridState(40)
        showCollection()
        focused("key_play")
        press("down")
        if (!isOn("card_0")) press("down")
        focused("card_0")
        assertEquals(0, count("key_play"))
        press("ok")
        assertEquals(UUID(0, 0), (destinations.last() as Destination.MediaItem).itemId)
        press("up")
        focused("key_play")
    }

    @Test
    fun anEmptyCollectionKeepsItsCommands() {
        collectionState.value = CollectionState(loadingState = LoadingState.Success, collection = collectionItem)
        showCollection()
        focused("key_play")
        press("down", "up", "right")
    }

    @Test
    fun anEmptyGridKeepsItsCommands() {
        collectionState.value = gridState(0)
        showCollection()
        focused("key_play")
        press("down", "right", "left")
    }

    @Test
    fun oneItemAlone() {
        collectionState.value = gridState(1)
        showCollection()
        press("down")
        if (!isOn("card_0")) press("down")
        focused("card_0")
        press("down", "right")
        focused("card_0")
    }

    @Test
    fun backOnThePageTheFocusIsOnTheSameItem() {
        val viewModel = collectionViewModel()
        val restoration = StateRestorationTester(composeTestRule)
        restoration.setContent(content { Collection(viewModel) })
        settle()
        press("down")
        if (!isOn("card_type_MOVIE_0")) press("down")
        press("right", "right")
        focused("card_type_MOVIE_2")
        restoration.emulateSavedInstanceStateRestore()
        settle()
        focused("card_type_MOVIE_2")
    }

    @Test
    fun backOnTheGridTheFocusIsOnTheSameItem() {
        collectionState.value = gridState(40)
        val viewModel = collectionViewModel()
        val restoration = StateRestorationTester(composeTestRule)
        restoration.setContent(content { Collection(viewModel) })
        settle()
        press("down")
        if (!isOn("card_0")) press("down")
        press("right", "right")
        focused("card_2")
        restoration.emulateSavedInstanceStateRestore()
        settle()
        focused("card_2")
    }

    @Test
    fun whileACollectionLoadsItsKeysStayAndPlayingIsIgnored() {
        showCollection()
        val tags = listOf("key_play", "key_sort", "key_filter", "key_view", "key_shuffle", "key_favorite", "key_more")

        fun bounds() = tags.map { composeTestRule.onNodeWithTag(it).getUnclippedBoundsInRoot() }
        val before = bounds()
        // Sort, filters, view, then the others
        assertEquals(before.map { it.left }.sorted(), before.map { it.left })
        collectionState.value = collectionState.value.copy(loadingState = LoadingState.Loading, separateItems = emptyMap())
        settle()
        assertEquals(before, bounds())
        moveTo("key_play")
        press("ok")
        moveTo("key_shuffle")
        press("ok")
        assertTrue(destinations.isEmpty())
    }

    @Test
    fun pressesOnACardOfACollectionWaitForTheResults() {
        showCollection()
        press("down")
        if (!isOn("card_type_MOVIE_0")) press("down")
        collectionState.value = collectionState.value.copy(loadingState = LoadingState.Loading, separateItems = emptyMap())
        settle()
        val before = calls.toList()
        press("ok")
        hold("card_type_MOVIE_0")
        press("play")
        assertTrue(destinations.isEmpty())
        assertEquals(before, calls)
    }

    @Test
    fun pressesOnARowOfAPlaylistWaitForTheResults() {
        showPlaylist()
        toRow(1)
        playlistFlow.value = playlistFlow.value.copy(items = DataLoadingState.Loading)
        settle()
        val before = calls.toList()
        press("ok", "play")
        hold("card_1")
        moveTo("move_down_1")
        press("ok")
        moveTo("more_1")
        press("ok")
        assertTrue(destinations.isEmpty())
        assertEquals(before, calls)
    }

    private fun hold(tag: String) {
        composeTestRule.onNodeWithTag(tag).performKeyInput {
            keyDown(Key.DirectionCenter)
            advanceEventTime(1500)
            keyUp(Key.DirectionCenter)
        }
        settle()
    }

    // Playlist

    private fun toRow(index: Int) {
        if (!isOn("card_0")) press("down")
        repeat(index) { press("down") }
        focused("card_$index")
    }

    @Test
    fun okOpensTheItemAndTheFocusComesBackToIt() {
        val restoration = StateRestorationTester(composeTestRule)
        val (collectionViewModel, viewModel) = playlistViewModels()
        restoration.setContent(content { Playlist(collectionViewModel, viewModel) })
        settle()
        toRow(2)
        press("ok")
        val opened = destinations.last() as Destination.MediaItem
        assertEquals(playlistItems[2]!!.id, opened.itemId)
        restoration.emulateSavedInstanceStateRestore()
        settle()
        focused("card_2")
    }

    @Test
    fun thePlayKeyPlaysTheListFromThatItem() {
        showPlaylist()
        toRow(2)
        press("play")
        val destination = destinations.last() as Destination.PlaybackList
        assertEquals(2, destination.startIndex)
        assertEquals(UUID(4, 0), destination.itemId)
    }

    @Test
    fun eachRowHasNumberDurationAndItsKeys() {
        showPlaylist()
        assertTrue(shown("1"))
        assertEquals(1, count("move_up_0"))
        assertEquals(1, count("move_down_0"))
        assertEquals(1, count("more_0"))
    }

    @Test
    fun withoutPermissionNothingMoves() {
        playlistState.value = playlistState.value.copy(canEdit = false)
        showPlaylist()
        assertEquals(0, count("move_up_0"))
        assertEquals(1, count("more_0"))
    }

    @Test
    fun theFocusFollowsAMovedItem() {
        showPlaylist()
        toRow(1)
        moveTo("move_down_1")
        press("ok")
        assertEquals("move 1 DOWN", calls.last())
        focused("move_down_2")
        press("ok")
        assertEquals("move 2 DOWN", calls.last())
        focused("move_down_3")
        assertEquals(UUID(0, 1), playlistItems[3]?.id)
    }

    @Test
    fun theFirstItemCannotGoUpNorTheLastDown() {
        showPlaylist()
        toRow(0)
        moveTo("move_up_0")
        press("ok")
        assertTrue(calls.none { it.startsWith("move") })
        focused("move_up_0")
        press("down", "down", "down", "down")
        focused("move_up_4")
        moveTo("move_down_4")
        press("ok")
        assertTrue(calls.none { it.startsWith("move") })
    }

    @Test
    fun movingToTheTopLeavesTheFocusOnTheItem() {
        showPlaylist()
        toRow(1)
        moveTo("move_up_1")
        press("ok")
        focused("move_up_0")
        assertEquals(UUID(0, 1), playlistItems[0]?.id)
    }

    @Test
    fun anUnknownKindIsAsked() {
        playlistState.value = playlistState.value.copy(mediaType = MediaType.UNKNOWN)
        showPlaylist()
        toRow(0)
        press("play")
        assertTrue(destinations.isEmpty())
        answer!!.invoke(MediaType.VIDEO)
        settle()
        assertEquals(0, (destinations.last() as Destination.PlaybackList).startIndex)
    }

    @Test
    fun panelsOfThePlaylistCloseToTheirKey() {
        showPlaylist()
        toRow(0)
        press("up")
        moveTo("key_sort")
        press("ok", "back")
        focused("key_sort")
    }

    @Test
    fun onlySongsMakeAMusicPlaylist() =
        runBlocking {
            assertTrue(onlyMusic(listOf(item(0, BaseItemKind.AUDIO), item(1, BaseItemKind.AUDIO))))
            assertFalse(onlyMusic(listOf(item(0, BaseItemKind.AUDIO), item(1, BaseItemKind.MOVIE))))
            assertFalse(onlyMusic(emptyList()))
        }

    /** How many times the composables named [name] are composed during [block] */
    @OptIn(InternalComposeTracingApi::class)
    private fun composed(
        name: String,
        block: () -> Unit,
    ): Int {
        var times = 0
        Composer.setTracer(
            object : CompositionTracer {
                override fun isTraceInProgress() = true

                override fun traceEventStart(
                    key: Int,
                    dirty1: Int,
                    dirty2: Int,
                    info: String,
                ) {
                    if (".$name (" in info) times++
                }

                override fun traceEventEnd() = Unit
            },
        )
        block()
        Composer.setTracer(
            object : CompositionTracer {
                override fun isTraceInProgress() = false

                override fun traceEventStart(
                    key: Int,
                    dirty1: Int,
                    dirty2: Int,
                    info: String,
                ) = Unit

                override fun traceEventEnd() = Unit
            },
        )
        return times
    }

    @Test
    fun movingInAPlaylistComposesNoRow() {
        showPlaylist()
        toRow(0)
        press("down")
        assertEquals(0, composed("TitleRow") { press("down", "down", "up", "up") })
        // The tracer does see them
        val changed =
            composed("TitleRow") {
                playlistState.value = playlistState.value.copy(canEdit = false)
                settle()
            }
        assertTrue(changed > 0)
    }

    @Test
    fun movingInARowOfACollectionComposesNoCard() {
        showCollection()
        press("down")
        if (!isOn("card_type_MOVIE_0")) press("down")
        press("right", "right", "right", "left", "left", "left")
        assertEquals(0, composed("LibraryCard") { press("right", "right", "left", "left") })
    }

    @Test
    fun roomLeftByTheMenu() {
        val none = PaddingValues(0.dp)
        val old = PaddingValues(start = 48.dp, end = 16.dp)

        fun page(
            type: BaseItemKind,
            collectionType: CollectionType? = null,
        ) = pagePadding(Destination.MediaItem(UUID.randomUUID(), type, collectionType))
        assertEquals(none, page(BaseItemKind.BOX_SET))
        assertEquals(none, page(BaseItemKind.PLAYLIST))
        assertEquals(none, page(BaseItemKind.COLLECTION_FOLDER, CollectionType.PLAYLISTS))
        assertEquals(none, page(BaseItemKind.COLLECTION_FOLDER, CollectionType.MUSIC))
        assertEquals(none, page(BaseItemKind.COLLECTION_FOLDER, CollectionType.LIVETV))
        assertEquals(old, page(BaseItemKind.GENRE))
    }

    // With the new interface off the app's pages are shown

    @Test
    fun offEveryRouteShowsTheAppsPage() {
        val off = preferences
        val on =
            UserPreferences(
                AppPreferences
                    .getDefaultInstance()
                    .toBuilder()
                    .apply { interfacePreferences = interfacePreferences.toBuilder().setNewInterface(true).build() }
                    .build(),
                null,
            )
        val destination = Destination.MediaItem(UUID(4, 0), BaseItemKind.PLAYLIST)
        composeTestRule.setContent {
            listOf(off to "off", on to "on").forEach { (preferences, name) ->
                CollectionRoute(preferences, UUID(3, 0), new = { calls += "$name new" }, old = { calls += "$name old" })
                PlaylistRoute(preferences, destination, new = { calls += "$name new" }, old = { calls += "$name old" })
                PlaylistLibrary(preferences, UUID(5, 0), new = { calls += "$name new" }, old = { calls += "$name old" })
            }
        }
        composeTestRule.waitForIdle()
        assertEquals(List(3) { "off old" } + List(3) { "on new" }, calls)
    }

    // Random presses, with a fixed seed: the focus is never lost

    private fun wander(seed: Int) {
        val random = Random(seed)
        repeat(150) {
            val name = listOf("up", "down", "left", "right", "down", "right", "ok", "back")[random.nextInt(8)]
            // Back with nothing open leaves the page, which is not the page's job
            if (name != "back" || count("player_panel") + count("filter_0") + count("sort_0") + count("view_0") > 0) {
                press(name)
            }
            assertTrue("no focus after $it: $name", composeTestRule.onAllNodes(isFocused()).fetchSemanticsNodes().isNotEmpty())
        }
    }

    @Test
    fun randomPressesOnACollection() {
        showCollection()
        wander(7)
    }

    @Test
    fun randomPressesOnACollectionGrid() {
        collectionState.value = gridState(30)
        showCollection()
        wander(11)
    }

    @Test
    fun randomPressesOnAPlaylist() {
        showPlaylist()
        wander(23)
    }
}
