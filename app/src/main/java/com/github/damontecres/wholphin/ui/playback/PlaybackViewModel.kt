package com.github.damontecres.wholphin.ui.playback

import android.content.Context
import android.media.MediaCodecList
import android.os.Build
import android.os.SystemClock
import android.webkit.MimeTypeMap
import android.widget.Toast
import androidx.annotation.OptIn
import androidx.annotation.VisibleForTesting
import androidx.compose.ui.unit.Density
import androidx.core.net.toUri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionParameters
import androidx.media3.common.Tracks
import androidx.media3.common.text.CueGroup
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DecoderCounters
import androidx.media3.exoplayer.DecoderReuseEvaluation
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.analytics.AnalyticsListener
import androidx.media3.session.MediaSession
import coil3.imageLoader
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.data.ItemPlaybackDao
import com.github.damontecres.wholphin.data.ItemPlaybackRepository
import com.github.damontecres.wholphin.data.ServerRepository
import com.github.damontecres.wholphin.data.model.ActivationFlag
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.data.model.Chapter
import com.github.damontecres.wholphin.data.model.ItemPlayback
import com.github.damontecres.wholphin.data.model.Playlist
import com.github.damontecres.wholphin.data.model.PlaylistItem
import com.github.damontecres.wholphin.data.model.SeriesTrackChoiceType
import com.github.damontecres.wholphin.data.model.TrackIndex
import com.github.damontecres.wholphin.data.model.areSubtitlesOn
import com.github.damontecres.wholphin.mpv.MpvPlayer
import com.github.damontecres.wholphin.preferences.AppPreference
import com.github.damontecres.wholphin.preferences.AudioChangeSubtitles
import com.github.damontecres.wholphin.preferences.PlaybackPreferences
import com.github.damontecres.wholphin.preferences.PlayerBackend
import com.github.damontecres.wholphin.preferences.ShowNextUpWhen
import com.github.damontecres.wholphin.preferences.SkipSegmentBehavior
import com.github.damontecres.wholphin.preferences.UserPreferences
import com.github.damontecres.wholphin.preferences.enabled
import com.github.damontecres.wholphin.preferences.rewindMaxSeconds
import com.github.damontecres.wholphin.services.DatePlayedService
import com.github.damontecres.wholphin.services.DeviceProfileService
import com.github.damontecres.wholphin.services.FavoriteWatchManager
import com.github.damontecres.wholphin.services.ImageUrlService
import com.github.damontecres.wholphin.services.LastSubtitle
import com.github.damontecres.wholphin.services.MusicService
import com.github.damontecres.wholphin.services.NavigationManager
import com.github.damontecres.wholphin.services.PlayerFactory
import com.github.damontecres.wholphin.services.PlaylistCreationResult
import com.github.damontecres.wholphin.services.PlaylistCreator
import com.github.damontecres.wholphin.services.RefreshRateService
import com.github.damontecres.wholphin.services.SavedTracks
import com.github.damontecres.wholphin.services.ScreensaverService
import com.github.damontecres.wholphin.services.StreamChoiceService
import com.github.damontecres.wholphin.services.SubtitlesBefore
import com.github.damontecres.wholphin.services.SubtitlesShown
import com.github.damontecres.wholphin.services.TrackIdentity
import com.github.damontecres.wholphin.services.UserPreferencesService
import com.github.damontecres.wholphin.services.getPreferredLanguage
import com.github.damontecres.wholphin.services.indexIn
import com.github.damontecres.wholphin.services.isForcedOrSigns
import com.github.damontecres.wholphin.services.isForcedSubtitle
import com.github.damontecres.wholphin.services.isNumberedAs
import com.github.damontecres.wholphin.services.personal.together.GroupHost
import com.github.damontecres.wholphin.services.personal.together.GroupQueue
import com.github.damontecres.wholphin.services.personal.together.PlayerCommands
import com.github.damontecres.wholphin.services.personal.together.SyncPolicy
import com.github.damontecres.wholphin.services.personal.together.TogetherService
import com.github.damontecres.wholphin.services.personal.together.groupSource
import com.github.damontecres.wholphin.services.personal.together.userPause
import com.github.damontecres.wholphin.services.personal.together.userPlay
import com.github.damontecres.wholphin.services.personal.together.userPlayPause
import com.github.damontecres.wholphin.services.personal.together.userSeekTo
import com.github.damontecres.wholphin.services.subtitlesShown
import com.github.damontecres.wholphin.ui.QueueItemFields
import com.github.damontecres.wholphin.ui.data.SortAndDirection
import com.github.damontecres.wholphin.ui.formatBitrate
import com.github.damontecres.wholphin.ui.gt
import com.github.damontecres.wholphin.ui.isNotNullOrBlank
import com.github.damontecres.wholphin.ui.launchDefault
import com.github.damontecres.wholphin.ui.launchIO
import com.github.damontecres.wholphin.ui.nav.Destination
import com.github.damontecres.wholphin.ui.onMain
import com.github.damontecres.wholphin.ui.playback.personal.ResumeStep
import com.github.damontecres.wholphin.ui.playback.personal.RewindSkips
import com.github.damontecres.wholphin.ui.playback.personal.SeekCommands
import com.github.damontecres.wholphin.ui.playback.personal.SleepChoice
import com.github.damontecres.wholphin.ui.playback.personal.SleepTimer
import com.github.damontecres.wholphin.ui.playback.personal.SleepTimerState
import com.github.damontecres.wholphin.ui.playback.personal.SmoothPosition
import com.github.damontecres.wholphin.ui.playback.personal.SubtitlePlan
import com.github.damontecres.wholphin.ui.playback.personal.SubtitleTextStore
import com.github.damontecres.wholphin.ui.playback.personal.audioChangedMessage
import com.github.damontecres.wholphin.ui.playback.personal.countsAsWatched
import com.github.damontecres.wholphin.ui.playback.personal.cuesAt
import com.github.damontecres.wholphin.ui.playback.personal.followsEpisode
import com.github.damontecres.wholphin.ui.playback.personal.fullSubtitlesToTurnOn
import com.github.damontecres.wholphin.ui.playback.personal.jumpTo
import com.github.damontecres.wholphin.ui.playback.personal.planSubtitles
import com.github.damontecres.wholphin.ui.playback.personal.prefetchToDiskCache
import com.github.damontecres.wholphin.ui.playback.personal.subtitlesMessage
import com.github.damontecres.wholphin.ui.playback.personal.textSubtitlesFor
import com.github.damontecres.wholphin.ui.playback.personal.trickplayPrefetchOrder
import com.github.damontecres.wholphin.ui.playback.personal.withFull
import com.github.damontecres.wholphin.ui.preferences.subtitle.SubtitleSettings.applyToMpv
import com.github.damontecres.wholphin.ui.seekBack
import com.github.damontecres.wholphin.ui.seekForward
import com.github.damontecres.wholphin.ui.showToast
import com.github.damontecres.wholphin.ui.util.Spoilers
import com.github.damontecres.wholphin.util.ExceptionHandler
import com.github.damontecres.wholphin.util.LoadingState
import com.github.damontecres.wholphin.util.PlaybackItemState
import com.github.damontecres.wholphin.util.PlaybackReports
import com.github.damontecres.wholphin.util.TrackActivityPlaybackListener
import com.github.damontecres.wholphin.util.WholphinDispatchers
import com.github.damontecres.wholphin.util.checkForSupport
import com.github.damontecres.wholphin.util.mpv.mpvDeviceProfile
import com.github.damontecres.wholphin.util.profile.Codec
import com.github.damontecres.wholphin.util.sameLanguage
import com.github.damontecres.wholphin.util.subtitleMimeTypes
import com.github.damontecres.wholphin.util.supportItemKinds
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.jellyfin.sdk.api.client.ApiClient
import org.jellyfin.sdk.api.client.extensions.libraryApi
import org.jellyfin.sdk.api.client.extensions.mediaInfoApi
import org.jellyfin.sdk.api.client.extensions.mediaSegmentApi
import org.jellyfin.sdk.api.client.extensions.sessionApi
import org.jellyfin.sdk.api.client.extensions.subtitleApi
import org.jellyfin.sdk.api.client.extensions.trickPlayApi
import org.jellyfin.sdk.api.client.extensions.videoApi
import org.jellyfin.sdk.api.sockets.subscribe
import org.jellyfin.sdk.model.DeviceInfo
import org.jellyfin.sdk.model.api.BaseItemDto
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.ImageType
import org.jellyfin.sdk.model.api.MediaSegmentDto
import org.jellyfin.sdk.model.api.MediaSegmentType
import org.jellyfin.sdk.model.api.MediaSourceInfo
import org.jellyfin.sdk.model.api.MediaStream
import org.jellyfin.sdk.model.api.MediaStreamType
import org.jellyfin.sdk.model.api.MediaType
import org.jellyfin.sdk.model.api.PlayMethod
import org.jellyfin.sdk.model.api.PlaybackInfoDto
import org.jellyfin.sdk.model.api.PlaystateCommand
import org.jellyfin.sdk.model.api.PlaystateMessage
import org.jellyfin.sdk.model.api.PlaystateRequest
import org.jellyfin.sdk.model.api.SubtitleDeliveryMethod
import org.jellyfin.sdk.model.api.TrickplayInfoDto
import org.jellyfin.sdk.model.api.VideoRange
import org.jellyfin.sdk.model.api.VideoRangeType
import org.jellyfin.sdk.model.extensions.inWholeTicks
import org.jellyfin.sdk.model.extensions.ticks
import org.jellyfin.sdk.model.serializer.toUUIDOrNull
import timber.log.Timber
import java.util.Date
import java.util.UUID
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.roundToInt
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/**
 * This [ViewModel] is responsible for playing media including moving through playlists (including next up episodes)
 */
