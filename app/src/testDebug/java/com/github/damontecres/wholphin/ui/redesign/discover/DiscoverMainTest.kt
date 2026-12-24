package com.github.damontecres.wholphin.ui.redesign.discover

import android.graphics.Bitmap
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.test.core.app.ApplicationProvider
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.annotation.DelicateCoilApi
import coil3.asImage
import coil3.decode.DataSource
import coil3.intercept.Interceptor
import coil3.request.SuccessResult
import com.github.damontecres.wholphin.api.seerr.model.MediaRequest
import com.github.damontecres.wholphin.data.filter.DiscoverFilter
import com.github.damontecres.wholphin.data.filter.DiscoverSort
import com.github.damontecres.wholphin.data.filter.DiscoverSortAndDirection
import com.github.damontecres.wholphin.data.filter.FilterValueOption
import com.github.damontecres.wholphin.data.filter.discoverMovieFilters
import com.github.damontecres.wholphin.data.model.DiscoverItem
import com.github.damontecres.wholphin.data.model.DiscoverRating
import com.github.damontecres.wholphin.preferences.UserPreferences
import com.github.damontecres.wholphin.preferences.updateInterfacePreferences
import com.github.damontecres.wholphin.services.ImageUrlService
import com.github.damontecres.wholphin.services.NavigationManager
import com.github.damontecres.wholphin.ui.LocalImageUrlService
import com.github.damontecres.wholphin.ui.components.Genre
import com.github.damontecres.wholphin.ui.components.TabViewModel
import com.github.damontecres.wholphin.ui.components.VoiceInputState
import com.github.damontecres.wholphin.ui.discover.DiscoverRequestState
import com.github.damontecres.wholphin.ui.discover.DiscoverRequestViewModel
import com.github.damontecres.wholphin.ui.discover.DiscoverRowData
import com.github.damontecres.wholphin.ui.discover.DiscoverSearchViewModel
import com.github.damontecres.wholphin.ui.discover.DiscoverState
import com.github.damontecres.wholphin.ui.discover.RequestGridItem
import com.github.damontecres.wholphin.ui.discover.SeerrDiscoverViewModel
import com.github.damontecres.wholphin.ui.discover.SeerrRequestsState
import com.github.damontecres.wholphin.ui.discover.SeerrRequestsViewModel
import com.github.damontecres.wholphin.ui.discover.toUUID
import com.github.damontecres.wholphin.ui.nav.Destination
import com.github.damontecres.wholphin.ui.search.SearchResult
import com.github.damontecres.wholphin.ui.theme.WholphinTheme
import com.github.damontecres.wholphin.ui.util.ResStringProvider
import com.github.damontecres.wholphin.util.DataLoadingState
import com.github.damontecres.wholphin.util.DiscoverRequestType
import io.mockk.clearMocks
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.random.Random

