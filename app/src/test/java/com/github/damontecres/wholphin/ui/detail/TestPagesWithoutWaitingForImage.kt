package com.github.damontecres.wholphin.ui.detail

/*
 * Wholphin-Personal: while the whole screen was for the image, a page which asked for one waited for
 * ever & what came after was never loaded. Only made up data
 */

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.emptyPreferences
import androidx.lifecycle.ViewModelStore
import androidx.test.core.app.ApplicationProvider
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.preferences.AppPreferences
import com.github.damontecres.wholphin.services.BackdropService
import com.github.damontecres.wholphin.services.ExtrasService
import com.github.damontecres.wholphin.services.KeyValueService
import com.github.damontecres.wholphin.services.PeopleFavorites
import com.github.damontecres.wholphin.ui.detail.collection.CollectionViewModel
import com.github.damontecres.wholphin.ui.detail.movie.MovieViewModel
import com.github.damontecres.wholphin.ui.successQueryResult
import com.github.damontecres.wholphin.util.GetItemsRequestHandler
import com.github.damontecres.wholphin.util.HomeRowLoadingState
import com.github.damontecres.wholphin.util.LoadingState
import com.github.damontecres.wholphin.util.WholphinDispatchers
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.unmockkAll
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.jellyfin.sdk.api.client.ApiClient
import org.jellyfin.sdk.api.client.extensions.libraryApi
import org.jellyfin.sdk.api.operations.LibraryApi
import org.jellyfin.sdk.model.api.BaseItemDto
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.request.GetItemsRequest
import org.jellyfin.sdk.model.api.request.GetSimilarItemsRequest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.UUID

@OptIn(ExperimentalCoroutinesApi::class)
@Config(sdk = [34])
@RunWith(RobolectricTestRunner::class)
class TestPagesWithoutWaitingForImage {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val libraryApi = mockk<LibraryApi>(relaxed = true)
    private val api =
        mockk<ApiClient>(relaxed = true).also {
            every { it.libraryApi } returns libraryApi
        }

    @After
    fun reset() {
        unmockkAll()
        Dispatchers.resetMain()
        WholphinDispatchers.IO = Dispatchers.IO
        WholphinDispatchers.Default = Dispatchers.Default
    }

    private fun TestScope.dispatchers() {
        val dispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(dispatcher)
        WholphinDispatchers.IO = dispatcher
        WholphinDispatchers.Default = dispatcher
    }

    /** As between two pages of the new interface which show the image */
    private fun backdrops(): BackdropService {
        val store = mockk<DataStore<AppPreferences>>()
        every { store.data } returns flowOf(AppPreferences.getDefaultInstance())
        return BackdropService(context, mockk(relaxed = true), store).also { it.fullScreen.value = true }
    }

    private fun dto(
        id: UUID,
        type: BaseItemKind,
    ) = BaseItemDto(id = id, type = type, name = "Titolo")

    private fun collection(
        id: UUID,
        backdrop: BackdropService,
    ): CollectionViewModel {
        mockkObject(GetItemsRequestHandler)
        coEvery { GetItemsRequestHandler.execute(api, any<GetItemsRequest>()) } returns
            successQueryResult(listOf(dto(UUID(9, 9), BaseItemKind.MOVIE)))
        return CollectionViewModel(
            context = context,
            api = api,
            serverRepository =
                mockk(relaxed = true) {
                    every { currentUserFlow } returns
                        kotlinx.coroutines.flow.MutableStateFlow(mockk(relaxed = true))
                },
            navigationManager = mockk(relaxed = true),
            preferencesService = mockk(relaxed = true),
            themeSongPlayer = mockk(relaxed = true),
            mediaManagementService = mockk(relaxed = true),
            favoriteWatchManager = mockk(relaxed = true),
            backdropService = backdrop,
            // Nothing was saved: the defaults
            keyValueService = KeyValueService(mockk { every { data } returns flowOf(emptyPreferences()) }),
            libraryDisplayInfoDao =
                mockk(relaxed = true) {
                    every { getItemAsFlow(any(), any()) } returns flowOf(null)
                },
            imageUrlService = mockk(relaxed = true),
            musicService = mockk(relaxed = true),
            serverReportService = mockk(relaxed = true),
            filterOptionCache = mockk(relaxed = true),
            itemId = id,
        )
    }

