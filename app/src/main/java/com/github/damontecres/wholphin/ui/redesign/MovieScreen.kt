package com.github.damontecres.wholphin.ui.redesign

/*
 * The data & dialogs of the new movie page. It mirrors MovieDetails() in MovieDetails.kt, which stays
 * the page used while "New interface" is off: check it when upstream changes that function
 */

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.preferences.UserPreferences
import com.github.damontecres.wholphin.services.TrailerService
import com.github.damontecres.wholphin.ui.components.ContextMenu
import com.github.damontecres.wholphin.ui.components.ContextMenuActions
import com.github.damontecres.wholphin.ui.components.ContextMenuDialog
import com.github.damontecres.wholphin.ui.components.ErrorMessage
import com.github.damontecres.wholphin.ui.components.LoadingPage
import com.github.damontecres.wholphin.ui.components.PersonContextActions
import com.github.damontecres.wholphin.ui.data.AddToPlaylistDialog
import com.github.damontecres.wholphin.ui.data.ItemDetailsDialog
import com.github.damontecres.wholphin.ui.data.ItemDetailsDialogInfo
import com.github.damontecres.wholphin.ui.data.rememberAddToPlaylistDialog
import com.github.damontecres.wholphin.ui.detail.movie.MovieState
import com.github.damontecres.wholphin.ui.detail.movie.MovieViewModel
import com.github.damontecres.wholphin.ui.nav.Destination
import com.github.damontecres.wholphin.util.DataLoadingState
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.serializer.toUUID

