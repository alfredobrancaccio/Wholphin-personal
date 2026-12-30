package com.github.damontecres.wholphin.ui.redesign

import android.content.Intent
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.data.RestoredSession
import com.github.damontecres.wholphin.data.ServerRepository
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.preferences.AppPreferences
import com.github.damontecres.wholphin.preferences.UserPreferences
import com.github.damontecres.wholphin.preferences.updateInterfacePreferences
import com.github.damontecres.wholphin.services.ImageUrlService
import com.github.damontecres.wholphin.services.IntentResult
import com.github.damontecres.wholphin.services.IntentService
import com.github.damontecres.wholphin.services.NavigationManager
import com.github.damontecres.wholphin.services.UserPreferencesService
import com.github.damontecres.wholphin.test.currentUser
import com.github.damontecres.wholphin.ui.LocalImageUrlService
import com.github.damontecres.wholphin.ui.detail.movie.MovieState
import com.github.damontecres.wholphin.ui.detail.movie.MovieViewModel
import com.github.damontecres.wholphin.ui.detail.series.SeasonEpisodeIds
import com.github.damontecres.wholphin.ui.nav.Destination
import com.github.damontecres.wholphin.ui.redesign.dialogs.LocalPanelWindows
import com.github.damontecres.wholphin.ui.theme.WholphinTheme
import com.github.damontecres.wholphin.util.DataLoadingState
import com.github.damontecres.wholphin.util.WholphinDispatchers
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.jellyfin.sdk.api.client.ApiClient
import org.jellyfin.sdk.api.client.Response
import org.jellyfin.sdk.api.client.extensions.libraryApi
import org.jellyfin.sdk.api.client.extensions.showApi
import org.jellyfin.sdk.api.operations.LibraryApi
import org.jellyfin.sdk.api.operations.ShowApi
import org.jellyfin.sdk.model.api.BaseItemDto
import org.jellyfin.sdk.model.api.BaseItemDtoQueryResult
import org.jellyfin.sdk.model.api.BaseItemKind
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.UUID