@HiltViewModel(assistedFactory = PlaybackViewModel.Factory::class)
@OptIn(markerClass = [UnstableApi::class])
class PlaybackViewModel
    @AssistedInject
    constructor(
        @param:ApplicationContext internal val context: Context,
        internal val api: ApiClient,
        val navigationManager: NavigationManager,
        private val playlistCreator: PlaylistCreator,
        private val itemPlaybackDao: ItemPlaybackDao,
        internal val serverRepository: ServerRepository,
        internal val itemPlaybackRepository: ItemPlaybackRepository,
        private val playerFactory: PlayerFactory,
        private val datePlayedService: DatePlayedService,
        private val deviceInfo: DeviceInfo,
        private val deviceProfileService: DeviceProfileService,
        private val refreshRateService: RefreshRateService,
        val streamChoiceService: StreamChoiceService,
        private val userPreferencesService: UserPreferencesService,
        private val imageUrlService: ImageUrlService,
        private val screensaverService: ScreensaverService,
        private val musicService: MusicService,
        private val savedTracks: SavedTracks,
        private val favoriteWatchManager: FavoriteWatchManager,
        /** Wholphin-Personal: "Watch together" */
        internal val together: TogetherService,
        @Assisted private val destination: Destination,
    ) : ViewModel(),
        Player.Listener,
        AnalyticsListener,
        GroupHost {
        @AssistedFactory
        interface Factory {
            fun create(destination: Destination): PlaybackViewModel
        }

        val currentPlayer = MutableStateFlow<PlayerInstance?>(null)

        internal lateinit var player: Player

        private var mediaSession: MediaSession? = null

        // Mutex & Job for changing playlist index
        private val playlistMutex = Mutex()
        private var playlistJob: Job? = null

        val controllerViewState =
            ControllerViewState(
                AppPreference.ControllerTimeout.defaultValue,
                true,
            )

        private val _state = MutableStateFlow(PlaybackState())
        val state: StateFlow<PlaybackState> = _state

        internal lateinit var preferences: UserPreferences
        internal lateinit var itemId: UUID
        internal lateinit var currentItem: PlaylistItem
        internal var forceTranscoding: Boolean = false
        private var activityListener: TrackActivityPlaybackListener? = null

        /** Wholphin-Personal: the clock of the sleep timer, which also runs while paused */
        @VisibleForTesting
        internal var clock: () -> Long = { SystemClock.elapsedRealtime() }
        private val sleepTimer = SleepTimer { clock() }
        val sleep: StateFlow<SleepTimerState> = sleepTimer.state
        private var sleepJob: Job? = null

        /** The time was reached while loading: the video to come starts paused */
        private var pauseWhenStarted = false
        private var released = false

        fun setSleepTimer(choice: SleepChoice) {
            sleepTimer.choose(choice)
            sleepJob?.cancel()
            if (choice.minutes != null) {
                sleepJob =
                    viewModelScope.launchDefault {
                        while (isActive) {
                            delay(1000L)
                            if (sleepTimer.tick()) {
                                onMain { sleepTimeReached() }
                                break
                            }
                        }
                    }
            }
        }

        // Wholphin-Personal: "Watch together"

        /** Whether this page plays for a group */
        private val withGroup: Boolean
            get() = together.sync.host === this && together.state.value.group != null

        override val groupPlayer: Player? get() = if (this::player.isInitialized && !released) player else null

        override var loadedItemId: UUID? = null
            private set

        /** With audio passthrough the speed cannot change */
        override val canChangeSpeed: Boolean
            get() =
                state.value.currentPlayback?.let { it.backend == PlayerBackend.MPV || it.audioDecoder != null } == true

        override fun openGroupItem(queue: GroupQueue): Boolean {
            // Nobody answers, or this TV is to stop at the end: it stays where it is
            if (state.value.askStillWatching || sleep.value.choice == SleepChoice.END_OF_ITEM) {
                together.leave()
                return false
            }
            val itemId = queue.itemId ?: return false
            finishedEpisode = null
            viewModelScope.launchDefault {
                playlistMutex.withLock {
                    val before =
                        state.value.playlist.items
                            .getOrNull(state.value.playlistIndex)
                    // Going on past a watched one marks it, as leaving it here would
                    if (queue.itemIds.indexOf(before?.id) in 0..<queue.index) watchedByNext()?.let { watchedOnStop = it }
                    cancelUpNextEpisode()
                    if (before?.id != watchedOnStop) refreshLeftItem(state.value)
                    loadGroupQueue(queue)
                    val item =
                        state.value.playlist.items
                            .firstOrNull { it.id == itemId }
                    if (item == null) {
                        together.leave()
                        return@withLock
                    }
                    playlistJob?.cancel()
                    playlistJob =
                        viewModelScope.launchDefault {
                            if (!play(item, queue.startPositionTicks / SyncPolicy.TICKS_PER_MS)) together.leave()
                        }
                }
            }
            return true
        }

        override fun onGroupQueue(queue: GroupQueue) {
            viewModelScope.launchDefault {
                playlistMutex.withLock { loadGroupQueue(queue) }
            }
        }

        /** The queue shown is the group's */
        private suspend fun loadGroupQueue(queue: GroupQueue) {
            val known =
                state.value.playlist.items
                    .associateBy { it.id }
            val missing = queue.itemIds.filterNot { it in known }
            val read =
                if (missing.isEmpty()) {
                    emptyMap()
                } else {
                    try {
                        api.libraryApi
                            .getItems(
                                userId = serverRepository.currentUser?.id,
                                ids = missing,
                                fields = QueueItemFields,
                            ).content.items
                            .associate { it.id to PlaylistItem.Media(BaseItem(it, false)) }
                    } catch (ex: CancellationException) {
                        throw ex
                    } catch (ex: Exception) {
                        Timber.w("The group's queue cannot be read: %s", ex.javaClass.simpleName)
                        emptyMap()
                    }
                }
            val items = queue.itemIds.mapNotNull { known[it] ?: read[it] }
            val index = items.indexOfFirst { it.id == queue.itemId }
            if (index >= 0) _state.update { it.copy(playlist = Playlist(items), playlistIndex = index) }
        }

        fun addSleepTime() = sleepTimer.addMinutes(15)

        fun closeSleepWarning() = sleepTimer.closeWarning()

        private fun sleepTimeReached() {
            // The player was left: there is nothing to pause
            if (released) return
            if (state.value.nextUp != null) _state.update { it.copy(nextUpHeld = true) }
            if (playlistJob?.isActive == true || state.value.currentPlayback == null) pauseWhenStarted = true
            // Only this TV stops: the group goes on
            if (withGroup) together.leave()
            if (this::player.isInitialized) player.pause()
            if (state.value.nextUp == null) controllerViewState.showControls()
        }

        /** A video chosen by hand is not what the timer was waiting on */
        private fun chosenByHand() {
            pauseWhenStarted = false
            if (sleep.value.choice == SleepChoice.END_OF_ITEM) sleepTimer.off()
        }

        /**
         * Wholphin-Personal: with "End of episode" nothing starts after the video which ended
         *
         * @return false if the timer is not about that, so the normal rules apply
         */
        private fun stopAtEndOfItem(): Boolean {
            if (sleep.value.choice != SleepChoice.END_OF_ITEM || currentItem is PlaylistItem.Intro) return false
            sleepTimer.off()
            val next =
                state.value.upcomingItems
                    .filterIsInstance<PlaylistItem.Media>()
                    .firstOrNull()
            when {
                next == null -> {
                    navigationManager.goBack()
                }

                preferences.appPreferences.playbackPreferences.showNextUpWhen == ShowNextUpWhen.NEXT_UP_NEVER -> {
                    controllerViewState.showControls()
                }

                else -> {
                    _state.update { it.copy(nextUp = next.item, askStillWatching = false, nextUpHeld = true, nextUpBeforeEnd = false) }
                }
            }
            return true
        }

        private var trackChangeListener: TracksChangedListener? = null
        private val jobs = mutableListOf<Job>()
        private var subscribeJob: Job? = null
        private var trickplayPrefetchJob: Job? = null

        private val isPlaylist = destination is Destination.PlaybackList

        val subtitleSearchState = MutableStateFlow(SubtitleSearchState())

        val currentUserDto = serverRepository.currentUserDtoFlow

        @VisibleForTesting
        val initJob: Job

        init {
            initJob =
                viewModelScope.launchIO {
                    addCloseable {
                        screensaverService.keepScreenOn(false)
                        disconnectPlayer()
                        // Wholphin-Personal: or the listener would keep this ViewModel alive
                        if (SeekCommands.listener === appSeeks) SeekCommands.listener = null
                    }
                    init()
                }
        }

        private fun disconnectPlayer() {
            if (this@PlaybackViewModel::player.isInitialized) {
                player.removeListener(this@PlaybackViewModel)
                (player as? ExoPlayer)?.removeAnalyticsListener(this@PlaybackViewModel)

                this@PlaybackViewModel.activityListener?.let {
                    releaseActivityListener(it)
                    player.removeListener(it)
                }
                // Its end is said: the next stream has its own
                activityListener = null
                this@PlaybackViewModel.trackChangeListener?.let {
                    player.removeListener(it)
                }
                player.release()
                mediaSession?.release()
            }
            jobs.forEach { it.cancel() }
            trickplayPrefetchJob?.cancel()
        }

        private suspend fun createPlayer(
            isHdr: Boolean,
            is4k: Boolean,
        ) {
            val softwareDecoding =
                !preferences.appPreferences.playbackPreferences.mpvOptions.enableHardwareDecoding
            val requestBackend =
                (destination as? Destination.Playback)?.backend
                    ?: preferences.appPreferences.playbackPreferences.playerBackend
            val playerBackend =
                when (requestBackend) {
                    PlayerBackend.UNRECOGNIZED,
                    PlayerBackend.EXO_PLAYER,
                    -> PlayerBackend.EXO_PLAYER

                    PlayerBackend.MPV -> PlayerBackend.MPV

                    PlayerBackend.PREFER_MPV -> if (isHdr || (is4k && softwareDecoding)) PlayerBackend.EXO_PLAYER else PlayerBackend.MPV

                    PlayerBackend.EXTERNAL_PLAYER -> throw IllegalStateException("Cannot use this for external playback")
                }

            Timber.d("Selected backend: %s", playerBackend)
            if (currentPlayer.value?.backend != playerBackend) {
                Timber.i("Switching player backend to %s", playerBackend)
                withContext(WholphinDispatchers.Main) {
                    disconnectPlayer()
                }

                val playerCreation =
                    playerFactory.createVideoPlayer(
                        playerBackend,
                        preferences.appPreferences,
                    )
                this.player = playerCreation.player
                currentPlayer.update {
                    PlayerInstance(playerCreation.player, playerBackend, playerCreation.assHandler)
                }
                configurePlayer()
            }
        }

        private fun configurePlayer() {
            player.addListener(this)
            SeekCommands.listener = appSeeks
            (player as? ExoPlayer)?.addAnalyticsListener(this)
            subscribeToWebSocket()
            jobs.add(listenForTranscodeReason())
            val sessionPlayer =
                MediaSessionPlayer(
                    player,
                    preferences.appPreferences.playbackPreferences,
                )
            mediaSession = playerFactory.createMediaSession(sessionPlayer)
        }

        /**
         * Initialize from the UI to start playback
         */
        private suspend fun init() {
            viewModelScope.launchIO { prepareNextItems() }
            musicService.stop()
            this.preferences = userPreferencesService.getCurrent()
            val maxBitrate =
                preferences.appPreferences.playbackPreferences.maxBitrate
                    .takeIf { it > 0 } ?: AppPreference.DEFAULT_BITRATE
            _state.update {
                it.copy(
                    nextUp = null,
                    maxBitrate = maxBitrate,
                )
            }
            if (preferences.appPreferences.playbackPreferences.refreshRateSwitching) {
                addCloseable { refreshRateService.resetRefreshRate() }
            }
            controllerViewState.hideMilliseconds =
                preferences.appPreferences.playbackPreferences.controllerTimeoutMs
            this.forceTranscoding =
                (destination as? Destination.Playback)?.forceTranscoding ?: false
            var positionMs: Long
            val forceTranscoding: Boolean

            val itemId =
                when (val d = destination) {
                    is Destination.Playback -> {
                        positionMs = d.positionMs
                        forceTranscoding = d.forceTranscoding
                        d.itemId
                    }

                    is Destination.PlaybackList -> {
                        positionMs = 0
                        forceTranscoding = false
                        d.itemId
                    }

                    else -> {
                        throw IllegalArgumentException("Destination not supported: $destination")
                    }
                }
            this.itemId = itemId
            // Wholphin-Personal: opened by the group, or else a group entered just before is left
            val group = together.sync.queue?.takeIf { together.state.value.group != null && it.itemId == itemId }
            if (group != null && !released) together.attach(this) else together.leave()
            // Wholphin-Personal: before the item is read, which may be from before the end was reported
            val leftAt = PlaybackReports.leftAt(itemId)
            val queriedItem = api.libraryApi.getItem(itemId).content
            if ((destination as? Destination.Playback)?.resume == true && queriedItem.type.playable) {
                // Continuing: what the card or the cover knew may be old
                val server =
                    queriedItem.userData
                        ?.playbackPositionTicks
                        ?.ticks
                        ?.inWholeMilliseconds
                        ?.takeIf { it > 0 }
                positionMs = leftAt ?: server ?: positionMs
            }
            val playlistItem =
                if (queriedItem.type.playable) {
                    PlaylistItem.Media(BaseItem(queriedItem, false))
                } else {
                    val playlistResult =
                        if (destination is Destination.PlaybackList) {
                            playlistCreator.createFrom(
                                item = queriedItem,
                                startIndex = destination.startIndex ?: 0,
                                sortAndDirection = destination.sortAndDirection,
                                shuffled = destination.shuffle,
                                recursive = destination.recursive,
                                filter = destination.filter,
                            )
                        } else {
                            val shuffled =
                                if (destination is Destination.Playback) {
                                    destination.shuffle
                                } else {
                                    false
                                }
                            // Try to create a playlist
                            playlistCreator.createFrom(
                                item = queriedItem,
                                // Wholphin-Personal: a collection keeps its own order
                                sortAndDirection =
                                    SortAndDirection.DEFAULT.takeIf { queriedItem.type != BaseItemKind.BOX_SET },
                                recursive = true,
                                shuffled = shuffled,
                            )
                        }
                    when (val r = playlistResult) {
                        is PlaylistCreationResult.Error -> {
                            _state.update { it.copy(loading = LoadingState.Error(r.message, r.ex)) }
                            return
                        }

                        is PlaylistCreationResult.Success -> {
                            if (r.playlist.items.isEmpty()) {
                                showToast(context, "Playlist is empty", Toast.LENGTH_SHORT)
                                navigationManager.goBack()
                                return
                            }
                            _state.update {
                                it.copy(playlist = r.playlist)
                            }
                            r.playlist.items.first()
                        }
                    }
                }

            viewModelScope.launch(ExceptionHandler()) { controllerViewState.observe() }

            val intros =
                // If not resuming playback & cinema mode is enabled, get potential intros
                if (positionMs == 0L && preferences.appPreferences.playbackPreferences.cinemaMode && group == null) {
                    api.libraryApi
                        .getIntros(
                            itemId = playlistItem.id,
                            userId = serverRepository.currentUser?.id,
                        ).content.items
                        .map {
                            PlaylistItem.Intro(BaseItem(it))
                        }
                } else {
                    emptyList()
                }
            val firstItem =
                if (intros.isNotEmpty()) {
                    Timber.v("Got %s intros", intros.size)
                    _state.update {
                        it.copy(playlist = Playlist(intros + it.playlist.items))
                    }
                    intros.first()
                } else {
                    playlistItem
                }

            val played =
                play(
                    firstItem,
                    positionMs,
                    forceTranscoding,
                    // Just read, unlike those of a queue
                    complete = firstItem.id == queriedItem.id,
                )
            if (!played) {
                playNextUp()
            }

            if (group != null) {
                together.sync.queue?.let { latest -> playlistMutex.withLock { loadGroupQueue(latest) } }
            } else if (!isPlaylist) {
                val result =
                    try {
                        playlistCreator.createFrom(
                            item = queriedItem,
                            movieCollectionNextUp = preferences.appPreferences.playbackPreferences.movieCollectionNextUp,
                            includePrevious = true,
                        )
                    } catch (ex: CancellationException) {
                        throw ex
                    } catch (ex: Exception) {
                        // Already tried twice: what plays goes on, without a next one
                        Timber.e(ex, "No queue for %s", queriedItem.id)
                        return
                    }
                if (result is PlaylistCreationResult.Success && result.playlist.items.isNotEmpty()) {
                    playlistMutex.withLock {
                        _state.update {
                            it.copy(
                                playlist = Playlist(result.previous + it.playlist.items + result.playlist.items),
                                // Whatever is playing moves after the previous items
                                playlistIndex = it.playlistIndex + result.previous.size,
                            )
                        }
                    }
                }
            }
        }

        /** Wholphin-Personal: a random order is never continuing the series */
        private val shuffled =
            (destination as? Destination.Playback)?.shuffle == true ||
                (destination as? Destination.PlaybackList)?.shuffle == true

        /** Wholphin-Personal: how many items are being read before they play */
        private val itemsBeingRead = AtomicInteger()

        /**
         * Wholphin-Personal: an item of the queue with its versions, tracks, chapters & trickplay, as they are now
         *
         * Throws if it cannot be read & the queue does not have them
         */
        private suspend fun complete(entry: PlaylistItem): PlaylistItem {
            if (entry !is PlaylistItem.Media) return entry
            itemsBeingRead.incrementAndGet()
            try {
                val item =
                    try {
                        api.libraryApi.getItem(entry.id).content
                    } catch (ex: CancellationException) {
                        throw ex
                    } catch (ex: Exception) {
                        Timber.w(ex, "Error reading queue item %s", entry.id)
                        if (entry.item.data.mediaSources != null) return entry
                        api.libraryApi.getItem(entry.id).content
                    }
                return entry.copy(item = BaseItem(item, false)).also { updateQueueItem(it.item) }
            } finally {
                itemsBeingRead.decrementAndGet()
            }
        }

        /** Wholphin-Personal: Next Up also shows the quality of the item, so the next one is read before it is needed */
        private suspend fun prepareNextItems() {
            state
                .map { it.nextItem() }
                .distinctUntilChangedBy { it?.id }
                .collectLatest { next ->
                    if (next !is PlaylistItem.Media || next.item.data.mediaSources != null) return@collectLatest
                    try {
                        updateQueueItem(BaseItem(api.libraryApi.getItem(next.id).content, false))
                    } catch (ex: CancellationException) {
                        throw ex
                    } catch (ex: Exception) {
                        Timber.w(ex, "Error reading the next queue item %s", next.id)
                    }
                }
        }

        private fun updateQueueItem(updated: BaseItem) {
            _state.update { state ->
                state.copy(
                    playlist =
                        Playlist(
                            state.playlist.items.map {
                                if (it is PlaylistItem.Media && it.id == updated.id) it.copy(item = updated) else it
                            },
                        ),
                    nextUp = if (state.nextUp?.id == updated.id) updated else state.nextUp,
                )
            }
        }

        internal fun updateCurrentPlayback(block: (CurrentPlayback?) -> CurrentPlayback?) {
            _state.update {
                it.copy(currentPlayback = block.invoke(it.currentPlayback))
            }
        }

        /**
         * Play an item
         *
         * @param queueItem the item to play
         * @param complete whether [queueItem] was just read with all of its fields, unlike the items of a queue
         * @param positionMs the starting playback position in milliseconds
         * @param itemPlayback the parameters for playback such chosen subtitle or audio streams
         * @param forceTranscoding whether the user has requested to force playback via transcoding
         */
        private suspend fun play(
            queueItem: PlaylistItem,
            positionMs: Long,
            forceTranscoding: Boolean = this.forceTranscoding,
            complete: Boolean = false,
        ): Boolean =
            withContext(WholphinDispatchers.IO) {
                // Wholphin-Personal: the subtitle texts read for another title are dropped
                subtitleText.forTitle(queueItem.id)
                // New item, so we can clear the media segment tracker & subtitle cues
                resetSegmentState()
                _state.update { it.copy(subtitleCues = emptyList()) }

                val playlistItem =
                    try {
                        if (complete) queueItem else complete(queueItem)
                    } catch (ex: CancellationException) {
                        throw ex
                    } catch (ex: Exception) {
                        Timber.e(ex, "Cannot play %s", queueItem.id)
                        onMain { currentPlayer.value?.player?.pause() }
                        _state.update { it.copy(loading = LoadingState.Error(ex)) }
                        // Not skipped: the next one would most likely fail too
                        return@withContext true
                    }
                val item =
                    when (playlistItem) {
                        is PlaylistItem.Intro -> playlistItem.item
                        is PlaylistItem.Media -> playlistItem.item
                    }

                Timber.i("Playing ${item.id}")

                viewModelScope.launchIO {
                    // Starting playback, so want to invalidate the last played timestamp for this item
                    datePlayedService.invalidate(item)
                }

                if (item.type !in supportItemKinds) {
                    showToast(
                        context,
                        "Unsupported type '${item.type}', skipping...",
                        Toast.LENGTH_SHORT,
                    )
                    return@withContext false
                }
                loadedItemId = null
                this@PlaybackViewModel.currentItem = playlistItem
                this@PlaybackViewModel.itemId = item.id
                continuingSeries = !shuffled && followsEpisode(finishedEpisode, item.data)

                val isLiveTv = item.type == BaseItemKind.TV_CHANNEL
                val base = item.data

                // Use the provided playback parameters or else check if the database has some
                val itemPlayback =
                    serverRepository.currentUser?.let { user ->
                        itemPlaybackDao.getItem(user, base.id)?.let {
                            Timber.v("Fetched itemPlayback from DB: %s", it)
                            if (it.sourceId != null) {
                                it
                            } else {
                                null
                            }
                        }
                    }
                val usualSource =
                    if (!isLiveTv) {
                        streamChoiceService.chooseSource(base, itemPlayback)
                    } else {
                        null
                    }
                // Wholphin-Personal: in a group, versions of different length give way to the main one
                val mediaSource = (if (withGroup) groupSource(base.id, base.mediaSources) else null) ?: usualSource
                // Then nothing is saved, & the numbers saved for another version do not count
                groupOnlyVersion = mediaSource?.id != usualSource?.id
                val playbackChoice = itemPlayback.takeUnless { groupOnlyVersion }
                if (groupOnlyVersion && itemPlayback?.sourceId != null) {
                    showToast(context, context.getString(R.string.personal_together_main_version), Toast.LENGTH_LONG)
                }

                val audioStc =
                    streamChoiceService.getSeriesTrackChoices(
                        base,
                        SeriesTrackChoiceType.AUDIO,
                    )
                val subtitleStc =
                    streamChoiceService.getSeriesTrackChoices(
                        base,
                        SeriesTrackChoiceType.SUBTITLE,
                    )

                if (mediaSource == null && !isLiveTv) {
                    showToast(
                        context,
                        "Item has no media sources, skipping...",
                        Toast.LENGTH_SHORT,
                    )
                    return@withContext false
                }

                val videoStream =
                    mediaSource
                        ?.mediaStreams
                        ?.firstOrNull { it.type == MediaStreamType.VIDEO }
                        ?.let {
                            val isHdr =
                                it.videoRange == VideoRange.HDR ||
                                    (it.videoRangeType != VideoRangeType.SDR && it.videoRangeType != VideoRangeType.UNKNOWN)
                            // Often times 4k movies have a wider aspect ratio so the height is lower even though the width is still 3840
                            val is4k = (it.width ?: 0) > 2560 || (it.height ?: 0) > 1440
                            SimpleVideoStream(it.index, isHdr, is4k)
                        }

                // Create the correct player for the media
                createPlayer(videoStream?.hdr == true, videoStream?.is4k == true)

                val subtitleStreams = mediaSource?.let { getSubtitleStreams(mediaSource) }.orEmpty()
                val audioStreams = mediaSource?.let { getAudioStreams(mediaSource) }.orEmpty()
                val audioResult =
                    mediaSource?.let {
                        streamChoiceService
                            .chooseAudioStream(
                                source = mediaSource,
                                item = base,
                                itemPlayback = playbackChoice,
                                stc = audioStc,
                                prefs = preferences,
                            )
                    }
                val audioIndex = audioResult?.stream?.index

                val subtitleIndex =
                    mediaSource?.let {
                        streamChoiceService
                            .chooseSubtitleStream(
                                item = base,
                                source = mediaSource,
                                audioStream = audioResult?.stream,
                                itemPlayback = playbackChoice,
                                stc = subtitleStc,
                                prefs = preferences,
                            )?.stream
                            ?.index
                    }
                Timber.d(
                    "Selected mediaSource=%s, audioIndex=%s, subtitleIndex=%s",
                    mediaSource?.id,
                    audioIndex,
                    subtitleIndex,
                )

                val trickPlayInfo =
                    mediaSource?.id?.let { sourceId ->
                        item.data.trickplay
                            ?.get(sourceId)
                            ?.values
                            ?.firstOrNull()
                    }

                // One sheet at a time now, so the previous item must stop
                trickplayPrefetchJob?.cancel()
                trickPlayInfo?.let { trickplayInfo ->
                    mediaSource.runTimeTicks?.ticks?.let { duration ->
                        trickplayPrefetchJob =
                            viewModelScope.launchIO {
                                prefetchTrickplay(
                                    duration,
                                    trickplayInfo,
                                    mediaSource.id?.toUUIDOrNull(),
                                    positionMs,
                                )
                            }
                    }
                }

                val chapters = Chapter.fromDto(base)
                _state.update {
                    it.copy(
                        currentItemPlayback = playbackChoice,
                        currentPlayback = null,
                    )
                }
                updateCurrentMedia {
                    CurrentMediaInfo(
                        sourceId = mediaSource?.id,
                        videoStream = videoStream,
                        audioStreams = audioStreams,
                        subtitleStreams = subtitleStreams,
                        chapters = chapters,
                        trickPlayInfo = trickPlayInfo,
                    )
                }
                withContext(WholphinDispatchers.Main) {
                    changeStreams(
                        item = item,
                        audioIndex = audioIndex,
                        subtitleIndex = subtitleIndex,
                        positionMs = if (positionMs > 0) positionMs else C.TIME_UNSET,
                        sourceId = mediaSource?.id,
                        enableDirectPlay = !forceTranscoding,
                        enableDirectStream = !forceTranscoding,
                    )
                    player.prepare()
                    if (pauseWhenStarted) {
                        pauseWhenStarted = false
                        player.pause()
                    } else if (withGroup) {
                        // The group says when to start
                        player.pause()
                    } else {
                        player.play()
                    }
                    loadedItemId = item.id
                    if (withGroup) together.sync.onItemLoaded(item.id)
                }
                listenForSegments(item.id)
                updateMovieDetailsDestination(playlistItem)
                return@withContext true
            }

        /**
         * Change which streams (ie audio or subtitle) are active
         */
        @OptIn(UnstableApi::class)
        internal suspend fun changeStreams(
            item: BaseItem,
            sourceId: String?,
            audioIndex: Int?,
            subtitleIndex: Int?,
            positionMs: Long = 0,
            enableDirectPlay: Boolean = !this.forceTranscoding,
            enableDirectStream: Boolean = !this.forceTranscoding,
            maxBitrate: Long = this.state.value.maxBitrate,
            /** Wholphin-Personal: false when asking again, with the numbers the server has now */
            canRenumber: Boolean = true,
        ): Unit =
            withContext(WholphinDispatchers.IO) {
                // Wholphin-Personal: the subtitles of a rewind end before anything else changes
                stopRewindSubtitles()
                rewindSkips.reset()
                val itemId = item.id
                // Whose numbers the indexes are
                val requestedSource = item.data.mediaSources?.firstOrNull { it.id == sourceId }

                trackChangeListener?.let { onMain { player.removeListener(it) } }
                trackChangeListener = null

                state.value.currentPlayback?.let { currentPlayback ->
                    if (canRenumber &&
                        currentPlayback.item.id == item.id &&
                        currentPlayback.playMethod == PlayMethod.DIRECT_PLAY &&
                        enableDirectPlay &&
                        state.value.maxBitrate == maxBitrate
                    ) {
                        val wasSuccessful =
                            changeStreamsDirectPlay(
                                currentPlayback = currentPlayback,
                                audioIndex = audioIndex,
                                subtitleIndex = subtitleIndex,
                            )
                        if (wasSuccessful) return@withContext
                    }
                }

                Timber.i(
                    "changeStreams (%s): audioIndex=%s, subtitleIndex=%s, enableDirectPlay=%s, enableDirectStream=%s, positionMs=%s, maxBitrate=%s",
                    itemId,
                    audioIndex,
                    subtitleIndex,
                    enableDirectPlay,
                    enableDirectStream,
                    positionMs,
                    maxBitrate,
                )
                _state.update { it.copy(maxBitrate = maxBitrate) }

                val reloading =
                    withGroup && state.value.currentPlayback
                        ?.item
                        ?.id == item.id
                if (reloading) onMain { together.sync.reload() }

                val response by
                    api.mediaInfoApi
                        .getPostedPlaybackInfo(
                            itemId,
                            PlaybackInfoDto(
                                startTimeTicks = null,
                                deviceProfile =
                                    if (currentPlayer.value!!.backend == PlayerBackend.EXO_PLAYER) {
                                        deviceProfileService.getOrCreateDeviceProfile(
                                            preferences.appPreferences,
                                            serverRepository.currentServer?.serverVersion,
                                        )
                                    } else {
                                        mpvDeviceProfile
                                    },
                                maxAudioChannels = null,
                                audioStreamIndex = audioIndex,
                                subtitleStreamIndex = subtitleIndex,
                                mediaSourceId = sourceId,
                                alwaysBurnInSubtitleWhenTranscoding = false,
                                maxStreamingBitrate = maxBitrate.toInt(),
                                enableDirectPlay = enableDirectPlay,
                                enableDirectStream = enableDirectStream,
                                allowVideoStreamCopy = enableDirectStream,
                                allowAudioStreamCopy = enableDirectStream,
                                enableTranscoding = true,
                                autoOpenLiveStream = true,
                            ),
                        )
                if (response.errorCode != null) {
                    Timber.e("Error in PostedPlaybackInfo: %s", response.errorCode)
                    _state.update { it.copy(loading = LoadingState.Error(response.errorCode?.serialName)) }
                    return@withContext
                }
                val source = response.mediaSources.firstOrNull()
                if (canRenumber && source != null && source.id == requestedSource?.id &&
                    !requestedSource?.mediaStreams.isNullOrEmpty() && !source.isNumberedAs(requestedSource)
                ) {
                    // Wholphin-Personal, from upstream PR 2030: a subtitle was added or removed since the item was read
                    val newAudio = requestedSource.indexIn(source, audioIndex, MediaStreamType.AUDIO)
                    val newSubtitle = requestedSource.indexIn(source, subtitleIndex, MediaStreamType.SUBTITLE)
                    Timber.i("Tracks renumbered: audio %s->%s, subtitle %s->%s", audioIndex, newAudio, subtitleIndex, newSubtitle)
                    val renumbered = useSource(item, source)
                    if (newAudio != audioIndex || newSubtitle != subtitleIndex) {
                        // The answer is about the old numbers
                        changeStreams(
                            item = renumbered,
                            sourceId = sourceId,
                            audioIndex = newAudio,
                            subtitleIndex = newSubtitle,
                            positionMs = positionMs,
                            enableDirectPlay = enableDirectPlay,
                            enableDirectStream = enableDirectStream,
                            maxBitrate = maxBitrate,
                            canRenumber = false,
                        )
                        return@withContext
                    }
                }
                source?.let { source ->
                    val mediaUrl =
                        if (source.supportsDirectPlay) {
                            if (source.isRemote && source.path.isNotNullOrBlank()) {
                                Timber.i("Playback is remote for source: %s", source.id)
                                source.path
                            } else {
                                api.videoApi.getVideoStreamUrl(
                                    itemId = itemId,
                                    mediaSourceId = source.id,
                                    liveStreamId = source.liveStreamId,
                                    static = true,
                                    tag = source.eTag,
                                    playSessionId = response.playSessionId,
                                )
                            }
                        } else if (source.supportsDirectStream) {
                            source.transcodingUrl?.let(api::createUrl)
                        } else {
                            source.transcodingUrl?.let(api::createUrl)
                        }
                    if (mediaUrl.isNullOrBlank()) {
                        _state.update {
                            it.copy(
                                loading =
                                    LoadingState.Error(
                                        "Unable to get media URL from the server. Do you have permission to view and/or transcode?",
                                    ),
                            )
                        }
                        return@withContext
                    }
                    val transcodeType =
                        when {
//                        playerBackend == PlayerBackend.MPV -> PlayMethod.DIRECT_PLAY
                            source.supportsDirectPlay -> PlayMethod.DIRECT_PLAY

                            source.supportsDirectStream -> PlayMethod.DIRECT_STREAM

                            source.supportsTranscoding -> PlayMethod.TRANSCODE

                            else -> throw Exception("No supported playback method")
                        }
                    Timber.i("Playback decision for $itemId: $transcodeType")

                    val externalSubtitleCount = source.externalSubtitlesCount

                    val externalSubtitle =
                        source.findExternalSubtitle(subtitleIndex)?.let {
                            Timber.v("Using externally delivered subtitle tracks %s", subtitleIndex)
                            it.deliveryUrl?.let { deliveryUrl ->
                                val subtitleUrl = api.createUrl(deliveryUrl)
                                var flags = 0
                                if (it.isForcedSubtitle) flags = flags.or(C.SELECTION_FLAG_FORCED)
                                if (it.isDefault) flags = flags.or(C.SELECTION_FLAG_DEFAULT)
                                MediaItem.SubtitleConfiguration
                                    .Builder(
                                        subtitleUrl.toUri(),
                                    ).setId("e:${it.index}")
                                    // The server may convert it, for example mov_text to vtt, & still say the old codec
                                    .setMimeType(
                                        subtitleMimeTypes[MimeTypeMap.getFileExtensionFromUrl(subtitleUrl).orEmpty().lowercase()]
                                            ?: subtitleMimeTypes[it.codec],
                                    ).setLanguage(it.language)
                                    .setLabel(it.title)
                                    .setSelectionFlags(flags)
                                    .build()
                            }
                        }

                    Timber.v(
                        "subtitleIndex=$subtitleIndex, externalSubtitleCount=$externalSubtitleCount, externalSubtitle=$externalSubtitle",
                    )

                    // Wholphin-Personal: the media session shows no spoiler either
                    val spoilers = Spoilers.of(preferences.appPreferences)
                    val mediaItem =
                        MediaItem
                            .Builder()
                            .setMediaId(itemId.toString())
                            .setMediaMetadata(
                                spoilers.display(item, context.resources).toMediaMetadata(
                                    imageUrlService.getItemImageUrl(
                                        item,
                                        ImageType.PRIMARY,
                                        useSeriesForPrimary = true,
                                        blur = spoilers.hides(item),
                                    ),
                                ),
                            ).setUri(mediaUrl.toUri())
                            .setSubtitleConfigurations(listOfNotNull(externalSubtitle))
                            .apply {
                                when (source.container) {
                                    Codec.Container.HLS -> setMimeType(MimeTypes.APPLICATION_M3U8)
                                    Codec.Container.DASH -> setMimeType(MimeTypes.APPLICATION_MPD)
                                }
                            }.build()

                    val playback =
                        CurrentPlayback(
                            item = item,
                            tracks = listOf(),
                            backend = currentPlayer.value!!.backend,
                            playMethod = transcodeType,
                            playSessionId = response.playSessionId,
                            liveStreamId = source.liveStreamId,
                            mediaSourceInfo = source,
                            audioIndex = audioIndex ?: TrackIndex.DISABLED,
                            subtitleIndex = subtitleIndex ?: TrackIndex.DISABLED,
                        )

                    preferences.appPreferences.playbackPreferences.let { prefs ->
                        source.mediaStreams
                            ?.firstOrNull { it.type == MediaStreamType.VIDEO }
                            ?.let { stream ->
                                refreshRateService.changeRefreshRate(
                                    stream = stream,
                                    switchRefreshRate = prefs.refreshRateSwitching,
                                    switchResolution = prefs.resolutionSwitching,
                                )
                            }
                    }
                    withContext(WholphinDispatchers.Main) {
                        // TODO, don't need to release & recreate when switching streams
                        this@PlaybackViewModel.activityListener?.let {
                            releaseActivityListener(it)
                            player.removeListener(it)
                        }

                        val playbackItemState = PlaybackItemState(playback)
                        val activityListener =
                            TrackActivityPlaybackListener(
                                api = api,
                                player = player,
                                getState = { playbackItemState },
                                startPositionMs = positionMs,
                            )
                        player.addListener(activityListener)
                        this@PlaybackViewModel.activityListener = activityListener

                        _state.update {
                            it.copy(
                                loading = LoadingState.Success,
                                currentPlayback = playback,
                            )
                        }
                        player.setMediaItem(
                            mediaItem,
                            positionMs,
                        )
                        val onFailure: () -> Unit = {
                            if (player is MpvPlayer && externalSubtitle != null) {
                                // MpvPlayer may change tracks more than once to add external subtitles
                                trackChangeListener?.let { player.addListener(it) }
                            } else if (transcodeType == PlayMethod.TRANSCODE) {
                                // From upstream PR 2252: asking again would give the same answer, forever
                                Timber.w("Failed to select tracks while transcoding, not retrying")
                                updateCurrentPlayback { it?.copy(subtitleIndex = TrackIndex.DISABLED) }
                                viewModelScope.launchIO { tellSubtitleMissing() }
                            } else {
                                viewModelScope.launchIO {
                                    changeStreams(
                                        item = item,
                                        sourceId = sourceId,
                                        audioIndex = audioIndex,
                                        subtitleIndex = subtitleIndex,
                                        positionMs = positionMs,
                                        enableDirectPlay = false,
                                        // Direct play falls back to direct stream, which falls back to transcoding
                                        enableDirectStream = transcodeType == PlayMethod.DIRECT_PLAY,
                                    )
                                }
                            }
                        }
                        val onTracksChangedListener =
                            if (transcodeType == PlayMethod.DIRECT_PLAY && (audioIndex != null || subtitleIndex != null)) {
                                TracksChangedListener(
                                    player = player,
                                    audioIndex = audioIndex,
                                    subtitleIndex = subtitleIndex,
                                    source = source,
                                    onFailure = onFailure,
                                )
                            } else if (externalSubtitle != null) {
                                TracksChangedListener(
                                    player = player,
                                    audioIndex = null, // Do not manually activate audio
                                    subtitleIndex = subtitleIndex,
                                    source = source,
                                    onFailure = onFailure,
                                )
                            } else {
                                null
                            }
                        onTracksChangedListener?.let {
                            player.addListener(it)
                            this@PlaybackViewModel.trackChangeListener = it
                        }

                        if (reloading) together.sync.reloaded()

                        if (subtitleIndex != null) {
                            viewModelScope.launchIO { loadSubtitleDelay() }
                        }
                    }
                }
            }

        /** Wholphin-Personal: the item being played & the lists of its tracks as the server has them now */
        private suspend fun useSource(
            item: BaseItem,
            source: MediaSourceInfo,
        ): BaseItem {
            val sources =
                item.data.mediaSources
                    .orEmpty()
                    .map { if (it.id == source.id) source else it }
            val updated = item.copy(data = item.data.copy(mediaSources = sources))
            currentItem =
                when (val current = currentItem) {
                    is PlaylistItem.Intro -> current.copy(item = updated)
                    is PlaylistItem.Media -> current.copy(item = updated)
                }
            updateCurrentMedia {
                it.copy(audioStreams = getAudioStreams(source), subtitleStreams = getSubtitleStreams(source))
            }
            return updated
        }

        /**
         * If direct playing, can try to switch tracks without playback restarting
         * Except for external subtitles
         */
        @OptIn(UnstableApi::class)
        private suspend fun changeStreamsDirectPlay(
            currentPlayback: CurrentPlayback,
            audioIndex: Int?,
            subtitleIndex: Int?,
        ): Boolean =
            withContext(WholphinDispatchers.IO) {
                Timber.v("changeStreams direct play")

                // TODO Better way to handle unsupported types in general is needed
                // This is a workaround for switching to a non AC3 track when the user wants audio transcoded to AC3
                if (preferences.appPreferences.experimentalPreferences.enabled { preferAc3Surround } && audioIndex != null) {
                    currentPlayback.mediaSourceInfo.mediaStreams
                        .orEmpty()
                        .firstOrNull { it.index == audioIndex }
                        ?.let {
                            if (it.channels.gt(2) && it.codec != Codec.Audio.AC3) {
                                // User wants to transcode audio into AC3
                                return@withContext false
                            }
                        }
                }

                val source = currentPlayback.mediaSourceInfo
                val externalSubtitle = source.findExternalSubtitle(subtitleIndex)

                if (externalSubtitle == null) {
                    val result =
                        withContext(WholphinDispatchers.Main) {
                            TrackSelectionUtils.createTrackSelections(
                                onMain { player.trackSelectionParameters },
                                onMain { player.currentTracks },
                                audioIndex,
                                subtitleIndex,
                                source,
                            )
                        }
                    if (result.bothSelected) {
                        onMain { player.trackSelectionParameters = result.trackSelectionParameters }
                        Timber.d("Changes tracks audio=$audioIndex, subtitle=$subtitleIndex")
                        _state.update {
                            it.copy(
                                currentPlayback =
                                    (it.currentPlayback ?: currentPlayback).copy(
                                        tracks = checkForSupport(onMain { player.currentTracks }),
                                    ),
                            )
                        }
                        loadSubtitleDelay()
                        return@withContext true
                    }
                } else {
                    Timber.v("changeStreams direct play, external subtitle was requested")
                }
                return@withContext false
            }

        /** Wholphin-Personal: the change of audio which also chooses the subtitles */
        private var audioChangeJob: Job? = null

        fun changeAudioStream(index: Int) {
            // Wholphin-Personal: "Do not change" is as it always was
            if (preferences.appPreferences.playbackPreferences.subtitlesAfterAudioChange == AudioChangeSubtitles.UNCHANGED) {
                viewModelScope.launchIO { switchAudio(index) }
                return
            }
            // One at a time, as the on & off button: the subtitles are chosen from what there is now
            if (subtitleJob?.isActive == true) return
            subtitleJob = viewModelScope.launchIO { switchAudio(index) }.also { audioChangeJob = it }
        }

        private suspend fun switchAudio(index: Int) {
            val currentPlayback = state.value.currentPlayback
            if (currentPlayback == null) {
                Timber.w("Trying to change audio, but currentPlayback is null")
                return
            }
            Timber.d("Changing audio track to %s", index)
            rememberAudioChange(currentPlayback, index)
            // Wholphin-Personal: null when the subtitles are not to be chosen along with it
            val plan = planSubtitlesFor(currentPlayback, index)
            val subtitleIndex: Int
            if (plan == null) {
                saveTrackSelection(index, MediaStreamType.AUDIO)
                subtitleIndex = currentPlayback.subtitleIndex
                _state.update {
                    it.copy(
                        currentPlayback = it.currentPlayback?.copy(audioIndex = index),
                    )
                }
            } else {
                subtitleIndex = plan.subtitleIndex
                val itemPlayback =
                    if (groupOnlyVersion) {
                        unsavedChoice()?.copy(audioIndex = index, subtitleIndex = subtitleIndex)
                    } else {
                        itemPlaybackRepository.saveAudioAndSubtitleSelection(
                            item = currentItem.item,
                            itemPlayback = state.value.currentItemPlayback,
                            audioIndex = index,
                            subtitleIndex = subtitleIndex,
                        )
                    }
                rememberSubtitlesBefore(plan.before)
                _state.update {
                    it.copy(
                        currentItemPlayback = itemPlayback,
                        currentPlayback = it.currentPlayback?.copy(audioIndex = index, subtitleIndex = subtitleIndex),
                    )
                }
            }

            // Resolve ONLY_FORCED to actual track based on new audio language
            val resolvedSubtitleIndex =
                streamChoiceService.resolveSubtitleIndex(
                    source = currentPlayback.mediaSourceInfo,
                    audioStreamIndex = index,
                    item = currentItem.item.data,
                    subtitleIndex = subtitleIndex,
                    prefs = preferences,
                )

            changeStreams(
                item = currentItem.item,
                sourceId = currentPlayback.mediaSourceInfo.id,
                audioIndex = index,
                subtitleIndex = resolvedSubtitleIndex,
                positionMs = playerPosition(),
                enableDirectPlay = true,
            )

            if (plan != null) {
                val streams = currentPlayback.mediaSourceInfo.mediaStreams.orEmpty()
                val message =
                    audioChangedMessage(
                        context,
                        audio = streams.firstOrNull { it.index == index }?.language,
                        shown = plan.shown,
                        subtitle =
                            streams
                                .firstOrNull { it.type == MediaStreamType.SUBTITLE && it.index == resolvedSubtitleIndex }
                                ?.language,
                    )
                showToast(context, message, Toast.LENGTH_SHORT)
            }
        }

        /** Wholphin-Personal: see [planSubtitles] */
        private suspend fun planSubtitlesFor(
            playback: CurrentPlayback,
            audioIndex: Int,
        ): SubtitlePlan? {
            val playbackPrefs = preferences.appPreferences.playbackPreferences
            if (playbackPrefs.subtitlesAfterAudioChange == AudioChangeSubtitles.UNCHANGED) return null
            val streams = playback.mediaSourceInfo.mediaStreams.orEmpty()

            fun audio(index: Int) = streams.firstOrNull { it.type == MediaStreamType.AUDIO && it.index == index }?.language
            val item = currentItem.item.data
            return planSubtitles(
                mode = playbackPrefs.subtitlesAfterAudioChange,
                fullWhenOff = playbackPrefs.fullSubtitlesAfterAudioChange,
                oldAudio = audio(playback.audioIndex),
                newAudio = audio(audioIndex),
                preferredLanguage =
                    getPreferredLanguage(
                        MediaStreamType.SUBTITLE,
                        preferences,
                        serverRepository.currentUserDto?.configuration,
                    ),
                streams = streams,
                active =
                    streams.firstOrNull {
                        it.type == MediaStreamType.SUBTITLE && it.index == playback.subtitleIndex
                    },
                onlyForced = isOnlyForcedChosen(),
                remembered =
                    serverRepository.currentUser?.let {
                        savedTracks.subtitlesBefore(it.rowId, item.seriesId ?: item.id)
                    },
            )
        }

        private fun rememberSubtitlesBefore(before: SubtitlesBefore?) {
            val user = serverRepository.currentUser ?: return
            val item = currentItem.item.data
            if (before == null) {
                savedTracks.forgetSubtitlesBefore(user.rowId, item.seriesId ?: item.id)
            } else {
                savedTracks.saveSubtitlesBefore(user.rowId, item.seriesId ?: item.id, before)
            }
        }

        /** Wholphin-Personal: once resolved, "only forced" is in use as the number of its track */
        private suspend fun isOnlyForcedChosen(): Boolean {
            val chosen = state.value.currentItemPlayback?.subtitleIndex ?: TrackIndex.UNSPECIFIED
            return chosen == TrackIndex.ONLY_FORCED ||
                (
                    chosen == TrackIndex.UNSPECIFIED &&
                        streamChoiceService
                            .getSeriesTrackChoices(currentItem.item.data, SeriesTrackChoiceType.SUBTITLE)
                            .firstOrNull()
                            ?.activation == ActivationFlag.ONLY_FORCED
                )
        }

        /** Wholphin-Personal: the change of subtitles in progress */
        private var subtitleJob: Job? = null

        /**
         * Wholphin-Personal: holding OK on "Subtitles". With the full ones on, turn them off, back to the
         * forced ones if those were there before; else turn the full ones on. [onNone] if there are none
         * to choose by itself. Ignored while a change is in progress
         */
        fun toggleSubtitles(onNone: () -> Unit) {
            if (subtitleJob?.isActive == true) return
            subtitleJob =
                viewModelScope.launchIO {
                    val playback = state.value.currentPlayback ?: return@launchIO
                    val subtitles = playback.subtitleStreams()
                    if (subtitles.isEmpty()) {
                        showToast(context, context.getString(R.string.personal_subtitles_none), Toast.LENGTH_SHORT)
                        return@launchIO
                    }
                    val index =
                        if (subtitlesShownNow(playback) == SubtitlesShown.FULL) {
                            subtitlesBelow(subtitles)
                        } else {
                            subtitlesToTurnOn(playback)
                        }
                    if (index == null) {
                        onMain { onNone() }
                        return@launchIO
                    }
                    changeSubtitleStream(index).join()
                    val track = subtitles.firstOrNull { it.index == index }
                    val shown =
                        when {
                            index == TrackIndex.DISABLED -> SubtitlesShown.OFF
                            index == TrackIndex.ONLY_FORCED || track?.let(::isForcedOrSigns) == true -> SubtitlesShown.FORCED
                            else -> SubtitlesShown.FULL
                        }
                    showToast(context, subtitlesMessage(context, shown, track?.language), Toast.LENGTH_SHORT)
                }
        }

        private fun CurrentPlayback.subtitleStreams() =
            mediaSourceInfo.mediaStreams?.filter { it.type == MediaStreamType.SUBTITLE }.orEmpty()

        private fun CurrentPlayback.audioLanguage() =
            mediaSourceInfo.mediaStreams
                ?.firstOrNull { it.type == MediaStreamType.AUDIO && it.index == audioIndex }
                ?.language

        private suspend fun subtitlesShownNow(playback: CurrentPlayback): SubtitlesShown =
            subtitlesShown(
                playback.subtitleStreams().firstOrNull { it.index == playback.subtitleIndex },
                isOnlyForcedChosen(),
            )

        private fun lastSubtitle(): LastSubtitle? {
            val item = currentItem.item.data
            return serverRepository.currentUser?.let { savedTracks.lastSubtitle(it.rowId, item.seriesId ?: item.id) }
        }

        private fun saveLastSubtitle(last: LastSubtitle) {
            val user = serverRepository.currentUser ?: return
            val item = currentItem.item.data
            savedTracks.saveLastSubtitle(user.rowId, item.seriesId ?: item.id, last)
        }

        /** What turning the full ones off leaves: the forced ones which were there before them, or nothing */
        private fun subtitlesBelow(subtitles: List<MediaStream>): Int {
            val last = lastSubtitle()
            if (last?.forcedBefore != true) return TrackIndex.DISABLED
            return last.forcedTrack?.findIn(subtitles)?.index ?: TrackIndex.ONLY_FORCED
        }

        /** The full ones to turn on, see [fullSubtitlesToTurnOn]; without any, the usual choice of the app */
        private suspend fun subtitlesToTurnOn(playback: CurrentPlayback): Int? {
            val item = currentItem.item.data
            val source = playback.mediaSourceInfo
            val subtitles = playback.subtitleStreams()
            val last = lastSubtitle()
            val mode = preferences.appPreferences.playbackPreferences.subtitlesAfterAudioChange
            val preferred =
                getPreferredLanguage(
                    MediaStreamType.SUBTITLE,
                    preferences,
                    serverRepository.currentUserDto?.configuration,
                )
            val audio = playback.audioLanguage()
            fullSubtitlesToTurnOn(last, mode, audio, preferred, subtitles)?.let { return it.index }
            // After a change of the audio the list is asked, rather than another language
            if (mode != AudioChangeSubtitles.UNCHANGED && audio != null && last?.changedAudio?.sameLanguage(audio) == true) return null
            // As if nothing had been chosen, neither for the item nor for the series
            val usual =
                streamChoiceService
                    .chooseSubtitleStream(
                        item = item,
                        source = source,
                        audioStream =
                            source.mediaStreams?.firstOrNull {
                                it.type == MediaStreamType.AUDIO && it.index == playback.audioIndex
                            },
                        itemPlayback = null,
                        stc = emptyList(),
                        prefs = preferences,
                    )?.stream
            return usual?.takeUnless(::isForcedOrSigns)?.index
                ?: preferred
                    ?.let { language ->
                        subtitles.firstOrNull { !isForcedOrSigns(it) && it.language.sameLanguage(language) }
                    }?.index
        }

        /** Wholphin-Personal: remember what a choice of [index] by hand takes the place of */
        private suspend fun rememberSubtitles(
            playback: CurrentPlayback,
            index: Int,
        ) {
            val subtitles = playback.subtitleStreams()
            val active = subtitles.firstOrNull { it.index == playback.subtitleIndex }
            val onlyForced = isOnlyForcedChosen()
            val before = subtitlesShown(active, onlyForced)
            val chosen = subtitles.firstOrNull { it.index == index }?.takeUnless(::isForcedOrSigns)
            val full = chosen ?: active?.takeIf { before == SubtitlesShown.FULL } ?: return
            val old = lastSubtitle()
            var last = (old ?: LastSubtitle()).withFull(full, playback.audioLanguage(), subtitles)
            if (chosen != null && before != SubtitlesShown.FULL) {
                last =
                    last.copy(
                        forcedBefore = before == SubtitlesShown.FORCED,
                        forcedTrack =
                            active
                                ?.takeIf { before == SubtitlesShown.FORCED && !onlyForced }
                                ?.let { TrackIdentity.of(it, subtitles) },
                    )
            }
            if (last != old) saveLastSubtitle(last)
        }

        /** Wholphin-Personal: the audio is about to be changed by hand to [audioIndex] */
        private suspend fun rememberAudioChange(
            playback: CurrentPlayback,
            audioIndex: Int,
        ) {
            val old = playback.audioLanguage()
            val new =
                playback.mediaSourceInfo.mediaStreams
                    ?.firstOrNull { it.type == MediaStreamType.AUDIO && it.index == audioIndex }
                    ?.language
            if (old == null || new == null || old.sameLanguage(new)) return
            val subtitles = playback.subtitleStreams()
            val active = subtitles.firstOrNull { it.index == playback.subtitleIndex }
            var last = lastSubtitle() ?: LastSubtitle()
            if (active != null && subtitlesShownNow(playback) == SubtitlesShown.FULL) {
                last = last.withFull(active, old, subtitles)
            }
            saveLastSubtitle(last.copy(changedAudio = new))
        }

        fun changeSubtitleStream(index: Int): Job {
            val audioChange = audioChangeJob
            return viewModelScope
                .launchIO {
                    // Wholphin-Personal: a choice made during a change of audio comes after it, & wins
                    audioChange?.join()
                    val currentPlayback = state.value.currentPlayback
                    if (currentPlayback != null) {
                        Timber.d("Changing subtitle track to %s", index)
                        rememberSubtitles(currentPlayback, index)
                        saveTrackSelection(index, MediaStreamType.SUBTITLE)
                        _state.update {
                            it.copy(
                                currentPlayback = it.currentPlayback?.copy(subtitleIndex = index),
                            )
                        }

                        // Resolve ONLY_FORCED to actual track index for playback
                        val resolvedIndex =
                            streamChoiceService.resolveSubtitleIndex(
                                source = currentPlayback.mediaSourceInfo,
                                audioStreamIndex = currentPlayback.audioIndex,
                                item = currentItem.item.data,
                                subtitleIndex = index,
                                prefs = preferences,
                            )

                        changeStreams(
                            item = currentItem.item,
                            sourceId = currentPlayback.mediaSourceInfo.id,
                            audioIndex = currentPlayback.audioIndex,
                            subtitleIndex = resolvedIndex,
                            positionMs = playerPosition(),
                            enableDirectPlay = true,
                        )
                    } else {
                        Timber.w("Trying to change subtitle, but currentPlayback is null")
                    }
                }.also { subtitleJob = it }
        }

        fun changeMaxBitrate(newMaxBitrate: Long) {
            viewModelScope.launchIO {
                val currentPlayback = state.value.currentPlayback
                if (currentPlayback != null) {
                    Timber.d("Changing bitrate to %s", newMaxBitrate)
                    changeStreams(
                        item = currentItem.item,
                        sourceId = currentPlayback.mediaSourceInfo.id,
                        audioIndex = currentPlayback.audioIndex,
                        subtitleIndex = currentPlayback.subtitleIndex,
                        positionMs = playerPosition(),
                        enableDirectPlay = true,
                        maxBitrate = newMaxBitrate,
                    )
                } else {
                    Timber.w("Trying to change bitrate, but currentPlayback is null")
                }
            }
        }

        /** Wholphin-Personal: the version playing is only the group's, see [groupSource] */
        private var groupOnlyVersion = false

        /** The tracks chosen on it, kept while it plays & never written */
        private fun unsavedChoice(): ItemPlayback? =
            state.value.currentItemPlayback
                ?: serverRepository.currentUser?.let {
                    ItemPlayback(
                        userId = it.rowId,
                        itemId = currentItem.item.id,
                        sourceId =
                            state.value.currentMediaInfo.sourceId
                                ?.toUUIDOrNull(),
                    )
                }

        internal suspend fun saveTrackSelection(
            trackIndex: Int,
            type: MediaStreamType,
        ) {
            val itemPlayback =
                if (groupOnlyVersion) {
                    unsavedChoice()?.let {
                        if (type == MediaStreamType.AUDIO) it.copy(audioIndex = trackIndex) else it.copy(subtitleIndex = trackIndex)
                    }
                } else {
                    itemPlaybackRepository.saveTrackSelection(
                        item = currentItem.item,
                        itemPlayback = state.value.currentItemPlayback,
                        trackIndex = trackIndex,
                        type = type,
                    )
                }
            // Wholphin-Personal: subtitles chosen by hand are the ones to keep
            if (type == MediaStreamType.SUBTITLE) rememberSubtitlesBefore(null)
            _state.update {
                it.copy(
                    currentItemPlayback = itemPlayback,
                )
            }
        }

        private suspend fun prefetchTrickplay(
            duration: Duration,
            trickplayInfo: TrickplayInfoDto,
            mediaSourceId: UUID?,
            positionMs: Long,
        ) {
            val tilesPerImage = trickplayInfo.tileWidth * trickplayInfo.tileHeight
            val totalCount =
                (duration.inWholeMilliseconds / trickplayInfo.interval).toInt() / tilesPerImage + 1
            val firstSheet = (positionMs / trickplayInfo.interval).toInt() / tilesPerImage
            // All the URLs at once: the current item may change while they are downloaded
            val urls =
                trickplayPrefetchOrder(totalCount, firstSheet)
                    .mapNotNull { getTrickplayUrl(it, trickplayInfo, mediaSourceId) }
            prefetchToDiskCache(context, context.imageLoader, urls)
        }

        fun getTrickplayUrl(
            index: Int,
            trickPlayInfo: TrickplayInfoDto? = state.value.currentMediaInfo.trickPlayInfo,
            mediaSourceId: UUID? =
                state.value.currentPlayback
                    ?.mediaSourceInfo
                    ?.id
                    ?.toUUIDOrNull(),
        ): String? =
            trickPlayInfo?.let {
                val itemId = currentItem.id
                return api.trickPlayApi.getTrickplayTileImageUrl(
                    itemId,
                    trickPlayInfo.width,
                    index,
                    mediaSourceId,
                )
            }

        override fun onPlaybackStateChanged(playbackState: Int) {
            if (withGroup) together.sync.onPlayerState(playbackState)
            if (playbackState == Player.STATE_ENDED) {
                Timber.v("Playback state is STATE_ENDED")
                // The one which ended is being replaced already
                if (itemsBeingRead.get() > 0) return
                rememberFinished()
                viewModelScope.launchDefault {
                    if (stopAtEndOfItem() || askedWhetherStillWatching()) return@launchDefault
                    when (val nextItem = state.value.nextItem()) {
                        is PlaylistItem.Intro -> {
                            Timber.v("Next item is intro, so playing immediately")
                            playNextUp()
                        }

                        is PlaylistItem.Media -> {
                            val prefs = preferences.appPreferences.playbackPreferences
                            when {
                                currentItem is PlaylistItem.Intro -> {
                                    Timber.v("Current item is intro, so playing next up immediately")
                                    advance(leaving = false)
                                }

                                // Wholphin-Personal: the group may go on, this TV follows it
                                prefs.showNextUpWhen == ShowNextUpWhen.NEXT_UP_NEVER && !prefs.autoPlaysNext(nextItem) && withGroup -> {
                                    controllerViewState.showControls()
                                }

                                prefs.showNextUpWhen == ShowNextUpWhen.NEXT_UP_NEVER && !prefs.autoPlaysNext(nextItem) -> {
                                    Timber.v("Never show or auto play next up, returning")
                                    navigationManager.goBack()
                                }

                                prefs.showNextUpWhen != ShowNextUpWhen.NEXT_UP_NEVER -> {
                                    Timber.v("Setting next up to ${nextItem.id}")
                                    _state.update { it.copy(nextUp = nextItem.item, nextUpBeforeEnd = false) }
                                }

                                else -> {
                                    controllerViewState.showControls()
                                }
                            }
                        }

                        null -> {
                            Timber.v("No next up")
                            navigationManager.goBack()
                        }
                    }
                }
            }
        }

        /** Wholphin-Personal: the last episode which ended, or reached Next Up, since the player was opened */
        private var finishedEpisode: BaseItemDto? = null

        /** Wholphin-Personal: whether what plays follows [finishedEpisode], decided when it starts */
        private var continuingSeries = false

        private fun rememberFinished() {
            (currentItem as? PlaylistItem.Media)?.let { finishedEpisode = it.item.data }
        }

        // Variables for tracking segment state
        @VisibleForTesting
        internal var segmentJob: Job? = null
        private val autoSkippedSegments = mutableSetOf<UUID>()
        private val outroShownSegments = mutableSetOf<UUID>()

        // Terminal outros where Next Up was shown in `ShowNextUpWhen.AUTOMATIC` mode
        private val automaticNextUpOutros = mutableSetOf<UUID>()

        /**
         * Cancels listening for segments and clears current segment state
         */
        private fun resetSegmentState() {
            segmentJob?.cancel()
            autoSkippedSegments.clear()
            outroShownSegments.clear()
            automaticNextUpOutros.clear()
            _state.update { it.copy(currentSegment = null) }
        }

        /**
         * This sets up a coroutine to periodically check whether the current playback progress is within a media segment (intro, outro, etc)
         */
        private fun listenForSegments(itemId: UUID) {
            segmentJob?.cancel()
            segmentJob =
                viewModelScope.launchIO {
                    val prefs = preferences.appPreferences.playbackPreferences
                    // Wholphin-Personal: skipped without asking while watching one episode after the other
                    val skipRecaps =
                        if (continuingSeries &&
                            prefs.skipRecapWhenContinuing &&
                            prefs.skipRecaps == SkipSegmentBehavior.ASK_TO_SKIP
                        ) {
                            SkipSegmentBehavior.AUTO_SKIP
                        } else {
                            prefs.skipRecaps
                        }
                    val segments by api.mediaSegmentApi.getItemSegments(itemId)
                    knownSegments = itemId to segments.items
                    if (segments.items.isNotEmpty()) {
                        while (isActive) {
                            delay(500L)
                            val (positionMs, durationMs) =
                                onMain { player.currentPosition to player.duration }
                            val currentTicks = positionMs.milliseconds.inWholeTicks
                            // In automatic mode, the outro running until the end of the video (if any) triggers Next Up
                            val terminalOutro =
                                if (prefs.showNextUpWhen == ShowNextUpWhen.AUTOMATIC) {
                                    findTerminalOutro(
                                        segments.items,
                                        itemId,
                                        playerDurationOrNull(durationMs),
                                    )
                                } else {
                                    null
                                }
                            val currentSegment =
                                (listOfNotNull(terminalOutro) + segments.items)
                                    .firstOrNull {
                                        it.type != MediaSegmentType.UNKNOWN && currentTicks >= it.startTicks && currentTicks < it.endTicks
                                    }
                            if (currentSegment != null &&
                                currentSegment.itemId == this@PlaybackViewModel.itemId
                            ) {
                                if (currentSegment.id !=
                                    state.value.currentSegment
                                        ?.segment
                                        ?.id
                                ) {
                                    Timber.d(
                                        "Found media segment for %s: %s, %s",
                                        currentSegment.itemId,
                                        currentSegment.id,
                                        currentSegment.type,
                                    )
                                }
                                val state = state.value

                                val isTerminalOutro =
                                    currentSegment.type == MediaSegmentType.OUTRO &&
                                        currentSegment.id == terminalOutro?.id
                                val showNextUpDuringOutro =
                                    currentSegment.type == MediaSegmentType.OUTRO &&
                                        (
                                            prefs.showNextUpWhen == ShowNextUpWhen.DURING_CREDITS ||
                                                isTerminalOutro
                                        )
                                if (showNextUpDuringOutro &&
                                    state.hasNext &&
                                    outroShownSegments.add(currentSegment.id)
                                ) {
                                    val nextItem = state.nextItem()
                                    // Wholphin-Personal: the question waits for the end of the video
                                    if (nextItem is PlaylistItem.Media && nextUpStart(nextItem) != NextUpStart.ASK) {
                                        Timber.v("Setting next up during outro to ${nextItem?.id}")
                                        if (isTerminalOutro) automaticNextUpOutros.add(currentSegment.id)
                                        rememberFinished()
                                        _state.update { it.copy(nextUp = nextItem.item, nextUpBeforeEnd = withGroup) }
                                    }
                                } else {
                                    // If Next Up was shown for this outro, do not auto skip it
                                    // Otherwise dismissing Next Up would jump to the end of the video
                                    // The user can still skip it manually
                                    val outroBehavior =
                                        if (prefs.skipOutros == SkipSegmentBehavior.AUTO_SKIP &&
                                            currentSegment.id in automaticNextUpOutros
                                        ) {
                                            SkipSegmentBehavior.ASK_TO_SKIP
                                        } else {
                                            prefs.skipOutros
                                        }
                                    val chosen =
                                        when (currentSegment.type) {
                                            MediaSegmentType.COMMERCIAL -> prefs.skipCommercials
                                            MediaSegmentType.PREVIEW -> prefs.skipPreviews
                                            MediaSegmentType.RECAP -> skipRecaps
                                            MediaSegmentType.OUTRO -> outroBehavior
                                            MediaSegmentType.INTRO -> prefs.skipIntros
                                            MediaSegmentType.UNKNOWN -> SkipSegmentBehavior.IGNORE
                                        }
                                    // Wholphin-Personal: in a group a skip moves everyone, so it is asked
                                    val behavior =
                                        if (chosen == SkipSegmentBehavior.AUTO_SKIP && withGroup) {
                                            SkipSegmentBehavior.ASK_TO_SKIP
                                        } else {
                                            chosen
                                        }
                                    withContext(WholphinDispatchers.Main) {
                                        val newSegment =
                                            when (behavior) {
                                                SkipSegmentBehavior.AUTO_SKIP -> {
                                                    if (autoSkippedSegments.add(currentSegment.id)) {
                                                        onMain { player.seekTo(currentSegment.endTicks.ticks.inWholeMilliseconds + 1) }
                                                    }
                                                    MediaSegmentState(currentSegment, true)
                                                }

                                                SkipSegmentBehavior.ASK_TO_SKIP -> {
                                                    MediaSegmentState(
                                                        currentSegment,
                                                        autoSkippedSegments.contains(currentSegment.id),
                                                    )
                                                }

                                                else -> {
                                                    null
                                                }
                                            }
                                        _state.update { it.copy(currentSegment = newSegment) }
                                    }
                                }
                            } else if (currentSegment == null) {
                                _state.update { it.copy(currentSegment = null) }
                            }
                        }
                    }
                }
        }

        fun updateSegment(
            segmentId: UUID?,
            dismissed: Boolean,
        ) {
            viewModelScope.launchDefault {
                val segment = state.value.currentSegment?.segment
                if (segment != null && segment.id == segmentId) {
                    autoSkippedSegments.add(segment.id)
                    if (dismissed) {
                        _state.update { it.copy(currentSegment = it.currentSegment?.copy(interacted = true)) }
                    } else {
                        _state.update { it.copy(currentSegment = null) }
                        onMain { player.userSeekTo(segment.endTicks.ticks.inWholeMilliseconds + 1) }
                    }
                }
            }
        }

        private fun listenForTranscodeReason(): Job =
            viewModelScope.launchIO {
                state.map { it.currentPlayback }.collectLatest {
                    if (it != null && it.playMethod == PlayMethod.TRANSCODE && it.transcodeInfo == null) {
                        try {
                            var transcodeInfo = it.transcodeInfo
                            while (isActive && transcodeInfo == null) {
                                delay(2.seconds)
                                transcodeInfo =
                                    api.sessionApi
                                        .getSessions(deviceId = deviceInfo.id)
                                        .content
                                        .firstOrNull()
                                        ?.transcodingInfo
                                if (transcodeInfo == null) delay(3.seconds)
                            }
                            Timber.v("transcodeInfo=$transcodeInfo")
                            updateCurrentPlayback { current ->
                                current?.copy(transcodeInfo = transcodeInfo)
                            }
                        } catch (ex: Exception) {
                            if (ex !is CancellationException) {
                                Timber.w(ex, "Exception trying to get session info")
                                updateCurrentPlayback { current ->
                                    current?.copy(transcodeInfo = null)
                                }
                            }
                        }
                    }
                }
            }

        /**
         * The last movie of a collection that was played, whose details page may be right below the playback
         */
        private var detailsMovieId: UUID? = null

        /**
         * When moving on to another movie of a collection, make going back show its details instead of the previous movie's
         *
         * Only replaces the details page the playback was opened from, so direct playback and the rest of the back stack are unaffected.
         * Additional parts of a movie are not marked as collection movies, so they never change the details page
         */
        private fun updateMovieDetailsDestination(playing: PlaylistItem) {
            if (playing !is PlaylistItem.Media || !playing.fromMovieCollection) return
            val movie = playing.item
            val previousId = detailsMovieId
            detailsMovieId = movie.id
            if (previousId != null && previousId != movie.id) {
                navigationManager.replaceBelowTop(Destination.MediaItem(movie)) {
                    it is Destination.MediaItem && it.type == BaseItemKind.MOVIE && it.itemId == previousId
                }
            }
        }

        /**
         * Whether auto play applies to the [next] item: movies queued from a collection have their own setting
         */
        private fun PlaybackPreferences.autoPlaysNext(next: PlaylistItem?): Boolean =
            autoPlayNext && (next !is PlaylistItem.Media || !next.fromMovieCollection || autoPlayNextMovies)

        private var lastInteractionDate: Date = Date()

        /**
         * Tracks interactions with the UI for passout protection
         */
        fun reportInteraction() {
//            Timber.v("reportInteraction")
            lastInteractionDate = Date()
        }

        /** In a group, never before the video is over: a countdown would move everyone during the credits */
        fun shouldAutoPlayNextUp(): Boolean = !state.value.nextUpBeforeEnd && nextUpStart(state.value.nextItem()) == NextUpStart.AUTO

        private fun nextUpStart(next: PlaylistItem?): NextUpStart {
            val prefs = preferences.appPreferences.playbackPreferences
            // The sleep timer is one more reason for nothing to start by itself
            val stopped = state.value.nextUpHeld || sleep.value.choice == SleepChoice.END_OF_ITEM
            return when {
                stopped || !prefs.autoPlaysNext(next) -> NextUpStart.MANUAL

                prefs.passOutProtectionMs > 0 &&
                    Date().time - lastInteractionDate.time >= prefs.passOutProtectionMs -> NextUpStart.ASK

                else -> NextUpStart.AUTO
            }
        }

        /**
         * Wholphin-Personal: asks before whatever follows the video which ended, if it is time to.
         * What is shown is the first video which is not an introduction
         */
        private fun askedWhetherStillWatching(): Boolean {
            val state = state.value
            val prefs = preferences.appPreferences.playbackPreferences
            // Already offered & waiting, or nothing starts by itself at the end
            if (currentItem is PlaylistItem.Intro || state.nextUp != null) return false
            if (prefs.showNextUpWhen == ShowNextUpWhen.NEXT_UP_NEVER) return false
            val next =
                state.upcomingItems.filterIsInstance<PlaylistItem.Media>().firstOrNull() ?: return false
            if (nextUpStart(next) != NextUpStart.ASK) return false
            _state.update { it.copy(nextUp = next.item, askStillWatching = true, nextUpBeforeEnd = false) }
            return true
        }

        /**
         * Wholphin-Personal: refresh the watched state & progress of an item the player just left
         */
        private fun refreshQueueItem(id: UUID) {
            viewModelScope.launchIO {
                // Give the server the time to record the end of the playback
                delay(2.seconds)
                try {
                    updateQueueItem(BaseItem(api.libraryApi.getItem(id).content, false))
                } catch (ex: CancellationException) {
                    throw ex
                } catch (ex: Exception) {
                    Timber.w(ex, "Error refreshing queue item %s", id)
                }
            }
        }

        private fun refreshLeftItem(state: PlaybackState) {
            (state.playlist.items.getOrNull(state.playlistIndex) as? PlaylistItem.Media)
                ?.let { refreshQueueItem(it.id) }
        }

        /** Wholphin-Personal: the segments of an item, once the server has told them */
        private var knownSegments: Pair<UUID, List<MediaSegmentDto>>? = null

        /** Wholphin-Personal: the video left for the next one, to mark as seen once its end is reported */
        private var watchedOnStop: UUID? = null

        /** Wholphin-Personal: the video playing, if leaving it for the next one makes it seen */
        private suspend fun watchedByNext(): UUID? {
            val playing = state.value.currentPlayback?.item ?: return null
            val current = currentItem
            if (current !is PlaylistItem.Media || current.id != playing.id) return null
            if (playing.type == BaseItemKind.TV_CHANNEL) return null
            val (positionMs, durationMs) = onMain { player.currentPosition to player.duration }
            val watched =
                countsAsWatched(
                    positionMs,
                    playerDurationOrNull(durationMs)?.inWholeMilliseconds
                        ?: playing.data.runTimeTicks
                            ?.ticks
                            ?.inWholeMilliseconds,
                    knownSegments?.takeIf { it.first == playing.id }?.second.orEmpty(),
                )
            return playing.id.takeIf { watched }
        }

        /** Wholphin-Personal: a player loading or closed has no position, which would mean the start */
        private suspend fun playerPosition(): Long =
            onMain { player.currentPosition }.takeIf { it >= 0 } ?: activityListener?.knownPosition ?: 0L

        private fun releaseActivityListener(listener: TrackActivityPlaybackListener) {
            val watched = watchedOnStop?.takeIf { it == listener.itemId }
            if (watched == null) {
                listener.release()
            } else {
                watchedOnStop = null
                listener.release { markWatched(watched) }
            }
        }

        private suspend fun markWatched(itemId: UUID) {
            try {
                favoriteWatchManager.setWatched(itemId, true)
            } catch (ex: CancellationException) {
                throw ex
            } catch (ex: Exception) {
                Timber.w(ex, "Error marking %s as watched", itemId)
            }
            refreshQueueItem(itemId)
        }

        fun playNextUp() {
            chosenByHand()
            // Wholphin-Personal: the whole group moves, once
            if (withGroup && PlayerCommands.of(player) != null) {
                viewModelScope.launchDefault {
                    val upcoming = state.value.upcomingItems.map { it.id }
                    cancelUpNextEpisode()
                    onMain { together.sync.next(upcoming) }
                }
                return
            }
            advance(leaving = true)
        }

        /** @param leaving false to go past an item which cannot play, which leaves nothing */
        private fun advance(leaving: Boolean) {
            viewModelScope.launchDefault {
                playlistMutex.withLock {
                    val state = state.value
                    if (state.hasNext) {
                        if (leaving) watchedByNext()?.let { watchedOnStop = it }
                        cancelUpNextEpisode()
                        // The one to mark is refreshed after the mark
                        val left = state.playlist.items.getOrNull(state.playlistIndex)
                        if (left?.id != watchedOnStop) refreshLeftItem(state)
                        val nextIndex = state.playlistIndex + 1
                        val item = state.playlist.items[nextIndex]
                        _state.update { it.copy(playlistIndex = nextIndex) }
                        playlistJob?.cancel()
                        playlistJob =
                            viewModelScope.launchDefault {
                                val played = play(item, 0)
                                if (!played) {
                                    advance(leaving = false)
                                }
                            }
                    } else {
                        Timber.w("Attempting to play next, but there are no more items")
                        return@launchDefault
                    }
                }
            }
        }

        fun playPrevious() {
            chosenByHand()
            // Wholphin-Personal: going elsewhere is not continuing the series
            finishedEpisode = null
            if (withGroup && PlayerCommands.of(player) != null) {
                val items = state.value.playlist.items
                val from = (state.value.playlistIndex - 1).coerceAtLeast(0)
                together.sync.previous(items.drop(from).map { it.id })
                return
            }
            viewModelScope.launchDefault {
                playlistMutex.withLock {
                    val state = state.value
                    if (state.hasPrevious) {
                        cancelUpNextEpisode()
                        refreshLeftItem(state)
                        val previousIndex = state.playlistIndex - 1
                        val item = state.playlist.items[previousIndex]
                        if (item.id == watchedOnStop) watchedOnStop = null
                        _state.update { it.copy(playlistIndex = previousIndex) }
                        playlistJob?.cancel()
                        playlistJob =
                            viewModelScope.launchDefault {
                                val played = play(item, 0)
                                if (!played) {
                                    playPrevious()
                                }
                            }
                    } else {
                        Timber.w("Attempting to play previous, but there is none")
                        return@launchDefault
                    }
                }
            }
        }

        suspend fun cancelUpNextEpisode() {
            _state.update { it.copy(nextUp = null, askStillWatching = false, nextUpHeld = false, nextUpBeforeEnd = false) }
        }

        fun playItemInPlaylist(item: BaseItem) {
            chosenByHand()
            // Wholphin-Personal: going elsewhere is not continuing the series
            finishedEpisode = null
            if (withGroup && PlayerCommands.of(player) != null) {
                val following =
                    state.value.playlist.items
                        .map { it.id }
                        .dropWhile { it != item.id }
                        .drop(1)
                together.sync.select(item.id, following)
                return
            }
            viewModelScope.launchDefault {
                playlistMutex.withLock {
                    val state = state.value
                    val index = state.playlist.items.indexOfFirst { it.id == item.id }
                    if (index in state.playlist.items.indices) {
                        val toPlay = state.playlist.items[index]
                        refreshLeftItem(state)
                        if (toPlay.id == watchedOnStop) watchedOnStop = null
                        _state.update { it.copy(playlistIndex = index) }
                        playlistJob?.cancel()
                        playlistJob =
                            viewModelScope.launchDefault {
                                val played = play(toPlay, 0)
                                if (!played) {
                                    advance(leaving = false)
                                }
                            }
                    } else {
                        Timber.w("Item not found in playlist %s", item.id)
                        return@launchDefault
                    }
                }
            }
        }

        override fun onTracksChanged(tracks: Tracks) {
            updateCurrentPlayback {
                it?.copy(
                    tracks = checkForSupport(tracks),
                )
            }
        }

        /** Wholphin-Personal: where the subtitles shown for a rewind go off again, null when there are none */
        private var rewindUntil: Long? = null
        private var rewindJob: Job? = null
        private val rewindSkips = RewindSkips()

        /** Milliseconds, only to tell how close two seeks are */
        internal var rewindClock: () -> Long = { System.nanoTime() / 1_000_000 }

        /** Puts the player's subtitles back as they were before the rewind, null if not touched */
        private var afterRewind: (() -> Unit)? = null

        /** While the text read from the server is on screen the player's own cues are not */
        private var textShown = false

        private val subtitleText =
            SubtitleTextStore(viewModelScope) { itemId, sourceId, index ->
                api.subtitleApi.getSubtitle(itemId, sourceId, index, "vtt").content
            }

        private val appSeeks: (Player, Long, Long) -> Unit = { seeked, from, to ->
            if (seeked === player && state.value.currentPlayback?.backend == PlayerBackend.MPV && !ResumeStep.inProgress) {
                onRewindSeek(from, to)
            }
        }

        override fun onPositionDiscontinuity(
            oldPosition: Player.PositionInfo,
            newPosition: Player.PositionInfo,
            reason: Int,
        ) {
            if (reason != Player.DISCONTINUITY_REASON_SEEK || ResumeStep.inProgress) return
            onRewindSeek(oldPosition.positionMs, newPosition.positionMs)
        }

        private fun onRewindSeek(
            fromMs: Long,
            toMs: Long,
        ) {
            val wasOn = rewindUntil != null
            val playbackPrefs = preferences.appPreferences.playbackPreferences
            val max = rewindMaxSeconds(playbackPrefs.subtitlesOnRewindMaxSeconds, playbackPrefs.skipBackMs)
            val until = rewindSkips.after(rewindUntil, fromMs, toMs, rewindClock(), max * 1000L)
            if (until == null) {
                if (wasOn) viewModelScope.launchDefault { stopRewindSubtitles() }
            } else if (wasOn) {
                rewindUntil = until
            } else if (preferences.appPreferences.playbackPreferences.subtitlesOnRewind && state.value.nextUp == null) {
                rewindUntil = until
                rewindJob = viewModelScope.launchDefault { showRewindSubtitles() }
            }
        }

        /** Nothing is saved & the video is never loaded again: only what is shown over it changes */
        private suspend fun showRewindSubtitles() {
            val playback = state.value.currentPlayback
            if (playback == null || subtitlesShownNow(playback) == SubtitlesShown.FULL) {
                rewindUntil = null
                return
            }
            val source = playback.mediaSourceInfo
            val streams = playback.subtitleStreams()
            val direct = playback.playMethod == PlayMethod.DIRECT_PLAY
            val wanted = subtitlesToTurnOn(playback)?.let { index -> streams.firstOrNull { it.index == index } }
            // Forced subtitles burned into a converted picture cannot be taken off
            val burned =
                !direct &&
                    streams.any {
                        it.index == playback.subtitleIndex && it.deliveryMethod == SubtitleDeliveryMethod.ENCODE
                    }
            if (wanted == null || burned) {
                rewindUntil = null
            } else if (direct && source.findExternalSubtitle(wanted.index) == null) {
                showFromPlayer(playback, wanted.index)
            } else {
                val text = textSubtitlesFor(wanted, streams)
                if (text == null) rewindUntil = null else showFromServer(playback, text.index)
            }
        }

        /** A track the player already has */
        private suspend fun showFromPlayer(
            playback: CurrentPlayback,
            index: Int,
        ) {
            val delayMs = savedSubtitleDelay(playback, index)
            if (!selectForRewind(playback, index)) {
                rewindUntil = null
                return
            }
            (player as? MpvPlayer)?.let { mpv -> onMain { mpv.subtitleDelay = delayMs.milliseconds } }
            _state.update { it.copy(rewindSubtitles = true) }
            while (!rewindIsOver()) delay(250)
            turnOffRewindSubtitles()
        }

        /**
         * A text read from the server & drawn over the video. If it comes too late it is kept for the
         * next rewind
         */
        private suspend fun showFromServer(
            playback: CurrentPlayback,
            index: Int,
        ) {
            val download = subtitleText.get(playback.item.id, playback.mediaSourceInfo.id.orEmpty(), index)
            while (download.isActive) {
                if (rewindIsOver()) break
                delay(100)
            }
            val text = if (download.isActive) null else download.await()
            if (text == null || rewindIsOver()) {
                rewindUntil = null
                return
            }
            val delayMs = savedSubtitleDelay(playback, index)
            // The forced ones give way, so the two do not overlap
            if (playback.subtitleIndex >= 0 && !selectForRewind(playback, TrackIndex.DISABLED)) {
                rewindUntil = null
                return
            }
            textShown = true
            _state.update { it.copy(rewindSubtitles = true, subtitleCues = emptyList()) }
            // MPV only tells the second the position is in
            val clock = SmoothPosition(coarse = playback.backend == PlayerBackend.MPV)
            while (!rewindIsOver()) {
                val position =
                    onMain {
                        clock.at(player.currentPosition, SystemClock.elapsedRealtime(), player.isPlaying, player.playbackParameters.speed)
                    }
                val cues = text.cuesAt(position - delayMs)
                if (cues != state.value.subtitleCues) _state.update { it.copy(subtitleCues = cues) }
                delay(100)
            }
            turnOffRewindSubtitles()
        }

        private suspend fun savedSubtitleDelay(
            playback: CurrentPlayback,
            index: Int,
        ): Long {
            // Saved by track number: of another version, if this one is the group's
            if (groupOnlyVersion) return 0L
            return itemPlaybackRepository.getTrackModifications(playback.item.id, index)?.delayMs ?: 0L
        }

        /** Changes the player's subtitle track & remembers how to put it back */
        private suspend fun selectForRewind(
            playback: CurrentPlayback,
            index: Int,
        ): Boolean =
            onMain {
                val source = playback.mediaSourceInfo
                val before = player.trackSelectionParameters
                val result = TrackSelectionUtils.createTrackSelections(before, player.currentTracks, null, index, source)
                if (result.bothSelected) {
                    player.trackSelectionParameters = result.trackSelectionParameters
                    afterRewind =
                        if (playback.backend == PlayerBackend.MPV) {
                            // MPV does not say what it has selected, so it is chosen again
                            {
                                player.trackSelectionParameters =
                                    TrackSelectionUtils
                                        .createTrackSelections(
                                            player.trackSelectionParameters,
                                            player.currentTracks,
                                            null,
                                            playback.subtitleIndex,
                                            source,
                                        ).trackSelectionParameters
                                (player as? MpvPlayer)?.subtitleDelay = playback.subtitleDelay
                            }
                        } else {
                            { player.trackSelectionParameters = before }
                        }
                }
                result.bothSelected
            }

        private suspend fun rewindIsOver(): Boolean {
            val until = rewindUntil ?: return true
            return state.value.nextUp != null || onMain { player.currentPosition } >= until
        }

        private suspend fun stopRewindSubtitles() {
            rewindJob?.cancel()
            rewindJob = null
            turnOffRewindSubtitles()
        }

        /** As the player was before, also when nothing was turned on yet */
        private suspend fun turnOffRewindSubtitles() {
            rewindUntil = null
            val restore = afterRewind
            if (restore == null && !textShown) {
                _state.update { if (it.rewindSubtitles) it.copy(rewindSubtitles = false, subtitleCues = emptyList()) else it }
                return
            }
            afterRewind = null
            textShown = false
            _state.update { it.copy(rewindSubtitles = false, subtitleCues = emptyList()) }
            restore?.let { onMain { it() } }
        }

        override fun onCues(cueGroup: CueGroup) {
            if (!textShown) _state.update { it.copy(subtitleCues = cueGroup.cues) }
        }

        override fun onPlayerError(error: PlaybackException) {
            Timber.e(error, "Playback error")
            viewModelScope.launch(WholphinDispatchers.Main + ExceptionHandler()) {
                state.value.currentPlayback?.let {
                    val externalSubtitle = it.mediaSourceInfo.findExternalSubtitle(it.subtitleIndex) != null
                    if (it.playMethod == PlayMethod.TRANSCODE && externalSubtitle) {
                        // Wholphin-Personal: the file of the subtitle may be what fails, so once more without it
                        Timber.w("Playback error while transcoding, trying without the external subtitle")
                        changeStreams(
                            item = currentItem.item,
                            sourceId = it.mediaSourceInfo.id,
                            audioIndex = it.audioIndex,
                            subtitleIndex = TrackIndex.DISABLED,
                            positionMs = playerPosition(),
                            enableDirectPlay = false,
                            enableDirectStream = false,
                        )
                        player.prepare()
                        player.play()
                        tellSubtitleMissing()
                        return@launch
                    }
                    when (it.playMethod) {
                        PlayMethod.TRANSCODE -> {
                            _state.update {
                                it.copy(
                                    loading =
                                        LoadingState.Error(
                                            "Error during playback",
                                            error,
                                        ),
                                )
                            }
                        }

                        PlayMethod.DIRECT_STREAM, PlayMethod.DIRECT_PLAY -> {
                            Timber.w("Playback error during ${it.playMethod}, falling back to transcoding")
                            val currentPlayback = state.value.currentPlayback
                            if (currentPlayback == null) {
                                Timber.w("Playback error, currentPlayback is null")
                            }
                            changeStreams(
                                item = currentItem.item,
                                sourceId = currentPlayback?.mediaSourceInfo?.id,
                                audioIndex = currentPlayback?.audioIndex,
                                subtitleIndex = currentPlayback?.subtitleIndex,
                                positionMs = playerPosition(),
                                enableDirectPlay = false,
                                enableDirectStream = false,
                            )
                            withContext(WholphinDispatchers.Main) {
                                player.prepare()
                                player.play()
                            }
                        }
                    }
                }
            }
        }

        private suspend fun tellSubtitleMissing() =
            showToast(context, context.getString(R.string.player_subtitle_missing), Toast.LENGTH_SHORT)

        fun release() {
            Timber.v("release")
            released = true
            together.detach(this)
            disconnectPlayer()
            activityListener = null
        }

        fun subscribeToWebSocket() {
            subscribeJob?.cancel()
            try {
                subscribeJob =
                    viewModelScope.launch {
                        coroutineScope {
                            api.webSocket
                                .subscribe<PlaystateMessage>()
                                .onEach { message ->
                                    message.data?.let { request ->
                                        Timber.v("Received playstate request: %s", request)
                                        withContext(WholphinDispatchers.Main) {
                                            handlePlaystateRequest(request)
                                        }
                                    }
                                }.catch { ex ->
                                    Timber.e(ex, "Error in websocket subscription")
                                }.launchIn(this)
                        }
                    }
            } catch (ex: CancellationException) {
                throw ex
            } catch (ex: Exception) {
                Timber.e(ex, "Error in playback websocket subscription")
                if (viewModelScope.isActive) {
                    subscribeToWebSocket()
                }
            }
        }

        private suspend fun handlePlaystateRequest(request: PlaystateRequest) =
            withContext(WholphinDispatchers.Main) {
                when (request.command) {
                    PlaystateCommand.STOP -> {
                        release()
                        navigationManager.goBack()
                    }

                    PlaystateCommand.PAUSE -> {
                        player.userPause()
                    }

                    PlaystateCommand.UNPAUSE -> {
                        player.userPlay()
                    }

                    PlaystateCommand.NEXT_TRACK -> {
                        playNextUp()
                    }

                    PlaystateCommand.PREVIOUS_TRACK -> {
                        playPrevious()
                    }

                    PlaystateCommand.SEEK -> {
                        request.seekPositionTicks?.ticks?.let {
                            player.jumpTo(it.inWholeMilliseconds)
                        }
                    }

                    PlaystateCommand.REWIND -> {
                        player.seekBack(
                            preferences.appPreferences.playbackPreferences.skipBackMs.milliseconds,
                        )
                    }

                    PlaystateCommand.FAST_FORWARD -> {
                        player.seekForward(
                            preferences.appPreferences.playbackPreferences.skipForwardMs.milliseconds,
                        )
                    }

                    PlaystateCommand.PLAY_PAUSE -> {
                        player.userPlayPause()
                    }
                }
            }

        /**
         * Atomically update [currentMediaInfo]
         */
        internal suspend fun updateCurrentMedia(block: (CurrentMediaInfo) -> CurrentMediaInfo) =
            withContext(WholphinDispatchers.Default) {
                _state.update {
                    it.copy(currentMediaInfo = block.invoke(it.currentMediaInfo))
                }
            }

        private fun updateDecoder(
            decoderName: String,
            type: MediaType,
        ) {
            viewModelScope.launchDefault {
                val codecInfo =
                    MediaCodecList(MediaCodecList.ALL_CODECS)
                        .codecInfos
                        .firstOrNull { !it.isEncoder && it.name == decoderName }
                val decoderString =
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        if (codecInfo?.isHardwareAccelerated == true) {
                            "$decoderName (HW)"
                        } else {
                            decoderName
                        }
                    } else {
                        decoderName
                    }
                updateCurrentPlayback {
                    when (type) {
                        MediaType.VIDEO -> it?.copy(videoDecoder = decoderString)
                        MediaType.AUDIO -> it?.copy(audioDecoder = decoderString)
                        else -> throw IllegalArgumentException("Unsupported type: $type")
                    }
                }
            }
        }

        override fun onVideoDecoderInitialized(
            eventTime: AnalyticsListener.EventTime,
            decoderName: String,
            initializedTimestampMs: Long,
            initializationDurationMs: Long,
        ) {
            Timber.v("onVideoDecoderInitialized: decoder=$decoderName")
            updateDecoder(decoderName, MediaType.VIDEO)
        }

        override fun onVideoDisabled(
            eventTime: AnalyticsListener.EventTime,
            decoderCounters: DecoderCounters,
        ) {
            Timber.d("onVideoDisabled")
            updateCurrentPlayback { it?.copy(videoDecoder = null) }
        }

        override fun onVideoInputFormatChanged(
            eventTime: AnalyticsListener.EventTime,
            format: Format,
            decoderReuseEvaluation: DecoderReuseEvaluation?,
        ) {
            decoderReuseEvaluation?.let { decoder ->
                if (decoder.result != DecoderReuseEvaluation.REUSE_RESULT_NO) {
                    Timber.d("onVideoInputFormatChanged: decoder=${decoder.decoderName}")
                    updateDecoder(decoder.decoderName, MediaType.VIDEO)
                }
            }
        }

        override fun onAudioDecoderInitialized(
            eventTime: AnalyticsListener.EventTime,
            decoderName: String,
            initializedTimestampMs: Long,
            initializationDurationMs: Long,
        ) {
            Timber.d("decoder: onAudioDecoderInitialized: decoder=$decoderName")
            updateDecoder(decoderName, MediaType.AUDIO)
        }

        override fun onAudioInputFormatChanged(
            eventTime: AnalyticsListener.EventTime,
            format: Format,
            decoderReuseEvaluation: DecoderReuseEvaluation?,
        ) {
            decoderReuseEvaluation?.let { decoder ->
                if (decoder.result != DecoderReuseEvaluation.REUSE_RESULT_NO) {
                    Timber.d("decoder: onAudioInputFormatChanged: decoder=${decoder.decoderName}")
                    updateDecoder(decoder.decoderName, MediaType.AUDIO)
                }
            }
        }

        override fun onAudioDisabled(
            eventTime: AnalyticsListener.EventTime,
            decoderCounters: DecoderCounters,
        ) {
            Timber.d("decoder: onAudioDisabled")
            updateCurrentPlayback { it?.copy(audioDecoder = null) }
        }

        private var subtitleDelaySaveJob: Job? = null

        fun updateSubtitleDelay(delta: Duration) {
            subtitleDelaySaveJob?.cancel()
            updateCurrentPlayback {
                it?.let {
                    val newDelay = it.subtitleDelay + delta
                    val result = it.copy(subtitleDelay = it.subtitleDelay + delta)
                    subtitleDelaySaveJob =
                        viewModelScope.launchIO {
                            // Debounce & save
                            state.value.currentItemPlayback?.takeUnless { groupOnlyVersion }?.let { item ->
                                delay(1500)
                                itemPlaybackRepository.saveTrackModifications(
                                    item.itemId,
                                    item.subtitleIndex,
                                    newDelay,
                                )
                            }
                        }
                    result
                }
            }
        }

        suspend fun loadSubtitleDelay() {
            state.value.currentPlayback?.let {
                if (it.subtitleIndexEnabled && !groupOnlyVersion) {
                    val result =
                        itemPlaybackRepository.getTrackModifications(it.item.id, it.subtitleIndex)
                    if (result != null) {
                        Timber.v(
                            "Loading subtitle delay %s for track=%s, itemId=%s",
                            result.delayMs,
                            it.subtitleIndex,
                            it.item.id,
                        )
                        updateCurrentPlayback { it?.copy(subtitleDelay = result.delayMs.milliseconds) }
                    }
                }
            }
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            screensaverService.keepScreenOn(isPlaying)
        }

        override fun onAvailableCommandsChanged(availableCommands: Player.Commands) {
            val player = this@PlaybackViewModel.player
            if (availableCommands.contains(Player.COMMAND_PREPARE) && player is MpvPlayer) {
                // MpvPlayer is initialized, so configure subtitles
                Timber.i("Applying subtitle config to MPV")
                viewModelScope.launchDefault {
                    val configuration = context.resources.configuration
                    val density = Density(context.resources.displayMetrics.density)
                    preferences.appPreferences.interfacePreferences.subtitlesPreferences.applyToMpv(
                        configuration,
                        density,
                    )
                }
            }
        }

        fun updateDensity(density: Density) {
            Timber.d("Density changed")
            viewModelScope.launchDefault {
                val availableCommands = onMain { player.availableCommands }
                if (availableCommands.contains(Player.COMMAND_PREPARE) && player is MpvPlayer) {
                    Timber.i("Applying density change for subtitle config to MPV")
                    val configuration = context.resources.configuration
                    preferences.appPreferences.interfacePreferences.subtitlesPreferences.applyToMpv(
                        configuration,
                        density,
                    )
                }
            }
        }

        override fun onBandwidthEstimate(
            eventTime: AnalyticsListener.EventTime,
            totalLoadTimeMs: Int,
            totalBytesLoaded: Long,
            bitrateEstimate: Long,
        ) {
            Timber.v(
                "onBandwidthEstimate: totalLoadTimeMs=%s, totalBytesLoaded=%s, bitrateEstimate=%s",
                totalLoadTimeMs,
                totalBytesLoaded,
                bitrateEstimate,
            )
            if (totalLoadTimeMs > 0 && totalBytesLoaded > 0) {
                _state.update {
                    it.copy(
                        analyticsState =
                            it.analyticsState.copy(
                                bitrate = formatBitrate((totalBytesLoaded.toDouble() / (totalLoadTimeMs / 1000.0) * 8).roundToInt()),
                                bitrateEstimate = formatBitrate(bitrateEstimate.toInt()),
                            ),
                    )
                }
            }
        }

        override fun onDroppedVideoFrames(
            eventTime: AnalyticsListener.EventTime,
            droppedFrames: Int,
            elapsedMs: Long,
        ) {
            _state.update {
                it.copy(
                    analyticsState =
                        it.analyticsState.copy(
                            droppedFrames = it.analyticsState.droppedFrames + droppedFrames,
                        ),
                )
            }
        }
    }
