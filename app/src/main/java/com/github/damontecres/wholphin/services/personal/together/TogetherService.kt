package com.github.damontecres.wholphin.services.personal.together

/*
 * Wholphin-Personal: the group this TV is in. It lives as long as the player does: leaving the player
 * leaves the group, without stopping the others. Names of users never go to the log
 *
 * Adapted in part from Tally (https://github.com/Scdouglas1999/Tally) by Scdouglas1999, GPL-2.0,
 * "together/TogetherService.kt". The SDK used here gives the content of the group's messages, so its
 * reading of the raw socket is not needed
 */

import com.github.damontecres.wholphin.data.ServerRepository
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.preferences.PlayerBackend
import com.github.damontecres.wholphin.services.NavigationManager
import com.github.damontecres.wholphin.services.PlaylistCreationResult
import com.github.damontecres.wholphin.services.PlaylistCreator
import com.github.damontecres.wholphin.services.UserPreferencesService
import com.github.damontecres.wholphin.ui.nav.Destination
import com.github.damontecres.wholphin.util.WholphinDispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.jellyfin.sdk.api.client.ApiClient
import org.jellyfin.sdk.api.client.extensions.syncPlayApi
import org.jellyfin.sdk.api.client.extensions.systemApi
import org.jellyfin.sdk.api.sockets.SocketApiState
import org.jellyfin.sdk.api.sockets.subscribe
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.GroupStateType
import org.jellyfin.sdk.model.api.GroupUpdate
import org.jellyfin.sdk.model.api.JoinGroupRequestDto
import org.jellyfin.sdk.model.api.NewGroupRequestDto
import org.jellyfin.sdk.model.api.PingRequestDto
import org.jellyfin.sdk.model.api.PlayQueueUpdateReason
import org.jellyfin.sdk.model.api.PlaybackRequestType
import org.jellyfin.sdk.model.api.SendCommand
import org.jellyfin.sdk.model.api.SyncPlayCommandMessage
import org.jellyfin.sdk.model.api.SyncPlayGroupDoesNotExistUpdate
import org.jellyfin.sdk.model.api.SyncPlayGroupJoinedUpdate
import org.jellyfin.sdk.model.api.SyncPlayGroupLeftUpdate
import org.jellyfin.sdk.model.api.SyncPlayGroupUpdateMessage
import org.jellyfin.sdk.model.api.SyncPlayLibraryAccessDeniedUpdate
import org.jellyfin.sdk.model.api.SyncPlayNotInGroupUpdate
import org.jellyfin.sdk.model.api.SyncPlayPlayQueueUpdate
import org.jellyfin.sdk.model.api.SyncPlayStateUpdate
import org.jellyfin.sdk.model.api.SyncPlayUserJoinedUpdate
import org.jellyfin.sdk.model.api.SyncPlayUserLeftUpdate
import timber.log.Timber
import java.time.Instant
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TogetherService
    @Inject
    constructor(
        private val api: ApiClient,
        private val serverRepository: ServerRepository,
        private val userPreferencesService: UserPreferencesService,
        private val playlistCreator: PlaylistCreator,
        private val navigationManager: NavigationManager,
    ) : GroupControls {
        private val scope = CoroutineScope(SupervisorJob() + WholphinDispatchers.Main)
        private val clock = ServerClock()

        val sync =
            GroupSync(
                server = JellyfinGroupServer(api),
                clock = clock,
                scope = scope,
                onSeek = { position, forward -> say(TogetherNotice.Seek(position, forward)) },
            )

        private val _state = MutableStateFlow(TogetherState())
        val state: StateFlow<TogetherState> = _state.asStateFlow()

        private val _notices = MutableSharedFlow<TogetherNotice>(extraBufferCapacity = 16)
        val notices: SharedFlow<TogetherNotice> = _notices.asSharedFlow()

        /** The groups on the server which this user may join */
        private val _groups = MutableStateFlow<List<TogetherGroup>>(emptyList())
        val groups: StateFlow<List<TogetherGroup>> = _groups.asStateFlow()

        private val jobs = mutableListOf<Job>()
        private var joinJob: Job? = null
        private var linkJob: Job? = null
        private var waitingJob: Job? = null
        private var membersJob: Job? = null
        private var lastLeft: String? = null

        /** The player page has been asked for, & is not there yet */
        private var openingPlayer = false

        /** What to put in the group's queue once in it */
        private var toPlay: Pair<List<UUID>, Long>? = null
        private var sawQueue = false

        /** To mark this user in the list of the group */
        val userName: String? get() = serverRepository.currentUserDto?.name

        private var externalPlayer = false

        /** As last known, to draw a menu at once: [access] then tells for sure */
        val accessNow: TogetherAccess
            get() =
                if (externalPlayer) {
                    TogetherAccess.NONE
                } else {
                    TogetherAccess.of(serverRepository.currentUserDto?.policy?.syncPlayAccess)
                }

        /** What the user may do. Nothing with an external player, which cannot be kept in step */
        suspend fun access(): TogetherAccess {
            val access = TogetherAccess.of(serverRepository.currentUserDto?.policy?.syncPlayAccess)
            if (access == TogetherAccess.NONE) return access
            val backend =
                userPreferencesService
                    .getCurrent()
                    .appPreferences.playbackPreferences.playerBackend
            externalPlayer = backend == PlayerBackend.EXTERNAL_PLAYER
            return if (externalPlayer) TogetherAccess.NONE else access
        }

        /** The list stays empty on an error, or without the permission */
        suspend fun refreshGroups() {
            _groups.value =
                try {
                    if (access() == TogetherAccess.NONE) {
                        emptyList()
                    } else {
                        listGroups()
                    }
                } catch (ex: CancellationException) {
                    throw ex
                } catch (ex: Exception) {
                    Timber.w("Group list failed: %s", ex.javaClass.simpleName)
                    emptyList()
                }
        }

        private suspend fun listGroups(): List<TogetherGroup> =
            api.syncPlayApi.syncPlayGetGroups().content.map {
                TogetherGroup(it.groupId, it.groupName, it.participants, it.state == GroupStateType.PLAYING)
            }

        /** A new group playing [item] from [positionMs] */
        fun create(
            item: BaseItem,
            positionMs: Long,
        ) {
            // The name is shown to everyone: never the title of an episode
            val name =
                item.data.seriesName?.takeIf { item.type == BaseItemKind.EPISODE }
                    ?: item.name
                    ?: ""
            enter(name, TogetherFailure.CREATE) {
                toPlay = queueFrom(item) to positionMs
                api.syncPlayApi.syncPlayCreateGroup(NewGroupRequestDto(name))
            }
        }

        fun join(group: TogetherGroup) {
            enter(group.name, TogetherFailure.JOIN) {
                toPlay = null
                api.syncPlayApi.syncPlayJoinGroup(JoinGroupRequestDto(group.id))
            }
        }

        /** [item] & what follows it, as the player would queue it */
        private suspend fun queueFrom(item: BaseItem): List<UUID> {
            val following =
                if (item.type == BaseItemKind.EPISODE || item.type == BaseItemKind.MOVIE) {
                    try {
                        val result =
                            playlistCreator.createFrom(
                                item = item.data,
                                movieCollectionNextUp =
                                    userPreferencesService
                                        .getCurrent()
                                        .appPreferences.playbackPreferences.movieCollectionNextUp,
                            )
                        (result as? PlaylistCreationResult.Success)
                            ?.playlist
                            ?.items
                            ?.map { it.id }
                            .orEmpty()
                    } catch (ex: CancellationException) {
                        throw ex
                    } catch (ex: Exception) {
                        Timber.w("No queue for the group: %s", ex.javaClass.simpleName)
                        emptyList()
                    }
                } else {
                    emptyList()
                }
            return (listOf(item.id) + following).distinct().take(QUEUE_LIMIT)
        }

        private fun enter(
            name: String,
            failure: TogetherFailure,
            request: suspend () -> Unit,
        ) {
            if (_state.value.active) return
            _state.value = TogetherState(joining = name)
            sawQueue = false
            joinJob =
                scope.launch {
                    try {
                        listen()
                        // The server answers on the socket only: asked without it, the answer is lost
                        val connected =
                            withTimeoutOrNull(SOCKET_WAIT_MS) {
                                api.webSocket.state.first { it is SocketApiState.Connected }
                            }
                        if (connected == null) {
                            fail(failure)
                            return@launch
                        }
                        request()
                        delay(JOIN_WAIT_MS)
                        fail(failure)
                    } catch (ex: CancellationException) {
                        throw ex
                    } catch (ex: Exception) {
                        Timber.w("Entering a group failed: %s", ex.javaClass.simpleName)
                        fail(failure)
                    }
                }
        }

        private fun fail(failure: TogetherFailure) {
            say(TogetherNotice.Failed(failure))
            leave()
        }

        /** The socket's messages, before anything is asked */
        private fun listen() {
            if (jobs.any { it.isActive }) return
            jobs +=
                api.webSocket
                    .subscribe<SyncPlayGroupUpdateMessage>()
                    .onEach { onUpdate(it.data) }
                    .catch { Timber.w("Group messages ended: %s", it.javaClass.simpleName) }
                    // Subscribed before the request is made
                    .launchIn(scope)
            jobs +=
                api.webSocket
                    .subscribe<SyncPlayCommandMessage>()
                    .onEach { message -> message.data?.let(::onCommand) }
                    .catch { Timber.w("Group orders ended: %s", it.javaClass.simpleName) }
                    .launchIn(scope)
            jobs +=
                scope.launch(start = CoroutineStart.UNDISPATCHED) {
                    api.webSocket.state.collect { onSocket(it) }
                }
        }

        internal fun onCommand(command: SendCommand) {
            val group = _state.value.group ?: return
            if (command.groupId != group.id || _state.value.link != GroupLink.OK) return
            sync.onCommand(
                GroupCommand(
                    type = command.command,
                    playlistItemId = command.playlistItemId,
                    positionMs = (command.positionTicks ?: 0L) / SyncPolicy.TICKS_PER_MS,
                    whenAt = command.`when`.toServerInstant(),
                ),
            )
        }

        internal fun onUpdate(update: GroupUpdate) {
            if (update is SyncPlayGroupJoinedUpdate) {
                onJoined(update)
                return
            }
            if (!_state.value.active) return
            when (update) {
                is SyncPlayUserJoinedUpdate -> {
                    val name = update.data
                    _state.update { state ->
                        state.copy(
                            group = state.group?.let { it.copy(members = (it.members + name).distinct()) },
                        )
                    }
                    say(TogetherNotice.Joined(name))
                    // A list being read may be from before they came
                    if (membersJob?.isActive == true) lastLeft?.let { readMembers(it) }
                }

                is SyncPlayUserLeftUpdate -> {
                    say(TogetherNotice.Left(update.data))
                    readMembers(update.data)
                }

                is SyncPlayStateUpdate -> {
                    onGroupState(update.data.state, update.data.reason)
                }

                is SyncPlayPlayQueueUpdate -> {
                    val data = update.data
                    val changes = !sawQueue || data.reason in VIDEO_CHANGES
                    sawQueue = true
                    onQueue(
                        GroupQueue(
                            itemIds = data.playlist.map { it.itemId },
                            playlistItemIds = data.playlist.map { it.playlistItemId },
                            index = data.playingItemIndex,
                            startPositionTicks = data.startPositionTicks,
                        ),
                        changes,
                    )
                }

                is SyncPlayLibraryAccessDeniedUpdate -> {
                    fail(TogetherFailure.LIBRARY)
                }

                is SyncPlayGroupDoesNotExistUpdate,
                is SyncPlayNotInGroupUpdate,
                is SyncPlayGroupLeftUpdate,
                -> {
                    // While joining again this is about the group as it was, which the server forgot
                    if (update !is SyncPlayGroupDoesNotExistUpdate && _state.value.link != GroupLink.OK) return
                    // Or about a group left before this one
                    val old = update.groupId != _state.value.group?.id
                    if (update is SyncPlayGroupLeftUpdate && old) return
                    say(TogetherNotice.Gone)
                    end()
                }

                else -> {}
            }
        }

        /**
         * Who is left after [left] went. The server names each user once, however many devices they have,
         * so the name alone does not say whether it is still there: the list is read again
         */
        private fun readMembers(left: String) {
            val id = _state.value.group?.id ?: return
            lastLeft = left
            membersJob?.cancel()
            membersJob =
                scope.launch {
                    val read =
                        try {
                            listGroups().firstOrNull { it.id == id }?.members
                        } catch (ex: CancellationException) {
                            throw ex
                        } catch (ex: Exception) {
                            Timber.w("Reading who is in the group failed: %s", ex.javaClass.simpleName)
                            null
                        }
                    val me = userName
                    _state.update { state ->
                        val group = state.group?.takeIf { it.id == id } ?: return@update state
                        val members = read ?: group.members.filterNot { it == left }
                        // This TV is in the group, so there is always somebody
                        val withMe = (members + listOfNotNull(me)).distinct()
                        state.copy(group = group.copy(members = withMe.ifEmpty { group.members }))
                    }
                }
        }

        private fun onJoined(update: SyncPlayGroupJoinedUpdate) {
            // Nobody asked any more: not left in a group this TV does not show
            if (!_state.value.active) {
                scope.launch { leaveOnServer() }
                return
            }
            joinJob?.cancel()
            linkJob?.cancel()
            val data = update.data
            val rejoined = _state.value.group != null
            sawQueue = false
            _state.value =
                TogetherState(
                    group = TogetherGroup(data.groupId, data.groupName, data.participants),
                    inPlayer = sync.host != null,
                )
            PlayerCommands.group = this
            if (!rejoined) startClock() else sync.rejoined()
            toPlay?.let { (items, position) ->
                toPlay = null
                joinJob =
                    scope.launch {
                        try {
                            JellyfinGroupServer(api).newQueue(items, position)
                        } catch (ex: CancellationException) {
                            throw ex
                        } catch (ex: Exception) {
                            Timber.w("The group's queue was refused: %s", ex.javaClass.simpleName)
                            fail(TogetherFailure.CREATE)
                        }
                    }
            }
        }

        private fun onGroupState(
            state: GroupStateType,
            reason: PlaybackRequestType,
        ) {
            if (state == GroupStateType.PAUSED && reason == PlaybackRequestType.PAUSE) say(TogetherNotice.Paused)
            if (state != GroupStateType.WAITING) {
                waitingJob?.cancel()
                _state.update { it.copy(waiting = false) }
            } else if (waitingJob?.isActive != true) {
                waitingJob =
                    scope.launch {
                        delay(WAITING_SHOWN_MS)
                        _state.update { it.copy(waiting = true) }
                    }
            }
        }

        private fun onQueue(
            queue: GroupQueue,
            changesVideo: Boolean,
        ) {
            val opening = changesVideo && sync.host == null && !openingPlayer
            sync.onQueue(queue, changesVideo)
            val itemId = queue.itemId
            if (opening && itemId != null) {
                openingPlayer = true
                navigationManager.navigateTo(
                    Destination.Playback(
                        itemId = itemId,
                        positionMs = queue.startPositionTicks / SyncPolicy.TICKS_PER_MS,
                    ),
                )
            }
        }

        /** The player page is there, & this TV's group plays in it */
        fun attach(host: GroupHost) {
            openingPlayer = false
            sync.host = host
            _state.update { it.copy(inPlayer = true) }
        }

        /** The player page is gone: out of the group */
        fun detach(host: GroupHost) {
            if (sync.host !== host) return
            sync.host = null
            leave()
        }

        /** Out of the group. The others go on */
        fun leave() {
            if (!_state.value.active) return
            end()
            scope.launch { leaveOnServer() }
        }

        private suspend fun leaveOnServer() {
            try {
                api.syncPlayApi.syncPlayLeaveGroup()
            } catch (ex: CancellationException) {
                throw ex
            } catch (ex: Exception) {
                Timber.w("Leaving the group failed: %s", ex.javaClass.simpleName)
            }
        }

        private fun end() {
            PlayerCommands.group = null
            joinJob?.cancel()
            linkJob?.cancel()
            waitingJob?.cancel()
            membersJob?.cancel()
            jobs.forEach { it.cancel() }
            jobs.clear()
            toPlay = null
            openingPlayer = false
            sync.reset()
            _state.value = TogetherState()
        }

        /** The server forgets a TV whose socket closed: it has to join again */
        internal fun onSocket(socket: SocketApiState) {
            val state = _state.value
            if (state.group == null) return
            val connected = socket is SocketApiState.Connected
            if (!connected && state.link == GroupLink.OK) {
                Timber.i("Group connection lost")
                sync.free(state.waiting)
                waitingJob?.cancel()
                _state.update { it.copy(link = GroupLink.RETRYING, waiting = false) }
                say(TogetherNotice.LinkLost)
                linkJob =
                    scope.launch {
                        delay(LOST_AFTER_MS)
                        _state.update { it.copy(link = GroupLink.LOST) }
                        while (isActive) {
                            delay(RETRY_MS)
                            rejoin()
                        }
                    }
            } else if (connected && state.link != GroupLink.OK) {
                scope.launch { rejoin() }
            }
        }

        /** Also "try now" */
        fun retry() {
            scope.launch { rejoin() }
        }

        private suspend fun rejoin() {
            val group = _state.value.group ?: return
            if (_state.value.link == GroupLink.OK || api.webSocket.state.value !is SocketApiState.Connected) return
            try {
                if (listGroups().none { it.id == group.id }) {
                    say(TogetherNotice.Gone)
                    end()
                } else {
                    api.syncPlayApi.syncPlayJoinGroup(JoinGroupRequestDto(group.id))
                }
            } catch (ex: CancellationException) {
                throw ex
            } catch (ex: Exception) {
                Timber.w("Joining again failed: %s", ex.javaClass.simpleName)
            }
        }

        private fun startClock() {
            jobs +=
                scope.launch {
                    var taken = 0
                    while (isActive) {
                        sampleClock()
                        taken++
                        delay(if (taken < CLOCK_BURST) CLOCK_BURST_GAP_MS else ServerClock.INTERVAL_MS)
                    }
                }
        }

        private suspend fun sampleClock() {
            try {
                val sentAt = Instant.now()
                val utc = api.systemApi.getUtcTime().content
                clock.add(
                    ClockSample(
                        sentAt = sentAt,
                        serverReceived = utc.requestReceptionTime.toServerInstant(),
                        serverSent = utc.responseTransmissionTime.toServerInstant(),
                        receivedAt = Instant.now(),
                    ),
                )
                api.syncPlayApi.syncPlayPing(PingRequestDto(clock.pingMs))
            } catch (ex: CancellationException) {
                throw ex
            } catch (ex: Exception) {
                Timber.w("Server time failed: %s", ex.javaClass.simpleName)
            }
        }

        private fun say(notice: TogetherNotice) {
            _notices.tryEmit(notice)
        }

        // The user's commands, only while connected: otherwise the video is this TV's own

        override fun controls(player: androidx.media3.common.Player): Boolean =
            _state.value.let { it.group != null && it.link == GroupLink.OK } && sync.host?.groupPlayer === player

        override fun play() = sync.play()

        override fun pause() = sync.pause()

        override fun seekTo(positionMs: Long) {
            val from = sync.host?.groupPlayer?.currentPosition ?: return
            sync.seek(positionMs)
            say(TogetherNotice.Seek(positionMs, positionMs >= from))
        }

        override fun hold() = sync.hold()

        override fun release() = sync.release()

        private companion object {
            const val SOCKET_WAIT_MS = 15_000L
            const val JOIN_WAIT_MS = 10_000L
            const val WAITING_SHOWN_MS = 700L
            const val LOST_AFTER_MS = 15_000L
            const val RETRY_MS = 5_000L
            const val QUEUE_LIMIT = 50
            const val CLOCK_BURST = 4
            const val CLOCK_BURST_GAP_MS = 250L
            val VIDEO_CHANGES =
                setOf(
                    PlayQueueUpdateReason.NEW_PLAYLIST,
                    PlayQueueUpdateReason.SET_CURRENT_ITEM,
                    PlayQueueUpdateReason.NEXT_ITEM,
                    PlayQueueUpdateReason.PREVIOUS_ITEM,
                )
        }
    }
