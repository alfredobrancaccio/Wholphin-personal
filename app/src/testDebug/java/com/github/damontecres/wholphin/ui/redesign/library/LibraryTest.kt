package com.github.damontecres.wholphin.ui.redesign.library

import android.content.Context
import android.view.View
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Composer
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.CompositionTracer
import androidx.compose.runtime.InternalComposeTracingApi
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performKeyPress
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.ui.NavDisplay
import androidx.test.core.app.ApplicationProvider
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.data.filter.AudioLanguageFilter
import com.github.damontecres.wholphin.data.filter.DefaultFilterOptions
import com.github.damontecres.wholphin.data.filter.FavoriteFilter
import com.github.damontecres.wholphin.data.filter.FilterValueOption
import com.github.damontecres.wholphin.data.filter.GenreFilter
import com.github.damontecres.wholphin.data.filter.ItemFilterBy
import com.github.damontecres.wholphin.data.filter.MovieLibraryFilterOptions
import com.github.damontecres.wholphin.data.filter.PlayedFilter
import com.github.damontecres.wholphin.data.filter.SubtitleLanguageFilter
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.data.model.GetItemsFilter
import com.github.damontecres.wholphin.preferences.AppPreferences
import com.github.damontecres.wholphin.preferences.UserPreferences
import com.github.damontecres.wholphin.services.ImageUrlService
import com.github.damontecres.wholphin.services.NavDrawerItemState
import com.github.damontecres.wholphin.services.languageOptions
import com.github.damontecres.wholphin.ui.LocalImageUrlService
import com.github.damontecres.wholphin.ui.components.CollectionFolderState
import com.github.damontecres.wholphin.ui.components.CollectionFolderViewActions
import com.github.damontecres.wholphin.ui.components.ContextMenuProvider
import com.github.damontecres.wholphin.ui.components.TabDetails
import com.github.damontecres.wholphin.ui.components.ViewOptions
import com.github.damontecres.wholphin.ui.components.ViewOptionsPoster
import com.github.damontecres.wholphin.ui.components.ViewOptionsType
import com.github.damontecres.wholphin.ui.data.MovieSortOptions
import com.github.damontecres.wholphin.ui.data.SortAndDirection
import com.github.damontecres.wholphin.ui.nav.Destination
import com.github.damontecres.wholphin.ui.nav.NavDrawerState
import com.github.damontecres.wholphin.ui.redesign.FocusRescue
import com.github.damontecres.wholphin.ui.redesign.LocalClearBackdrop
import com.github.damontecres.wholphin.ui.redesign.LocalMainMenu
import com.github.damontecres.wholphin.ui.redesign.LocalMenuKey
import com.github.damontecres.wholphin.ui.redesign.MainMenu
import com.github.damontecres.wholphin.ui.redesign.RedesignTokens
import com.github.damontecres.wholphin.ui.redesign.SectionNamePadding
import com.github.damontecres.wholphin.ui.redesign.menu.MainMenuScaffold
import com.github.damontecres.wholphin.ui.redesign.menu.mainMenuOpen
import com.github.damontecres.wholphin.ui.redesign.menu.pressMenuKey
import com.github.damontecres.wholphin.ui.theme.WholphinTheme
import com.github.damontecres.wholphin.ui.tryRequestFocus
import com.github.damontecres.wholphin.ui.util.StringStringProvider
import com.github.damontecres.wholphin.util.DataLoadingState
import com.github.damontecres.wholphin.util.LoadingState
import io.mockk.mockk
import org.jellyfin.sdk.model.api.BaseItemDto
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.CollectionType
import org.jellyfin.sdk.model.api.ItemSortBy
import org.jellyfin.sdk.model.api.SortOrder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.UUID
import kotlin.random.Random