    private fun answers(id: UUID) {
        coEvery { libraryApi.getItem(id, any()) } returns
            mockk {
                every { content } returns dto(id, BaseItemKind.BOX_SET)
            }
    }

    @Test
    fun aCollectionIsLoadedWithItsTitles() =
        runTest {
            dispatchers()
            val id = UUID(1, 1)
            answers(id)
            val viewModel = collection(id, backdrops())
            advanceUntilIdle()

            assertEquals(LoadingState.Success, viewModel.state.value.loadingState)
            assertEquals(
                id,
                viewModel.state.value.collection
                    ?.id,
            )
            val titles =
                viewModel.state.value.run {
                    items.ifEmpty {
                        separateItems.values.flatMap {
                            (it as HomeRowLoadingState.Success)
                                .items
                        }
                    }
                }
            assertTrue(titles.isNotEmpty())
        }

    @Test
    fun openedLeftAndAnotherOpenedNothingStaysBehind() =
        runTest {
            dispatchers()
            val backdrop = backdrops()
            val first = UUID(1, 1)
            val second = UUID(1, 2)
            answers(first)
            answers(second)
            val store = ViewModelStore()
            store.put("first", collection(first, backdrop))
            advanceUntilIdle()
            assertEquals(first.toString(), backdrop.wanted.value?.itemId)

            // Back: the page before takes the image away & nothing of the one left asks again
            backdrop.clearBackdrop()
            store.clear()
            advanceUntilIdle()
            assertNull(backdrop.wanted.value)

            val next = collection(second, backdrop)
            advanceUntilIdle()
            assertEquals(LoadingState.Success, next.state.value.loadingState)
            assertEquals(second.toString(), backdrop.wanted.value?.itemId)
        }

    @Test
    fun aServerErrorIsShownInPlaceOfTheWheel() =
        runTest {
            dispatchers()
            val id = UUID(1, 1)
            coEvery { libraryApi.getItem(id, any()) } throws IllegalStateException("server")
            val viewModel = collection(id, backdrops())
            advanceUntilIdle()

            assertTrue(viewModel.state.value.loadingState is LoadingState.Error)
        }

    @Test
    fun aMovieGetsItsSimilarTitlesExtrasAndPeople() =
        runTest {
            dispatchers()
            val id = UUID(2, 1)
            coEvery { libraryApi.getItem(id, any()) } returns
                mockk {
                    every { content } returns dto(id, BaseItemKind.MOVIE)
                }
            coEvery { libraryApi.getSimilarItems(any<GetSimilarItemsRequest>()) } returns
                successQueryResult(listOf(dto(UUID(2, 2), BaseItemKind.MOVIE)))
            val extras = mockk<ExtrasService>(relaxed = true)
            coEvery { extras.getExtras(id) } returns listOf(mockk())
            val people = mockk<PeopleFavorites>(relaxed = true)
            coEvery { people.getPeopleFor(any<BaseItem>()) } returns listOf(mockk())
            val viewModel =
                MovieViewModel(
                    api = api,
                    seerrService = mockk(relaxed = true),
                    context = context,
                    navigationManager = mockk(relaxed = true),
                    serverRepository = mockk(relaxed = true),
                    itemPlaybackRepository = mockk(relaxed = true),
                    streamChoiceService = mockk(relaxed = true),
                    serverReportService = mockk(relaxed = true),
                    themeSongPlayer = mockk(relaxed = true),
                    favoriteWatchManager = mockk(relaxed = true),
                    peopleFavorites = people,
                    trailerService = mockk(relaxed = true),
                    extrasService = extras,
                    userPreferencesService = mockk(relaxed = true),
                    backdropService = backdrops(),
                    mediaManagementService = mockk(relaxed = true),
                    itemId = id,
                )
            advanceUntilIdle()

            assertEquals(1, viewModel.state.value.similar.size)
            assertEquals(1, viewModel.state.value.extras.size)
            assertEquals(1, viewModel.state.value.people.size)
        }
}