@Composable
fun MovieScreen(
    preferences: UserPreferences,
    destination: Destination.MediaItem,
    modifier: Modifier = Modifier,
    viewModel: MovieViewModel =
        hiltViewModel<MovieViewModel, MovieViewModel.Factory>(
            creationCallback = { it.create(destination.itemId) },
        ),
    // Replaced by the tests, its view model needs the whole app
    playlists: @Composable (AddToPlaylistDialog) -> Unit = { it.Compose() },
    collectionRows: CollectionRows = hiltViewModel<CollectionRowsViewModel>(),
) {
    val context = LocalContext.current
    LifecycleResumeEffect(Unit) {
        viewModel.init()
        onPauseOrDispose { }
    }
    val state by viewModel.state.collectAsState()

    var overviewDialog by remember { mutableStateOf<ItemDetailsDialogInfo?>(null) }
    var contextMenu by remember { mutableStateOf<ContextMenu?>(null) }
    val cast = remember { CastState() }
    val castLabel = stringResource(R.string.personal_cast)
    val playlistDialog = rememberAddToPlaylistDialog()
    val userDto by viewModel.serverRepository.currentUserDtoFlow.collectAsState(null)

    val contextActions =
        remember {
            ContextMenuActions(
                navigateTo = viewModel::navigateTo,
                onClickWatch = viewModel::setWatched,
                onClickFavorite = viewModel::setFavorite,
                onClickAddPlaylist = { playlistDialog.showFor(it) },
                onSendMediaInfo = viewModel.serverReportService::sendMediaReportFor,
                onDeleteItem = viewModel::deleteItem,
                onChooseVersion = { item, source -> viewModel.savePlayVersion(item, source.id!!.toUUID()) },
                onChooseTracks = {
                    viewModel.saveTrackSelection(it.item, it.itemPlayback, it.trackIndex, it.streamType)
                },
                onShowOverview = { overviewDialog = ItemDetailsDialogInfo(it) },
                onClearChosenStreams = { viewModel.clearChosenStreams(it) },
            )
        }

    when (val loading = state.loading) {
        is DataLoadingState.Error -> {
            ErrorMessage(loading, modifier)
        }

        DataLoadingState.Loading,
        DataLoadingState.Pending,
        -> {
            LoadingPage(modifier)
        }

        is DataLoadingState.Success -> {
            val movie by rememberUpdatedState(loading.data)
            val chosenStreams by rememberUpdatedState(state.chosenStreams)
            val canDelete by rememberUpdatedState(state.canDelete)
            val people by rememberUpdatedState(state.people)
            LifecycleResumeEffect(destination.itemId) {
                viewModel.maybePlayThemeSong(destination.itemId)
                onPauseOrDispose { viewModel.release() }
            }
            val actions =
                remember {
                    MovieActions(
                        onPlay = {
                            viewModel.navigateTo(Destination.Playback(movie.id, it.inWholeMilliseconds))
                        },
                        onResume = {
                            viewModel.navigateTo(Destination.Playback(movie.id, it.inWholeMilliseconds, resume = true))
                        },
                        onShowOverview = { overviewDialog = ItemDetailsDialogInfo(movie) },
                        onWatched = { viewModel.setWatched(movie.id, !movie.played) },
                        onFavorite = { viewModel.setFavorite(movie.id, !movie.favorite) },
                        onMore = {
                            contextMenu =
                                ContextMenu.ForBaseItem(
                                    fromLongClick = false,
                                    item = movie,
                                    chosenStreams = chosenStreams,
                                    showGoTo = false,
                                    showStreamChoices = true,
                                    onPage = true,
                                    canDelete = canDelete,
                                    canRemoveContinueWatching = false,
                                    canRemoveNextUp = false,
                                    actions = contextActions,
                                    firstItems = cast.entry(castLabel, people),
                                )
                            cast.menu = contextMenu
                        },
                        onTrailer = {
                            TrailerService.onClick(
                                context,
                                it,
                                viewModel::navigateTo,
                                preferences.appPreferences.interfacePreferences.trailerApp,
                            )
                        },
                        onChooseVersion = { contextActions.onChooseVersion(movie, it) },
                        onClickItem = { viewModel.navigateTo(it.destination()) },
                        onLongClickItem = {
                            contextMenu =
                                ContextMenu.ForBaseItem(
                                    fromLongClick = true,
                                    item = it,
                                    chosenStreams = null,
                                    showGoTo = true,
                                    showStreamChoices = false,
                                    canDelete = false,
                                    canRemoveContinueWatching = false,
                                    canRemoveNextUp = false,
                                    actions = contextActions,
                                )
                        },
                        onClickExtra = { viewModel.navigateTo(it.destination) },
                        onClickDiscover = { viewModel.navigateTo(it.destination) },
                    )
                }
            MovieContent(
                movie = movie,
                state = remember(state) { state.shown() },
                showLogos = preferences.appPreferences.interfacePreferences.showLogos,
                actions = actions,
                modifier = modifier,
                collectionRows = collectionRows,
            )
        }
    }
    if (cast.isOpen && contextMenu == null) {
        CastPanel(
            state = cast,
            onClick = {
                cast.isOpen = false
                viewModel.navigateTo(Destination.MediaItem(it.id, BaseItemKind.PERSON))
            },
            onLongClick = {
                contextMenu =
                    ContextMenu.ForPerson(
                        fromLongClick = true,
                        person = it,
                        actions =
                            PersonContextActions(
                                navigateTo = viewModel::navigateTo,
                                onClickFavorite = { id, favorite ->
                                    cast.setFavorite(id, favorite)
                                    viewModel.setFavorite(id, favorite)
                                },
                            ),
                    )
            },
            onBack = {
                cast.isOpen = false
                contextMenu = cast.menu
            },
        )
    }
    contextMenu?.let {
        CompositionLocalProvider(LocalContextMenuAsPanel provides true) {
            ContextMenuDialog(
                onDismissRequest = { contextMenu = null },
                getMediaSource = viewModel.streamChoiceService::chooseSource,
                contextMenu = it,
                preferredSubtitleLanguage = userDto?.configuration?.subtitleLanguagePreference,
            )
        }
    }
    overviewDialog?.let { info ->
        ItemDetailsDialog(
            info = info,
            showFilePath = userDto?.policy?.isAdministrator == true,
            onDismissRequest = { overviewDialog = null },
        )
    }
    playlists(playlistDialog)
}

/**
 * An episode without a series is shown here too. No loose episodes beside it, and what Discover finds
 * by an episode's number is another series
 */
private fun MovieState.shown(): MovieState =
    if (movie?.type == BaseItemKind.EPISODE) {
        copy(similar = similar.filter { it.type != BaseItemKind.EPISODE }, discovered = emptyList())
    } else {
        this
    }
