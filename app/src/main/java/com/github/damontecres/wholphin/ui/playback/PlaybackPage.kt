package com.github.damontecres.wholphin.ui.playback

import android.view.Gravity
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.children
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.media3.common.Player
import androidx.media3.common.listenTo
import androidx.media3.common.util.UnstableApi
import androidx.media3.common.util.Util
import androidx.media3.ui.SubtitleView
import androidx.media3.ui.compose.PlayerSurface
import androidx.media3.ui.compose.SURFACE_TYPE_SURFACE_VIEW
import androidx.media3.ui.compose.modifiers.resizeWithContentScale
import androidx.media3.ui.compose.state.rememberPresentationState
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.data.model.PlaylistItem
import com.github.damontecres.wholphin.mpv.MpvPlayer
import com.github.damontecres.wholphin.preferences.AssPlaybackMode
import com.github.damontecres.wholphin.preferences.DpadSeekMode
import com.github.damontecres.wholphin.preferences.PlayerBackend
import com.github.damontecres.wholphin.preferences.UserPreferences
import com.github.damontecres.wholphin.preferences.skipBackOnResume
import com.github.damontecres.wholphin.services.personal.together.groupHold
import com.github.damontecres.wholphin.services.personal.together.groupRelease
import com.github.damontecres.wholphin.services.personal.together.inGroup
import com.github.damontecres.wholphin.services.personal.together.userPause
import com.github.damontecres.wholphin.services.personal.together.userPlay
import com.github.damontecres.wholphin.services.personal.together.userPlayPause
import com.github.damontecres.wholphin.services.personal.together.userSeekTo
import com.github.damontecres.wholphin.ui.AspectRatios
import com.github.damontecres.wholphin.ui.LocalImageUrlService
import com.github.damontecres.wholphin.ui.formatDuration
import com.github.damontecres.wholphin.ui.formatTime
import com.github.damontecres.wholphin.ui.nav.Destination
import com.github.damontecres.wholphin.ui.playback.overlay.PlaybackAction
import com.github.damontecres.wholphin.ui.playback.overlay.PlaybackOverlay
import com.github.damontecres.wholphin.ui.playback.personal.CinematicExpand
import com.github.damontecres.wholphin.ui.playback.personal.CrossfadeRequest
import com.github.damontecres.wholphin.ui.playback.personal.DpadSeekPreview
import com.github.damontecres.wholphin.ui.playback.personal.ExpandRequest
import com.github.damontecres.wholphin.ui.playback.personal.FilmCrossfade
import com.github.damontecres.wholphin.ui.playback.personal.LOADING_DELAY_MS
import com.github.damontecres.wholphin.ui.playback.personal.LoadingWait
import com.github.damontecres.wholphin.ui.playback.personal.LonePlayKey
import com.github.damontecres.wholphin.ui.playback.personal.PanelData
import com.github.damontecres.wholphin.ui.playback.personal.PlayerError
import com.github.damontecres.wholphin.ui.playback.personal.PlayerLoading
import com.github.damontecres.wholphin.ui.playback.personal.PlayerPanelContent
import com.github.damontecres.wholphin.ui.playback.personal.PlayerSpinner
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import com.github.damontecres.wholphin.ui.playback.personal.ScrubKeyHandler
import com.github.damontecres.wholphin.ui.playback.personal.ScrubOverlay
import com.github.damontecres.wholphin.ui.playback.personal.ScrubState
import com.github.damontecres.wholphin.ui.playback.personal.SeekGate
import com.github.damontecres.wholphin.ui.playback.personal.SkipFade
import com.github.damontecres.wholphin.ui.playback.personal.SkipSeconds
import com.github.damontecres.wholphin.ui.playback.personal.SubtitleSearchPanel
import com.github.damontecres.wholphin.ui.playback.personal.copyVideoFrame
import com.github.damontecres.wholphin.ui.playback.personal.isMediaSeek
import com.github.damontecres.wholphin.ui.playback.personal.isSeek
import com.github.damontecres.wholphin.ui.playback.personal.jumpTo
import com.github.damontecres.wholphin.ui.playback.personal.rememberTrickplaySheets
import com.github.damontecres.wholphin.ui.playback.personal.scrubStepMs
import com.github.damontecres.wholphin.ui.playback.personal.seekPreviewLift
import com.github.damontecres.wholphin.ui.playback.personal.trickplaySheets
import com.github.damontecres.wholphin.ui.preferences.subtitle.SubtitleSettings.applyTo
import com.github.damontecres.wholphin.ui.preferences.subtitle.SubtitleSettings.calculateEdgeSize
import com.github.damontecres.wholphin.ui.redesign.livetv.LocalLiveNow
import com.github.damontecres.wholphin.ui.redesign.livetv.rememberLiveNow
import com.github.damontecres.wholphin.ui.redesign.together.LocalTogether
import com.github.damontecres.wholphin.ui.redesign.together.TogetherLayer
import com.github.damontecres.wholphin.ui.seasonEpisode
import com.github.damontecres.wholphin.ui.seekBack
import com.github.damontecres.wholphin.ui.tryRequestFocus
import com.github.damontecres.wholphin.ui.util.LocalClock
import com.github.damontecres.wholphin.ui.util.LocalSpoilers
import com.github.damontecres.wholphin.ui.util.StreamFormatting
import com.github.damontecres.wholphin.ui.util.spoilerFree
import com.github.damontecres.wholphin.util.ExceptionHandler
import com.github.damontecres.wholphin.util.LoadingState
import com.github.damontecres.wholphin.util.Media3SubtitleOverride
import io.github.peerless2012.ass.media.widget.AssSubtitleView
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.ImageType
import org.jellyfin.sdk.model.api.MediaStreamType
import org.jellyfin.sdk.model.extensions.ticks
import timber.log.Timber
import java.util.UUID
import kotlin.math.ceil
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.toJavaDuration

/**
 * The actual playback page which shows media & playback controls
 */
