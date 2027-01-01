package com.github.damontecres.wholphin.services

import com.github.damontecres.wholphin.data.ServerRepository
import com.github.damontecres.wholphin.data.model.Playlist
import com.github.damontecres.wholphin.data.model.PlaylistItem
import com.github.damontecres.wholphin.ui.data.SortAndDirection
import com.github.damontecres.wholphin.ui.successQueryResult
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.jellyfin.sdk.api.client.ApiClient
import org.jellyfin.sdk.api.client.extensions.libraryApi
import org.jellyfin.sdk.api.client.extensions.showApi
import org.jellyfin.sdk.api.client.extensions.videoApi
import org.jellyfin.sdk.api.operations.LibraryApi
import org.jellyfin.sdk.api.operations.ShowApi
import org.jellyfin.sdk.api.operations.VideoApi
import org.jellyfin.sdk.model.UUID
import org.jellyfin.sdk.model.api.BaseItemDto
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.ItemFields
import org.jellyfin.sdk.model.api.ItemSortBy
import org.jellyfin.sdk.model.api.SortOrder
import org.jellyfin.sdk.model.api.request.GetEpisodesRequest
import org.jellyfin.sdk.model.api.request.GetItemsRequest
import org.junit.Assert
import org.junit.Before
import org.junit.Test

class PlaylistCreatorTest {
    private val mockApiClient = mockk<ApiClient>()
    private val mockLibraryApi = mockk<LibraryApi>()
    private val mockVideoApi = mockk<VideoApi>()

    private val playlistCreator =
        PlaylistCreator(mockk(relaxed = true), mockApiClient, mockk<ServerRepository>(relaxed = true))

    private val movie1 = movie("Movie 1")
    private val movie2 = movie("Movie 2")
    private val movie3 = movie("Movie 3")

    @Before
    fun setup() {
        every { mockApiClient.libraryApi } returns mockLibraryApi
        every { mockApiClient.videoApi } returns mockVideoApi
    }

    private fun movie(name: String) =
        BaseItemDto(
            id = UUID.randomUUID(),
            type = BaseItemKind.MOVIE,
            name = name,
            providerIds = mapOf("TmdbCollection" to TMDB_COLLECTION_ID),
        )

    private fun collection(
        displayOrder: String? = null,
        tmdbId: String? = TMDB_COLLECTION_ID,
    ) = BaseItemDto(
        id = UUID.randomUUID(),
        type = BaseItemKind.BOX_SET,
        displayOrder = displayOrder,
        providerIds = tmdbId?.let { mapOf("Tmdb" to it) },
    )

    private fun sortOf(collection: BaseItemDto): List<ItemSortBy>? {
        val request = slot<GetItemsRequest>()
        coVerify { mockLibraryApi.getItems(capture(request)) }
        Assert.assertEquals(collection.id, request.captured.parentId)
        return request.captured.sortBy?.toList()
    }

    private fun mockCollections(vararg collections: BaseItemDto) {
        coEvery {
            mockLibraryApi.getItemCollections(itemId = any(), fields = any())
        } returns successQueryResult(collections.toList())
    }

    private fun mockCollectionItems(
        collection: BaseItemDto,
        items: List<BaseItemDto>,
    ) {
        coEvery {
            mockLibraryApi.getItems(match<GetItemsRequest> { it.parentId == collection.id })
        } returns successQueryResult(items)
    }

    @Test
    fun `Movie only when setting is disabled`() =
        runTest {
            val result = playlistCreator.createFrom(movie2)
            Assert.assertEquals(listOf(movie2.id), (result as PlaylistCreationResult.Success).playlist.items.map { it.id })
            Assert.assertTrue(result.playlist.items.none { it is PlaylistItem.Media && it.fromMovieCollection })
            coVerify(exactly = 0) { mockLibraryApi.getItemCollections(itemId = any(), fields = any()) }
        }

    @Test
    fun `Queue also gets the previous movies of the collection`() =
        runTest {
            val collection = collection()
            mockCollections(collection)
            mockCollectionItems(collection, listOf(movie1, movie2, movie3))

            val result =
                playlistCreator.createFrom(movie2, movieCollectionNextUp = true, includePrevious = true)
                    as PlaylistCreationResult.Success
            Assert.assertEquals(listOf(movie1.id), result.previous.map { it.id })
            Assert.assertEquals(listOf(movie2.id, movie3.id), result.playlist.items.map { it.id })
        }