/** The new library pages, with the remote */
@OptIn(ExperimentalTestApi::class)
@Config(sdk = [34], qualifiers = "it-w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@RunWith(RobolectricTestRunner::class)
class LibraryTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private fun movie(index: Int) =
        BaseItem(
            BaseItemDto(
                id = UUID(0, index.toLong()),
                type = BaseItemKind.MOVIE,
                name = "Film ${index.toString().padStart(3, '0')}",
                productionYear = 2000 + index % 25,
            ),
        )

    private val movies = List(60, ::movie)
    private val library =
        BaseItem(BaseItemDto(id = UUID(1, 0), type = BaseItemKind.COLLECTION_FOLDER, collectionType = CollectionType.MOVIES, name = "Film"))

    private val genres = listOf(FilterValueOption("Azione", UUID(2, 1)), FilterValueOption("Commedia", UUID(2, 2)))

    private var state by mutableStateOf(
        CollectionFolderState(
            item = DataLoadingState.Success(library),
            items = DataLoadingState.Success(movies),
            backgroundLoading = LoadingState.Success,
            sortAndDirection = SortAndDirection(ItemSortBy.PREMIERE_DATE, SortOrder.ASCENDING),
            viewOptions = ViewOptionsPoster,
        ),
    )

    private val calls = mutableListOf<String>()
    private val mainMenu = MainMenu()
    private var openTab by mutableStateOf(1)
    private var valuesFail = false
    private var languages = emptyList<FilterValueOption>()
    private var emptyWhenFiltered = false
    private var loadingWhenChanged = false

    private val actions =
        object : CollectionFolderViewActions {
            private fun results() =
                when {
                    loadingWhenChanged -> DataLoadingState.Loading
                    emptyWhenFiltered && state.filter != GetItemsFilter() -> DataLoadingState.Success(emptyList<BaseItem>())
                    else -> DataLoadingState.Success(movies.toList())
                }

            override suspend fun positionOfLetter(letter: Char): Int? = if (letter == '#') 0 else 30

            override fun saveViewOptions(viewOptions: ViewOptions) {
                calls += "view"
                state = state.copy(viewOptions = viewOptions)
            }

            override fun onSortChange(
                sortAndDirection: SortAndDirection,
                recursive: Boolean,
                filter: GetItemsFilter,
            ) {
                calls += "sort ${sortAndDirection.sort} ${sortAndDirection.direction}"
                state = state.copy(sortAndDirection = sortAndDirection)
                state = state.copy(items = results())
            }

            override fun onClickRandom() {
                calls += "random"
            }

            override fun onFilterChange(
                newFilter: GetItemsFilter,
                recursive: Boolean,
            ) {
                calls += "filter"
                state = state.copy(filter = newFilter)
                state = state.copy(items = results())
            }

            override suspend fun getFilterOptionValues(filterOption: ItemFilterBy<*>): List<FilterValueOption> {
                if (valuesFail) error("server")
                return when (filterOption) {
                    PlayedFilter -> listOf(FilterValueOption("True", null), FilterValueOption("False", null))
                    GenreFilter -> genres
                    AudioLanguageFilter, SubtitleLanguageFilter -> languages
                    else -> emptyList()
                }
            }

            override fun navigateTo(destination: com.github.damontecres.wholphin.ui.nav.Destination) {
                calls += "go ${destination::class.simpleName}"
            }

            override fun updateBackdrop(item: BaseItem) {
                calls += "backdrop"
            }
        }

    private fun show(
        playEnabled: Boolean = true,
        filterOptions: List<ItemFilterBy<*>> = DefaultFilterOptions,
        sortOptions: List<ItemSortBy> = MovieSortOptions,
        tabs: List<TabDetails> = emptyList(),
        savedPosition: Int = 0,
        baseFilter: GetItemsFilter = GetItemsFilter(),
        section: () -> Boolean = { false },
        clearBackdrop: () -> Unit = {},
    ) {
        val preferences = UserPreferences(AppPreferences.getDefaultInstance(), null)
        composeTestRule.setContent {
            CompositionLocalProvider(
                LocalImageUrlService provides mockk<ImageUrlService>(relaxed = true),
                LocalMainMenu provides mainMenu,
                LocalClearBackdrop provides clearBackdrop,
            ) {
                WholphinTheme {
                    Box(Modifier.background(MaterialTheme.colorScheme.background)) {
                        LibraryScaffold(
                            // The room the closed side menu leaves to the pages
                            preferences = preferences,
                            title = "Film",
                            section = section(),
                            tabs =
                                if (tabs.isEmpty()) {
                                    null
                                } else {
                                    { LibraryTabRow(tabs, openTab) { openTab = it } }
                                },
                            model =
                                LibraryModel(
                                    key = "test",
                                    state = state,
                                    actions = actions,
                                    provider = mockk<ContextMenuProvider>(relaxed = true),
                                    itemId = library.id.toString(),
                                    recursive = true,
                                    sortOptions = sortOptions,
                                    filterOptions = filterOptions,
                                    playEnabled = playEnabled,
                                    defaultViewOptions = ViewOptionsPoster,
                                    savedPosition = savedPosition,
                                    onPosition = {},
                                    onClickItem = { index, _ -> calls += "open $index" },
                                    countPlural = R.plurals.personal_count_movies,
                                    baseFilter = baseFilter,
                                ),
                            menu = { if (it.isShowing) calls += "menu" },
                        )
                    }
                }
            }
        }
        settle()
    }

    /** As in the app: each page has its menu & a new one fades in over the one leaving */
    private fun showFromHome() {
        val preferences = UserPreferences(AppPreferences.getDefaultInstance(), null)
        composeTestRule.setContent {
            CompositionLocalProvider(
                LocalImageUrlService provides mockk<ImageUrlService>(relaxed = true),
                LocalMenuKey provides true,
            ) {
                WholphinTheme {
                    focusManager = LocalFocusManager.current
                    appView = LocalView.current
                    val pages = remember { mutableStateListOf("home") }
                    appPages = pages
                    NavDisplay(
                        backStack = pages,
                        onBack = { pages.removeLastOrNull() },
                        entryProvider = { page ->
                            NavEntry(page) {
                                val menu = remember { MainMenu() }.also { if (page == "home") homeMenu = it }
                                MainMenuScaffold(
                                    destination =
                                        if (page == "home") {
                                            Destination.Home()
                                        } else {
                                            Destination.MediaItem(
                                                library.id,
                                                BaseItemKind.COLLECTION_FOLDER,
                                                collectionType = CollectionType.MOVIES,
                                            )
                                        },
                                    items = NavDrawerItemState(),
                                    state = NavDrawerState(),
                                    userName = "Anna",
                                    onProfile = {},
                                    onNowPlaying = {},
                                    onSearch = { pages.add("library") },
                                    onHome = {},
                                    onItem = { _, _ -> },
                                    onSettings = {},
                                    showClock = false,
                                    menu = menu,
                                    onTop = { pages.last() == page },
                                ) { modifier ->
                                    if (page == "home") {
                                        val first = remember { FocusRequester() }
                                        LaunchedEffect(Unit) { first.tryRequestFocus() }
                                        Box(modifier) {
                                            Surface(
                                                onClick = {},
                                                modifier = Modifier.size(100.dp).focusRequester(first).testTag("home_card"),
                                            ) {}
                                        }
                                    } else {
                                        LibraryScaffold(
                                            preferences = preferences,
                                            title = "Film",
                                            section = true,
                                            modifier = modifier,
                                            model = plainModel(),
                                            menu = {},
                                        )
                                    }
                                }
                            }
                        },
                    )
                }
            }
        }
        settle()
        focused("home_card")
    }

    private fun plainModel() =
        LibraryModel(
            key = "test",
            state = state,
            actions = actions,
            provider = mockk<ContextMenuProvider>(relaxed = true),
            itemId = library.id.toString(),
            recursive = true,
            sortOptions = MovieSortOptions,
            filterOptions = DefaultFilterOptions,
            playEnabled = true,
            defaultViewOptions = ViewOptionsPoster,
            savedPosition = 0,
            onPosition = {},
            onClickItem = { index, _ -> calls += "open $index" },
            countPlural = R.plurals.personal_count_movies,
            list = lateList,
        )

    private var lateList: (@Composable (LibraryListContent) -> Unit)? = null

    private lateinit var homeMenu: MainMenu
    private lateinit var focusManager: FocusManager
    private lateinit var appView: View
    private lateinit var appPages: MutableList<String>

    private fun loseTheFocus() {
        composeTestRule.runOnUiThread { focusManager.clearFocus(force = true) }
        settle()
    }

    private fun openLibraryFromTheMenu() {
        composeTestRule.runOnUiThread { homeMenu.open() }
        settle()
        composeTestRule.onNodeWithTag("menu_search").requestFocus()
        composeTestRule.onNodeWithTag("menu_search").performKeyInput { pressKey(Key.DirectionCenter) }
        settle()
    }

    @Test
    fun openedFromTheMenuTheFirstCardHasTheFocus() {
        showFromHome()
        openLibraryFromTheMenu()
        focused("card_0")
        press("right")
        focused("card_1")
    }

    @Test
    fun theMenuKeyOpensTheMainMenuFromACoverFurtherDownAndFromSortAndFilter() {
        showFromHome()
        openLibraryFromTheMenu()
        press("down", "down", "down", "right", "right")
        val cover =
            composeTestRule
                .onAllNodes(isFocused())
                .fetchSemanticsNodes()
                .single()
                .id
        val before = calls.toList()

        fun openAndClose() {
            composeTestRule.pressMenuKey()
            assertTrue(composeTestRule.mainMenuOpen())
            composeTestRule.pressMenuKey()
            assertTrue(!composeTestRule.mainMenuOpen())
        }
        openAndClose()
        assertEquals(
            cover,
            composeTestRule
                .onAllNodes(isFocused())
                .fetchSemanticsNodes()
                .single()
                .id,
        )
        repeat(4) { press("up") }
        for (key in listOf("key_sort", "key_filter")) {
            composeTestRule.onNodeWithTag(key).requestFocus()
            settle()
            openAndClose()
            focused(key)
        }
        // Neither the order flipped nor the filters cleared
        assertEquals(before, calls)
    }

    @Test
    fun openedFromTheMenuWithTitlesWhichComeLaterTheFirstCardHasTheFocus() {
        state = state.copy(items = DataLoadingState.Loading)
        showFromHome()
        openLibraryFromTheMenu()
        state = state.copy(items = DataLoadingState.Success(movies))
        settle()
        focused("card_0")
        press("right")
        focused("card_1")
    }

    /**
     * On the TV the focus may be asked for before the titles are drawn, which in a test does not
     * happen by itself: here they are drawn some frames after they have arrived
     */
    @Test
    fun aGridDrawnLaterStillGetsTheFocus() {
        state = state.copy(viewOptions = ViewOptionsPoster.copy(type = ViewOptionsType.LIST))
        lateList = { content ->
            var drawn by remember { mutableStateOf(false) }
            LaunchedEffect(Unit) {
                repeat(20) { withFrameNanos {} }
                drawn = true
            }
            if (drawn) {
                Surface(onClick = {}, modifier = Modifier.size(100.dp).focusRequester(content.focusRequester).testTag("late")) {}
            }
        }
        showFromHome()
        openLibraryFromTheMenu()
        focused("late")
    }

    @Test
    fun whoMovedWhileTheTitlesWereNotDrawnKeepsTheFocusWhereItIs() {
        state = state.copy(viewOptions = ViewOptionsPoster.copy(type = ViewOptionsType.LIST))
        var draw by mutableStateOf(false)
        lateList = { content ->
            if (draw) {
                Surface(onClick = {}, modifier = Modifier.size(100.dp).focusRequester(content.focusRequester).testTag("late")) {}
            }
        }
        showFromHome()
        openLibraryFromTheMenu()
        composeTestRule.onNodeWithTag("key_sort").requestFocus()
        settle()
        // A key really pressed
        press("left")
        press("right")
        draw = true
        settle()
        focused("key_sort")
    }

    @Test
    fun aFocusTakenAndThenLostGoesBackToTheSameTitle() {
        showFromHome()
        openLibraryFromTheMenu()
        press("right")
        focused("card_1")
        loseTheFocus()
        focused("card_1")
    }

    /** A focus which came by itself is not a move of the user */
    @Test
    fun theTitlesWhichComeLaterHaveTheFocusAlsoAfterItWasGivenToAKey() {
        state = state.copy(items = DataLoadingState.Loading)
        showFromHome()
        openLibraryFromTheMenu()
        composeTestRule.onAllNodes(isFocused()).assertCountEquals(1)
        loseTheFocus()
        composeTestRule.onAllNodes(isFocused()).assertCountEquals(1)
        state = state.copy(items = DataLoadingState.Success(movies))
        settle()
        focused("card_0")
    }

    /** As the remote's key reaches the app: MainActivity asks before Android does */
    private fun remote(code: Int) {
        composeTestRule.runOnUiThread {
            for (action in listOf(android.view.KeyEvent.ACTION_DOWN, android.view.KeyEvent.ACTION_UP)) {
                val event = android.view.KeyEvent(action, code)
                if (!FocusRescue.onKey(event)) appView.rootView.dispatchKeyEvent(event)
            }
        }
        repeat(3) { composeTestRule.mainClock.advanceTimeByFrame() }
    }

    /** Android 7.1, as on the TV which closed the app */
    @Config(sdk = [25])
    @Test
    fun onAndroid7KeysPressedWhileTheLibraryLoadsNeverFindItWithoutFocus() =
        keysPressedWhileTheLibraryLoadsFromTheMenuNeverFindItWithoutFocus()

    @Test
    fun keysPressedWhileTheLibraryLoadsFromTheMenuNeverFindItWithoutFocus() {
        showFromHome()
        val pressed =
            listOf(
                android.view.KeyEvent.KEYCODE_DPAD_UP,
                android.view.KeyEvent.KEYCODE_DPAD_DOWN,
                android.view.KeyEvent.KEYCODE_DPAD_LEFT,
                android.view.KeyEvent.KEYCODE_DPAD_RIGHT,
                android.view.KeyEvent.KEYCODE_DPAD_CENTER,
            )
        for (key in pressed) {
            state = state.copy(items = DataLoadingState.Loading)
            openLibraryFromTheMenu()
            composeTestRule.mainClock.autoAdvance = false
            // Right away, then with the focus lost again
            remote(key)
            composeTestRule.runOnUiThread { focusManager.clearFocus(force = true) }
            remote(key)
            composeTestRule.onAllNodes(isFocused()).assertCountEquals(1)
            composeTestRule.mainClock.autoAdvance = true
            state = state.copy(items = DataLoadingState.Success(movies))
            settle()
            composeTestRule.onAllNodes(isFocused()).assertCountEquals(1)
            composeTestRule.runOnUiThread {
                homeMenu.close()
                while (appPages.size > 1) appPages.removeAt(appPages.lastIndex)
            }
            settle()
        }
    }

    @Test
    fun comingBackFromATitleTheFocusIsOnIt() {
        showFromHome()
        openLibraryFromTheMenu()
        press("right", "right")
        focused("card_2")
        composeTestRule.runOnUiThread { appPages.add("home") }
        settle()
        composeTestRule.runOnUiThread { appPages.removeAt(appPages.lastIndex) }
        settle()
        focused("card_2")
    }

    @Test
    fun openedFromTheMenuAnEmptyLibraryHasTheFocusOnAKey() {
        state = state.copy(items = DataLoadingState.Success(emptyList<BaseItem>()))
        showFromHome()
        openLibraryFromTheMenu()
        focused("key_filter")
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
        )

    private fun press(vararg names: String) =
        names.forEach { name ->
            // Back reaches the focused window, a dialog has its own root
            composeTestRule.onAllNodes(isFocused()).let { focused ->
                focused[focused.fetchSemanticsNodes().size - 1].performKeyInput { pressKey(keys.getValue(name)) }
            }
            settle()
        }

    private fun count(tag: String) = composeTestRule.onAllNodesWithTag(tag).fetchSemanticsNodes().size

    private fun shown(text: String) = composeTestRule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()

    private fun focused(tag: String) = composeTestRule.onNodeWithTag(tag).assertIsFocused()

    /** From the first card up to the keys, then right to [tag] */
    private fun focusKey(tag: String) {
        press("up", "up")
        repeat(8) { press("left") }
        var steps = 0
        while (steps++ < 8 && runCatching { focused(tag) }.isFailure) press("right")
        focused(tag)
    }

    private fun panelOpen() = count("player_panel") > 0 || count("filter_0") > 0 || count("sort_0") > 0 || count("view_0") > 0

    @Test
    fun theFirstCardHasTheFocusAndTheStateIsShown() {
        show()
        focused("card_0")
        val text =
            composeTestRule
                .onNodeWithTag("library_state")
                .fetchSemanticsNode()
                .config
                .toString()
        assertTrue(text, text.contains("↑") && text.contains("60 film"))
        press("ok")
        assertEquals("open 0", calls.last())
    }

    @Test
    fun keysAreThoseOfTheScreen() {
        show(playEnabled = false, filterOptions = emptyList(), sortOptions = emptyList())
        assertEquals(0, count("key_filter"))
        assertEquals(0, count("key_sort"))
        assertEquals(0, count("key_play_all"))
        assertEquals(0, count("key_shuffle"))
        assertEquals(1, count("key_view"))
        assertEquals(1, count("key_surprise"))
    }

    @Test
    fun allKeysWhenPlayingIsAllowed() {
        show()
        listOf("key_filter", "key_sort", "key_view", "key_play_all", "key_shuffle", "key_surprise").forEach {
            assertEquals(it, 1, count(it))
        }
        focusKey("key_play_all")
        press("ok")
        assertEquals("go PlaybackList", calls.last())
        focusKey("key_surprise")
        press("ok")
        assertEquals("random", calls.last())
    }

    private val allKeys =
        listOf("key_sort", "key_filter", "key_view", "key_play_all", "key_shuffle", "key_surprise")

    private fun keyBounds() =
        allKeys.filter { count(it) == 1 }.associateWith { composeTestRule.onNodeWithTag(it).getUnclippedBoundsInRoot() }

    private fun stateText() =
        composeTestRule
            .onNodeWithTag("library_state")
            .fetchSemanticsNode()
            .config
            .toString()

    /** The answer to a new order or new filters which [loadingWhenChanged] held back */
    private fun answer(items: List<BaseItem> = movies.toList()) {
        state = state.copy(items = DataLoadingState.Success(items))
        settle()
    }

    @Test
    fun keysAndCountStayWhileTheResultsAreLoading() {
        show()
        val before = keyBounds()
        assertEquals(allKeys.toSet(), before.keys)
        loadingWhenChanged = true

        fun check(step: String) {
            assertEquals(step, before, keyBounds())
            assertTrue("$step ${stateText()}", stateText().contains("60 film"))
        }
        focusKey("key_sort")
        press("ok", "down", "ok")
        assertTrue(calls.any { it.startsWith("sort") })
        check("order, panel open")
        press("back")
        check("order")
        answer()
        focusKey("key_sort")
        holdOk("key_sort")
        check("reversed")
        answer()
        focusKey("key_filter")
        press("ok", "down", "ok", "down", "ok")
        assertTrue(calls.contains("filter"))
        check("filter, panel open")
        press("back", "back")
        answer()
        state = state.copy(filter = PlayedFilter.set(true, GetItemsFilter()))
        settle()
        focusKey("key_filter")
        holdOk("key_filter")
        assertEquals(GetItemsFilter(), state.filter)
        assertTrue(state.items is DataLoadingState.Loading)
        check("filters reset")
        // Pressed now, they would act on the old results with the new order
        val played = calls.count { it.startsWith("go") || it == "random" }
        listOf("key_play_all", "key_shuffle", "key_surprise").forEach {
            focusKey(it)
            press("ok")
        }
        assertEquals(played, calls.count { it.startsWith("go") || it == "random" })
        answer()
        focusKey("key_play_all")
        press("ok")
        assertEquals("go PlaybackList", calls.last())
    }

    @Test
    fun anEmptyResultHasNoKeysToPlay() {
        show()
        loadingWhenChanged = true
        focusKey("key_sort")
        holdOk("key_sort")
        answer(emptyList())
        assertEquals(0, count("key_play_all"))
        assertEquals(0, count("key_surprise"))
        // And nothing comes back while the next one is loading
        holdOk("key_sort")
        assertEquals(0, count("key_play_all"))
    }

    @Test
    fun pressesOnThePlacesOfAGridWaitForTheResults() {
        show()
        loadingWhenChanged = true
        focusKey("key_sort")
        holdOk("key_sort")
        press("down")
        focused("card_0")
        val before = calls.filter { it != "backdrop" }
        press("ok")
        holdOk("card_0")
        composeTestRule.onNodeWithTag("card_0").performKeyInput { pressKey(Key.MediaPlay) }
        settle()
        assertEquals(before, calls.filter { it != "backdrop" })
        answer()
        focused("card_0")
        press("ok")
        assertEquals("open 0", calls.last())
    }

    private val tabs = listOf("Consigliati", "Libreria").map { TabDetails(StringStringProvider(it)) }

    private fun top(tag: String) = composeTestRule.onNodeWithTag(tag).getUnclippedBoundsInRoot().top

    @Test
    fun theNameOfASectionOpensTheMenuAndDownGoesBack() {
        show(tabs = tabs, section = { true })
        // As without it
        focused("card_0")
        press("up")
        repeat(6) { if (runCatching { focused("key_view") }.isFailure) press("right") }
        focused("key_view")
        press("up")
        focused("library_title")
        press("ok")
        assertTrue(mainMenu.isOpen)
        mainMenu.close()
        settle()
        press("down")
        focused("key_view")
        // And back to the tab, if that was left
        press("left", "left")
        press("left")
        val left =
            composeTestRule
                .onAllNodes(isFocused())
                .fetchSemanticsNodes()
                .last()
                .id
        press("up")
        focused("library_title")
        press("down")
        assertEquals(
            left,
            composeTestRule
                .onAllNodes(isFocused())
                .fetchSemanticsNodes()
                .last()
                .id,
        )
    }

    @Test
    fun upFromAGridGoesToTheKeysNotToTheName() {
        show(section = { true })
        focused("card_0")
        press("up")
        assertTrue(runCatching { focused("library_title") }.isFailure)
        press("up")
        focused("library_title")
    }

    @Test
    fun theNameMovesNothingAndLinesUpWithThePage() {
        var section by mutableStateOf(false)
        show(tabs = tabs, section = { section })
        val card = top("card_0")
        val key = top("key_view")
        val text = composeTestRule.onNodeWithTag("library_title").getUnclippedBoundsInRoot().left
        section = true
        settle()
        assertEquals(card, top("card_0"))
        assertEquals(key, top("key_view"))
        // What the white base sticks out by is before the margin, so the icon is on it
        assertEquals(text - SectionNamePadding, composeTestRule.onNodeWithTag("library_title").getUnclippedBoundsInRoot().left)
    }

    @Test
    fun sortComesBeforeFilters() {
        show()
        val left = keyBounds().mapValues { it.value.left }
        assertEquals(allKeys, left.entries.sortedBy { it.value }.map { it.key })
    }

    @Test
    fun sortPanelOrdersAndReversesAndGoesBackToItsKey() {
        show()
        focusKey("key_sort")
        press("ok")
        assertTrue(panelOpen())
        // The release of the OK which opened it chooses nothing
        assertTrue(calls.none { it.startsWith("sort") })
        press("ok")
        // It starts on the chosen order: OK reverses it
        assertEquals("sort ${ItemSortBy.PREMIERE_DATE} ${SortOrder.DESCENDING}", calls.last())
        press("back")
        assertTrue(!panelOpen())
        focused("key_sort")
        press("ok", "left")
        assertTrue(!panelOpen())
        focused("key_sort")
    }

    @Test
    fun holdingOkOnSortReverses() {
        show()
        focusKey("key_sort")
        composeTestRule.onNodeWithTag("key_sort").performKeyInput {
            keyDown(Key.DirectionCenter)
            advanceEventTime(1500)
            keyUp(Key.DirectionCenter)
        }
        settle()
        assertEquals("sort ${ItemSortBy.PREMIERE_DATE} ${SortOrder.DESCENDING}", calls.last())
        assertTrue(!panelOpen())
    }

    @Test
    fun singleAndMultipleFiltersAndReset() {
        show()
        focusKey("key_filter")
        press("ok")
        // Watched: one value only, back to the list once chosen
        val played = DefaultFilterOptions.indexOf(PlayedFilter)
        repeat(played) { press("down") }
        focused("filter_$played")
        press("ok", "down", "ok")
        assertEquals(true, PlayedFilter.get(state.filter))
        focused("filter_$played")
        // Genres: several, the values stay
        val genre = DefaultFilterOptions.indexOf(GenreFilter)
        repeat(genre - played) { press("down") }
        press("ok", "down", "ok", "down", "ok")
        assertEquals(2, GenreFilter.get(state.filter)?.size)
        press("back")
        focused("filter_$genre")
        assertTrue(shown("Azione, Commedia"))
        repeat(genre + 1) { press("up") }
        focused("filter_reset")
        press("ok")
        assertEquals(GetItemsFilter(), state.filter)
        press("back")
        focused("key_filter")
    }

    @Test
    fun severalLanguagesAreShownUnderTheKeysAndReset() {
        languages = languageOptions(listOf("ita", "eng", "it", "und", ""))
        assertEquals(listOf(listOf("it", "ita"), listOf("eng")).toSet(), languages.map { it.value }.toSet())
        show(filterOptions = MovieLibraryFilterOptions)
        focusKey("key_filter")
        press("ok")
        val audio = MovieLibraryFilterOptions.indexOf(AudioLanguageFilter)
        // The list scrolls, a row exists only once it's reached
        repeat(audio) { press("down") }
        focused("filter_$audio")
        // The first value after "All", then the second one too
        press("ok", "down", "ok", "down", "ok")
        assertEquals(setOf("eng", "it", "ita"), state.filter.audioLanguages?.toSet())
        press("back")
        focused("filter_$audio")
        assertTrue(shown(languages.joinToString { it.name }))
        repeat(audio + 1) { press("up") }
        focused("filter_reset")
        press("ok")
        assertEquals(GetItemsFilter(), state.filter)
    }

    @Test
    fun noLanguageFiltersWithoutLanguages() {
        show(filterOptions = MovieLibraryFilterOptions)
        focusKey("key_filter")
        press("ok")
        assertEquals(1, count("filter_${DefaultFilterOptions.lastIndex}"))
        assertEquals(0, count("filter_${DefaultFilterOptions.size}"))
        assertTrue(!shown("Lingua audio") && !shown("Lingua sottotitoli"))
    }

    private fun openThenLeave(how: String) {
        focusKey("key_filter")
        press("ok", "ok")
        press(how)
        assertTrue("the list, after $how", count("filter_0") == 1)
        press(how)
        assertTrue("closed, after $how", !panelOpen())
        focused("key_filter")
    }

    @Test
    fun leavingValuesByBackAndLeft() {
        show()
        openThenLeave("back")
        openThenLeave("left")
    }

    @Test
    fun leavingWithAnEmptyGrid() {
        emptyWhenFiltered = true
        state = state.copy(filter = PlayedFilter.set(true, GetItemsFilter()), items = DataLoadingState.Success(emptyList()))
        show()
        assertTrue(shown("Nessun risultato"))
        focused("key_filter")
        press("ok")
        assertTrue(panelOpen())
        press("back")
        focused("key_filter")
        press("ok", "ok", "down", "down", "ok", "back")
        focused("key_filter")
    }

    @Test
    fun leavingWhileTheGridLoadsKeepsTheOldOne() {
        show()
        loadingWhenChanged = true
        focusKey("key_sort")
        press("ok", "down", "ok")
        assertTrue(count("card_0") == 1)
        assertTrue(panelOpen())
        press("back")
        focused("key_sort")
    }

    @Test
    fun leavingWhenValuesFail() {
        valuesFail = true
        show()
        focusKey("key_filter")
        press("ok", "ok")
        assertTrue(shown("Impossibile caricare i valori"))
        press("back", "back")
        focused("key_filter")
    }

    @Test
    fun viewEntriesChangeTheGrid() {
        show()
        focusKey("key_view")
        press("ok")
        focused("view_0")
        // Layout, image type, aspect ratio, details, backdrop, titles, columns, spacing, scale, reset
        repeat(6) { press("down") }
        // OK opens the values, on the one in use: the grid changes at once & the panel stays
        press("ok", "up")
        assertEquals(7, state.viewOptions.columns)
        assertTrue(panelOpen())
        // OK keeps it, on the same line
        press("ok")
        focused("view_6")
        // Back puts back what there was
        press("down", "ok", "up")
        assertEquals(18, state.viewOptions.spacing)
        press("back")
        assertEquals(16, state.viewOptions.spacing)
        press("ok", "up", "ok")
        assertEquals(18, state.viewOptions.spacing)
        focused("view_7")
        press("up", "up", "ok")
        assertEquals(false, state.viewOptions.showTitles)
        press("up", "ok")
        assertEquals(true, state.viewOptions.showBackdrop)
        press("up", "ok")
        assertEquals(true, state.viewOptions.showDetails)
        repeat(6) { press("down") }
        press("ok")
        assertEquals(ViewOptionsPoster, state.viewOptions)
        // Left closes from a choice
        repeat(9) { press("up") }
        press("left")
        assertTrue(!panelOpen())
        focused("key_view")
    }

    @Test
    fun aSavedViewIsKept() {
        state = state.copy(viewOptions = ViewOptionsPoster.copy(columns = 4, spacing = 8, showTitles = false))
        show()
        val first = composeTestRule.onNodeWithTag("card_0").fetchSemanticsNode()
        val second = composeTestRule.onNodeWithTag("card_1").fetchSemanticsNode()
        val density = composeTestRule.density.density
        // The first has the focus and is larger, by as much on each side
        val firstLeft = first.positionInRoot.x + first.size.width * (RedesignTokens.CARD_SCALE - 1f) / 2
        assertEquals(8f, (second.positionInRoot.x - firstLeft - first.size.width) / density, 1f)
        assertEquals(1.5f, first.size.height.toFloat() / first.size.width, .02f)
        focused("card_0")
        press("right", "right", "right", "down")
        focused("card_7")
    }

    @Test
    fun withDetailsTheGridHasNoTitlesWhateverWasChosen() {
        state = state.copy(viewOptions = ViewOptionsPoster.copy(showDetails = true, showTitles = true))
        show()
        focused("card_0")
        val second = composeTestRule.onNodeWithTag("card_1").fetchSemanticsNode()
        // The image alone, with no line under it, and its name for a screen reader
        assertEquals(1.5f, second.size.height.toFloat() / second.size.width, .02f)
        assertTrue(
            second.config
                .getOrNull(SemanticsProperties.ContentDescription)
                .orEmpty()
                .isNotEmpty(),
        )
    }

    @Test
    fun theFocusedRowStaysAtTheTop() {
        show()
        press("down", "down")
        focused("card_12")
        val top =
            composeTestRule
                .onNodeWithTag("card_12")
                .fetchSemanticsNode()
                .positionInRoot.y
        press("down")
        assertEquals(
            top,
            composeTestRule
                .onNodeWithTag("card_18")
                .fetchSemanticsNode()
                .positionInRoot.y,
            1f,
        )
    }

    @Test
    fun backReturnsToTheFirstCard() {
        show()
        press("down", "down", "right")
        press("back")
        focused("card_0")
    }

    @Test
    fun lettersAreReachedFromTheLastColumn() {
        state = state.copy(sortAndDirection = SortAndDirection(ItemSortBy.SORT_NAME, SortOrder.ASCENDING))
        show()
        press("right", "right", "right", "right", "right", "right")
        assertEquals(0, composeTestRule.onAllNodes(isFocused()).fetchSemanticsNodes().count { it.config.toString().contains("card_") })
        press("left")
        focused("card_5")
    }

    @Test
    fun tabsOpenWithOkAsInTheApp() {
        show(tabs = listOf("Consigliati", "Libreria", "Collezioni").map { TabDetails(StringStringProvider(it)) })
        // Up from the first card: the open tab
        press("up")
        focused("tab_1")
        press("right")
        focused("tab_2")
        assertEquals(1, openTab)
        press("ok")
        assertEquals(2, openTab)
        // From below, the row is entered on the open tab
        press("down", "up")
        focused("tab_2")
    }

    @Test
    fun listLayoutKeepsItsPanels() {
        state = state.copy(viewOptions = ViewOptionsPoster.copy(type = ViewOptionsType.LIST))
        show()
        focused("card_0")
        press("down", "ok")
        assertEquals("open 1", calls.last())
        focusKey("key_view")
        press("ok")
        assertEquals(1, count("view_0"))
        press("back")
        focused("key_view")
    }

    @Test
    fun randomPressesWithTabs() {
        show(tabs = listOf("Consigliati", "Libreria").map { TabDetails(StringStringProvider(it)) })
        val random = Random(2412)
        val names = listOf("ok", "up", "down", "left", "right", "back")
        repeat(200) { step ->
            press(names[random.nextInt(names.size)])
            assertTrue("focus lost at step $step", composeTestRule.onAllNodes(isFocused()).fetchSemanticsNodes().isNotEmpty())
        }
    }

    /** Moving the focus only draws: no card is composed again, and no grid */
    @OptIn(InternalComposeTracingApi::class)
    @Test
    fun movingDoesNotComposeTheCardsAgain() {
        show()
        var cards = 0
        var grids = 0
        Composer.setTracer(
            object : CompositionTracer {
                override fun isTraceInProgress() = true

                override fun traceEventStart(
                    key: Int,
                    dirty1: Int,
                    dirty2: Int,
                    info: String,
                ) {
                    if (".LibraryCard (" in info) cards++
                    if (".LibraryGrid (" in info) grids++
                }

                override fun traceEventEnd() = Unit
            },
        )
        repeat(4) { press("right", "right", "right", "right", "right", "left", "left", "left", "left", "left") }
        assertEquals("cards composed over 40 moves", 0, cards)
        assertEquals("grids composed over 40 moves", 0, grids)
        // The tracer does see them
        state = state.copy(viewOptions = ViewOptionsPoster.copy(columns = 5))
        settle()
        assertTrue(cards > 0 && grids > 0)
    }

    @Test
    fun theBackdropIsToldAtEveryMove() {
        state = state.copy(viewOptions = ViewOptionsPoster.copy(showBackdrop = true))
        show()
        calls.clear()
        composeTestRule.mainClock.autoAdvance = false
        repeat(6) {
            composeTestRule.onRoot().performKeyInput { pressKey(Key.DirectionDown) }
            composeTestRule.mainClock.advanceTimeBy(60)
        }
        composeTestRule.mainClock.autoAdvance = true
        settle()
        // The service cancels what was passed by
        assertEquals(6, calls.count { it == "backdrop" })
    }

    @Test
    fun theRememberedCardHasTheFocus() {
        show(savedPosition = 31)
        focused("card_31")
    }

    @Test
    fun remoteKeysOfTheGrid() {
        show()

        fun key(key: Key) {
            composeTestRule.onAllNodes(isFocused())[0].performKeyInput { pressKey(key) }
            settle()
        }
        // Fast forward scrolls a page on, as the app's grid does: the focus itself stays where it was
        val top =
            composeTestRule
                .onNodeWithTag("card_0")
                .fetchSemanticsNode()
                .positionInRoot.y
        key(Key.MediaFastForward)
        assertTrue(
            composeTestRule
                .onNodeWithTag("card_0")
                .fetchSemanticsNode()
                .positionInRoot.y < top,
        )
        key(Key.MediaRewind)
        focused("card_0")
        key(Key.MediaPlay)
        assertEquals("go Playback", calls.last())
        composeTestRule.onAllNodes(isFocused())[0].performKeyInput {
            keyDown(Key.DirectionCenter)
            advanceEventTime(1500)
            keyUp(Key.DirectionCenter)
        }
        settle()
        assertEquals("menu", calls.last())
    }

    @Test
    fun newResultsArrivingWithTheFocusOnTheGridKeepItThere() {
        show()
        press("down", "right")
        state = state.copy(items = DataLoadingState.Loading)
        settle()
        focused("card_7")
        state = state.copy(items = DataLoadingState.Success(movies.drop(1)))
        settle()
        focused("card_0")
        // Nothing left: the focus goes to the keys
        state = state.copy(items = DataLoadingState.Success(emptyList()))
        settle()
        focused("key_filter")
    }

    /** A key kept down: the first press, its repeats and then the release, wherever the focus is */
    private fun hold(
        code: Int,
        repeats: Int = 5,
    ) {
        fun send(
            action: Int,
            repeat: Int,
        ) {
            val focused = composeTestRule.onAllNodes(isFocused())
            val event = android.view.KeyEvent(0L, repeat * 50L, action, code, repeat)
            focused[focused.fetchSemanticsNodes().size - 1].performKeyPress(KeyEvent(event))
            settle()
        }
        repeat(repeats + 1) { send(android.view.KeyEvent.ACTION_DOWN, it) }
        send(android.view.KeyEvent.ACTION_UP, 0)
    }

    private val left = android.view.KeyEvent.KEYCODE_DPAD_LEFT

    @Test
    fun heldLeftGoesOneLevelUpInTheFilters() {
        show()
        focusKey("key_filter")
        press("ok", "ok")
        hold(left)
        assertEquals("only up to the list", 1, count("filter_0"))
        hold(left)
        assertTrue(!panelOpen())
        focused("key_filter")
    }

    @Test
    fun heldLeftClosesTheSortPanelAndStaysOnItsKey() {
        show()
        focusKey("key_sort")
        press("ok")
        hold(left)
        assertTrue(!panelOpen())
        focused("key_sort")
        // The next press moves as usual
        press("right")
        focused("key_filter")
    }

    @Test
    fun heldLeftInTheViewPanel() {
        show()
        focusKey("key_view")
        press("ok")
        // From the values it only goes back to the entries
        repeat(6) { press("down") }
        press("ok")
        hold(left, repeats = 3)
        assertEquals(6, state.viewOptions.columns)
        focused("view_6")
        hold(left)
        assertTrue(!panelOpen())
        focused("key_view")
    }

    private val movieTabs = listOf(R.string.recommended, R.string.library, R.string.collections, R.string.genres)

    /** Four tabs, six keys and a long state: nothing is over anything else, the keys stay whole */
    private fun checkTheWidestHeader() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        state =
            state.copy(
                sortAndDirection = SortAndDirection(ItemSortBy.CRITIC_RATING, SortOrder.DESCENDING),
                filter = PlayedFilter.set(true, FavoriteFilter.set(true, GetItemsFilter())),
                items = DataLoadingState.Success(List(2140, ::movie)),
            )
        show(tabs = movieTabs.map { TabDetails(StringStringProvider(context.getString(it))) })

        fun bounds(tag: String) = composeTestRule.onNodeWithTag(tag).getUnclippedBoundsInRoot()
        val stateBounds = bounds("library_state")
        val first = bounds("key_sort")
        // The tabs which do not fit scroll: none is under the keys
        assertTrue(composeTestRule.onNodeWithTag("tab_0").getBoundsInRoot().right <= first.left)
        composeTestRule.onNodeWithTag("tab_0").assertIsDisplayed()
        // The state is on the line of the name, above the tabs, & ends where the cards do
        assertTrue(stateBounds.bottom <= bounds("tab_0").top)
        assertTrue(stateBounds.left > bounds("library_title").right)
        assertTrue(stateBounds.right.value <= 960f - 48f + 1f)
        assertEquals(78f, (first.top + first.bottom).value / 2, 1f)
        assertEquals(78f, bounds("tab_0").let { (it.top + it.bottom).value / 2 }, 1f)
        assertTrue(bounds("key_surprise").right.value <= 960f - 40f + 1f)
        val text =
            composeTestRule
                .onNodeWithTag("library_state")
                .fetchSemanticsNode()
                .config[SemanticsProperties.Text]
                .joinToString()
        val sort = context.getString(R.string.critic_rating)
        assertTrue(text, "$sort ↓" in text)
    }

    private fun baseline(tag: String): Float {
        val node = composeTestRule.onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode()
        val text =
            generateSequence(listOf(node)) { nodes -> nodes.flatMap { it.children }.ifEmpty { null } }
                .flatten()
                .first { SemanticsActions.GetTextLayoutResult in it.config }
        val layouts = mutableListOf<TextLayoutResult>()
        text.config[SemanticsActions.GetTextLayoutResult].action!!(layouts)
        return text.positionInRoot.y + layouts.first().firstBaseline
    }

    /** The name which opens the menu & the plain one, without & with filters on */
    private fun checkTheLineOfWriting() {
        var section by mutableStateOf(true)
        show(section = { section })
        for (named in listOf(true, false)) {
            for (filtered in listOf(false, true)) {
                section = named
                state = state.copy(filter = if (filtered) PlayedFilter.set(true, GetItemsFilter()) else GetItemsFilter())
                settle()
                assertEquals("named $named, filtered $filtered", baseline("library_title"), baseline("library_state"), 1f)
            }
        }
    }

    @Test
    fun theStateStandsOnTheLineOfTheName() = checkTheLineOfWriting()

    @Test
    @Config(sdk = [34], qualifiers = "en-w960dp-h540dp-land-xhdpi")
    fun theStateStandsOnTheLineOfTheNameInEnglish() = checkTheLineOfWriting()

    @Test
    fun theStateStandsOnTheLineOfTheNameWithLargeText() {
        RuntimeEnvironment.setFontScale(1.3f)
        checkTheLineOfWriting()
    }

    @Test
    fun theWidestHeaderInItalian() = checkTheWidestHeader()

    @Test
    @Config(sdk = [34], qualifiers = "en-w960dp-h540dp-land-xhdpi")
    fun theWidestHeaderInEnglish() = checkTheWidestHeader()

    private fun holdOk(tag: String) {
        composeTestRule.onNodeWithTag(tag).performKeyInput {
            keyDown(Key.DirectionCenter)
            advanceEventTime(1500)
            keyUp(Key.DirectionCenter)
        }
        settle()
    }

    private val watched = PlayedFilter.set(true, GetItemsFilter())

    @Test
    fun resetIsFirstAndTheFocusStartsBelowIt() {
        state = state.copy(filter = watched)
        show()
        focusKey("key_filter")
        press("ok")
        focused("filter_0")

        fun top(tag: String) = composeTestRule.onNodeWithTag(tag).getUnclippedBoundsInRoot().top
        assertTrue(top("filter_reset") < top("filter_0"))
        assertTrue(shown("Azzera filtri"))
        val order = state.sortAndDirection
        val view = state.viewOptions
        press("up")
        focused("filter_reset")
        press("ok")
        assertEquals(GetItemsFilter(), state.filter)
        assertEquals(order, state.sortAndDirection)
        assertEquals(view, state.viewOptions)
        // The panel stays & so does the row, with nothing left to reset
        assertTrue(panelOpen())
        focused("filter_reset")
        calls.clear()
        press("ok")
        assertTrue(calls.none { it == "filter" })
        press("down")
        focused("filter_0")
    }

    @Test
    fun resetKeepsWhatDefinesThePage() {
        val genrePage = GenreFilter.set(listOf(UUID(2, 1)), GetItemsFilter())
        state = state.copy(filter = genrePage)
        show(baseFilter = genrePage)
        focusKey("key_filter")
        press("ok")
        // Nothing chosen by the user yet
        calls.clear()
        press("up", "ok")
        assertTrue(calls.none { it == "filter" })
        press("back")
        holdOk("key_filter")
        assertTrue(calls.none { it == "filter" })
        state = state.copy(filter = PlayedFilter.set(true, genrePage))
        settle()
        holdOk("key_filter")
        assertEquals(genrePage, state.filter)
    }

    @Test
    fun holdingOkOnFiltersResetsWithoutThePanel() {
        show()
        focusKey("key_filter")
        holdOk("key_filter")
        // Nothing to reset: nothing happens, the release opens nothing
        assertTrue(!panelOpen())
        assertTrue(calls.none { it == "filter" })
        state = state.copy(filter = watched)
        settle()
        holdOk("key_filter")
        assertTrue(!panelOpen())
        assertEquals(GetItemsFilter(), state.filter)
        focused("key_filter")
        press("ok")
        assertTrue(panelOpen())
    }

    @Test
    fun resettingBringsBackAnEmptyGrid() {
        emptyWhenFiltered = true
        state = state.copy(filter = watched, items = DataLoadingState.Success(emptyList()))
        show()
        assertTrue(shown("Nessun risultato"))
        press("ok", "up", "ok")
        assertEquals(GetItemsFilter(), state.filter)
        assertTrue(count("card_0") == 1)
        press("back")
        focused("key_filter")

        state = state.copy(filter = watched, items = DataLoadingState.Success(emptyList()))
        settle()
        holdOk("key_filter")
        assertTrue(count("card_0") == 1)
        focused("key_filter")
    }

    @Test
    fun theKeysKeepTheirNamesWhileAPanelIsOpen() {
        show()
        listOf("key_filter" to "Filtri", "key_sort" to "Ordina", "key_view" to "Vista").forEach { (key, label) ->
            focusKey(key)
            assertEquals(label, 1, composeTestRule.onAllNodesWithText(label).fetchSemanticsNodes().size)
            press("ok")
            // And the title of the panel
            assertEquals(label, 2, composeTestRule.onAllNodesWithText(label).fetchSemanticsNodes().size)
            press("back")
        }
    }

    @Test
    fun thePanelsEndWhereTheKeysDo() {
        show()
        val end = composeTestRule.onNodeWithTag("key_surprise").getUnclippedBoundsInRoot().right
        listOf("key_filter", "key_sort", "key_view").forEach {
            focusKey(it)
            press("ok")
            val panel = composeTestRule.onNodeWithTag("player_panel").getUnclippedBoundsInRoot().right
            // The tag is inside the panel's own padding
            assertEquals(it, end.value - 8f, panel.value, 1f)
            press("back")
        }
    }

    private fun counter(): String? =
        composeTestRule
            .onAllNodesWithTag("library_counter")
            .fetchSemanticsNodes()
            .firstOrNull()
            ?.config
            ?.get(SemanticsProperties.Text)
            ?.joinToString()

    @Test
    fun withoutTheImagesOfTheCardsTheOneBehindIsTakenAway() {
        var cleared = 0
        show(clearBackdrop = { cleared++ })
        assertTrue(cleared > 0)
        assertTrue("backdrop" !in calls)
    }

    @Test
    fun withTheImagesOfTheCardsTheFocusedOneIsAskedFor() {
        var cleared = 0
        state = state.copy(viewOptions = ViewOptionsPoster.copy(showBackdrop = true))
        show(clearBackdrop = { cleared++ })
        assertTrue("backdrop" in calls)
        assertEquals(0, cleared)
    }

    @Test
    fun theCounterShowsWhileMovingAndGoes() {
        show()
        assertEquals(null, counter())
        assertTrue(!shown("1 / 60"))
        press("right")
        assertEquals("2 / 60", counter())
        composeTestRule.mainClock.advanceTimeBy(1500)
        composeTestRule.waitForIdle()
        assertEquals(null, counter())
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.onAllNodes(isFocused())[0].performKeyInput { pressKey(Key.DirectionDown) }
        composeTestRule.mainClock.advanceTimeBy(600)
        assertEquals("8 / 60", counter())
    }

    /** The first card of the top row on screen */
    private fun topCard(): Int {
        val grid = composeTestRule.onNodeWithTag("card_grid_area").getUnclippedBoundsInRoot().top
        return (0 until 60).first {
            count("card_$it") == 1 && composeTestRule.onNodeWithTag("card_$it").getUnclippedBoundsInRoot().bottom > grid
        }
    }

    /** The jumps scroll without moving the focus: the counter follows the grid */
    @Test
    fun theCounterFollowsTheJumps() {
        show()

        fun jump(key: Key) {
            composeTestRule.onAllNodes(isFocused())[0].performKeyInput { pressKey(key) }
            settle()
        }
        jump(Key.MediaFastForward)
        assertEquals("37 / 60", counter())
        jump(Key.MediaFastForward)
        assertEquals("60 / 60", counter())
        // From the end, where the grid cannot put the last row at the top
        val first = topCard()
        jump(Key.MediaRewind)
        assertEquals("${(first - 36).coerceAtLeast(0) + 1} / 60", counter())
    }

    @Test
    fun randomPresses() {
        show()
        val random = Random(20261224)
        val names = listOf("ok", "up", "down", "left", "right", "back")
        repeat(200) { step ->
            press(names[random.nextInt(names.size)])
            assertTrue("focus lost at step $step", composeTestRule.onAllNodes(isFocused()).fetchSemanticsNodes().isNotEmpty())
        }
    }
}
