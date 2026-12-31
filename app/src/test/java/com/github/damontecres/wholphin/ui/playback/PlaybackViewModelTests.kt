package com.github.damontecres.wholphin.ui.playback

import android.content.Context
import android.widget.Toast
import androidx.lifecycle.ViewModelStore
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionParameters
import com.github.damontecres.wholphin.data.ItemPlaybackDao
import com.github.damontecres.wholphin.data.ItemPlaybackRepository
import com.github.damontecres.wholphin.data.ServerRepository
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.data.model.ItemPlayback
import com.github.damontecres.wholphin.data.model.JellyfinServer
import com.github.damontecres.wholphin.data.model.Playlist
import com.github.damontecres.wholphin.data.model.PlaylistItem
import com.github.damontecres.wholphin.data.model.SeriesTrackChoiceType
import com.github.damontecres.wholphin.data.model.ServerUserConfig
import com.github.damontecres.wholphin.data.model.TrackIndex
import com.github.damontecres.wholphin.preferences.AppPreferences
import com.github.damontecres.wholphin.preferences.AudioChangeSubtitles
import com.github.damontecres.wholphin.preferences.PlaybackPreferences
import com.github.damontecres.wholphin.preferences.PlayerBackend
import com.github.damontecres.wholphin.preferences.ShowNextUpWhen
import com.github.damontecres.wholphin.preferences.SkipSegmentBehavior
import com.github.damontecres.wholphin.preferences.UserPreferences
import com.github.damontecres.wholphin.preferences.updatePlaybackPreferences
import com.github.damontecres.wholphin.services.DatePlayedService
import com.github.damontecres.wholphin.services.DeviceProfileService
import com.github.damontecres.wholphin.services.FavoriteWatchManager
import com.github.damontecres.wholphin.services.ImageUrlService
import com.github.damontecres.wholphin.services.LastSubtitle
import com.github.damontecres.wholphin.services.MusicService
import com.github.damontecres.wholphin.services.NavigationManager
import com.github.damontecres.wholphin.services.PlayerCreation
import com.github.damontecres.wholphin.services.PlayerFactory
import com.github.damontecres.wholphin.services.PlaylistCreationResult
import com.github.damontecres.wholphin.services.PlaylistCreator
import com.github.damontecres.wholphin.services.RefreshRateService
import com.github.damontecres.wholphin.services.SavedTracks
import com.github.damontecres.wholphin.services.ScreensaverService
import com.github.damontecres.wholphin.services.StreamChoiceReason
import com.github.damontecres.wholphin.services.StreamChoiceResult
import com.github.damontecres.wholphin.services.StreamChoiceService
import com.github.damontecres.wholphin.services.SubtitlesBefore
import com.github.damontecres.wholphin.services.TrackIdentity
import com.github.damontecres.wholphin.services.UserPreferencesService
import com.github.damontecres.wholphin.services.personal.together.GroupCommand
import com.github.damontecres.wholphin.services.personal.together.GroupControls
import com.github.damontecres.wholphin.services.personal.together.GroupHost
import com.github.damontecres.wholphin.services.personal.together.GroupQueue
import com.github.damontecres.wholphin.services.personal.together.GroupSync
import com.github.damontecres.wholphin.services.personal.together.PlayerCommands
import com.github.damontecres.wholphin.services.personal.together.ServerClock
import com.github.damontecres.wholphin.services.personal.together.TogetherGroup
import com.github.damontecres.wholphin.services.personal.together.TogetherService
import com.github.damontecres.wholphin.services.personal.together.TogetherState
import com.github.damontecres.wholphin.services.personal.together.groupHold
import com.github.damontecres.wholphin.services.personal.together.groupRelease
import com.github.damontecres.wholphin.test.TestTracks
import com.github.damontecres.wholphin.test.movie
import com.github.damontecres.wholphin.test.playlist
import com.github.damontecres.wholphin.test.user
import com.github.damontecres.wholphin.ui.nav.Destination
import com.github.damontecres.wholphin.ui.playback.personal.ResumeStep
import com.github.damontecres.wholphin.ui.playback.personal.SeekCommands
import com.github.damontecres.wholphin.ui.playback.personal.SleepChoice
import com.github.damontecres.wholphin.ui.playback.personal.jumpTo
import com.github.damontecres.wholphin.ui.successQueryResult
import com.github.damontecres.wholphin.ui.successResponse
import com.github.damontecres.wholphin.util.LoadingState
import com.github.damontecres.wholphin.util.WholphinDispatchers
import com.github.damontecres.wholphin.util.configure
import com.github.damontecres.wholphin.util.reset
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.mockkStatic
import io.mockk.slot
import io.mockk.unmockkObject
import io.mockk.unmockkStatic
import io.mockk.verify
import io.mockk.verifyOrder
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.InternalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.jellyfin.sdk.api.client.ApiClient
import org.jellyfin.sdk.api.client.extensions.libraryApi
import org.jellyfin.sdk.api.client.extensions.mediaInfoApi
import org.jellyfin.sdk.api.client.extensions.mediaSegmentApi
import org.jellyfin.sdk.api.client.extensions.sessionApi
import org.jellyfin.sdk.api.client.extensions.subtitleApi
import org.jellyfin.sdk.api.client.extensions.videoApi
import org.jellyfin.sdk.api.operations.LibraryApi
import org.jellyfin.sdk.api.operations.MediaInfoApi
import org.jellyfin.sdk.api.operations.MediaSegmentApi
import org.jellyfin.sdk.api.operations.SessionApi
import org.jellyfin.sdk.api.operations.SubtitleApi
import org.jellyfin.sdk.api.operations.VideoApi
import org.jellyfin.sdk.model.DeviceInfo
import org.jellyfin.sdk.model.UUID
import org.jellyfin.sdk.model.api.BaseItemDto
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.MediaSegmentDto
import org.jellyfin.sdk.model.api.MediaSegmentDtoQueryResult
import org.jellyfin.sdk.model.api.MediaSegmentType
import org.jellyfin.sdk.model.api.MediaSourceInfo
import org.jellyfin.sdk.model.api.MediaStreamType
import org.jellyfin.sdk.model.api.PlaybackInfoDto
import org.jellyfin.sdk.model.api.PlaybackInfoResponse
import org.jellyfin.sdk.model.api.PlaybackStopInfo
import org.jellyfin.sdk.model.api.SendCommandType
import org.jellyfin.sdk.model.api.SubtitleDeliveryMethod
import org.jellyfin.sdk.model.api.UserItemDataDto
import org.jellyfin.sdk.model.extensions.inWholeTicks
import org.jellyfin.sdk.model.extensions.ticks
import org.junit.After
import org.junit.Assert
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Instant
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE, sdk = [30])
class PlaybackViewModelTests {
    private val testDispatcher = StandardTestDispatcher()

    private val mockContext = mockk<Context>(relaxed = true)
    private val mockApi = mockk<ApiClient>(relaxed = true)
    private val mockNavigationManager = mockk<NavigationManager>(relaxed = true)
    private val mockPlaylistCreator = mockk<PlaylistCreator>(relaxed = true)
    private val mockItemPlaybackDao = mockk<ItemPlaybackDao>(relaxed = true)
    private val mockServerRepository = mockk<ServerRepository>(relaxed = true)
    private val mockItemPlaybackRepository = mockk<ItemPlaybackRepository>(relaxed = true)
    private val mockPlayerFactory = mockk<PlayerFactory>()
    private val mockDatePlayedService = mockk<DatePlayedService>(relaxed = true)
    private val mockDeviceInfo = mockk<DeviceInfo>(relaxed = true)
    private val mockDeviceProfileService = mockk<DeviceProfileService>(relaxed = true)
    private val mockRefreshRateService = mockk<RefreshRateService>(relaxed = true)
    private val mockStreamChoiceService = mockk<StreamChoiceService>(relaxed = true)
    private val mockUserPreferencesService = mockk<UserPreferencesService>(relaxed = true)
    private val mockImageUrlService = mockk<ImageUrlService>(relaxed = true)
    private val mockScreensaverService = mockk<ScreensaverService>(relaxed = true)
    private val mockMusicService = mockk<MusicService>(relaxed = true)
    private val mockSavedTracks = mockk<SavedTracks>(relaxed = true)
    private val mockFavoriteWatchManager = mockk<FavoriteWatchManager>(relaxed = true)

    private val mockLibraryApi = mockk<LibraryApi>()
    private val mockSubtitleApi = mockk<SubtitleApi>()
    private val mockMediaInfoApi = mockk<MediaInfoApi>()
    private val mockVideosApi = mockk<VideoApi>()
    private val mockMediaSegmentsApi = mockk<MediaSegmentApi>()
    private val mockPlayer = mockk<Player>(relaxed = true)
    private val mockTogether =
        mockk<TogetherService>(relaxed = true) {
            every { state } returns MutableStateFlow(TogetherState())
            every { sync } returns mockk(relaxed = true)
        }

    fun create(destination: Destination): PlaybackViewModel =
        PlaybackViewModel(
            context = mockContext,
            api = mockApi,
            navigationManager = mockNavigationManager,
            playlistCreator = mockPlaylistCreator,
            itemPlaybackDao = mockItemPlaybackDao,
            serverRepository = mockServerRepository,
            itemPlaybackRepository = mockItemPlaybackRepository,
            playerFactory = mockPlayerFactory,
            datePlayedService = mockDatePlayedService,
            deviceInfo = mockDeviceInfo,
            deviceProfileService = mockDeviceProfileService,
            refreshRateService = mockRefreshRateService,
            streamChoiceService = mockStreamChoiceService,
            userPreferencesService = mockUserPreferencesService,
            imageUrlService = mockImageUrlService,
            screensaverService = mockScreensaverService,
            musicService = mockMusicService,
            savedTracks = mockSavedTracks,
            favoriteWatchManager = mockFavoriteWatchManager,
            together = mockTogether,
            destination = destination,
        )

    private fun setupPreferences(block: PlaybackPreferences.Builder.() -> Unit) {
        val appPrefs = AppPreferences.getDefaultInstance().updatePlaybackPreferences(block)
        val prefs = UserPreferences(appPrefs, null)
        coEvery { mockUserPreferencesService.getCurrent() } returns prefs
    }

    private val serverId = UUID.randomUUID()
    private val userId = UUID.randomUUID()
    private val server =
        JellyfinServer(serverId, "test server", "http://localhost:8096", "10.11.11")
    private val user = user(serverId, userId)

    private val userDto =
        ServerUserConfig(
            id = userId,
            name = "test-user",
        )

    private val mediaSource =
        TestTracks
            .Builder()
            .addVideo()
            .addAudio()
            .addSubtitle()
            .buildMediaSourceInfo()

    private val playSessionId = "playsessionid12345"
    private val videoStreamUrl = "http://localhost:8096/video/stream"

