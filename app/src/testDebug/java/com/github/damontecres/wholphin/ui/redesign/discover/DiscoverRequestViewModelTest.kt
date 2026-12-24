package com.github.damontecres.wholphin.ui.redesign.discover

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import com.github.damontecres.wholphin.api.seerr.SearchApi
import com.github.damontecres.wholphin.api.seerr.model.DiscoverMoviesGet200Response
import com.github.damontecres.wholphin.data.ServerRepository
import com.github.damontecres.wholphin.data.filter.DiscoverFilter
import com.github.damontecres.wholphin.data.filter.DiscoverSortAndDirection
import com.github.damontecres.wholphin.data.model.DiscoverDisplayInfo
import com.github.damontecres.wholphin.services.CurrentSeerr
import com.github.damontecres.wholphin.services.KeyValueService
import com.github.damontecres.wholphin.services.SeerrApi
import com.github.damontecres.wholphin.services.SeerrServerRepository
import com.github.damontecres.wholphin.ui.discover.DiscoverRequestViewModel
import com.github.damontecres.wholphin.util.DiscoverRequestType
import com.github.damontecres.wholphin.util.WholphinDispatchers
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import java.util.UUID

/** Films, Series & "View more": only the last choice counts, and a genre's page stays of its genre */
@OptIn(ExperimentalCoroutinesApi::class)
class DiscoverRequestViewModelTest {
    private val dispatcher = UnconfinedTestDispatcher()
    private val io = WholphinDispatchers.IO
    private val default = WholphinDispatchers.Default

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        WholphinDispatchers.IO = dispatcher
        WholphinDispatchers.Default = dispatcher
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        WholphinDispatchers.IO = io
        WholphinDispatchers.Default = default
    }

    private class FakeStore : DataStore<Preferences> {
        private val state = MutableStateFlow(emptyPreferences())
        override val data: Flow<Preferences> = state

        override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences =
            transform(state.value).also { state.value = it }
    }

    private val userId = UUID.randomUUID()
    private val store = KeyValueService(FakeStore())

    /** The genres asked to the server, one entry for each request */
    private val asked = mutableListOf<String?>()

    /** The settings are asked before every list: a gate holds them */
    private var settings = CompletableDeferred(Unit)

    private fun viewModel(filter: DiscoverFilter = DiscoverFilter()): DiscoverRequestViewModel {
        val searchApi = mockk<SearchApi>()
        coEvery {
            searchApi.discoverMoviesGet(
                any(),
                any(),
                any(),
                any(),
                any(),
                any(),
                any(),
                any(),
                any(),
                any(),
                any(),
                any(),
                any(),
                any(),
                any(),
                any(),
                any(),
                any(),
                any(),
                any(),
                any(),
                any(),
            )
        } coAnswers {
            asked.add(thirdArg())
            DiscoverMoviesGet200Response(results = emptyList(), totalResults = 0)
        }
        val api = mockk<SeerrApi>(relaxed = true)
        every { api.api.searchApi } returns searchApi
        val seerrServer = mockk<SeerrServerRepository>(relaxed = true)
        coEvery { seerrServer.refreshSettings() } coAnswers { settings.await() }
        every { seerrServer.current } returns MutableStateFlow(mockk<CurrentSeerr>(relaxed = true))
        val server = mockk<ServerRepository>(relaxed = true)
        every { server.currentUser?.id } returns userId
        return DiscoverRequestViewModel(
            context = mockk(relaxed = true),
            seerrService = mockk(relaxed = true),
            seerrServerRepository = seerrServer,
            serverRepository = server,
            navigationManager = mockk(relaxed = true),
            api = api,
            filterOptionCache = mockk(relaxed = true),
            keyValueService = store,
            type = DiscoverRequestType.DISCOVER_MOVIES,
            startIndex = 0,
            initialFilter = filter,
        )
    }

    private suspend fun saved() =
        store.get(userId, "discover_display_DISCOVER_MOVIES", DiscoverDisplayInfo(DiscoverSortAndDirection(), DiscoverFilter())).first()

    @Test
    fun `two quick choices give the results of the last one only`() =
        runTest(dispatcher) {
            val viewModel = viewModel()
            assertEquals(listOf<String?>(null), asked)
            asked.clear()
            // Both wait for the settings, the first one must not come after the second
            settings = CompletableDeferred()
            viewModel.onFilterChange(DiscoverFilter(genreIds = listOf(1)))
            viewModel.onFilterChange(DiscoverFilter(genreIds = listOf(2)))
            settings.complete(Unit)

            assertEquals(listOf<String?>("2"), asked)
            assertEquals(listOf(2), viewModel.state.value.filter.genreIds)
        }

    @Test
    fun `a choice made before the answer keeps the one before it`() =
        runTest(dispatcher) {
            val viewModel = viewModel()
            settings = CompletableDeferred()
            viewModel.onFilterChange(DiscoverFilter(genreIds = listOf(7)))
            viewModel.onSortChange(DiscoverSortAndDirection().flip())
            settings.complete(Unit)

            assertEquals(listOf(7), viewModel.state.value.filter.genreIds)
            assertEquals("7", asked.last())
        }

    @Test
    fun `the page of a genre stays of its genre and does not change the saved ones`() =
        runTest(dispatcher) {
            viewModel().onFilterChange(DiscoverFilter(genreIds = listOf(3), voteAverageGte = 6))
            asked.clear()

            val page = viewModel(DiscoverFilter(genreIds = listOf(12)))
            assertEquals(listOf<String?>("12"), asked)
            // The other saved filters still apply, the genre is not offered
            assertEquals(6, page.state.value.filter.voteAverageGte)

            page.onFilterChange(
                page.state.value.filter
                    .delete(page.state.value.filterOptions),
            )
            assertEquals("12", asked.last())
            assertEquals(DiscoverFilter(genreIds = listOf(3)), saved().filter)
        }
}
