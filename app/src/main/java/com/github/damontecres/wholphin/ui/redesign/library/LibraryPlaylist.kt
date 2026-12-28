package com.github.damontecres.wholphin.ui.redesign.library

/*
 * Wholphin-Personal redesign: a video playlist. The library's keys & panels above full width rows.
 * Data, actions and menus are the ones of PlaylistDetails, on the same view models. Music playlists
 * keep the app's screen
 */

import android.os.SystemClock
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.data.filter.DefaultFilterOptions
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.data.model.CollectionFolderFilter
import com.github.damontecres.wholphin.preferences.UserPreferences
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
import com.github.damontecres.wholphin.ui.detail.ConfirmMediaTypeDialog
import com.github.damontecres.wholphin.ui.detail.PlaylistDetails
import com.github.damontecres.wholphin.ui.detail.PlaylistViewModel
import com.github.damontecres.wholphin.ui.main.settings.MoveDirection
import com.github.damontecres.wholphin.ui.nav.Destination
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import com.github.damontecres.wholphin.ui.redesign.LocalContextMenuAsPanel
import com.github.damontecres.wholphin.util.ApiRequestPager
import com.github.damontecres.wholphin.util.DataLoadingState
import com.github.damontecres.wholphin.util.WholphinDispatchers
import kotlinx.coroutines.withContext
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.ItemSortBy
import org.jellyfin.sdk.model.api.MediaType
import org.jellyfin.sdk.model.api.SortOrder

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
    // The menu leaves no room around a playlist: a music one takes the old pages'
    if (music == true) {
        val oldModifier = modifier.padding(start = PlayerTheme.ScreenPadding, end = 16.dp)
        PlaylistDetails(preferences, destination, oldModifier, collectionViewModel, viewModel)
    } else if (music == false || failed) {
        VideoPlaylistPage(preferences, destination, collectionViewModel, viewModel, modifier)
    } else {
        LoadingPage(modifier, focusEnabled = false)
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
                            onClickPlayMusic = viewModel::play,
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

    fun ready() = collectionViewModel.state.value.items is DataLoadingState.Success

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
                val pending = remember { PendingMove() }
                val items by rememberUpdatedState(list.items)

                /** @return where the item goes, 0 if it does not */
                fun move(
                    index: Int,
                    item: BaseItem,
                    direction: MoveDirection,
                ): Int {
                    if (!ready() || pending.isWaiting(items)) return 0
                    val way = if (direction == MoveDirection.UP) -1 else 1
                    if (index + way !in items.indices) return 0
                    pending.target = index + way
                    pending.item = item.id
                    pending.since = SystemClock.uptimeMillis()
                    viewModel.onMoveItem(index, item.id, direction)
                    return way
                }
                val commands =
                    remember(playlistState.canEdit) {
                        listOfNotNull(
                            RowCommand(
                                name = "move_up",
                                icon = R.drawable.personal_ic_move_up,
                                label = R.string.personal_move_up,
                                enabled = { it > 0 },
                                onClick = { index, item -> move(index, item, MoveDirection.UP) },
                            ).takeIf { playlistState.canEdit },
                            RowCommand(
                                name = "move_down",
                                icon = R.drawable.personal_ic_move_down,
                                label = R.string.personal_move_down,
                                enabled = { it < items.lastIndex },
                                onClick = { index, item -> move(index, item, MoveDirection.DOWN) },
                            ).takeIf { playlistState.canEdit },
                            RowCommand(
                                name = "more",
                                icon = R.drawable.personal_ic_more,
                                label = R.string.more,
                                onClick = { index, item ->
                                    if (ready()) showMenu(index, item, false)
                                    0
                                },
                            ),
                        )
                    }
                TitleRows(
                    content = list,
                    viewOptions = state.viewOptions,
                    sortAndDirection = state.sortAndDirection,
                    letterPosition = { collectionViewModel.positionOfLetter(it) ?: -1 },
                    numbered = state.sortAndDirection.sort == ItemSortBy.DEFAULT,
                    commands = commands,
                    playingId = music.currentItemId,
                    queuedIds = music.queuedIds,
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