    @OptIn(ExperimentalCoroutinesApi::class)
    @Before
    fun setUp() {
        WholphinDispatchers.configure(testDispatcher)

        every { mockApi.libraryApi } returns mockLibraryApi
        every { mockApi.subtitleApi } returns mockSubtitleApi
        every { mockApi.mediaInfoApi } returns mockMediaInfoApi
        every { mockApi.videoApi } returns mockVideosApi
        every { mockApi.mediaSegmentApi } returns mockMediaSegmentsApi

        coEvery { mockMediaInfoApi.getPostedPlaybackInfo(any(), any()) } returns
            successResponse(
                PlaybackInfoResponse(
                    mediaSources = listOf(mediaSource),
                    playSessionId = playSessionId,
                ),
            )

        every {
            mockVideosApi.getVideoStreamUrl(
                itemId = any(),
                mediaSourceId = mediaSource.id,
                static = true,
                tag = mediaSource.eTag,
                playSessionId = playSessionId,
            )
        } returns videoStreamUrl

        coEvery { mockServerRepository.currentUser } returns user
        coEvery { mockServerRepository.currentUserDto } returns userDto

        coEvery { mockItemPlaybackDao.getItem(user, any()) } returns null
        coEvery { mockStreamChoiceService.chooseSource(any(), any()) } returns mediaSource
        coEvery {
            mockStreamChoiceService.getSeriesTrackChoices(
                any<BaseItemDto>(),
                any<SeriesTrackChoiceType>(),
            )
        } returns emptyList()
        coEvery { mockPlayerFactory.createVideoPlayer(any(), any()) } returns
            PlayerCreation(mockPlayer)
        every { mockPlayerFactory.createMediaSession(any()) } returns mockk(relaxed = true)

        coEvery {
            mockStreamChoiceService.chooseAudioStream(
                source = mediaSource,
                any(),
                any(),
                any(),
                any(),
            )
        } returns
            StreamChoiceResult(
                mediaSource.mediaStreams!!.first { it.type == MediaStreamType.AUDIO },
                StreamChoiceReason.Unknown,
            )

        coEvery {
            mockStreamChoiceService.chooseSubtitleStream(
                item = any(),
                source = mediaSource,
                audioStream = any(),
                itemPlayback = any(),
                stc = any(),
                prefs = any(),
            )
        } returns
            StreamChoiceResult(
                mediaSource.mediaStreams!!.first { it.type == MediaStreamType.SUBTITLE },
                StreamChoiceReason.Unknown,
            )
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @After
    fun tearDown() {
        unmockkObject(TrackSelectionUtils)
        WholphinDispatchers.reset()
    }

    // Test data
    val playlist = playlist()
    val movie = movie(name = "Test Movie 1")
    val movie2 = movie(name = "Test Movie 2")
    val movie3 = movie(name = "Test Movie 3")
    val intro = movie(name = "Test Intro")
    val playlistItems =
        Playlist.fromMedia(listOf(BaseItem(movie), BaseItem(movie2), BaseItem(movie3)))
    val introSegmentMovie2 =
        MediaSegmentDto(
            id = UUID.randomUUID(),
            itemId = movie2.id,
            type = MediaSegmentType.INTRO,
            startTicks = 5.seconds.inWholeTicks,
            endTicks = 10.seconds.inWholeTicks,
        )
    val segments =
        MediaSegmentDtoQueryResult(
            items = listOf(introSegmentMovie2),
            totalRecordCount = 1,
            startIndex = 0,
        )
    // END test data

    /**
     * Create the [PlaybackViewModel] and wait for its init job to complete
     *
     * Throws an exception if the job throws one
     */
    @OptIn(InternalCoroutinesApi::class)
    private suspend fun TestScope.createViewModel(destination: Destination): PlaybackViewModel {
        val viewModel = create(destination)
        testScheduler.advanceUntilIdle()
        viewModel.initJob.join()
        viewModel.initJob
            .getCancellationException()
            .cause
            ?.let { throw it }
        return viewModel
    }

    /** A card or a cover read before the last viewing */
    private fun staleCard() = BaseItem(movie.copy(userData = userData(1.minutes)))

    private fun userData(position: Duration) =
        UserItemDataDto(
            playbackPositionTicks = position.inWholeTicks,
            playCount = 0,
            isFavorite = false,
            played = false,
            key = "key",
            itemId = movie.id,
        )

    @Test
    fun `Resume from an old card starts where the server says`() =
        runTest(testDispatcher) {
            setupPreferences { cinemaMode = false }
            coEvery { mockLibraryApi.getItem(movie.id) } returns
                successResponse(movie.copy(userData = userData(90.minutes)))

            createViewModel(Destination.Playback(staleCard()))

            verify { mockPlayer.setMediaItem(any(), 90.minutes.inWholeMilliseconds) }
        }

    @Test
    fun `A point chosen on purpose is kept`() =
        runTest(testDispatcher) {
            setupPreferences { cinemaMode = false }
            coEvery { mockLibraryApi.getItem(movie.id) } returns
                successResponse(movie.copy(userData = userData(90.minutes)))

            // A chapter
            createViewModel(Destination.Playback(movie.id, 5.minutes.inWholeMilliseconds))

            verify { mockPlayer.setMediaItem(any(), 5.minutes.inWholeMilliseconds) }
        }

    @Test
    fun `From the start stays from the start`() =
        runTest(testDispatcher) {
            setupPreferences { cinemaMode = false }
            coEvery { mockLibraryApi.getItem(movie.id) } returns
                successResponse(movie.copy(userData = userData(90.minutes)))

            createViewModel(Destination.Playback(movie.id, 0L))

            verify(exactly = 0) { mockPlayer.setMediaItem(any(), 90.minutes.inWholeMilliseconds) }
        }

    @Test
    fun `A change of stream while the player has no position keeps the point`() =
        runTest(testDispatcher) {
            setupPreferences { cinemaMode = false }
            coEvery { mockLibraryApi.getItem(movie.id) } returns successResponse(movie)
            val viewModel = createViewModel(Destination.Playback(movie.id, 5.minutes.inWholeMilliseconds))
            // MPV while it loads
            every { mockPlayer.currentPosition } returns C.TIME_UNSET

            viewModel.changeMaxBitrate(1_000_000)
            testScheduler.advanceUntilIdle()

            verify(exactly = 2) { mockPlayer.setMediaItem(any(), 5.minutes.inWholeMilliseconds) }
        }

    @Test
    fun `Direct play includes the opened live stream ID`() =
        runTest(testDispatcher) {
            setupPreferences { cinemaMode = false }
            val liveStreamId = "opened-live-stream"
            val liveSource = mediaSource.copy(liveStreamId = liveStreamId)
            coEvery { mockLibraryApi.getItem(movie.id) } returns successResponse(movie)
            coEvery { mockMediaInfoApi.getPostedPlaybackInfo(any(), any()) } returns
                successResponse(
                    PlaybackInfoResponse(
                        mediaSources = listOf(liveSource),
                        playSessionId = playSessionId,
                    ),
                )
            every {
                mockVideosApi.getVideoStreamUrl(
                    itemId = movie.id,
                    mediaSourceId = liveSource.id,
                    liveStreamId = liveSource.liveStreamId,
                    static = true,
                    tag = liveSource.eTag,
                    playSessionId = playSessionId,
                )
            } returns videoStreamUrl

            createViewModel(Destination.Playback(movie.id, 0L))

            val mediaItem = slot<MediaItem>()
            verify(exactly = 1) { mockPlayer.setMediaItem(capture(mediaItem), any<Long>()) }
            val playbackUri = mediaItem.captured.localConfiguration?.uri
            Assert.assertEquals(videoStreamUrl, playbackUri.toString())
            verify(exactly = 1) {
                mockVideosApi.getVideoStreamUrl(
                    itemId = movie.id,
                    mediaSourceId = liveSource.id,
                    liveStreamId = liveStreamId,
                    static = true,
                    tag = liveSource.eTag,
                    playSessionId = playSessionId,
                )
            }
        }

    @Test
    fun `Play intro first`() =
        runTest(testDispatcher) {
            setupPreferences {
                cinemaMode = true
            }
            coEvery { mockLibraryApi.getItem(movie.id) } returns successResponse(movie)
            coEvery { mockLibraryApi.getIntros(movie.id, any()) } returns
                successQueryResult(listOf(intro))

            val viewModel = createViewModel(Destination.Playback(movie.id, 0L))

            val mediaItem = slot<MediaItem>()
            verify(exactly = 1) { mockPlayer.setMediaItem(capture(mediaItem), any<Long>()) }
            // Should be playing the intro
            Assert.assertEquals(intro.id.toString(), mediaItem.captured.mediaId)
            val state = viewModel.state.value
            Assert.assertEquals(LoadingState.Success, state.loading)
            Assert.assertEquals(mediaSource.id, state.currentMediaInfo.sourceId)
        }

    @Test
    fun `Play two intros first`() =
        runTest(testDispatcher) {
            val movie = movie()
            val intro = movie()
            val intro2 = movie()
            setupPreferences {
                cinemaMode = true
            }
            coEvery { mockLibraryApi.getItem(movie.id) } returns successResponse(movie)
            coEvery { mockLibraryApi.getIntros(movie.id, any()) } returns
                successQueryResult(listOf(intro, intro2))

            val viewModel = createViewModel(Destination.Playback(movie.id, 0L))

            val mediaItem = slot<MediaItem>()
            verify(exactly = 1) { mockPlayer.setMediaItem(capture(mediaItem), any<Long>()) }
            // Should be playing the first intro
            Assert.assertEquals(intro.id.toString(), mediaItem.captured.mediaId)
            val state = viewModel.state.value
            Assert.assertEquals(LoadingState.Success, state.loading)
            Assert.assertEquals(mediaSource.id, state.currentMediaInfo.sourceId)
            val playlist = state.playlist.items
            Assert.assertEquals(2, playlist.size)
            Assert.assertEquals(intro.id, playlist[0].id)
            Assert.assertEquals(intro2.id, playlist[1].id)
        }

    @Test
    fun `Don't play intro`() =
        runTest(testDispatcher) {
            val movie = movie()
            setupPreferences {
                cinemaMode = false
            }
            coEvery { mockLibraryApi.getItem(movie.id) } returns successResponse(movie)

            val viewModel = createViewModel(Destination.Playback(movie.id, 0L))

            coVerify(exactly = 0) { mockLibraryApi.getIntros(any(), any()) }
            val mediaItem = slot<MediaItem>()
            verify(exactly = 1) { mockPlayer.setMediaItem(capture(mediaItem), any<Long>()) }
            Assert.assertEquals(movie.id.toString(), mediaItem.captured.mediaId)
            viewModel.state.value.also { state ->
                Assert.assertEquals(LoadingState.Success, state.loading)
                Assert.assertEquals(mediaSource.id, state.currentMediaInfo.sourceId)
            }
        }

    private fun setupForPlaylist(items: Playlist = playlistItems) {
        coEvery { mockLibraryApi.getItem(playlist.id, any()) } returns
            successResponse(playlist)
        items.items.forEach { coEvery { mockLibraryApi.getItem(it.id) } returns successResponse(it.item.data) }
        coEvery {
            mockPlaylistCreator.createFrom(
                item = playlist,
                startIndex = any(),
                sortAndDirection = any(),
                shuffled = any(),
                recursive = any(),
                filter = any(),
            )
        } returns PlaylistCreationResult.Success(items)
    }

    @Test
    fun `Play next up`() =
        runTest(testDispatcher) {
            setupForPlaylist()

            val viewModel = createViewModel(Destination.PlaybackList(playlist.id))

            viewModel.state.value.also { state ->
                Assert.assertEquals(playlistItems.items, state.playlist.items)
                Assert.assertEquals(0, state.playlistIndex)
            }

            viewModel.playNextUp()
            testScheduler.advanceUntilIdle()

            viewModel.state.value.also { state ->
                Assert.assertEquals(1, state.playlistIndex)
            }

            val mediaItem = slot<MediaItem>()
            val mediaItem2 = slot<MediaItem>()
            verifyOrder {
                mockPlayer.setMediaItem(capture(mediaItem), any<Long>())
                mockPlayer.setMediaItem(capture(mediaItem2), any<Long>())
            }
            Assert.assertEquals(movie.id.toString(), mediaItem.captured.mediaId)
            Assert.assertEquals(movie2.id.toString(), mediaItem2.captured.mediaId)
        }

    @Test
    fun `Play previous`() =
        runTest(testDispatcher) {
            setupForPlaylist()

            val viewModel = createViewModel(Destination.PlaybackList(playlist.id))

            viewModel.state.value.also { state ->
                Assert.assertEquals(playlistItems.items, state.playlist.items)
                Assert.assertEquals(0, state.playlistIndex)
            }

            viewModel.playNextUp()
            testScheduler.advanceUntilIdle()
            viewModel.playNextUp()
            testScheduler.advanceUntilIdle()

            viewModel.state.value.also { state ->
                Assert.assertEquals(2, state.playlistIndex)
            }

            viewModel.playPrevious()
            testScheduler.advanceUntilIdle()

            viewModel.state.value.also { state ->
                Assert.assertEquals(1, state.playlistIndex)
            }

            val mediaItems = mutableListOf<MediaItem>()
            verify(exactly = 4) {
                mockPlayer.setMediaItem(withArg { mediaItems.add(it) }, any<Long>())
            }
            Assert.assertEquals(4, mediaItems.size)
            Assert.assertEquals(movie.id.toString(), mediaItems[0].mediaId)
            Assert.assertEquals(movie2.id.toString(), mediaItems[1].mediaId)
            Assert.assertEquals(movie3.id.toString(), mediaItems[2].mediaId)
            Assert.assertEquals(movie2.id.toString(), mediaItems[3].mediaId)
        }

    /** What the server has of [item], unlike the queue */
    private fun complete(item: BaseItemDto) = item.copy(mediaSources = listOf(mediaSource), chapters = emptyList(), trickplay = emptyMap())

    @Test
    fun `Queue items are read before they play and for next up`() =
        runTest(testDispatcher) {
            setupForPlaylist()
            listOf(movie, movie2, movie3).forEach {
                coEvery { mockLibraryApi.getItem(it.id) } returns successResponse(complete(it))
            }
            val viewModel = createViewModel(Destination.PlaybackList(playlist.id))
            coVerify { mockStreamChoiceService.chooseSource(complete(movie), any()) }
            // The next one is ready, the others are still light
            Assert.assertEquals(
                listOf(complete(movie), complete(movie2), movie3),
                viewModel.state.value.playlist.items
                    .map { it.item.data },
            )

            // The tracks may have changed since
            val changed = complete(movie2).copy(overview = "new")
            coEvery { mockLibraryApi.getItem(movie2.id) } returns successResponse(changed)
            viewModel.playNextUp()
            testScheduler.advanceUntilIdle()
            coVerify { mockStreamChoiceService.chooseSource(changed, any()) }
            Assert.assertEquals(changed, viewModel.currentItem.item.data)
            Assert.assertEquals(
                complete(movie3),
                viewModel.state.value.playlist.items[2]
                    .item.data,
            )
        }

    @Test
    fun `A queue item which cannot be read is an error and is not skipped`() =
        runTest(testDispatcher) {
            setupForPlaylist()
            coEvery { mockLibraryApi.getItem(movie2.id) } throws IllegalStateException("Offline")
            val viewModel = createViewModel(Destination.PlaybackList(playlist.id))
            viewModel.playNextUp()
            testScheduler.advanceUntilIdle()
            Assert.assertTrue(viewModel.state.value.loading is LoadingState.Error)
            Assert.assertEquals(1, viewModel.state.value.playlistIndex)
            verify(exactly = 1) { mockPlayer.setMediaItem(any(), any<Long>()) }
        }

    @Test
    fun `The end of an item is ignored while the next one is read`() =
        runTest(testDispatcher) {
            setupForPlaylist()
            setupPreferences { showNextUpWhen = ShowNextUpWhen.END_OF_PLAYBACK }
            val viewModel = createViewModel(Destination.PlaybackList(playlist.id))
            coEvery { mockLibraryApi.getItem(movie2.id) } coAnswers {
                delay(5.seconds)
                successResponse(movie2)
            }
            viewModel.playNextUp()
            testScheduler.advanceTimeBy(1.seconds)
            viewModel.onPlaybackStateChanged(Player.STATE_ENDED)
            testScheduler.advanceUntilIdle()
            Assert.assertNull(viewModel.state.value.nextUp)
            Assert.assertEquals(1, viewModel.state.value.playlistIndex)
        }

    @Test
    fun `Playback goes on when the queue fails`() =
        runTest(testDispatcher) {
            coEvery { mockLibraryApi.getItem(movie.id) } returns successResponse(movie)
            coEvery {
                mockPlaylistCreator.createFrom(any(), any(), any(), any(), any(), any(), any(), any())
            } throws IllegalStateException("Timeout")
            val viewModel = createViewModel(Destination.Playback(movie.id, 0L))
            Assert.assertEquals(LoadingState.Success, viewModel.state.value.loading)
            verify(exactly = 1) { mockPlayer.play() }
        }

    private fun source(
        id: String,
        builder: TestTracks.Builder,
    ) = builder.buildMediaSourceInfo().copy(id = id)

    private fun answer(source: MediaSourceInfo) =
        coEvery { mockMediaInfoApi.getPostedPlaybackInfo(any(), any()) } returns
            successResponse(PlaybackInfoResponse(mediaSources = listOf(source), playSessionId = playSessionId))

    @Test
    fun `Tracks renumbered by an added subtitle stay the chosen ones`() =
        runTest(testDispatcher) {
            val before =
                source(
                    "s",
                    TestTracks
                        .Builder()
                        .addVideo()
                        .addAudio(2)
                        .addSubtitle(2),
                )
            val after =
                source(
                    "s",
                    TestTracks
                        .Builder()
                        .addExternalSubtitle()
                        .addVideo()
                        .addAudio(2)
                        .addSubtitle(2),
                )
            val item = movie.copy(mediaSources = listOf(before))
            coEvery { mockLibraryApi.getItem(movie.id) } returns successResponse(item)
            coEvery { mockStreamChoiceService.chooseSource(any(), any()) } returns before
            coEvery { mockStreamChoiceService.chooseAudioStream(source = before, any(), any(), any(), any()) } returns
                StreamChoiceResult(before.mediaStreams!![2], StreamChoiceReason.Unknown)
            coEvery {
                mockStreamChoiceService.chooseSubtitleStream(any(), source = before, any(), any(), any(), any())
            } returns StreamChoiceResult(before.mediaStreams!![4], StreamChoiceReason.Unknown)
            answer(after)
            every {
                mockVideosApi.getVideoStreamUrl(
                    itemId = movie.id,
                    mediaSourceId = "s",
                    static = true,
                    playSessionId = playSessionId,
                )
            } returns videoStreamUrl

            val viewModel = createViewModel(Destination.Playback(movie.id, 0L))
            val playback = viewModel.state.value.currentPlayback!!
            Assert.assertEquals(3, playback.audioIndex)
            Assert.assertEquals(5, playback.subtitleIndex)
            val asked = mutableListOf<PlaybackInfoDto>()
            coVerify(exactly = 2) { mockMediaInfoApi.getPostedPlaybackInfo(any(), capture(asked)) }
            Assert.assertEquals(listOf(2, 3), asked.map { it.audioStreamIndex })
            Assert.assertEquals(listOf(4, 5), asked.map { it.subtitleStreamIndex })
            // The lists to choose from & what is saved have the new numbers too
            Assert.assertEquals(
                listOf(2, 3),
                viewModel.state.value.currentMediaInfo.audioStreams
                    .map { it.index },
            )
            Assert.assertEquals(
                after,
                viewModel.currentItem.item.data.mediaSources
                    ?.single(),
            )
            verify(exactly = 1) { mockPlayer.setMediaItem(any(), any<Long>()) }
        }

    /** Transcoding, with an external subtitle which is never found */
    private fun transcodeWithSubtitle(test: suspend TestScope.(PlaybackViewModel) -> Unit) =
        runTest(testDispatcher) {
            mockkStatic(Toast::class)
            every { Toast.makeText(any(), any<CharSequence>(), any()) } returns mockk(relaxed = true)
            try {
                val tracks =
                    source(
                        "s",
                        TestTracks
                            .Builder()
                            .addExternalSubtitle()
                            .addVideo()
                            .addAudio(),
                    )
                val transcoded =
                    tracks.copy(
                        supportsDirectPlay = false,
                        supportsDirectStream = false,
                        transcodingUrl = "/video.m3u8",
                        mediaStreams =
                            tracks.mediaStreams!!.map {
                                if (it.isExternal) it.copy(deliveryUrl = "/Subtitles/0/Stream.vtt?x=1", codec = "mov_text") else it
                            },
                    )
                every { mockApi.createUrl(any(), any(), any(), any()) } answers { "http://localhost" + firstArg<String>() }
                val item = movie.copy(mediaSources = listOf(transcoded))
                coEvery { mockLibraryApi.getItem(movie.id) } returns successResponse(item)
                coEvery { mockStreamChoiceService.chooseSource(any(), any()) } returns transcoded
                coEvery { mockStreamChoiceService.chooseAudioStream(source = transcoded, any(), any(), any(), any()) } returns
                    StreamChoiceResult(transcoded.mediaStreams!![2], StreamChoiceReason.Unknown)
                coEvery {
                    mockStreamChoiceService.chooseSubtitleStream(any(), source = transcoded, any(), any(), any(), any())
                } returns StreamChoiceResult(transcoded.mediaStreams!![0], StreamChoiceReason.Unknown)
                answer(transcoded)
                test(createViewModel(Destination.Playback(movie.id, 0L)))
            } finally {
                unmockkStatic(Toast::class)
            }
        }

    @Test
    fun `A missing external subtitle does not start transcoding again`() =
        transcodeWithSubtitle { viewModel ->
            val item = slot<MediaItem>()
            verify(exactly = 1) { mockPlayer.setMediaItem(capture(item), any<Long>()) }
            Assert.assertEquals(
                "text/vtt",
                item.captured.localConfiguration!!
                    .subtitleConfigurations
                    .single()
                    .mimeType,
            )

            val listeners = mutableListOf<Player.Listener>()
            verify { mockPlayer.addListener(capture(listeners)) }
            val withoutSubtitle =
                TestTracks
                    .Builder()
                    .addVideo()
                    .addAudio()
                    .buildForExoPlayer()
                    .toTracks()
            every { mockPlayer.currentTracks } returns withoutSubtitle
            every { mockPlayer.trackSelectionParameters } returns TrackSelectionParameters.DEFAULT
            listeners.filterIsInstance<TracksChangedListener>().single().onTracksChanged(withoutSubtitle)
            testScheduler.advanceUntilIdle()

            verify(exactly = 1) { mockPlayer.setMediaItem(any(), any<Long>()) }
            verify(exactly = 1) { Toast.makeText(any(), any<CharSequence>(), Toast.LENGTH_SHORT) }
            Assert.assertEquals(
                TrackIndex.DISABLED,
                viewModel.state.value.currentPlayback!!
                    .subtitleIndex,
            )
            Assert.assertEquals(LoadingState.Success, viewModel.state.value.loading)
        }

    @Test
    fun `When the file of the subtitle fails the video starts once without it`() =
        transcodeWithSubtitle { viewModel ->
            val error = PlaybackException("404", null, PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS)
            viewModel.onPlayerError(error)
            testScheduler.advanceUntilIdle()
            val items = mutableListOf<MediaItem>()
            verify(exactly = 2) { mockPlayer.setMediaItem(capture(items), any<Long>()) }
            Assert.assertTrue(
                items
                    .last()
                    .localConfiguration!!
                    .subtitleConfigurations
                    .isEmpty(),
            )
            verify(exactly = 1) { Toast.makeText(any(), any<CharSequence>(), Toast.LENGTH_SHORT) }
            Assert.assertEquals(LoadingState.Success, viewModel.state.value.loading)

            // It was not the subtitle: no more tries
            viewModel.onPlayerError(error)
            testScheduler.advanceUntilIdle()
            verify(exactly = 2) { mockPlayer.setMediaItem(any(), any<Long>()) }
            Assert.assertTrue(viewModel.state.value.loading is LoadingState.Error)
        }

    @OptIn(InternalCoroutinesApi::class)
    @Test
    fun `Show next up at end of playback`() =
        runTest(testDispatcher) {
            setupForPlaylist()
            setupPreferences {
                showNextUpWhen = ShowNextUpWhen.END_OF_PLAYBACK
            }

            val viewModel = createViewModel(Destination.PlaybackList(playlist.id))

            viewModel.state.value.also { state ->
                Assert.assertEquals(playlistItems.items, state.playlist.items)
                Assert.assertEquals(0, state.playlistIndex)
                Assert.assertNull(state.nextUp)
            }

            viewModel.onPlaybackStateChanged(Player.STATE_ENDED)
            testScheduler.advanceUntilIdle()

            viewModel.state.value.also { state ->
                Assert.assertEquals(movie2, state.nextUp?.data)
            }
        }

    @Test
    fun `Show next up never with automatic play`() =
        runTest(testDispatcher) {
            setupForPlaylist()
            setupPreferences {
                showNextUpWhen = ShowNextUpWhen.NEXT_UP_NEVER
                autoPlayNext = true
            }

            val viewModel = createViewModel(Destination.PlaybackList(playlist.id))

            viewModel.state.value.also { state ->
                Assert.assertEquals(playlistItems.items, state.playlist.items)
                Assert.assertEquals(0, state.playlistIndex)
                Assert.assertNull(state.nextUp)
            }

            viewModel.onPlaybackStateChanged(Player.STATE_ENDED)
            testScheduler.advanceUntilIdle()

            viewModel.state.value.also { state ->
                Assert.assertNull(state.nextUp)
                Assert.assertTrue(state.hasNext)
            }
            verify(exactly = 0) { mockNavigationManager.goBack() }
        }

    @Test
    fun `Show next up never without automatic play`() =
        runTest(testDispatcher) {
            setupForPlaylist()
            setupPreferences {
                showNextUpWhen = ShowNextUpWhen.NEXT_UP_NEVER
                autoPlayNext = false
            }

            val viewModel = createViewModel(Destination.PlaybackList(playlist.id))

            viewModel.state.value.also { state ->
                Assert.assertEquals(playlistItems.items, state.playlist.items)
                Assert.assertEquals(0, state.playlistIndex)
                Assert.assertNull(state.nextUp)
            }

            viewModel.onPlaybackStateChanged(Player.STATE_ENDED)
            testScheduler.advanceUntilIdle()

            viewModel.state.value.also { state ->
                Assert.assertNull(state.nextUp)
                Assert.assertTrue(state.hasNext)
            }
            verify(exactly = 1) { mockNavigationManager.goBack() }
        }

    /** [viewModel] plays for a group: the service is the page's own */
    private fun inGroup(viewModel: PlaybackViewModel) {
        val sync = mockk<GroupSync>(relaxed = true) { every { host } returns viewModel }
        every { mockTogether.sync } returns sync
        every { mockTogether.state } returns
            MutableStateFlow(TogetherState(group = TogetherGroup(UUID.randomUUID(), "Invented night", listOf("Anna"))))
    }

    @Test
    fun `Never show next up in a group waits for the group while the queue goes on`() =
        runTest(testDispatcher) {
            setupForPlaylist()
            setupPreferences {
                showNextUpWhen = ShowNextUpWhen.NEXT_UP_NEVER
                autoPlayNext = false
            }
            val viewModel = createViewModel(Destination.PlaybackList(playlist.id))
            inGroup(viewModel)

            viewModel.onPlaybackStateChanged(Player.STATE_ENDED)
            testScheduler.advanceUntilIdle()

            Assert.assertNull(viewModel.state.value.nextUp)
            Assert.assertEquals(0, viewModel.state.value.playlistIndex)
            verify(exactly = 0) { mockNavigationManager.goBack() }
        }

    @Test
    fun `Never show next up in a group leaves at the end of the queue`() =
        runTest(testDispatcher) {
            setupForPlaylist(Playlist(playlistItems.items.take(1)))
            setupPreferences {
                showNextUpWhen = ShowNextUpWhen.NEXT_UP_NEVER
                autoPlayNext = false
            }
            val viewModel = createViewModel(Destination.PlaybackList(playlist.id))
            inGroup(viewModel)

            viewModel.onPlaybackStateChanged(Player.STATE_ENDED)
            testScheduler.advanceUntilIdle()

            verify(exactly = 1) { mockNavigationManager.goBack() }
        }

    @Test
    fun `In a group the countdown of the credits waits for the end of the video`() =
        runTest(testDispatcher, timeout = 8.seconds) {
            withOutroScenario(
                showNextUp = ShowNextUpWhen.DURING_CREDITS,
                segments = listOf(outro(100.0, 120.0)),
                positionSeconds = 101.0,
                autoPlay = true,
                group = true,
            ) { viewModel ->
                Assert.assertNotNull(viewModel.state.value.nextUp)
                Assert.assertFalse(viewModel.shouldAutoPlayNextUp())
                viewModel.onPlaybackStateChanged(Player.STATE_ENDED)
                testScheduler.advanceTimeBy(100.milliseconds)
                testScheduler.runCurrent()
                Assert.assertTrue(viewModel.shouldAutoPlayNextUp())
            }
        }

    @Test
    fun `Out of a group the countdown starts during the credits`() =
        runTest(testDispatcher, timeout = 8.seconds) {
            withOutroScenario(
                showNextUp = ShowNextUpWhen.DURING_CREDITS,
                segments = listOf(outro(100.0, 120.0)),
                positionSeconds = 101.0,
                autoPlay = true,
            ) { viewModel ->
                Assert.assertNotNull(viewModel.state.value.nextUp)
                Assert.assertTrue(viewModel.shouldAutoPlayNextUp())
            }
        }

    private val collectionItems =
        Playlist(
            listOf(movie, movie2, movie3).map {
                PlaylistItem.Media(BaseItem(it), fromMovieCollection = true)
            },
        )

    @Test
    fun `Auto play episodes only does not auto play next movie in collection`() =
        runTest(testDispatcher) {
            setupForPlaylist(collectionItems)
            setupPreferences {
                showNextUpWhen = ShowNextUpWhen.END_OF_PLAYBACK
                autoPlayNext = true
                autoPlayNextMovies = false
            }
            val viewModel = createViewModel(Destination.PlaybackList(playlist.id))

            viewModel.onPlaybackStateChanged(Player.STATE_ENDED)
            testScheduler.advanceUntilIdle()

            Assert.assertEquals(
                movie2,
                viewModel.state.value.nextUp
                    ?.data,
            )
            Assert.assertFalse(viewModel.shouldAutoPlayNextUp())
        }

    @Test
    fun `Auto play episodes and movies auto plays next movie in collection`() =
        runTest(testDispatcher) {
            setupForPlaylist(collectionItems)
            setupPreferences {
                showNextUpWhen = ShowNextUpWhen.END_OF_PLAYBACK
                autoPlayNext = true
                autoPlayNextMovies = true
            }
            val viewModel = createViewModel(Destination.PlaybackList(playlist.id))

            viewModel.onPlaybackStateChanged(Player.STATE_ENDED)
            testScheduler.advanceUntilIdle()

            Assert.assertEquals(
                movie2,
                viewModel.state.value.nextUp
                    ?.data,
            )
            Assert.assertTrue(viewModel.shouldAutoPlayNextUp())
        }

    @Test
    fun `Auto play disabled never auto plays movies even if movies were enabled`() =
        runTest(testDispatcher) {
            setupForPlaylist(collectionItems)
            setupPreferences {
                autoPlayNext = false
                autoPlayNextMovies = true
            }
            val viewModel = createViewModel(Destination.PlaybackList(playlist.id))

            Assert.assertFalse(viewModel.shouldAutoPlayNextUp())
        }

    @Test
    fun `Auto play episodes only still auto plays other playlist items`() =
        runTest(testDispatcher) {
            setupForPlaylist()
            setupPreferences {
                autoPlayNext = true
                autoPlayNextMovies = false
            }
            val viewModel = createViewModel(Destination.PlaybackList(playlist.id))

            Assert.assertTrue(viewModel.shouldAutoPlayNextUp())
        }

    @Test
    fun `Never show next up without movie auto play leaves collection movie`() =
        runTest(testDispatcher) {
            setupForPlaylist(collectionItems)
            setupPreferences {
                showNextUpWhen = ShowNextUpWhen.NEXT_UP_NEVER
                autoPlayNext = true
                autoPlayNextMovies = false
            }
            val viewModel = createViewModel(Destination.PlaybackList(playlist.id))

            viewModel.onPlaybackStateChanged(Player.STATE_ENDED)
            testScheduler.advanceUntilIdle()

            Assert.assertNull(viewModel.state.value.nextUp)
            verify(exactly = 1) { mockNavigationManager.goBack() }
        }

    @Test
    fun `Playing next movie in collection replaces details destination`() =
        runTest(testDispatcher) {
            setupForPlaylist(collectionItems)
            val viewModel = createViewModel(Destination.PlaybackList(playlist.id))
            verify(exactly = 0) { mockNavigationManager.replaceBelowTop(any(), any()) }

            viewModel.playNextUp()
            testScheduler.advanceUntilIdle()

            val matches = slot<(Destination) -> Boolean>()
            verify(exactly = 1) {
                mockNavigationManager.replaceBelowTop(
                    Destination.MediaItem(BaseItem(movie2)),
                    capture(matches),
                )
            }
            // Only the details of the movie that was playing are replaced
            Assert.assertTrue(matches.captured(Destination.MediaItem(BaseItem(movie))))
            Assert.assertFalse(matches.captured(Destination.MediaItem(BaseItem(movie3))))
            Assert.assertFalse(matches.captured(Destination.Home()))
        }

    /**
     * Fakes the back stack of [mockNavigationManager] so the details destination below the playback can be checked
     */
    private fun fakeBackStack(vararg destinations: Destination): MutableList<Destination> {
        val backStack = destinations.toMutableList()
        every { mockNavigationManager.replaceBelowTop(any(), any()) } answers {
            val index = backStack.size - 2
            val matches = secondArg<(Destination) -> Boolean>()
            if (index >= 0 && matches(backStack[index])) {
                backStack[index] = firstArg()
                true
            } else {
                false
            }
        }
        return backStack
    }

    // movie2 stands in for an additional part of movie, which is not marked as a collection movie
    private val collectionItemsWithParts =
        Playlist(
            listOf(
                PlaylistItem.Media(BaseItem(movie), fromMovieCollection = true),
                PlaylistItem.Media(BaseItem(movie2)),
                PlaylistItem.Media(BaseItem(movie3), fromMovieCollection = true),
            ),
        )

    @Test
    fun `Details destination follows collection movies across movie parts`() =
        runTest(testDispatcher) {
            setupForPlaylist(collectionItemsWithParts)
            val playback = Destination.PlaybackList(playlist.id)
            val backStack = fakeBackStack(Destination.Home(), Destination.MediaItem(BaseItem(movie)), playback)
            val viewModel = createViewModel(playback)

            // The next part of the same movie keeps its details
            viewModel.playNextUp()
            testScheduler.advanceUntilIdle()
            Assert.assertEquals(Destination.MediaItem(BaseItem(movie)), backStack[1])

            // Moving on to the next movie shows its details
            viewModel.playNextUp()
            testScheduler.advanceUntilIdle()
            Assert.assertEquals(listOf(Destination.Home(), Destination.MediaItem(BaseItem(movie3)), playback), backStack)

            // Going back to the part of the previous movie keeps the last movie's details
            viewModel.playPrevious()
            testScheduler.advanceUntilIdle()
            Assert.assertEquals(Destination.MediaItem(BaseItem(movie3)), backStack[1])
        }

    @Test
    fun `Details destination follows playing the previous movie in collection`() =
        runTest(testDispatcher) {
            setupForPlaylist(collectionItems)
            val playback = Destination.PlaybackList(playlist.id)
            val backStack = fakeBackStack(Destination.Home(), Destination.MediaItem(BaseItem(movie)), playback)
            val viewModel = createViewModel(playback)

            viewModel.playNextUp()
            testScheduler.advanceUntilIdle()
            viewModel.playNextUp()
            testScheduler.advanceUntilIdle()
            Assert.assertEquals(Destination.MediaItem(BaseItem(movie3)), backStack[1])

            viewModel.playPrevious()
            testScheduler.advanceUntilIdle()
            Assert.assertEquals(listOf(Destination.Home(), Destination.MediaItem(BaseItem(movie2)), playback), backStack)
        }

    @Test
    fun `Direct playback of collection movies keeps the back stack`() =
        runTest(testDispatcher) {
            setupForPlaylist(collectionItems)
            val playback = Destination.PlaybackList(playlist.id)
            val backStack = fakeBackStack(Destination.Home(), playback)
            val viewModel = createViewModel(playback)

            viewModel.playNextUp()
            testScheduler.advanceUntilIdle()
            viewModel.playNextUp()
            testScheduler.advanceUntilIdle()

            Assert.assertEquals(listOf(Destination.Home(), playback), backStack)
        }

    @Test
    fun `Details destination skips a collection movie that fails to play`() =
        runTest(testDispatcher) {
            setupForPlaylist(collectionItems)
            val playback = Destination.PlaybackList(playlist.id)
            val backStack = fakeBackStack(Destination.Home(), Destination.MediaItem(BaseItem(movie)), playback)
            val viewModel = createViewModel(playback)
            every { mockStreamChoiceService.chooseSource(match<BaseItemDto> { it.id == movie2.id }, any()) } returns null
            mockkStatic(Toast::class)
            every { Toast.makeText(any(), any<CharSequence>(), any()) } returns mockk(relaxed = true)

            val replacements = mutableListOf<Destination>()
            every { mockNavigationManager.replaceBelowTop(capture(replacements), any()) } answers {
                backStack[1] = firstArg()
                true
            }

            viewModel.playNextUp()
            testScheduler.advanceUntilIdle()

            // The movie without media sources is skipped, so its details are never shown
            Assert.assertEquals(listOf(Destination.MediaItem(BaseItem(movie3))), replacements)
            Assert.assertEquals(Destination.MediaItem(BaseItem(movie3)), backStack[1])
            unmockkStatic(Toast::class)
        }

    @Test
    fun `Playing a movie without a collection does not change navigation`() =
        runTest(testDispatcher) {
            setupForPlaylist()
            val viewModel = createViewModel(Destination.PlaybackList(playlist.id))

            viewModel.playNextUp()
            testScheduler.advanceUntilIdle()

            verify(exactly = 0) { mockNavigationManager.replaceBelowTop(any(), any()) }
        }

    @Test
    fun `Playback ends with no next up`() =
        runTest(testDispatcher) {
            setupForPlaylist()
            setupPreferences {
                showNextUpWhen = ShowNextUpWhen.END_OF_PLAYBACK
                autoPlayNext = false
            }

            val viewModel = createViewModel(Destination.PlaybackList(playlist.id))

            viewModel.state.value.also { state ->
                Assert.assertEquals(playlistItems.items, state.playlist.items)
                Assert.assertEquals(0, state.playlistIndex)
                Assert.assertNull(state.nextUp)
            }
            viewModel.playNextUp()
            viewModel.playNextUp()
            testScheduler.advanceUntilIdle()

            viewModel.onPlaybackStateChanged(Player.STATE_ENDED)
            testScheduler.advanceUntilIdle()

            viewModel.state.value.also { state ->
                Assert.assertNull(state.nextUp)
                Assert.assertFalse(state.hasNext)
            }
            verify(exactly = 1) { mockNavigationManager.goBack() }
        }

    @Test
    fun `Intro playback ends always play next`() =
        runTest(testDispatcher) {
            setupPreferences {
                cinemaMode = true
                showNextUpWhen = ShowNextUpWhen.NEXT_UP_NEVER
                autoPlayNext = false
            }
            setupForPlaylist()
            coEvery { mockLibraryApi.getItem(movie.id) } returns successResponse(movie)
            coEvery { mockLibraryApi.getIntros(movie.id, any()) } returns
                successQueryResult(listOf(intro))

            val viewModel = createViewModel(Destination.PlaybackList(playlist.id))

            viewModel.state.value.also { state ->
                Assert.assertEquals(
                    listOf(PlaylistItem.Intro(BaseItem(intro))) + playlistItems.items,
                    state.playlist.items,
                )
                Assert.assertEquals(0, state.playlistIndex)
                Assert.assertNull(state.nextUp)
            }

            viewModel.onPlaybackStateChanged(Player.STATE_ENDED)
            testScheduler.advanceUntilIdle()

            viewModel.state.value.also { state ->
                Assert.assertEquals(1, state.playlistIndex)
                Assert.assertNull(state.nextUp)
            }
            verify(exactly = 0) { mockNavigationManager.goBack() }

            val mediaItems = mutableListOf<MediaItem>()
            verify(exactly = 2) {
                mockPlayer.setMediaItem(withArg { mediaItems.add(it) }, any<Long>())
            }
            Assert.assertEquals(2, mediaItems.size)
            Assert.assertEquals(intro.id.toString(), mediaItems[0].mediaId)
            Assert.assertEquals(movie.id.toString(), mediaItems[1].mediaId)
        }

    @Test
    fun playItemInPlaylist() =
        runTest(testDispatcher) {
            setupForPlaylist()
            setupPreferences {
            }

            val viewModel = createViewModel(Destination.PlaybackList(playlist.id))

            viewModel.state.value.also { state ->
                Assert.assertEquals(playlistItems.items, state.playlist.items)
                Assert.assertEquals(0, state.playlistIndex)
                Assert.assertNull(state.nextUp)
            }

            viewModel.playItemInPlaylist(BaseItem(movie3))
            testScheduler.advanceUntilIdle()

            viewModel.state.value.also { state ->
                Assert.assertEquals(2, state.playlistIndex)
                Assert.assertNull(state.nextUp)
            }
            val mediaItem = slot<MediaItem>()
            val mediaItem2 = slot<MediaItem>()
            verifyOrder {
                mockPlayer.setMediaItem(capture(mediaItem), any<Long>())
                mockPlayer.setMediaItem(capture(mediaItem2), any<Long>())
            }
            Assert.assertEquals(movie.id.toString(), mediaItem.captured.mediaId)
            Assert.assertEquals(movie3.id.toString(), mediaItem2.captured.mediaId)
        }

    @Test
    fun `Media segments auto skip`() =
        runTest(testDispatcher, timeout = 8.seconds) {
            setupForPlaylist()
            setupPreferences {
                skipIntros = SkipSegmentBehavior.AUTO_SKIP
            }

            coEvery { mockMediaSegmentsApi.getItemSegments(movie.id) } returns
                successResponse(MediaSegmentDtoQueryResult(emptyList(), 0, 0))
            coEvery { mockMediaSegmentsApi.getItemSegments(movie2.id) } returns
                successResponse(segments)

            val viewModel = createViewModel(Destination.PlaybackList(playlist.id))

            viewModel.state.value.also { state ->
                Assert.assertNull(state.currentSegment)
            }

            every { mockPlayer.currentPosition } returns 5.5.seconds.inWholeMilliseconds

            try {
                // TODO better testability
                // This will start an infinite loop
                viewModel.playNextUp()
                testScheduler.advanceTimeBy(1500.milliseconds)

                viewModel.state.value.also { state ->
                    Assert.assertEquals(introSegmentMovie2, state.currentSegment?.segment)
                    Assert.assertTrue(state.currentSegment?.interacted == true)
                }
                verify(exactly = 1) {
                    // Verify only skipping a single time
                    mockPlayer.seekTo(introSegmentMovie2.endTicks.ticks.inWholeMilliseconds + 1)
                }
            } finally {
                viewModel.segmentJob?.cancel()
            }
        }

    private val seriesId = UUID.randomUUID()

    private fun episodeDto(
        number: Int,
        series: UUID = seriesId,
    ) = movie(name = "Episode $number").copy(
        type = BaseItemKind.EPISODE,
        seriesId = series,
        parentIndexNumber = 1,
        indexNumber = number,
    )

    /**
     * Plays [first] then a second episode with a recap, with "Only if I'm continuing the series"
     *
     * The movie before them has no segments, else waiting for the start never ends
     */
    private suspend fun TestScope.withRecapScenario(
        first: BaseItemDto = episodeDto(1),
        between: PlaylistItem? = null,
        firstSegments: List<MediaSegmentDto> = emptyList(),
        leave: suspend TestScope.(PlaybackViewModel) -> Unit,
        skips: Boolean,
    ) {
        val second = episodeDto(2)
        val items =
            listOfNotNull(
                PlaylistItem.Media(BaseItem(movie)),
                PlaylistItem.Media(BaseItem(first)),
                between,
                PlaylistItem.Media(BaseItem(second)),
            )
        setupForPlaylist(Playlist(items))
        setupPreferences {
            showNextUpWhen = ShowNextUpWhen.DURING_CREDITS
            skipRecaps = SkipSegmentBehavior.ASK_TO_SKIP
            skipRecapWhenContinuing = true
        }
        val recap = outro(5.0, 10.0, type = MediaSegmentType.RECAP, itemId = second.id)
        items.forEach {
            val itsSegments =
                when (it.id) {
                    first.id -> firstSegments
                    second.id -> listOf(recap)
                    else -> emptyList()
                }
            coEvery { mockMediaSegmentsApi.getItemSegments(it.id) } returns
                successResponse(segmentsResult(itsSegments))
        }
        setPosition(5.5)
        val viewModel = createViewModel(Destination.PlaybackList(playlist.id))
        try {
            // This starts an infinite loop
            viewModel.playNextUp()
            advanceSegmentTicks()
            leave(viewModel)
            setPosition(5.5)
            advanceSegmentTicks()
            Assert.assertEquals(
                recap,
                viewModel.state.value.currentSegment
                    ?.segment,
            )
            Assert.assertEquals(
                skips,
                viewModel.state.value.currentSegment
                    ?.interacted,
            )
            verify(exactly = if (skips) 1 else 0) { mockPlayer.seekTo(recap.endTicks.ticks.inWholeMilliseconds + 1) }
        } finally {
            viewModel.segmentJob?.cancel()
        }
    }

    private fun TestScope.end(viewModel: PlaybackViewModel) {
        viewModel.onPlaybackStateChanged(Player.STATE_ENDED)
        testScheduler.advanceTimeBy(100.milliseconds)
    }

    @Test
    fun `Recap skipped after the previous episode ended`() =
        runTest(testDispatcher, timeout = 8.seconds) {
            withRecapScenario(leave = {
                end(it)
                it.playNextUp()
            }, skips = true)
        }

    @Test
    fun `Recap asked after Next in the middle of an episode`() =
        runTest(testDispatcher, timeout = 8.seconds) {
            withRecapScenario(leave = { it.playNextUp() }, skips = false)
        }

    @Test
    fun `Recap asked after an episode of another series`() =
        runTest(testDispatcher, timeout = 8.seconds) {
            withRecapScenario(first = episodeDto(1, UUID.randomUUID()), leave = {
                end(it)
                it.playNextUp()
            }, skips = false)
        }

    @Test
    fun `Recap skipped with an intro between the two episodes`() =
        runTest(testDispatcher, timeout = 8.seconds) {
            withRecapScenario(between = PlaylistItem.Intro(BaseItem(movie(name = "Server intro"))), leave = {
                // The episode ends and the intro starts by itself, then it ends too
                end(it)
                end(it)
            }, skips = true)
        }

    @Test
    fun `Recap skipped after Next Up appeared during the credits`() =
        runTest(testDispatcher, timeout = 8.seconds) {
            val first = episodeDto(1)
            withRecapScenario(
                first = first,
                firstSegments = listOf(outro(100.0, 120.0, itemId = first.id)),
                leave = {
                    setPosition(101.0)
                    advanceSegmentTicks()
                    Assert.assertNotNull(it.state.value.nextUp)
                    it.playNextUp()
                },
                skips = true,
            )
        }

    /** The subtitles remembered, as the real [SavedTracks] would keep them */
    private val lastSubtitles = mutableMapOf<UUID, LastSubtitle>()

    /** The indexes chosen through [ItemPlaybackRepository] */
    private val chosenSubtitles = mutableListOf<Int>()

    private fun subtitleSource(vararg tracks: Pair<Int, String>) =
        mediaSource.copy(
            mediaStreams =
                mediaSource.mediaStreams!!.filter { it.type != MediaStreamType.SUBTITLE } +
                    tracks.map { (index, language) ->
                        mediaSource.mediaStreams!!
                            .first { it.type == MediaStreamType.SUBTITLE }
                            .copy(index = index, language = language, title = language, isExternal = false)
                    },
        )

    /**
     * Plays the first of the playlist with English & Italian subtitles, the Italian one in use
     *
     * The second one has them with other numbers
     */
    private fun setupSubtitles() {
        setupForPlaylist()
        setupPreferences { }
        val first = subtitleSource(2 to "eng", 3 to "ita")
        val second = subtitleSource(4 to "ita", 5 to "eng")
        val sources = mapOf(movie.id to first, movie2.id to second, movie3.id to second)
        coEvery { mockStreamChoiceService.chooseSource(any(), any()) } answers {
            sources.getValue(firstArg<BaseItemDto>().id)
        }
        coEvery { mockMediaInfoApi.getPostedPlaybackInfo(any(), any()) } answers {
            successResponse(
                PlaybackInfoResponse(mediaSources = listOf(sources.getValue(firstArg())), playSessionId = playSessionId),
            )
        }
        coEvery { mockStreamChoiceService.chooseAudioStream(source = any(), any(), any(), any(), any()) } returns
            StreamChoiceResult(
                first.mediaStreams!!.first { it.type == MediaStreamType.AUDIO },
                StreamChoiceReason.Unknown,
            )
        coEvery { mockStreamChoiceService.chooseSubtitleStream(any(), any(), any(), any(), any(), any()) } answers {
            val source = secondArg<MediaSourceInfo>()
            StreamChoiceResult(source.mediaStreams!!.first { it.language == "ita" }, StreamChoiceReason.Unknown)
        }
        coEvery { mockStreamChoiceService.resolveSubtitleIndex(any(), any(), any(), any(), any()) } answers {
            val index = arg<Int>(3)
            if (index == TrackIndex.ONLY_FORCED) 2 else index
        }
        coEvery { mockStreamChoiceService.getSeriesTrackChoices(any<BaseItemDto>(), any<SeriesTrackChoiceType>()) } returns emptyList()
        coEvery { mockItemPlaybackRepository.saveTrackSelection(any(), any(), any(), any()) } answers {
            val index = thirdArg<Int>()
            chosenSubtitles.add(index)
            ItemPlayback(userId = 1, itemId = firstArg<BaseItem>().id, subtitleIndex = index)
        }
        every { mockSavedTracks.saveLastSubtitle(any(), any(), any()) } answers {
            lastSubtitles[secondArg<UUID>()] = thirdArg<LastSubtitle>()
        }
        every { mockSavedTracks.lastSubtitle(any(), any()) } answers { lastSubtitles[secondArg<UUID>()] }
    }

    private fun PlaybackViewModel.subtitleIndex() = state.value.currentPlayback?.subtitleIndex

    private fun TestScope.toggle(
        viewModel: PlaybackViewModel,
        onNone: () -> Unit = {},
    ) {
        viewModel.toggleSubtitles(onNone)
        testScheduler.advanceUntilIdle()
    }

    @Test
    fun `Subtitles turned off come back with the same track`() =
        runTest(testDispatcher) {
            setupSubtitles()
            val viewModel = createViewModel(Destination.PlaybackList(playlist.id))
            viewModel.changeSubtitleStream(2)
            testScheduler.advanceUntilIdle()

            toggle(viewModel)
            Assert.assertEquals(TrackIndex.DISABLED, viewModel.subtitleIndex())
            toggle(viewModel)
            // English, not the usual Italian
            Assert.assertEquals(2, viewModel.subtitleIndex())
            Assert.assertEquals(listOf(2, TrackIndex.DISABLED, 2), chosenSubtitles)
        }

    @Test
    fun `Subtitles come back in another item with other numbers`() =
        runTest(testDispatcher) {
            setupSubtitles()
            val viewModel = createViewModel(Destination.PlaybackList(playlist.id))
            // What the series remembers, the key being the movie itself here
            lastSubtitles[movie2.id] =
                LastSubtitle(
                    track =
                        TrackIdentity.of(
                            subtitleSource(2 to "eng", 3 to "ita").mediaStreams!!.first { it.index == 2 },
                            subtitleSource(2 to "eng", 3 to "ita").mediaStreams!!,
                        ),
                )
            coEvery { mockStreamChoiceService.chooseSubtitleStream(any(), any(), any(), any(), any(), any()) } returns null
            viewModel.playNextUp()
            testScheduler.advanceUntilIdle()
            toggle(viewModel)
            Assert.assertEquals(5, viewModel.subtitleIndex())
        }

    @Test
    fun `The full ones over only forced go back to them`() =
        runTest(testDispatcher) {
            setupSubtitles()
            val viewModel = createViewModel(Destination.PlaybackList(playlist.id))
            viewModel.changeSubtitleStream(TrackIndex.ONLY_FORCED)
            testScheduler.advanceUntilIdle()
            Assert.assertEquals(2, viewModel.subtitleIndex())

            // From the forced ones to the full ones, then back
            toggle(viewModel)
            Assert.assertEquals(3, viewModel.subtitleIndex())
            toggle(viewModel)
            Assert.assertEquals(TrackIndex.ONLY_FORCED, chosenSubtitles.last())
            Assert.assertEquals(2, viewModel.subtitleIndex())
        }

    @Test
    fun `A second press during a change is ignored`() =
        runTest(testDispatcher) {
            setupSubtitles()
            val viewModel = createViewModel(Destination.PlaybackList(playlist.id))
            viewModel.toggleSubtitles { }
            viewModel.toggleSubtitles { }
            testScheduler.advanceUntilIdle()
            Assert.assertEquals(listOf(TrackIndex.DISABLED), chosenSubtitles)
        }

    @Test
    fun `Without a track to turn on the panel is asked for`() =
        runTest(testDispatcher) {
            setupSubtitles()
            coEvery { mockStreamChoiceService.chooseSubtitleStream(any(), any(), any(), any(), any(), any()) } returns null
            val viewModel = createViewModel(Destination.PlaybackList(playlist.id))
            var asked = false
            toggle(viewModel) { asked = true }
            Assert.assertTrue(asked)
            Assert.assertTrue(chosenSubtitles.isEmpty())
        }

    @Test
    fun `Media segment ask to skip`() =
        runTest(testDispatcher, timeout = 8.seconds) {
            setupForPlaylist()
            setupPreferences {
                skipIntros = SkipSegmentBehavior.ASK_TO_SKIP
            }

            coEvery { mockMediaSegmentsApi.getItemSegments(movie.id) } returns
                successResponse(MediaSegmentDtoQueryResult(emptyList(), 0, 0))
            coEvery { mockMediaSegmentsApi.getItemSegments(movie2.id) } returns
                successResponse(segments)

            val viewModel = createViewModel(Destination.PlaybackList(playlist.id))

            viewModel.state.value.also { state ->
                Assert.assertNull(state.currentSegment)
            }

            every { mockPlayer.currentPosition } returns 5.5.seconds.inWholeMilliseconds

            try {
                // TODO better testability
                // This will start an infinite loop
                viewModel.playNextUp()
                testScheduler.advanceTimeBy(1000.milliseconds)

                viewModel.state.value.also { state ->
                    Assert.assertEquals(introSegmentMovie2, state.currentSegment?.segment)
                    Assert.assertTrue(state.currentSegment?.interacted == false)
                }
                verify(exactly = 0) { mockPlayer.seekTo(any()) }
            } finally {
                viewModel.segmentJob?.cancel()
            }
        }

    @Test
    fun `Media segment ask to skip and clicked`() =
        runTest(testDispatcher, timeout = 8.seconds) {
            setupForPlaylist()
            setupPreferences {
                skipIntros = SkipSegmentBehavior.ASK_TO_SKIP
            }

            coEvery { mockMediaSegmentsApi.getItemSegments(movie.id) } returns
                successResponse(MediaSegmentDtoQueryResult(emptyList(), 0, 0))
            coEvery { mockMediaSegmentsApi.getItemSegments(movie2.id) } returns
                successResponse(segments)

            val viewModel = createViewModel(Destination.PlaybackList(playlist.id))

            viewModel.state.value.also { state ->
                Assert.assertNull(state.currentSegment)
            }

            every { mockPlayer.currentPosition } returns 5.5.seconds.inWholeMilliseconds

            try {
                // TODO better testability
                // This will start an infinite loop
                viewModel.playNextUp()
                testScheduler.advanceTimeBy(1000.milliseconds)

                viewModel.state.value.also { state ->
                    Assert.assertEquals(introSegmentMovie2, state.currentSegment?.segment)
                    Assert.assertTrue(state.currentSegment?.interacted == false)
                }
                verify(exactly = 0) { mockPlayer.seekTo(any()) }

                viewModel.updateSegment(introSegmentMovie2.id, false)
                every { mockPlayer.currentPosition } returns introSegmentMovie2.endTicks.ticks.inWholeMilliseconds + 1
                testScheduler.advanceTimeBy(10.milliseconds)
                viewModel.state.value.also { state ->
                    Assert.assertNull(state.currentSegment)
                }
                verify(exactly = 1) {
                    // Verify only skipping a single time
                    mockPlayer.seekTo(introSegmentMovie2.endTicks.ticks.inWholeMilliseconds + 1)
                }
            } finally {
                viewModel.segmentJob?.cancel()
            }
        }

    @Test
    fun `Media segment ask to skip and dismissed`() =
        runTest(testDispatcher, timeout = 8.seconds) {
            setupForPlaylist()
            setupPreferences {
                skipIntros = SkipSegmentBehavior.ASK_TO_SKIP
            }

            coEvery { mockMediaSegmentsApi.getItemSegments(movie.id) } returns
                successResponse(MediaSegmentDtoQueryResult(emptyList(), 0, 0))
            coEvery { mockMediaSegmentsApi.getItemSegments(movie2.id) } returns
                successResponse(segments)

            val viewModel = createViewModel(Destination.PlaybackList(playlist.id))

            viewModel.state.value.also { state ->
                Assert.assertNull(state.currentSegment)
            }

            every { mockPlayer.currentPosition } returns 5.5.seconds.inWholeMilliseconds

            try {
                // TODO better testability
                // This will start an infinite loop
                viewModel.playNextUp()
                testScheduler.advanceTimeBy(1000.milliseconds)

                viewModel.state.value.also { state ->
                    Assert.assertEquals(introSegmentMovie2, state.currentSegment?.segment)
                    Assert.assertTrue(state.currentSegment?.interacted == false)
                }

                viewModel.updateSegment(introSegmentMovie2.id, true)
                testScheduler.advanceTimeBy(10.milliseconds)
                viewModel.state.value.also { state ->
                    Assert.assertEquals(introSegmentMovie2, state.currentSegment?.segment)
                    Assert.assertTrue(state.currentSegment?.interacted == true)
                }

                // Never skipped
                verify(exactly = 0) { mockPlayer.seekTo(any()) }
            } finally {
                viewModel.segmentJob?.cancel()
            }
        }

    @Test
    fun `Media segment ignore`() =
        runTest(testDispatcher, timeout = 8.seconds) {
            setupForPlaylist()
            setupPreferences {
                skipIntros = SkipSegmentBehavior.IGNORE
            }

            coEvery { mockMediaSegmentsApi.getItemSegments(movie.id) } returns
                successResponse(MediaSegmentDtoQueryResult(emptyList(), 0, 0))
            coEvery { mockMediaSegmentsApi.getItemSegments(movie2.id) } returns
                successResponse(segments)

            val viewModel = createViewModel(Destination.PlaybackList(playlist.id))

            viewModel.state.value.also { state ->
                Assert.assertNull(state.currentSegment)
            }

            every { mockPlayer.currentPosition } returns 5.5.seconds.inWholeMilliseconds

            try {
                // TODO better testability
                // This will start an infinite loop
                viewModel.playNextUp()
                testScheduler.advanceTimeBy(1000.milliseconds)

                viewModel.state.value.also { state ->
                    Assert.assertNull(state.currentSegment)
                }
                verify(exactly = 0) { mockPlayer.seekTo(any()) }
            } finally {
                viewModel.segmentJob?.cancel()
            }
        }

    @Test
    fun `Media segment not at current position`() =
        runTest(testDispatcher, timeout = 8.seconds) {
            setupForPlaylist()
            setupPreferences {
                skipIntros = SkipSegmentBehavior.AUTO_SKIP
            }

            coEvery { mockMediaSegmentsApi.getItemSegments(movie.id) } returns
                successResponse(MediaSegmentDtoQueryResult(emptyList(), 0, 0))
            coEvery { mockMediaSegmentsApi.getItemSegments(movie2.id) } returns
                successResponse(segments)

            val viewModel = createViewModel(Destination.PlaybackList(playlist.id))

            viewModel.state.value.also { state ->
                Assert.assertNull(state.currentSegment)
            }

            every { mockPlayer.currentPosition } returns 2.5.seconds.inWholeMilliseconds

            try {
                // TODO better testability
                // This will start an infinite loop
                viewModel.playNextUp()
                testScheduler.advanceTimeBy(1000.milliseconds)

                viewModel.state.value.also { state ->
                    Assert.assertNull(state.currentSegment)
                }
                verify(exactly = 0) { mockPlayer.seekTo(any()) }
            } finally {
                viewModel.segmentJob?.cancel()
            }
        }

    // Tests for ShowNextUpWhen.AUTOMATIC & related outro behavior

    private val videoDuration = 120.seconds

    private fun outro(
        start: Double,
        end: Double,
        type: MediaSegmentType = MediaSegmentType.OUTRO,
        itemId: UUID = movie2.id,
    ) = MediaSegmentDto(
        id = UUID.randomUUID(),
        itemId = itemId,
        type = type,
        startTicks = start.seconds.inWholeTicks,
        endTicks = end.seconds.inWholeTicks,
    )

    private fun segmentsResult(items: List<MediaSegmentDto>) = MediaSegmentDtoQueryResult(items, items.size, 0)

    private fun setPosition(seconds: Double) {
        every { mockPlayer.currentPosition } returns seconds.seconds.inWholeMilliseconds
    }

    private fun TestScope.advanceSegmentTicks() = testScheduler.advanceTimeBy(1600.milliseconds)

    /**
     * Plays the second item (so the third is the next up) of a playlist with the given segments
     */
    private suspend fun TestScope.withOutroScenario(
        showNextUp: ShowNextUpWhen,
        skipOutros: SkipSegmentBehavior = SkipSegmentBehavior.IGNORE,
        segments: List<MediaSegmentDto>,
        durationMs: Long = videoDuration.inWholeMilliseconds,
        positionSeconds: Double,
        autoPlay: Boolean = false,
        group: Boolean = false,
        block: suspend (PlaybackViewModel) -> Unit,
    ) {
        setupForPlaylist()
        setupPreferences {
            showNextUpWhen = showNextUp
            this.skipOutros = skipOutros
            autoPlayNext = autoPlay
        }
        coEvery { mockMediaSegmentsApi.getItemSegments(movie.id) } returns
            successResponse(segmentsResult(emptyList()))
        coEvery { mockMediaSegmentsApi.getItemSegments(movie2.id) } returns
            successResponse(segmentsResult(segments))
        every { mockPlayer.duration } returns durationMs
        // In a group the video is loaded first, then joined: the position is reached after
        setPosition(if (group) 50.0 else positionSeconds)

        val viewModel = createViewModel(Destination.PlaybackList(playlist.id))
        try {
            // TODO better testability, this starts an infinite loop
            viewModel.playNextUp()
            advanceSegmentTicks()
            Assert.assertEquals(1, viewModel.state.value.playlistIndex)
            if (group) {
                inGroup(viewModel)
                setPosition(positionSeconds)
                advanceSegmentTicks()
            }
            block(viewModel)
        } finally {
            viewModel.segmentJob?.cancel()
        }
    }

    @Test
    fun `Automatic shows next up at start of terminal outro`() =
        runTest(testDispatcher, timeout = 8.seconds) {
            val terminal = outro(100.0, 120.0)
            withOutroScenario(
                showNextUp = ShowNextUpWhen.AUTOMATIC,
                segments = listOf(terminal),
                positionSeconds = 100.5,
            ) { viewModel ->
                Assert.assertEquals(
                    movie3,
                    viewModel.state.value.nextUp
                        ?.data,
                )
                verify(exactly = 0) { mockPlayer.seekTo(any()) }
            }
        }

    @Test
    fun `Automatic terminal outro has priority over an overlapping segment`() =
        runTest(testDispatcher, timeout = 8.seconds) {
            // The overlapping segment comes first, as returned by the server
            val preview = outro(105.0, 118.0, type = MediaSegmentType.PREVIEW)
            val terminal = outro(100.0, 120.0)
            withOutroScenario(
                showNextUp = ShowNextUpWhen.AUTOMATIC,
                segments = listOf(preview, terminal),
                positionSeconds = 110.0,
            ) { viewModel ->
                Assert.assertEquals(
                    movie3,
                    viewModel.state.value.nextUp
                        ?.data,
                )
                verify(exactly = 0) { mockPlayer.seekTo(any()) }
            }
        }

    @Test
    fun `Automatic does not show next up before the terminal outro`() =
        runTest(testDispatcher, timeout = 8.seconds) {
            val terminal = outro(100.0, 120.0)
            withOutroScenario(
                showNextUp = ShowNextUpWhen.AUTOMATIC,
                segments = listOf(terminal),
                positionSeconds = 99.0,
            ) { viewModel ->
                Assert.assertNull(viewModel.state.value.nextUp)
            }
        }

    @Test
    fun `Automatic intermediate outro asks to skip and does not show next up`() =
        runTest(testDispatcher, timeout = 8.seconds) {
            // Outro ends well before the end, there is a post credits scene
            val intermediate = outro(80.0, 90.0)
            withOutroScenario(
                showNextUp = ShowNextUpWhen.AUTOMATIC,
                skipOutros = SkipSegmentBehavior.ASK_TO_SKIP,
                segments = listOf(intermediate),
                positionSeconds = 85.0,
            ) { viewModel ->
                viewModel.state.value.also { state ->
                    Assert.assertNull(state.nextUp)
                    Assert.assertEquals(intermediate, state.currentSegment?.segment)
                    Assert.assertFalse(state.currentSegment?.interacted == true)
                }
                // Next up is shown at the end of playback instead
                viewModel.onPlaybackStateChanged(Player.STATE_ENDED)
                // Not advanceUntilIdle, the segment listener never completes
                testScheduler.advanceTimeBy(100.milliseconds)
                Assert.assertEquals(
                    movie3,
                    viewModel.state.value.nextUp
                        ?.data,
                )
            }
        }

    @Test
    fun `Automatic intermediate outro with auto skip keeps the following scene`() =
        runTest(testDispatcher, timeout = 8.seconds) {
            val intermediate = outro(80.0, 90.0)
            withOutroScenario(
                showNextUp = ShowNextUpWhen.AUTOMATIC,
                skipOutros = SkipSegmentBehavior.AUTO_SKIP,
                segments = listOf(intermediate),
                positionSeconds = 85.0,
            ) { viewModel ->
                Assert.assertNull(viewModel.state.value.nextUp)
                // Skipped exactly once and only to the end of the outro, not the end of the video
                verify(exactly = 1) {
                    mockPlayer.seekTo(intermediate.endTicks.ticks.inWholeMilliseconds + 1)
                }
                verify(exactly = 1) { mockPlayer.seekTo(any()) }
            }
        }

    @Test
    fun `Automatic with multiple outros only shows next up for the last`() =
        runTest(testDispatcher, timeout = 8.seconds) {
            val first = outro(30.0, 40.0)
            val second = outro(60.0, 70.0)
            val terminal = outro(105.0, 120.0)
            withOutroScenario(
                showNextUp = ShowNextUpWhen.AUTOMATIC,
                skipOutros = SkipSegmentBehavior.ASK_TO_SKIP,
                // Intentionally not sorted
                segments = listOf(terminal, first, second),
                positionSeconds = 35.0,
            ) { viewModel ->
                viewModel.state.value.also { state ->
                    Assert.assertNull(state.nextUp)
                    Assert.assertEquals(first, state.currentSegment?.segment)
                }

                setPosition(65.0)
                advanceSegmentTicks()
                viewModel.state.value.also { state ->
                    Assert.assertNull(state.nextUp)
                    Assert.assertEquals(second, state.currentSegment?.segment)
                }

                setPosition(110.0)
                advanceSegmentTicks()
                viewModel.state.value.also { state ->
                    Assert.assertEquals(movie3, state.nextUp?.data)
                }
                verify(exactly = 0) { mockPlayer.seekTo(any()) }
            }
        }

    private suspend fun TestScope.toleranceScenario(
        outroEnd: Double,
        expectNextUp: Boolean,
    ) {
        withOutroScenario(
            showNextUp = ShowNextUpWhen.AUTOMATIC,
            segments = listOf(outro(100.0, outroEnd)),
            positionSeconds = 101.0,
        ) { viewModel ->
            Assert.assertEquals(expectNextUp, viewModel.state.value.nextUp != null)
        }
    }

    @Test
    fun `Automatic tolerance below threshold`() =
        runTest(testDispatcher, timeout = 8.seconds) {
            toleranceScenario(outroEnd = 116.0, expectNextUp = true)
        }

    @Test
    fun `Automatic tolerance at threshold`() =
        runTest(testDispatcher, timeout = 8.seconds) {
            toleranceScenario(outroEnd = 115.0, expectNextUp = true)
        }

    @Test
    fun `Automatic tolerance above threshold`() =
        runTest(testDispatcher, timeout = 8.seconds) {
            toleranceScenario(outroEnd = 114.999, expectNextUp = false)
        }

    @Test
    fun `Automatic with unknown duration falls back to end of playback`() =
        runTest(testDispatcher, timeout = 8.seconds) {
            withOutroScenario(
                showNextUp = ShowNextUpWhen.AUTOMATIC,
                segments = listOf(outro(100.0, 120.0)),
                durationMs = C.TIME_UNSET,
                positionSeconds = 105.0,
            ) { viewModel ->
                Assert.assertNull(viewModel.state.value.nextUp)
                viewModel.onPlaybackStateChanged(Player.STATE_ENDED)
                // Not advanceUntilIdle, the segment listener never completes
                testScheduler.advanceTimeBy(100.milliseconds)
                Assert.assertEquals(
                    movie3,
                    viewModel.state.value.nextUp
                        ?.data,
                )
            }
        }

    @Test
    fun `Automatic with zero duration falls back to end of playback`() =
        runTest(testDispatcher, timeout = 8.seconds) {
            withOutroScenario(
                showNextUp = ShowNextUpWhen.AUTOMATIC,
                segments = listOf(outro(100.0, 120.0)),
                durationMs = 0L,
                positionSeconds = 105.0,
            ) { viewModel ->
                Assert.assertNull(viewModel.state.value.nextUp)
            }
        }

    @Test
    fun `Automatic with inconsistent segment falls back to end of playback`() =
        runTest(testDispatcher, timeout = 8.seconds) {
            // Segment ends way after the video does, eg it was created for a different version
            withOutroScenario(
                showNextUp = ShowNextUpWhen.AUTOMATIC,
                segments = listOf(outro(100.0, 400.0)),
                positionSeconds = 105.0,
            ) { viewModel ->
                Assert.assertNull(viewModel.state.value.nextUp)
            }
        }

    @Test
    fun `Automatic without segments shows next up at end of playback`() =
        runTest(testDispatcher, timeout = 8.seconds) {
            setupForPlaylist()
            setupPreferences { showNextUpWhen = ShowNextUpWhen.AUTOMATIC }
            coEvery { mockMediaSegmentsApi.getItemSegments(any()) } returns
                successResponse(segmentsResult(emptyList()))
            every { mockPlayer.duration } returns videoDuration.inWholeMilliseconds
            setPosition(110.0)

            val viewModel = createViewModel(Destination.PlaybackList(playlist.id))
            try {
                viewModel.playNextUp()
                advanceSegmentTicks()
                Assert.assertNull(viewModel.state.value.nextUp)

                viewModel.onPlaybackStateChanged(Player.STATE_ENDED)
                // Not advanceUntilIdle, the segment listener never completes
                testScheduler.advanceTimeBy(100.milliseconds)
                Assert.assertEquals(
                    movie3,
                    viewModel.state.value.nextUp
                        ?.data,
                )
            } finally {
                viewModel.segmentJob?.cancel()
            }
        }

    @Test
    fun `Automatic ignores segments other than outros`() =
        runTest(testDispatcher, timeout = 8.seconds) {
            val outro = outro(80.0, 95.0)
            val preview = outro(95.0, 120.0, MediaSegmentType.PREVIEW)
            withOutroScenario(
                showNextUp = ShowNextUpWhen.AUTOMATIC,
                skipOutros = SkipSegmentBehavior.ASK_TO_SKIP,
                segments = listOf(outro, preview),
                positionSeconds = 100.0,
            ) { viewModel ->
                // Preview is not treated as part of the outro
                viewModel.state.value.also { state ->
                    Assert.assertNull(state.nextUp)
                    // Preview skip behavior is the default which is ignore
                    Assert.assertNull(state.currentSegment)
                }
            }
        }

    @Test
    fun `Automatic does not auto skip terminal outro while next up is shown`() =
        runTest(testDispatcher, timeout = 8.seconds) {
            val terminal = outro(100.0, 120.0)
            withOutroScenario(
                showNextUp = ShowNextUpWhen.AUTOMATIC,
                skipOutros = SkipSegmentBehavior.AUTO_SKIP,
                segments = listOf(terminal),
                positionSeconds = 101.0,
            ) { viewModel ->
                advanceSegmentTicks()
                viewModel.state.value.also { state ->
                    Assert.assertEquals(movie3, state.nextUp?.data)
                    // Can still be skipped manually
                    Assert.assertEquals(terminal, state.currentSegment?.segment)
                    Assert.assertFalse(state.currentSegment?.interacted == true)
                }
                verify(exactly = 0) { mockPlayer.seekTo(any()) }
            }
        }

    @Test
    fun `Automatic dismissing next up keeps watching credits and allows manual skip`() =
        runTest(testDispatcher, timeout = 8.seconds) {
            val terminal = outro(100.0, 120.0)
            withOutroScenario(
                showNextUp = ShowNextUpWhen.AUTOMATIC,
                skipOutros = SkipSegmentBehavior.AUTO_SKIP,
                segments = listOf(terminal),
                positionSeconds = 101.0,
            ) { viewModel ->
                Assert.assertNotNull(viewModel.state.value.nextUp)

                viewModel.cancelUpNextEpisode()
                advanceSegmentTicks()
                advanceSegmentTicks()

                viewModel.state.value.also { state ->
                    // Not shown again & not skipped
                    Assert.assertNull(state.nextUp)
                    Assert.assertEquals(terminal, state.currentSegment?.segment)
                    Assert.assertFalse(state.currentSegment?.interacted == true)
                }
                verify(exactly = 0) { mockPlayer.seekTo(any()) }

                // Manual skip works
                viewModel.updateSegment(terminal.id, false)
                testScheduler.advanceTimeBy(10.milliseconds)
                verify(exactly = 1) {
                    mockPlayer.seekTo(terminal.endTicks.ticks.inWholeMilliseconds + 1)
                }
            }
        }

    @Test
    fun `Automatic terminal outro auto skips when there is no next item`() =
        runTest(testDispatcher, timeout = 8.seconds) {
            setupForPlaylist()
            setupPreferences {
                showNextUpWhen = ShowNextUpWhen.AUTOMATIC
                skipOutros = SkipSegmentBehavior.AUTO_SKIP
            }
            val terminal = outro(100.0, 120.0, itemId = movie3.id)
            coEvery { mockMediaSegmentsApi.getItemSegments(any()) } returns
                successResponse(segmentsResult(emptyList()))
            coEvery { mockMediaSegmentsApi.getItemSegments(movie3.id) } returns
                successResponse(segmentsResult(listOf(terminal)))
            every { mockPlayer.duration } returns videoDuration.inWholeMilliseconds
            setPosition(101.0)

            val viewModel = createViewModel(Destination.PlaybackList(playlist.id))
            try {
                viewModel.playNextUp()
                viewModel.playNextUp()
                advanceSegmentTicks()
                viewModel.state.value.also { state ->
                    Assert.assertFalse(state.hasNext)
                    Assert.assertNull(state.nextUp)
                }
                // Same as the other modes, the configured behavior is used
                verify(exactly = 1) {
                    mockPlayer.seekTo(terminal.endTicks.ticks.inWholeMilliseconds + 1)
                }
            } finally {
                viewModel.segmentJob?.cancel()
            }
        }

    // Other modes are unchanged

    @Test
    fun `During credits shows next up for any outro`() =
        runTest(testDispatcher, timeout = 8.seconds) {
            withOutroScenario(
                showNextUp = ShowNextUpWhen.DURING_CREDITS,
                segments = listOf(outro(80.0, 90.0)),
                positionSeconds = 85.0,
            ) { viewModel ->
                Assert.assertEquals(
                    movie3,
                    viewModel.state.value.nextUp
                        ?.data,
                )
            }
        }

    @Test
    fun `During credits still auto skips outro after next up`() =
        runTest(testDispatcher, timeout = 8.seconds) {
            val terminal = outro(100.0, 120.0)
            withOutroScenario(
                showNextUp = ShowNextUpWhen.DURING_CREDITS,
                skipOutros = SkipSegmentBehavior.AUTO_SKIP,
                segments = listOf(terminal),
                positionSeconds = 101.0,
            ) { viewModel ->
                Assert.assertNotNull(viewModel.state.value.nextUp)
                verify(exactly = 1) {
                    mockPlayer.seekTo(terminal.endTicks.ticks.inWholeMilliseconds + 1)
                }
            }
        }

    @Test
    fun `End of playback does not show next up during outro`() =
        runTest(testDispatcher, timeout = 8.seconds) {
            withOutroScenario(
                showNextUp = ShowNextUpWhen.END_OF_PLAYBACK,
                segments = listOf(outro(100.0, 120.0)),
                positionSeconds = 105.0,
            ) { viewModel ->
                Assert.assertNull(viewModel.state.value.nextUp)
            }
        }

    @Test
    fun `End of playback still auto skips terminal outro`() =
        runTest(testDispatcher, timeout = 8.seconds) {
            val terminal = outro(100.0, 120.0)
            withOutroScenario(
                showNextUp = ShowNextUpWhen.END_OF_PLAYBACK,
                skipOutros = SkipSegmentBehavior.AUTO_SKIP,
                segments = listOf(terminal),
                positionSeconds = 105.0,
            ) { viewModel ->
                Assert.assertNull(viewModel.state.value.nextUp)
                verify(exactly = 1) {
                    mockPlayer.seekTo(terminal.endTicks.ticks.inWholeMilliseconds + 1)
                }
            }
        }

    @Test
    fun `Never does not show next up during outro`() =
        runTest(testDispatcher, timeout = 8.seconds) {
            withOutroScenario(
                showNextUp = ShowNextUpWhen.NEXT_UP_NEVER,
                segments = listOf(outro(100.0, 120.0)),
                positionSeconds = 105.0,
            ) { viewModel ->
                Assert.assertNull(viewModel.state.value.nextUp)
            }
        }

    @Test
    fun `Automatic shows next up at end of playback`() =
        runTest(testDispatcher) {
            setupForPlaylist()
            setupPreferences { showNextUpWhen = ShowNextUpWhen.AUTOMATIC }

            val viewModel = createViewModel(Destination.PlaybackList(playlist.id))
            Assert.assertNull(viewModel.state.value.nextUp)

            viewModel.onPlaybackStateChanged(Player.STATE_ENDED)
            testScheduler.advanceUntilIdle()

            Assert.assertEquals(
                movie2,
                viewModel.state.value.nextUp
                    ?.data,
            )
        }

    /** What the server is told about the videos left, in its order */
    private val told = mutableListOf<String>()

    /** Plays the playlist at 80% of [movie] */
    private suspend fun TestScope.leftAt(
        seconds: Int = 80,
        items: Playlist = playlistItems,
        start: Int = 0,
    ): PlaybackViewModel {
        setupForPlaylist(items)
        setupPreferences {}
        coEvery { mockMediaSegmentsApi.getItemSegments(any()) } returns successResponse(segmentsResult(emptyList()))
        every { mockPlayer.currentPosition } returns seconds * 1000L
        every { mockPlayer.duration } returns 100_000L
        val sessionApi = mockk<SessionApi>(relaxed = true)
        every { mockApi.sessionApi } returns sessionApi
        coEvery { sessionApi.reportPlaybackStopped(any<PlaybackStopInfo>()) } answers {
            told += "stopped ${names[firstArg<PlaybackStopInfo>().itemId]}"
            mockk(relaxed = true)
        }
        coEvery { mockFavoriteWatchManager.setWatched(any(), any()) } answers {
            told += "watched ${names[firstArg<UUID>()]}"
            mockk(relaxed = true)
        }
        return createViewModel(Destination.PlaybackList(playlist.id, startIndex = start))
    }

    private val names get() = mapOf(movie.id to "1", movie2.id to "2", movie3.id to "3")

    private fun watched() = told.filter { it.startsWith("watched") }

    @Test
    fun `Next marks the video left as seen after its end is reported`() =
        runTest(testDispatcher) {
            val viewModel = leftAt()
            viewModel.playNextUp()
            testScheduler.advanceUntilIdle()
            Assert.assertEquals(listOf("stopped 1", "watched 1"), told)
        }

    @Test
    fun `A video seen before and watched again is marked again`() =
        runTest(testDispatcher) {
            val seen =
                movie.copy(
                    userData =
                        UserItemDataDto(
                            playbackPositionTicks = 0L,
                            playCount = 1,
                            isFavorite = false,
                            lastPlayedDate = null,
                            played = true,
                            key = "",
                            itemId = movie.id,
                        ),
                )
            val viewModel = leftAt(items = Playlist.fromMedia(listOf(BaseItem(seen), BaseItem(movie2))))
            viewModel.playNextUp()
            testScheduler.advanceUntilIdle()
            Assert.assertEquals(listOf("stopped 1", "watched 1"), told)
        }

    @Test
    fun `Next in the middle marks nothing`() =
        runTest(testDispatcher) {
            val viewModel = leftAt(seconds = 50)
            viewModel.playNextUp()
            testScheduler.advanceUntilIdle()
            Assert.assertEquals(listOf("stopped 1"), told)
        }

    @Test
    fun `Previous, the queue and leaving mark nothing`() =
        runTest(testDispatcher) {
            val viewModel = leftAt()
            viewModel.playItemInPlaylist(BaseItem(movie2))
            testScheduler.advanceUntilIdle()
            viewModel.playPrevious()
            testScheduler.advanceUntilIdle()
            viewModel.release()
            testScheduler.advanceUntilIdle()
            Assert.assertEquals(listOf("stopped 1", "stopped 2", "stopped 1"), told)
        }

    @Test
    fun `An item which cannot play marks nothing`() =
        runTest(testDispatcher) {
            // Telling that it is skipped
            mockkStatic(Toast::class)
            every { Toast.makeText(any(), any<CharSequence>(), any()) } returns mockk(relaxed = true)
            val viewModel = leftAt()
            every { mockStreamChoiceService.chooseSource(match<BaseItemDto> { it.id == movie2.id }, any()) } returns null
            viewModel.playNextUp()
            testScheduler.advanceUntilIdle()
            Assert.assertEquals(2, viewModel.state.value.playlistIndex)
            Assert.assertEquals(listOf("watched 1"), watched())
            unmockkStatic(Toast::class)
        }

    @Test
    fun `Leaving before the next one starts still marks`() =
        runTest(testDispatcher) {
            val viewModel = leftAt()
            coEvery { mockMediaInfoApi.getPostedPlaybackInfo(any(), any()) } coAnswers { awaitCancellation() }
            viewModel.playNextUp()
            testScheduler.advanceUntilIdle()
            Assert.assertEquals(emptyList<String>(), told)
            viewModel.release()
            testScheduler.advanceUntilIdle()
            Assert.assertEquals(listOf("stopped 1", "watched 1"), told)
        }

    /** Long enough without the remote for the question to be due, see [askSoon] */
    private fun leaveTheRemote() = Thread.sleep(250)

    private fun PlaybackPreferences.Builder.askSoon() {
        autoPlayNext = true
        passOutProtectionMs = 200
        showNextUpWhen = ShowNextUpWhen.END_OF_PLAYBACK
    }

    private suspend fun TestScope.ended(
        items: Playlist = playlistItems,
        prefs: PlaybackPreferences.Builder.() -> Unit = {},
        beforeTheEnd: (PlaybackViewModel) -> Unit = {},
    ): PlaybackViewModel {
        setupForPlaylist(items)
        setupPreferences {
            askSoon()
            prefs()
        }
        coEvery { mockMediaSegmentsApi.getItemSegments(any()) } returns successResponse(segmentsResult(emptyList()))
        val viewModel = createViewModel(Destination.PlaybackList(playlist.id))
        leaveTheRemote()
        beforeTheEnd(viewModel)
        viewModel.onPlaybackStateChanged(Player.STATE_ENDED)
        testScheduler.advanceUntilIdle()
        return viewModel
    }

    private fun PlaybackViewModel.asked() = state.value.askStillWatching

    private fun PlaybackViewModel.offered() = state.value.nextUp?.data

    @Test
    fun `Long without the remote asks before the next one`() =
        runTest(testDispatcher) {
            val viewModel = ended()
            Assert.assertTrue(viewModel.asked())
            Assert.assertEquals(movie2, viewModel.offered())
            Assert.assertEquals(0, viewModel.state.value.playlistIndex)
            Assert.assertFalse(viewModel.shouldAutoPlayNextUp())
            viewModel.cancelUpNextEpisode()
            Assert.assertFalse(viewModel.asked())
        }

    @Test
    fun `A key pressed meanwhile keeps the normal rule`() =
        runTest(testDispatcher) {
            val viewModel = ended(beforeTheEnd = { it.reportInteraction() })
            Assert.assertFalse(viewModel.asked())
            Assert.assertEquals(movie2, viewModel.offered())
            Assert.assertTrue(viewModel.shouldAutoPlayNextUp())
        }

    @Test
    fun `Without automatic play nothing is asked`() =
        runTest(testDispatcher) {
            val viewModel = ended(prefs = { autoPlayNext = false })
            Assert.assertFalse(viewModel.asked())
            Assert.assertFalse(viewModel.shouldAutoPlayNextUp())
        }

    @Test
    fun `Never showing the next one asks nothing`() =
        runTest(testDispatcher) {
            val viewModel = ended(prefs = { showNextUpWhen = ShowNextUpWhen.NEXT_UP_NEVER })
            Assert.assertFalse(viewModel.asked())
            Assert.assertNull(viewModel.offered())
        }

    @Test
    fun `The question comes before an introduction & shows what follows it`() =
        runTest(testDispatcher) {
            val items =
                Playlist(
                    listOf(
                        PlaylistItem.Media(BaseItem(movie)),
                        PlaylistItem.Intro(BaseItem(intro)),
                        PlaylistItem.Media(BaseItem(movie2)),
                    ),
                )
            val viewModel = ended(items)
            Assert.assertTrue(viewModel.asked())
            Assert.assertEquals(movie2, viewModel.offered())
            Assert.assertEquals(0, viewModel.state.value.playlistIndex)
        }

    @Test
    fun `The last one is not asked about`() =
        runTest(testDispatcher) {
            val viewModel = ended(Playlist(listOf(PlaylistItem.Media(BaseItem(movie)))))
            Assert.assertFalse(viewModel.asked())
            verify { mockNavigationManager.goBack() }
        }

    private suspend fun TestScope.creditsReached(showNextUp: ShowNextUpWhen) {
        val credits = outro(100.0, 120.0)
        setupForPlaylist()
        setupPreferences {
            askSoon()
            showNextUpWhen = showNextUp
            skipOutros = SkipSegmentBehavior.IGNORE
        }
        coEvery { mockMediaSegmentsApi.getItemSegments(movie.id) } returns successResponse(segmentsResult(emptyList()))
        coEvery { mockMediaSegmentsApi.getItemSegments(movie2.id) } returns
            successResponse(segmentsResult(listOf(credits)))
        every { mockPlayer.duration } returns 120_000L
        setPosition(101.0)
        val viewModel = createViewModel(Destination.PlaybackList(playlist.id))
        leaveTheRemote()
        try {
            viewModel.playNextUp()
            // Next is a key on the screen: the time starts again from it
            leaveTheRemote()
            advanceSegmentTicks()
            Assert.assertNull(viewModel.state.value.nextUp)
        } finally {
            viewModel.segmentJob?.cancel()
        }
    }

    @Test
    fun `Nothing is offered during the credits when it would ask, automatic`() =
        runTest(testDispatcher, timeout = 8.seconds) { creditsReached(ShowNextUpWhen.AUTOMATIC) }

    @Test
    fun `Nothing is offered during the credits when it would ask`() =
        runTest(testDispatcher, timeout = 8.seconds) { creditsReached(ShowNextUpWhen.DURING_CREDITS) }

    private var sleepNow = 0L

    private suspend fun TestScope.withTimer(
        choice: SleepChoice,
        items: Playlist = playlistItems,
    ): PlaybackViewModel {
        setupForPlaylist(items)
        setupPreferences {
            autoPlayNext = true
            showNextUpWhen = ShowNextUpWhen.END_OF_PLAYBACK
        }
        coEvery { mockMediaSegmentsApi.getItemSegments(any()) } returns successResponse(segmentsResult(emptyList()))
        val viewModel = createViewModel(Destination.PlaybackList(playlist.id))
        viewModel.clock = { sleepNow }
        viewModel.setSleepTimer(choice)
        return viewModel
    }

    /** The time passes, then the timer looks at the clock */
    private fun TestScope.after(minutes: Int) {
        sleepNow += minutes * 60_000L
        testScheduler.advanceTimeBy(1100.milliseconds)
        testScheduler.runCurrent()
    }

    @Test
    fun `The sleep timer pauses and goes off`() =
        runTest(testDispatcher) {
            val viewModel = withTimer(SleepChoice.MINUTES_15)
            after(14)
            verify(exactly = 0) { mockPlayer.pause() }
            after(1)
            verify(exactly = 1) { mockPlayer.pause() }
            Assert.assertEquals(SleepChoice.OFF, viewModel.sleep.value.choice)
        }

    @Test
    fun `The sleep timer goes on with the next video`() =
        runTest(testDispatcher) {
            val viewModel = withTimer(SleepChoice.MINUTES_15)
            viewModel.playNextUp()
            testScheduler.advanceTimeBy(100.milliseconds)
            Assert.assertEquals(SleepChoice.MINUTES_15, viewModel.sleep.value.choice)
            after(15)
            verify(exactly = 1) { mockPlayer.pause() }
        }

    @Test
    fun `The time reached while loading starts the video paused`() =
        runTest(testDispatcher) {
            val viewModel = withTimer(SleepChoice.MINUTES_15)
            val ready = CompletableDeferred<Unit>()
            coEvery { mockMediaInfoApi.getPostedPlaybackInfo(any(), any()) } coAnswers {
                ready.await()
                successResponse(PlaybackInfoResponse(mediaSources = listOf(mediaSource), playSessionId = playSessionId))
            }
            viewModel.playNextUp()
            testScheduler.advanceTimeBy(100.milliseconds)
            after(15)
            ready.complete(Unit)
            testScheduler.advanceUntilIdle()
            // Only the first video was ever told to play
            verify(exactly = 1) { mockPlayer.play() }
        }

    @Test
    fun `End of episode starts nothing by itself`() =
        runTest(testDispatcher) {
            val viewModel = withTimer(SleepChoice.END_OF_ITEM)
            Assert.assertFalse(viewModel.shouldAutoPlayNextUp())
            viewModel.onPlaybackStateChanged(Player.STATE_ENDED)
            testScheduler.advanceUntilIdle()
            Assert.assertEquals(movie2, viewModel.offered())
            Assert.assertTrue(viewModel.state.value.nextUpHeld)
            Assert.assertFalse(viewModel.shouldAutoPlayNextUp())
            Assert.assertEquals(SleepChoice.OFF, viewModel.sleep.value.choice)
            Assert.assertEquals(0, viewModel.state.value.playlistIndex)
        }

    @Test
    fun `End of episode does not play an introduction by itself`() =
        runTest(testDispatcher) {
            val items =
                Playlist(
                    listOf(
                        PlaylistItem.Media(BaseItem(movie)),
                        PlaylistItem.Intro(BaseItem(intro)),
                        PlaylistItem.Media(BaseItem(movie2)),
                    ),
                )
            val viewModel = withTimer(SleepChoice.END_OF_ITEM, items)
            viewModel.onPlaybackStateChanged(Player.STATE_ENDED)
            testScheduler.advanceUntilIdle()
            Assert.assertEquals(movie2, viewModel.offered())
            Assert.assertEquals(0, viewModel.state.value.playlistIndex)
        }

    @Test
    fun `A video chosen by hand ends End of episode`() =
        runTest(testDispatcher) {
            val viewModel = withTimer(SleepChoice.END_OF_ITEM)
            viewModel.playNextUp()
            testScheduler.advanceUntilIdle()
            Assert.assertEquals(SleepChoice.OFF, viewModel.sleep.value.choice)
        }

    /** What the server is asked for the video: the audio & the subtitles, one pair for each change */
    private val asked = mutableListOf<Pair<Int?, Int?>>()

    private val remembered = mutableMapOf<UUID, SubtitlesBefore>()

    /**
     * Audio: 1 English, 2 Italian, 3 French. Subtitles, full & forced: 10 & 11 English, 12 & 13
     * Italian, 14 & 15 French. The second item has them all 20 numbers further
     */
    private fun languagesSource(
        shift: Int = 0,
        without: Int? = null,
    ): MediaSourceInfo {
        val audio = mediaSource.mediaStreams!!.first { it.type == MediaStreamType.AUDIO }
        val subtitle = mediaSource.mediaStreams!!.first { it.type == MediaStreamType.SUBTITLE }
        val languages = listOf("eng", "ita", "fre")
        return mediaSource.copy(
            mediaStreams =
                mediaSource.mediaStreams!!.filter { it.type == MediaStreamType.VIDEO } +
                    languages.mapIndexed { i, language -> audio.copy(index = 1 + i + shift, language = language) } +
                    languages
                        .flatMapIndexed { i, language ->
                            listOf(false, true).map { forced ->
                                subtitle.copy(
                                    index = 10 + i * 2 + (if (forced) 1 else 0) + shift,
                                    language = language,
                                    title = if (forced) "$language forced" else language,
                                    isForced = forced,
                                    isExternal = false,
                                )
                            }
                        }.filter { it.index != without },
        )
    }

    /** Plays with the English audio and [subtitles], as the app would have chosen them */
    private suspend fun TestScope.languages(
        subtitles: Int? = 10,
        without: Int? = null,
        prefs: PlaybackPreferences.Builder.() -> Unit = {},
    ): PlaybackViewModel {
        setupSubtitles()
        setupPreferences(prefs)
        mockkStatic(Toast::class)
        every { Toast.makeText(any(), any<CharSequence>(), any()) } returns mockk(relaxed = true)
        val first = languagesSource(without = without)
        val second = languagesSource(20)
        val sources = mapOf(movie.id to first, movie2.id to second, movie3.id to second)
        coEvery { mockStreamChoiceService.chooseSource(any(), any()) } answers {
            sources.getValue(firstArg<BaseItemDto>().id)
        }
        coEvery { mockMediaInfoApi.getPostedPlaybackInfo(any(), any()) } answers {
            val request = secondArg<PlaybackInfoDto>()
            asked.add(request.audioStreamIndex to request.subtitleStreamIndex)
            successResponse(
                PlaybackInfoResponse(mediaSources = listOf(sources.getValue(firstArg())), playSessionId = playSessionId),
            )
        }
        coEvery { mockStreamChoiceService.chooseAudioStream(source = any(), any(), any(), any(), any()) } answers {
            val source = firstArg<MediaSourceInfo>()
            StreamChoiceResult(source.mediaStreams!!.first { it.language == "eng" }, StreamChoiceReason.Unknown)
        }
        coEvery { mockStreamChoiceService.chooseSubtitleStream(any(), any(), any(), any(), any(), any()) } answers {
            val source = secondArg<MediaSourceInfo>()
            StreamChoiceResult(source.mediaStreams!!.firstOrNull { it.index == subtitles }, StreamChoiceReason.Unknown)
        }
        coEvery { mockStreamChoiceService.resolveSubtitleIndex(any(), any(), any(), any(), any()) } answers {
            val index = arg<Int>(3)
            if (index == TrackIndex.ONLY_FORCED) {
                val streams = firstArg<MediaSourceInfo>().mediaStreams!!
                val language = streams.first { it.index == secondArg<Int?>() }.language
                streams.first { it.isForced && it.language == language }.index
            } else {
                index
            }
        }
        coEvery { mockItemPlaybackRepository.saveAudioAndSubtitleSelection(any(), any(), any(), any()) } answers {
            val audio = thirdArg<Int>()
            val subtitle = arg<Int>(3)
            chosenSubtitles.add(subtitle)
            ItemPlayback(userId = 1, itemId = firstArg<BaseItem>().id, audioIndex = audio, subtitleIndex = subtitle)
        }
        every { mockSavedTracks.saveSubtitlesBefore(any(), any(), any()) } answers {
            remembered[secondArg<UUID>()] = thirdArg<SubtitlesBefore>()
        }
        // All the items as one series
        every { mockSavedTracks.forgetSubtitlesBefore(any(), any()) } answers {
            remembered.remove(secondArg<UUID>())
        }
        every { mockSavedTracks.subtitlesBefore(any(), any()) } answers { remembered[secondArg<UUID>()] }
        val viewModel = createViewModel(Destination.PlaybackList(playlist.id))
        testScheduler.advanceUntilIdle()
        asked.clear()
        return viewModel
    }

    private fun TestScope.audio(
        viewModel: PlaybackViewModel,
        index: Int,
    ): Int? {
        viewModel.changeAudioStream(index)
        testScheduler.advanceUntilIdle()
        return viewModel.subtitleIndex()
    }

    @Test
    fun `A change of audio asks once, with both choices saved together`() =
        runTest(testDispatcher) {
            val viewModel = languages()
            Assert.assertEquals(12, audio(viewModel, 2))
            Assert.assertEquals(listOf<Pair<Int?, Int?>>(2 to 12), asked)
            coVerify(exactly = 1) { mockItemPlaybackRepository.saveAudioAndSubtitleSelection(any(), any(), 2, 12) }
            coVerify(exactly = 0) { mockItemPlaybackRepository.saveTrackSelection(any(), any(), any(), any()) }
            // Kept for holding OK: what was in use before & the new language, not the track chosen by itself
            val saved = mutableListOf<LastSubtitle>()
            verify(exactly = 1) { mockSavedTracks.saveLastSubtitle(any(), any(), capture(saved)) }
            Assert.assertEquals(10, saved.single().track?.index)
            Assert.assertEquals("ita", saved.single().changedAudio)
            verify(exactly = 1) { Toast.makeText(any(), any<CharSequence>(), any()) }
        }

    @Test
    fun `Full subtitles come back with the language of then`() =
        runTest(testDispatcher) {
            val viewModel = languages()
            audio(viewModel, 2)
            Assert.assertEquals(10, audio(viewModel, 1))
            Assert.assertTrue(remembered.isEmpty())
        }

    @Test
    fun `Forced subtitles are saved as a track and come back`() =
        runTest(testDispatcher) {
            val viewModel = languages(subtitles = 11)
            Assert.assertEquals(13, audio(viewModel, 2))
            Assert.assertEquals(listOf(13), chosenSubtitles)
            Assert.assertEquals(11, audio(viewModel, 1))
        }

    @Test
    fun `Subtitles off stay off or show the forced ones, and come back off`() =
        runTest(testDispatcher) {
            val viewModel = languages(subtitles = null)
            Assert.assertEquals(13, audio(viewModel, 2))
            Assert.assertEquals(TrackIndex.DISABLED, audio(viewModel, 1))
        }

    @Test
    fun `With the switch on, full subtitles also if they were off`() =
        runTest(testDispatcher) {
            val viewModel = languages(subtitles = null) { fullSubtitlesAfterAudioChange = true }
            Assert.assertEquals(12, audio(viewModel, 2))
            Assert.assertEquals(TrackIndex.DISABLED, audio(viewModel, 1))
        }

    @Test
    fun `Only forced comes back as such`() =
        runTest(testDispatcher) {
            val viewModel = languages()
            viewModel.changeSubtitleStream(TrackIndex.ONLY_FORCED)
            testScheduler.advanceUntilIdle()
            audio(viewModel, 2)
            Assert.assertEquals(13, chosenSubtitles.last())
            Assert.assertEquals(11, audio(viewModel, 1))
            Assert.assertEquals(TrackIndex.ONLY_FORCED, chosenSubtitles.last())
        }

    @Test
    fun `From A to B to C the state of A counts`() =
        runTest(testDispatcher) {
            // Italian has only the forced ones
            val viewModel = languages(without = 12)
            Assert.assertEquals(13, audio(viewModel, 2))
            Assert.assertEquals(14, audio(viewModel, 3))
            Assert.assertEquals("eng", remembered.getValue(movie.id).audio)
            Assert.assertEquals(10, audio(viewModel, 1))
        }

    @Test
    fun `A choice by hand from the panel wins`() =
        runTest(testDispatcher) {
            val viewModel = languages()
            audio(viewModel, 2)
            viewModel.changeSubtitleStream(15)
            testScheduler.advanceUntilIdle()
            Assert.assertTrue(remembered.isEmpty())
            // Back to English: from the full French ones, not to what there was at the start
            Assert.assertEquals(11, audio(viewModel, 1))
        }

    @Test
    fun `A choice by hand with the button wins`() =
        runTest(testDispatcher) {
            val viewModel = languages()
            audio(viewModel, 2)
            toggle(viewModel)
            Assert.assertTrue(remembered.isEmpty())
            Assert.assertEquals(11, audio(viewModel, 1))
        }

    @Test
    fun `Held after a change of audio it follows the new language`() =
        runTest(testDispatcher) {
            val viewModel = languages(subtitles = null)
            // Italian audio: only the forced ones by itself, then the full Italian ones
            audio(viewModel, 2)
            toggle(viewModel)
            Assert.assertEquals(12, viewModel.subtitleIndex())
            // Off again, back to the forced ones which were there
            toggle(viewModel)
            Assert.assertEquals(13, viewModel.subtitleIndex())
        }

    @Test
    fun `Held without subtitles in the video it only says so`() =
        runTest(testDispatcher) {
            setupSubtitles()
            coEvery { mockMediaInfoApi.getPostedPlaybackInfo(any(), any()) } answers {
                successResponse(
                    PlaybackInfoResponse(mediaSources = listOf(subtitleSource()), playSessionId = playSessionId),
                )
            }
            coEvery { mockStreamChoiceService.chooseSource(any(), any()) } returns subtitleSource()
            coEvery { mockStreamChoiceService.chooseSubtitleStream(any(), any(), any(), any(), any(), any()) } returns null
            val viewModel = createViewModel(Destination.PlaybackList(playlist.id))
            var asked = false
            toggle(viewModel) { asked = true }
            Assert.assertFalse(asked)
            Assert.assertTrue(chosenSubtitles.isEmpty())
        }

    @Test
    fun `Do not change is as before`() =
        runTest(testDispatcher) {
            val viewModel = languages { subtitlesAfterAudioChange = AudioChangeSubtitles.UNCHANGED }
            Assert.assertEquals(10, audio(viewModel, 2))
            Assert.assertEquals(listOf<Pair<Int?, Int?>>(2 to 10), asked)
            coVerify(exactly = 1) {
                mockItemPlaybackRepository.saveTrackSelection(any(), any(), 2, MediaStreamType.AUDIO)
            }
            coVerify(exactly = 0) { mockItemPlaybackRepository.saveAudioAndSubtitleSelection(any(), any(), any(), any()) }
            verify(exactly = 0) { Toast.makeText(any(), any<CharSequence>(), any()) }
        }

    @Test
    fun `Nothing happens at the start`() =
        runTest(testDispatcher) {
            languages()
            coVerify(exactly = 0) { mockItemPlaybackRepository.saveAudioAndSubtitleSelection(any(), any(), any(), any()) }
            Assert.assertTrue(remembered.isEmpty())
        }

    @Test
    fun `A second change of audio during the first is ignored`() =
        runTest(testDispatcher) {
            val viewModel = languages()
            viewModel.changeAudioStream(2)
            viewModel.changeAudioStream(3)
            testScheduler.advanceUntilIdle()
            Assert.assertEquals(listOf<Pair<Int?, Int?>>(2 to 12), asked)
        }

    /** The next item, with the Italian audio as the series now asks, & the forced subtitles */
    private fun TestScope.nextInItalian(viewModel: PlaybackViewModel) {
        coEvery { mockStreamChoiceService.chooseAudioStream(source = any(), any(), any(), any(), any()) } answers {
            val source = firstArg<MediaSourceInfo>()
            StreamChoiceResult(source.mediaStreams!!.first { it.language == "ita" }, StreamChoiceReason.Unknown)
        }
        coEvery { mockStreamChoiceService.chooseSubtitleStream(any(), any(), any(), any(), any(), any()) } answers {
            val source = secondArg<MediaSourceInfo>()
            StreamChoiceResult(source.mediaStreams!!.first { it.index == 33 }, StreamChoiceReason.Unknown)
        }
        // The key of a series is one for its episodes, here the items are movies
        remembered[movie2.id] = remembered.getValue(movie.id)
        viewModel.playNextUp()
        testScheduler.advanceUntilIdle()
        Assert.assertEquals(33, viewModel.subtitleIndex())
    }

    @Test
    fun `The next episode goes on from where the series started`() =
        runTest(testDispatcher) {
            val viewModel = languages()
            audio(viewModel, 2)
            nextInItalian(viewModel)
            // French: the full ones of the start count, not the forced ones now shown
            Assert.assertEquals(34, audio(viewModel, 23))
            Assert.assertEquals("eng", remembered.getValue(movie2.id).audio)
        }

    @Test
    fun `The next episode goes back with its own numbers`() =
        runTest(testDispatcher) {
            val viewModel = languages()
            audio(viewModel, 2)
            nextInItalian(viewModel)
            Assert.assertEquals(30, audio(viewModel, 21))
            Assert.assertNull(remembered[movie2.id])
        }

    private var parameters: TrackSelectionParameters = TrackSelectionParameters.Builder().build()
    private val rewoundTo = mockk<TrackSelectionParameters>()
    private val textAsked = mutableListOf<Int>()
    private var textWait = 0L
    private var textFails = false

    private fun PlaybackViewModel.shownText() = state.value.subtitleCues.map { it.text.toString() }

    /** Subtitles off, the setting on, at one minute of a directly played file */
    private suspend fun TestScope.rewindable(
        subtitles: Int? = null,
        direct: Boolean = true,
        external: Boolean = false,
        on: Boolean = true,
        text: Boolean = true,
        other: Boolean = false,
        forced: Boolean = false,
        mpv: Boolean = false,
    ): PlaybackViewModel {
        setupSubtitles()
        setupPreferences {
            subtitlesOnRewind = on
            if (mpv) playerBackend = PlayerBackend.MPV
        }
        val track =
            mediaSource.mediaStreams!!.first { it.type == MediaStreamType.SUBTITLE }.copy(
                index = 3,
                language = "ita",
                isExternal = external,
                deliveryMethod = if (external) SubtitleDeliveryMethod.EXTERNAL else SubtitleDeliveryMethod.EMBED,
                isTextSubtitleStream = text,
                isForced = false,
                title = "ita",
            )
        // A second track in the same language: text, when the first one is made of pictures
        val second = track.copy(index = 4, isTextSubtitleStream = true, isExternal = false)
        val signs = track.copy(index = 5, isForced = true, isExternal = false, deliveryMethod = SubtitleDeliveryMethod.EMBED)
        val tracks = listOfNotNull(track, second.takeIf { other }, signs.takeIf { forced })
        val source =
            mediaSource.copy(
                supportsDirectPlay = direct,
                transcodingUrl = "/transcoded",
                mediaStreams = mediaSource.mediaStreams!!.filter { it.type != MediaStreamType.SUBTITLE } + tracks,
            )
        coEvery { mockStreamChoiceService.chooseSource(any(), any()) } returns source
        coEvery { mockMediaInfoApi.getPostedPlaybackInfo(any(), any()) } answers {
            asked.add(null to null)
            successResponse(PlaybackInfoResponse(mediaSources = listOf(source), playSessionId = playSessionId))
        }
        coEvery { mockStreamChoiceService.chooseAudioStream(source = any(), any(), any(), any(), any()) } returns
            StreamChoiceResult(source.mediaStreams!!.first { it.type == MediaStreamType.AUDIO }, StreamChoiceReason.Unknown)
        coEvery { mockStreamChoiceService.chooseSubtitleStream(any(), any(), any(), any(), any(), any()) } answers {
            StreamChoiceResult(
                when {
                    forced -> signs
                    subtitles != null -> track
                    else -> null
                },
                StreamChoiceReason.Unknown,
            )
        }
        every { mockApi.createUrl(any(), any(), any(), any()) } answers { "http://localhost" + firstArg<String>() }
        every { mockPlayer.trackSelectionParameters } answers { parameters }
        every { mockPlayer.trackSelectionParameters = any() } answers { parameters = firstArg() }
        mockkObject(TrackSelectionUtils)
        every { TrackSelectionUtils.createTrackSelections(any(), any(), any(), any(), any()) } returns
            TrackSelectionResult(rewoundTo, TrackSelected.SELECTED, TrackSelected.SELECTED)
        val viewModel = createViewModel(Destination.PlaybackList(playlist.id))
        testScheduler.advanceUntilIdle()
        coEvery { mockSubtitleApi.getSubtitle(any(), any(), any(), any(), any(), any(), any(), any()) } coAnswers {
            textAsked.add(arg(2))
            delay(textWait)
            if (textFails) error("no text")
            successResponse("WEBVTT\n\n00:00:49.000 --> 00:00:55.000\nCiao\n")
        }
        if (subtitles == null) {
            // The first choice of the app was none, the one to turn on is this one
            coEvery { mockStreamChoiceService.chooseSubtitleStream(any(), any(), any(), any(), any(), any()) } returns
                StreamChoiceResult(track, StreamChoiceReason.Unknown)
        }
        asked.clear()
        every { mockPlayer.currentPosition } returns 50_000L
        return viewModel
    }

    private fun TestScope.seek(
        viewModel: PlaybackViewModel,
        from: Long,
        to: Long,
    ) {
        fun at(ms: Long) = Player.PositionInfo(null, 0, null, null, 0, ms, ms, -1, -1)
        viewModel.onPositionDiscontinuity(at(from), at(to), Player.DISCONTINUITY_REASON_SEEK)
        testScheduler.advanceTimeBy(10.milliseconds)
        testScheduler.runCurrent()
    }

    private fun TestScope.reach(ms: Long) {
        every { mockPlayer.currentPosition } returns ms
        testScheduler.advanceTimeBy(300.milliseconds)
        testScheduler.runCurrent()
    }

    @Test
    fun `A rewind shows the subtitles until the point left, saving nothing`() =
        runTest(testDispatcher) {
            val viewModel = rewindable()
            val before = parameters
            seek(viewModel, 60_000, 50_000)
            Assert.assertEquals(rewoundTo, parameters)
            Assert.assertTrue(viewModel.state.value.rewindSubtitles)
            Assert.assertEquals(TrackIndex.DISABLED, viewModel.subtitleIndex())
            reach(59_000)
            Assert.assertTrue(viewModel.state.value.rewindSubtitles)
            reach(60_000)
            Assert.assertFalse(viewModel.state.value.rewindSubtitles)
            Assert.assertEquals(before, parameters)
            Assert.assertEquals(emptyList<Pair<Int?, Int?>>(), asked)
            coVerify(exactly = 0) { mockItemPlaybackRepository.saveTrackSelection(any(), any(), any(), any()) }
            verify(exactly = 0) { mockSavedTracks.saveLastSubtitle(any(), any(), any()) }
            unmockkObject(TrackSelectionUtils)
        }

    @Test
    fun `A skip too long shows nothing, and one which becomes so turns them off`() =
        runTest(testDispatcher) {
            val viewModel = rewindable()
            var now = 0L
            viewModel.rewindClock = { now }
            val before = parameters
            seek(viewModel, 200_000, 100_000)
            Assert.assertFalse(viewModel.state.value.rewindSubtitles)
            now += 1_000
            seek(viewModel, 100_000, 90_000)
            Assert.assertFalse(viewModel.state.value.rewindSubtitles)
            now += 10_000
            every { mockPlayer.currentPosition } returns 50_000L
            seek(viewModel, 90_000, 60_000)
            Assert.assertTrue(viewModel.state.value.rewindSubtitles)
            now += 10_000
            seek(viewModel, 60_000, 20_000)
            Assert.assertFalse(viewModel.state.value.rewindSubtitles)
            Assert.assertEquals(before, parameters)
            unmockkObject(TrackSelectionUtils)
        }

    @Test
    fun `No subtitles for a rewind when they cannot or need not be`() =
        runTest(testDispatcher) {
            listOf<suspend () -> PlaybackViewModel>(
                { rewindable(on = false) },
                { rewindable(subtitles = 3) },
                { rewindable(direct = false, text = false) },
                { rewindable(external = true, text = false) },
            ).forEach { playing ->
                val viewModel = playing()
                val before = parameters
                seek(viewModel, 60_000, 50_000)
                Assert.assertFalse(viewModel.state.value.rewindSubtitles)
                Assert.assertEquals(before, parameters)
                unmockkObject(TrackSelectionUtils)
            }
        }

    /** The page's player moved by a real [GroupSync], its jumps told as ExoPlayer tells them */
    private fun TestScope.grouped(viewModel: PlaybackViewModel): GroupSync {
        var position = 60_000L
        every { mockPlayer.currentPosition } answers { position }
        every { mockPlayer.seekTo(any<Long>()) } answers {
            val from = position
            position = firstArg()
            seek(viewModel, from, position)
        }
        val entry = UUID.randomUUID()
        val host =
            object : GroupHost {
                override val groupPlayer = mockPlayer
                override val loadedItemId = movie.id
                override val canChangeSpeed = true

                override fun openGroupItem(queue: GroupQueue) = true

                override fun onGroupQueue(queue: GroupQueue) {}
            }
        val sync = GroupSync(mockk(relaxed = true), ServerClock(), backgroundScope)
        sync.host = host
        sync.onQueue(GroupQueue(listOf(movie.id), listOf(entry), 0, 600_000_000), true)
        testScheduler.advanceTimeBy(1.seconds)
        testScheduler.runCurrent()
        PlayerCommands.group =
            object : GroupControls {
                override fun controls(player: Player) = player === mockPlayer

                override fun play() = sync.play()

                override fun pause() = sync.pause()

                override fun seekTo(positionMs: Long) = sync.seek(positionMs)

                override fun hold() = sync.hold()

                override fun release() = sync.release()
            }
        groupEntry = entry
        return sync
    }

    private var groupEntry: UUID? = null

    @Test
    fun `In a group a rewind of somebody else shows no subtitles, one of mine does`() =
        runTest(testDispatcher) {
            val viewModel = rewindable()
            val sync = grouped(viewModel)
            try {
                sync.onCommand(GroupCommand(SendCommandType.SEEK, groupEntry!!, 50_000, Instant.now()))
                testScheduler.advanceTimeBy(100.milliseconds)
                testScheduler.runCurrent()
                Assert.assertEquals(50_000L, mockPlayer.currentPosition)
                Assert.assertFalse(viewModel.state.value.rewindSubtitles)

                mockPlayer.jumpTo(40_000)
                testScheduler.advanceTimeBy(100.milliseconds)
                testScheduler.runCurrent()
                Assert.assertTrue(viewModel.state.value.rewindSubtitles)
                // Back at the point left, where they end
                reach(60_000)
                Assert.assertFalse(viewModel.state.value.rewindSubtitles)
            } finally {
                PlayerCommands.group = null
                sync.reset()
                unmockkObject(TrackSelectionUtils)
            }
        }

    /** A film with a main version & a longer one, which is the saved choice; opened in or out of a group */
    private suspend fun TestScope.twoVersions(group: Boolean): Pair<PlaybackViewModel, MediaSourceInfo> {
        val main = mediaSource.copy(id = movie.id.toString().replace("-", ""), runTimeTicks = 60_000_000_000)
        val extendedId = UUID.randomUUID()
        val extended = mediaSource.copy(id = extendedId.toString().replace("-", ""), runTimeTicks = 70_000_000_000)
        val film = movie.copy(mediaSources = listOf(extended, main))
        setupForPlaylist(Playlist(listOf(PlaylistItem.Media(BaseItem(film)))))
        coEvery { mockItemPlaybackDao.getItem(user, film.id) } returns
            ItemPlayback(userId = user.rowId, itemId = film.id, sourceId = extendedId, audioIndex = 7)
        coEvery { mockStreamChoiceService.chooseSource(any(), any()) } returns extended
        coEvery { mockStreamChoiceService.chooseAudioStream(source = any(), any(), any(), any(), any()) } returns
            StreamChoiceResult(main.mediaStreams!!.first { it.type == MediaStreamType.AUDIO }, StreamChoiceReason.Unknown)
        coEvery { mockStreamChoiceService.chooseSubtitleStream(any(), any(), any(), any(), any(), any()) } returns null
        coEvery { mockMediaInfoApi.getPostedPlaybackInfo(any(), any()) } returns
            successResponse(PlaybackInfoResponse(mediaSources = listOf(main), playSessionId = playSessionId))
        every {
            mockVideosApi.getVideoStreamUrl(
                itemId = any(),
                mediaSourceId = any(),
                static = true,
                tag = any(),
                playSessionId = playSessionId,
            )
        } returns videoStreamUrl
        if (group) {
            val sync = mockk<GroupSync>(relaxed = true)
            every { sync.queue } returns GroupQueue(listOf(film.id), listOf(UUID.randomUUID()), 0, 0)
            every { mockTogether.sync } returns sync
            every { mockTogether.state } returns
                MutableStateFlow(TogetherState(group = TogetherGroup(UUID.randomUUID(), "Invented night", listOf("Anna"))))
            every { mockTogether.attach(any()) } answers { every { sync.host } returns firstArg() }
        }
        val viewModel = createViewModel(Destination.Playback(film.id, 0))
        testScheduler.advanceUntilIdle()
        return viewModel to if (group) main else extended
    }

    @Test
    fun `In a group a longer saved version gives way to the main one, saving nothing`() =
        runTest(testDispatcher) {
            mockkStatic(Toast::class)
            every { Toast.makeText(any(), any<String>(), any()) } returns mockk(relaxed = true)
            val (viewModel, opened) = twoVersions(group = true)
            Assert.assertEquals(opened.id, viewModel.state.value.currentMediaInfo.sourceId)
            // Not the saved track numbers of the other version
            coVerify { mockStreamChoiceService.chooseAudioStream(source = opened, any(), null, any(), any()) }
            viewModel.saveTrackSelection(2, MediaStreamType.AUDIO)
            coVerify(exactly = 0) { mockItemPlaybackRepository.saveTrackSelection(any(), any(), any(), any()) }
            verify { Toast.makeText(any(), any<String>(), any()) }
            unmockkStatic(Toast::class)
        }

    @Test
    fun `Out of a group the saved version plays`() =
        runTest(testDispatcher) {
            val (viewModel, opened) = twoVersions(group = false)
            Assert.assertEquals(opened.id, viewModel.state.value.currentMediaInfo.sourceId)
        }

    @Test
    fun `Out of a group there is nothing to hold`() {
        Assert.assertFalse(mockPlayer.groupHold())
        Assert.assertFalse(mockPlayer.groupRelease())
    }

    @Test
    fun `The step back on resuming is not a rewind`() =
        runTest(testDispatcher) {
            val viewModel = rewindable()
            ResumeStep.run { seek(viewModel, 60_000, 50_000) }
            Assert.assertFalse(viewModel.state.value.rewindSubtitles)
            unmockkObject(TrackSelectionUtils)
        }

    @Test
    fun `Another title or the button end them`() =
        runTest(testDispatcher) {
            val viewModel = rewindable()
            seek(viewModel, 60_000, 50_000)
            viewModel.playNextUp()
            testScheduler.advanceTimeBy(100.milliseconds)
            testScheduler.runCurrent()
            Assert.assertFalse(viewModel.state.value.rewindSubtitles)
        }

    @Test
    fun `The button during a rewind turns them on for good`() =
        runTest(testDispatcher) {
            val viewModel = rewindable()
            seek(viewModel, 60_000, 50_000)
            // For the app they are off, so the button turns them on for good
            viewModel.toggleSubtitles { }
            testScheduler.advanceTimeBy(100.milliseconds)
            testScheduler.runCurrent()
            Assert.assertFalse(viewModel.state.value.rewindSubtitles)
            Assert.assertEquals(3, viewModel.subtitleIndex())
        }

    @Test
    fun `With MPV the app's own seeks turn a track on and off again`() =
        runTest(testDispatcher) {
            val viewModel = rewindable(mpv = true)
            SeekCommands.made(mockPlayer, 60_000, 50_000)
            testScheduler.advanceTimeBy(10.milliseconds)
            testScheduler.runCurrent()
            Assert.assertTrue(viewModel.state.value.rewindSubtitles)
            Assert.assertEquals(rewoundTo, parameters)
            reach(60_000)
            Assert.assertFalse(viewModel.state.value.rewindSubtitles)
            // Chosen again: MPV does not say what it had
            verify { TrackSelectionUtils.createTrackSelections(any(), any(), null, TrackIndex.DISABLED, any()) }
            unmockkObject(TrackSelectionUtils)
        }

    @Test
    fun `With ExoPlayer a seek of the app is not counted a second time`() =
        runTest(testDispatcher) {
            val viewModel = rewindable()
            SeekCommands.made(mockPlayer, 60_000, 50_000)
            testScheduler.advanceTimeBy(10.milliseconds)
            testScheduler.runCurrent()
            Assert.assertFalse(viewModel.state.value.rewindSubtitles)
            unmockkObject(TrackSelectionUtils)
        }

    @Test
    fun `A file beside the video or a converted one has its text read and drawn`() =
        runTest(testDispatcher) {
            listOf<suspend () -> PlaybackViewModel>(
                { rewindable(external = true) },
                { rewindable(direct = false) },
                { rewindable(direct = false, mpv = false, external = true) },
            ).forEach { playing ->
                textAsked.clear()
                val viewModel = playing()
                val before = parameters
                seek(viewModel, 60_000, 50_000)
                reach(50_000)
                Assert.assertEquals(listOf("Ciao"), viewModel.shownText())
                Assert.assertTrue(viewModel.state.value.rewindSubtitles)
                reach(56_000)
                Assert.assertEquals(emptyList<String>(), viewModel.shownText())
                reach(60_000)
                Assert.assertFalse(viewModel.state.value.rewindSubtitles)
                Assert.assertEquals(before, parameters)
                Assert.assertEquals(listOf(3), textAsked)
                Assert.assertEquals(emptyList<Pair<Int?, Int?>>(), asked)
                unmockkObject(TrackSelectionUtils)
            }
        }

    @Test
    fun `Pictures in a converted video give way to text of the same language`() =
        runTest(testDispatcher) {
            val viewModel = rewindable(direct = false, text = false, other = true)
            seek(viewModel, 60_000, 50_000)
            reach(50_000)
            Assert.assertEquals(listOf("Ciao"), viewModel.shownText())
            Assert.assertEquals(listOf(4), textAsked)
            reach(60_000)
            unmockkObject(TrackSelectionUtils)
        }

    @Test
    fun `A text which comes late is kept for the next rewind`() =
        runTest(testDispatcher) {
            textWait = 5_000
            val viewModel = rewindable(external = true)
            seek(viewModel, 60_000, 50_000)
            // Another step back while waiting asks nothing more
            seek(viewModel, 52_000, 42_000)
            reach(60_000)
            testScheduler.advanceTimeBy(6_000.milliseconds)
            testScheduler.runCurrent()
            Assert.assertFalse(viewModel.state.value.rewindSubtitles)
            Assert.assertEquals(emptyList<String>(), viewModel.shownText())
            every { mockPlayer.currentPosition } returns 50_000L
            seek(viewModel, 60_000, 50_000)
            reach(50_000)
            Assert.assertEquals(listOf("Ciao"), viewModel.shownText())
            Assert.assertEquals(listOf(3), textAsked)
            reach(60_000)
            unmockkObject(TrackSelectionUtils)
        }

    @Test
    fun `A text which cannot be read is not asked again`() =
        runTest(testDispatcher) {
            textFails = true
            val viewModel = rewindable(external = true)
            repeat(3) {
                seek(viewModel, 60_000, 50_000)
                reach(50_000)
                Assert.assertFalse(viewModel.state.value.rewindSubtitles)
            }
            Assert.assertEquals(listOf(3), textAsked)
            unmockkObject(TrackSelectionUtils)
        }

    @Test
    fun `Another title stops the text being read`() =
        runTest(testDispatcher) {
            textWait = 5_000
            val viewModel = rewindable(external = true)
            seek(viewModel, 60_000, 50_000)
            viewModel.playNextUp()
            testScheduler.advanceTimeBy(10_000.milliseconds)
            testScheduler.runCurrent()
            Assert.assertFalse(viewModel.state.value.rewindSubtitles)
            Assert.assertEquals(emptyList<String>(), viewModel.shownText())
            unmockkObject(TrackSelectionUtils)
        }

    @Test
    fun `Forced subtitles leave their place and come back`() =
        runTest(testDispatcher) {
            listOf(false, true).forEach { external ->
                val viewModel = rewindable(forced = true, external = external)
                val before = parameters
                seek(viewModel, 60_000, 50_000)
                reach(50_000)
                Assert.assertTrue(viewModel.state.value.rewindSubtitles)
                // Either the full track in their place, or turned off under the text of the server
                Assert.assertEquals(rewoundTo, parameters)
                reach(60_000)
                Assert.assertEquals(before, parameters)
                Assert.assertEquals(5, viewModel.subtitleIndex())
                unmockkObject(TrackSelectionUtils)
            }
        }

    @Test
    fun `Leaving the player lets go of the seek listener, without refresh rate switching too`() =
        runTest(testDispatcher) {
            val viewModel = rewindable()
            Assert.assertNotNull(SeekCommands.listener)
            ViewModelStore().apply { put("player", viewModel) }.clear()
            testScheduler.advanceUntilIdle()
            Assert.assertNull(SeekCommands.listener)
            unmockkObject(TrackSelectionUtils)
        }
}