@OptIn(UnstableApi::class)
@Composable
fun PlaybackPage(
    preferences: UserPreferences,
    destination: Destination,
    modifier: Modifier = Modifier,
    viewModel: PlaybackViewModel =
        hiltViewModel<PlaybackViewModel, PlaybackViewModel.Factory>(
            creationCallback = { it.create(destination) },
        ),
) {
    LifecycleStartEffect(destination) {
        onStopOrDispose {
            viewModel.release()
        }
    }
    val state by viewModel.state.collectAsState()
    // Shared by the loading screens of the start, so the ring does not wait twice
    val loadingWait = remember { LoadingWait() }
    when (val st = state.loading) {
        is LoadingState.Error -> {
            PlayerError(st.message, st.exception, modifier)
        }

        LoadingState.Pending,
        LoadingState.Loading,
        -> {
            PlayerLoading(
                // Otherwise they go to the media session, which may already be there
                modifier.background(Color.Black).onPreviewKeyEvent(::isSeek),
                wait = loadingWait,
                focusEnabled = true,
            )
        }

        LoadingState.Success -> {
            val playerState by viewModel.currentPlayer.collectAsState()
            // Wholphin-Personal: on a live channel the player says what is on air
            val liveNow = rememberLiveNow(state.currentPlayback?.item)
            CompositionLocalProvider(LocalLiveNow provides liveNow, LocalTogether provides viewModel.together) {
                PlaybackPageContent(
                    playerInstance = playerState!!,
                    preferences = preferences,
                    destination = destination,
                    viewModel = viewModel,
                    modifier = modifier,
                    loadingWait = loadingWait,
                )
            }
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
fun PlaybackPageContent(
    playerInstance: PlayerInstance,
    preferences: UserPreferences,
    destination: Destination,
    modifier: Modifier = Modifier,
    viewModel: PlaybackViewModel,
    loadingWait: LoadingWait = remember { LoadingWait() },
) {
    val state by viewModel.state.collectAsState()
    val subtitleSearchState by viewModel.subtitleSearchState.collectAsState()
    val player = playerInstance.player
    val playerBackend = playerInstance.backend

    val prefs = preferences.appPreferences.playbackPreferences
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    LaunchedEffect(density) { viewModel.updateDensity(density) }
    val userDto by viewModel.currentUserDto.collectAsState()

    var showDebugInfo by remember { mutableStateOf(prefs.showDebugInfo) }

    var playbackDialog by remember { mutableStateOf<PlaybackDialogType?>(null) }

    var contentScale by remember(playerBackend) {
        mutableStateOf(
            if (playerBackend == PlayerBackend.MPV) {
                ContentScale.FillBounds
            } else {
                prefs.globalContentScale.scale
            },
        )
    }
    var playbackSpeed by remember { mutableFloatStateOf(1.0f) }
    LaunchedEffect(playbackSpeed) { player.setPlaybackSpeed(playbackSpeed) }
    // Wholphin-Personal: in a group the speed belongs to the synchronization
    val withGroup =
        LocalTogether.current
            ?.state
            ?.collectAsState()
            ?.value
            ?.group != null
    LaunchedEffect(withGroup) { if (withGroup) playbackSpeed = 1f }

    LaunchedEffect(state.currentPlayback?.subtitleDelay) {
        (player as? MpvPlayer)?.subtitleDelay =
            state.currentPlayback?.subtitleDelay ?: Duration.ZERO
    }

    val presentationState = rememberPresentationState(player, false)
    val playbackState by rememberPlayerState(player)
    var showBuffering by remember { mutableStateOf(false) }
    LaunchedEffect(playbackState) {
        if (playbackState == PlayerState.BUFFERING) {
            // Delay before showing the loading indicator
            // So if buffering is quick, the UI won't flash
            delay(LOADING_DELAY_MS)
            showBuffering = true
        } else {
            showBuffering = false
        }
    }
    LaunchedEffect(presentationState.coverSurface) {
        // The next wait starts from zero
        if (!presentationState.coverSurface) loadingWait.elapsedMs = 0L
    }
    val scaledModifier =
        Modifier.resizeWithContentScale(contentScale, presentationState.videoSizeDp)
    val focusRequester = remember { FocusRequester() }

    val controllerViewState = remember { viewModel.controllerViewState }

    var skipIndicatorDuration by remember { mutableLongStateOf(0L) }
    val skipFade = remember(skipIndicatorDuration == 0L) { SkipFade() }
    LaunchedEffect(controllerViewState.controlsVisible) {
        // If controller shows/hides, immediately cancel the skip indicator
        skipIndicatorDuration = 0L
    }

    // Accumulates consecutive short presses in the same direction
    val updateSkipIndicator = { delta: Long ->
        if ((skipIndicatorDuration > 0 && delta < 0) || (skipIndicatorDuration < 0 && delta > 0)) {
            skipIndicatorDuration = 0L
        }
        skipIndicatorDuration += delta
    }

    // Wholphin-Personal: interaction modes, see personal/docs/PLAYBACK_UI.md
    val scrubState = remember(player) { ScrubState() }
    // Paused frame without anything drawn over it, after pressing Back while paused
    var cleanFrame by remember { mutableStateOf(false) }
    var playWhenReady by remember(player) { mutableStateOf(player.playWhenReady) }
    LaunchedEffect(player) {
        playWhenReady = player.playWhenReady
        player.listenTo(Player.EVENT_PLAY_WHEN_READY_CHANGED) {
            playWhenReady = player.playWhenReady
        }
    }
    // The icon of Play/Pause. Written by the presses too, so it is right before anything is drawn
    var showPlay by remember(player) { mutableStateOf(Util.shouldShowPlayButton(player)) }
    LaunchedEffect(player) {
        showPlay = Util.shouldShowPlayButton(player)
        player.listenTo(
            Player.EVENT_PLAY_WHEN_READY_CHANGED,
            Player.EVENT_PLAYBACK_STATE_CHANGED,
            Player.EVENT_PLAYBACK_SUPPRESSION_REASON_CHANGED,
        ) {
            showPlay = Util.shouldShowPlayButton(player)
        }
    }
    // Play/Pause on its own, only after a press with the controls hidden
    val loneKey = remember(player) { LonePlayKey() }
    LaunchedEffect(skipIndicatorDuration == 0L) {
        // The seconds, & the timeline which may come with them, take its place
        if (skipIndicatorDuration != 0L && !controllerViewState.controlsVisible) loneKey.hide()
    }
    val showLoneKey = {
        skipIndicatorDuration = 0L
        loneKey.show()
    }
    // Play or Pause of the remote: the media session acts on them, shortly after. True is to play
    var mediaKey by remember(player) { mutableStateOf<Pair<Int, Boolean>?>(null) }
    val latestMediaKeyAllowed = remember { mutableStateOf(false) }
    LaunchedEffect(mediaKey) {
        mediaKey?.let { (_, play) ->
            withTimeoutOrNull(MEDIA_KEY_MS) { snapshotFlow { playWhenReady }.first { it == play } }
            if (latestMediaKeyAllowed.value && !controllerViewState.controlsVisible) showLoneKey()
        }
    }
    // Any jump in the video restarts the wait of the pause screen
    var seekCount by remember(player) { mutableIntStateOf(0) }
    LaunchedEffect(player) {
        player.listenTo(Player.EVENT_POSITION_DISCONTINUITY) { seekCount++ }
    }
    // Wholphin-Personal: the trickplay sheets are loaded as soon as the controls appear, before any scrubbing
    val trickplayInfo = state.currentMediaInfo.trickPlayInfo
    var controlsPositionMs by remember(player) { mutableLongStateOf(player.currentPosition) }
    LaunchedEffect(player, controllerViewState.controlsVisible) {
        while (controllerViewState.controlsVisible) {
            controlsPositionMs = player.currentPosition
            delay(500)
        }
    }
    // Left or right just pressed with the controls hidden: where it started & the direction
    var skipKey by remember(player) { mutableStateOf<Pair<Long, Boolean>?>(null) }
    // Where the short presses of left & right are arriving, shown according to the D-Pad seek mode
    val dpadSeekMode = preferences.appPreferences.playbackPreferences.dpadSeekMode
    var dpadTargetMs by remember(player, state.currentPlayback?.item?.id) { mutableStateOf<Long?>(null) }
    LaunchedEffect(controllerViewState.controlsVisible, skipIndicatorDuration == 0L) {
        if (controllerViewState.controlsVisible || skipIndicatorDuration == 0L) dpadTargetMs = null
    }
    val trickplayBitmaps =
        rememberTrickplaySheets(
            key = state.currentPlayback?.item?.id to trickplayInfo,
            sheets = {
                val step = scrubStepMs(trickplayInfo)
                when {
                    trickplayInfo == null -> {
                        emptyList()
                    }

                    scrubState.isActive -> {
                        trickplaySheets(scrubState.previewPositionMs, step, scrubState.forward, trickplayInfo)
                    }

                    controllerViewState.controlsVisible -> {
                        trickplaySheets(controlsPositionMs, step, forward = true, trickplayInfo)
                    }

                    dpadSeekMode == DpadSeekMode.SEEKBAR_TRICKPLAY && dpadTargetMs != null -> {
                        trickplaySheets(dpadTargetMs ?: 0L, step, skipIndicatorDuration >= 0, trickplayInfo)
                    }

                    else -> {
                        skipKey
                            ?.let { (position, forward) -> trickplaySheets(position, step, forward, trickplayInfo) }
                            .orEmpty()
                    }
                }
            },
            urlFor = viewModel::getTrickplayUrl,
        )
    val upNext = state.nextUp != null
    val nextUpFocusRequester = remember { FocusRequester() }

    // Back must not leave the filmstrip fading out over the controls coming back
    var scrubCancels by remember { mutableIntStateOf(0) }
    val startScrub = { forward: Boolean ->
        val started =
            state.nextUp == null &&
                scrubState.start(
                    positionMs = player.currentPosition,
                    durationMs = player.duration,
                    stepMs = scrubStepMs(state.currentMediaInfo.trickPlayInfo),
                    forward = forward,
                    wasPlaying = player.playWhenReady,
                    controlsWereVisible = controllerViewState.controlsVisible,
                )
        if (started) {
            // Its release goes to the scrubbing keys
            skipKey = null
            // In a group the others go on while this TV chooses
            if (!player.groupHold()) player.pause()
            skipIndicatorDuration = 0L
            cleanFrame = false
            controllerViewState.hideControls()
            focusRequester.tryRequestFocus()
        }
    }
    val confirmScrub = {
        // Confirmed while a direction is still held: the closest preview
        scrubState.release()
        val target = scrubState.previewPositionMs
        scrubState.finish()
        player.jumpTo(target)
        player.userPlay()
        focusRequester.tryRequestFocus()
        Unit
    }
    val cancelScrub = {
        scrubCancels++
        scrubState.finish()
        if (!player.groupRelease() && scrubState.wasPlaying) player.play()
        if (scrubState.controlsWereVisible) controllerViewState.showControls()
        focusRequester.tryRequestFocus()
        Unit
    }
    val scrubKeys = remember(scrubState) { ScrubKeyHandler(scrubState, confirmScrub, cancelScrub) }

    val onOk = {
        val oneClickPause = preferences.appPreferences.playbackPreferences.oneClickPause
        if (loneKey.onScreen || oneClickPause) {
            val play = Util.shouldShowPlayButton(player)
            player.userPlayPause()
            if (play && !player.inGroup) {
                preferences.appPreferences.playbackPreferences.skipBackOnResume
                    ?.let { player.seekBack(it) }
            }
            showPlay = !play
            showLoneKey()
        } else {
            // Nothing to pause behind the loading screen
            if (!presentationState.coverSurface && !Util.shouldShowPlayButton(player)) {
                player.userPause()
                showPlay = true
            }
            controllerViewState.showControls()
        }
    }

    // Nothing to skip over the loading screen: the button waits for the first frame of each item
    var playbackStarted by remember(player, state.currentPlayback?.item?.id) { mutableStateOf(false) }
    LaunchedEffect(presentationState.coverSurface, playbackState, state.currentPlayback?.item?.id) {
        if (presentationState.coverSurface) {
            playbackStarted = false
        } else if (playbackState == PlayerState.READY) {
            playbackStarted = true
        }
    }
    val videoShown = playbackStarted && !presentationState.coverSurface
    // The next item has been chosen, but the last frame of the one before is still there
    val wantedId =
        state.playlist.items
            .getOrNull(state.playlistIndex)
            ?.id
    var loadedId by remember(player) { mutableStateOf<UUID?>(null) }
    LaunchedEffect(presentationState.coverSurface, wantedId) {
        if (presentationState.coverSurface || loadedId == null) loadedId = wantedId
    }
    // Either sign is enough, so that the keys never stay off: the surface was covered, or the item is the one playing
    val leaving =
        loadedId != null && wantedId != null && loadedId != wantedId && state.currentPlayback?.item?.id != wantedId
    // Read by the keys, which are remembered: always the current value
    val canSeek = rememberUpdatedState(videoShown && !leaving)
    val seekGate = remember(player) { SeekGate { canSeek.value } }

    val keyHandler =
        remember(preferences, player) {
            PlaybackKeyHandler(
                player = player,
                skipWithLeftRight = true,
                seekForward = preferences.appPreferences.playbackPreferences.skipForwardMs.milliseconds,
                seekBack = preferences.appPreferences.playbackPreferences.skipBackMs.milliseconds,
                controllerViewState = controllerViewState,
                updateSkipIndicator = updateSkipIndicator,
                clearSkipIndicator = { skipIndicatorDuration = 0 },
                skipBackOnResume = preferences.appPreferences.playbackPreferences.skipBackOnResume,
                onInteraction = viewModel::reportInteraction,
                oneClickPause = preferences.appPreferences.playbackPreferences.oneClickPause,
                onStop = {
                    player.stop()
                    viewModel.navigationManager.goBack()
                },
                onPlaybackDialogTypeClick = {
                    playbackDialog = it
                    controllerViewState.showControls()
                },
                onSeekToNext = viewModel::playNextUp,
                onPSeekToPrevious = viewModel::playPrevious,
                onLongPressSkip = startScrub,
                onOk = onOk,
                onHideControlsByBack = { if (!player.playWhenReady) cleanFrame = true },
                onSkipKey = { forward -> skipKey = forward?.let { player.currentPosition to it } },
                onDpadSkip = { deltaMs ->
                    // Consecutive presses add up, the player may not have finished the previous seek
                    val from = dpadTargetMs?.takeIf { skipIndicatorDuration != 0L } ?: player.currentPosition
                    dpadTargetMs = deltaMs?.let { (from + it).coerceIn(0L, player.duration.coerceAtLeast(0L)) }
                },
            )
        }

    val onPlaybackActionClick: (PlaybackAction) -> Unit = {
        when (it) {
            is PlaybackAction.PlaybackSpeed -> {
                playbackSpeed = it.value
            }

            is PlaybackAction.Scale -> {
                contentScale = it.scale
            }

            PlaybackAction.ShowDebug -> {
                showDebugInfo = !showDebugInfo
            }

            PlaybackAction.ShowPlaylist -> {
                TODO()
            }

            PlaybackAction.ShowVideoFilterDialog -> {
                TODO()
            }

            is PlaybackAction.ToggleAudio -> {
                viewModel.changeAudioStream(it.index)
            }

            is PlaybackAction.ToggleCaptions -> {
                viewModel.changeSubtitleStream(it.index)
            }

            PlaybackAction.ToggleSubtitles -> {
                viewModel.toggleSubtitles {
                    playbackDialog = PlaybackDialogType.CAPTIONS
                    controllerViewState.showControls()
                }
            }

            PlaybackAction.SearchCaptions -> {
                controllerViewState.hideControls()
                viewModel.searchForSubtitles()
            }

            PlaybackAction.Next -> {
                // The button may not exist for the next item, so do not keep it focused
                controllerViewState.hideControls()
                viewModel.playNextUp()
            }

            PlaybackAction.Previous -> {
                val pos = player.currentPosition
                if (pos < player.maxSeekToPreviousPosition && state.hasPrevious) {
                    viewModel.playPrevious()
                } else {
                    if (player.inGroup) player.userSeekTo(0L) else player.seekToPrevious()
                }
            }

            is PlaybackAction.ChangeBitrate -> {
                viewModel.changeMaxBitrate(it.maxBitrate)
            }

            is PlaybackAction.SetSleepTimer -> {
                viewModel.setSleepTimer(it.choice)
            }
        }
    }

    val showSegment =
        videoShown && state.currentSegment?.interacted == false &&
            state.nextUp == null && !controllerViewState.controlsVisible && skipIndicatorDuration == 0L &&
            !scrubState.isActive && !cleanFrame
    // Wholphin-Personal: the last minute of the sleep timer
    val sleepWarning by remember { viewModel.sleep.map { it.warning }.distinctUntilChanged() }
        .collectAsState(remember { viewModel.sleep.value.warning })
    val sleepNotice = sleepWarning && state.nextUp == null && !scrubState.isActive
    val sleepNoticeAlone = sleepNotice && !controllerViewState.controlsVisible && !showSegment
    BackHandler(sleepNoticeAlone) { viewModel.closeSleepWarning() }
    BackHandler(showSegment) {
        viewModel.updateSegment(state.currentSegment?.segment?.id, true)
    }

    // Up Next takes over the input: close everything belonging to the player
    LaunchedEffect(upNext) {
        if (upNext) {
            if (scrubState.isActive) {
                scrubState.finish()
                if (!player.groupRelease() && scrubState.wasPlaying) player.play()
            }
            controllerViewState.hideControls()
            playbackDialog = null
            skipIndicatorDuration = 0L
            cleanFrame = false
        }
    }
    // Panels live inside the controls: show them, keep them & drop the panel together
    LaunchedEffect(playbackDialog) {
        controllerViewState.pinned = playbackDialog != null
        if (playbackDialog != null) {
            if (!controllerViewState.controlsVisible) controllerViewState.showControls()
        } else if (controllerViewState.controlsVisible) {
            controllerViewState.pulseControls()
        }
    }
    LaunchedEffect(controllerViewState.controlsVisible) {
        if (!controllerViewState.controlsVisible) playbackDialog = null
    }
    BackHandler(playbackDialog != null) { playbackDialog = null }
    LaunchedEffect(playWhenReady) {
        // Controls stay while paused. Playback resumed elsewhere ends scrubbing without seeking
        controllerViewState.autoHide = playWhenReady
        if (playWhenReady) {
            cleanFrame = false
            scrubState.finish()
            if (controllerViewState.controlsVisible) controllerViewState.pulseControls()
        }
    }
    DisposableEffect(Unit) {
        onDispose {
            controllerViewState.autoHide = true
            controllerViewState.pinned = false
        }
    }
    LaunchedEffect(state.currentPlayback?.item?.id) {
        scrubState.finish()
        cleanFrame = false
    }
    // Whenever the focused element goes away, the video gets the focus back
    val searchingSubtitles = subtitleSearchState.status != SubtitleSearchStatus.Inactive
    LaunchedEffect(upNext, controllerViewState.controlsVisible, showSegment, searchingSubtitles, sleepNoticeAlone) {
        if (!upNext && !controllerViewState.controlsVisible && !showSegment && !searchingSubtitles && !sleepNoticeAlone) {
            focusRequester.tryRequestFocus()
        }
    }

    // Wholphin-Personal: transition from the Up Next preview to the next video
    var expand by remember { mutableStateOf<ExpandRequest?>(null) }
    var expandCovered by remember { mutableStateOf(false) }
    var nextUpImageBounds by remember { mutableStateOf(Rect.Zero) }
    var pageOrigin by remember { mutableStateOf(Offset.Zero) }
    val finishExpand = {
        expand = null
        expandCovered = false
    }
    // Kept while the screen animates out, after the state no longer has a next item
    var shownNextUp by remember { mutableStateOf(state.nextUp) }
    state.nextUp?.let { shownNextUp = it }
    var shownAsking by remember { mutableStateOf(state.askStillWatching) }
    if (state.nextUp != null) shownAsking = state.askStillWatching
    var startedNextUp by remember { mutableStateOf<UUID?>(null) }
    // Movies cross fade from a still of the Up Next screen
    var crossfade by remember { mutableStateOf<CrossfadeRequest?>(null) }
    val cardLayer = rememberGraphicsLayer()
    var cardBounds by remember { mutableStateOf(Rect.Zero) }
    val view = LocalView.current
    val latestNextUp by rememberUpdatedState(state.nextUp)
    LaunchedEffect(state.nextUp == null) { if (state.nextUp == null) startedNextUp = null }
    // The only way Up Next starts the next item: further clicks or the countdown cannot start it again
    val startNext: (BaseItem, NextUpImage, Long?, Float) -> Unit = { item, image, seconds, progress ->
        if (startedNextUp != item.id) {
            startedNextUp = item.id
            val previousItemId = state.currentPlayback?.item?.id
            val play = {
                viewModel.reportInteraction()
                controllerViewState.hideControls()
                viewModel.playNextUp()
            }
            if (item.type == BaseItemKind.EPISODE) {
                expand =
                    ExpandRequest(
                        image = image,
                        from = nextUpImageBounds.translate(-pageOrigin),
                        previousItemId = previousItemId,
                        countdownSeconds = seconds,
                        countdownProgress = progress,
                    )
                play()
            } else {
                scope.launch {
                    // Take the still before the player moves on, without ever holding playback back for long
                    val video = withTimeoutOrNull(STILL_TIMEOUT_MS) { view.copyVideoFrame() }
                    val card =
                        if (cardBounds.isEmpty) {
                            null
                        } else {
                            // Fails when the card was never drawn: the movie starts anyway
                            try {
                                withTimeoutOrNull(STILL_TIMEOUT_MS) { cardLayer.toImageBitmap() }
                            } catch (ex: IllegalArgumentException) {
                                Timber.w(ex, "Could not take a still of the Up Next card")
                                null
                            }
                        }
                    // Dismissed in the meantime
                    if (latestNextUp?.id != item.id) return@launch
                    crossfade =
                        CrossfadeRequest(
                            frame = video?.first,
                            videoBounds = video?.second ?: Rect.Zero,
                            card = card,
                            cardBounds = cardBounds.translate(-pageOrigin),
                            previousItemId = previousItemId,
                        )
                    play()
                }
            }
        }
    }
    val latestPlayback by rememberUpdatedState(state.currentPlayback)
    val latestPlayer by rememberUpdatedState(player)
    // The video stays small while the preview grows over it
    val stage = upNext || (expand != null && !expandCovered)

    val dismissUpNext: () -> Unit = {
        scope.launch(ExceptionHandler()) {
            viewModel.cancelUpNextEpisode()
            // Nothing is left to play, so offer the controls
            if (player.playbackState == Player.STATE_ENDED) controllerViewState.showControls()
        }
    }

    val loneKeyAllowed =
        !upNext && !scrubState.isActive && !presentationState.coverSurface && !searchingSubtitles &&
            expand == null && crossfade == null
    SideEffect { latestMediaKeyAllowed.value = loneKeyAllowed }

    Box(
        modifier
            .background(if (stage) PlayerTheme.Stage else Color.Black)
            .onGloballyPositioned { pageOrigin = it.boundsInRoot().topLeft }
            .onPreviewKeyEvent {
                if (it.type == KeyEventType.KeyDown && !isBackKey(it)) cleanFrame = false
                if (crossfade != null || (expand != null && !expandCovered)) {
                    !isBackKey(it)
                } else if (state.nextUp != null) {
                    // The video is only a preview: do not let seek & track keys reach the player
                    isPlayerControlKey(it)
                } else {
                    if (it.type == KeyEventType.KeyUp && scrubState.isActive) viewModel.reportInteraction()
                    if (loneKeyAllowed && !controllerViewState.controlsVisible) {
                        playWanted(it, player.playWhenReady)?.let { play -> mediaKey = (mediaKey?.first ?: 0) + 1 to play }
                    }
                    val seeks = isMediaSeek(it) || (!controllerViewState.controlsVisible && isSeek(it))
                    if (seeks && !scrubState.isActive && seekGate.blocks(it)) {
                        skipKey = null
                        true
                    } else {
                        scrubKeys.onKeyEvent(it)
                    }
                }
            },
    ) {
        // Smaller for movies, to leave room for their vertical poster
        val stageFraction =
            if (shownNextUp?.type == BaseItemKind.EPISODE) SERIES_VIDEO_FRACTION else MOVIE_VIDEO_FRACTION
        val videoRadius by animateDpAsState(
            if (stage) PlayerTheme.StageRadius else 0.dp,
            if (expand != null || crossfade != null) snap() else tween(PlayerTheme.UP_NEXT_MS),
        )
        val playerSize by animateFloatAsState(
            if (stage) stageFraction else 1f,
            if (expand != null || crossfade != null) snap() else tween(PlayerTheme.UP_NEXT_MS),
        )
        val playerTop by animateDpAsState(
            if (stage) STAGE_TOP else 0.dp,
            if (expand != null || crossfade != null) snap() else tween(PlayerTheme.UP_NEXT_MS),
        )
        var previewFocused by remember { mutableStateOf(false) }
        var previewPressed by remember { mutableStateOf(false) }
        Box(
            modifier =
                Modifier
                    .align(Alignment.TopCenter)
                    .offset { IntOffset(0, playerTop.roundToPx()) }
                    .fillMaxSize(playerSize)
                    .then(
                        if (upNext && state.askStillWatching) {
                            // Wholphin-Personal: the video has ended, there is nothing to go back to
                            Modifier
                        } else if (upNext) {
                            // Selectable preview: the only action is going back to full screen
                            Modifier
                                .onKeyEvent {
                                    if (!isEnterKey(it)) return@onKeyEvent false
                                    if (it.type == KeyEventType.KeyDown) {
                                        previewPressed = it.nativeKeyEvent.repeatCount == 0 || previewPressed
                                    } else if (it.type == KeyEventType.KeyUp && previewPressed) {
                                        previewPressed = false
                                        viewModel.reportInteraction()
                                        dismissUpNext()
                                    }
                                    true
                                }.focusRequester(focusRequester)
                                .focusProperties {
                                    down = nextUpFocusRequester
                                    up = FocusRequester.Cancel
                                    left = FocusRequester.Cancel
                                    right = FocusRequester.Cancel
                                }.onFocusChanged { previewFocused = it.isFocused }
                                .focusable()
                                .semantics {
                                    onClick {
                                        dismissUpNext()
                                        true
                                    }
                                }.testTag("next_up_preview")
                        } else {
                            Modifier
                                .onKeyEvent(keyHandler::onKeyEvent)
                                .focusRequester(focusRequester)
                                .focusable()
                                .testTag("player_surface")
                        },
                    ),
        ) {
            var playerSurfaceSize by remember { mutableStateOf(IntSize.Zero) }
            PlayerSurface(
                player = player,
                surfaceType = SURFACE_TYPE_SURFACE_VIEW,
                modifier =
                    scaledModifier.onSizeChanged {
                        playerSurfaceSize = it
                    },
            )
            if (presentationState.coverSurface) {
                Box(
                    Modifier
                        .matchParentSize()
                        .background(Color.Black),
                ) {
                    PlayerLoading(wait = loadingWait)
                }
            } else {
                AnimatedVisibility(
                    visible = showBuffering,
                    enter = fadeIn(tween(easing = LinearEasing)),
                    exit = fadeOut(tween(easing = LinearEasing)),
                    modifier = Modifier.matchParentSize(),
                ) {
                    // Over the film, without dimming it. The wait has already passed
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { PlayerSpinner() }
                }
            }
            if (videoRadius > 0.dp) {
                // A SurfaceView cannot be clipped: the corners are painted over with the background
                val background = if (stage) PlayerTheme.Stage else Color.Black
                Box(scaledModifier.fillMaxSize().roundCorners(videoRadius, background))
            }
            if (upNext && previewFocused) {
                // Around the picture itself: only the focus, no controls over the video
                Box(scaledModifier.fillMaxSize().border(3.dp, Color.White, RoundedCornerShape(videoRadius)))
            }

            // Short press: only the amount skipped, on the side of the direction
            if (!controllerViewState.controlsVisible && skipIndicatorDuration != 0L && !cleanFrame) {
                SkipSeconds(
                    durationMs = skipIndicatorDuration,
                    fade = skipFade,
                    lift =
                        if (dpadTargetMs == null) {
                            0.dp
                        } else {
                            seekPreviewLift(
                                dpadSeekMode,
                                trickplayInfo,
                                with(LocalDensity.current) {
                                    LocalWindowInfo.current.containerSize
                                        .toSize()
                                        .toDpSize()
                                },
                            )
                        },
                    onFinish = {
                        skipIndicatorDuration = 0L
                    },
                )
            }

            // With the seconds, but gone at once when scrubbing or the controls take over
            val dpadTarget = dpadTargetMs
            if (dpadTarget != null && skipIndicatorDuration != 0L && !controllerViewState.controlsVisible &&
                !upNext && !cleanFrame && !scrubState.isActive
            ) {
                DpadSeekPreview(
                    mode = dpadSeekMode,
                    positionMs = dpadTarget,
                    durationMs = player.duration,
                    trickplayInfo = state.currentMediaInfo.trickPlayInfo,
                    sheets = trickplayBitmaps,
                    fade = skipFade,
                )
            }

            // The playback controls, which do not exist while Up Next is shown
            if (!upNext) {
                PlaybackOverlay(
                    modifier =
                        Modifier
                            .padding(WindowInsets.systemBars.asPaddingValues())
                            .fillMaxSize()
                            .background(Color.Transparent),
                    item = state.currentPlayback?.item,
                    nextItemType = state.nextItem()?.item?.type,
                    player = player,
                    controllerViewState = controllerViewState,
                    showPlay = showPlay,
                    hasNext = state.hasNext,
                    hasPrevious = state.hasPrevious,
                    seekForward = preferences.appPreferences.playbackPreferences.skipForwardMs.milliseconds,
                    seekBack = preferences.appPreferences.playbackPreferences.skipBackMs.milliseconds,
                    skipBackOnResume = preferences.appPreferences.playbackPreferences.skipBackOnResume,
                    onExit = { viewModel.navigationManager.goBack() },
                    onStartScrub = startScrub,
                    canSeek = { canSeek.value },
                    onPlaybackActionClick = onPlaybackActionClick,
                    onClickPlaybackDialogType = { playbackDialog = it },
                    showDebugInfo = showDebugInfo,
                    currentPlayback = state.currentPlayback,
                    currentMediaInfo = state.currentMediaInfo,
                    chapters = state.currentMediaInfo.chapters,
                    hasQueue = state.playlist.items.count { it !is PlaylistItem.Intro } > 1,
                    openPanel = playbackDialog,
                    currentSegment = state.currentSegment?.segment?.takeIf { videoShown },
                    videoShown = videoShown,
                    buffering = playbackState == PlayerState.BUFFERING,
                    loneKey = loneKey,
                    loneKeyAllowed = loneKeyAllowed,
                    skipPrompt = showSegment,
                    onSkipPrompt = { viewModel.updateSegment(state.currentSegment?.segment?.id, false) },
                    onSkipPromptTimeout = { viewModel.updateSegment(state.currentSegment?.segment?.id, true) },
                    paused = !playWhenReady && playbackState != PlayerState.BUFFERING && !scrubState.isActive,
                    seekCount = seekCount,
                    showLogos = preferences.appPreferences.interfacePreferences.showLogos,
                    scrubbing = scrubState.isActive,
                    showClock = preferences.appPreferences.interfacePreferences.showClock,
                    analyticsState = state.analyticsState,
                    sleepTimer = viewModel.sleep,
                    sleepNotice = sleepNotice,
                    onMoreSleepTime = viewModel::addSleepTime,
                    panel = { type, panelModifier ->
                        PlayerPanelContent(
                            type = type,
                            data =
                                PanelData(
                                    settings =
                                        PlaybackSettings(
                                            showDebugInfo = showDebugInfo,
                                            audioIndex = state.currentPlayback?.audioIndex,
                                            audioStreams = state.currentMediaInfo.audioStreams,
                                            subtitleIndex = state.currentPlayback?.subtitleIndex,
                                            subtitleStreams = state.currentMediaInfo.subtitleStreams,
                                            playbackSpeed = playbackSpeed,
                                            contentScale = contentScale,
                                            subtitleDelay = state.currentPlayback?.subtitleDelay ?: Duration.ZERO,
                                            hasSubtitleDownloadPermission =
                                                userDto?.policy?.let {
                                                    it.isAdministrator || it.enableSubtitleManagement
                                                } == true,
                                            // TODO Passing through audio prevents changing playback speed
                                            // See https://github.com/damontecres/Wholphin/issues/164
                                            playbackSpeedEnabled =
                                                !withGroup &&
                                                    (
                                                        playerBackend == PlayerBackend.MPV ||
                                                            state.currentPlayback?.audioDecoder != null
                                                    ),
                                            maxBitrate = state.maxBitrate,
                                        ),
                                    enableSubtitleDelay = player is MpvPlayer,
                                    enableVideoScale = player !is MpvPlayer,
                                    chapters = state.currentMediaInfo.chapters,
                                    queue = state.playlist.items,
                                    currentIndex = state.playlistIndex,
                                    player = player,
                                    sleepTimer = viewModel.sleep,
                                    isEpisode = state.currentPlayback?.item?.type == BaseItemKind.EPISODE,
                                    isLive = state.currentPlayback?.item?.type == BaseItemKind.TV_CHANNEL,
                                ),
                            onOpen = { playbackDialog = it },
                            onPlaybackActionClick = onPlaybackActionClick,
                            onChangeSubtitleDelay = { viewModel.updateSubtitleDelay(it) },
                            onSeekToChapter = {
                                playbackDialog = null
                                player.jumpTo(it.position.inWholeMilliseconds)
                                controllerViewState.hideControls()
                            },
                            onPlayItem = {
                                controllerViewState.hideControls()
                                viewModel.playItemInPlaylist(it)
                            },
                            modifier = panelModifier,
                        )
                    },
                )
            }

            // A new container after every cancel, so nothing is left fading out
            key(scrubCancels) {
                AnimatedVisibility(
                    visible = scrubState.isActive,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier.matchParentSize(),
                ) {
                    ScrubOverlay(
                        scrubState = scrubState,
                        trickplayInfo = state.currentMediaInfo.trickPlayInfo,
                        sheets = trickplayBitmaps,
                    )
                }
            }
            BackHandler(scrubState.isActive) { cancelScrub() }

            var subtitleStyleAppliedForHdr by remember { mutableStateOf(state.currentMediaInfo.videoStream?.hdr == true) }
            val subtitleSettings =
                remember(state.currentMediaInfo) {
                    Timber.v("subtitle choice: ${state.currentMediaInfo.videoStream?.hdr}")
                    val useSeparate =
                        preferences.appPreferences.interfacePreferences.subtitlesPreferences.useSeparateHdr
                    if (useSeparate && state.currentMediaInfo.videoStream?.hdr == true) {
                        preferences.appPreferences.interfacePreferences.hdrSubtitlesPreferences
                    } else {
                        preferences.appPreferences.interfacePreferences.subtitlesPreferences
                    }
                }
            val subtitleImageOpacity =
                remember(subtitleSettings) { subtitleSettings.imageSubtitleOpacity / 100f }

            // Subtitles
            val subtitleMaxSize by animateFloatAsState(if (controllerViewState.controlsVisible) .7f else 1f)
            val isImageSubtitles =
                remember(state.subtitleCues) { state.subtitleCues.firstOrNull()?.bitmap != null }

            // Reset cueCount when density changes to force re-applying subtitle style
            var cueCount by remember(density) { mutableIntStateOf(0) }

            val subtitleVisible =
                !scrubState.isActive &&
                    (state.currentPlayback?.subtitleIndexEnabled == true || state.rewindSubtitles) &&
                    !presentationState.coverSurface

            AndroidView(
                factory = { context ->
                    SubtitleView(context).apply {
                        subtitleSettings.applyTo(this)
                        playerInstance.assHandler?.let { assHandler ->
                            if (prefs.overrides.assPlaybackMode == AssPlaybackMode.ASS_LIBASS) {
                                Timber.v("Adding AssSubtitleView")
                                addView(
                                    AssSubtitleView(context, assHandler).apply {
                                        layoutParams =
                                            FrameLayout
                                                .LayoutParams(
                                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                                ).apply { gravity = Gravity.CENTER }
                                    },
                                )
                            }
                        }
                    }
                },
                update = { subtitleView ->
                    if (subtitleStyleAppliedForHdr != state.currentMediaInfo.videoStream?.hdr) {
                        // If the media has switched between SDR & HDR, reapply subtitle settings
                        Timber.v("Switching SDR/HDR, reapplying subtitle style")
                        subtitleSettings.applyTo(subtitleView)
                    }
                    subtitleView.setCues(state.subtitleCues)
                    if (state.subtitleCues.size > cueCount) {
                        Timber.i("Applying subtitle style to SubtitleView")
                        // The output creates a painter for each cue, so need to apply the changes when the number of cues increases
                        Media3SubtitleOverride(subtitleSettings.calculateEdgeSize(density))
                            .apply(subtitleView)
                        cueCount = state.subtitleCues.size
                    }
                    subtitleView.children.firstOrNull { it is AssSubtitleView }?.let {
                        (it as? AssSubtitleView)?.apply {
                            val resized =
                                layoutParams.let { it.width != playerSurfaceSize.width || it.height != playerSurfaceSize.height }

                            if (resized && playerSurfaceSize.width > 0 && playerSurfaceSize.height > 0) {
                                Timber.v("Resizing AssSubtitleView: %s", playerSurfaceSize)
                                layoutParams =
                                    FrameLayout
                                        .LayoutParams(
                                            playerSurfaceSize.width,
                                            playerSurfaceSize.height,
                                        ).apply { gravity = Gravity.CENTER }
                            }
                        }
                    }
                },
                onReset = {
                    it.setCues(null)
                },
                modifier =
                    Modifier
                        .fillMaxSize(subtitleMaxSize)
                        .align(Alignment.TopCenter)
                        .background(Color.Transparent)
                        .graphicsLayer {
                            alpha =
                                if (!subtitleVisible) {
                                    0f
                                } else if (isImageSubtitles) {
                                    subtitleImageOpacity
                                } else {
                                    1f
                                }
                        },
            )
        }

        // Next up episode
        BackHandler(state.nextUp != null) {
            if (player.isPlaying && !state.askStillWatching) {
                dismissUpNext()
            } else {
                viewModel.navigationManager.goBack()
            }
        }
        AnimatedVisibility(
            visible = state.nextUp != null && expand == null && crossfade == null,
            enter = fadeIn(tween(PlayerTheme.UP_NEXT_MS)) + slideInVertically(tween(PlayerTheme.UP_NEXT_MS)) { it / 3 },
            // The cross fade covers it with its own still
            exit = fadeOut(tween(150)),
            modifier =
                Modifier
                    .align(Alignment.BottomCenter)
                    // What is left below the video, as wide as it
                    .fillMaxHeight(1f - stageFraction)
                    .padding(top = STAGE_TOP + STAGE_GAP, bottom = STAGE_BOTTOM)
                    .fillMaxWidth(stageFraction),
        ) {
            shownNextUp?.let { item ->
                if (shownAsking) {
                    val image = nextUpImage(item)
                    // Wholphin-Personal
                    val shown = spoilerFree(item)
                    StillWatchingCard(
                        title = listOfNotNull(item.data.seriesName, shown.name ?: shown.title).joinToString(" · "),
                        metadata = nextUpMetadata(item),
                        image = image,
                        onContinue = { startNext(item, image, null, 0f) },
                        onExit = { viewModel.navigationManager.goBack() },
                        onImageBounds = { bounds -> nextUpImageBounds = bounds },
                        focusRequester = nextUpFocusRequester,
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .onGloballyPositioned { bounds -> cardBounds = bounds.boundsInRoot() }
                                .drawWithContent {
                                    cardLayer.record { this@drawWithContent.drawContent() }
                                    drawLayer(cardLayer)
                                },
                    )
                    return@let
                }
                // Wholphin-Personal: in a group the countdown waits for the end of the video
                var autoPlayEnabled by
                    remember(state.nextUpBeforeEnd) { mutableStateOf(viewModel.shouldAutoPlayNextUp()) }
                // Wholphin-Personal: the sleep timer was reached
                LaunchedEffect(state.nextUpHeld) { if (state.nextUpHeld) autoPlayEnabled = false }
                val totalSeconds = preferences.appPreferences.playbackPreferences.autoPlayNextDelaySeconds
                val progress = remember { mutableFloatStateOf(0f) }
                val secondsLeft by remember {
                    derivedStateOf { ceil(totalSeconds * (1f - progress.floatValue)).toLong() }
                }
                BackHandler(state.nextUp != null && secondsLeft > 0 && autoPlayEnabled) {
                    autoPlayEnabled = false
                }
                val image = nextUpImage(item)
                if (autoPlayEnabled) {
                    LaunchedEffect(Unit) {
                        // Frame clock: a continuous fill, not affected by the system animation scale
                        if (totalSeconds > 0) {
                            val start = withFrameMillis { it }
                            while (progress.floatValue < 1f) {
                                val elapsed = withFrameMillis { it } - start
                                progress.floatValue = (elapsed / (totalSeconds * 1000f)).coerceAtMost(1f)
                            }
                        }
                        startNext(item, image, secondsLeft, progress.floatValue)
                    }
                }
                val seconds = if (autoPlayEnabled) secondsLeft else null
                // Wholphin-Personal
                val shown = spoilerFree(item)
                NextUpEpisode(
                    // The name of the movie collection is not part of the playlist
                    overline = item.data.seriesName,
                    title = shown.name ?: shown.title ?: "",
                    metadata = nextUpMetadata(item),
                    description = shown.data.overview,
                    image = image,
                    countdownSeconds = seconds,
                    countdownProgress = { progress.floatValue },
                    onClick = { startNext(item, image, seconds, progress.floatValue) },
                    onImageBounds = { bounds -> nextUpImageBounds = bounds },
                    focusRequester = nextUpFocusRequester,
                    previewFocusRequester = focusRequester,
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .onGloballyPositioned { bounds -> cardBounds = bounds.boundsInRoot() }
                            .drawWithContent {
                                cardLayer.record { this@drawWithContent.drawContent() }
                                drawLayer(cardLayer)
                            },
                )
            }
        }

        crossfade?.let { request ->
            BackHandler { crossfade = null }
            FilmCrossfade(
                request = request,
                ready = {
                    val playing = latestPlayback?.item?.id
                    !presentationState.coverSurface &&
                        playing != null && playing != request.previousItemId &&
                        latestPlayer.isPlaying && latestPlayer.currentPosition in 1..NEW_VIDEO_POSITION_MS
                },
                onFinished = { crossfade = null },
            )
        }

        expand?.let { request ->
            BackHandler { finishExpand() }
            CinematicExpand(
                request = request,
                // The new item starts from the beginning, unlike the one being left
                ready = {
                    val playing = latestPlayback?.item?.id
                    playing != null && playing != request.previousItemId &&
                        latestPlayer.isPlaying && latestPlayer.currentPosition in 1..NEW_VIDEO_POSITION_MS
                },
                onCovered = { expandCovered = true },
                onFinished = finishExpand,
            )
        }

        // Wholphin-Personal: what the group says, over the video
        TogetherLayer(showCount = !controllerViewState.controlsVisible && !upNext, modifier = Modifier.matchParentSize())

        // Above everything else, in the place of the other panels
        if (subtitleSearchState.status != SubtitleSearchStatus.Inactive) {
            val wasPlaying = remember { player.isPlaying }
            LaunchedEffect(Unit) {
                if (!player.groupHold()) player.pause()
            }
            val onDismissRequest = {
                if (!player.groupRelease() && wasPlaying) {
                    player.play()
                }
                viewModel.cancelSubtitleSearch()
                // Back to the panel it was opened from
                playbackDialog = PlaybackDialogType.CAPTIONS
            }
            BackHandler { onDismissRequest() }
            Box(
                contentAlignment = Alignment.BottomEnd,
                modifier =
                    Modifier
                        .matchParentSize()
                        .padding(
                            end = PlayerTheme.ScreenPadding,
                            top = PlayerTheme.PanelTopPadding,
                            bottom = PlayerTheme.BottomPadding,
                        ),
            ) {
                SubtitleSearchPanel(
                    state = subtitleSearchState.status,
                    language = subtitleSearchState.language,
                    onSearch = { lang ->
                        viewModel.searchForSubtitles(lang)
                    },
                    onClickDownload = {
                        viewModel.downloadAndSwitchSubtitles(it.id, wasPlaying)
                    },
                    onBack = onDismissRequest,
                )
            }
        }
    }
}

/*
 * Up Next layout: the video, a gap & the next item, as wide as the video
 */
private const val SERIES_VIDEO_FRACTION = .66f
private const val MOVIE_VIDEO_FRACTION = .60f
private val STAGE_TOP = 16.dp
private val STAGE_GAP = 14.dp
private val STAGE_BOTTOM = 22.dp
private const val NEW_VIDEO_POSITION_MS = 10_000L
private const val STILL_TIMEOUT_MS = 300L

/** How long to wait for the media session, before showing Play/Pause as it is */
private const val MEDIA_KEY_MS = 1_000L

/** Whether a key of the remote asks to play or to pause, null if it is another one */
private fun playWanted(
    event: KeyEvent,
    playing: Boolean,
): Boolean? =
    if (event.type != KeyEventType.KeyDown || event.nativeKeyEvent.repeatCount > 0) {
        null
    } else {
        when (event.key) {
            Key.MediaPlay -> true
            Key.MediaPause -> false
            Key.MediaPlayPause -> !playing
            else -> null
        }
    }

/** Paints [color] outside of a rounded rectangle, over content which cannot be clipped */
private fun Modifier.roundCorners(
    radius: Dp,
    color: Color,
) = drawWithCache {
    val path =
        Path().apply {
            fillType = PathFillType.EvenOdd
            addRect(Rect(Offset.Zero, size))
            addRoundRect(RoundRect(Rect(Offset.Zero, size), CornerRadius(radius.toPx())))
        }
    onDrawBehind { drawPath(path, color) }
}

/** The episode's 16:9 thumbnail, or the poster of a movie with its own shape */
@Composable
private fun nextUpImage(item: BaseItem): NextUpImage {
    val imageUrlService = LocalImageUrlService.current
    // Wholphin-Personal
    val blur = LocalSpoilers.current.hides(item)
    return remember(item, blur) {
        NextUpImage(
            url = imageUrlService.getItemImageUrl(item, ImageType.PRIMARY, blur = blur),
            aspectRatio =
                if (item.type == BaseItemKind.EPISODE) {
                    AspectRatios.WIDE
                } else {
                    item.aspectRatio ?: AspectRatios.TALL
                },
        )
    }
}

/** Only what the server reports: series & episode or year, duration, end time & main stream features */
@Composable
private fun nextUpMetadata(item: BaseItem): String {
    val context = LocalContext.current
    val resources = LocalResources.current
    val now by LocalClock.current.now
    return remember(item, now, resources) {
        val runtime = item.data.runTimeTicks?.ticks
        val streams =
            item.data.mediaSources
                ?.firstOrNull()
                ?.mediaStreams
                .orEmpty()
        val video = streams.firstOrNull { it.type == MediaStreamType.VIDEO }
        val audio = streams.firstOrNull { it.type == MediaStreamType.AUDIO }
        val episode = item.type == BaseItemKind.EPISODE
        listOfNotNull(
            item.data.seasonEpisode.takeIf { episode },
            item.data.productionYear
                ?.toString()
                .takeIf { !episode },
            runtime?.let { resources.formatDuration(it) },
            runtime?.let { resources.getString(R.string.ends_at, formatTime(context, now.plus(it.toJavaDuration()))) },
            video?.let {
                val width = it.width
                val height = it.height
                if (width != null && height != null) {
                    StreamFormatting.resolutionString(width, height, it.isInterlaced)
                } else {
                    null
                }
            },
            video?.let { StreamFormatting.formatVideoRange(resources, it.videoRange, it.videoRangeType, it.videoDoViTitle) },
            audio?.let { StreamFormatting.formatAudioCodec(resources, it.codec, it.profile) },
        ).joinToString(" · ")
    }
}

/** Keys which control the player and are therefore ignored while the video is only a preview */
private fun isPlayerControlKey(event: KeyEvent): Boolean =
    when (event.key) {
        Key.MediaFastForward,
        Key.MediaRewind,
        Key.MediaSkipForward,
        Key.MediaSkipBackward,
        Key.MediaPrevious,
        Key.Captions,
        Key.MediaAudioTrack,
        Key.ButtonL1,
        Key.ButtonL2,
        Key.ButtonR1,
        Key.ButtonR2,
        -> true

        else -> false
    }
