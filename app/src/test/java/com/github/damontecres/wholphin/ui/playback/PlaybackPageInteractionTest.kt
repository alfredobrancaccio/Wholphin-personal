package com.github.damontecres.wholphin.ui.playback

import android.os.Looper
import androidx.activity.OnBackPressedDispatcher
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.unit.dp
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.Player
import androidx.media3.common.SimpleBasePlayer
import androidx.media3.common.TrackGroup
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.data.model.Playlist
import com.github.damontecres.wholphin.data.model.PlaylistItem
import com.github.damontecres.wholphin.preferences.AppPreference
import com.github.damontecres.wholphin.preferences.AppPreferences
import com.github.damontecres.wholphin.preferences.DpadSeekMode
import com.github.damontecres.wholphin.preferences.PlayerBackend
import com.github.damontecres.wholphin.preferences.UserPreferences
import com.github.damontecres.wholphin.preferences.updatePlaybackPreferences
import com.github.damontecres.wholphin.services.ImageUrlService
import com.github.damontecres.wholphin.test.movie
import com.github.damontecres.wholphin.ui.LocalImageUrlService
import com.github.damontecres.wholphin.ui.theme.WholphinTheme
import com.github.damontecres.wholphin.ui.util.Clock
import com.github.damontecres.wholphin.ui.util.LocalClock
import com.github.damontecres.wholphin.util.LoadingState
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.MutableStateFlow
import org.jellyfin.sdk.model.api.MediaSegmentDto
import org.jellyfin.sdk.model.api.MediaSegmentType
import org.jellyfin.sdk.model.api.PlayMethod
import org.jellyfin.sdk.model.api.TrickplayInfoDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.UUID

private const val DURATION_MS = 3_600_000L
private const val START_MS = 600_000L

/**
 * Drives the real playback page with remote control keys, see personal/docs/PLAYBACK_UI.md
 */
