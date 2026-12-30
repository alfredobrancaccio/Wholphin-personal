package com.github.damontecres.wholphin.ui.search

import androidx.media3.common.Player
import com.github.damontecres.wholphin.services.NavDrawerService
import com.github.damontecres.wholphin.test.movie
import com.github.damontecres.wholphin.ui.successQueryResult
import com.github.damontecres.wholphin.ui.successResponse
import com.github.damontecres.wholphin.util.PlaybackItemState
import com.github.damontecres.wholphin.util.PlaybackReports
import com.github.damontecres.wholphin.util.TrackActivityPlaybackListener
import com.github.damontecres.wholphin.util.WholphinDispatchers
import com.github.damontecres.wholphin.util.configure
import com.github.damontecres.wholphin.util.reset
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.jellyfin.sdk.api.client.ApiClient
import org.jellyfin.sdk.api.client.extensions.libraryApi
import org.jellyfin.sdk.api.client.extensions.sessionApi
import org.jellyfin.sdk.api.operations.LibraryApi
import org.jellyfin.sdk.api.operations.SessionApi
import org.jellyfin.sdk.model.api.PlayMethod
import org.jellyfin.sdk.model.api.UserItemDataDto
import org.jellyfin.sdk.model.api.request.GetItemsRequest
import org.jellyfin.sdk.model.extensions.inWholeTicks
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.time.Duration.Companion.minutes

/** On the way back from the player the same search is not run again: its covers must still know */
@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE, sdk = [30])
class SearchAfterPlaybackTest {
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        WholphinDispatchers.configure(dispatcher)
        PlaybackReports.reset()
    }

    @After
    fun tearDown() = WholphinDispatchers.reset()

    @Test
    fun `The card of what was played has the point of the server`() =
        runTest(dispatcher) {
            val api = mockk<ApiClient>(relaxed = true)
            val libraryApi = mockk<LibraryApi>()
            val sessionApi = mockk<SessionApi>(relaxed = true)
            every { api.libraryApi } returns libraryApi
            every { api.sessionApi } returns sessionApi
            val movie = movie(name = "Found")
            val userData =
                UserItemDataDto(
                    playbackPositionTicks = 90.minutes.inWholeTicks,
                    playCount = 0,
                    isFavorite = false,
                    played = false,
                    key = "key",
                    itemId = movie.id,
                )
            coEvery { libraryApi.getItems(any<GetItemsRequest>()) } returns successQueryResult(listOf(movie))
            coEvery { libraryApi.getItem(movie.id) } returns successResponse(movie.copy(userData = userData))
            val navDrawerService = mockk<NavDrawerService>(relaxed = true)
            every { navDrawerService.state.value.allLibraries } returns emptyList()
            val viewModel =
                SearchViewModel(
                    context = mockk(relaxed = true),
                    api = api,
                    navigationManager = mockk(relaxed = true),
                    appPreferences = mockk(relaxed = true),
                    seerrService = mockk(relaxed = true),
                    voiceInputManager = mockk(relaxed = true),
                    userPreferencesService = mockk(relaxed = true),
                    serverRepository = mockk(relaxed = true),
                    favoriteWatchManager = mockk(relaxed = true),
                    mediaManagementService = mockk(relaxed = true),
                    serverReportService = mockk(relaxed = true),
                    liveTvService = mockk(relaxed = true),
                    keyValueService = mockk(relaxed = true),
                    navDrawerService = navDrawerService,
                )
            advanceUntilIdle()
            viewModel.search("Found", combined = true)
            advanceUntilIdle()

            val player = mockk<Player>(relaxed = true)
            every { player.currentPosition } returns 90.minutes.inWholeMilliseconds
            TrackActivityPlaybackListener(api, player) {
                PlaybackItemState(itemId = movie.id, playMethod = PlayMethod.DIRECT_PLAY)
            }.apply {
                init()
                release()
            }
            advanceUntilIdle()
            // Back on the page, which asks for the same search
            viewModel.search("Found", combined = true)
            advanceUntilIdle()

            val result = viewModel.state.value.combinedResults as SearchResult.Success
            assertEquals(
                90.minutes.inWholeTicks,
                result.items
                    .single()
                    ?.data
                    ?.userData
                    ?.playbackPositionTicks,
            )
            coVerify(exactly = 1) { libraryApi.getItems(any<GetItemsRequest>()) }
        }
}
