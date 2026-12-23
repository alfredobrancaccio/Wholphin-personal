package com.github.damontecres.wholphin.ui.redesign

import android.content.Context
import com.github.damontecres.wholphin.services.SeerrService
import com.github.damontecres.wholphin.ui.detail.series.SeasonEpisodeIds
import com.github.damontecres.wholphin.util.GetEpisodesRequestHandler
import com.github.damontecres.wholphin.util.GetItemsRequestHandler
import com.github.damontecres.wholphin.util.WholphinDispatchers
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.unmockkAll
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.jellyfin.sdk.api.client.ApiClient
import org.jellyfin.sdk.api.client.Response
import org.jellyfin.sdk.api.client.extensions.libraryApi
import org.jellyfin.sdk.api.client.extensions.showApi
import org.jellyfin.sdk.api.operations.LibraryApi
import org.jellyfin.sdk.api.operations.ShowApi
import org.jellyfin.sdk.model.api.BaseItemDto
import org.jellyfin.sdk.model.api.BaseItemDtoQueryResult
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.UserItemDataDto
import org.jellyfin.sdk.model.api.request.GetEpisodesRequest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import java.util.UUID

/** Which season & episode the new series page opens on, and where it goes afterwards */
@OptIn(ExperimentalCoroutinesApi::class)
class SeriesPageViewModelTest {
    private fun uuid(name: String) = UUID.nameUUIDFromBytes(name.toByteArray())

    private fun dto(
        name: String,
        type: BaseItemKind,
        number: Int? = null,
        season: Int? = null,
        played: Boolean = false,
    ) = BaseItemDto(
        id = uuid(name),
        type = type,
        name = name,
        indexNumber = number,
        parentIndexNumber = season,
        parentId = season?.let { uuid("S$it") },
        seasonId = season?.let { uuid("S$it") },
        userData =
            UserItemDataDto(
                playbackPositionTicks = 0,
                playCount = 0,
                isFavorite = false,
                played = played,
                key = name,
                itemId = uuid(name),
            ),
    )

    private val seriesId = uuid("series")
    private val seasons = (1..2).map { dto("S$it", BaseItemKind.SEASON, number = it) }

    private fun episodes(season: Int) = (1..3).map { dto("S${season}E$it", BaseItemKind.EPISODE, it, season, played = it == 1) }

    private var next = episodes(2)[1]
    private var failing: UUID? = null

    private fun <T> response(value: T) = mockk<Response<T>> { every { content } returns value }

    private fun result(items: List<BaseItemDto>) = response(BaseItemDtoQueryResult(items, items.size, 0))