    @Test
    fun `Movie followed by next movies in collection`() =
        runTest {
            val collection = collection()
            mockCollections(collection)
            mockCollectionItems(collection, listOf(movie1, movie2, movie3))

            val result = playlistCreator.createFrom(movie2, movieCollectionNextUp = true)
            Assert.assertEquals(
                listOf(movie2.id, movie3.id),
                (result as PlaylistCreationResult.Success).playlist.items.map { it.id },
            )

            val request = slot<GetItemsRequest>()
            coVerify { mockLibraryApi.getItems(capture(request)) }
            Assert.assertEquals(listOf(BaseItemKind.MOVIE), request.captured.includeItemTypes)
            Assert.assertTrue(
                result.playlist.items.all { it is PlaylistItem.Media && it.fromMovieCollection },
            )
        }

    @Test
    fun `The next movie follows the collection's own order, whichever it is`() =
        runTest {
            listOf(null, "SortName", "PremiereDate", "Default").forEach { displayOrder ->
                val collection = collection(displayOrder)
                mockCollections(collection)
                mockCollectionItems(collection, listOf(movie3, movie2, movie1))

                val result = playlistCreator.createFrom(movie2, movieCollectionNextUp = true)
                Assert.assertEquals(
                    listOf(movie2.id, movie1.id),
                    (result as PlaylistCreationResult.Success).playlist.items.map { it.id },
                )
                val requests = mutableListOf<GetItemsRequest>()
                coVerify { mockLibraryApi.getItems(capture(requests)) }
                val request = requests.last { it.parentId == collection.id }
                Assert.assertNull(request.sortBy)
                Assert.assertEquals(false, request.recursive)
            }
        }

    @Test
    fun `A collection plays in its order, a series with its episodes where it stands`() =
        runTest {
            val series = BaseItemDto(id = UUID.randomUUID(), type = BaseItemKind.SERIES, isFolder = true)
            val episodes = List(2) { BaseItemDto(id = UUID.randomUUID(), type = BaseItemKind.EPISODE) }
            // The order of the server for the three display orders, none of them sorted here
            listOf(
                "SortName" to listOf(movie1, movie2, series),
                "PremiereDate" to listOf(movie2, series, movie1),
                "Default" to listOf(series, movie2, movie1),
            ).forEach { (displayOrder, order) ->
                val collection = collection(displayOrder)
                mockCollectionItems(collection, order)
                mockCollectionItems(series, episodes)

                val result =
                    playlistCreator.createFrom(
                        collection,
                        sortAndDirection = SortAndDirection(ItemSortBy.DEFAULT, SortOrder.ASCENDING),
                    )
                Assert.assertEquals(
                    order.flatMap { if (it.id == series.id) episodes else listOf(it) }.map { it.id },
                    (result as PlaylistCreationResult.Success).playlist.items.map { it.id },
                )
                val requests = mutableListOf<GetItemsRequest>()
                coVerify { mockLibraryApi.getItems(capture(requests)) }
                Assert.assertNull(requests.last { it.parentId == collection.id }.sortBy)
            }
        }

    @Test
    fun `A collection plays in the order chosen on its page`() =
        runTest {
            val collection = collection()
            mockCollectionItems(collection, listOf(movie1, movie2))

            playlistCreator.createFrom(collection, sortAndDirection = SortAndDirection(ItemSortBy.PREMIERE_DATE, SortOrder.DESCENDING))
            Assert.assertEquals(listOf(ItemSortBy.PREMIERE_DATE), sortOf(collection))
        }

    @Test
    fun `Movie parts are queued after each movie`() =
        runTest {
            val movie2WithParts = movie2.copy(partCount = 2)
            val movie2Part = movie("Movie 2 Part 2")
            val collection = collection()
            mockCollections(collection)
            mockCollectionItems(collection, listOf(movie1, movie2WithParts, movie3))
            coEvery { mockVideoApi.getAdditionalPart(movie2.id) } returns successQueryResult(listOf(movie2Part))

            val result = playlistCreator.createFrom(movie2WithParts, movieCollectionNextUp = true)
            Assert.assertEquals(
                listOf(movie2.id, movie2Part.id, movie3.id),
                (result as PlaylistCreationResult.Success).playlist.items.map { it.id },
            )
        }