/** The main Discover page of the new interface with the remote control, on sample data */
@OptIn(ExperimentalTestApi::class, DelicateCoilApi::class)
@Config(sdk = [34], qualifiers = "it-w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@RunWith(RobolectricTestRunner::class)
class DiscoverMainTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private val sample = DiscoverMainSample()
    private var shown by mutableStateOf(true)

    /** No image is ever asked to a server: they all arrive at once, blank */
    @Before
    fun images() {
        SingletonImageLoader.setUnsafe(
            ImageLoader
                .Builder(ApplicationProvider.getApplicationContext())
                .components {
                    add(
                        Interceptor { chain ->
                            val blank = Bitmap.createBitmap(2, 3, Bitmap.Config.ARGB_8888)
                            SuccessResult(blank.asImage(), chain.request, DataSource.MEMORY)
                        },
                    )
                }.build(),
        )
    }

    @After
    fun reset() = SingletonImageLoader.reset()

    private fun show(tab: Int = 0) {
        sample.tab.value = tab
        composeTestRule.setContent {
            val holder = rememberSaveableStateHolder()
            CompositionLocalProvider(LocalImageUrlService provides mockk<ImageUrlService>(relaxed = true)) {
                WholphinTheme {
                    // Leaving the page & coming back, as the app does when another one is opened on top
                    if (shown) holder.SaveableStateProvider("page") { sample.Page() }
                }
            }
        }
        settle()
    }

    private fun settle() {
        composeTestRule.waitForIdle()
        composeTestRule.mainClock.advanceTimeBy(1500)
        composeTestRule.waitForIdle()
    }

    private val keyNames =
        mapOf(
            "ok" to Key.DirectionCenter,
            "left" to Key.DirectionLeft,
            "right" to Key.DirectionRight,
            "up" to Key.DirectionUp,
            "down" to Key.DirectionDown,
            "back" to Key.Back,
        )

    /** To the window on top, the panel's one when open */
    private fun window() = composeTestRule.onAllNodes(isRoot()).onLast()

    private fun press(vararg names: String) =
        names.forEach { name ->
            window().performKeyInput { pressKey(keyNames.getValue(name)) }
            settle()
        }

    private fun exists(tag: String) = composeTestRule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()

    private fun text(value: String) = composeTestRule.onAllNodesWithText(value, substring = true).fetchSemanticsNodes().isNotEmpty()

    private fun focused(tag: String) {
        try {
            composeTestRule.onNodeWithTag(tag).assertIsFocused()
        } catch (e: AssertionError) {
            val found =
                composeTestRule.onAllNodes(isFocused()).fetchSemanticsNodes().map {
                    it.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.TestTag) ?: it.config.toString()
                }
            throw AssertionError("wanted $tag, focused $found")
        }
    }

    private fun hasFocus(tag: String) = runCatching { focused(tag) }.isSuccess

    private fun navigatedTo() = sample.visited.last()

    private fun leaveAndComeBack() {
        shown = false
        settle()
        shown = true
        settle()
    }

    // Rows

    @Test
    fun rowsArrivingOutOfOrder() {
        sample.rows.value =
            sample.allRows.copy(
                trending = DiscoverRowData(ResStringProvider(0), DataLoadingState.Loading, DiscoverRequestType.TRENDING),
                movies =
                    DiscoverRowData(
                        ResStringProvider(0),
                        DataLoadingState.Error(RuntimeException("Seerr non risponde")),
                        DiscoverRequestType.DISCOVER_MOVIES,
                    ),
                movieGenres = DataLoadingState.Success(emptyList()),
            )
        show()
        // The first row with something, without waiting for the slow one
        focused("card_3_0")
        // The empty genres are not there
        assertTrue(!exists("row_2"))

        sample.rows.update { it.copy(trending = sample.allRows.trending) }
        settle()
        focused("card_3_0")
        press("up")
        focused("card_1_0")
        assertTrue(text("Seerr non risponde"))
        press("up")
        focused("card_0_0")
    }

    @Test
    fun allRowsLateKeepTheTabsReachable() {
        sample.rows.value = DiscoverState()
        show()
        focused("tab_0")
        sample.rows.value = sample.allRows
        settle()
        focused("card_0_0")
    }

    @Test
    fun aRowWaitedOnGetsItsCards() {
        sample.rows.value = sample.allRows.copy(movies = DiscoverState().movies)
        show()
        press("down")
        focused("card_1_0")
        sample.rows.update { it.copy(movies = sample.allRows.movies) }
        settle()
        focused("card_1_0")
        press("right")
        focused("card_1_1")
    }

    @Test
    fun theStoryFollowsAndTheTabsHide() {
        show()
        focused("card_0_0")
        assertTrue(exists("tab_0"))
        assertTrue(text("Trama di Il faro"))
        assertTrue(text("2024"))
        press("down")
        focused("card_1_0")
        assertTrue(!exists("tab_0"))
        press("up")
        focused("card_0_0")
        press("up")
        focused("tab_0")
        press("down")
        focused("card_0_0")
    }

    @Test
    fun genresAreNamesOnlyAndOpenTheirPage() {
        show()
        press("down", "down", "down", "down", "down")
        // Series' genres: their own names, not the films' ones
        focused("card_5_0")
        assertTrue(composeTestRule.onAllNodesWithText("Commedia").fetchSemanticsNodes().isNotEmpty())
        assertTrue(!text("Trama di"))
        press("ok")
        val page = navigatedTo() as Destination.DiscoverMoreResult
        assertEquals(DiscoverRequestType.DISCOVER_TV, page.type)
        assertEquals(listOf(35), page.initialFilter.genreIds)
    }

    @Test
    fun viewMoreAndATitleOpen() {
        show()
        press("right", "right")
        focused("card_0_2")
        press("ok")
        assertEquals(sample.trending[2].destination, navigatedTo())
        leaveAndComeBack()
        focused("card_0_2")
        repeat(sample.trending.size - 2) { press("right") }
        focused("card_0_${sample.trending.size}")
        assertTrue(
            text(
                ApplicationProvider.getApplicationContext<android.content.Context>().getString(
                    com.github.damontecres.wholphin.R.string.view_more,
                ),
            ),
        )
        press("ok")
        assertEquals(Destination.DiscoverMoreResult(DiscoverRequestType.TRENDING), navigatedTo())
    }

    @Test
    fun comingBackFromALowerRow() {
        show()
        press("down", "down", "down", "right")
        focused("card_3_1")
        leaveAndComeBack()
        focused("card_3_1")
    }

    @Test
    fun everyMoveIsTold() {
        show()
        clearMocks(sample.rowsModel, answers = false)
        composeTestRule.mainClock.autoAdvance = false
        repeat(4) {
            window().performKeyInput { pressKey(Key.DirectionRight) }
            composeTestRule.mainClock.advanceTimeBy(60)
        }
        repeat(2) {
            window().performKeyInput { pressKey(Key.DirectionDown) }
            composeTestRule.mainClock.advanceTimeBy(60)
        }
        composeTestRule.mainClock.autoAdvance = true
        settle()
        // The backdrop is told of every move: the service and the model cancel what was passed by
        verify(atLeast = 4) { sample.rowsModel.updateBackdrop(any()) }
    }

    @Test
    fun ratingsArriveLaterInPlace() {
        show()
        val before = composeTestRule.onNodeWithTag("discover_story").fetchSemanticsNode().boundsInRoot
        sample.ratings.value = mapOf(sample.trending[0].id to DiscoverRating(criticRating = 91, audienceRating = 7.8f))
        settle()
        assertTrue(text("91%"))
        assertEquals(before, composeTestRule.onNodeWithTag("discover_story").fetchSemanticsNode().boundsInRoot)
    }

    // Tabs

    @Test
    fun tabsOpenWithOkOnly() {
        show()
        press("up", "right")
        focused("tab_1")
        verify(exactly = 0) { sample.tabs.updateSelectedTabIndex(any()) }
        press("ok")
        verify { sample.tabs.updateSelectedTabIndex(1) }
        focused("card_0")
    }

    @Test
    fun theRememberedTabOpensOnItsContents() {
        show(tab = 3)
        focused("card_0")
        press("right", "right")
        press("ok")
        leaveAndComeBack()
        focused("card_2")
    }

    // Requests

    @Test
    fun requestsOpenTheTitle() {
        show(tab = 1)
        assertTrue(text("Richieste"))
        focused("card_0")
        press("ok")
        assertEquals(Destination.DiscoveredItem(sample.trending[0]), navigatedTo())
    }

    @Test
    fun noRequests() {
        sample.requests.value = SeerrRequestsState(DataLoadingState.Success(emptyList()))
        show(tab = 1)
        assertTrue(text("Nessuna richiesta"))
        focused("tab_1")
    }

    @Test
    fun requestsNotAnswering() {
        sample.requests.value = SeerrRequestsState(DataLoadingState.Error(RuntimeException("Seerr non raggiungibile")))
        show(tab = 1)
        assertTrue(text("Seerr non raggiungibile"))
        focused("tab_1")
    }

    @Test
    fun requestsSlow() {
        sample.requests.value = SeerrRequestsState(DataLoadingState.Loading)
        show(tab = 1)
        composeTestRule.mainClock.advanceTimeBy(9000)
        assertTrue(text("Seerr sta impiegando"))
        sample.requests.value = sample.allRequests
        settle()
        focused("card_0")
    }

    @Test
    fun aLateAnswerDoesNotTakeTheFocusBack() {
        sample.requests.value = SeerrRequestsState(DataLoadingState.Loading)
        show(tab = 1)
        press("up")
        focused("tab_1")
        sample.requests.value = sample.allRequests
        settle()
        focused("tab_1")
    }

    // Filters & order

    private fun openFilters() {
        show(tab = 3)
        focused("card_0")
        press("up")
        if (!hasFocus("key_filter")) press("right", "right", "right", "right", "right")
        if (hasFocus("key_sort")) press("left")
        focused("key_filter")
        press("ok")
        assertTrue(exists("player_panel"))
    }

    @Test
    fun choosingAFilterAndResettingIt() {
        openFilters()
        focused("filter_0")
        press("ok")
        focused("value_all")
        press("down", "ok")
        assertEquals(listOf(28), sample.films.value.filter.genreIds)
        assertTrue(exists("player_panel"))
        press("left")
        focused("filter_0")
        press("up")
        focused("filter_reset")
        press("ok")
        assertEquals(DiscoverFilter(), sample.films.value.filter)
        press("back")
        assertTrue(!exists("player_panel"))
        focused("key_filter")
    }

    @Test
    fun holdingOkOnFilterResets() {
        sample.films.update { it.copy(filter = DiscoverFilter(voteAverageGte = 5)) }
        openFilters()
        press("back")
        focused("key_filter")
        window().performKeyInput {
            keyDown(Key.DirectionCenter)
            advanceEventTime(800)
            keyUp(Key.DirectionCenter)
        }
        settle()
        assertEquals(DiscoverFilter(), sample.films.value.filter)
        assertTrue(!exists("player_panel"))
    }

    @Test
    fun choosingTheOrder() {
        show(tab = 3)
        press("up")
        repeat(6) { if (!hasFocus("key_sort")) press("right") }
        focused("key_sort")
        press("ok")
        focused("sort_0")
        press("down", "ok")
        assertEquals(DiscoverSort.RELEASE_DATE, sample.films.value.sortAndDirection.sort)
        press("left")
        assertTrue(!exists("player_panel"))
        focused("key_sort")
    }

    @Test
    fun theOldGridStaysWhileTheNewOneArrives() {
        show(tab = 3)
        sample.films.update { it.copy(loading = DataLoadingState.Loading) }
        settle()
        assertTrue(exists("card_0"))
        focused("card_0")
        sample.films.update { it.copy(loading = DataLoadingState.Success(sample.similar.take(2))) }
        settle()
        focused("card_0")
        assertTrue(!exists("card_2"))
    }

    @Test
    fun noResultsGoesToTheFilterKey() {
        show(tab = 3)
        sample.films.update { it.copy(loading = DataLoadingState.Success(emptyList())) }
        settle()
        assertTrue(text("Nessun risultato"))
        focused("key_filter")
    }

    // Search

    @Test
    fun theSearchFieldAndItsResults() {
        sample.voice = true
        show(tab = 2)
        focused("search_field")
        assertTrue(exists("voice"))
        press("left")
        focused("voice")
        press("right")
        sample.searchResults.value =
            SearchResult.SuccessSeerr(listOf(sample.trending[0].copy(jellyfinItemId = 9.toUUID())))
        settle()
        // Results arriving while typing do not take the focus
        focused("search_field")
        press("down")
        focused("card_0")
        press("ok")
        assertTrue(navigatedTo() is Destination.MediaItem)
        leaveAndComeBack()
        focused("card_0")
    }

    @Test
    fun aSearchWithNothingOrAnError() {
        show(tab = 2)
        assertTrue(!exists("voice"))
        sample.searchResults.value = SearchResult.SuccessSeerr(emptyList())
        settle()
        assertTrue(text("Nessun risultato"))
        focused("search_field")
        sample.searchResults.value = SearchResult.Error(RuntimeException("Seerr non raggiungibile"))
        settle()
        assertTrue(text("Seerr non raggiungibile"))
        focused("search_field")
        press("up")
        focused("tab_2")
    }

    // "View more"

    private fun showMore(destination: Destination.DiscoverMoreResult) {
        composeTestRule.setContent {
            CompositionLocalProvider(LocalImageUrlService provides mockk<ImageUrlService>(relaxed = true)) {
                WholphinTheme { sample.MorePage(destination) }
            }
        }
        settle()
    }

    @Test
    fun viewMoreOfARowHasNoKeys() {
        sample.films.update { it.copy(filterOptions = emptyList(), sortOptions = emptyList()) }
        showMore(Destination.DiscoverMoreResult(DiscoverRequestType.TRENDING))
        focused("card_0")
        assertTrue(exists("discover_title"))
        assertTrue(!exists("key_filter"))
        press("ok")
        assertEquals(sample.similar[0].destination, navigatedTo())
    }

    @Test
    fun viewMoreWithFiltersReachesItsKeys() {
        showMore(Destination.DiscoverMoreResult(DiscoverRequestType.DISCOVER_MOVIES))
        focused("card_0")
        press("up")
        focused("key_filter")
        press("down")
        focused("card_0")
    }

    @Test
    fun viewMoreWithNothingAndNoKeys() {
        sample.films.update {
            it.copy(filterOptions = emptyList(), sortOptions = emptyList(), loading = DataLoadingState.Success(emptyList()))
        }
        showMore(Destination.DiscoverMoreResult(DiscoverRequestType.TRENDING))
        assertTrue(text("Nessun risultato"))
        focused("discover_message")
    }

    // Random

    @Test
    fun manyRandomKeysNeverLoseTheFocus() = randomKeys(0)

    @Test
    fun manyRandomKeysWithThePanels() = randomKeys(3)

    private fun randomKeys(tab: Int) {
        show(tab)
        val random = Random(20261224)
        val keys = listOf("up", "down", "left", "right", "right", "down", "ok", "back")
        repeat(200) { step ->
            val key = keys.random(random)
            press(key)
            // Back on the page itself leaves it, which the app does: nothing to check there
            val focusedNodes = composeTestRule.onAllNodes(isFocused()).fetchSemanticsNodes()
            assertTrue("No focus after step $step ($key), tab ${sample.tab.value}", focusedNodes.isNotEmpty())
        }
    }
}

