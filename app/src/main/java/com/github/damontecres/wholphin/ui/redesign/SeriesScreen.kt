package com.github.damontecres.wholphin.ui.redesign

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.preferences.UserPreferences
import com.github.damontecres.wholphin.services.TrailerService
import com.github.damontecres.wholphin.ui.components.ConfirmDialog
import com.github.damontecres.wholphin.ui.components.ContextMenu
import com.github.damontecres.wholphin.ui.components.ContextMenuActions
import com.github.damontecres.wholphin.ui.components.ContextMenuDialog
import com.github.damontecres.wholphin.ui.components.DialogItem
import com.github.damontecres.wholphin.ui.components.ErrorMessage
import com.github.damontecres.wholphin.ui.components.LoadingPage
import com.github.damontecres.wholphin.ui.components.PersonContextActions
import com.github.damontecres.wholphin.ui.data.AddToPlaylistDialog
import com.github.damontecres.wholphin.ui.data.ItemDetailsDialog
import com.github.damontecres.wholphin.ui.data.ItemDetailsDialogInfo
import com.github.damontecres.wholphin.ui.data.rememberAddToPlaylistDialog
import com.github.damontecres.wholphin.ui.detail.series.SeasonEpisodeIds
import com.github.damontecres.wholphin.ui.formatSeasonNumber
import com.github.damontecres.wholphin.ui.nav.Destination
import com.github.damontecres.wholphin.ui.seasonEpisode
import com.github.damontecres.wholphin.util.DataLoadingState
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.PersonKind
import org.jellyfin.sdk.model.serializer.toUUID
import java.util.UUID

/*
 * The data & dialogs of the new series page. It takes the place of SeriesDetails.kt and
 * SeriesOverview.kt, which stay the pages used while "New interface" is off: check it when upstream
 * changes them
 */

