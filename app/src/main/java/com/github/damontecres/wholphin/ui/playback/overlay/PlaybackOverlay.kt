package com.github.damontecres.wholphin.ui.playback.overlay

/*
 * Wholphin-Personal: redesigned playback overlay, see docs/PLAYBACK_UI.md
 */

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.data.model.Chapter
import com.github.damontecres.wholphin.data.model.PlaylistItem
import com.github.damontecres.wholphin.ui.AppColors
import com.github.damontecres.wholphin.ui.LocalImageUrlService
import com.github.damontecres.wholphin.ui.formatTime
import com.github.damontecres.wholphin.ui.isNotNullOrBlank
import com.github.damontecres.wholphin.ui.playback.AnalyticsState
import com.github.damontecres.wholphin.ui.playback.ControllerViewState
import com.github.damontecres.wholphin.ui.playback.CurrentMediaInfo
import com.github.damontecres.wholphin.ui.playback.CurrentPlayback
import com.github.damontecres.wholphin.ui.playback.PlaybackDialogType
import com.github.damontecres.wholphin.ui.playback.isBackKey
import com.github.damontecres.wholphin.ui.playback.isDpadLeft
import com.github.damontecres.wholphin.ui.playback.isDpadRight
import com.github.damontecres.wholphin.ui.playback.isEnterKey
import com.github.damontecres.wholphin.ui.playback.personal.CapsuleControl
import com.github.damontecres.wholphin.ui.playback.personal.CircleButton
import com.github.damontecres.wholphin.ui.playback.personal.ControlsCapsule
import com.github.damontecres.wholphin.ui.playback.personal.DirectionalPressDetector
import com.github.damontecres.wholphin.ui.playback.personal.OptionPill
import com.github.damontecres.wholphin.ui.playback.personal.OverlayHorizontalPadding
import com.github.damontecres.wholphin.ui.playback.personal.PlayButton
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import com.github.damontecres.wholphin.ui.playback.personal.TechnicalInfoRow
import com.github.damontecres.wholphin.ui.playback.personal.TimelineRow
import com.github.damontecres.wholphin.ui.playback.personal.TopActionButton
import com.github.damontecres.wholphin.ui.seekBack
import com.github.damontecres.wholphin.ui.seekForward
import com.github.damontecres.wholphin.ui.skipStringRes
import com.github.damontecres.wholphin.ui.tryRequestFocus
import com.github.damontecres.wholphin.ui.util.LocalClock
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.ImageType
import org.jellyfin.sdk.model.api.MediaSegmentDto
import org.jellyfin.sdk.model.extensions.ticks
import java.time.LocalTime
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

/**
 * The overlay during playback: actions & title on top, timeline & options at the bottom
 *
 * Not composed at all while Up Next or Thumbnail Scrubbing are shown, so it cannot take their input.
 */
