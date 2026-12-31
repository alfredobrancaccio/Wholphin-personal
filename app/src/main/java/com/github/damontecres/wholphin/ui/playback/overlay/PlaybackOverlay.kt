package com.github.damontecres.wholphin.ui.playback.overlay

/*
 * Wholphin-Personal: redesigned playback overlay, see personal/docs/PLAYBACK_UI.md
 */

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.absolutePadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.data.model.Chapter
import com.github.damontecres.wholphin.services.personal.together.userPause
import com.github.damontecres.wholphin.services.personal.together.userPlay
import com.github.damontecres.wholphin.services.personal.together.userSeekTo
import com.github.damontecres.wholphin.ui.formatTime
import com.github.damontecres.wholphin.ui.playback.AnalyticsState
import com.github.damontecres.wholphin.ui.playback.ControllerViewState
import com.github.damontecres.wholphin.ui.playback.CurrentMediaInfo
import com.github.damontecres.wholphin.ui.playback.CurrentPlayback
import com.github.damontecres.wholphin.ui.playback.PlaybackDialogType
import com.github.damontecres.wholphin.ui.playback.isDpadLeft
import com.github.damontecres.wholphin.ui.playback.isDpadRight
import com.github.damontecres.wholphin.ui.playback.personal.CONTROLS_TRAVEL
import com.github.damontecres.wholphin.ui.playback.personal.ControlsMotion
import com.github.damontecres.wholphin.ui.playback.personal.DirectionalPressDetector
import com.github.damontecres.wholphin.ui.playback.personal.LonePlayButton
import com.github.damontecres.wholphin.ui.playback.personal.LonePlayKey
import com.github.damontecres.wholphin.ui.playback.personal.OverlayHorizontalPadding
import com.github.damontecres.wholphin.ui.playback.personal.PauseScreen
import com.github.damontecres.wholphin.ui.playback.personal.PlayButton
import com.github.damontecres.wholphin.ui.playback.personal.PlayerDebugInfo
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import com.github.damontecres.wholphin.ui.playback.personal.SeekGate
import com.github.damontecres.wholphin.ui.playback.personal.SkipButton
import com.github.damontecres.wholphin.ui.playback.personal.SleepTimerNotice
import com.github.damontecres.wholphin.ui.playback.personal.SleepTimerState
import com.github.damontecres.wholphin.ui.playback.personal.TechnicalInfoRow
import com.github.damontecres.wholphin.ui.playback.personal.TimelineRow
import com.github.damontecres.wholphin.ui.playback.personal.TopActionButton
import com.github.damontecres.wholphin.ui.playback.personal.isFullSubtitle
import com.github.damontecres.wholphin.ui.playback.personal.seekBackOnResume
import com.github.damontecres.wholphin.ui.playback.personal.sleepTimeLeft
import com.github.damontecres.wholphin.ui.redesign.ActionKey
import com.github.damontecres.wholphin.ui.redesign.AppText
import com.github.damontecres.wholphin.ui.redesign.DATA_SEPARATOR
import com.github.damontecres.wholphin.ui.redesign.NamedKeys
import com.github.damontecres.wholphin.ui.redesign.PlayerKeyHeight
import com.github.damontecres.wholphin.ui.redesign.Veil
import com.github.damontecres.wholphin.ui.redesign.inWords
import com.github.damontecres.wholphin.ui.redesign.livetv.LocalLiveNow
import com.github.damontecres.wholphin.ui.redesign.together.GroupCount
import com.github.damontecres.wholphin.ui.redesign.together.LocalTogether
import com.github.damontecres.wholphin.ui.seekBack
import com.github.damontecres.wholphin.ui.seekForward
import com.github.damontecres.wholphin.ui.tryRequestFocus
import com.github.damontecres.wholphin.ui.util.LocalClock
import com.github.damontecres.wholphin.ui.util.spoilerFree
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.MediaSegmentDto
import org.jellyfin.sdk.model.extensions.ticks
import java.time.LocalTime
import kotlin.time.Duration

/** The button to skip a segment: how it appears & leaves, and how long it stays with the controls hidden */
private const val SKIP_IN_MS = 250
private const val SKIP_OUT_MS = 150
private const val SKIP_PROMPT_MS = 10_000L
private const val SKIP_TICK_MS = 100L

/**
 * The overlay during playback: actions & title on top, timeline & options at the bottom
 *
 * Not composed at all while Up Next or Thumbnail Scrubbing are shown, so it cannot take their input.
 */
