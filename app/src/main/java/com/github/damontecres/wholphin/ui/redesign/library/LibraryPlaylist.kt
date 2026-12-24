package com.github.damontecres.wholphin.ui.redesign.library

/*
 * Wholphin-Personal redesign: a video playlist. The library's keys & panels above full width rows.
 * Data, actions and menus are the ones of PlaylistDetails, on the same view models. Music playlists
 * keep the app's screen
 */

import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.data.filter.DefaultFilterOptions
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.data.model.CollectionFolderFilter
import com.github.damontecres.wholphin.preferences.UserPreferences
import com.github.damontecres.wholphin.ui.FontAwesome
import com.github.damontecres.wholphin.ui.LocalImageUrlService
import com.github.damontecres.wholphin.ui.cards.FavoriteIndicator
import com.github.damontecres.wholphin.ui.cards.WatchedIcon
import com.github.damontecres.wholphin.ui.components.CollectionFolderListDetails
import com.github.damontecres.wholphin.ui.components.CollectionFolderViewModel
import com.github.damontecres.wholphin.ui.components.ContextMenu
import com.github.damontecres.wholphin.ui.components.ContextMenuActions
import com.github.damontecres.wholphin.ui.components.ContextMenuDialog
import com.github.damontecres.wholphin.ui.components.ContextMenuUtils
import com.github.damontecres.wholphin.ui.components.LoadingPage
import com.github.damontecres.wholphin.ui.components.MusicContextActions
import com.github.damontecres.wholphin.ui.components.ViewOptions
import com.github.damontecres.wholphin.ui.components.ViewOptionsType
import com.github.damontecres.wholphin.ui.data.AddToPlaylistDialog
import com.github.damontecres.wholphin.ui.data.PlaylistSortOptions
import com.github.damontecres.wholphin.ui.data.SortAndDirection
import com.github.damontecres.wholphin.ui.data.rememberAddToPlaylistDialog
import com.github.damontecres.wholphin.ui.detail.AlphabetButtons
import com.github.damontecres.wholphin.ui.detail.ConfirmMediaTypeDialog
import com.github.damontecres.wholphin.ui.detail.PlaylistDetails
import com.github.damontecres.wholphin.ui.detail.PlaylistViewModel
import com.github.damontecres.wholphin.ui.detail.music.MusicQueueMarker
import com.github.damontecres.wholphin.ui.formatDuration
import com.github.damontecres.wholphin.ui.formatTime
import com.github.damontecres.wholphin.ui.launchIO
import com.github.damontecres.wholphin.ui.main.settings.MoveDirection
import com.github.damontecres.wholphin.ui.nav.Destination
import com.github.damontecres.wholphin.ui.playback.isPlayKeyUp
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import com.github.damontecres.wholphin.ui.redesign.LocalContextMenuAsPanel
import com.github.damontecres.wholphin.ui.roundMinutes
import com.github.damontecres.wholphin.ui.roundSeconds
import com.github.damontecres.wholphin.ui.tryRequestFocus
import com.github.damontecres.wholphin.ui.util.LocalClock
import com.github.damontecres.wholphin.util.ApiRequestPager
import com.github.damontecres.wholphin.util.DataLoadingState
import com.github.damontecres.wholphin.util.WholphinDispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.ImageType
import org.jellyfin.sdk.model.api.ItemSortBy
import org.jellyfin.sdk.model.api.MediaType
import org.jellyfin.sdk.model.api.SortOrder
import org.jellyfin.sdk.model.extensions.ticks
import java.util.UUID

/** The same as PlaylistDetails, which keeps it private */
private val PlaylistViewOptions =
    ViewOptions(
        spacing = 0,
        showDetails = true,
        type = ViewOptionsType.LIST,
    )

/** The same as PlaylistViewModel asks before deciding what a playlist is */
private const val MUSIC_CHECK_LIMIT = 50

/** How long a move may take before another one is accepted anyway */
private const val MOVE_WAIT_MS = 5000L

