package com.github.damontecres.wholphin.ui.redesign.discover

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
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
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.api.seerr.model.MovieDetails
import com.github.damontecres.wholphin.api.seerr.model.TvDetails
import com.github.damontecres.wholphin.data.model.SeerrAvailability
import com.github.damontecres.wholphin.data.model.SeerrItemType
import com.github.damontecres.wholphin.preferences.UserPreferences
import com.github.damontecres.wholphin.services.ImageUrlService
import com.github.damontecres.wholphin.ui.LocalImageUrlService
import com.github.damontecres.wholphin.ui.detail.discover.DiscoverMovieState
import com.github.damontecres.wholphin.ui.detail.discover.DiscoverMovieViewModel
import com.github.damontecres.wholphin.ui.detail.discover.DiscoverSeriesState
import com.github.damontecres.wholphin.ui.detail.discover.DiscoverSeriesViewModel
import com.github.damontecres.wholphin.ui.detail.discover.MovieRequest
import com.github.damontecres.wholphin.ui.detail.discover.RequestSeason
import com.github.damontecres.wholphin.ui.detail.discover.SeerrRequestData
import com.github.damontecres.wholphin.ui.detail.discover.TvRequest
import com.github.damontecres.wholphin.ui.nav.Destination
import com.github.damontecres.wholphin.ui.redesign.hasOwnBackdrop
import com.github.damontecres.wholphin.ui.redesign.menu.pagePadding
import com.github.damontecres.wholphin.ui.theme.WholphinTheme
import com.github.damontecres.wholphin.util.DataLoadingState
import com.github.damontecres.wholphin.util.LoadingState
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.random.Random