@Composable
internal fun PlaybackOverlay(
    item: BaseItem?,
    nextItemType: BaseItemKind?,
    chapters: List<Chapter>,
    player: Player,
    controllerViewState: ControllerViewState,
    showPlay: Boolean,
    showClock: Boolean,
    hasNext: Boolean,
    hasPrevious: Boolean,
    seekBack: Duration,
    skipBackOnResume: Duration?,
    seekForward: Duration,
    onExit: () -> Unit,
    onStartScrub: (forward: Boolean) -> Unit,
    /** Whether left & right on Play/Pause do something: not before the first frame */
    canSeek: () -> Boolean,
    onPlaybackActionClick: (PlaybackAction) -> Unit,
    onClickPlaybackDialogType: (PlaybackDialogType) -> Unit,
    showDebugInfo: Boolean,
    currentPlayback: CurrentPlayback?,
    currentMediaInfo: CurrentMediaInfo,
    currentSegment: MediaSegmentDto?,
    analyticsState: AnalyticsState,
    hasQueue: Boolean,
    openPanel: PlaybackDialogType?,
    modifier: Modifier = Modifier,
    /** Paused, not buffering nor scrubbing: the pause screen may appear */
    paused: Boolean = false,
    /** The pause screen waits again when it changes */
    seekCount: Int = 0,
    showLogos: Boolean = true,
    /** Thumbnail Scrubbing took over: the controls disappear at once, or two timelines would overlap */
    scrubbing: Boolean = false,
    /** A segment can be skipped & the controls are hidden: show the button, with the focus, for a while */
    skipPrompt: Boolean = false,
    onSkipPrompt: () -> Unit = {},
    onSkipPromptTimeout: () -> Unit = {},
    /** The video is on screen. Without it the skip button leaves at once */
    videoShown: Boolean = true,
    /** The video stopped to load: the skip button stays, its time does not run */
    buffering: Boolean = false,
    /** Play/Pause on its own with the controls hidden, & whether it may be on screen */
    loneKey: LonePlayKey = remember { LonePlayKey() },
    loneKeyAllowed: Boolean = false,
    /** Wholphin-Personal: what is left of the sleep timer, & whether its warning shows */
    sleepTimer: StateFlow<SleepTimerState> = remember { MutableStateFlow(SleepTimerState()) },
    sleepNotice: Boolean = false,
    onMoreSleepTime: () -> Unit = {},
    panel: @Composable (PlaybackDialogType, Modifier) -> Unit = { _, _ -> },
) {
    val focus = remember { OverlayFocus() }
    // Height of the timeline & the controls below it, which the panels stay above
    // Until first measured: the timeline with its Play/Pause button, the gap & the keys below
    val defaultBottomHeight =
        with(LocalDensity.current) { (PlayerTheme.PlayButtonSize + 8.dp + PlayerTheme.CapsuleHeight).roundToPx() }
    var bottomHeight by remember { mutableIntStateOf(defaultBottomHeight) }
    var lastPanel by remember { mutableStateOf<PlaybackDialogType?>(null) }
    LaunchedEffect(openPanel) {
        if (openPanel != null) {
            lastPanel = openPanel
        } else {
            // Back to the control which opened the panel
            lastPanel?.let { focus.forPanel(it).tryRequestFocus() }
            lastPanel = null
        }
    }
    // While adjusting the subtitle delay only its panel is shown, so the subtitles can be seen
    val showChrome = openPanel != PlaybackDialogType.SUBTITLE_DELAY
    // What is on top comes from above, what is at the bottom from below, both by the same amount
    var overlayHeight by remember { mutableIntStateOf(0) }
    val fromTop = remember { ControlsMotion { -overlayHeight / CONTROLS_TRAVEL } }
    val fromBottom = remember { ControlsMotion { overlayHeight / CONTROLS_TRAVEL } }

    Box(
        modifier = modifier.onSizeChanged { overlayHeight = it.height },
        contentAlignment = Alignment.BottomCenter,
    ) {
        AnimatedVisibility(
            visible = controllerViewState.controlsVisible && !showDebugInfo && showChrome,
            enter = fadeIn(),
            exit = if (scrubbing) ExitTransition.None else fadeOut(),
            modifier = Modifier.matchParentSize(),
        ) {
            val scrimBrush =
                remember {
                    Brush.verticalGradient(
                        0f to Veil.copy(alpha = .8f),
                        .17f to Veil.copy(alpha = .69f),
                        .4f to Veil.copy(alpha = 0f),
                        .56f to Veil.copy(alpha = 0f),
                        .78f to Veil.copy(alpha = .72f),
                        1f to Veil.copy(alpha = .9f),
                    )
                }
            Box(
                Modifier
                    .fillMaxSize()
                    .background(scrimBrush)
                    .testTag("overlay_scrim"),
            )
        }

        if (!scrubbing) {
            PauseScreen(
                // An open panel, the subtitle delay included, hides it & restarts the wait
                eligible = paused && controllerViewState.controlsVisible && !showDebugInfo && openPanel == null,
                resetKey = seekCount,
                item = item,
                showLogos = showLogos,
                modifier = Modifier.matchParentSize(),
            )
        }

        AnimatedVisibility(
            visible = controllerViewState.controlsVisible,
            // The two parts move on their own
            enter = fadeIn(tween(PlayerTheme.OVERLAY_IN_MS)),
            exit = if (scrubbing) ExitTransition.None else fadeOut(tween(PlayerTheme.OVERLAY_OUT_MS)),
            modifier = Modifier.matchParentSize(),
        ) {
            ControllerContent(
                item = item,
                nextItemType = nextItemType,
                chapters = chapters,
                player = player,
                controllerViewState = controllerViewState,
                focus = focus,
                showPlay = showPlay,
                showClock = showClock,
                sleepTimer = sleepTimer,
                hasNext = hasNext,
                hasPrevious = hasPrevious,
                hasQueue = hasQueue,
                seekBack = seekBack,
                skipBackOnResume = skipBackOnResume,
                seekForward = seekForward,
                onExit = onExit,
                onStartScrub = onStartScrub,
                canSeek = canSeek,
                onPlaybackActionClick = onPlaybackActionClick,
                onClickPlaybackDialogType = onClickPlaybackDialogType,
                showTitle = !showDebugInfo,
                currentPlayback = currentPlayback,
                currentMediaInfo = currentMediaInfo,
                currentSegment = currentSegment,
                openPanel = openPanel,
                onBottomHeight = { bottomHeight = it },
                topModifier =
                    Modifier.animateEnterExit(fromTop.enter, if (scrubbing) ExitTransition.None else fromTop.exit),
                playModifier = Modifier.graphicsLayer { alpha = if (loneKey.onScreen) 0f else 1f },
                bottomModifier =
                    Modifier.animateEnterExit(fromBottom.enter, if (scrubbing) ExitTransition.None else fromBottom.exit),
                modifier = Modifier.alpha(if (showChrome) 1f else 0f),
            )
        }

        // In the place of the key of the controls, which it becomes when they open
        LonePlayButton(
            state = loneKey,
            showPlay = showPlay,
            controlsVisible = controllerViewState.controlsVisible,
            allowed = loneKeyAllowed && !scrubbing,
            focused = openPanel == null,
            motion = fromBottom,
            modifier =
                Modifier
                    .align(AbsoluteAlignment.BottomLeft)
                    .absolutePadding(
                        left = OverlayHorizontalPadding - 6.dp - PlayKeyOverhang,
                        bottom =
                            with(LocalDensity.current) { bottomHeight.toDp() } + PlayerTheme.BottomPadding -
                                PlayerTheme.PlayButtonSize - PlayKeyOverhang,
                    ),
        )

        // Wholphin-Personal: where the skip button is, & above it when both are there
        val skipShown = !scrubbing && currentSegment != null && openPanel == null && (controllerViewState.controlsVisible || skipPrompt)
        // Wholphin-Personal: gone with the focus on it, the controls get it back
        var noticeFocused by remember { mutableStateOf(false) }
        val noticeHadFocus = remember(sleepNotice) { noticeFocused }
        LaunchedEffect(sleepNotice) {
            if (!sleepNotice && noticeHadFocus && controllerViewState.controlsVisible) focus.play.tryRequestFocus()
        }
        if (sleepNotice) {
            val noticeFocus = remember { FocusRequester() }
            val takesFocus = !controllerViewState.controlsVisible && !skipPrompt
            LaunchedEffect(takesFocus) { if (takesFocus) noticeFocus.tryRequestFocus() }
            SleepTimerNotice(
                onMore = {
                    onMoreSleepTime()
                    if (controllerViewState.controlsVisible) {
                        controllerViewState.pulseControls()
                        focus.play.tryRequestFocus()
                    }
                },
                modifier =
                    Modifier
                        .align(Alignment.BottomEnd)
                        .padding(
                            end = PlayerTheme.ScreenPadding,
                            bottom =
                                with(LocalDensity.current) { bottomHeight.toDp() } + PlayerTheme.BottomPadding + 8.dp +
                                    if (skipShown) PlayerTheme.CapsuleHeight + 8.dp else 0.dp,
                        ).testTag("sleep_notice")
                        .focusRequester(noticeFocus)
                        .onFocusChanged { noticeFocused = it.isFocused }
                        .focusProperties {
                            down = if (skipShown) focus.segment else focus.play
                            left = FocusRequester.Cancel
                            right = FocusRequester.Cancel
                        },
            )
        }

        // A single button above the timeline, with or without the controls, so it never moves
        val inControls = controllerViewState.controlsVisible && currentSegment != null && openPanel == null
        var shownSegment by remember { mutableStateOf(currentSegment) }
        if (currentSegment != null) shownSegment = currentSegment
        // Wholphin-Personal: the segment ends with the focus on its button, which goes back to Play/Pause
        var skipFocused by remember { mutableStateOf(false) }
        val skipHadFocus = remember(inControls) { skipFocused }
        LaunchedEffect(inControls) {
            if (!inControls && skipHadFocus && controllerViewState.controlsVisible && openPanel == null) {
                focus.play.tryRequestFocus()
            }
        }
        AnimatedVisibility(
            visible = !scrubbing && (inControls || (skipPrompt && currentSegment != null)),
            enter = fadeIn(tween(SKIP_IN_MS)),
            exit = if (scrubbing || !videoShown) ExitTransition.None else fadeOut(tween(SKIP_OUT_MS)),
            modifier =
                Modifier
                    .align(Alignment.BottomEnd)
                    .padding(
                        end = PlayerTheme.ScreenPadding,
                        bottom =
                            with(LocalDensity.current) { bottomHeight.toDp() } + PlayerTheme.BottomPadding + 8.dp,
                    ),
        ) {
            shownSegment?.let { segment ->
                LaunchedEffect(skipPrompt, segment.id) {
                    if (skipPrompt) focus.segment.tryRequestFocus()
                }
                // The time on screen, which starts again each time the button is offered
                var remainingMs by remember(skipPrompt, segment.id) { mutableLongStateOf(SKIP_PROMPT_MS) }
                LaunchedEffect(skipPrompt, segment.id, buffering) {
                    if (skipPrompt && !buffering) {
                        while (remainingMs > 0) {
                            delay(SKIP_TICK_MS)
                            remainingMs -= SKIP_TICK_MS
                        }
                        onSkipPromptTimeout()
                    }
                }
                SkipButton(
                    type = segment.type,
                    onClick = {
                        if (controllerViewState.controlsVisible) {
                            controllerViewState.pulseControls()
                            player.userSeekTo(segment.endTicks.ticks.inWholeMilliseconds)
                            focus.play.tryRequestFocus()
                        } else {
                            onSkipPrompt()
                        }
                    },
                    modifier =
                        Modifier
                            .testTag("overlay_skip_segment")
                            .focusRequester(focus.segment)
                            .focusProperties {
                                up = focus.exit
                                down = focus.play
                                left = FocusRequester.Cancel
                                right = FocusRequester.Cancel
                            }.onFocusChanged {
                                skipFocused = it.isFocused
                                if (it.isFocused && controllerViewState.controlsVisible) controllerViewState.pulseControls()
                            },
                )
            }
        }

        if (controllerViewState.controlsVisible) {
            Box(
                contentAlignment = Alignment.BottomEnd,
                modifier =
                    Modifier
                        .matchParentSize()
                        .padding(
                            end = PlayerTheme.ScreenPadding,
                            top = PlayerTheme.PanelTopPadding,
                            bottom =
                                with(LocalDensity.current) { bottomHeight.toDp() } +
                                    PlayerTheme.BottomPadding + PlayerTheme.PanelGap,
                        ),
            ) {
                AnimatedContent(
                    targetState = openPanel,
                    label = "panel",
                    contentAlignment = Alignment.BottomEnd,
                    transitionSpec = {
                        (fadeIn(tween(PlayerTheme.PANEL_MS)) + slideInVertically(tween(PlayerTheme.PANEL_MS)) { it / 10 })
                            .togetherWith(
                                fadeOut(tween(PlayerTheme.PANEL_MS)) +
                                    slideOutVertically(tween(PlayerTheme.PANEL_MS)) { it / 10 },
                            )
                    },
                ) { type ->
                    if (type != null) panel(type, Modifier)
                }
            }
        }

        // Debug overlay, below the top row
        AnimatedVisibility(
            visible = showDebugInfo && controllerViewState.controlsVisible,
            enter = fadeIn(tween(PlayerTheme.OVERLAY_IN_MS)) + fromTop.enter,
            exit = fadeOut(tween(PlayerTheme.OVERLAY_OUT_MS)) + fromTop.exit,
            modifier = Modifier.align(Alignment.TopStart),
        ) {
            PlayerDebugInfo(
                analyticsState = analyticsState,
                currentPlayback = currentPlayback,
                modifier =
                    Modifier
                        .padding(start = OverlayHorizontalPadding, top = 96.dp)
                        .heightIn(max = 300.dp)
                        .background(PlayerTheme.Surface, PlayerTheme.PanelShape)
                        .padding(12.dp)
                        .onFocusChanged {
                            if (it.hasFocus) {
                                // If Debug overlay gains focus, do not hide the controls
                                controllerViewState.pulseControls(Long.MAX_VALUE)
                            } else {
                                controllerViewState.pulseControls()
                            }
                        },
            )
        }
    }
}

