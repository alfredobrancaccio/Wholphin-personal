package com.github.damontecres.wholphin.ui.redesign.home

/*
 * Home of the new interface. The rows, their settings & what the keys do are HomePage's ones
 */

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.data.model.HomeRowConfig
import com.github.damontecres.wholphin.preferences.UserPreferences
import com.github.damontecres.wholphin.ui.components.ContextMenu
import com.github.damontecres.wholphin.ui.components.ContextMenuActions
import com.github.damontecres.wholphin.ui.components.ContextMenuDialog
import com.github.damontecres.wholphin.ui.components.ErrorMessage
import com.github.damontecres.wholphin.ui.components.LoadingPage
import com.github.damontecres.wholphin.ui.data.ItemDetailsDialog
import com.github.damontecres.wholphin.ui.data.ItemDetailsDialogInfo
import com.github.damontecres.wholphin.ui.data.RowColumn
import com.github.damontecres.wholphin.ui.data.rememberAddToPlaylistDialog
import com.github.damontecres.wholphin.ui.main.HomePage
import com.github.damontecres.wholphin.ui.main.HomeViewModel
import com.github.damontecres.wholphin.ui.main.isContinueWatchingNextUp
import com.github.damontecres.wholphin.ui.nav.Destination
import com.github.damontecres.wholphin.ui.redesign.LocalContextMenuAsPanel
import com.github.damontecres.wholphin.ui.redesign.PageVeil
import com.github.damontecres.wholphin.ui.redesign.SectionName
import com.github.damontecres.wholphin.ui.redesign.menu.AnimationLibrariesViewModel
import com.github.damontecres.wholphin.ui.redesign.pageVeil
import com.github.damontecres.wholphin.ui.rememberPosition
import com.github.damontecres.wholphin.util.HomeRowLoadingState
import com.github.damontecres.wholphin.util.LoadingState
import java.util.UUID

/** The Home */
@Composable
fun HomeRoute(
    preferences: UserPreferences,
    modifier: Modifier = Modifier,
) {
    HomeScreen(preferences, modifier)
}