/** The playlist page: the app's one for music, the new one for everything else */
@Composable
fun PlaylistPage(
    preferences: UserPreferences,
    destination: Destination.MediaItem,
    modifier: Modifier = Modifier,
    collectionViewModel: CollectionFolderViewModel =
        hiltViewModel<CollectionFolderViewModel, CollectionFolderViewModel.Factory>(
            creationCallback = {
                it.create(
                    itemId = destination.itemId.toString(),
                    initialSortAndDirection = SortAndDirection(ItemSortBy.DEFAULT, SortOrder.ASCENDING),
                    recursive = false,
                    collectionFilter = CollectionFolderFilter(),
                    useSeriesForPrimary = false,
                    defaultViewOptions = PlaylistViewOptions,
                )
            },
        ),
    viewModel: PlaylistViewModel =
        hiltViewModel<PlaylistViewModel, PlaylistViewModel.Factory>(
            creationCallback = { it.create(destination.itemId, collectionViewModel.state) },
        ),
) {
    val state by collectionViewModel.state.collectAsState()
    val item = (state.item as? DataLoadingState.Success)?.data
    val items = (state.items as? DataLoadingState.Success)?.data
    val serverType = item?.data?.mediaType
    // Null until it is known, so the wrong screen is never shown
    val music by produceState<Boolean?>(null, serverType, items != null) {
        value =
            when {
                serverType == MediaType.AUDIO -> true
                serverType == MediaType.VIDEO -> false
                items == null -> null
                else -> onlyMusic(items)
            }
    }
    val failed = state.item is DataLoadingState.Error || state.items is DataLoadingState.Error
    // The menu leaves no room around a playlist: a music one takes the old pages', a video one the libraries'
    val videoModifier = modifier.padding(horizontal = PlayerTheme.ScreenPadding - 16.dp)
    if (music == true) {
        val oldModifier = modifier.padding(start = PlayerTheme.ScreenPadding, end = 16.dp)
        PlaylistDetails(preferences, destination, oldModifier, collectionViewModel, viewModel)
    } else if (music == false || failed) {
        VideoPlaylistPage(preferences, destination, collectionViewModel, viewModel, videoModifier)
    } else {
        LoadingPage(videoModifier, focusEnabled = false)
    }
}

/** Whether a short list has nothing but songs, as the server does not always say what a playlist is */
internal suspend fun onlyMusic(items: List<BaseItem?>): Boolean {
    if (items.isEmpty() || items.size > MUSIC_CHECK_LIMIT) return false
    return withContext(WholphinDispatchers.IO) {
        items.indices.all { index ->
            val item = if (items is ApiRequestPager<*>) items.getBlocking(index) as? BaseItem else items[index]
            item?.type == BaseItemKind.AUDIO
        }
    }
}

