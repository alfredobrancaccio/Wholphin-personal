package com.github.damontecres.wholphin.services.personal

import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.util.GetItemsRequestHandler
import com.github.damontecres.wholphin.util.GetResumeItemsRequestHandler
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
import org.jellyfin.sdk.model.api.BaseItemDto
import org.jellyfin.sdk.model.api.BaseItemDtoQueryResult
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.request.GetItemsRequest
import org.jellyfin.sdk.model.api.request.GetNextUpRequest
import org.jellyfin.sdk.model.api.request.GetResumeItemsRequest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import java.util.UUID

/** The rows of a series library's Recommended tab & their "View more" */
class RecommendedSeriesTest {
    private fun id(name: String) = UUID.nameUUIDFromBytes(name.toByteArray())

    private fun episode(
        name: String,
        series: String,
    ) = BaseItemDto(id = id(name), type = BaseItemKind.EPISODE, name = name, seriesId = id(series))

    private fun result(items: List<BaseItemDto>) =
        mockk<Response<BaseItemDtoQueryResult>> { every { content } returns BaseItemDtoQueryResult(items, items.size, 0) }

    private val server = listOf(episode("e1", "A"), episode("e2", "A"), episode("e3", "B"))
    private val api = mockk<ApiClient>(relaxed = true)
    private val latest =
        GetItemsRequest(parentId = id("library"), includeItemTypes = listOf(BaseItemKind.EPISODE), recursive = true)
    private val resume = GetResumeItemsRequest(parentId = id("library"), includeItemTypes = listOf(BaseItemKind.EPISODE))

    @Before
    fun setup() {
        mockkObject(GetItemsRequestHandler)
        mockkObject(GetResumeItemsRequestHandler)
        coEvery { GetItemsRequestHandler.execute(any(), any()) } answers {
            val request = secondArg<GetItemsRequest>()
            val ids = request.ids
            if (ids != null) {
                result(ids.map { BaseItemDto(id = it, type = BaseItemKind.SERIES, name = "serie") })
            } else {
                result(server.drop(request.startIndex ?: 0).take(request.limit ?: server.size))
            }
        }
        coEvery { GetResumeItemsRequestHandler.execute(any(), any()) } answers { result(server) }
    }

    @After
    fun tearDown() = unmockkAll()

    private fun List<BaseItem?>.ids() = map { it?.id }

    private suspend fun row(
        request: Any,
        limit: Int = 10,
        plain: List<BaseItem?> = emptyList(),
    ) = recommendedSeriesRow(api, id("user"), request, limit) { plain }

    @Test
    fun latestEpisodesShowTheirSeriesOnce() =
        runTest {
            assertEquals(listOf(id("A"), id("B")), row(latest)!!.first.ids())
            val more = recommendedSeriesMore(api, id("user"), latest, 2, CoroutineScope(Dispatchers.Unconfined))
            assertEquals(listOf(id("A"), id("B")), more!!.ids())
        }

    @Test
    fun continueWatchingKeepsTheEpisodeOneCardASeries() =
        runTest {
            val (items, more) = row(resume, limit = 2)!!
            assertEquals(listOf(id("e1"), id("e3")), items.ids())
            assertEquals(true, more)
            val all = recommendedSeriesMore(api, id("user"), resume, 2, CoroutineScope(Dispatchers.Unconfined))
            assertEquals(listOf(id("e1"), id("e3")), all!!.ids())
        }

    @Test
    fun nextUpIsOneCardASeries() =
        runTest {
            val plain = server.map { BaseItem(it, true) }
            assertEquals(listOf(id("e1"), id("e3")), row(GetNextUpRequest(), plain = plain)!!.first.ids())
        }

    @Test
    fun theOtherRowsAndListsStayAsTheyAre() =
        runTest {
            val films = latest.copy(includeItemTypes = listOf(BaseItemKind.MOVIE))
            val byId = GetItemsRequest(ids = listOf(id("A")))
            val filmsResumed = resume.copy(includeItemTypes = listOf(BaseItemKind.MOVIE))
            listOf(films, byId, filmsResumed).forEach {
                assertNull(row(it))
                assertNull(recommendedSeriesMore(api, id("user"), it, 0, CoroutineScope(Dispatchers.Unconfined)))
            }
        }
}
