package com.github.damontecres.wholphin.ui.playback

import android.graphics.Bitmap
import android.os.Looper
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.SimpleBasePlayer
import androidx.media3.common.util.UnstableApi
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.data.model.Chapter
import com.github.damontecres.wholphin.data.model.Playlist
import com.github.damontecres.wholphin.data.model.PlaylistItem
import com.github.damontecres.wholphin.data.model.TrackIndex
import com.github.damontecres.wholphin.preferences.AppPreferences
import com.github.damontecres.wholphin.preferences.PlayerBackend
import com.github.damontecres.wholphin.preferences.UserPreferences
import com.github.damontecres.wholphin.preferences.updatePlaybackPreferences
import com.github.damontecres.wholphin.services.ImageUrlService
import com.github.damontecres.wholphin.test.movie
import com.github.damontecres.wholphin.ui.LocalImageUrlService
import com.github.damontecres.wholphin.ui.playback.personal.PanelData
import com.github.damontecres.wholphin.ui.playback.personal.PlayerPanelContent
import com.github.damontecres.wholphin.ui.playback.personal.SleepTimerState
import com.github.damontecres.wholphin.ui.playback.personal.SubtitleSearchPanel
import com.github.damontecres.wholphin.ui.redesign.NewLook
import com.github.damontecres.wholphin.ui.theme.WholphinTheme
import com.github.damontecres.wholphin.ui.util.Clock
import com.github.damontecres.wholphin.ui.util.LocalClock
import com.github.damontecres.wholphin.ui.util.LocalSpoilers
import com.github.damontecres.wholphin.ui.util.Spoilers
import com.github.damontecres.wholphin.util.LoadingState
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.MutableStateFlow
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.PlayMethod
import org.jellyfin.sdk.model.api.RemoteSubtitleInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

private const val PANEL_DURATION_MS = 3_600_000L
private const val PANEL_START_MS = 600_000L

/**
 * The contextual panels, driven with remote control keys, see personal/docs/PLAYBACK_UI.md
 */