@Composable
fun PlaybackOverlay(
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
    panel: @Composable (PlaybackDialogType, Modifier) -> Unit = { _, _ -> },
) {
    val focus = remember { OverlayFocus() }
    // Height of the timeline & the controls below it, which the panels stay above
    var bottomHeight by remember { mutableIntStateOf(0) }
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

    Box(
        modifier = modifier,
        contentAlignment = Alignment.BottomCenter,
    ) {
        AnimatedVisibility(
            visible = controllerViewState.controlsVisible && !showDebugInfo && showChrome,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.matchParentSize(),
        ) {
            val scrimBrush =
                remember {
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = .75f),
                        .3f to Color.Transparent,
                        .5f to Color.Transparent,
                        1f to Color.Black.copy(alpha = .9f),
                    )
                }
            Box(
                Modifier
                    .fillMaxSize()
                    .background(scrimBrush)
                    .testTag("overlay_scrim"),
            )
        }

        AnimatedVisibility(
            visible = controllerViewState.controlsVisible,
            enter =
                fadeIn(tween(PlayerTheme.OVERLAY_IN_MS)) +
                    slideInVertically(tween(PlayerTheme.OVERLAY_IN_MS)) { it / 12 },
            exit =
                fadeOut(tween(PlayerTheme.OVERLAY_OUT_MS)) +
                    slideOutVertically(tween(PlayerTheme.OVERLAY_OUT_MS)) { it / 12 },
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
                hasNext = hasNext,
                hasPrevious = hasPrevious,
                hasQueue = hasQueue,
                seekBack = seekBack,
                skipBackOnResume = skipBackOnResume,
                seekForward = seekForward,
                onExit = onExit,
                onStartScrub = onStartScrub,
                onPlaybackActionClick = onPlaybackActionClick,
                onClickPlaybackDialogType = onClickPlaybackDialogType,
                showTitle = !showDebugInfo,
                currentPlayback = currentPlayback,
                currentMediaInfo = currentMediaInfo,
                currentSegment = currentSegment,
                openPanel = openPanel,
                onBottomHeight = { bottomHeight = it },
                modifier = Modifier.alpha(if (showChrome) 1f else 0f),
            )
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
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.TopStart),
        ) {
            PlaybackDebugOverlay(
                analyticsState = analyticsState,
                currentPlayback = currentPlayback,
                modifier =
                    Modifier
                        .padding(start = OverlayHorizontalPadding, top = 96.dp)
                        .heightIn(max = 260.dp)
                        .background(AppColors.TransparentBlack50)
                        .padding(8.dp)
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

/** Focus targets of the controller */
private class OverlayFocus {
    val exit = FocusRequester()
    val timeline = FocusRequester()
    val play = FocusRequester()
    val segment = FocusRequester()
    val capsule = FocusRequester()
    val audio = FocusRequester()
    val subtitles = FocusRequester()
    val chapters = FocusRequester()
    val queue = FocusRequester()
    val settings = FocusRequester()

    /** The capsule control which opens [type] or its parent */
    fun forPanel(type: PlaybackDialogType) =
        when (type) {
            PlaybackDialogType.AUDIO -> audio
            PlaybackDialogType.CAPTIONS -> subtitles
            PlaybackDialogType.CHAPTERS -> chapters
            PlaybackDialogType.QUEUE -> queue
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
    hasNext: Boolean,
    hasPrevious: Boolean,
    hasQueue: Boolean,
    seekBack: Duration,
    skipBackOnResume: Duration?,
    seekForward: Duration,
    onExit: () -> Unit,
    onStartScrub: (forward: Boolean) -> Unit,
    onPlaybackActionClick: (PlaybackAction) -> Unit,
    onClickPlaybackDialogType: (PlaybackDialogType) -> Unit,
    showTitle: Boolean,
    currentPlayback: CurrentPlayback?,
    currentMediaInfo: CurrentMediaInfo,
    currentSegment: MediaSegmentDto?,
    openPanel: PlaybackDialogType?,
    onBottomHeight: (Int) -> Unit,
    modifier: Modifier = Modifier,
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
    // A panel opened from the remote takes the focus itself
    LaunchedEffect(Unit) { if (openPanel == null) focus.timeline.tryRequestFocus() }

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
                    .padding(start = OverlayHorizontalPadding - 10.dp, top = PlayerTheme.TopPadding),
        )

        if (showTitle) {
            TitleInfo(
                item = item,
                player = player,
                showClock = showClock,
                modifier =
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(end = OverlayHorizontalPadding, top = PlayerTheme.TopPadding)
                        .widthIn(max = 420.dp),
            )
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier =
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(bottom = PlayerTheme.BottomPadding),
        ) {
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = OverlayHorizontalPadding),
            ) {
                // Netflix shows the logo of the content while paused
                val logoImageUrl = LocalImageUrlService.current.rememberImageUrl(item, ImageType.LOGO)
                if (showPlay && logoImageUrl.isNotNullOrBlank()) {
                    AsyncImage(
                        model = logoImageUrl,
                        contentDescription = item?.title,
                        alignment = Alignment.BottomStart,
                        modifier = Modifier.size(width = 260.dp, height = 90.dp),
                    )
                } else {
                    Box(Modifier.size(0.dp))
                }
                if (currentSegment != null && openPanel == null) {
                    OptionPill(
                        text = stringResource(currentSegment.type.skipStringRes),
                        onClick = {
                            interact()
                            player.seekTo(currentSegment.endTicks.ticks.inWholeMilliseconds)
                            focus.timeline.tryRequestFocus()
                        },
                        modifier =
                            Modifier
                                .testTag("overlay_skip_segment")
                                .focusRequester(focus.segment)
                                .focusProperties {
                                    up = focus.exit
                                    down = focus.timeline
                                },
                    )
                }
            }

            val play by rememberUpdatedState {
                interact()
                if (showPlay) {
                    player.play()
                    skipBackOnResume?.let { player.seekBack(it) }
                } else {
                    player.pause()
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
            var timelineFocused by remember { mutableStateOf(false) }
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.onSizeChanged { onBottomHeight(it.height) },
            ) {
                TimelineRow(
                    positionMs = positionMs,
                    durationMs = durationMs,
                    bufferedMs = bufferedMs,
                    focused = timelineFocused,
                    modifier = Modifier.padding(horizontal = OverlayHorizontalPadding - 6.dp),
                    barModifier =
                        Modifier
                            .testTag("overlay_seek_bar")
                            .focusRequester(focus.timeline)
                            .focusProperties {
                                up = if (currentSegment != null) focus.segment else focus.exit
                                down = focus.capsule
                                left = FocusRequester.Cancel
                                right = FocusRequester.Cancel
                            }.onFocusChanged {
                                timelineFocused = it.isFocused
                                interact()
                            }.onPreviewKeyEvent {
                                val forward = isDpadRight(it)
                                if (isDpadLeft(it) || forward) {
                                    interact()
                                    if (it.type == KeyEventType.KeyDown) {
                                        pressDetector.onKeyDown(forward, it.nativeKeyEvent.repeatCount)
                                    } else if (it.type == KeyEventType.KeyUp) {
                                        pressDetector.onKeyUp(forward)
                                    }
                                    true
                                } else if (isEnterKey(it)) {
                                    if (it.type == KeyEventType.KeyUp) play()
                                    true
                                } else {
                                    false
                                }
                            }.focusable(),
                    leading = {
                        PlayButton(
                            showPlay = showPlay,
                            onClick = play,
                            modifier =
                                Modifier
                                    .testTag("overlay_play_pause")
                                    .focusRequester(focus.play)
                                    .focusProperties {
                                        up = if (currentSegment != null) focus.segment else focus.exit
                                        down = focus.capsule
                                        right = focus.timeline
                                        left = FocusRequester.Cancel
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
                    ControlsCapsule(
                        controls =
                            capsuleControls(
                                chapters = chapters,
                                hasQueue = hasQueue,
                                currentPlayback = currentPlayback,
                                currentMediaInfo = currentMediaInfo,
                                openPanel = openPanel,
                                focus = focus,
                                openDialog = openDialog,
                            ),
                        modifier =
                            Modifier
                                .focusRequester(focus.capsule)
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
    val down = Modifier.focusProperties { this.down = focus.timeline }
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
            modifier = down.testTag("overlay_restart"),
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
                modifier = down.testTag("overlay_next"),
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
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var endTime by remember { mutableStateOf<String?>(null) }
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
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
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
                        ?.inWholeMinutes
                        ?.minutes
                        ?.toString(),
                ).joinToString(" · ").ifBlank { null }
            }
        details?.let {
            Text(
                text = it,
                color = Color.White,
                fontSize = 15.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val secondary = Color.White.copy(alpha = .7f)
            endTime?.let {
                Text(text = stringResource(R.string.ends_at, it), color = secondary, fontSize = 13.sp)
            }
            if (showClock) {
                val now by LocalClock.current.timeString
                Text(text = now, color = secondary, fontSize = 13.sp)
            }
        }
    }
}

/** The controls of the capsule, only those with something to offer */
@Composable
private fun capsuleControls(
    chapters: List<Chapter>,
    hasQueue: Boolean,
    currentPlayback: CurrentPlayback?,
    currentMediaInfo: CurrentMediaInfo,
    openPanel: PlaybackDialogType?,
    focus: OverlayFocus,
    openDialog: (PlaybackDialogType) -> Unit,
): List<CapsuleControl> {
    val up = Modifier.focusProperties { this.up = focus.timeline }

    @Composable
    fun control(
        type: PlaybackDialogType,
        icon: Int,
        label: Int,
        testTag: String,
        active: Boolean = false,
    ) = CapsuleControl(
        icon = icon,
        label = stringResource(label),
        testTag = testTag,
        modifier = up.focusRequester(focus.forPanel(type)),
        active = active,
        open = openPanel != null && focus.forPanel(openPanel) === focus.forPanel(type),
        onClick = { openDialog(type) },
    )
    return buildList {
        if (currentMediaInfo.audioStreams.isNotEmpty()) {
            add(control(PlaybackDialogType.AUDIO, R.drawable.personal_ic_audio, R.string.audio, "overlay_audio"))
        }
        // Always offered: besides choosing a track, subtitles can be searched & downloaded
        add(
            control(
                PlaybackDialogType.CAPTIONS,
                R.drawable.personal_ic_subtitles,
                R.string.subtitles,
                "overlay_subtitles",
                active = currentPlayback?.subtitleIndexEnabled == true,
            ),
        )
        if (chapters.isNotEmpty()) {
            add(control(PlaybackDialogType.CHAPTERS, R.drawable.personal_ic_chapters, R.string.chapters, "overlay_chapters"))
        }
        if (hasQueue) {
            add(control(PlaybackDialogType.QUEUE, R.drawable.personal_ic_queue, R.string.queue, "overlay_queue"))
        }
        add(control(PlaybackDialogType.SETTINGS, R.drawable.personal_ic_settings, R.string.settings, "overlay_settings"))
    }
}
