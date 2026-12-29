package com.github.damontecres.wholphin.services.personal

import com.github.damontecres.wholphin.data.model.HomeRowConfig
import com.github.damontecres.wholphin.data.model.HomeRowViewOptions
import com.github.damontecres.wholphin.preferences.UserPreferences
import com.github.damontecres.wholphin.services.DatePlayedService
import com.github.damontecres.wholphin.services.HomeDataService
import com.github.damontecres.wholphin.services.LatestNextUpService
import com.github.damontecres.wholphin.services.UserPreferencesService
import com.github.damontecres.wholphin.util.GetItemsRequestHandler
import com.github.damontecres.wholphin.util.HomeRowLoadingState
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.unmockkAll
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import org.jellyfin.sdk.api.client.ApiClient
import org.jellyfin.sdk.api.client.Response
import org.jellyfin.sdk.api.client.extensions.libraryApi
import org.jellyfin.sdk.api.operations.LibraryApi
import org.jellyfin.sdk.model.api.BaseItemDto
import org.jellyfin.sdk.model.api.BaseItemDtoQueryResult
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.UserItemDataDto
import org.jellyfin.sdk.model.api.request.GetItemsRequest
import org.jellyfin.sdk.model.api.request.GetLatestMediaRequest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test
import java.time.LocalDateTime
import java.util.UUID

/** An episode or a season is never shown on its own, only with "New interface" on */
class SeriesGroupingTest {
    private fun id(name: String) = UUID.nameUUIDFromBytes(name.toByteArray())

    private fun dto(
        name: String,
        type: BaseItemKind,
        series: String? = null,
    ) = BaseItemDto(id = id(name), type = type, name = name, seriesId = series?.let(::id))

    private fun episode(
        name: String,
        series: String?,
    ) = dto(name, BaseItemKind.EPISODE, series)

    private fun film(name: String) = dto(name, BaseItemKind.MOVIE)

    private fun <T> response(value: T) = mockk<Response<T>> { every { content } returns value }

    private fun result(items: List<BaseItemDto>) = response(BaseItemDtoQueryResult(items, items.size, 0))

    /** What the server has in the row, in its order */
    private var server = listOf<BaseItemDto>()

    /** The series asked for, one list a request */
    private val seriesAsked = mutableListOf<List<UUID>>()
    private val pagesAsked = mutableListOf<Int>()
    private var seriesFail = false

    private val library = mockk<LibraryApi>(relaxed = true)
    private val api = mockk<ApiClient>(relaxed = true) { every { libraryApi } returns library }

    @Before
    fun setup() {
        mockkObject(GetItemsRequestHandler)
        coEvery { GetItemsRequestHandler.execute(any(), any()) } answers {
            val request = secondArg<GetItemsRequest>()
            val ids = request.ids
            if (ids != null) {
                seriesAsked.add(ids.toList())
                if (seriesFail) error("offline")
                val series = server.filter { it.type != BaseItemKind.SERIES }.mapNotNull { it.seriesId }.toSet()
                result(ids.filter { it in series }.map { BaseItemDto(id = it, type = BaseItemKind.SERIES, name = "serie") })
            } else {
                pagesAsked += request.startIndex ?: 0
                result(server.drop(request.startIndex ?: 0).take(request.limit ?: server.size))
            }
        }
    }

    @After
    fun tearDown() = unmockkAll()

    private fun grouping() = SeriesGrouping(api, id("user"), false)

    private fun names(items: List<com.github.damontecres.wholphin.data.model.BaseItem?>) =
        items.map { item -> if (item?.type == BaseItemKind.SERIES) "serie:${item.id}" else item?.data?.name }

    private fun serie(name: String) = "serie:${id(name)}"

    private suspend fun row(limit: Int) = grouping().row(GetItemsRequest(), limit)

    @Test
    fun aSingleNewEpisodeBecomesItsSeries() =
        runTest {
            server = listOf(episode("e1", "A"))
            val (items, more) = row(10)
            assertEquals(listOf(serie("A")), names(items))
            assertEquals(false, more)
            assertEquals(listOf(listOf(id("A"))), seriesAsked)
        }

    @Test
    fun threeEpisodesOfASeriesAreOneCard() =
        runTest {
            server = listOf(episode("e1", "A"), episode("e2", "A"), episode("e3", "A"))
            assertEquals(listOf(serie("A")), names(row(10).first))
        }

    @Test
    fun anEpisodeASeasonAndTheSeriesAreOneCardWithoutAskingAgain() =
        runTest {
            server =
                listOf(
                    episode("e1", "A"),
                    dto("s1", BaseItemKind.SEASON, "A"),
                    BaseItemDto(id = id("A"), type = BaseItemKind.SERIES, name = "A"),
                )
            assertEquals(listOf(serie("A")), names(row(10).first))
            assertEquals(emptyList<List<UUID>>(), seriesAsked)
        }