    @Before
    fun setup() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        WholphinDispatchers.IO = UnconfinedTestDispatcher()
        mockkObject(GetItemsRequestHandler, GetEpisodesRequestHandler)
        coEvery { GetItemsRequestHandler.execute(any(), any()) } answers { result(seasons) }
        coEvery { GetEpisodesRequestHandler.execute(any(), any()) } answers {
            val season = secondArg<GetEpisodesRequest>().seasonId
            if (season == failing) error("offline")
            result(episodes(seasons.indexOfFirst { it.id == season } + 1))
        }
    }

    @After
    fun tearDown() {
        unmockkAll()
        Dispatchers.resetMain()
        WholphinDispatchers.IO = Dispatchers.IO
    }

    private fun viewModel(initial: SeasonEpisodeIds?): SeriesPageViewModel {
        val library = mockk<LibraryApi>(relaxed = true)
        coEvery { library.getItem(any(), any()) } answers { response(dto("series", BaseItemKind.SERIES)) }
        val shows = mockk<ShowApi>(relaxed = true)
        coEvery { shows.getNextUp(any<org.jellyfin.sdk.model.api.request.GetNextUpRequest>()) } answers { result(listOf(next)) }
        coEvery { shows.getNextUp(seriesId = any()) } answers { result(listOf(next)) }
        val api = mockk<ApiClient>(relaxed = true)
        every { api.libraryApi } returns library
        every { api.showApi } returns shows
        val seerr = mockk<SeerrService>(relaxed = true) { every { active } returns flowOf(false) }
        return SeriesPageViewModel(
            api = api,
            context = mockk<Context>(relaxed = true),
            serverRepository = mockk(relaxed = true),
            navigationManager = mockk(relaxed = true),
            itemPlaybackRepository = mockk(relaxed = true),
            themeSongPlayer = mockk(relaxed = true),
            favoriteWatchManager = mockk(relaxed = true),
            peopleFavorites = mockk(relaxed = true),
            trailerService = mockk(relaxed = true),
            extrasService = mockk(relaxed = true),
            streamChoiceService = mockk(relaxed = true),
            serverReportService = mockk(relaxed = true),
            userPreferencesService = mockk(relaxed = true),
            backdropService = mockk(relaxed = true),
            seerrService = seerr,
            mediaManagementService = mockk(relaxed = true),
            seriesId = seriesId,
            initial = initial,
        )
    }

    private fun SeriesPageViewModel.shown() = state.value.run { Triple(season, entry!!.episode, entry!!.focus) }

    @Test
    fun fromTheSeriesTheNextEpisodesSeason() {
        val viewModel = viewModel(null)
        assertEquals(Triple(1, 1, false), viewModel.shown())
        assertEquals(
            next.id,
            viewModel.state.value.nextUp
                ?.id,
        )
    }

    @Test
    fun fromAnEpisodeThatEpisode() {
        val viewModel = viewModel(SeasonEpisodeIds(uuid("S1"), 1, uuid("S1E3"), 3))
        assertEquals(Triple(0, 2, true), viewModel.shown())
    }

    @Test
    fun fromASeasonItsFirstUnwatchedEpisode() {
        val viewModel = viewModel(SeasonEpisodeIds(uuid("S2"), 2, null, null))
        assertEquals(Triple(1, 1, true), viewModel.shown())
    }

    @Test
    fun anotherSeasonStartsFromItsFirstEpisode() {
        val viewModel = viewModel(null)
        viewModel.selectSeason(0)
        assertEquals(Triple(0, 0, true), viewModel.shown())
        assertEquals(uuid("S1"), viewModel.state.value.episodesSeason)
    }

    @Test
    fun aSeasonWhichFailsIsSaidSo() {
        val viewModel = viewModel(null)
        failing = uuid("S1")
        viewModel.selectSeason(0)
        assertEquals(true, viewModel.state.value.episodesFailed)
        assertEquals(0, viewModel.state.value.episodes.size)
        // Choosing it again tries again
        failing = null
        viewModel.selectSeason(0)
        assertEquals(false, viewModel.state.value.episodesFailed)
        assertEquals(3, viewModel.state.value.episodes.size)
    }

    @Test
    fun comingBackFollowsTheNextEpisode() {
        val viewModel = viewModel(null)
        val before = viewModel.state.value.entry
        // The page being shown the first time, then coming back with nothing new
        viewModel.resume(onEpisode = false)
        viewModel.resume(onEpisode = true)
        assertEquals(before, viewModel.state.value.entry)
        next = episodes(2)[2]
        viewModel.resume(onEpisode = true)
        assertEquals(Triple(1, 2, true), viewModel.shown())
        // Even in another season
        next = episodes(1)[1]
        viewModel.resume(onEpisode = true)
        assertEquals(Triple(0, 1, true), viewModel.shown())
        // With the focus elsewhere nothing moves
        val entry = viewModel.state.value.entry
        next = episodes(2)[0]
        viewModel.resume(onEpisode = false)
        assertEquals(entry, viewModel.state.value.entry)
        assertEquals(
            next.id,
            viewModel.state.value.nextUp
                ?.id,
        )
    }

    @Test
    fun withoutNextEpisodeNothingBreaks() {
        coEvery { GetEpisodesRequestHandler.execute(any(), any()) } answers { result(emptyList()) }
        val viewModel = viewModel(null)
        assertEquals(0, viewModel.state.value.episodes.size)
        assertNull(viewModel.state.value.chosenStreams)
    }
}