@Composable
fun SeriesScreen(
    preferences: UserPreferences,
    seriesId: UUID,
    initial: SeasonEpisodeIds?,
    modifier: Modifier = Modifier,
    viewModel: SeriesPageViewModel =
        hiltViewModel<SeriesPageViewModel, SeriesPageViewModel.Factory>(
            creationCallback = { it.create(seriesId, initial) },
        ),
    // Replaced by the tests, its view model needs the whole app
    playlists: @Composable (AddToPlaylistDialog) -> Unit = { it.Compose() },
    collectionRows: CollectionRows = hiltViewModel<CollectionRowsViewModel>(),
    // Replaced by the tests too: the app's dialog never settles under Robolectric
    confirm: @Composable (title: String, body: String, onCancel: () -> Unit, onConfirm: () -> Unit) -> Unit =
        { title, body, onCancel, onConfirm -> ConfirmDialog(title, body, onCancel, onConfirm) },
) {
    val context = LocalContext.current
    val state by viewModel.state.collectAsState()

    var overviewDialog by remember { mutableStateOf<ItemDetailsDialogInfo?>(null) }
    var contextMenu by remember { mutableStateOf<ContextMenu?>(null) }
    val cast = remember { CastState() }
    // Whose cast is open: an episode's, or null for the chosen season's
    var castEpisode by remember { mutableStateOf<BaseItem?>(null) }
    val castLabel = stringResource(R.string.personal_cast)
    var confirmWatched by remember { mutableStateOf(false) }
    val playlistDialog = rememberAddToPlaylistDialog()
    val userDto by viewModel.serverRepository.currentUserDtoFlow.collectAsState(null)
    // Where the focus was when leaving, to follow the next episode when coming back
    var onEpisode by rememberSaveable { mutableStateOf(false) }

    val contextActions =
        remember {
            ContextMenuActions(
                navigateTo = viewModel::navigateTo,
                onClickWatch = { itemId, watched ->
                    if (itemId == seriesId) {
                        // Confirm if marking whole series
                        confirmWatched = true
                    } else {
                        viewModel.setWatched(itemId, watched)
                    }
                },
                onClickFavorite = { itemId, favorite -> viewModel.setFavorite(itemId, favorite) },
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

    /** The menu of a title of the page or of a row, as the current pages show it */
    fun menu(
        item: BaseItem,
        fromLongClick: Boolean,
        canDelete: Boolean,
        showGoTo: Boolean,
        episode: Boolean = false,
        onPage: Boolean = false,
        extraItems: List<DialogItem> = emptyList(),
        firstItems: List<DialogItem> = emptyList(),
        ofSeries: Boolean = false,
    ) = ContextMenu.ForBaseItem(
        fromLongClick = fromLongClick,
        item = item,
        chosenStreams = state.chosenStreams?.takeIf { episode && it.first == item.id }?.second,
        showGoTo = showGoTo,
        showStreamChoices = episode,
        canDelete = canDelete,
        canRemoveContinueWatching = false,
        canRemoveNextUp = false,
        actions = contextActions,
        extraItems = extraItems,
        firstItems = firstItems,
        onPage = onPage,
        namesPlot = episode,
        // Already there. A title of a row may be an episode of another series
        showGoToSeries = !ofSeries,
    )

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
            val series by rememberUpdatedState(loading.data)
            val current by rememberUpdatedState(state)
            LifecycleResumeEffect(seriesId) {
                viewModel.resume(onEpisode)
                onPauseOrDispose { viewModel.release() }
            }
            val goToDiscover = stringResource(R.string.personal_go_to_discover)
            val plotAndInfo = stringResource(R.string.personal_plot_and_info)
            val actions =
                remember {
                    SeriesActions(
                        onPlayNext = {
                            onEpisode = false
                            viewModel.playNextUp()
                        },
                        onShuffle = {
                            onEpisode = false
                            viewModel.navigateTo(Destination.PlaybackList(itemId = series.id, shuffle = true))
                        },
                        onShowOverview = { overviewDialog = ItemDetailsDialogInfo(series) },
                        onWatched = { confirmWatched = true },
                        onFavorite = { viewModel.setFavorite(series.id, !series.favorite) },
                        onMore = {
                            viewModel.askSeasonPeople()
                            val discover =
                                current.discoverSeries?.let { found ->
                                    DialogItem(goToDiscover, R.string.fa_magnifying_glass_plus) {
                                        viewModel.navigateTo(Destination.DiscoveredItem(found))
                                    }
                                }
                            contextMenu =
                                menu(
                                    series,
                                    fromLongClick = false,
                                    canDelete = current.canDelete,
                                    showGoTo = false,
                                    onPage = true,
                                    firstItems =
                                        listOf(
                                            cast.liveEntry(castLabel) {
                                                castEpisode = null
                                                viewModel.askSeasonPeople()
                                            },
                                        ),
                                    extraItems =
                                        listOfNotNull(
                                            discover,
                                            DialogItem(plotAndInfo, Icons.Default.Info) {
                                                overviewDialog = ItemDetailsDialogInfo(series)
                                            },
                                        ),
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
                        onSeason = viewModel::selectSeason,
                        onSeasonRested = viewModel::onSeasonRested,
                        onSeasonMenu = {
                            contextMenu =
                                menu(
                                    it,
                                    fromLongClick = true,
                                    canDelete = viewModel.canDelete(it, preferences.appPreferences),
                                    showGoTo = false,
                                    ofSeries = true,
                                )
                        },
                        onEpisode = {
                            onEpisode = true
                            viewModel.play(it)
                        },
                        onEpisodeMenu = {
                            viewModel.askEpisodePeople(it.id)
                            // The information entry needs a file: the plot must be reachable anyway
                            val info =
                                if (it.data.mediaSources.isNullOrEmpty()) {
                                    DialogItem(plotAndInfo, Icons.Default.Info) {
                                        overviewDialog = ItemDetailsDialogInfo(it)
                                    }
                                } else {
                                    null
                                }
                            contextMenu =
                                menu(
                                    it,
                                    fromLongClick = true,
                                    canDelete = viewModel.canDelete(it, preferences.appPreferences),
                                    showGoTo = false,
                                    episode = true,
                                    extraItems = listOfNotNull(info),
                                    firstItems =
                                        listOf(
                                            cast.liveEntry(castLabel) {
                                                castEpisode = it
                                                viewModel.askEpisodePeople(it.id)
                                            },
                                        ),
                                    ofSeries = true,
                                )
                            cast.menu = contextMenu
                        },
                        onEpisodeRested = viewModel::onEpisodeRested,
                        onClickItem = {
                            onEpisode = false
                            viewModel.navigateTo(it.destination())
                        },
                        onLongClickItem = {
                            contextMenu = menu(it, fromLongClick = true, canDelete = false, showGoTo = true)
                        },
                        onClickExtra = {
                            onEpisode = false
                            viewModel.navigateTo(it.destination)
                        },
                        onClickDiscover = {
                            onEpisode = false
                            viewModel.navigateTo(it.destination)
                        },
                    )
                }
            SeriesContent(
                series = loading.data,
                state = state,
                showLogos = preferences.appPreferences.interfacePreferences.showLogos,
                actions = actions,
                modifier = modifier,
                collectionRows = collectionRows,
            )
            if (confirmWatched) {
                val played =
                    loading.data.data.userData
                        ?.played ?: false
                confirm(
                    loading.data.name.orEmpty(),
                    stringResource(
                        if (played) R.string.mark_entire_series_as_unplayed else R.string.mark_entire_series_as_played,
                    ),
                    { confirmWatched = false },
                    {
                        viewModel.setWatched(seriesId, !played)
                        confirmWatched = false
                    },
                )
            }
        }
    }
    if (cast.isOpen && contextMenu == null) {
        // Read here, not in the menu: they may arrive while the panel is open
        val episode = castEpisode
        val ofSeason = state.seasonCast()
        val people = if (episode != null) state.episodePeople.of(episode.id) else ofSeason.content
        CastPanel(
            state = cast,
            title = if (episode != null) episodeCastTitle(episode) else seasonCastTitle(ofSeason),
            content = rememberOrderedCast(people),
            onClick = {
                cast.isOpen = false
                onEpisode = false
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
            showFilePath = info.files.isNotEmpty() && userDto?.policy?.isAdministrator == true,
            onDismissRequest = { overviewDialog = null },
        )
    }
    playlists(playlistDialog)
}

@Composable
private fun seasonCastTitle(cast: SeasonCast): String {
    val season =
        cast.season ?: return stringResource(
            if (cast.content is CastContent.Loading) R.string.personal_cast else R.string.personal_cast_series,
        )
    val name = season.name ?: season.indexNumber?.let { formatSeasonNumber(it) } ?: return stringResource(R.string.personal_cast)
    return stringResource(R.string.personal_cast_of, name)
}

@Composable
private fun episodeCastTitle(episode: BaseItem): String =
    episode.data.seasonEpisode?.let { stringResource(R.string.personal_cast_of, it) } ?: stringResource(R.string.personal_cast)

@Composable
private fun rememberOrderedCast(content: CastContent): CastContent {
    val guest = stringResource(R.string.personal_role_guest)
    val director = stringResource(R.string.personal_role_director)
    val writer = stringResource(R.string.personal_role_writer)
    return remember(content, guest, director, writer) {
        if (content !is CastContent.Loaded) return@remember content
        CastContent.Loaded(
            orderedCast(content.people) {
                when (it.type) {
                    PersonKind.GUEST_STAR -> guest
                    PersonKind.DIRECTOR -> director
                    PersonKind.WRITER -> writer
                    else -> it.role
                }
            },
        )
    }
}