    @Test
    fun filmsAndEpisodesKeepTheirOrderWithOneRequestForAllTheSeries() =
        runTest {
            server = listOf(film("f1"), episode("e1", "A"), film("f2"), episode("e2", "B"), episode("e3", "A"), film("f3"))
            assertEquals(listOf("f1", serie("A"), "f2", serie("B"), "f3"), names(row(10).first))
            assertEquals(listOf(listOf(id("A"), id("B"))), seriesAsked)
        }

    @Test
    fun aShortRowAsksForMoreUntilItIsFull() =
        runTest {
            server = listOf(episode("e1", "A"), episode("e2", "A"), film("f1"), film("f2"))
            val (items, more) = row(2)
            assertEquals(listOf(serie("A"), "f1"), names(items))
            assertEquals(listOf(0, 2), pagesAsked)
            assertEquals(true, more)
        }

    @Test
    fun atMostThreeRequestsForARow() =
        runTest {
            server = List(40) { episode("e$it", "A") }
            val (items, more) = row(5)
            assertEquals(listOf(serie("A")), names(items))
            assertEquals(listOf(0, 5, 10), pagesAsked)
            // There is more to see, so the row leads to "View more"
            assertEquals(true, more)
        }

    @Test
    fun anEpisodeWithoutASeriesStays() =
        runTest {
            server = listOf(episode("e1", null), episode("e2", null))
            assertEquals(listOf("e1", "e2"), names(row(10).first))
            assertEquals(emptyList<List<UUID>>(), seriesAsked)
        }

    @Test
    fun aServerErrorIsTheRowsError() {
        server = listOf(episode("e1", "A"))
        seriesFail = true
        assertThrows(IllegalStateException::class.java) { runTest { row(10) } }
    }

    @Test
    fun viewMoreKeepsOneCardASeriesAcrossItsPages() =
        runTest {
            server = listOf(episode("e1", "A"), film("f1")) + episode("e2", "A") + episode("e3", "B") +
                List(6) { film("g$it") }
            val list = grouping().paged(GetItemsRequest(), CoroutineScope(Dispatchers.Unconfined), pageSize = 2)
            // Only the first page was asked for
            assertEquals(listOf(0), pagesAsked)
            assertEquals(2, list.size)
            list.getBlocking(2)
            assertEquals(listOf(serie("A"), "f1", serie("B")), names(list.toList()).take(3))
            var index = 0
            while (list.indexOfBlocking { it?.data?.name == "g5" } < 0 && index < 20) index++
            assertEquals(9, list.size)
            assertEquals(1, names(list.toList()).count { it == serie("A") })
        }

    @Test
    fun aFailedPageIsAskedForAgain() =
        runTest {
            server = listOf(film("f1"), film("f2"), episode("e1", "A"), film("f3"))
            val list = grouping().paged(GetItemsRequest(), CoroutineScope(Dispatchers.Unconfined), pageSize = 2)
            seriesFail = true
            assert(runCatching { list.getBlocking(2) }.isFailure)
            seriesFail = false
            list.getBlocking(2)
            assertEquals(listOf("f1", "f2", serie("A"), "f3"), names(list.toList()))
        }

    private fun service(
        newInterface: Boolean,
        latestNextUp: LatestNextUpService = mockk(relaxed = true),
    ): HomeDataService {
        val preferences =
            mockk<UserPreferences> { every { appPreferences.interfacePreferences.newInterface } returns newInterface }
        return HomeDataService(
            api = api,
            authOkHttpClient = mockk(relaxed = true),
            serverRepository = mockk(relaxed = true),
            latestNextUpService = latestNextUp,
            imageUrlService = mockk(relaxed = true),
            suggestionService = mockk(relaxed = true),
            userPreferencesService = mockk<UserPreferencesService> { coEvery { getCurrent() } returns preferences },
        )
    }

    private suspend fun recentlyAdded(newInterface: Boolean): HomeRowLoadingState.Success {
        coEvery { library.getLatestMedia(any<GetLatestMediaRequest>()) } answers {
            response(server.take(firstArg<GetLatestMediaRequest>().limit ?: server.size))
        }
        return service(newInterface).fetchDataForRow(
            row = HomeRowConfig.RecentlyAdded(id("lib"), HomeRowViewOptions()),
            scope = CoroutineScope(Dispatchers.Unconfined),
            prefs = mockk(relaxed = true),
            userDto = mockk(relaxed = true) { every { id } returns this@SeriesGroupingTest.id("user") },
            libraries = emptyList(),
            limit = 3,
            isRefresh = false,
        ) as HomeRowLoadingState.Success
    }