@OptIn(ExperimentalTestApi::class, UnstableApi::class)
@Config(sdk = [34], qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@RunWith(RobolectricTestRunner::class)
class PlaybackPageInteractionTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private class FakePlayer : SimpleBasePlayer(Looper.getMainLooper()) {
        var playing = true
        var position = START_MS
        var seeks = 0
        private var itemId = "item"
        private var tracks = videoTracks(itemId)
        private var playbackState = Player.STATE_READY
        private var firstFrame = false

        private fun videoTracks(id: String) =
            Tracks(
                listOf(
                    Tracks.Group(
                        TrackGroup(id, Format.Builder().setSampleMimeType(MimeTypes.VIDEO_H264).build()),
                        false,
                        intArrayOf(C.FORMAT_HANDLED),
                        booleanArrayOf(true),
                    ),
                ),
            )

        /** A new item which has not shown anything yet */
        fun load(id: String = itemId) {
            itemId = id
            tracks = Tracks.EMPTY
            playbackState = Player.STATE_BUFFERING
            invalidateState()
        }

        fun renderFirstFrame() {
            tracks = videoTracks(itemId)
            playbackState = Player.STATE_READY
            firstFrame = true
            invalidateState()
        }

        fun buffer(buffering: Boolean) {
            playbackState = if (buffering) Player.STATE_BUFFERING else Player.STATE_READY
            invalidateState()
        }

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
                            .Builder(itemId)
                            .setTracks(tracks)
                            .setMediaItem(MediaItem.EMPTY)
                            .setDurationUs(DURATION_MS * 1000)
                            .setIsSeekable(true)
                            .build(),
                    ),
                ).setPlaybackState(playbackState)
                .setNewlyRenderedFirstFrame(firstFrame.also { firstFrame = false })
                .setPlayWhenReady(playing, Player.PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST)
                .setContentPositionMs(position)
                .build()

        override fun handleSetVideoOutput(videoOutput: Any): ListenableFuture<*> = Futures.immediateVoidFuture()

        override fun handleClearVideoOutput(videoOutput: Any?): ListenableFuture<*> = Futures.immediateVoidFuture()

        override fun handleSetPlayWhenReady(playWhenReady: Boolean): ListenableFuture<*> {
            playing = playWhenReady
            return Futures.immediateVoidFuture()
        }

        override fun handleSetPlaybackParameters(playbackParameters: androidx.media3.common.PlaybackParameters): ListenableFuture<*> =
            Futures.immediateVoidFuture()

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
            every { vm.controllerViewState } returns controls
            every { vm.shouldAutoPlayNextUp() } returns false
            every { vm.getTrickplayUrl(any(), any(), any()) } returns null
            coEvery { vm.cancelUpNextEpisode() } coAnswers { state.value = state.value.copy(nextUp = null) }
        }

    /** The system Back, which in this test the key does not reach */
    private var backDispatcher: OnBackPressedDispatcher? = null

    private fun setPage(
        dpadSeek: DpadSeekMode? = null,
        loading: Boolean = false,
    ) {
        val preferences =
            UserPreferences(
                AppPreferences.getDefaultInstance().updatePlaybackPreferences {
                    skipForwardMs = 30_000L
                    skipBackMs = 10_000L
                    controllerTimeoutMs = 60_000L
                    dpadSeek?.let { dpadSeekMode = it }
                },
                null,
            )
        val imageUrlService = mockk<ImageUrlService>(relaxed = true)
        composeTestRule.setContent {
            backDispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
            WholphinTheme {
                CompositionLocalProvider(
                    LocalImageUrlService provides imageUrlService,
                    LocalClock provides Clock(),
                ) {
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
        composeTestRule.runOnIdle { if (loading) player.load() else player.renderFirstFrame() }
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

    @Test
    fun shortPressSeeksWithoutOpeningAnything() {
        setPage()
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.onRoot().performKeyInput { pressKey(Key.DirectionRight) }
        // Let the state change be applied & composed, without running the indicator animation to its end
        repeat(3) {
            composeTestRule.runOnIdle { }
            composeTestRule.mainClock.advanceTimeByFrame()
        }
        composeTestRule.onNodeWithText("+30 s").assertExists()
        composeTestRule.mainClock.autoAdvance = true
        assertPosition(START_MS + 30_000L)
        press(Key.DirectionRight)
        assertPosition(START_MS + 60_000L)
        press(Key.DirectionLeft)
        assertPosition(START_MS + 50_000L)
        assertTrue(player.playing)
        assertFalse(controls.controlsVisible)
        assertFalse(exists("scrub_overlay"))
    }

    @Test
    fun longPressScrubsWithoutSeekingUntilConfirmed() {
        setPage()
        hold(Key.DirectionRight)
        settle()
        assertTrue(exists("scrub_overlay"))
        assertFalse(player.playing)
        assertEquals(0, player.seeks)

        // Releasing & waiting changes nothing
        composeTestRule.mainClock.advanceTimeBy(120_000L)
        composeTestRule.waitForIdle()
        assertTrue(exists("scrub_overlay"))
        assertFalse(player.playing)

        // Short presses keep navigating the previews
        press(Key.DirectionRight)
        press(Key.DirectionLeft)
        assertTrue(exists("scrub_overlay"))
        assertEquals(0, player.seeks)

        press(Key.DirectionCenter)
        settle()
        assertEquals(1, player.seeks)
        assertTrue(player.position > START_MS)
        assertEquals(0L, player.position % 10_000L)
        assertTrue(player.playing)
        assertFalse(exists("scrub_overlay"))
    }

    @Test
    fun backCancelsScrubbing() {
        setPage()
        hold(Key.DirectionLeft)
        settle()
        assertTrue(exists("scrub_overlay"))
        press(Key.Back)
        settle()
        assertFalse(exists("scrub_overlay"))
        assertEquals(0, player.seeks)
        assertPosition(START_MS)
        assertTrue(player.playing)
        verify(exactly = 0) { viewModel.navigationManager.goBack() }
    }

    @Test
    fun nextButtonExistsOnlyWithANextItem() {
        setPage()
        showControls()
        composeTestRule.onNodeWithTag("overlay_next").assertIsDisplayed()
        composeTestRule.onNodeWithTag("overlay_play_pause").assertIsFocused()

        state.value = state.value.copy(playlist = Playlist(listOf(PlaylistItem.Media(current))))
        settle()
        assertFalse(exists("overlay_next"))
        assertFalse(exists("overlay_queue"))
    }

    @Test
    fun overlayNavigationReachesEveryRow() {
        setPage()
        showControls()
        press(Key.DirectionUp)
        composeTestRule.onNodeWithTag("overlay_exit").assertIsFocused()
        press(Key.DirectionRight)
        composeTestRule.onNodeWithTag("overlay_restart").assertIsFocused()
        press(Key.DirectionRight)
        composeTestRule.onNodeWithTag("overlay_next").assertIsFocused()
        press(Key.DirectionDown)
        composeTestRule.onNodeWithTag("overlay_play_pause").assertIsFocused()
        press(Key.DirectionDown)
        composeTestRule.onNodeWithTag("overlay_subtitles").assertIsFocused()
        press(Key.DirectionRight)
        composeTestRule.onNodeWithTag("overlay_queue").assertIsFocused()
        press(Key.DirectionRight)
        composeTestRule.onNodeWithTag("overlay_settings").assertIsFocused()
        press(Key.DirectionUp)
        composeTestRule.onNodeWithTag("overlay_play_pause").assertIsFocused()
    }

    private fun top(tag: String) =
        composeTestRule
            .onNodeWithTag(tag)
            .fetchSemanticsNode()
            .positionInRoot.y

    @Test
    fun theControlsComeFromTheirOwnEdgeAndGoBackToIt() {
        setPage()
        showControls()
        val tags = listOf("overlay_exit", "overlay_title", "overlay_play_pause", "overlay_settings")
        val rest = tags.map(::top)
        val veil = top("overlay_scrim")

        // How far from its place each one is, frame by frame
        fun frames(count: Int): List<List<Float>> =
            buildList {
                repeat(count) {
                    if (exists("overlay_exit")) {
                        add(tags.mapIndexed { i, tag -> top(tag) - rest[i] })
                        if (exists("overlay_scrim")) assertEquals(veil, top("overlay_scrim"))
                    }
                    elapse(16L)
                }
            }

        fun check(moves: List<List<Float>>) {
            assertTrue("$moves", moves.any { it[0] < -10f })
            moves.forEach { (exit, title, play, settings) ->
                assertTrue("$moves", exit <= 0f && play >= 0f)
                assertEquals(exit, title, 1f)
                assertEquals(play, settings, 1f)
                // As far & at the same time
                assertEquals(play, -exit, 1f)
            }
        }
        composeTestRule.mainClock.autoAdvance = false
        press(Key.Back)
        val leaving = frames(20)
        check(leaving)
        assertFalse(exists("overlay_exit"))
        press(Key.DirectionUp)
        val coming = frames(20)
        check(coming)
        assertEquals(listOf(0f, 0f, 0f, 0f), coming.last())
        // Leaving takes longer, as before
        assertTrue(leaving.count { it[0] != 0f } > coming.count { it[0] != 0f })
    }

    private fun assertBarNotFocusable() =
        composeTestRule
            .onNodeWithTag("overlay_seek_bar")
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Focused))

    @Test
    fun timelineNeverReceivesTheFocus() {
        setPage()
        showControls()
        listOf(
            Key.DirectionLeft,
            Key.DirectionRight,
            Key.DirectionUp,
            Key.DirectionRight,
            Key.DirectionDown,
            Key.DirectionDown,
            Key.DirectionRight,
            Key.DirectionUp,
        ).forEach {
            press(it)
            assertBarNotFocusable()
        }
        composeTestRule.onNodeWithTag("overlay_play_pause").assertIsFocused()
    }

    @Test
    fun playPauseShortPressSeeksAndLongPressScrubs() {
        setPage()
        showControls()
        press(Key.DirectionRight)
        assertPosition(START_MS + 30_000L)
        composeTestRule.onNodeWithTag("overlay_play_pause").assertIsFocused()

        hold(Key.DirectionRight)
        settle()
        assertTrue(exists("scrub_overlay"))
        assertEquals(1, player.seeks)
        press(Key.Back)
        settle()
        // Back to where scrubbing started from
        assertTrue(controls.controlsVisible)
        assertTrue(player.playing)
    }

    @Test
    fun focusReturnsToPlayPauseAfterSkipping() {
        val segment =
            mockk<MediaSegmentDto>(relaxed = true) {
                every { type } returns MediaSegmentType.INTRO
                every { endTicks } returns 900_000L * 10_000L
            }
        // Already offered: only the button of the controls is shown
        state.value = state.value.copy(currentSegment = MediaSegmentState(segment, interacted = true))
        setPage()
        showControls()
        press(Key.DirectionUp)
        composeTestRule.onNodeWithTag("overlay_skip_segment").assertIsFocused()
        press(Key.DirectionDown)
        composeTestRule.onNodeWithTag("overlay_play_pause").assertIsFocused()

        press(Key.DirectionUp)
        press(Key.DirectionCenter)
        settle()
        assertPosition(900_000L)
        composeTestRule.onNodeWithTag("overlay_play_pause").assertIsFocused()
    }

    private fun offerSegment(segmentType: MediaSegmentType = MediaSegmentType.INTRO): UUID {
        val segmentId = UUID.randomUUID()
        val segment =
            mockk<MediaSegmentDto>(relaxed = true) {
                every { id } returns segmentId
                every { type } returns segmentType
                every { endTicks } returns 900_000L * 10_000L
            }
        state.value = state.value.copy(currentSegment = MediaSegmentState(segment, interacted = false))
        return segmentId
    }

    private fun skipButtons() = composeTestRule.onAllNodesWithTag("overlay_skip_segment").fetchSemanticsNodes()

    @Test
    fun skipButtonStaysInPlaceWithAndWithoutControls() {
        offerSegment()
        setPage()
        assertFalse(controls.controlsVisible)
        composeTestRule.onNodeWithTag("overlay_skip_segment").assertIsFocused()
        val place = skipButtons().single().boundsInRoot

        // While the controls appear, and once they are there
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.onRoot().performKeyInput { pressKey(Key.DirectionUp) }
        repeat(4) {
            composeTestRule.mainClock.advanceTimeByFrame()
            composeTestRule.waitForIdle()
            assertEquals(place.center, skipButtons().single().boundsInRoot.center)
        }
        composeTestRule.mainClock.autoAdvance = true
        settle()
        assertTrue(controls.controlsVisible)
        composeTestRule.onNodeWithTag("overlay_play_pause").assertIsFocused()
        // Not focused, so without the scale
        assertEquals(place.center, skipButtons().single().boundsInRoot.center)
        press(Key.DirectionUp)
        composeTestRule.onNodeWithTag("overlay_skip_segment").assertIsFocused()

        press(Key.Back)
        settle()
        assertFalse(controls.controlsVisible)
        composeTestRule.onNodeWithTag("overlay_skip_segment").assertIsFocused()
        assertEquals(place.center, skipButtons().single().boundsInRoot.center)
    }

    @Test
    fun okSkipsWithTheControlsHidden() {
        val segmentId = offerSegment()
        setPage()
        press(Key.DirectionCenter)
        verify(exactly = 1) { viewModel.updateSegment(segmentId, false) }
    }

    @Test
    fun backClosesTheSkipButtonWithoutLeavingTheVideo() {
        val segmentId = offerSegment()
        setPage()
        composeTestRule.runOnIdle { backDispatcher!!.onBackPressed() }
        composeTestRule.waitForIdle()
        verify(exactly = 1) { viewModel.updateSegment(segmentId, true) }
        verify(exactly = 0) { viewModel.navigationManager.goBack() }
    }

    @Test
    fun skipButtonLeavesAfterTenSeconds() {
        val segmentId = offerSegment()
        setPage()
        verify(exactly = 0) { viewModel.updateSegment(segmentId, true) }
        composeTestRule.mainClock.advanceTimeBy(10_000L)
        composeTestRule.waitForIdle()
        verify(exactly = 1) { viewModel.updateSegment(segmentId, true) }
    }

    @Test
    fun everySegmentTypeHasTheSameButton() {
        setPage()
        listOf(
            MediaSegmentType.INTRO,
            MediaSegmentType.OUTRO,
            MediaSegmentType.RECAP,
            MediaSegmentType.PREVIEW,
            MediaSegmentType.COMMERCIAL,
        ).forEach { segmentType ->
            offerSegment(segmentType)
            settle()
            assertEquals("$segmentType", 1, skipButtons().size)
            composeTestRule.onNodeWithTag("overlay_skip_segment").assertIsFocused().assertHeightIsEqualTo(46.dp)
        }
    }

    private fun onPlayer(block: FakePlayer.() -> Unit) {
        composeTestRule.runOnIdle { player.block() }
        composeTestRule.waitForIdle()
    }

    @Test
    fun skipButtonWaitsForTheFirstFrameOfEveryItem() {
        val segmentId = offerSegment()
        setPage(loading = true)
        elapse(30_000L)
        assertEquals(0, skipButtons().size)
        showControls()
        assertEquals("not with the controls either", 0, skipButtons().size)
        verify(exactly = 0) { viewModel.updateSegment(any(), any()) }
        composeTestRule.runOnIdle { controls.hideControls() }
        settle()

        onPlayer { renderFirstFrame() }
        composeTestRule.onNodeWithTag("overlay_skip_segment").assertIsFocused()
        // The whole time from when it appeared
        elapse(8_000L)
        verify(exactly = 0) { viewModel.updateSegment(segmentId, true) }
        elapse(2_500L)
        verify(exactly = 1) { viewModel.updateSegment(segmentId, true) }

        // The next episode loads over the previous one
        onPlayer { load("next") }
        val nextSegmentId = offerSegment()
        settle()
        elapse(30_000L)
        assertEquals(0, skipButtons().size)
        onPlayer { renderFirstFrame() }
        composeTestRule.onNodeWithTag("overlay_skip_segment").assertIsFocused()
        elapse(8_000L)
        verify(exactly = 0) { viewModel.updateSegment(nextSegmentId, true) }
        elapse(2_500L)
        verify(exactly = 1) { viewModel.updateSegment(nextSegmentId, true) }
    }

    @Test
    fun bufferingKeepsTheSkipButtonAndStopsItsTime() {
        val segmentId = offerSegment()
        setPage()
        elapse(4_000L)
        onPlayer { buffer(true) }
        elapse(30_000L)
        composeTestRule.onNodeWithTag("overlay_skip_segment").assertExists()
        verify(exactly = 0) { viewModel.updateSegment(segmentId, true) }
        onPlayer { buffer(false) }
        // About five of the ten seconds were left
        elapse(3_000L)
        verify(exactly = 0) { viewModel.updateSegment(segmentId, true) }
        elapse(3_000L)
        verify(exactly = 1) { viewModel.updateSegment(segmentId, true) }
    }

    @Test
    fun consecutiveSkipsAddUpAndStartAgainWhenTheDirectionChanges() {
        player.playing = false
        setPage()
        skip(Key.DirectionRight)
        composeTestRule.onNodeWithText("+30 s").assertExists()
        skip(Key.DirectionRight)
        composeTestRule.onNodeWithText("+60 s").assertExists()
        skip(Key.DirectionLeft)
        composeTestRule.onNodeWithText("−10 s").assertExists()
        skip(Key.DirectionLeft)
        composeTestRule.onNodeWithText("−20 s").assertExists()
    }

    private fun spinners() = composeTestRule.onAllNodesWithTag("player_spinner").fetchSemanticsNodes().size

    @Test
    fun theLoadingRingWaitsFourHundredMilliseconds() {
        setPage(loading = true)
        // The start: the wait has lasted long enough by now
        assertEquals(1, spinners())
        onPlayer { renderFirstFrame() }
        settle()
        assertEquals(0, spinners())

        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.runOnIdle { player.buffer(true) }
        // So that the clock of the test alone decides what happens next
        composeTestRule.runOnIdle { Snapshot.sendApplyNotifications() }
        composeTestRule.mainClock.advanceTimeByFrame()
        composeTestRule.mainClock.advanceTimeBy(300L)
        assertEquals("during the film", 0, spinners())
        composeTestRule.mainClock.advanceTimeBy(150L)
        assertEquals(1, spinners())
    }

    @Test
    fun skippedSecondsNeverCoverTheSkipButton() {
        withTrickplay()
        offerSegment()
        setPage(DpadSeekMode.SEEKBAR_TRICKPLAY)
        skip(Key.DirectionRight)
        composeTestRule.mainClock.advanceTimeBy(200L)
        composeTestRule.waitForIdle()
        assertDpadSeek(line = false, bar = true, preview = true)
        assertEquals(0, skipButtons().size)
    }

    @Test
    fun backWhilePausedShowsOnlyTheFrame() {
        setPage()
        showControls()
        press(Key.DirectionCenter)
        settle()
        assertFalse(player.playing)
        composeTestRule.mainClock.advanceTimeBy(120_000L)
        composeTestRule.waitForIdle()
        assertTrue("controls stay while paused", controls.controlsVisible)

        press(Key.Back)
        settle()
        assertFalse(controls.controlsVisible)
        assertFalse(exists("overlay_play_pause"))
        assertFalse(exists("overlay_scrim"))
        assertFalse(player.playing)
        assertPosition(START_MS)
        verify(exactly = 0) { viewModel.navigationManager.goBack() }

        showControls()
        composeTestRule.onNodeWithTag("overlay_play_pause").assertIsFocused()
    }

    private fun pause() {
        showControls()
        press(Key.DirectionCenter)
        composeTestRule.waitForIdle()
        assertFalse(player.playing)
    }

    private fun elapse(millis: Long) {
        composeTestRule.mainClock.advanceTimeBy(millis)
        composeTestRule.waitForIdle()
    }

    @Test
    fun pauseScreenAppearsAfterAWait() {
        state.value =
            state.value.copy(
                currentPlayback =
                    CurrentPlayback(
                        item = current,
                        tracks = listOf(),
                        backend = PlayerBackend.EXO_PLAYER,
                        playMethod = PlayMethod.DIRECT_PLAY,
                        playSessionId = null,
                        liveStreamId = null,
                        mediaSourceInfo = mockk(relaxed = true),
                    ),
            )
        setPage()
        pause()
        assertFalse(exists("pause_screen"))
        elapse(1_500L)
        assertFalse(exists("pause_screen"))
        // Moving between the buttons does not restart the wait
        press(Key.DirectionDown)
        elapse(1_000L)
        assertTrue(exists("pause_screen"))
        // No logo from the server: the title
        composeTestRule.onNodeWithTag("pause_title").assertIsDisplayed()
    }

    @Test
    fun pauseScreenGoesAwayWithBackAndComesBackAfterAWait() {
        setPage()
        pause()
        elapse(2_500L)
        press(Key.Back)
        settle()
        assertFalse(exists("pause_screen"))
        assertFalse(controls.controlsVisible)
        assertFalse(player.playing)

        showControls()
        assertFalse(exists("pause_screen"))
        elapse(1_500L)
        assertTrue(exists("pause_screen"))
    }

    @Test
    fun pauseScreenGoesAwayOnResume() {
        setPage()
        pause()
        elapse(2_500L)
        press(Key.DirectionCenter)
        settle()
        assertTrue(player.playing)
        assertFalse(exists("pause_screen"))
    }

    @Test
    fun seekingRestartsTheWaitOfThePauseScreen() {
        setPage()
        pause()
        elapse(2_500L)
        press(Key.DirectionRight)
        settle()
        assertFalse(exists("pause_screen"))
        elapse(1_500L)
        assertTrue(exists("pause_screen"))
    }

    @Test
    fun noPauseScreenWhileScrubbing() {
        setPage()
        pause()
        hold(Key.DirectionRight)
        elapse(5_000L)
        assertTrue(exists("scrub_overlay"))
        assertFalse(exists("pause_screen"))
    }

    @Test
    fun panelHidesThePauseScreenAndRestartsTheWait() {
        setPage()
        pause()
        elapse(2_500L)
        assertTrue(exists("pause_screen"))
        press(Key.DirectionDown)
        press(Key.DirectionRight)
        press(Key.DirectionRight)
        composeTestRule.onNodeWithTag("overlay_settings").assertIsFocused()
        press(Key.DirectionCenter)
        settle()
        assertFalse(exists("pause_screen"))
        elapse(5_000L)
        assertFalse(exists("pause_screen"))

        press(Key.Back)
        settle()
        assertTrue(controls.controlsVisible)
        assertFalse(exists("pause_screen"))
        elapse(1_500L)
        assertTrue(exists("pause_screen"))
    }

    @Test
    fun heldDirectionScrubsContinuouslyUntilReleased() {
        setPage()
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.onRoot().performKeyInput { keyDown(Key.DirectionRight) }
        // About 1.5 s: 0.5 s before the long press starts, then 1 s of scrolling
        repeat(94) {
            composeTestRule.onRoot().performKeyInput { advanceEventTime(16L) }
            composeTestRule.mainClock.advanceTimeByFrame()
        }
        composeTestRule.onRoot().performKeyInput { keyUp(Key.DirectionRight) }
        composeTestRule.mainClock.autoAdvance = true
        settle()
        press(Key.DirectionCenter)
        settle()
        assertTrue("position ${player.position}", player.position - START_MS in 150_000L..250_000L)
        assertEquals(0L, player.position % 10_000L)
    }

    @Test
    fun leftFromTheFirstKeyKeepsTheFocus() {
        setPage()
        showControls()
        press(Key.DirectionDown)
        composeTestRule.onNodeWithTag("overlay_subtitles").assertIsFocused()
        press(Key.DirectionLeft)
        composeTestRule.onNodeWithTag("overlay_subtitles").assertIsFocused()
        press(Key.DirectionLeft)
        composeTestRule.onNodeWithTag("overlay_subtitles").assertIsFocused()
    }

    @Test
    fun controlsDisappearAtOnceWhenScrubbingStarts() {
        setPage()
        pause()
        elapse(2_500L)
        assertTrue(exists("pause_screen"))
        composeTestRule.mainClock.autoAdvance = false
        // Long enough for the first repeat of the key
        composeTestRule.onRoot().performKeyInput {
            keyDown(Key.DirectionRight)
            advanceEventTime(600L)
        }
        repeat(2) { composeTestRule.mainClock.advanceTimeByFrame() }
        assertTrue(exists("scrub_overlay"))
        assertFalse(exists("overlay_seek_bar"))
        assertFalse(exists("overlay_play_pause"))
        assertFalse(exists("overlay_scrim"))
        assertFalse(exists("pause_screen"))
        composeTestRule.onRoot().performKeyInput { keyUp(Key.DirectionRight) }
    }

    @Test
    fun theSheetStartsLoadingAtTheFirstPressWithTheControlsHidden() {
        state.value =
            state.value.copy(
                currentMediaInfo =
                    CurrentMediaInfo.EMPTY.copy(
                        trickPlayInfo =
                            TrickplayInfoDto(
                                width = 320,
                                height = 180,
                                tileWidth = 10,
                                tileHeight = 10,
                                thumbnailCount = 360,
                                interval = 10_000,
                                bandwidth = 0,
                            ),
                    ),
            )
        every { viewModel.getTrickplayUrl(any(), any(), any()) } returns null
        setPage()
        settle()
        verify(exactly = 0) { viewModel.getTrickplayUrl(any(), any(), any()) }

        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.onRoot().performKeyInput { keyDown(Key.DirectionRight) }
        repeat(2) { composeTestRule.mainClock.advanceTimeByFrame() }
        // Not a long press yet
        assertFalse(exists("scrub_overlay"))
        verify(atLeast = 1) { viewModel.getTrickplayUrl(0, any(), any()) }
        composeTestRule.onRoot().performKeyInput { keyUp(Key.DirectionRight) }
    }

    @Test
    fun backRemovesTheFilmstripAtOnce() {
        setPage()
        showControls()
        hold(Key.DirectionRight)
        settle()
        assertTrue(exists("scrub_overlay"))
        composeTestRule.mainClock.autoAdvance = false
        press(Key.Back)
        // Much less than a fade out
        repeat(4) {
            composeTestRule.mainClock.advanceTimeByFrame()
            composeTestRule.waitForIdle()
        }
        // The controls are back, with their timeline, and only that one
        assertTrue(exists("overlay_seek_bar"))
        assertFalse(exists("scrub_overlay"))
    }

    private fun withTrickplay() {
        state.value =
            state.value.copy(
                currentMediaInfo =
                    CurrentMediaInfo.EMPTY.copy(
                        trickPlayInfo =
                            TrickplayInfoDto(
                                width = 320,
                                height = 180,
                                tileWidth = 10,
                                tileHeight = 10,
                                thumbnailCount = 360,
                                interval = 10_000,
                                bandwidth = 0,
                            ),
                    ),
            )
    }

    /** A short press, without running the skip indicator to its end */
    private fun skip(key: Key) {
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.onRoot().performKeyInput { pressKey(key) }
        repeat(3) {
            composeTestRule.runOnIdle { }
            composeTestRule.mainClock.advanceTimeByFrame()
        }
    }

    private fun assertDpadSeek(
        line: Boolean,
        bar: Boolean,
        preview: Boolean,
    ) {
        assertEquals("line", line, exists("dpad_seek_line"))
        assertEquals("bar", bar, exists("dpad_seek_bar"))
        assertEquals("preview", preview, exists("dpad_seek_preview"))
    }

    @Test
    fun minimalIsTheDefaultDpadSeekModeAndShowsOnlyALine() {
        assertEquals(DpadSeekMode.SEEKBAR_MINIMAL, AppPreference.DpadSeekModePref.defaultValue)
        withTrickplay()
        setPage()
        skip(Key.DirectionRight)
        assertDpadSeek(line = true, bar = false, preview = false)
        // Gone together with the skipped seconds
        composeTestRule.mainClock.autoAdvance = true
        settle()
        composeTestRule.mainClock.advanceTimeBy(10_000L)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("+30 s").assertDoesNotExist()
        assertDpadSeek(line = false, bar = false, preview = false)
    }

    @Test
    fun trickplayDpadSeekShowsTheArrivalPositionAndItsPreview() {
        withTrickplay()
        // Paused, so the position does not move on its own
        player.playing = false
        setPage(DpadSeekMode.SEEKBAR_TRICKPLAY)
        skip(Key.DirectionRight)
        assertDpadSeek(line = false, bar = true, preview = true)
        composeTestRule.onNodeWithText("10:30").assertExists()
        skip(Key.DirectionRight)
        composeTestRule.onNodeWithText("11:00").assertExists()
        skip(Key.DirectionLeft)
        composeTestRule.onNodeWithText("10:50").assertExists()
        composeTestRule.onNodeWithText("49:10").assertExists()
    }

    @Test
    fun noDpadSeekModeAddsNothing() {
        withTrickplay()
        setPage(DpadSeekMode.SEEKBAR_NONE)
        skip(Key.DirectionRight)
        composeTestRule.onNodeWithText("+30 s").assertExists()
        assertDpadSeek(line = false, bar = false, preview = false)
    }

    @Test
    fun withoutTrickplayOnlyTheBarIsShown() {
        setPage(DpadSeekMode.SEEKBAR_TRICKPLAY)
        skip(Key.DirectionRight)
        assertDpadSeek(line = false, bar = true, preview = false)
    }

    @Test
    fun longPressLeavesNothingOfTheDpadSeekOnScreen() {
        withTrickplay()
        setPage(DpadSeekMode.SEEKBAR_TRICKPLAY)
        skip(Key.DirectionRight)
        composeTestRule.onRoot().performKeyInput {
            keyDown(Key.DirectionRight)
            advanceEventTime(700L)
            keyUp(Key.DirectionRight)
        }
        repeat(2) { composeTestRule.mainClock.advanceTimeByFrame() }
        assertTrue(exists("scrub_overlay"))
        assertDpadSeek(line = false, bar = false, preview = false)
    }

    @Test
    fun visibleControlsNeverShowTheDpadSeek() {
        withTrickplay()
        setPage(DpadSeekMode.SEEKBAR_TRICKPLAY)
        showControls()
        press(Key.DirectionRight)
        assertDpadSeek(line = false, bar = false, preview = false)

        // Nor after a short press followed by opening the controls
        press(Key.Back)
        settle()
        skip(Key.DirectionRight)
        composeTestRule.mainClock.autoAdvance = true
        composeTestRule.runOnIdle { controls.showControls() }
        composeTestRule.waitForIdle()
        assertDpadSeek(line = false, bar = false, preview = false)
    }

    @Test
    fun upNextPreviewOnlyReturnsToFullScreen() {
        setPage()
        showControls()
        setNextUp()
        assertFalse(exists("overlay_play_pause"))
        composeTestRule.onNodeWithTag("next_up_card").assertIsFocused()
        composeTestRule.onNodeWithText("Next Up...").assertDoesNotExist()

        press(Key.DirectionUp)
        composeTestRule.onNodeWithTag("next_up_preview").assertIsFocused()
        press(Key.DirectionRight)
        press(Key.DirectionLeft)
        hold(Key.DirectionRight)
        press(Key.MediaFastForward)
        settle()
        assertEquals(0, player.seeks)
        assertFalse(controls.controlsVisible)
        assertFalse(exists("overlay_play_pause"))
        assertFalse(exists("scrub_overlay"))
        assertTrue(player.playing)
        composeTestRule.onNodeWithTag("next_up_preview").assertIsFocused()
        press(Key.DirectionDown)
        composeTestRule.onNodeWithTag("next_up_card").assertIsFocused()
        press(Key.DirectionUp)

        press(Key.DirectionCenter)
        settle()
        assertEquals(null, state.value.nextUp)
        assertTrue(player.playing)
        assertPosition(START_MS)
        verify(exactly = 0) { viewModel.playNextUp() }

        // The player takes input again
        press(Key.DirectionRight)
        assertPosition(START_MS + 30_000L)
    }

    @Test
    fun upNextCardPlaysTheNextItem() {
        setPage()
        setNextUp()
        press(Key.DirectionCenter)
        verify(exactly = 1) { viewModel.playNextUp() }
    }

    @Test
    fun upNextStartsTheNextItemOnlyOnce() {
        setPage()
        setNextUp()
        // The state still has the next item, as while the server has not answered yet
        press(Key.DirectionCenter)
        press(Key.DirectionCenter)
        settle()
        press(Key.DirectionCenter)
        verify(exactly = 1) { viewModel.playNextUp() }
    }

    @Test
    fun upNextDuringScrubbingResumesPlayback() {
        setPage()
        hold(Key.DirectionRight)
        settle()
        assertFalse(player.playing)
        setNextUp()
        assertFalse(exists("scrub_overlay"))
        assertTrue(player.playing)
        assertEquals(0, player.seeks)
    }
}