/** How much larger than its room Play/Pause is, on each side */
private val PlayKeyOverhang = (PlayerTheme.PlayButtonDiameter - PlayerTheme.PlayButtonSize) / 2

/** Focus targets of the controller */
private class OverlayFocus {
    val exit = FocusRequester()
    val play = FocusRequester()
    val segment = FocusRequester()
    val keys = FocusRequester()
    val audio = FocusRequester()
    val subtitles = FocusRequester()
    val chapters = FocusRequester()
    val queue = FocusRequester()
    val settings = FocusRequester()
    val together = FocusRequester()

    /** The key which opens [type] or its parent */
    fun forPanel(type: PlaybackDialogType) =
        when (type) {
            PlaybackDialogType.AUDIO -> audio
            PlaybackDialogType.CAPTIONS -> subtitles
            PlaybackDialogType.CHAPTERS -> chapters
            PlaybackDialogType.QUEUE -> queue
            PlaybackDialogType.TOGETHER -> together
            else -> settings
        }
}

@Composable
private fun ControllerContent(
    item: BaseItem?,
    nextItemType: BaseItemKind?,
    chapters: List<Chapter>,
    player: Player,
    controllerViewState: ControllerViewState,
    focus: OverlayFocus,
    showPlay: Boolean,
    showClock: Boolean,
    sleepTimer: StateFlow<SleepTimerState>,
    hasNext: Boolean,
    hasPrevious: Boolean,
    hasQueue: Boolean,
    seekBack: Duration,
    skipBackOnResume: Duration?,
    seekForward: Duration,
    onExit: () -> Unit,
    onStartScrub: (forward: Boolean) -> Unit,
    /** Whether left & right on Play/Pause do something: not before the first frame */
    canSeek: () -> Boolean,
    onPlaybackActionClick: (PlaybackAction) -> Unit,
    onClickPlaybackDialogType: (PlaybackDialogType) -> Unit,
    showTitle: Boolean,
    currentPlayback: CurrentPlayback?,
    currentMediaInfo: CurrentMediaInfo,
    currentSegment: MediaSegmentDto?,
    openPanel: PlaybackDialogType?,
    onBottomHeight: (Int) -> Unit,
    modifier: Modifier = Modifier,
    topModifier: Modifier = Modifier,
    bottomModifier: Modifier = Modifier,
    playModifier: Modifier = Modifier,
) {
    var positionMs by remember(player) { mutableLongStateOf(player.currentPosition) }
    var bufferedMs by remember(player) { mutableLongStateOf(player.bufferedPosition) }
    var durationMs by remember(player) { mutableLongStateOf(player.duration) }
    val refresh = {
        positionMs = player.currentPosition
        bufferedMs = player.bufferedPosition
        durationMs = player.duration
    }
    LaunchedEffect(player) {
        while (isActive) {
            refresh()
            delay(250L)
        }
    }
    // Every time the controls appear, also before their exit animation has ended, such as after scrubbing
    // A panel opened from the remote takes the focus itself
    val visible = controllerViewState.controlsVisible
    LaunchedEffect(visible) { if (visible && openPanel == null) focus.play.tryRequestFocus() }

    val interact = { controllerViewState.pulseControls() }
    val openDialog = { type: PlaybackDialogType ->
        interact()
        onClickPlaybackDialogType(type)
    }

    Box(
        modifier
            .fillMaxSize()
            .onFocusChanged { if (it.hasFocus) interact() },
    ) {
        TopActions(
            focus = focus,
            hasNext = hasNext,
            nextItemType = nextItemType,
            isPrevious = { hasPrevious && player.currentPosition < player.maxSeekToPreviousPosition },
            positionMs = { positionMs },
            onFocusMoved = interact,
            onExit = onExit,
            onPrevious = {
                interact()
                onPlaybackActionClick(PlaybackAction.Previous)
            },
            onNext = {
                interact()
                onPlaybackActionClick(PlaybackAction.Next)
            },
            modifier =
                Modifier
                    .align(Alignment.TopStart)
                    .then(topModifier)
                    .padding(start = OverlayHorizontalPadding - 10.dp, top = PlayerTheme.TopPadding),
        )

        if (showTitle) {
            TitleInfo(
                // Wholphin-Personal
                item = item?.let { spoilerFree(it) },
                player = player,
                showClock = showClock,
                sleepTimer = sleepTimer,
                modifier =
                    Modifier
                        .align(Alignment.TopEnd)
                        .then(topModifier)
                        .padding(end = OverlayHorizontalPadding, top = PlayerTheme.TopPadding)
                        .widthIn(max = 420.dp),
            )
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier =
                Modifier
                    .align(Alignment.BottomCenter)
                    .then(bottomModifier)
                    .fillMaxWidth()
                    .padding(bottom = PlayerTheme.BottomPadding),
        ) {
            val play by rememberUpdatedState {
                interact()
                if (showPlay) {
                    player.userPlay()
                    skipBackOnResume?.let { player.seekBackOnResume(it) }
                } else {
                    player.userPause()
                }
                Unit
            }
            val currentSeekBack by rememberUpdatedState(seekBack)
            val currentSeekForward by rememberUpdatedState(seekForward)
            val currentStartScrub by rememberUpdatedState(onStartScrub)
            val pressDetector =
                remember(player) {
                    DirectionalPressDetector(
                        onShortPress = { forward ->
                            if (forward) {
                                player.seekForward(currentSeekForward)
                            } else {
                                player.seekBack(currentSeekBack)
                            }
                            refresh()
                        },
                        onLongPress = { currentStartScrub(it) },
                    )
                }
            val currentCanSeek by rememberUpdatedState(canSeek)
            val seekGate = remember(player) { SeekGate { currentCanSeek() } }
            var playFocused by remember { mutableStateOf(false) }
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.onSizeChanged { onBottomHeight(it.height) },
            ) {
                TimelineRow(
                    positionMs = positionMs,
                    durationMs = durationMs,
                    bufferedMs = bufferedMs,
                    // Thicker while Play/Pause has the focus: left & right move it
                    focused = playFocused,
                    modifier = Modifier.padding(horizontal = OverlayHorizontalPadding - 6.dp),
                    barModifier = Modifier.testTag("overlay_seek_bar"),
                    leading = {
                        PlayButton(
                            showPlay = showPlay,
                            onClick = play,
                            modifier =
                                playModifier
                                    .testTag("overlay_play_pause")
                                    .focusRequester(focus.play)
                                    .focusProperties {
                                        up = if (currentSegment != null) focus.segment else focus.exit
                                        down = focus.keys
                                        left = FocusRequester.Cancel
                                        right = FocusRequester.Cancel
                                    }.onFocusChanged {
                                        playFocused = it.isFocused
                                        interact()
                                    }.onPreviewKeyEvent {
                                        val forward = isDpadRight(it)
                                        if (isDpadLeft(it) || forward) {
                                            interact()
                                            if (seekGate.blocks(it)) return@onPreviewKeyEvent true
                                            if (it.type == KeyEventType.KeyDown) {
                                                pressDetector.onKeyDown(forward, it.nativeKeyEvent.repeatCount)
                                            } else if (it.type == KeyEventType.KeyUp) {
                                                pressDetector.onKeyUp(forward)
                                            }
                                            true
                                        } else {
                                            false
                                        }
                                    },
                        )
                    },
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = OverlayHorizontalPadding),
                ) {
                    Box(Modifier.weight(1f)) {
                        TechnicalInfoRow(currentPlayback)
                    }
                    NamedKeys(
                        height = PlayerKeyHeight,
                        keys =
                            panelKeys(
                                chapters = chapters,
                                hasQueue = hasQueue,
                                currentMediaInfo = currentMediaInfo,
                                openPanel = openPanel,
                                focus = focus,
                                openDialog = openDialog,
                                fullSubtitlesOn =
                                    isFullSubtitle(
                                        currentPlayback?.mediaSourceInfo?.mediaStreams,
                                        currentPlayback?.subtitleIndex,
                                    ),
                                onToggleSubtitles = { onPlaybackActionClick(PlaybackAction.ToggleSubtitles) },
                            ),
                        modifier =
                            Modifier
                                .focusRequester(focus.keys)
                                .focusRestorer()
                                .focusGroup(),
                    )
                }
            }
        }
    }
}