/** The Discover pages of the new interface with the remote control, on sample data */
@OptIn(ExperimentalTestApi::class, DelicateCoilApi::class)
@Config(sdk = [34], qualifiers = "it-w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@RunWith(RobolectricTestRunner::class)
class DiscoverTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private val movieState = MutableStateFlow(DiscoverMovieState())
    private val seriesState = MutableStateFlow(DiscoverSeriesState())
    private lateinit var movieModel: DiscoverMovieViewModel
    private lateinit var seriesModel: DiscoverSeriesViewModel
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

    private fun showMovie(
        movie: MovieDetails = DiscoverFixture.movie(),
        permissions: Int = DiscoverFixture.CAN_REQUEST,
        enabled: Boolean = true,
        enabled4k: Boolean = false,
        data: SeerrRequestData = DiscoverFixture.options,
        loading: LoadingState = LoadingState.Success,
        change: DiscoverMovieState.() -> DiscoverMovieState = { this },
    ) {
        movieState.value =
            DiscoverMovieState(
                movie = DataLoadingState.Success(movie),
                requestData = data,
                profileLoading = loading,
            ).change()
        movieModel =
            mockk(relaxed = true) {
                every { state } returns movieState
                every { userConfig } returns MutableStateFlow(DiscoverFixture.user(permissions))
                every { requestEnabled } returns MutableStateFlow(enabled)
                every { request4kEnabled } returns MutableStateFlow(enabled4k)
            }
        val destination = Destination.DiscoveredItem(DiscoverFixture.title(1, "La lanterna sul mare"))
        show { DiscoverMovieScreen(DiscoverFixture.preferences, destination, viewModel = movieModel) }
    }

    private fun showSeries(
        series: TvDetails = DiscoverFixture.series(),
        permissions: Int = DiscoverFixture.CAN_REQUEST,
        enabled4k: Boolean = false,
        seasons: List<RequestSeason> = DiscoverFixture.seasons(3),
        seasons4k: List<RequestSeason> = emptyList(),
        availability: SeerrAvailability = SeerrAvailability.UNKNOWN,
        change: DiscoverSeriesState.() -> DiscoverSeriesState = { this },
    ) {
        seriesState.value =
            DiscoverSeriesState(
                tvSeries = DataLoadingState.Success(series),
                seasons = seasons,
                seasons4k = seasons4k,
                availability = availability,
                requestData = DiscoverFixture.options,
                profileLoading = LoadingState.Success,
            ).change()
        seriesModel =
            mockk(relaxed = true) {
                every { state } returns seriesState
                every { userConfig } returns MutableStateFlow(DiscoverFixture.user(permissions))
                every { requestEnabled } returns MutableStateFlow(true)
                every { request4kEnabled } returns MutableStateFlow(enabled4k)
            }
        val destination = Destination.DiscoveredItem(DiscoverFixture.title(2, "Le maree", SeerrItemType.TV))
        show { DiscoverSeriesScreen(DiscoverFixture.preferences, destination, viewModel = seriesModel) }
    }

    private fun show(page: @androidx.compose.runtime.Composable () -> Unit) {
        composeTestRule.setContent {
            val holder = rememberSaveableStateHolder()
            CompositionLocalProvider(LocalImageUrlService provides mockk<ImageUrlService>(relaxed = true)) {
                WholphinTheme {
                    // Leaving the page & coming back, as the app does when another one is opened on top
                    if (shown) holder.SaveableStateProvider("page") { page() }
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

    private fun text(value: String) = composeTestRule.onAllNodesWithText(value).fetchSemanticsNodes().isNotEmpty()

    private fun focused(tag: String) = composeTestRule.onNodeWithTag(tag).assertIsFocused()

    private fun hasFocus(tag: String) = runCatching { focused(tag) }.isSuccess

    /** Down the panel until [tag] has the focus */
    private fun downTo(
        tag: String,
        limit: Int = 45,
    ) {
        repeat(limit) {
            if (!hasFocus(tag)) press("down")
        }
        focused(tag)
    }

    private fun focusKey(tag: String) {
        repeat(6) {
            if (!hasFocus(tag)) press("right")
        }
        focused(tag)
    }

    // The table of the main button

    @Test
    fun theMainButtonOfEveryState() {
        data class Expected(
            val availability: SeerrAvailability,
            val canRequest: Boolean,
            val canBlock: Boolean,
            val label: Int,
            val movie: MainAction,
            val series: MainAction,
        )
        val table =
            listOf(true, false).flatMap { perm ->
                listOf(
                    Expected(
                        SeerrAvailability.UNKNOWN,
                        perm,
                        perm,
                        if (perm) R.string.request else R.string.personal_discover_not_available,
                        if (perm) MainAction.REQUEST else MainAction.NONE,
                        if (perm) MainAction.REQUEST else MainAction.NONE,
                    ),
                    Expected(
                        SeerrAvailability.PENDING,
                        perm,
                        perm,
                        R.string.personal_discover_requested,
                        MainAction.NONE,
                        MainAction.REQUEST,
                    ),
                    Expected(
                        SeerrAvailability.PROCESSING,
                        perm,
                        perm,
                        R.string.personal_discover_coming,
                        MainAction.NONE,
                        MainAction.REQUEST,
                    ),
                    Expected(SeerrAvailability.AVAILABLE, perm, perm, R.string.personal_discover_go_to, MainAction.GO_TO, MainAction.GO_TO),
                    Expected(
                        SeerrAvailability.PARTIALLY_AVAILABLE,
                        perm,
                        perm,
                        R.string.personal_discover_go_to,
                        MainAction.GO_TO,
                        MainAction.GO_TO,
                    ),
                    Expected(SeerrAvailability.DELETED, perm, perm, R.string.personal_discover_gone, MainAction.NONE, MainAction.NONE),
                    Expected(
                        SeerrAvailability.BLOCKLISTED,
                        perm,
                        perm,
                        if (perm) R.string.personal_discover_unblock else R.string.personal_discover_excluded,
                        if (perm) MainAction.UNBLOCK else MainAction.NONE,
                        if (perm) MainAction.UNBLOCK else MainAction.NONE,
                    ),
                )
            }
        table.forEach {
            listOf(false to it.movie, true to it.series).forEach { (series, action) ->
                val button = mainButton(it.availability, series, it.canRequest, it.canBlock)
                assertEquals("$it", it.label to action, button.label to button.action)
            }
        }
        assertEquals(SeerrAvailability.entries.size * 2, table.size)
    }

    @Test
    fun notRequestedWithoutPermission() {
        showMovie(permissions = 0)
        assertTrue(text("Non disponibile"))
        focused("main_button_faint")
        press("ok")
        assertFalse(exists("player_panel"))
        verify(exactly = 0) { movieModel.requestOnClick() }
    }

    @Test
    fun aRequestedMovieDoesNothing() {
        showMovie(DiscoverFixture.movie(SeerrAvailability.PENDING))
        assertTrue(text("Richiesto"))
        focused("main_button_faint")
        press("ok")
        assertFalse(exists("player_panel"))
        assertFalse(exists("control_request"))
    }

    @Test
    fun aSeriesComingCanAskForMoreSeasons() {
        showSeries(availability = SeerrAvailability.PROCESSING)
        assertTrue(text("In arrivo"))
        press("ok")
        assertTrue(exists("player_panel"))
        verify { seriesModel.requestOnClick() }
    }

    @Test
    fun availableOpensTheTitle() {
        showMovie(DiscoverFixture.movie(SeerrAvailability.AVAILABLE))
        assertTrue(text("Vai alla scheda"))
        assertFalse(exists("control_request"))
        press("ok")
        verify { movieModel.goTo(any(), any()) }
    }

    @Test
    fun partiallyAvailableHasTheRequestKeyToo() {
        showSeries(permissions = 0, availability = SeerrAvailability.PARTIALLY_AVAILABLE)
        press("ok")
        verify { seriesModel.goTo(any(), any()) }
        focusKey("control_request")
        press("ok")
        assertTrue(exists("player_panel"))
        press("back")
        assertFalse(exists("player_panel"))
        focused("control_request")
    }

    @Test
    fun deletedIsNotAnAction() {
        showMovie(DiscoverFixture.movie(SeerrAvailability.DELETED))
        assertTrue(text("Non più disponibile"))
        focused("main_button_faint")
    }

    @Test
    fun excludedWithAndWithoutPermission() {
        showMovie(DiscoverFixture.movie(SeerrAvailability.BLOCKLISTED), permissions = DiscoverFixture.MANAGE_BLOCKLIST)
        assertTrue(text("Togli dagli esclusi"))
        assertFalse(exists("control_exclude"))
        press("ok")
        verify(exactly = 1) { movieModel.toggleBlocklist() }
    }

    @Test
    fun excludedWithoutPermission() {
        showSeries(availability = SeerrAvailability.BLOCKLISTED)
        assertTrue(text("Escluso"))
        focused("main_button_faint")
    }

    @Test
    fun secondaryKeysOnlyWhenAvailable() {
        showMovie()
        listOf("control_request", "control_cancel", "control_exclude", "control_trailer").forEach { assertFalse(it, exists(it)) }
    }

    // Cancel & exclude ask first

    @Test
    fun cancelAsksForConfirmation() {
        showMovie(DiscoverFixture.movie(SeerrAvailability.PENDING)) { copy(canCancelRequest = true) }
        focusKey("control_cancel")
        press("ok")
        focused("confirm_keep")
        press("ok")
        focused("control_cancel")
        verify(exactly = 0) { movieModel.cancelRequest(any()) }

        press("ok", "down", "ok")
        verify(exactly = 1) { movieModel.cancelRequest(1) }
        assertFalse(exists("player_panel"))
        focused("main_button_faint")
        // The request is gone: its key leaves, the focus stays on the main button, which says so
        movieState.update { it.copy(movie = DataLoadingState.Success(DiscoverFixture.movie()), canCancelRequest = false) }
        settle()
        assertTrue(text("Richiedi"))
        focused("main_button")
    }

    @Test
    fun excludeAsksForConfirmation() {
        showSeries(permissions = DiscoverFixture.CAN_REQUEST or DiscoverFixture.MANAGE_BLOCKLIST)
        focusKey("control_exclude")
        press("ok", "back")
        verify(exactly = 0) { seriesModel.toggleBlocklist() }
        focused("control_exclude")
        press("ok", "down", "ok")
        verify(exactly = 1) { seriesModel.toggleBlocklist() }
        focused("main_button")
    }

    @Test
    fun aKeyGoneUnderTheFocusLeavesItOnTheMainButton() {
        showMovie(DiscoverFixture.movie(SeerrAvailability.PENDING)) { copy(canCancelRequest = true) }
        focusKey("control_cancel")
        movieState.update { it.copy(canCancelRequest = false) }
        settle()
        focused("main_button_faint")
    }

    // The request panel

    private fun sentMovie(): MovieRequest {
        val request = slot<MovieRequest>()
        verify(exactly = 1) { movieModel.request(capture(request)) }
        return request.captured
    }

    private fun sentSeries(): TvRequest {
        val request = slot<TvRequest>()
        verify(exactly = 1) { seriesModel.request(capture(request)) }
        return request.captured
    }

    @Test
    fun movieWithTheServerDefaults() {
        showMovie()
        press("ok")
        verify { movieModel.requestOnClick() }
        assertTrue(text("Richiedi La lanterna sul mare"))
        // Only one quality can be asked: no 4K switch
        assertFalse(exists("request_4k"))
        downTo("request_send")
        press("ok")
        val sent = sentMovie()
        assertEquals(1, sent.movieId)
        assertEquals(false, sent.is4k)
        assertEquals(10, sent.profileId)
        assertEquals("/media/film", sent.folder)
        assertFalse(exists("player_panel"))
        focused("main_button")
    }

    @Test
    fun movieWithChosenProfileAndFolderIn4k() {
        showMovie(enabled4k = true)
        press("ok")
        focused("request_4k")
        press("down", "ok")
        assertTrue(text("Qualsiasi"))
        press("down", "ok")
        focused("request_profile")
        press("down", "ok", "down", "ok")
        focused("request_folder")
        // Changing quality goes back to that quality's defaults
        press("up", "up", "ok")
        downTo("request_send")
        press("ok")
        val sent = sentMovie()
        assertEquals(true, sent.is4k)
        assertEquals(20, sent.profileId)
        assertEquals("/media/film-4k", sent.folder)
    }

    @Test
    fun movieKeepsTheChosenValues() {
        showMovie()
        press("ok")
        press("ok", "down", "ok")
        press("down", "ok", "down", "ok")
        downTo("request_send")
        press("ok")
        val sent = sentMovie()
        assertEquals(11, sent.profileId)
        assertEquals("/media/archivio", sent.folder)
    }

    @Test
    fun movieWithOnly4k() {
        showMovie(enabled = false, enabled4k = true)
        press("ok")
        assertFalse(exists("request_4k"))
        downTo("request_send")
        press("ok")
        assertEquals(true, sentMovie().is4k)
    }

    @Test
    fun movieWithNothingToChooseIsRequestedAtOnce() {
        showMovie(data = SeerrRequestData())
        press("ok")
        val sent = sentMovie()
        assertFalse(sent.is4k)
        assertNull(sent.profileId)
        assertNull(sent.folder)
        assertFalse(exists("player_panel"))
        focused("main_button")
    }

    @Test
    fun movieWithoutProfilesButTwoQualities() {
        showMovie(data = SeerrRequestData(), enabled4k = true)
        press("ok")
        focused("request_4k")
        assertFalse(exists("request_profile"))
        press("ok")
        downTo("request_send")
        press("ok")
        assertEquals(true, sentMovie().is4k)
    }

    @Test
    fun seriesWithNoSeasonChosenCannotBeSent() {
        showSeries()
        press("ok")
        downTo("request_send")
        press("ok")
        verify(exactly = 0) { seriesModel.request(any()) }
        assertTrue(exists("player_panel"))
    }

    @Test
    fun allSeasonsOfASeriesButTheOnesAlreadyThere() {
        showSeries(seasons = DiscoverFixture.seasons(4, available = 1, pending = 1))
        press("ok")
        assertTrue(text("8 Episodes  ·  Disponibile") || text("8 Episodi  ·  Disponibile"))
        downTo("season_all")
        press("ok")
        downTo("request_send")
        press("ok")
        assertEquals(setOf(2, 3, 4), sentSeries().seasons.toSet())
    }

    @Test
    fun thirtySeasonsKeepTheSendButtonInSight() {
        showSeries(seasons = DiscoverFixture.seasons(30))
        press("ok")
        assertTrue(exists("request_send"))
        downTo("season_30")
        assertTrue(exists("request_send"))
        press("ok", "down")
        focused("request_send")
        press("ok")
        assertEquals(listOf(30), sentSeries().seasons)
    }

    @Test
    fun seriesIn4kShowsThe4kStates() {
        showSeries(
            enabled4k = true,
            seasons = DiscoverFixture.seasons(3, available = 3),
            seasons4k = DiscoverFixture.seasons(3),
        )
        press("ok")
        focused("request_4k")
        assertTrue(text("8 Episodes  ·  Disponibile") || text("8 Episodi  ·  Disponibile"))
        press("ok")
        downTo("season_all")
        press("ok")
        downTo("request_send")
        press("ok")
        val sent = sentSeries()
        assertTrue(sent.is4k)
        assertEquals(setOf(1, 2, 3), sent.seasons.toSet())
        assertEquals(20, sent.profileId)
    }

    // Leaving the panel

    @Test
    fun backAndLeftGoOneLevelUp() {
        showMovie()
        press("ok", "ok")
        assertTrue(exists("profile_0"))
        press("back")
        focused("request_profile")
        press("ok", "left")
        focused("request_profile")
        press("left")
        assertFalse(exists("player_panel"))
        focused("main_button")
        press("ok", "back")
        assertFalse(exists("player_panel"))
        focused("main_button")
        verify(exactly = 0) { movieModel.request(any()) }
    }

    @Test
    fun aHeldLeftClosesOneLevelOnly() {
        showMovie()
        press("ok", "ok")
        window().performKeyInput {
            keyDown(Key.DirectionLeft)
            advanceEventTime(2000)
        }
        settle()
        assertTrue(exists("player_panel"))
        assertTrue(exists("request_profile"))
        window().performKeyInput { keyUp(Key.DirectionLeft) }
        settle()
        assertTrue(exists("player_panel"))
    }

    @Test
    fun leftWhileLoading() {
        showMovie(loading = LoadingState.Pending)
        press("ok")
        focused("panel_message")
        press("left")
        assertFalse(exists("player_panel"))
        focused("main_button")
    }

    @Test
    fun backWhileLoadingAndAfterAnError() {
        showMovie(loading = LoadingState.Loading)
        press("ok", "back")
        assertFalse(exists("player_panel"))
        focused("main_button")
        movieState.update { it.copy(profileLoading = LoadingState.Error("Nessuna risposta")) }
        press("ok")
        assertTrue(text("Nessuna risposta"))
        press("back")
        focused("main_button")
    }

    @Test
    fun releasingTheOkWhichOpensThePanelDoesNothing() {
        showMovie()
        window().performKeyInput {
            keyDown(Key.DirectionCenter)
            advanceEventTime(1500)
            keyUp(Key.DirectionCenter)
        }
        settle()
        assertTrue(exists("player_panel"))
        focused("request_profile")
        assertFalse(exists("profile_0"))
    }

    @Test
    fun theNewStateShowsOnTheMainButton() {
        showMovie()
        press("ok")
        downTo("request_send")
        press("ok")
        movieState.update { it.copy(movie = DataLoadingState.Success(DiscoverFixture.movie(SeerrAvailability.PENDING))) }
        settle()
        assertTrue(text("Richiesto"))
        focused("main_button_faint")
    }

    @Test
    fun aFailedRequestKeepsTheStateOfBefore() {
        // The view model shows the message & reads the title again: nothing changes
        showSeries()
        press("ok")
        downTo("season_1")
        press("ok")
        downTo("request_send")
        press("ok")
        assertTrue(text("Richiedi"))
        focused("main_button")
    }

    // The page

    @Test
    fun nothingButTheTitle() {
        showMovie(DiscoverFixture.movie(plot = null))
        assertFalse(exists("story_plot"))
        assertFalse(exists("story_logo"))
        focused("main_button")
        press("down", "up", "up")
        focused("main_button")
    }

    @Test
    fun aSlowServerSaysSoAndThePageKeepsTheFocus() {
        showMovie { copy(movie = DataLoadingState.Loading) }
        focused("discover_loading")
        assertFalse(text("Seerr non risponde ancora. Indietro per uscire."))
        composeTestRule.mainClock.advanceTimeBy(9000)
        composeTestRule.waitForIdle()
        assertTrue(composeTestRule.onAllNodesWithText("Seerr", substring = true).fetchSemanticsNodes().isNotEmpty())
        focused("discover_loading")
    }

    @Test
    fun cardsOpenTheirPageAndAreFoundAgain() {
        showMovie { copy(people = DiscoverFixture.people, similar = DiscoverFixture.similar) }
        press("down", "right", "ok")
        verify { movieModel.navigateTo(Destination.DiscoveredItem(DiscoverFixture.people[1])) }
        press("down", "right", "right")
        focused("card_similar_2")
        press("ok")
        verify { movieModel.navigateTo(Destination.DiscoveredItem(DiscoverFixture.similar[2])) }
        shown = false
        settle()
        shown = true
        settle()
        focused("card_similar_2")
    }

    @Test
    fun rowsHideTheCommandsAndTellAboutTheCard() {
        showMovie {
            copy(people = DiscoverFixture.people, similar = DiscoverFixture.similar, recommended = DiscoverFixture.recommended)
        }
        press("down")
        assertTrue(exists("controls_hidden"))
        press("down")
        assertTrue(text("Trama di Il faro."))
        press("down")
        assertTrue(text("Trama di La tempesta."))
        press("up", "up", "up")
        assertTrue(exists("controls"))
        focused("main_button")
    }

    @Test
    fun rowsArrivingLaterStayBelowAndKeepTheFocus() {
        showMovie()
        // The last row comes first, then the ones which go before it
        movieState.update { it.copy(recommended = DiscoverFixture.recommended) }
        settle()
        movieState.update { it.copy(similar = DiscoverFixture.similar) }
        settle()
        focused("main_button")
        press("down")
        focused("card_similar_0")
        // And one arriving above the focused row does not take the focus from it
        movieState.update { it.copy(people = DiscoverFixture.people) }
        settle()
        focused("card_similar_0")
        press("up")
        focused("card_people_0")
    }

    @Test
    fun manyRandomKeysNeverLoseTheFocus() {
        showSeries(
            permissions = DiscoverFixture.CAN_REQUEST or DiscoverFixture.MANAGE_BLOCKLIST,
            enabled4k = true,
            seasons = DiscoverFixture.seasons(8, available = 2, pending = 1),
            seasons4k = DiscoverFixture.seasons(8),
            availability = SeerrAvailability.PENDING,
        ) {
            copy(
                canCancelRequest = true,
                people = DiscoverFixture.people,
                similar = DiscoverFixture.similar,
                recommended = DiscoverFixture.recommended,
            )
        }
        val random = Random(42)
        val names = listOf("up", "down", "left", "right", "ok", "ok", "down", "back")
        var panels = 0
        repeat(200) {
            // Back on the page itself leaves it, which is the app's job
            val name = names.random(random).takeIf { key -> key != "back" || exists("player_panel") } ?: "right"
            window().performKeyInput { pressKey(keyNames.getValue(name)) }
            composeTestRule.mainClock.advanceTimeBy(300)
            composeTestRule.waitForIdle()
            // The window of the trailers or of the plot has its own tests
            val focused = composeTestRule.onAllNodes(isFocused()).fetchSemanticsNodes()
            assertTrue("No focus after press $it, $name", focused.isNotEmpty())
            if (exists("player_panel")) panels++
        }
        assertTrue("The panel was never open", panels > 0)
    }

    @Test
    fun theSettingIsOffByDefaultAndTheBackdropFollowsIt() {
        val off = DiscoverFixture.preferences
        val on =
            UserPreferences(
                off.appPreferences
                    .toBuilder()
                    .apply { interfacePreferences = interfacePreferences.toBuilder().setNewInterface(true).build() }
                    .build(),
                null,
            )
        listOf(SeerrItemType.MOVIE, SeerrItemType.TV, SeerrItemType.PERSON).forEach {
            val page = Destination.DiscoveredItem(DiscoverFixture.title(1, "x", it))
            assertFalse(hasOwnBackdrop(off, page))
            assertEquals(it != SeerrItemType.PERSON, hasOwnBackdrop(on, page))
        }
        assertFalse(hasOwnBackdrop(on, Destination.Discover))
    }

    @Test
    fun thePageTakesTheWholeScreenFromTheMenusContainer() {
        val destination = Destination.DiscoveredItem(DiscoverFixture.title(1, "x"))
        composeTestRule.setContent {
            Box(Modifier.fillMaxSize().testTag("screen")) {
                val padding = pagePadding(destination)
                Box(
                    Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .wholeScreen(padding)
                        .testTag("page"),
                )
            }
        }
        val screen = composeTestRule.onNodeWithTag("screen").fetchSemanticsNode()
        val page = composeTestRule.onNodeWithTag("page").fetchSemanticsNode()
        assertEquals(screen.positionInRoot, page.positionInRoot)
        assertEquals(screen.size, page.size)
    }

    @Test
    fun postersAreAskedAtTheSizeShown() {
        assertEquals(
            "https://image.tmdb.org/t/p/w342/a.jpg",
            posterUrl("https://image.tmdb.org/t/p/w500/a.jpg", 230, 344),
        )
        assertEquals("poster/1", posterUrl("poster/1", 230, 344))
        assertNull(posterUrl(null, 230, 344))
    }

    @Test
    fun personTitlesInTheirOrderAndOkOpensThem() {
        val titles = DiscoverFixture.similar
        var opened: String? = null
        show { DiscoverPersonContent("Ada Riva", titles, 0, onClick = { opened = it.title }) }
        assertTrue(text("Ada Riva"))
        focused("card_person_0")
        press("right", "down")
        focused("card_person_7")
        press("ok")
        assertEquals("Approdo", opened)
        shown = false
        settle()
        shown = true
        settle()
        focused("card_person_7")
    }

    @Test
    fun aPersonWithoutTitles() {
        show { DiscoverPersonContent("Ada Riva", emptyList(), 0, onClick = {}) }
        assertTrue(text("Nessun risultato") || text("No results"))
    }
}
