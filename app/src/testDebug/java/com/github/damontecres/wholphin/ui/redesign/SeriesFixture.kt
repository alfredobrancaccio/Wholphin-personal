package com.github.damontecres.wholphin.ui.redesign

import android.content.Context
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.data.model.Person
import com.github.damontecres.wholphin.services.SeerrService
import com.github.damontecres.wholphin.ui.detail.series.SeasonEpisodeIds
import com.github.damontecres.wholphin.util.GetEpisodesRequestHandler
import com.github.damontecres.wholphin.util.GetItemsRequestHandler
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.flowOf
import org.jellyfin.sdk.api.client.ApiClient
import org.jellyfin.sdk.api.client.Response
import org.jellyfin.sdk.api.client.extensions.libraryApi
import org.jellyfin.sdk.api.client.extensions.showApi
import org.jellyfin.sdk.api.operations.LibraryApi
import org.jellyfin.sdk.api.operations.ShowApi
import org.jellyfin.sdk.model.api.BaseItemDto
import org.jellyfin.sdk.model.api.BaseItemDtoQueryResult
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.PersonKind
import org.jellyfin.sdk.model.api.UserItemDataDto
import org.jellyfin.sdk.model.api.request.GetEpisodesRequest
import org.jellyfin.sdk.model.api.request.GetNextUpRequest
import java.util.UUID

/** A series of three episodes a season, behind a server which the tests can slow down */
class SeriesFixture {
    fun uuid(name: String) = UUID.nameUUIDFromBytes(name.toByteArray())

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
    var seasonCount = 2
    private val seasons by lazy { (1..seasonCount).map { dto("S$it", BaseItemKind.SEASON, number = it) } }

    /** The numbers of the episodes of each season: some may be missing */
    var numbers = listOf(1, 2, 3)

    fun episodes(season: Int) = numbers.map { dto("S${season}E$it", BaseItemKind.EPISODE, it, season, played = it == 1) }

    var next = dto("S2E2", BaseItemKind.EPISODE, 2, 2)
    var failing: UUID? = null
    var empty = false

    /** What the server says is a favorite */
    var favorite: UUID? = null

    /** The seasons whose episodes were asked for, in order */
    val asked = mutableListOf<String>()
    var episodesGate: CompletableDeferred<Unit>? = null
    var seasonsGate: CompletableDeferred<Unit>? = null
    var nextGate: CompletableDeferred<Unit>? = null
    var peopleGate: CompletableDeferred<Unit>? = null
    var peopleFailing: UUID? = null

    /** The seasons & episodes whose people were asked for, in order */
    val askedPeople = mutableListOf<String>()

    /** The answers of the server: to be called after the dispatchers are set */
    fun setup() {
        mockkObject(GetItemsRequestHandler, GetEpisodesRequestHandler)
        coEvery { GetItemsRequestHandler.execute(any(), any()) } coAnswers {
            seasonsGate?.await()
            result(seasons)
        }
        coEvery { GetEpisodesRequestHandler.execute(any(), any()) } coAnswers {
            val season = secondArg<GetEpisodesRequest>().seasonId
            val number = seasons.indexOfFirst { it.id == season } + 1
            asked += "S$number"
            episodesGate?.await()
            if (season == failing) error("offline")
            result(if (empty) emptyList() else episodes(number))
        }
    }

    private fun <T> response(value: T) = mockk<Response<T>> { every { content } returns value }

    private fun result(items: List<BaseItemDto>) = response(BaseItemDtoQueryResult(items, items.size, 0))

    fun viewModel(initial: SeasonEpisodeIds?): SeriesPageViewModel {
        val library = mockk<LibraryApi>(relaxed = true)
        coEvery { library.getItem(any(), any()) } answers {
            val id = firstArg<UUID>()
            val season = seasons.firstOrNull { it.id == id }
            val marked = season?.takeIf { it.id == favorite }?.let { it.copy(userData = it.userData!!.copy(isFavorite = true)) }
            val episode = (1..seasonCount).flatMap(::episodes).firstOrNull { it.id == id }
            response(marked ?: season ?: episode ?: dto("series", BaseItemKind.SERIES))
        }
        val shows = mockk<ShowApi>(relaxed = true)
        coEvery { shows.getNextUp(any<GetNextUpRequest>()) } coAnswers {
            nextGate?.await()
            result(listOf(next))
        }
        coEvery { shows.getNextUp(seriesId = any()) } coAnswers {
            nextGate?.await()
            result(listOf(next))
        }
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
            peopleFavorites =
                mockk(relaxed = true) {
                    coEvery { getPeopleFor(any()) } coAnswers {
                        val item = firstArg<BaseItem>()
                        if (item.type != BaseItemKind.SERIES) askedPeople += item.name.orEmpty()
                        peopleGate?.await()
                        if (item.id == peopleFailing) error("offline")
                        if (item.type != BaseItemKind.SERIES) {
                            listOf(Person(uuid("cast ${item.name}"), "Cast di ${item.name}", null, PersonKind.ACTOR, null, false))
                        } else {
                            emptyList()
                        }
                    }
                },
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
}