@Composable
internal fun VideoPlaylistPage(
    preferences: UserPreferences,
    destination: Destination.MediaItem,
    collectionViewModel: CollectionFolderViewModel,
    viewModel: PlaylistViewModel,
    modifier: Modifier = Modifier,
    // Replaced by the tests: they need the whole app
    menu: @Composable (ContextMenu, () -> Unit) -> Unit = { contextMenu, onDismiss ->
        ContextMenuDialog(
            onDismissRequest = onDismiss,
            getMediaSource = null,
            contextMenu = contextMenu,
            preferredSubtitleLanguage = null,
        )
    },
    addToPlaylist: AddToPlaylistDialog = rememberAddToPlaylistDialog(),
    playlists: @Composable (AddToPlaylistDialog) -> Unit = { it.Compose() },
    pageMenu: @Composable (ContextMenuUtils) -> Unit = ShowContextMenu,
    askType: @Composable (onConfirm: (MediaType) -> Unit, onCancel: () -> Unit) -> Unit = { onConfirm, onCancel ->
        ConfirmMediaTypeDialog(onConfirm = onConfirm, onCancel = onCancel)
    },
) {
    val state by collectionViewModel.state.collectAsState()
    val playlistState by viewModel.state.collectAsState()
    var contextMenu by remember { mutableStateOf<ContextMenu?>(null) }
    var confirmType by remember { mutableStateOf<Triple<Int, BaseItem, Boolean>?>(null) }

    fun play(
        index: Int,
        item: BaseItem,
        shuffle: Boolean,
        mediaType: MediaType = viewModel.state.value.mediaType,
    ) {
        val current = collectionViewModel.state.value
        when (mediaType) {
            MediaType.VIDEO -> {
                collectionViewModel.navigateTo(
                    Destination.PlaybackList(
                        itemId = destination.itemId,
                        startIndex = index,
                        shuffle = shuffle,
                        filter = current.filter,
                        sortAndDirection = current.sortAndDirection,
                    ),
                )
            }

            MediaType.AUDIO -> {
                viewModel.play(item, index, shuffle, current.filter, current.sortAndDirection)
            }

            else -> {
                confirmType = Triple(index, item, shuffle)
            }
        }
    }

    fun showMenu(
        index: Int,
        item: BaseItem,
        fromLongClick: Boolean,
    ) {
        val canEdit = viewModel.state.value.canEdit
        contextMenu =
            if (item.type == BaseItemKind.AUDIO) {
                ContextMenu.ForMusic(
                    fromLongClick = fromLongClick,
                    item = item,
                    index = index,
                    canDelete = viewModel.canDelete(item, preferences.appPreferences),
                    canRemoveFromQueue = false,
                    actions =
                        MusicContextActions(
                            navigateTo = { collectionViewModel.navigateTo(it) },
                            onClickPlay = { at, song -> play(at, song, false, MediaType.AUDIO) },
                            onClickPlayNext = { _, song -> viewModel.playNext(song) },
                            onClickAddToQueue = { viewModel.addToQueue(it, Int.MAX_VALUE) },
                            onClickFavorite = { id, favorite -> collectionViewModel.setFavorite(index, id, favorite) },
                            onClickAddPlaylist = addToPlaylist::showFor,
                            onClickRemoveFromQueue = { _, _ -> },
                            onDeleteItem = { collectionViewModel.deleteItem(index, item) },
                            onRemoveFromPlaylist = viewModel::removeFromPlaylist,
                        ),
                    showRemoveFromPlaylist = canEdit,
                )
            } else {
                ContextMenu.ForBaseItem(
                    fromLongClick = fromLongClick,
                    item = item,
                    index = index,
                    chosenStreams = null,
                    showGoTo = true,
                    showStreamChoices = false,
                    canDelete = viewModel.canDelete(item, preferences.appPreferences),
                    canRemoveContinueWatching = false,
                    canRemoveNextUp = false,
                    actions =
                        ContextMenuActions(
                            navigateTo = { collectionViewModel.navigateTo(it) },
                            onClickWatch = { id, watched -> collectionViewModel.setWatched(index, id, watched) },
                            onClickFavorite = { id, favorite -> collectionViewModel.setFavorite(index, id, favorite) },
                            onClickAddPlaylist = addToPlaylist::showFor,
                            onSendMediaInfo = collectionViewModel::sendReportFor,
                            onDeleteItem = { collectionViewModel.deleteItem(index, item) },
                            onClickAddToQueue = { viewModel.addToQueue(it, 0) },
                            onShowOverview = {},
                            onChooseVersion = { _, _ -> },
                            onChooseTracks = {},
                            onClearChosenStreams = {},
                            onClickRemoveFromNextUp = {},
                            onRemoveFromPlaylist = viewModel::removeFromPlaylist,
                        ),
                    showRemoveFromPlaylist = canEdit,
                )
            }
    }

    val model =
        LibraryModel(
            key = destination.itemId.toString(),
            state = state,
            actions = collectionViewModel,
            provider = collectionViewModel,
            itemId = destination.itemId.toString(),
            recursive = false,
            sortOptions = PlaylistSortOptions,
            filterOptions = DefaultFilterOptions,
            playEnabled = true,
            defaultViewOptions = PlaylistViewOptions,
            savedPosition = remember(viewModel) { viewModel.position },
            onPosition = { viewModel.position = it },
            // As in the app's page: OK opens the item, the remote's play key plays from it
            onClickItem = { index, item -> collectionViewModel.navigateTo(item.destination(index)) },
            playAll = { shuffle ->
                (collectionViewModel.state.value.item as? DataLoadingState.Success)?.data?.let { play(0, it, shuffle) }
            },
            playItem = { index, item -> play(index, item, false) },
            longClick = { index, item -> showMenu(index, item, true) },
            list = { list ->
                val music by viewModel.musicState.collectAsState()
                PlaylistRows(
                    preferences = preferences,
                    content = list,
                    viewOptions =
                        collectionViewModel.state
                            .collectAsState()
                            .value.viewOptions,
                    sortAndDirection = state.sortAndDirection,
                    letterPosition = { collectionViewModel.positionOfLetter(it) ?: -1 },
                    canMove = playlistState.canEdit,
                    playingId = music.currentItemId,
                    queuedIds = music.queuedIds,
                    ready = { collectionViewModel.state.value.items is DataLoadingState.Success },
                    onMove = viewModel::onMoveItem,
                    onMore = { index, item ->
                        if (collectionViewModel.state.value.items is DataLoadingState.Success) showMenu(index, item, false)
                    },
                )
            },
        )
    LibraryScaffold(
        preferences = preferences,
        title = (state.item as? DataLoadingState.Success)?.data?.name,
        model = model,
        modifier = modifier,
        menu = pageMenu,
    )
    contextMenu?.let {
        CompositionLocalProvider(LocalContextMenuAsPanel provides true) {
            menu(it) { contextMenu = null }
        }
    }
    confirmType?.let { (index, item, shuffle) ->
        askType(
            {
                confirmType = null
                play(index, item, shuffle, it)
            },
            { confirmType = null },
        )
    }
    playlists(addToPlaylist)
}