/** The five tabs on sample data, nothing asks a server */
internal class DiscoverMainSample {
    val preferences = DiscoverFixture.preferences

    val visited = mutableListOf<Destination>()
    private val navigation =
        mockk<NavigationManager>(relaxed = true) {
            every { navigateTo(any()) } answers {
                visited.add(firstArg())
            }
        }

    val trending = DiscoverFixture.similar
    val similar = DiscoverFixture.similar
    var voice = false

    private val withVoiceButton =
        UserPreferences(
            preferences.appPreferences.updateInterfacePreferences {
                searchPreferences = searchPreferences.toBuilder().setShowVoiceSearchButton(true).build()
            },
            null,
        )

    private fun row(
        items: List<DiscoverItem>,
        type: DiscoverRequestType,
    ) = DiscoverRowData(ResStringProvider(0), DataLoadingState.Success(items), type)

    private fun genre(
        id: Int,
        name: String,
    ) = Genre(id.toUUID(), name, null)

    val allRows =
        DiscoverState(
            movies = row(DiscoverFixture.recommended, DiscoverRequestType.DISCOVER_MOVIES),
            tv = row(DiscoverFixture.recommended, DiscoverRequestType.DISCOVER_TV),
            trending = row(trending, DiscoverRequestType.TRENDING),
            upcomingMovies = row(DiscoverFixture.similar, DiscoverRequestType.UPCOMING_MOVIES),
            upcomingTv = row(DiscoverFixture.recommended, DiscoverRequestType.UPCOMING_TV),
            movieGenres = DataLoadingState.Success(listOf(genre(28, "Azione"), genre(12, "Avventura"))),
            tvGenres = DataLoadingState.Success(listOf(genre(35, "Commedia"), genre(18, "Dramma"))),
        )

