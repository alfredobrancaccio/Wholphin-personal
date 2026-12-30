package com.github.damontecres.wholphin.ui.redesign.music

/*
 * Wholphin-Personal redesign: the data & windows of the artist, album & song pages. View models &
 * actions are those of ArtistDetailsPage, AlbumDetailsPage & SongDetailsPage: check them when
 * upstream changes those
 */

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.preferences.UserPreferences
import com.github.damontecres.wholphin.ui.components.ContextMenu
import com.github.damontecres.wholphin.ui.components.ContextMenuActions
import com.github.damontecres.wholphin.ui.components.ContextMenuDialog
import com.github.damontecres.wholphin.ui.components.ErrorMessage
import com.github.damontecres.wholphin.ui.components.LoadingPage
import com.github.damontecres.wholphin.ui.components.MusicContextActions
import com.github.damontecres.wholphin.ui.data.ItemDetailsDialog
import com.github.damontecres.wholphin.ui.data.ItemDetailsDialogInfo
import com.github.damontecres.wholphin.ui.data.rememberAddToPlaylistDialog
import com.github.damontecres.wholphin.ui.detail.music.AlbumViewModel
import com.github.damontecres.wholphin.ui.detail.music.ArtistViewModel
import com.github.damontecres.wholphin.ui.detail.music.MusicViewModel
import com.github.damontecres.wholphin.ui.detail.music.SongViewModel
import com.github.damontecres.wholphin.ui.redesign.LocalContextMenuAsPanel
import com.github.damontecres.wholphin.ui.redesign.TakesFocus
import com.github.damontecres.wholphin.util.LoadingState
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.extensions.ticks
import java.util.Locale
import java.util.UUID

/** The menus & the windows over a music page */
private class Windows {
    var music by mutableStateOf<ContextMenu.ForMusic?>(null)

    /** The title whose story "More" offers, only for the page's own menu */
    var plotOf by mutableStateOf<BaseItem?>(null)
    var other by mutableStateOf<ContextMenu?>(null)
    var overview by mutableStateOf<ItemDetailsDialogInfo?>(null)
}

@Composable
private fun WindowsHost(windows: Windows) {
    windows.music?.let { menu ->
        val story = windows.plotOf?.takeIf { !it.data.overview.isNullOrBlank() }
        MusicMenu(
            menu = menu,
            onDismiss = { windows.music = null },
            onPlot = story?.let { { windows.overview = ItemDetailsDialogInfo(it) } },
        )
    }
    windows.other?.let {
        CompositionLocalProvider(LocalContextMenuAsPanel provides true) {
            ContextMenuDialog(
                onDismissRequest = { windows.other = null },
                getMediaSource = null,
                contextMenu = it,
                preferredSubtitleLanguage = null,
            )
        }
    }
    windows.overview?.let {
        ItemDetailsDialog(info = it, showFilePath = false, onDismissRequest = { windows.overview = null })
    }
}

/** The menu of an item of a music page, as the app's pages build it */
private fun Windows.open(
    viewModel: MusicViewModel,
    preferences: UserPreferences,
    item: BaseItem,
    index: Int,
    fromLongClick: Boolean,
    actions: MusicContextActions,
    showGoTo: Boolean = false,
    ofPage: Boolean = false,
) {
    plotOf = item.takeIf { ofPage }
    music =
        ContextMenu.ForMusic(
            fromLongClick = fromLongClick,
            item = item,
            index = index,
            canDelete = viewModel.canDelete(item, preferences.appPreferences),
            canRemoveFromQueue = false,
            actions = actions,
            showGoTo = showGoTo,
        )
}

private fun Windows.openOther(
    viewModel: MusicViewModel,
    preferences: UserPreferences,
    item: BaseItem,
    actions: ContextMenuActions,
) {
    other =
        ContextMenu.ForBaseItem(
            fromLongClick = true,
            item = item,
            chosenStreams = null,
            showGoTo = true,
            showStreamChoices = false,
            canDelete = viewModel.canDelete(item, preferences.appPreferences),
            canRemoveContinueWatching = false,
            canRemoveNextUp = false,
            actions = actions,
        )
}