    @Test
    fun `Movie only when not found in collection items`() =
        runTest {
            val collection = collection()
            mockCollections(collection)
            mockCollectionItems(collection, listOf(movie1, movie3))

            val result = playlistCreator.createFrom(movie2, movieCollectionNextUp = true)
            Assert.assertEquals(listOf(movie2.id), (result as PlaylistCreationResult.Success).playlist.items.map { it.id })
        }

    @Test
    fun `Last movie in collection`() =
        runTest {
            val collection = collection()
            mockCollections(collection)
            mockCollectionItems(collection, listOf(movie1, movie2, movie3))

            val result = playlistCreator.createFrom(movie3, movieCollectionNextUp = true)
            Assert.assertEquals(listOf(movie3.id), (result as PlaylistCreationResult.Success).playlist.items.map { it.id })
        }

    @Test
    fun `Movie not in a collection`() =
        runTest {
            mockCollections()

            val result = playlistCreator.createFrom(movie2, movieCollectionNextUp = true)
            Assert.assertEquals(listOf(movie2.id), (result as PlaylistCreationResult.Success).playlist.items.map { it.id })
        }

    @Test
    fun `Collection matching TMDb collection is used`() =
        runTest {
            val sagaCollection = collection()
            val thematicCollection = collection(tmdbId = null)
            mockCollections(thematicCollection, sagaCollection)
            mockCollectionItems(sagaCollection, listOf(movie1, movie2, movie3))
            mockCollectionItems(thematicCollection, listOf(movie2, movie1))

            val result = playlistCreator.createFrom(movie2, movieCollectionNextUp = true)
            Assert.assertEquals(
                listOf(movie2.id, movie3.id),
                (result as PlaylistCreationResult.Success).playlist.items.map { it.id },
            )
        }

    @Test
    fun `Movie only when no collection matches TMDb collection`() =
        runTest {
            val thematicCollection = collection(tmdbId = null)
            val otherSagaCollection = collection(tmdbId = "456")
            mockCollections(thematicCollection, otherSagaCollection)
            mockCollectionItems(thematicCollection, listOf(movie2, movie1))
            mockCollectionItems(otherSagaCollection, listOf(movie2, movie3))

            val result = playlistCreator.createFrom(movie2, movieCollectionNextUp = true)
            Assert.assertEquals(listOf(movie2.id), (result as PlaylistCreationResult.Success).playlist.items.map { it.id })
        }

    @Test
    fun `Movie only when TMDb collection ID is blank`() =
        runTest {
            listOf(null, "", "   ").forEach { tmdbCollectionId ->
                val movie = movie2.copy(providerIds = tmdbCollectionId?.let { mapOf("TmdbCollection" to it) })
                val collection = collection(tmdbId = tmdbCollectionId)
                mockCollections(collection)
                mockCollectionItems(collection, listOf(movie1, movie, movie3))

                val result = playlistCreator.createFrom(movie, movieCollectionNextUp = true)
                Assert.assertEquals(listOf(movie2.id), (result as PlaylistCreationResult.Success).playlist.items.map { it.id })
            }
            coVerify(exactly = 0) { mockLibraryApi.getItemCollections(itemId = any(), fields = any()) }
        }

    @Test
    fun `Cancellation is propagated`() =
        runTest {
            coEvery {
                mockLibraryApi.getItemCollections(itemId = any(), fields = any())
            } throws CancellationException("Cancelled")

            val result = runCatching { playlistCreator.createFrom(movie2, movieCollectionNextUp = true) }
            Assert.assertTrue(result.exceptionOrNull() is CancellationException)
        }

    @Test
    fun `Movie only when collections request fails`() =
        runTest {
            coEvery {
                mockLibraryApi.getItemCollections(itemId = any(), fields = any())
            } throws IllegalStateException("Error")

            val result = playlistCreator.createFrom(movie2, movieCollectionNextUp = true)
            Assert.assertEquals(listOf(movie2.id), (result as PlaylistCreationResult.Success).playlist.items.map { it.id })
        }