/** Where an episode or season opened on its own goes, and what Back does there. Only made up data */
@Config(sdk = [34], qualifiers = "it-w960dp-h540dp-land-mdpi")
@RunWith(RobolectricTestRunner::class)
class SeriesPlaceTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private val series = UUID(1, 1)
    private val season = UUID(1, 2)
    private val id = UUID(1, 3)
    private val library = mockk<LibraryApi>()
    private val shows = mockk<ShowApi>()
    private val api =
        mockk<ApiClient> {
            every { libraryApi } returns library
            every { showApi } returns shows
        }

    private fun <T> response(value: T) = mockk<Response<T>> { every { content } returns value }

    private fun result(vararg items: BaseItemDto) = response(BaseItemDtoQueryResult(items.toList(), items.size, 0))

    private fun episode(
        seriesId: UUID? = series,
        seasonId: UUID? = season,
    ) = BaseItemDto(
        id = id,
        type = BaseItemKind.EPISODE,
        name = "Il guardiano",
        seriesId = seriesId,
        seasonId = seasonId,
        parentIndexNumber = 2,
        indexNumber = 4,
    )

    private fun season(seriesId: UUID?) =
        BaseItemDto(id = id, type = BaseItemKind.SEASON, name = "Stagione 2", seriesId = seriesId, indexNumber = 2)

    private fun answer(item: BaseItemDto) = coEvery { library.getItem(id, any()) } returns response(item)

    private fun place() = SeriesPlaceViewModel(api, id).place.value

    private fun found() = (place() as DataLoadingState.Success).data

    @Before
    fun setup() {
        WholphinDispatchers.IO = Dispatchers.Unconfined
    }

    @After
    fun tearDown() {
        WholphinDispatchers.IO = Dispatchers.IO
    }

    @Test
    fun aCompleteEpisodeIsInItsSeason() {
        answer(episode())
        assertEquals(SeriesPlace.InSeries(series, SeasonEpisodeIds(season, 2, id, 4)), found())
    }

    @Test
    fun withoutItsSeasonItIsLookedForInTheSeries() {
        answer(episode(seasonId = null))
        coEvery { shows.getEpisodes(seriesId = series) } returns result(episode())
        assertEquals(SeriesPlace.InSeries(series, SeasonEpisodeIds(season, 2, id, 4)), found())
        // Only its number is known
        coEvery { shows.getEpisodes(seriesId = series) } returns result(episode(seasonId = null))
        coEvery { shows.getSeasons(seriesId = series) } returns
            result(BaseItemDto(id = season, type = BaseItemKind.SEASON, indexNumber = 2))
        assertEquals(SeriesPlace.InSeries(series, SeasonEpisodeIds(season, 2, id, 4)), found())
    }

    @Test
    fun notFoundOrFailedTheSeriesOpensAnyway() {
        answer(episode(seasonId = null))
        coEvery { shows.getEpisodes(seriesId = series) } returns result()
        assertEquals(SeriesPlace.InSeries(series, null), found())
        coEvery { shows.getEpisodes(seriesId = series) } throws IllegalStateException("offline")
        assertEquals(SeriesPlace.InSeries(series, null), found())
    }

    @Test
    fun aSeasonOpensItsSeriesThere() {
        answer(season(series))
        assertEquals(SeriesPlace.InSeries(series, SeasonEpisodeIds(id, 2, null, null)), found())
    }

    @Test
    fun withoutASeries() {
        answer(episode(seriesId = null))
        assertEquals(SeriesPlace.Alone, found())
        answer(season(null))
        assertEquals(SeriesPlace.Nowhere, found())
    }

    private fun preferences(new: Boolean) =
        UserPreferences(AppPreferences.getDefaultInstance().updateInterfacePreferences { newInterface = new }, null)

    /** What the rows of the Android TV home send: the id & kind, no numbers */
    private fun fromIntent(type: BaseItemKind): Destination {
        val preferencesService = mockk<UserPreferencesService>()
        every { preferencesService.flow } returns
            flowOf(UserPreferences(AppPreferences.newBuilder().apply { signInAutomatically = true }.build(), null))
        val user = currentUser()
        val repository = mockk<ServerRepository>(relaxed = true)
        every { repository.current } returns MutableStateFlow(user)
        coEvery { repository.restoreLastSession() } returns RestoredSession.Success(user)
        val service = IntentService(api, repository, preferencesService)
        val intent =
            Intent(Intent.ACTION_VIEW)
                .putExtra(IntentService.INTENT_ITEM_ID, id.toString())
                .putExtra(IntentService.INTENT_ITEM_TYPE, type.serialName)
        return (runBlocking { service.parseIntent(intent) } as IntentResult.Target).destinations.single()
    }

    private val navigation = NavigationManager()
    private lateinit var back: () -> Unit

    /** The app's stack: a home & [destination] over it */
    private fun open(
        destination: Destination,
        new: Boolean = true,
        alone: @Composable () -> Unit = { Text("video") },
    ) {
        val stack = mutableStateListOf<Destination>(Destination.Home(), destination)
        navigation.backStack = stack
        composeTestRule.setContent {
            val owner = LocalOnBackPressedDispatcherOwner.current!!
            back = { owner.onBackPressedDispatcher.onBackPressed() }
            WholphinTheme {
                CompositionLocalProvider(
                    LocalPanelWindows provides new,
                    LocalImageUrlService provides mockk<ImageUrlService>(relaxed = true),
                ) {
                    NavDisplay(
                        backStack = stack,
                        onBack = { navigation.goBack() },
                        entryDecorators = listOf(rememberSaveableStateHolderNavEntryDecorator()),
                        entryProvider = { key ->
                            NavEntry(key) {
                                if (key is Destination.MediaItem) {
                                    InSeriesPage(
                                        preferences(new),
                                        key,
                                        redesigned = {
                                            SeriesPlacePage(
                                                preferences(new),
                                                key,
                                                viewModel = remember { SeriesPlaceViewModel(api, key.itemId) },
                                                series = { Text("serie ${it.initial?.seasonNumber} ${it.initial?.episodeNumber}") },
                                                failed = { Text("errore ${it.exception?.message}") },
                                                alone = alone,
                                            )
                                        },
                                        original = { Text("originale") },
                                    )
                                } else {
                                    Text("partenza")
                                }
                            }
                        },
                    )
                }
            }
        }
        composeTestRule.waitForIdle()
    }

    /** One press goes back to where it was opened from */
    private fun backGoesToTheStart() {
        assertEquals(2, navigation.backStack.size)
        composeTestRule.runOnUiThread { back() }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("partenza").assertExists()
        assertEquals(1, navigation.backStack.size)
    }

    @Test
    fun anEpisodeFromAnIntentAndBack() {
        answer(episode())
        val destination = fromIntent(BaseItemKind.EPISODE)
        assertEquals(Destination.MediaItem(id, BaseItemKind.EPISODE), destination)
        open(destination)
        composeTestRule.onNodeWithText("serie 2 4").assertExists()
        backGoesToTheStart()
    }

    @Test
    fun aSeasonFromAnIntentAndBack() {
        answer(season(series))
        open(fromIntent(BaseItemKind.SEASON))
        composeTestRule.onNodeWithText("serie 2 null").assertExists()
        backGoesToTheStart()
    }

    @Test
    fun aSeasonWithoutASeriesSaysSoAndBack() {
        answer(season(null))
        open(fromIntent(BaseItemKind.SEASON))
        composeTestRule.onNodeWithText("Impossibile trovare la serie di questa stagione").assertExists()
        composeTestRule.onNodeWithTag("discover_message").assertExists()
        composeTestRule.onNode(isFocused()).assertExists()
        backGoesToTheStart()
    }

    @Test
    fun loadingThenTheErrorAndBack() {
        val gate = CompletableDeferred<Unit>()
        coEvery { library.getItem(id, any()) } coAnswers {
            gate.await()
            error("offline")
        }
        // The ring goes on turning: the clock is moved by hand
        composeTestRule.mainClock.autoAdvance = false
        open(Destination.MediaItem(id, BaseItemKind.EPISODE))
        listOf("serie", "video", "errore", "originale").forEach {
            composeTestRule.onNodeWithText(it, substring = true).assertDoesNotExist()
        }
        composeTestRule.runOnUiThread { gate.complete(Unit) }
        composeTestRule.mainClock.autoAdvance = true
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("errore offline").assertExists()
        backGoesToTheStart()
    }

    @Test
    fun theOriginalInterfaceIsUnchanged() {
        answer(episode())
        open(Destination.MediaItem(id, BaseItemKind.EPISODE), new = false)
        composeTestRule.onNodeWithText("originale").assertExists()
        backGoesToTheStart()
    }

    /** The video page with an episode: its own name, its commands & no loose episodes */
    @Test
    fun anEpisodeAloneInTheVideoPage() {
        answer(episode(seriesId = null))
        val item = BaseItem(episode(seriesId = null))
        val viewModel =
            mockk<MovieViewModel>(relaxed = true) {
                every { state } returns
                    MutableStateFlow(MovieState(loading = DataLoadingState.Success(item), similar = listOf(item)))
                every { serverRepository } returns
                    mockk(relaxed = true) { every { currentUserDtoFlow } returns MutableStateFlow(null) }
            }
        val destination = Destination.MediaItem(id, BaseItemKind.EPISODE)
        open(destination) {
            MovieScreen(preferences(true), destination, viewModel = viewModel, playlists = {}, collectionRows = NoCollectionRows)
        }
        composeTestRule.mainClock.advanceTimeBy(1500)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Il guardiano").assertExists()
        listOf("control_watched", "control_favorite", "control_more").forEach { composeTestRule.onNodeWithTag(it).assertExists() }
        composeTestRule.onNode(hasText("film", substring = true, ignoreCase = true)).assertDoesNotExist()
        composeTestRule.onNodeWithText("Simili a questo").assertDoesNotExist()
        composeTestRule.onNode(isFocused()).performSemanticsAction(SemanticsActions.OnClick)
        verify { viewModel.navigateTo(Destination.Playback(id, 0L, resume = true)) }
        backGoesToTheStart()
    }
}