private fun rating(item: BaseItem): String? = item.data.communityRating?.let { String.format(Locale.getDefault(), "★ %.1f", it) }

@Composable
private fun Failed(
    error: LoadingState.Error,
    modifier: Modifier,
) = TakesFocus { ErrorMessage(error, modifier.then(it)) }

@Composable
fun ArtistPage(
    preferences: UserPreferences,
    itemId: UUID,
    modifier: Modifier = Modifier,
    viewModel: ArtistViewModel =
        hiltViewModel<ArtistViewModel, ArtistViewModel.Factory>(creationCallback = { it.create(itemId) }),
) {
    val state by viewModel.state.collectAsState()
    val music by viewModel.currentMusic.collectAsState()
    val playlists = rememberAddToPlaylistDialog()
    val windows = remember { Windows() }
    val musicActions =
        remember {
            MusicContextActions(
                navigateTo = { viewModel.navigationManager.navigateTo(it) },
                onClickPlay = { _, item -> viewModel.play(item) },
                onClickPlayNext = { _, item -> viewModel.playNext(item) },
                onClickAddToQueue = { viewModel.addToQueue(it, -1) },
                onClickFavorite = { id, favorite -> viewModel.setFavorite(id, favorite) },
                onClickAddPlaylist = playlists::showFor,
                onClickRemoveFromQueue = { _, _ -> },
                onDeleteItem = viewModel::deleteItem,
            )
        }
    val itemActions =
        remember {
            ContextMenuActions(
                navigateTo = viewModel.navigationManager::navigateTo,
                onShowOverview = {},
                onClickWatch = viewModel::setWatched,
                onClickFavorite = viewModel::setFavorite,
                onClickAddPlaylist = playlists::showFor,
                onSendMediaInfo = viewModel.serverReportService::sendMediaReportFor,
                onDeleteItem = viewModel::deleteItem,
                onChooseVersion = { _, _ -> },
                onChooseTracks = {},
                onClearChosenStreams = {},
            )
        }
    when (val loading = state.loading) {
        is LoadingState.Error -> {
            Failed(loading, modifier)
        }

        LoadingState.Loading,
        LoadingState.Pending,
        -> {
            LoadingPage(modifier)
        }

        LoadingState.Success -> {
            val artist = state.artist!!
            LaunchedEffect(Unit) { viewModel.refresh() }
            val open: (BaseItem) -> Unit = { viewModel.navigationManager.navigateTo(it.destination()) }
            val musicMenu: (Int, BaseItem) -> Unit = { index, item ->
                windows.open(viewModel, preferences, item, index, true, musicActions, showGoTo = true)
            }
            val itemMenu: (Int, BaseItem) -> Unit = { _, item -> windows.openOther(viewModel, preferences, item, itemActions) }
            val count = state.albums.size
            MusicTitleContent(
                title = artist.name.orEmpty(),
                meta =
                    listOfNotNull(
                        pluralStringResource(R.plurals.personal_music_albums, count, count).takeIf { count > 0 },
                        artist.data.genres
                            ?.joinToString(", ")
                            ?.takeIf { it.isNotEmpty() },
                        rating(artist),
                    ),
                overview = artist.data.overview,
                imageUrl = state.imageUrl,
                favorite = artist.favorite,
                commands =
                    MusicCommands(
                        onPlay = { viewModel.play(artist, shuffled = false) },
                        onShuffle = { viewModel.play(artist, shuffled = true) },
                        onInstantMix = { viewModel.startInstantMix(artist.id) },
                        onFavorite = { viewModel.setFavorite(artist.id, !artist.favorite) },
                        onMore = { windows.open(viewModel, preferences, artist, 0, false, musicActions, ofPage = true) },
                    ),
                playingId = music.currentItemId,
                queuedIds = music.queuedIds,
                songs =
                    state.topSongs.takeIf { it.isNotEmpty() }?.let { songs ->
                        SongList(
                            title = stringResource(R.string.popular_songs),
                            items = songs,
                            numbered = false,
                            showArtist = false,
                            onClick = { _, song -> viewModel.play(song) },
                            onLongClick = { index, song -> windows.open(viewModel, preferences, song, index, true, musicActions) },
                            onMore = { index, song -> windows.open(viewModel, preferences, song, index, false, musicActions) },
                        )
                    },
                rows =
                    listOf(
                        CardRow("albums", stringResource(R.string.albums), state.albums, open, musicMenu),
                        CardRow("appears_on", stringResource(R.string.appears_on), state.appearsOnAlbums, open, musicMenu),
                        CardRow("music_videos", stringResource(R.string.music_videos), state.musicVideos, open, itemMenu, CardShape.OWN),
                        CardRow("collections", stringResource(R.string.collections), state.collections, open, itemMenu, CardShape.POSTER),
                        CardRow("similar", stringResource(R.string.more_like_this), state.similar, open, musicMenu),
                    ),
                modifier = modifier,
            )
        }
    }
    WindowsHost(windows)
    playlists.Compose()
}