/** A move on its way: until the item is at [target] another one would move the wrong one */
private class PendingMove {
    var target = -1
    var item: Any? = null
    var since = 0L

    fun isWaiting(items: List<BaseItem?>): Boolean =
        target >= 0 && items.getOrNull(target)?.id != item && SystemClock.uptimeMillis() - since < MOVE_WAIT_MS
}

/**
 * The rows of a playlist. They are told apart by their place, so moving an item leaves the focus on
 * the place it moves to. Moving around composes no row: only the side parts read the position
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun PlaylistRows(
    preferences: UserPreferences,
    content: LibraryListContent,
    viewOptions: ViewOptions,
    sortAndDirection: SortAndDirection,
    letterPosition: suspend (Char) -> Int,
    canMove: Boolean,
    playingId: UUID?,
    queuedIds: Set<UUID>,
    ready: () -> Boolean,
    onMove: (Int, UUID, MoveDirection) -> Unit,
    onMore: (Int, BaseItem) -> Unit,
) {
    val items = content.items
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    // Where the focus goes when entering the list, only changed by a jump
    var target by remember { mutableIntStateOf(Snapshot.withoutReadObservation { content.position() }) }
    val requester = remember { FocusRequester() }
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = target)
    var inside by remember { mutableStateOf(false) }
    val pending = remember { PendingMove() }
    val dense = viewOptions.type == ViewOptionsType.DENSE_LIST

    fun jumpTo(index: Int) {
        if (index !in items.indices) return
        scope.launch {
            target = index
            listState.scrollToItem(index)
            requester.tryRequestFocus()
        }
    }

    val away by remember { derivedStateOf { content.position() > 0 } }
    BackHandler(inside && away) { jumpTo(0) }

    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp).padding(top = 12.dp),
    ) {
        if (viewOptions.showDetails) {
            ListDetails(items, content.position, Modifier.fillMaxWidth(.28f).fillMaxHeight())
        }
        LazyColumn(
            state = listState,
            verticalArrangement = Arrangement.spacedBy(viewOptions.spacing.dp.coerceAtLeast(4.dp)),
            modifier =
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .focusRequester(content.focusRequester)
                    .focusRestorer(requester)
                    .onFocusChanged { inside = it.hasFocus }
                    .testTag("playlist_rows"),
        ) {
            itemsIndexed(items, contentType = { _, _ -> "item" }) { index, item ->
                PlaylistRow(
                    item = item,
                    index = index,
                    number = if (sortAndDirection.sort == ItemSortBy.DEFAULT) index + 1 else null,
                    dense = dense,
                    playing = item != null && item.id == playingId,
                    queued = item != null && item.id in queuedIds,
                    canMove = canMove,
                    moveUpAllowed = index > 0,
                    moveDownAllowed = index < items.lastIndex,
                    onClick = { item?.let { content.onClick(index, it) } },
                    onLongClick = { item?.let { content.onLongClick(index, it) } },
                    onPlay = { item?.let { content.onPlay(index, it) } },
                    onMove = onMove@{ direction ->
                        if (item == null || !ready() || pending.isWaiting(items)) return@onMove
                        val up = direction == MoveDirection.UP
                        if (if (up) index == 0 else index == items.lastIndex) return@onMove
                        pending.target = index + if (up) -1 else 1
                        pending.item = item.id
                        pending.since = SystemClock.uptimeMillis()
                        onMove(index, item.id, direction)
                        focusManager.moveFocus(if (up) FocusDirection.Up else FocusDirection.Down)
                    },
                    onMore = { item?.let { onMore(index, it) } },
                    modifier =
                        (if (index == target) Modifier.focusRequester(requester) else Modifier)
                            .onFocusChanged { if (it.hasFocus) content.onPosition(1, index) },
                )
            }
        }
        if (sortAndDirection.sort == ItemSortBy.SORT_NAME && items.isNotEmpty()) {
            Letters(items, content.position, Modifier.align(Alignment.CenterVertically)) { letter ->
                scope.launchIO {
                    val index = letterPosition(letter)
                    withContext(WholphinDispatchers.Main) { jumpTo(index) }
                }
            }
        }
    }
}

/** The details at the side, the app's ones: the only part composed again when the focus moves */
@Composable
private fun ListDetails(
    items: List<BaseItem?>,
    position: () -> Int,
    modifier: Modifier,
) {
    CollectionFolderListDetails(item = items.getOrNull(position()), showLogo = true, modifier = modifier)
}