    @Test
    fun recentlyAddedWithTheNewInterface() =
        runTest {
            server = listOf(episode("e1", "A"), episode("e2", "A"), film("f1"), film("f2"))
            assertEquals(listOf(serie("A"), "f1", "f2"), names(recentlyAdded(true).items))
        }

    @Test
    fun withTheNewInterfaceOffNothingChanges() =
        runTest {
            server = listOf(episode("e1", "A"), episode("e2", "A"), film("f1"), film("f2"))
            assertEquals(listOf("e1", "e2", "f1"), names(recentlyAdded(false).items))
            assertEquals(emptyList<List<UUID>>(), seriesAsked)
        }

    @Test
    fun continueWatchingKeepsTheMostRecentEpisodeOfASeries() {
        val items =
            listOf(episode("e2", "A"), film("f1"), episode("e1", "A"), episode("e3", "B"))
                .map {
                    com.github.damontecres.wholphin.data.model
                        .BaseItem(it, false)
                }
        assertEquals(listOf("e2", "f1", "e3"), items.onePerSeries().map { it.data.name })
    }

    private fun watched(
        name: String,
        series: String?,
        day: Int?,
    ) = com.github.damontecres.wholphin.data.model.BaseItem(
        dto(name, if (series == null) BaseItemKind.MOVIE else BaseItemKind.EPISODE, series).copy(
            userData =
                day?.let {
                    mockk<UserItemDataDto>(relaxed = true) {
                        every { lastPlayedDate } returns LocalDateTime.of(2026, 12, it, 20, 0)
                    }
                },
        ),
        false,
    )

    /** The combined row, the next episodes dated by the last one seen of their series */
    private suspend fun combined(
        resume: List<com.github.damontecres.wholphin.data.model.BaseItem>,
        nextUp: List<com.github.damontecres.wholphin.data.model.BaseItem>,
        nextUpDays: Map<String, Int?>,
    ): List<String?> {
        val dates =
            mockk<DatePlayedService> {
                coEvery { getLastPlayed(any()) } answers {
                    nextUpDays[firstArg<com.github.damontecres.wholphin.data.model.BaseItem>().data.name]
                        ?.let { LocalDateTime.of(2026, 12, it, 20, 0) }
                }
            }
        return LatestNextUpService(api, dates, mockk(), mockk())
            .buildCombined(resume, nextUp)
            .onePerSeries()
            .map { it.data.name }
    }

    @Test
    fun theMostRecentOfTheTwoRowsStandsForTheSeries() =
        runTest {
            val halfway = listOf(watched("half", "A", 5))
            val next = listOf(watched("next", "A", null))
            assertEquals(listOf("half"), combined(halfway, next, mapOf("next" to 1)))
            assertEquals(listOf("next"), combined(halfway, next, mapOf("next" to 20)))
            // The same date, or none: the one to resume
            assertEquals(listOf("half"), combined(halfway, next, mapOf("next" to 5)))
            assertEquals(listOf("half"), combined(listOf(watched("half", "A", null)), next, emptyMap()))
        }

    @Test
    fun filmsStayAmongTheSeries() =
        runTest {
            val resume = listOf(watched("f1", null, 9), watched("e1", "A", 8), watched("f2", null, 7), watched("e2", "A", 6))
            assertEquals(listOf("f1", "e1", "f2"), combined(resume, emptyList(), emptyMap()))
        }

    @Test
    fun theCombinedRowStaysFull() =
        runTest {
            val asked = mutableListOf<Int>()
            val started = listOf("e1", "e2", "e3").map { watched(it, "A", 9) } + watched("f1", null, 8) + watched("f2", null, 7)
            val latest =
                mockk<LatestNextUpService> {
                    coEvery { getResume(any(), any(), any(), any()) } answers {
                        asked += secondArg<Int>()
                        started.take(secondArg<Int>())
                    }
                    coEvery { getNextUp(any(), any(), any(), any(), any(), any()) } returns emptyList()
                    coEvery { buildCombined(any(), any()) } answers { firstArg() }
                }
            val row =
                service(true, latest).fetchDataForRow(
                    row = HomeRowConfig.ContinueWatchingCombined(HomeRowViewOptions()),
                    scope = CoroutineScope(Dispatchers.Unconfined),
                    prefs = mockk(relaxed = true),
                    userDto = mockk(relaxed = true) { every { id } returns this@SeriesGroupingTest.id("user") },
                    libraries = emptyList(),
                    limit = 3,
                    isRefresh = false,
                ) as HomeRowLoadingState.Success
            assertEquals(listOf(6), asked)
            assertEquals(listOf("e1", "f1", "f2"), row.items.map { it?.data?.name })
            assertEquals(true, row.showViewMore)
        }
}
