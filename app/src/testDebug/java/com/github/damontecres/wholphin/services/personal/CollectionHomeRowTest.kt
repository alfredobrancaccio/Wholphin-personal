package com.github.damontecres.wholphin.services.personal

import com.github.damontecres.wholphin.data.model.HomeRowConfig
import com.github.damontecres.wholphin.services.HomeDataService
import com.github.damontecres.wholphin.util.GetItemsRequestHandler
import com.github.damontecres.wholphin.util.HomeRowLoadingState
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.unmockkAll
import kotlinx.coroutines.test.runTest
import org.jellyfin.sdk.api.client.ApiClient
import org.jellyfin.sdk.api.client.Response
import org.jellyfin.sdk.api.client.extensions.libraryApi
import org.jellyfin.sdk.api.operations.LibraryApi
import org.jellyfin.sdk.model.api.BaseItemDto
import org.jellyfin.sdk.model.api.BaseItemDtoQueryResult
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.request.GetItemsRequest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import java.util.UUID

/** The Home row of a collection: an episode put by hand stays one, and when "View more" is there */
class CollectionHomeRowTest {
    private fun id(name: String) = UUID.nameUUIDFromBytes(name.toByteArray())

    private val episode =
        BaseItemDto(id = id("episode"), type = BaseItemKind.EPISODE, seriesId = id("series"), seasonId = id("season"))
    private var parent = BaseItemKind.BOX_SET

    private fun <T> response(value: T) =
        mockk<Response<T>> {
            every { content } returns value
            every { getValue(any(), any()) } returns value
        }

    private val library = mockk<LibraryApi>(relaxed = true)
    private val api = mockk<ApiClient>(relaxed = true) { every { libraryApi } returns library }

    @Before
    fun setup() {
        coEvery { library.getItem(any(), any()) } answers { response(BaseItemDto(id = id("parent"), type = parent)) }
        mockkObject(GetItemsRequestHandler)
        coEvery { GetItemsRequestHandler.execute(any(), any()) } answers {
            val ids = secondArg<GetItemsRequest>().ids
            val items =
                ids?.map { BaseItemDto(id = it, type = BaseItemKind.SERIES) }
                    ?: listOf(episode).drop(secondArg<GetItemsRequest>().startIndex ?: 0)
            response(BaseItemDtoQueryResult(items, items.size, 0))
        }
    }

    @After
    fun tearDown() = unmockkAll()

    private suspend fun row(recursive: Boolean = false): List<BaseItemKind?> = load(recursive, 10).items.map { it?.type }

    private suspend fun load(
        recursive: Boolean,
        limit: Int,
    ): HomeRowLoadingState.Success {
        val service = HomeDataService(api, mockk(), mockk(relaxed = true), mockk(), mockk(), mockk(), mockk())
        val result =
            service.fetchDataForRow(
                row = HomeRowConfig.ByParent(parentId = id("parent"), recursive = recursive, title = "Row"),
                scope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Unconfined),
                prefs = mockk(relaxed = true),
                userDto = mockk(relaxed = true),
                libraries = emptyList(),
                limit = limit,
                isRefresh = false,
            )
        return result as HomeRowLoadingState.Success
    }

    @Test
    fun aCollectionKeepsItsEpisode() =
        runTest {
            assertEquals(listOf(BaseItemKind.EPISODE), row())
        }

    @Test
    fun viewMoreOnlyWhenTheRowLacksSomething() =
        runTest {
            fun has(count: Int) =
                coEvery { GetItemsRequestHandler.execute(any(), any()) } answers {
                    val start = secondArg<GetItemsRequest>().startIndex ?: 0
                    val end = minOf(start + (secondArg<GetItemsRequest>().limit ?: count), count)
                    val items =
                        (start until end).map { BaseItemDto(id = id("movie$it"), type = BaseItemKind.MOVIE) }
                    response(BaseItemDtoQueryResult(items, count, 0))
                }
            // Fewer than the limit, as many & more
            listOf(3 to false, 10 to false, 11 to true).forEach { (count, more) ->
                has(count)
                val row = load(recursive = false, limit = 10)
                assertEquals("with $count", more, row.showViewMore)
                assertEquals("with $count", if (more) id("parent") else null, row.collection?.id)
            }
            // A row which looks inside the series: the same, by what it holds
            listOf(10 to false, 11 to true).forEach { (count, more) ->
                has(count)
                assertEquals("inside, $count", more, load(recursive = true, limit = 10).showViewMore)
            }
            // The rows of anything else are as before
            parent = BaseItemKind.COLLECTION_FOLDER
            has(10)
            val row = load(recursive = false, limit = 10)
            assertEquals(true, row.showViewMore)
            assertEquals(null, row.collection)
        }

    @Test
    fun theOtherRowsStillShowTheSeries() =
        runTest {
            parent = BaseItemKind.COLLECTION_FOLDER
            assertEquals(listOf(BaseItemKind.SERIES), row())
            parent = BaseItemKind.BOX_SET
            assertEquals(listOf(BaseItemKind.SERIES), row(recursive = true))
        }
}