@Composable
private fun Letters(
    items: List<BaseItem?>,
    position: () -> Int,
    modifier: Modifier,
    onClick: (Char) -> Unit,
) {
    val letters = stringResource(R.string.jump_letters)
    val first =
        items
            .getOrNull(position())
            ?.sortName
            ?.firstOrNull()
            ?.uppercaseChar()
    val current =
        when (first) {
            null -> letters[0]
            in 'A'..'Z' -> first
            else -> letters[0]
        }
    AlphabetButtons(letters = letters, currentLetter = current, letterClicked = onClick, modifier = modifier)
}

/** One item on its whole line, with the keys to move it & its menu at the end */
@Composable
private fun PlaylistRow(
    item: BaseItem?,
    index: Int,
    number: Int?,
    dense: Boolean,
    playing: Boolean,
    queued: Boolean,
    canMove: Boolean,
    moveUpAllowed: Boolean,
    moveDownAllowed: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onPlay: () -> Unit,
    onMove: (MoveDirection) -> Unit,
    onMore: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val height = if (dense) 44.dp else 60.dp
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth().testTag("playlist_row_$index"),
    ) {
        Surface(
            onClick = onClick,
            onLongClick = onLongClick,
            shape = ClickableSurfaceDefaults.shape(PlayerTheme.RowShape),
            colors = rowColors(),
            scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
            modifier =
                Modifier
                    .weight(1f)
                    .height(height)
                    .onKeyEvent {
                        isPlayKeyUp(it).also { pressed -> if (pressed) onPlay() }
                    }.testTag("card_$index"),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
            ) {
                number?.let {
                    Text(
                        text = "$it",
                        fontSize = PlayerTheme.CaptionSize,
                        textAlign = TextAlign.End,
                        maxLines = 1,
                        modifier = Modifier.widthIn(min = 28.dp),
                    )
                }
                Thumbnail(item, height - 8.dp)
                Column(Modifier.weight(1f)) {
                    Text(
                        text = item?.title.orEmpty(),
                        fontSize = PlayerTheme.BodySize,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    item?.subtitle?.takeIf { !dense }?.let {
                        Text(
                            text = it,
                            fontSize = PlayerTheme.CaptionSize,
                            color = LocalContentColor.current.copy(alpha = .65f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (item?.type == BaseItemKind.AUDIO) MusicQueueMarker(isPlaying = playing, isQueued = queued)
                if (item?.favorite == true) FavoriteIndicator()
                Times(item, dense)
                if (item?.played == true) WatchedIcon(padding = 0.dp)
            }
        }
        if (canMove) {
            RowKey(R.string.fa_caret_up, R.string.personal_move_up, height, moveUpAllowed, "move_up_$index") {
                onMove(MoveDirection.UP)
            }
            RowKey(R.string.fa_caret_down, R.string.personal_move_down, height, moveDownAllowed, "move_down_$index") {
                onMove(MoveDirection.DOWN)
            }
        }
        RowKey(R.string.fa_ellipsis_vertical, R.string.more, height, true, "more_$index", onMore)
    }
}

@Composable
private fun rowColors() =
    ClickableSurfaceDefaults.colors(
        containerColor = Color.White.copy(alpha = .06f),
        contentColor = PlayerTheme.Content,
        focusedContainerColor = PlayerTheme.FocusContainer,
        focusedContentColor = PlayerTheme.FocusContent,
        pressedContainerColor = PlayerTheme.FocusContainer,
        pressedContentColor = PlayerTheme.FocusContent,
    )

/**
 * A key at the end of a row. It keeps the focus also when it can do nothing, such as moving up the
 * item which has just become the first
 */
@Composable
private fun RowKey(
    icon: Int,
    label: Int,
    height: Dp,
    enabled: Boolean,
    testTag: String,
    onClick: () -> Unit,
) {
    val description = stringResource(label)
    Surface(
        onClick = { if (enabled) onClick() },
        shape = ClickableSurfaceDefaults.shape(PlayerTheme.RowShape),
        colors = rowColors(),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
        modifier =
            Modifier
                .size(width = 40.dp, height = height)
                .semantics { contentDescription = description }
                .testTag(testTag),
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            Text(
                text = stringResource(icon),
                fontFamily = FontAwesome,
                color = LocalContentColor.current.copy(alpha = if (enabled) 1f else .3f),
            )
        }
    }
}

@Composable
private fun Thumbnail(
    item: BaseItem?,
    height: Dp,
) {
    val imageUrlService = LocalImageUrlService.current
    val pixels = with(LocalDensity.current) { height.roundToPx() }
    val url =
        remember(item, pixels) {
            item?.let { it.imageUrlOverride ?: imageUrlService.getItemImageUrl(it, ImageType.PRIMARY, fillHeight = pixels) }
        }
    Box(
        Modifier
            .size(width = height * 16 / 9, height = height)
            .background(Color.White.copy(alpha = .08f), PlayerTheme.RowShape),
    ) {
        AsyncImage(model = url, contentDescription = null, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
    }
}

/** How long it lasts and, but for songs & dense rows, when it would end */
@Composable
private fun Times(
    item: BaseItem?,
    dense: Boolean,
) {
    val ticks = item?.data?.runTimeTicks ?: return
    val song = item.type == BaseItemKind.AUDIO
    val duration = remember(ticks, song) { if (song) ticks.ticks.roundSeconds else ticks.ticks.roundMinutes }
    val resources = LocalResources.current
    Column(horizontalAlignment = Alignment.End) {
        Text(text = remember(resources, duration) { resources.formatDuration(duration) }, fontSize = PlayerTheme.CaptionSize, maxLines = 1)
        if (!song && !dense) {
            val now by LocalClock.current.now
            val context = LocalContext.current
            val end = formatTime(context, now.toLocalTime().plusSeconds(duration.inWholeSeconds))
            Text(
                text = stringResource(R.string.ends_at, end),
                fontSize = PlayerTheme.CaptionSize,
                color = LocalContentColor.current.copy(alpha = .65f),
                maxLines = 1,
            )
        }
    }
}