    val rows = MutableStateFlow(allRows)
    val ratings = MutableStateFlow<Map<Int, DiscoverRating>>(emptyMap())
    val rowsModel =
        mockk<SeerrDiscoverViewModel>(relaxed = true) {
            every { state } returns rows
            every { rating } returns ratings
            every { navigationManager } returns navigation
        }

    val tab = MutableStateFlow(0)
    val tabs =
        mockk<TabViewModel>(relaxed = true) {
            every { state } returns tab
            every { updateSelectedTabIndex(any()) } answers { tab.value = firstArg() }
        }

    val allRequests =
        SeerrRequestsState(
            DataLoadingState.Success(
                DiscoverFixture.similar.mapIndexed { index, item -> RequestGridItem(MediaRequest(id = index, status = 1), item) },
            ),
        )
    val requests = MutableStateFlow(allRequests)
    private val requestsModel =
        mockk<SeerrRequestsViewModel>(relaxed = true) {
            every { state } returns requests
            every { navigationManager } returns navigation
        }

    private fun grid() =
        MutableStateFlow(
            DiscoverRequestState(
                loading = DataLoadingState.Success(similar),
                sortOptions = DiscoverSort.entries.toList(),
                filterOptions = discoverMovieFilters,
                sortAndDirection = DiscoverSortAndDirection(),
            ),
        )