    @Test
    fun `Only movies are marked as collection movies, not their parts`() =
        runTest {
            val movie2WithParts = movie2.copy(partCount = 2)
            val movie2Part = movie("Movie 2 Part 2")
            val movie3WithParts = movie3.copy(partCount = 2)
            val movie3Part = movie("Movie 3 Part 2")
            val collection = collection()
            mockCollections(collection)
            mockCollectionItems(collection, listOf(movie1, movie2WithParts, movie3WithParts))
            coEvery { mockVideoApi.getAdditionalPart(movie2.id) } returns successQueryResult(listOf(movie2Part))
            coEvery { mockVideoApi.getAdditionalPart(movie3.id) } returns successQueryResult(listOf(movie3Part))

            val items =
                (playlistCreator.createFrom(movie2WithParts, movieCollectionNextUp = true) as PlaylistCreationResult.Success)
                    .playlist.items
                    .map { it as PlaylistItem.Media }
            Assert.assertEquals(listOf(movie2.id, movie2Part.id, movie3.id, movie3Part.id), items.map { it.id })
            Assert.assertEquals(listOf(true, false, true, false), items.map { it.fromMovieCollection })
        }

    private val heavy =
        listOf(ItemFields.MEDIA_SOURCES, ItemFields.MEDIA_STREAMS, ItemFields.TRICKPLAY, ItemFields.CHAPTERS)

    @Test
    fun `The queue of a series asks only for light fields and again with fewer episodes`() =
        runTest {
            val showApi = mockk<ShowApi>()
            every { mockApiClient.showApi } returns showApi
            val series = UUID.randomUUID()
            val episodes =
                List(3) { BaseItemDto(id = UUID.randomUUID(), type = BaseItemKind.EPISODE, seriesId = series) }
            val requests = mutableListOf<GetEpisodesRequest>()
            // The first try of the queue & the first one of the previous episodes take too long
            coEvery { showApi.getEpisodes(capture(requests)) } answers {
                val request = firstArg<GetEpisodesRequest>()
                when {
                    request.limit == Playlist.MAX_SIZE -> throw IllegalStateException("Timeout")
                    request.startItemId != null -> successQueryResult(episodes.drop(1))
                    request.limit != null -> successQueryResult(episodes.take(1))
                    requests.count { it.limit == null } == 1 -> throw IllegalStateException("Timeout")
                    else -> successQueryResult(episodes)
                }
            }

            val result = playlistCreator.createFrom(episodes[1], includePrevious = true) as PlaylistCreationResult.Success
            Assert.assertEquals(episodes.drop(1).map { it.id }, result.playlist.items.map { it.id })
            Assert.assertEquals(episodes.take(1).map { it.id }, result.previous.map { it.id })
            Assert.assertTrue(requests.none { request -> request.fields.orEmpty().any { it in heavy } })
            Assert.assertTrue(requests.any { it.startItemId == episodes[1].id && it.limit == Playlist.RETRY_SIZE })
        }

    @Test
    fun `Collections and playlists ask only for light fields and once more`() =
        runTest {
            listOf(BaseItemKind.BOX_SET, BaseItemKind.PLAYLIST).forEach { type ->
                val requests = mutableListOf<GetItemsRequest>()
                coEvery { mockLibraryApi.getItems(capture(requests)) } throws IllegalStateException("Timeout") andThen
                    successQueryResult(listOf(movie1, movie2))
                val parent = BaseItemDto(id = UUID.randomUUID(), type = type)

                val result = playlistCreator.createFrom(parent) as PlaylistCreationResult.Success
                Assert.assertEquals(listOf(movie1.id, movie2.id), result.playlist.items.map { it.id })
                Assert.assertEquals(listOf(Playlist.MAX_SIZE, Playlist.RETRY_SIZE), requests.map { it.limit })
                Assert.assertTrue(requests.none { request -> request.fields.orEmpty().any { it in heavy } })

                // Not more than twice
                requests.clear()
                coEvery { mockLibraryApi.getItems(capture(requests)) } throws IllegalStateException("Timeout")
                Assert.assertTrue(runCatching { playlistCreator.createFrom(parent) }.isFailure)
                Assert.assertEquals(2, requests.size)
            }
        }

    companion object {
        private const val TMDB_COLLECTION_ID = "123"
    }
}
