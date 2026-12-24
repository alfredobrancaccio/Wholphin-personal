package com.github.damontecres.wholphin.ui.redesign.search

import com.github.damontecres.wholphin.services.SeerrService
import com.github.damontecres.wholphin.ui.search.SearchResult
import com.github.damontecres.wholphin.ui.search.SearchViewModel
import com.github.damontecres.wholphin.util.WholphinDispatchers
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withContext
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** The answer of an old search never takes the place of a newer one */
@OptIn(ExperimentalCoroutinesApi::class)
class SearchViewModelRaceTest {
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

    private val first = CompletableDeferred<Unit>()

    private fun viewModel(seerr: SeerrService) =
        SearchViewModel(
            context = mockk(relaxed = true),
            api = mockk(relaxed = true),
            navigationManager = mockk(relaxed = true),
            appPreferences = mockk(relaxed = true),
            seerrService = seerr,
            voiceInputManager = mockk(relaxed = true),
            userPreferencesService = mockk(relaxed = true),
            serverRepository = mockk(relaxed = true),
            favoriteWatchManager = mockk(relaxed = true),
            mediaManagementService = mockk(relaxed = true),
            serverReportService = mockk(relaxed = true),
            liveTvService = mockk(relaxed = true),
            keyValueService = mockk(relaxed = true),
            navDrawerService = mockk(relaxed = true),
        )

    @Test
    fun `a slow first answer does not replace the second`() =
        runTest(dispatcher) {
            val seerr = mockk<SeerrService>(relaxed = true)
            every { seerr.active } returns MutableStateFlow(true)
            coEvery { seerr.search("first") } coAnswers {
                // A request which cannot be stopped, it ends after the second one
                withContext(NonCancellable) { first.await() }
                error("late")
            }
            coEvery { seerr.search("second") } returns emptyList()
            val viewModel = viewModel(seerr)

            viewModel.search("first")
            viewModel.search("second")
            first.complete(Unit)

            assertEquals(SearchResult.SuccessSeerr(emptyList()), viewModel.state.value.seerrResults)
        }

    @Test
    fun `an error of Discover is shown`() =
        runTest(dispatcher) {
            val seerr = mockk<SeerrService>(relaxed = true)
            every { seerr.active } returns MutableStateFlow(true)
            coEvery { seerr.search(any()) } throws IllegalStateException("offline")
            val viewModel = viewModel(seerr)

            viewModel.search("anything")

            assertTrue(viewModel.state.value.seerrResults is SearchResult.Error)
        }
}