    val films = grid()
    val series = grid()

    private fun gridModel(state: MutableStateFlow<DiscoverRequestState>) =
        mockk<DiscoverRequestViewModel>(relaxed = true) {
            every { this@mockk.state } returns state
            every { navigationManager } returns navigation
            every { onFilterChange(any()) } answers { state.update { it.copy(filter = firstArg()) } }
            every { onSortChange(any()) } answers { state.update { it.copy(sortAndDirection = firstArg()) } }
            coEvery { getPossibleFilterValues(any()) } returns
                listOf(FilterValueOption("Azione", 28), FilterValueOption("Avventura", 12))
        }

    private val filmsModel = gridModel(films)
    private val seriesModel = gridModel(series)

    val searchResults = MutableStateFlow<SearchResult>(SearchResult.NoQuery)

    private fun searchModel(): DiscoverSearchViewModel =
        mockk(relaxed = true) {
            every { seerrResults } returns searchResults
            every { currentQuery } returns ""
            every { navigationManager } returns navigation
            every { userPreferencesService.flow } returns MutableStateFlow(if (voice) withVoiceButton else preferences)
            every { voiceInputManager.isAvailable } returns voice
            every { voiceInputManager.state } returns MutableStateFlow(VoiceInputState.Idle)
            every { voiceInputManager.soundLevel } returns MutableStateFlow(0f)
            every { voiceInputManager.partialResult } returns MutableStateFlow("")
        }

    private val searching by lazy { searchModel() }

    @androidx.compose.runtime.Composable
    fun MorePage(destination: Destination.DiscoverMoreResult) = DiscoverMoreScreen(destination, viewModel = filmsModel)

    @androidx.compose.runtime.Composable
    fun Page(preferences: UserPreferences = this.preferences) {
        DiscoverMainScreen(
            preferences = preferences,
            tabsViewModel = tabs,
            rows = { rowsModel },
            requests = { requestsModel },
            films = { filmsModel },
            series = { seriesModel },
            search = { searching },
        )
    }
}