/** Exit, restart (or previous item) & next item */
@Composable
private fun TopActions(
    focus: OverlayFocus,
    hasNext: Boolean,
    nextItemType: BaseItemKind?,
    isPrevious: () -> Boolean,
    positionMs: () -> Long,
    onFocusMoved: () -> Unit,
    onExit: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val down = Modifier.focusProperties { this.down = focus.play }
    // Wholphin-Personal: on the last item there is no "Next": if it had the focus, its neighbour takes it
    val restart = remember { FocusRequester() }
    var nextFocused by remember { mutableStateOf(false) }
    val nextHadFocus = remember(hasNext) { nextFocused }
    LaunchedEffect(hasNext) {
        // Twice: a row which restores its focus sends who comes from outside to its own choice
        if (!hasNext && nextHadFocus) repeat(2) { restart.tryRequestFocus() }
    }
    Row(
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier =
            modifier
                .focusRestorer(focus.exit)
                .focusGroup()
                .onFocusChanged { onFocusMoved() },
    ) {
        TopActionButton(
            iconRes = R.drawable.personal_ic_exit,
            label = stringResource(R.string.player_exit),
            onClick = onExit,
            modifier =
                down
                    .focusRequester(focus.exit)
                    .testTag("overlay_exit"),
        )
        // The same button restarts, or goes to the previous item right at the start
        positionMs()
        TopActionButton(
            iconRes = R.drawable.personal_ic_restart,
            label = stringResource(if (isPrevious()) R.string.player_previous else R.string.player_restart),
            onClick = onPrevious,
            modifier = down.focusRequester(restart).testTag("overlay_restart"),
        )
        if (hasNext) {
            TopActionButton(
                iconRes = R.drawable.personal_ic_next,
                label =
                    stringResource(
                        when (nextItemType) {
                            BaseItemKind.EPISODE -> R.string.player_next_episode
                            BaseItemKind.MOVIE -> R.string.player_next_movie
                            else -> R.string.player_next_item
                        },
                    ),
                onClick = onNext,
                modifier = down.onFocusChanged { nextFocused = it.isFocused }.testTag("overlay_next"),
            )
        }
    }
}