@Composable
fun HomeScreen(
    preferences: UserPreferences,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    LifecycleStartEffect(Unit) {
        viewModel.init()
        onStopOrDispose { }
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    // Wholphin-Personal: the icons of the main menu are worked out once the Home is there
    val animationLibraries = hiltViewModel<AnimationLibrariesViewModel>().animation
    if (state.loadingState == LoadingState.Success) {
        LaunchedEffect(Unit) { animationLibraries.homeReady() }
    }
    val homeRows = state.homeRows
    val featuredOn = !preferences.appPreferences.interfacePreferences.homeFeaturedHidden
    // Without "Recently added" rows they are asked for, & the page waits: nothing jumps after
    val featuredModel: FeaturedViewModel? = if (featuredOn) hiltViewModel() else null
    val saved = featuredModel?.filters?.collectAsStateWithLifecycle()?.value
    // How it looks does not ask for other titles
    val filters = saved?.chosen
    val showReason = saved?.showReason == true
    // The time the titles change at is looked at when the Home comes on screen
    val entry = remember { featuredModel?.enter() ?: 0 }
    var drawn = 0
    // The user's filters ask for them after the rows, which leave them their place
    val filtered = filters?.asksServer == true
    val loaded = state.loadingState == LoadingState.Success
    val asked = featuredOn && !filtered && loaded && needsFeaturedRequest(homeRows)
    // Only the "Dynamic" order says why a title is there
    var reasons: Map<UUID, DrawnTitle> = emptyMap()
    val featured: List<BaseItem>? =
        when {
            !featuredOn -> {
                emptyList()
            }

            // Read while the rows load
            filters == null -> {
                null
            }

            filtered -> {
                val model = featuredModel!!
                val ready = loaded && state.refreshState == LoadingState.Success
                val visit = model.visit.collectAsStateWithLifecycle().value
                val refresh = saved.refresh
                LaunchedEffect(filters, ready, homeRows, visit) {
                    if (ready && visit != null) model.loadFiltered(filters, homeRows, visit, entry, refresh)
                }
                val titles by model.filtered.collectAsStateWithLifecycle()
                val now = titles?.takeIf { it.filters == filters }
                reasons = now?.reasons.orEmpty()
                drawn = now?.changedAt?.hashCode() ?: 0
                now?.items
            }

            asked -> {
                val model = featuredModel!!
                LaunchedEffect(filters.count) { model.load(filters.count) }
                model.items.collectAsStateWithLifecycle().value
            }

            else -> {
                remember(homeRows, filters.count) { featuredFromRows(homeRows, filters.count) }
            }
        }

    when (val loading = state.loadingState) {
        is LoadingState.Error -> {
            ErrorMessage(loading, modifier)
        }

        LoadingState.Loading,
        LoadingState.Pending,
        -> {
            LoadingPage(modifier)
        }

        LoadingState.Success -> {
            if (featured == null && !filtered) {
                LoadingPage(modifier)
                return
            }
            var contextMenu by remember { mutableStateOf<ContextMenu?>(null) }
            val playlistDialog = rememberAddToPlaylistDialog()
            var overviewDialog by remember { mutableStateOf<ItemDetailsDialogInfo?>(null) }
            var position by rememberPosition()

            val currentRows by rememberUpdatedState(homeRows)
            val currentHomePrefs by rememberUpdatedState(preferences.appPreferences.homePagePreferences)
            val onFocusPosition = remember { { it: RowColumn -> position = it } }
            val onClickItem =
                remember {
                    { clicked: RowColumn, item: BaseItem ->
                        position = clicked
                        viewModel.navigationManager.navigateTo(
                            homeClick(item, currentRows.getOrNull(clicked.row), currentHomePrefs.clickToPlay),
                        )
                    }
                }
            val onLongClickItem =
                remember {
                    { clicked: RowColumn, item: BaseItem ->
                        position = clicked
                        val removals = homeRemovals(currentRows.getOrNull(clicked.row))
                        contextMenu =
                            ContextMenu.ForBaseItem(
                                fromLongClick = true,
                                item = item,
                                chosenStreams = null,
                                showGoTo = true,
                                showStreamChoices = false,
                                canDelete = viewModel.canDelete(item, preferences.appPreferences),
                                canRemoveContinueWatching = removals.first,
                                canRemoveNextUp = removals.second,
                                actions =
                                    ContextMenuActions(
                                        navigateTo = viewModel.navigationManager::navigateTo,
                                        onClickWatch = viewModel::setWatched,
                                        onClickFavorite = viewModel::setFavorite,
                                        onClickAddPlaylist = playlistDialog::showFor,
                                        onSendMediaInfo = viewModel.serverReportService::sendMediaReportFor,
                                        onDeleteItem = { viewModel.deleteItem(position, it) },
                                        // As on Home today: not offered
                                        onChooseVersion = { _, _ -> },
                                        onChooseTracks = {},
                                        onShowOverview = { overviewDialog = ItemDetailsDialogInfo(it) },
                                        onClearChosenStreams = {},
                                        onClickRemoveFromNextUp = viewModel::removeFromNextUp,
                                        onClickPlayMusic = viewModel::playMusic,
                                    ),
                            )
                    }
                }
            val onClickPlay =
                remember {
                    { _: RowColumn, item: BaseItem ->
                        viewModel.navigationManager.navigateTo(Destination.Playback(item))
                    }
                }
            val onClickViewMore =
                remember {
                    { _: RowColumn, row: HomeRowLoadingState.Success ->
                        viewModel.navigationManager.navigateTo(
                            // A collection's row opens the collection, not the grid
                            row.collection?.destination()
                                ?: Destination.MoreHomeRow(row.title, row.rowType!!, row.items.size),
                        )
                    }
                }

            val title = stringResource(R.string.home)
            StoryRows(
                homeRows = homeRows,
                position = position,
                onFocusPosition = onFocusPosition,
                onClickItem = onClickItem,
                onLongClickItem = onLongClickItem,
                onClickPlay = onClickPlay,
                showClock = preferences.appPreferences.interfacePreferences.showClock,
                onUpdateBackdrop = viewModel::updateBackdrop,
                showLogo = preferences.appPreferences.interfacePreferences.showLogos,
                showViewMore = true,
                onClickViewMore = onClickViewMore,
                loadingState = state.refreshState,
                onRetry = viewModel::init,
                header = { SectionName(title, it) },
                featured = featured.orEmpty(),
                featuredWaiting = featured == null,
                featuredActions =
                    FeaturedActions(
                        open = {
                            viewModel.navigationManager.navigateTo(it.destination())
                        },
                        play = {
                            featuredModel?.play(it, viewModel.navigationManager::navigateTo)
                        },
                        // With its place in its row, so that what the menu does changes that row
                        menu = { onLongClickItem(placeOf(currentRows, it), it) },
                    ),
                featuredSeconds = saved?.seconds ?: FEATURED_SECONDS,
                featuredDraw = drawn,
                featuredLabel = { item -> reasons[item.id]?.takeIf { showReason }?.let { featuredLabel(it) } },
                modifier = modifier.pageVeil(PageVeil.Home),
            )
            overviewDialog?.let { info ->
                ItemDetailsDialog(info = info, showFilePath = false, onDismissRequest = { overviewDialog = null })
            }
            contextMenu?.let {
                CompositionLocalProvider(LocalContextMenuAsPanel provides true) {
                    ContextMenuDialog(
                        onDismissRequest = { contextMenu = null },
                        getMediaSource = null,
                        contextMenu = it,
                        preferredSubtitleLanguage = null,
                    )
                }
            }
            playlistDialog.Compose()
        }
    }
}

/** What OK does: it opens, unless the user wants Continue watching & Next up to play at once */
internal fun homeClick(
    item: BaseItem,
    row: HomeRowLoadingState?,
    clickToPlay: Boolean,
): Destination = if (clickToPlay && row.isContinueWatchingNextUp) Destination.Playback(item) else item.destination()

/** Whether the row's menu offers to remove from Continue watching & from Next up */
internal fun homeRemovals(row: HomeRowLoadingState?): Pair<Boolean, Boolean> {
    val type = (row as? HomeRowLoadingState.Success)?.rowType
    val combined = type is HomeRowConfig.ContinueWatchingCombined
    return (type is HomeRowConfig.ContinueWatching || combined) to (type is HomeRowConfig.NextUp || combined)
}

private fun placeOf(
    rows: List<HomeRowLoadingState>,
    item: BaseItem,
): RowColumn {
    rows.forEachIndexed { row, state ->
        val at = (state as? HomeRowLoadingState.Success)?.items?.indexOfFirst { it?.id == item.id } ?: -1
        if (at >= 0) return RowColumn(row, at)
    }
    return RowColumn(-1, -1)
}

/** The few words which say why a title is featured. A surprise says nothing */
@Composable
private fun featuredLabel(title: DrawnTitle): FeaturedReason? {
    val text =
        when (title.kind) {
            DynamicKind.NEW -> {
                stringResource(R.string.personal_featured_label_new)
            }

            DynamicKind.FOLLOWED -> {
                stringResource(
                    if (title.newSeason) {
                        R.string.personal_featured_label_season
                    } else {
                        R.string.personal_featured_label_episodes
                    },
                )
            }

            DynamicKind.FOR_YOU -> {
                title.about?.let { stringResource(R.string.personal_featured_label_for_you, it) }
            }

            DynamicKind.REDISCOVER -> {
                stringResource(R.string.personal_featured_label_rediscover)
            }

            DynamicKind.SURPRISE, null -> {
                null
            }
        }
    val short = if (title.kind == DynamicKind.FOR_YOU) stringResource(R.string.personal_featured_label_picked) else null
    return text?.let { FeaturedReason(it, short) }
}