@OptIn(ExperimentalTestApi::class, UnstableApi::class)
@Config(sdk = [34], qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@RunWith(RobolectricTestRunner::class)
class PlayerPanelsTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private class FakePlayer : SimpleBasePlayer(Looper.getMainLooper()) {
        var playing = true
        var position = PANEL_START_MS
        var seeks = 0
        var parameters = androidx.media3.common.PlaybackParameters.DEFAULT

        override fun getState(): State =
            State
                .Builder()
                .setAvailableCommands(
                    Player.Commands
                        .Builder()
                        .addAllCommands()
                        .build(),
                ).setPlaylist(
                    listOf(
                        MediaItemData
                            .Builder("item")
                            .setMediaItem(MediaItem.EMPTY)
                            .setDurationUs(PANEL_DURATION_MS * 1000)
                            .setIsSeekable(true)
                            .build(),
                    ),
                ).setPlaybackState(Player.STATE_READY)
                .setPlayWhenReady(playing, Player.PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST)
                .setContentPositionMs(position)
                .setPlaybackParameters(parameters)
                .build()

        override fun handleSetVideoOutput(videoOutput: Any): ListenableFuture<*> = Futures.immediateVoidFuture()

        override fun handleClearVideoOutput(videoOutput: Any?): ListenableFuture<*> = Futures.immediateVoidFuture()

        override fun handleSetPlayWhenReady(playWhenReady: Boolean): ListenableFuture<*> {
            playing = playWhenReady
            return Futures.immediateVoidFuture()
        }

        override fun handleSetPlaybackParameters(playbackParameters: androidx.media3.common.PlaybackParameters): ListenableFuture<*> {
            parameters = playbackParameters
            return Futures.immediateVoidFuture()
        }

        override fun handleSeek(
            mediaItemIndex: Int,
            positionMs: Long,
            seekCommand: Int,
        ): ListenableFuture<*> {
            position = if (positionMs == C.TIME_UNSET) 0L else positionMs
            seeks++
            return Futures.immediateVoidFuture()
        }
    }

    private val player = FakePlayer()
    private val current = BaseItem(movie(name = "Current movie"))
    private val next = BaseItem(movie(name = "Following movie"))
    private val state =
        MutableStateFlow(
            PlaybackState(
                loading = LoadingState.Success,
                playlist = Playlist(listOf(PlaylistItem.Media(current), PlaylistItem.Media(next))),
            ),
        )
    private val controls = ControllerViewState(60_000L, true)
    private val viewModel =
        mockk<PlaybackViewModel>(relaxed = true).also { vm ->
            every { vm.state } returns state
            every { vm.subtitleSearchState } returns MutableStateFlow(SubtitleSearchState())
            every { vm.currentUserDto } returns MutableStateFlow(null)
            every { vm.sleep } returns MutableStateFlow(SleepTimerState())
            every { vm.controllerViewState } returns controls
            every { vm.shouldAutoPlayNextUp() } returns false
            every { vm.getTrickplayUrl(any(), any(), any()) } returns null
            coEvery { vm.cancelUpNextEpisode() } coAnswers { state.value = state.value.copy(nextUp = null) }
        }

    private val imageUrlService = mockk<ImageUrlService>(relaxed = true)

    private fun setPage() {
        val preferences =
            UserPreferences(
                AppPreferences.getDefaultInstance().updatePlaybackPreferences {
                    skipForwardMs = 30_000L
                    skipBackMs = 10_000L
                    controllerTimeoutMs = 60_000L
                },
                null,
            )
        composeTestRule.setContent {
            WholphinTheme {
                // The look the app always gives to the player
                CompositionLocalProvider(
                    LocalImageUrlService provides imageUrlService,
                    LocalSpoilers provides spoilers,
                    LocalClock provides Clock(),
                ) {
                    NewLook {
                        PlaybackPageContent(
                            playerInstance = PlayerInstance(player, PlayerBackend.EXO_PLAYER, null),
                            preferences = preferences,
                            destination = mockk(relaxed = true),
                            viewModel = viewModel,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }
        }
        settle()
    }

    private fun settle() {
        composeTestRule.waitForIdle()
        composeTestRule.mainClock.advanceTimeBy(1_000L)
        composeTestRule.waitForIdle()
    }

    private fun press(key: Key) {
        composeTestRule.onRoot().performKeyInput { pressKey(key) }
        composeTestRule.waitForIdle()
    }

    /** Holds [key] long enough for the key repeat to start */
    private fun hold(
        key: Key,
        millis: Long = 700L,
    ) {
        composeTestRule.onRoot().performKeyInput {
            keyDown(key)
            advanceEventTime(millis)
            keyUp(key)
        }
        composeTestRule.waitForIdle()
    }

    /** The fake player keeps advancing while playing */
    private fun assertPosition(expectedMs: Long) =
        assertTrue("position ${player.currentPosition} != $expectedMs", player.currentPosition in expectedMs..expectedMs + 2_000L)

    private fun exists(tag: String) = composeTestRule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()

    private fun showControls() {
        press(Key.DirectionUp)
        settle()
        assertTrue(controls.controlsVisible)
    }

    private fun setNextUp() {
        state.value = state.value.copy(nextUp = next)
        settle()
    }

    private val episodes =
        (1..7).map {
            BaseItem(
                movie(name = "Episode $it").copy(
                    type = BaseItemKind.EPISODE,
                    seriesName = "Series",
                    seasonName = if (it < 5) "Season 1" else "Season 2",
                    parentIndexNumber = if (it < 5) 1 else 2,
                    indexNumber = it,
                    overview = "Plot of $it",
                ),
            )
        }
    private var spoilers = Spoilers()

    private fun setContent(playDownload: Boolean = true) {
        state.value =
            state.value.copy(
                playlist = Playlist(episodes.map { PlaylistItem.Media(it) }),
                playlistIndex = 2,
                currentPlayback =
                    CurrentPlayback(
                        item = episodes[2],
                        tracks = listOf(),
                        backend = PlayerBackend.EXO_PLAYER,
                        playMethod = PlayMethod.DIRECT_PLAY,
                        playSessionId = null,
                        liveStreamId = null,
                        mediaSourceInfo = mockk(relaxed = true),
                        audioDecoder = "decoder",
                        audioIndex = 2,
                        subtitleIndex = TrackIndex.DISABLED,
                    ),
                currentMediaInfo =
                    CurrentMediaInfo.EMPTY.copy(
                        audioStreams =
                            listOf(
                                SimpleMediaStream(1, null, "English Stereo"),
                                SimpleMediaStream(2, null, "Italian Dolby Atmos"),
                            ),
                        subtitleStreams = listOf(SimpleMediaStream(3, null, "Italian SRT")),
                        chapters =
                            (0..3).map {
                                Chapter(episodes[2].id, "Part $it", (it * 500).seconds, null, it)
                            },
                    ),
            )
        setPage()
    }

    /** Open a panel from its key with the D-pad */
    private fun open(tag: String) {
        showControls()
        press(Key.DirectionDown)
        val order =
            listOf(
                "overlay_audio",
                "overlay_subtitles",
                "overlay_subtitles_toggle",
                "overlay_chapters",
                "overlay_queue",
                "overlay_settings",
            )
                // The key which turns the subtitles on & off is there only with some to turn on
                .filter { exists(it) }
        composeTestRule.onNodeWithTag(order.first()).assertIsFocused()
        repeat(order.indexOf(tag)) { press(Key.DirectionRight) }
        composeTestRule.onNodeWithTag(tag).assertIsFocused()
        press(Key.DirectionCenter)
        settle()
        assertTrue(exists("player_panel"))
    }

    private fun focused(tag: String) = composeTestRule.onNodeWithTag(tag).assertIsFocused()

    private fun back() {
        press(Key.Back)
        settle()
    }

    @Test
    fun audioPanelFocusesTheActiveTrackAndKeepsPlaying() {
        setContent()
        open("overlay_audio")
        focused("track_2")
        press(Key.DirectionUp)
        focused("track_1")
        composeTestRule.onNodeWithTag("track_2").assertIsSelected()
        // The D-pad cannot leave the panel
        press(Key.DirectionUp)
        press(Key.DirectionLeft)
        press(Key.DirectionRight)
        focused("track_1")
        assertTrue(player.playing)
        composeTestRule.mainClock.advanceTimeBy(300_000L)
        composeTestRule.waitForIdle()
        assertTrue("controls stay while a panel is open", controls.controlsVisible)

        back()
        assertFalse(exists("player_panel"))
        focused("overlay_audio")
        verify(exactly = 0) { viewModel.changeAudioStream(any()) }

        press(Key.DirectionCenter)
        settle()
        press(Key.DirectionUp)
        press(Key.DirectionCenter)
        settle()
        verify(exactly = 1) { viewModel.changeAudioStream(1) }
        assertFalse(exists("player_panel"))
    }

    @Test
    fun subtitlePanelKeepsEveryOption() {
        setContent()
        open("overlay_subtitles")
        focused("subtitle_none")
        // Wraps around, like the previous dialog
        press(Key.DirectionUp)
        settle()
        focused("subtitle_search")
        composeTestRule.onNodeWithText("Italian SRT").assertExists()
        press(Key.DirectionDown)
        settle()
        focused("subtitle_none")
        press(Key.DirectionDown)
        press(Key.DirectionCenter)
        settle()
        verify { viewModel.changeSubtitleStream(TrackIndex.ONLY_FORCED) }
    }

    @Test
    fun chaptersSeekOnlyWhenConfirmed() {
        setContent()
        open("overlay_chapters")
        focused("chapter_1")
        press(Key.DirectionDown)
        focused("chapter_2")
        assertEquals(0, player.seeks)
        press(Key.DirectionCenter)
        settle()
        assertEquals(1, player.seeks)
        assertFalse(controls.controlsVisible)
        assertFalse(exists("player_panel"))
    }

    @Test
    fun queueShowsEveryItemAndPlaysOnlyWhenConfirmed() {
        setContent()
        open("overlay_queue")
        focused("queue_2")
        composeTestRule.onNodeWithTag("queue_2").assertIsSelected()
        press(Key.DirectionUp)
        focused("queue_1")
        repeat(5) { press(Key.DirectionDown) }
        focused("queue_6")
        composeTestRule.onNodeWithText("Series · Season 2").assertExists()
        verify(exactly = 0) { viewModel.playItemInPlaylist(any()) }
        press(Key.DirectionCenter)
        settle()
        verify(exactly = 1) { viewModel.playItemInPlaylist(episodes[6]) }
    }

    @Test
    fun settingsKeepEveryEntryAndSubMenu() {
        setContent()
        open("overlay_settings")
        focused("setting_speed")
        listOf("setting_scale", "setting_bitrate", "setting_debug").forEach {
            assertTrue(it, exists(it))
        }
        // Only for MPV
        assertFalse(exists("setting_delay"))

        press(Key.DirectionCenter)
        settle()
        composeTestRule.onNodeWithText("1×").assertIsSelected().assertIsFocused()
        repeat(3) { press(Key.DirectionUp) }
        composeTestRule.onNodeWithText("0.25×").assertIsFocused()
        repeat(7) { press(Key.DirectionDown) }
        composeTestRule.onNodeWithText("2×").assertIsFocused()
        assertEquals(1.0f, player.playbackParameters.speed)
        back()
        focused("setting_speed")
        press(Key.DirectionDown)
        press(Key.DirectionCenter)
        settle()
        composeTestRule.onNodeWithText("Fit").assertExists()
        back()
        press(Key.DirectionDown)
        press(Key.DirectionDown)
        focused("setting_bitrate")
        back()
        assertFalse(exists("player_panel"))
        focused("overlay_settings")
        back()
        assertFalse(controls.controlsVisible)
        verify(exactly = 0) { viewModel.navigationManager.goBack() }
    }

    @Test
    fun everySettingStillAppliesItsValue() {
        setContent()
        open("overlay_settings")
        // Playback speed: applied to the player, then back to the settings
        press(Key.DirectionCenter)
        settle()
        press(Key.DirectionDown)
        press(Key.DirectionCenter)
        settle()
        assertEquals(1.25f, player.playbackParameters.speed)
        focused("setting_speed")
        composeTestRule.onNodeWithText("1.25×").assertExists()
        // Video scale
        press(Key.DirectionDown)
        press(Key.DirectionCenter)
        settle()
        press(Key.DirectionDown)
        press(Key.DirectionCenter)
        settle()
        composeTestRule.onNodeWithText("None").assertExists()
        // Max bitrate closes the panel, as before
        press(Key.DirectionDown)
        press(Key.DirectionDown)
        press(Key.DirectionCenter)
        settle()
        press(Key.DirectionDown)
        press(Key.DirectionCenter)
        settle()
        verify(exactly = 1) { viewModel.changeMaxBitrate(any()) }
        assertFalse(exists("player_panel"))
        // Debug info
        press(Key.DirectionCenter)
        settle()
        // The sleep timer is between bitrate & debug
        repeat(4) { press(Key.DirectionDown) }
        focused("setting_debug")
        composeTestRule.onNodeWithText("Show debug info").assertExists()
        press(Key.DirectionCenter)
        settle()
        assertFalse(exists("player_panel"))
        press(Key.DirectionCenter)
        settle()
        composeTestRule.onNodeWithText("Hide debug info").assertExists()
    }

    @Test
    fun subtitleDelayIsOfferedWithMpv() {
        val deltas = mutableListOf<Duration>()
        var opened: PlaybackDialogType? = PlaybackDialogType.SETTINGS
        val type = mutableStateOf(PlaybackDialogType.SETTINGS)
        composeTestRule.setContent {
            WholphinTheme {
                PlayerPanelContent(
                    type = type.value,
                    data =
                        PanelData(
                            settings =
                                PlaybackSettings(
                                    showDebugInfo = false,
                                    audioIndex = null,
                                    audioStreams = listOf(),
                                    subtitleIndex = null,
                                    subtitleStreams = listOf(),
                                    playbackSpeed = 1f,
                                    contentScale = ContentScale.Fit,
                                    subtitleDelay = Duration.ZERO,
                                    hasSubtitleDownloadPermission = false,
                                    playbackSpeedEnabled = true,
                                    maxBitrate = 20_000_000,
                                ),
                            enableSubtitleDelay = true,
                            enableVideoScale = false,
                            chapters = listOf(),
                            queue = listOf(),
                            currentIndex = 0,
                            player = player,
                        ),
                    onOpen = {
                        opened = it
                        if (it != null) type.value = it
                    },
                    onPlaybackActionClick = {},
                    onChangeSubtitleDelay = { deltas.add(it) },
                    onSeekToChapter = {},
                    onPlayItem = {},
                )
            }
        }
        composeTestRule.waitForIdle()
        assertFalse(exists("setting_scale"))
        press(Key.DirectionDown)
        focused("setting_delay")
        press(Key.DirectionCenter)
        settle()
        assertEquals(PlaybackDialogType.SUBTITLE_DELAY, opened)
        composeTestRule.onNodeWithText("Reset").assertIsFocused()
        press(Key.DirectionUp)
        press(Key.DirectionLeft)
        press(Key.DirectionCenter)
        composeTestRule.waitForIdle()
        assertEquals(listOf(50.milliseconds), deltas)
        back()
        assertEquals(PlaybackDialogType.SETTINGS, opened)
    }

    @Test
    fun remoteSubtitleResultsCanBeDownloaded() {
        val downloads = mutableListOf<String?>()
        composeTestRule.setContent {
            WholphinTheme {
                SubtitleSearchPanel(
                    state =
                        SubtitleSearchStatus.Success(
                            listOf(RemoteSubtitleInfo(id = "remote", name = "Release.ita", providerName = "Provider")),
                        ),
                    language = "ita",
                    onSearch = {},
                    onClickDownload = { downloads.add(it.id) },
                    onBack = {},
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("remote_subtitle_0").assertIsFocused()
        press(Key.DirectionCenter)
        composeTestRule.waitForIdle()
        assertEquals(listOf<String?>("remote"), downloads)
    }

    @Test
    fun remoteTrackKeysOpenThePanelDirectly() {
        setContent()
        press(Key.Captions)
        settle()
        assertTrue(controls.controlsVisible)
        focused("subtitle_none")
    }

    @Test
    fun panelsWithNothingToOfferAreNotShown() {
        state.value = state.value.copy(playlist = Playlist(listOf(PlaylistItem.Media(current))))
        setPage()
        showControls()
        listOf("overlay_audio", "overlay_chapters", "overlay_queue", "overlay_next").forEach {
            assertFalse(it, exists(it))
        }
        assertTrue(exists("overlay_subtitles"))
        assertTrue(exists("overlay_settings"))
    }

    /** Larger than the room it takes: the timeline is where it was with the 46 dp square */
    @Test
    fun playPauseIsACircleAlignedWithTheTimeline() {
        setContent()
        showControls()

        fun bounds(tag: String) = composeTestRule.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot
        val key = bounds("overlay_play_pause")
        assertEquals(104f, key.width, 1f)
        assertEquals(104f, key.height, 1f)
        val bar = bounds("overlay_seek_bar")
        assertEquals(bar.center.y, key.center.y, 1f)
        // 8 dp & half of the square above the keys
        assertEquals(bounds("overlay_subtitles").top - 62f, bar.center.y, 1f)
        // Focused: white, in the circle only
        focused("overlay_play_pause")
        val image = composeTestRule.onRoot().captureToImage().asAndroidBitmap()

        fun white(
            x: Float,
            y: Float,
        ) = image.getPixel(x.toInt(), y.toInt()) == android.graphics.Color.WHITE
        assertTrue(white(key.left + 6, key.center.y) && white(key.right - 6, key.center.y))
        assertTrue(white(key.center.x, key.top + 6) && white(key.center.x, key.bottom - 6))
        assertFalse(white(key.left + 10, key.top + 10) || white(key.right - 10, key.bottom - 10))
    }

    /** Only for the report: nothing is checked. Set REDESIGN_SHOTS to a folder to save images */
    @Test
    @Config(qualifiers = "it-w960dp-h540dp-land-xhdpi")
    fun screenshots() {
        val dir = System.getenv("REDESIGN_SHOTS") ?: return

        fun shot(name: String) {
            settle()
            val bitmap = composeTestRule.onRoot().captureToImage().asAndroidBitmap()
            File(dir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
        setContent()
        showControls()
        shot("player_01_comandi")
        press(Key.DirectionDown)
        shot("player_02_tasto_con_focus")
        press(Key.DirectionCenter)
        shot("player_03_pannello")
        back()
        press(Key.DirectionRight)
        press(Key.DirectionRight)
        press(Key.DirectionRight)
        press(Key.DirectionCenter)
        shot("player_04_coda")
        back()
        player.pause()
        settle()
        composeTestRule.mainClock.advanceTimeBy(4_000L)
        shot("player_05_pausa")
        setNextUp()
        shot("player_06_a_seguire")
    }

    @Test
    fun noSpoilersInTheQueueAndInUpNext() {
        spoilers = Spoilers(hidden = true, titlesToo = true)
        setContent()
        open("overlay_queue")
        composeTestRule.onNodeWithText("Episode 3", substring = false).assertExists()
        composeTestRule.onNodeWithText("E3", substring = true).assertDoesNotExist()
        verify { imageUrlService.getItemImageUrl(match<BaseItem> { it.id == episodes[2].id }, any(), any(), any(), any(), true) }
        back()

        state.value = state.value.copy(nextUp = episodes[3])
        settle()
        composeTestRule.onNodeWithText("Plot of 4", substring = true).assertDoesNotExist()
        verify { imageUrlService.getItemImageUrl(match<BaseItem> { it.id == episodes[3].id }, any(), any(), any(), any(), true) }
    }
}