/** Title, episode, end time, play method & clock */
@Composable
private fun TitleInfo(
    item: BaseItem?,
    player: Player,
    showClock: Boolean,
    sleepTimer: StateFlow<SleepTimerState>,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    var endTime by remember { mutableStateOf<String?>(null) }
    // Wholphin-Personal: a live channel never ends
    val live = LocalLiveNow.current
    LaunchedEffect(player, context) {
        while (isActive) {
            val duration = player.duration
            val position = player.currentPosition
            endTime =
                if (duration > 0 && position >= 0) {
                    val remaining = ((duration - position) / player.playbackParameters.speed).toLong()
                    formatTime(context, LocalTime.now().plusSeconds(remaining / 1000))
                } else {
                    null
                }
            delay(1000L)
        }
    }
    Column(
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(2.dp),
        modifier = modifier.testTag("overlay_title"),
    ) {
        item?.title?.let {
            Text(
                text = it,
                color = Color.White,
                fontSize = AppText.Heading,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        // Episode numbering & name, or year & duration
        val details =
            if (item?.type == BaseItemKind.EPISODE) {
                item.subtitleLong
            } else {
                listOfNotNull(
                    item?.data?.productionYear?.toString(),
                    item
                        ?.data
                        ?.runTimeTicks
                        ?.ticks
                        ?.let { resources.inWords(it) },
                ).joinToString(DATA_SEPARATOR).ifBlank { null }
            }
        // Wholphin-Personal: what is on air
        val onAir =
            live?.let { now ->
                listOfNotNull(
                    now.program,
                    now.start?.let { start -> now.end?.let { end -> "${formatTime(context, start)} - ${formatTime(context, end)}" } },
                ).joinToString(DATA_SEPARATOR).ifBlank { null }
            }
        (onAir ?: details)?.let {
            Text(
                text = it,
                color = Color.White,
                fontSize = AppText.Body,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val secondary = Color.White.copy(alpha = .7f)
            endTime?.takeIf { live == null }?.let {
                Text(text = stringResource(R.string.ends_at, it), color = secondary, fontSize = AppText.Note)
            }
            LocalTogether.current?.state?.collectAsState()?.value?.group?.let {
                GroupCount(it.members.size)
            }
            if (showClock) {
                val now by LocalClock.current.timeString
                Text(text = now, color = secondary, fontSize = AppText.Note)
            }
            SleepTimeLeft(sleepTimer, secondary)
        }
    }
}

/** Wholphin-Personal: on its own, so only this is drawn again as the time passes */
@Composable
private fun SleepTimeLeft(
    sleepTimer: StateFlow<SleepTimerState>,
    color: Color,
) {
    val state by sleepTimer.collectAsState()
    state.secondsShown?.let {
        Text(
            text = stringResource(R.string.personal_sleep_timer) + " " + sleepTimeLeft(it),
            color = color,
            fontSize = AppText.Note,
            modifier = Modifier.testTag("overlay_sleep_left"),
        )
    }
}

/** The keys of the panels, only those with something to offer */
@Composable
private fun panelKeys(
    chapters: List<Chapter>,
    hasQueue: Boolean,
    currentMediaInfo: CurrentMediaInfo,
    openPanel: PlaybackDialogType?,
    focus: OverlayFocus,
    openDialog: (PlaybackDialogType) -> Unit,
    fullSubtitlesOn: Boolean,
    onToggleSubtitles: () -> Unit,
): List<ActionKey> {
    val up = Modifier.focusProperties { this.up = focus.play }

    @Composable
    fun control(
        type: PlaybackDialogType,
        icon: Int,
        label: Int,
        testTag: String,
    ) = ActionKey(
        icon = icon,
        label = stringResource(label),
        testTag = testTag,
        modifier = up.focusRequester(focus.forPanel(type)),
        open = openPanel != null && focus.forPanel(openPanel) === focus.forPanel(type),
        onClick = { openDialog(type) },
    )
    // Wholphin-Personal: only while in a group
    val inGroup =
        LocalTogether.current
            ?.state
            ?.collectAsState()
            ?.value
            ?.group != null
    return buildList {
        if (inGroup) {
            add(control(PlaybackDialogType.TOGETHER, R.drawable.personal_ic_together, R.string.personal_together_short, "overlay_together"))
        }
        if (currentMediaInfo.audioStreams.isNotEmpty()) {
            add(control(PlaybackDialogType.AUDIO, R.drawable.personal_ic_audio, R.string.audio, "overlay_audio"))
        }
        // Always offered: besides choosing a track, subtitles can be searched & downloaded.
        // Held, or with ☰, it turns the full ones on & off
        val subtitles =
            control(
                PlaybackDialogType.CAPTIONS,
                R.drawable.personal_ic_subtitles,
                R.string.subtitles,
                "overlay_subtitles",
            )
        add(
            subtitles.copy(
                active = fullSubtitlesOn,
                activeIcon = R.drawable.personal_ic_subtitles_filled,
                onLongClick = onToggleSubtitles,
                modifier =
                    subtitles.modifier.onKeyEvent {
                        if (it.key != Key.Menu) return@onKeyEvent false
                        // Held, it acts once
                        if (it.type == KeyEventType.KeyDown && it.nativeKeyEvent.repeatCount == 0) onToggleSubtitles()
                        true
                    },
            ),
        )
        if (chapters.isNotEmpty()) {
            add(control(PlaybackDialogType.CHAPTERS, R.drawable.personal_ic_chapters, R.string.chapters, "overlay_chapters"))
        }
        if (hasQueue) {
            add(control(PlaybackDialogType.QUEUE, R.drawable.personal_ic_queue, R.string.queue, "overlay_queue"))
        }
        add(control(PlaybackDialogType.SETTINGS, R.drawable.personal_ic_settings, R.string.settings, "overlay_settings"))
    }.mapIndexed { index, key ->
        // Nothing is on the left of the first key: the focus would jump elsewhere
        if (index == 0) key.copy(modifier = key.modifier.focusProperties { left = FocusRequester.Cancel }) else key
    }
}
