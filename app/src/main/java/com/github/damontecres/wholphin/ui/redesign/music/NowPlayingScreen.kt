package com.github.damontecres.wholphin.ui.redesign.music

/*
 * Wholphin-Personal redesign: the data of "Now playing". View model, keys of the remote, queue &
 * permission are those of NowPlayingPage: check it when upstream changes that
 */

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.compose.state.rememberCurrentMediaItemState
import androidx.media3.ui.compose.state.rememberNextButtonState
import androidx.media3.ui.compose.state.rememberPlayPauseButtonState
import androidx.media3.ui.compose.state.rememberPreviousButtonState
import androidx.media3.ui.compose.state.rememberRepeatButtonState
import androidx.media3.ui.compose.state.rememberShuffleButtonState
import com.github.damontecres.wholphin.data.model.AudioItem
import com.github.damontecres.wholphin.preferences.AppPreferences
import com.github.damontecres.wholphin.preferences.BackdropStyle
import com.github.damontecres.wholphin.preferences.UserPreferences
import com.github.damontecres.wholphin.services.rememberQueue
import com.github.damontecres.wholphin.ui.components.LoadingPage
import com.github.damontecres.wholphin.ui.components.QueueContextActions
import com.github.damontecres.wholphin.ui.detail.music.NowPlayingViewModel
import com.github.damontecres.wholphin.ui.findActivity
import com.github.damontecres.wholphin.ui.main.settings.MoveDirection
import com.github.damontecres.wholphin.ui.nav.Backdrop
import com.github.damontecres.wholphin.ui.playback.PlaybackKeyHandler
import com.github.damontecres.wholphin.ui.seekBack
import com.github.damontecres.wholphin.ui.seekForward
import com.github.damontecres.wholphin.util.LoadingState
import kotlinx.coroutines.delay
import org.jellyfin.sdk.model.extensions.ticks
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