/** "Play" in a menu of the album page: another album, such as a similar one, plays itself */
internal fun playsItself(
    item: BaseItem,
    albumId: UUID,
): Boolean = item.type == BaseItemKind.MUSIC_ALBUM && item.id != albumId

@Composable
fun AlbumPage(
    preferences: UserPreferences,
    itemId: UUID,
    modifier: Modifier = Modifier,
    initialSongId: UUID? = null,
    viewModel: AlbumViewModel =
        hiltViewModel<AlbumViewModel, AlbumViewModel.Factory>(creationCallback = { it.create(itemId, initialSongId) }),
) {
    val state by viewModel.state.collectAsState()
    val music by viewModel.currentMusic.collectAsState()
    val playlists = rememberAddToPlaylistDialog()
    val windows = remember { Windows() }
    val musicActions =
        remember {
            MusicContextActions(
                navigateTo = { viewModel.navigationManager.navigateTo(it) },
                onClickPlay = { index, item ->
                    if (playsItself(item, itemId)) viewModel.play(item) else viewModel.play(false, index)
                },
                onClickPlayNext = { _, song -> viewModel.playNext(song) },
                onClickAddToQueue = { viewModel.addToQueue(it, -1) },
                onClickFavorite = { id, favorite -> viewModel.setFavorite(id, favorite) },
                onClickAddPlaylist = playlists::showFor,
                onClickRemoveFromQueue = { _, _ -> },
                onDeleteItem = viewModel::deleteItem,
            )
        }
    val itemActions =
        remember {
            ContextMenuActions(
                navigateTo = viewModel.navigationManager::navigateTo,
                onShowOverview = {},
                onClickWatch = viewModel::setWatched,
                onClickFavorite = viewModel::setFavorite,
                onClickAddPlaylist = playlists::showFor,
                onSendMediaInfo = viewModel.serverReportService::sendMediaReportFor,
                onDeleteItem = viewModel::deleteItem,
                onChooseVersion = { _, _ -> },
                onChooseTracks = {},
                onClearChosenStreams = {},
            )
        }
    when (val loading = state.loading) {
        is LoadingState.Error -> {
            Failed(loading, modifier)
        }

        LoadingState.Loading,
        LoadingState.Pending,
        -> {
            LoadingPage(modifier)
        }

        LoadingState.Success -> {
            val album = state.album!!
            LaunchedEffect(Unit) { viewModel.updateBackDrop() }
            val open: (BaseItem) -> Unit = { viewModel.navigationManager.navigateTo(it.destination()) }
            MusicTitleContent(
                title = album.name.orEmpty(),
                meta = albumMeta(album, state.songs.size),
                overview = album.data.overview,
                imageUrl = state.imageUrl,
                favorite = album.favorite,
                commands =
                    MusicCommands(
                        onPlay = { viewModel.play(false, 0) },
                        onShuffle = { viewModel.play(true, 0) },
                        onInstantMix = { viewModel.startInstantMix(album.id) },
                        onFavorite = { viewModel.setFavorite(album.id, !album.favorite) },
                        onMore = { windows.open(viewModel, preferences, album, 0, false, musicActions, ofPage = true) },
                    ),
                playingId = music.currentItemId,
                queuedIds = music.queuedIds,
                songs =
                    SongList(
                        title = stringResource(R.string.songs),
                        items = state.songs,
                        numbered = true,
                        showArtist = state.isVariousArtists,
                        onClick = { index, _ -> viewModel.play(false, index) },
                        onLongClick = { index, song -> windows.open(viewModel, preferences, song, index, true, musicActions) },
                        onMore = { index, song -> windows.open(viewModel, preferences, song, index, false, musicActions) },
                    ),
                rows =
                    listOf(
                        CardRow("music_videos", stringResource(R.string.music_videos), state.musicVideos, open, null, CardShape.OWN),
                        CardRow(
                            "collections",
                            stringResource(R.string.collections),
                            state.collections,
                            open,
                            { _, item -> windows.openOther(viewModel, preferences, item, itemActions) },
                            CardShape.POSTER,
                        ),
                        CardRow(
                            "similar",
                            stringResource(R.string.more_like_this),
                            state.similar,
                            open,
                            { index, item ->
                                windows.open(viewModel, preferences, item, index, true, musicActions, showGoTo = true)
                            },
                        ),
                    ),
                extras = state.extras,
                onExtra = { viewModel.navigationManager.navigateTo(it.destination) },
                startSong = state.initialSongIndex,
                modifier = modifier,
            )
        }
    }
    WindowsHost(windows)
    playlists.Compose()
}