@OptIn(UnstableApi::class)
@Composable
fun NowPlayingScreen(
    modifier: Modifier = Modifier,
    viewModel: NowPlayingViewModel =
        hiltViewModel<NowPlayingViewModel, NowPlayingViewModel.Factory>(creationCallback = { it.create() }),
) {
    val context = LocalContext.current
    val state by viewModel.state.collectAsState()
    val player = viewModel.player
    val currentMediaItem = rememberCurrentMediaItemState(player)
    val current = currentMediaItem.mediaItem?.localConfiguration?.tag as? AudioItem
    val viz = viewModel.viz.collectAsState()
    val controllerViewState = viewModel.controllerViewState
    val preferences =
        viewModel.userPreferencesService.flow
            .collectAsState(UserPreferences(AppPreferences.getDefaultInstance(), null))
            .value.appPreferences
    val music = preferences.musicPreferences
    val playPause = rememberPlayPauseButtonState(player)
    val previous = rememberPreviousButtonState(player)
    val next = rememberNextButtonState(player)
    val shuffle = rememberShuffleButtonState(player)
    val repeat = rememberRepeatButtonState(player)
    val queue =
        rememberQueue(player, state.musicServiceState.queueVersion, state.musicServiceState.queueSize)

    val keyHandler =
        remember(preferences) {
            PlaybackKeyHandler(
                player = player,
                skipWithLeftRight = false,
                seekForward = 30.seconds,
                seekBack = 10.seconds,
                controllerViewState = controllerViewState,
                updateSkipIndicator = {},
                clearSkipIndicator = {},
                skipBackOnResume = null,
                onInteraction = viewModel::reportInteraction,
                oneClickPause = preferences.playbackPreferences.oneClickPause,
                onStop = { viewModel.stop() },
                onPlaybackDialogTypeClick = { },
                onSeekToNext = {
                    if (player.isCommandAvailable(Player.COMMAND_SEEK_TO_NEXT)) player.seekToNext()
                },
                onPSeekToPrevious = {
                    if (player.isCommandAvailable(Player.COMMAND_SEEK_TO_PREVIOUS)) player.seekToPrevious()
                },
            )
        }
    val controls =
        remember(keyHandler) {
            object : NowPlayingControls {
                override val visible get() = controllerViewState.controlsVisible

                override fun show() = controllerViewState.showControls()

                override fun hide() = controllerViewState.hideControls()

                override fun pulse() = controllerViewState.pulseControls()

                override fun keep(open: Boolean) {
                    controllerViewState.pinned = open
                    if (!open) controllerViewState.pulseControls()
                }

                override fun onHiddenKey(event: KeyEvent) = keyHandler.onKeyEvent(event)
            }
        }

    var position by remember { mutableLongStateOf(0L) }
    var duration by remember { mutableLongStateOf(0L) }
    LaunchedEffect(current, controllerViewState.controlsVisible) {
        while (true) {
            position = player.currentPosition.coerceAtLeast(0)
            duration = current?.runtime?.inWholeMilliseconds ?: player.duration.coerceAtLeast(0)
            delay(500.milliseconds)
        }
    }

    var rationale by remember { mutableStateOf(false) }
    val launcher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            viewModel.startVisualizer(granted, true)
        }

    val enableVisualizer = {
        val explain =
            context
                .findActivity()
                ?.shouldShowRequestPermissionRationale(Manifest.permission.RECORD_AUDIO) == true
        when {
            !state.visualizerPermissions && explain -> rationale = true
            !state.visualizerPermissions -> launcher.launch(Manifest.permission.RECORD_AUDIO)
            else -> viewModel.startVisualizer(true, true)
        }
    }

    NowPlayingContent(
        ui =
            NowPlayingUi(
                current = current,
                queue = queue,
                queueVersion = state.musicServiceState.queueVersion,
                currentIndex = state.musicServiceState.currentIndex,
                lyrics = state.lyrics?.lyrics?.takeIf { state.hasLyrics },
                currentLyric = state.currentLyricIndex,
                showCover = music.showAlbumArt,
                showVisualizer = music.showVisualizer,
                showBackdrop = music.showBackdrop,
                showLyrics = music.showLyrics,
                showClock = preferences.interfacePreferences.showClock,
                playing = !playPause.showPlay,
                shuffle = shuffle.shuffleOn,
                repeatMode = repeat.repeatModeState,
                previousEnabled = previous.isEnabled,
                nextEnabled = next.isEnabled,
                durationMs = duration,
            ),
        actions =
            NowPlayingActions(
                onPlayPause = { playPause.onClick() },
                onPrevious = { previous.onClick() },
                onBack10 = { player.seekBack(10.seconds) },
                onForward30 = { player.seekForward(30.seconds) },
                onNext = { next.onClick() },
                onShuffle = { if (shuffle.isEnabled) shuffle.onClick() },
                onRepeat = { if (repeat.isEnabled) repeat.onClick() },
                onStop = { viewModel.stop() },
                onPlayIndex = { viewModel.play(it) },
                onMove = { index, up -> viewModel.moveQueue(index, if (up) MoveDirection.UP else MoveDirection.DOWN) },
                queue =
                    QueueContextActions(
                        onNavigate = { viewModel.navigationManager.navigateTo(it) },
                        onClickPlay = { index, _ -> viewModel.play(index) },
                        onClickPlayNext = { index, _ -> viewModel.playNext(index) },
                        onClickRemoveFromQueue = { index, _ -> viewModel.removeFromQueue(index) },
                    ),
                onOption = { option, on ->
                    val changed =
                        music.toBuilder().apply {
                            when (option) {
                                NowPlayingOption.COVER -> showAlbumArt = on
                                NowPlayingOption.VISUALIZER -> showVisualizer = on
                                NowPlayingOption.BACKDROP -> showBackdrop = on
                                NowPlayingOption.LYRICS -> showLyrics = on
                            }
                        }
                    viewModel.updatePreferences(preferences.toBuilder().setMusicPreferences(changed).build())
                    if (option == NowPlayingOption.VISUALIZER && on) enableVisualizer()
                },
                onSeek = { line -> line.start?.let { player.seekTo(it.ticks.inWholeMilliseconds) } },
            ),
        controls = controls,
        position = { position },
        viz = { viz.value },
        modifier = modifier,
        backdrop = {
            Backdrop(
                backdrop = state.backdropResult,
                drawerIsOpen = false,
                backdropStyle = BackdropStyle.BACKDROP_DYNAMIC_COLOR,
                modifier = Modifier.fillMaxSize(),
                enableTopScrim = false,
                useExistingImageAsPlaceholder = true,
                crossfadeDuration = 1.5.seconds,
            )
        },
    )
    if (state.musicServiceState.loadingState is LoadingState.Loading) {
        LoadingPage(focusEnabled = false)
    }
    if (rationale) {
        VisualizerRationale(
            onCancel = { rationale = false },
            onContinue = {
                rationale = false
                launcher.launch(Manifest.permission.RECORD_AUDIO)
            },
        )
    }
}