/** Who, when, how many songs, how long */
@Composable
internal fun albumMeta(
    album: BaseItem,
    songs: Int,
): List<String> =
    listOfNotNull(
        album.data.artists
            ?.joinToString(", ")
            ?.takeIf { it.isNotEmpty() } ?: album.data.albumArtist,
        album.data.productionYear?.toString(),
        pluralStringResource(R.plurals.personal_music_songs, songs, songs).takeIf { songs > 0 },
        album.data.runTimeTicks?.let { trackTime(it.ticks) },
        album.data.genres
            ?.joinToString(", ")
            ?.takeIf { it.isNotEmpty() },
        rating(album),
    )

/** A song without an album */
@Composable
fun SongPage(
    preferences: UserPreferences,
    itemId: UUID,
    modifier: Modifier = Modifier,
    viewModel: SongViewModel =
        hiltViewModel<SongViewModel, SongViewModel.Factory>(creationCallback = { it.create(itemId) }),
) {
    val state by viewModel.state.collectAsState()
    val playlists = rememberAddToPlaylistDialog()
    val windows = remember { Windows() }
    val musicActions =
        remember {
            MusicContextActions(
                navigateTo = { viewModel.navigationManager.navigateTo(it) },
                onClickPlay = { _, song -> viewModel.play(song) },
                onClickPlayNext = { _, song -> viewModel.playNext(song) },
                onClickAddToQueue = { viewModel.addToQueue(it, -1) },
                onClickFavorite = { id, favorite -> viewModel.setFavorite(id, favorite) },
                onClickAddPlaylist = playlists::showFor,
                onClickRemoveFromQueue = { _, _ -> },
                onDeleteItem = viewModel::deleteItem,
            )
        }
    when (val loading = state.loading) {
        is LoadingState.Error -> {
            Failed(loading, modifier)
        }

        LoadingState.Loading,
        LoadingState.Pending,
        -> {
            LoadingPage(modifier)
        }

        LoadingState.Success -> {
            val song = state.song!!
            MusicTitleContent(
                title = song.name.orEmpty(),
                meta = albumMeta(song, 0),
                overview = song.data.overview,
                imageUrl = state.imageUrl,
                favorite = song.favorite,
                commands =
                    MusicCommands(
                        onPlay = { viewModel.play(song, shuffled = false) },
                        onShuffle = null,
                        onInstantMix = { viewModel.startInstantMix(song.id) },
                        onFavorite = { viewModel.setFavorite(song.id, !song.favorite) },
                        onMore = { windows.open(viewModel, preferences, song, 0, false, musicActions, ofPage = true) },
                    ),
                playingId = null,
                queuedIds = emptySet(),
                modifier = modifier,
            )
        }
    }
    WindowsHost(windows)
    playlists.Compose()
}
