package com.github.damontecres.wholphin.ui.redesign.recommended

/*
 * Wholphin-Personal redesign: the Recommended tab of a film or series library, looking like Home.
 * The rows, their ViewModel & what the keys do are RecommendedContent's ones
 */

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.data.model.HomeRowViewOptions
import com.github.damontecres.wholphin.preferences.UserPreferences
import com.github.damontecres.wholphin.ui.OneTimeLaunchedEffect
import com.github.damontecres.wholphin.ui.components.ContextMenu
import com.github.damontecres.wholphin.ui.components.ContextMenuActions
import com.github.damontecres.wholphin.ui.components.ContextMenuDialog
import com.github.damontecres.wholphin.ui.components.ErrorMessage
import com.github.damontecres.wholphin.ui.components.LoadingPage
import com.github.damontecres.wholphin.ui.components.RecommendedViewModel
import com.github.damontecres.wholphin.ui.components.movieRecommendedRows
import com.github.damontecres.wholphin.ui.components.tvRecommendedRows
import com.github.damontecres.wholphin.ui.data.AddToPlaylistDialog
import com.github.damontecres.wholphin.ui.data.ItemDetailsDialog
import com.github.damontecres.wholphin.ui.data.ItemDetailsDialogInfo
import com.github.damontecres.wholphin.ui.data.RowColumn
import com.github.damontecres.wholphin.ui.data.rememberAddToPlaylistDialog
import com.github.damontecres.wholphin.ui.nav.Destination
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import com.github.damontecres.wholphin.ui.redesign.LocalContextMenuAsPanel
import com.github.damontecres.wholphin.ui.redesign.LocalStartMargin
import com.github.damontecres.wholphin.ui.redesign.home.StoryRows
import com.github.damontecres.wholphin.ui.redesign.menu.pagePadding
import com.github.damontecres.wholphin.ui.redesign.ownBackdropTabs
import com.github.damontecres.wholphin.ui.rememberPosition
import com.github.damontecres.wholphin.ui.tryRequestFocus
import com.github.damontecres.wholphin.util.HomeRowLoadingState
import com.github.damontecres.wholphin.util.LoadingState
import org.jellyfin.sdk.model.api.BaseItemKind

/** Where Home's rows start on the screen when there are tabs over them, as on Discover */
private val RowsTop = 26.dp

/** The Recommended tab of a film library, or of a series one */
@Composable
fun RecommendedRows(
    preferences: UserPreferences,
    destination: Destination.MediaItem,
    series: Boolean,
    onFocusPosition: (RowColumn) -> Unit,
    modifier: Modifier = Modifier,
) {
    val parentId = destination.itemId
    // The app's ViewModel with the app's rows
    val viewModel =
        hiltViewModel<RecommendedViewModel, RecommendedViewModel.Factory>(
            creationCallback = {
                it.create(
                    parentId = parentId,
                    suggestionsType = if (series) BaseItemKind.SERIES else BaseItemKind.MOVIE,
                    recommendedRows =
                        if (series) {
                            tvRecommendedRows(parentId, preferences.appPreferences.homePagePreferences.enableRewatchingNextUp)
                        } else {
                            movieRecommendedRows(parentId)
                        },
                    viewOptions = HomeRowViewOptions(),
                )
            },
        )
    val start = pagePadding(destination).calculateStartPadding(LocalLayoutDirection.current)
    RecommendedScreen(preferences, viewModel, start, onFocusPosition, modifier)
}

/**
 * @param sidePadding what the menu's container leaves at each side of the page: the rows reach the
 * edges of the screen, as on Home
 * @param playlists the app's window, which needs the app around it: tests replace it
 */
@Composable
internal fun RecommendedScreen(
    preferences: UserPreferences,
    viewModel: RecommendedViewModel,
    sidePadding: Dp,
    onFocusPosition: (RowColumn) -> Unit,
    modifier: Modifier = Modifier,
    playlists: @Composable (AddToPlaylistDialog) -> Unit = { it.Compose() },
) {
    // The full screen backdrop, for as long as this tab is shown
    DisposableEffect(Unit) {
        ownBackdropTabs++
        onDispose { ownBackdropTabs-- }
    }
    OneTimeLaunchedEffect { viewModel.init() }
    val state by viewModel.state.collectAsState()

    when (val loading = state.loading) {
        is LoadingState.Error -> {
            ErrorMessage(loading, modifier)
        }

        LoadingState.Loading,
        LoadingState.Pending,
        -> {
            LoadingPage(modifier)
        }

        LoadingState.Success -> {
            var contextMenu by remember { mutableStateOf<ContextMenu?>(null) }
            var overviewDialog by remember { mutableStateOf<ItemDetailsDialogInfo?>(null) }
            val playlistDialog = rememberAddToPlaylistDialog()
            var position by rememberPosition()
            val focusManager = LocalFocusManager.current
            val tabs = remember(focusManager) { TabsPassage(focusManager) }
            val contextActions =
                remember {
                    ContextMenuActions(
                        navigateTo = viewModel.navigationManager::navigateTo,
                        onClickWatch = { itemId, watched -> viewModel.setWatched(position, itemId, watched) },
                        onClickFavorite = { itemId, favorite -> viewModel.setFavorite(position, itemId, favorite) },
                        onClickAddPlaylist = playlistDialog::showFor,
                        onSendMediaInfo = viewModel.serverReportService::sendMediaReportFor,
                        onDeleteItem = { viewModel.deleteItem(position, it) },
                        onShowOverview = { overviewDialog = ItemDetailsDialogInfo(it) },
                        // As on the app's page: not offered
                        onChooseVersion = { _, _ -> },
                        onChooseTracks = {},
                        onClearChosenStreams = {},
                    )
                }

            CompositionLocalProvider(LocalStartMargin provides PlayerTheme.ScreenPadding) {
                StoryRows(
                    homeRows = state.rows,
                    position = position,
                    onFocusPosition = { at ->
                        position = at
                        // Empty rows are not there to count
                        val emptyBefore =
                            state.rows.take(at.row).count { it is HomeRowLoadingState.Success && it.items.isEmpty() }
                        onFocusPosition(RowColumn(at.row - emptyBefore, at.column))
                    },
                    onClickItem = { at, item ->
                        position = at
                        viewModel.navigationManager.navigateTo(item.destination())
                    },
                    onLongClickItem = { at, item: BaseItem ->
                        position = at
                        contextMenu =
                            ContextMenu.ForBaseItem(
                                fromLongClick = true,
                                item = item,
                                chosenStreams = null,
                                showGoTo = true,
                                showStreamChoices = false,
                                canDelete = viewModel.canDelete(item, preferences.appPreferences),
                                canRemoveContinueWatching = false,
                                canRemoveNextUp = false,
                                actions = contextActions,
                            )
                    },
                    onClickPlay = { _, item -> viewModel.navigationManager.navigateTo(Destination.Playback(item)) },
                    showClock = preferences.appPreferences.interfacePreferences.showClock,
                    onUpdateBackdrop = viewModel::updateBackdrop,
                    showLogo = preferences.appPreferences.interfacePreferences.showLogos,
                    showViewMore = true,
                    onClickViewMore = viewModel::onClickViewMore,
                    header = tabs::Passage,
                    modifier =
                        modifier
                            .then(tabs.rows)
                            .wholeScreen(sidePadding),
                )
            }

            overviewDialog?.let { info ->
                ItemDetailsDialog(
                    info = info,
                    showFilePath =
                        viewModel.serverRepository.currentUserDto
                            ?.policy
                            ?.isAdministrator == true,
                    onDismissRequest = { overviewDialog = null },
                )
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
            playlists(playlistDialog)
        }
    }
}

/**
 * ↑ & ↓ between the tabs and the rows. The rows are laid out behind the tabs, so the system would
 * not look for them below, and only they know which card had the focus. [rows] is a stop under the
 * tabs; [Passage] stands where Home has the section's name, and ↓ from it goes to that card
 */
private class TabsPassage(
    private val focusManager: FocusManager,
) {
    private val area = FocusRequester()
    private val passage = FocusRequester()
    private var down = false
    private var up = false

    /** To be put before the rows are laid out wider: it has to stay under the tabs */
    val rows: Modifier =
        Modifier
            .focusRequester(area)
            .onFocusChanged {
                if (!it.isFocused) return@onFocusChanged
                if (up) {
                    up = false
                    focusManager.moveFocus(FocusDirection.Up)
                } else {
                    down = true
                    passage.tryRequestFocus()
                }
            }.focusable()

    /** @param modifier the one Home's rows give to their header */
    @Composable
    fun Passage(modifier: Modifier) {
        Box(
            modifier
                // Away from the start edge, so ← from a first card does not find it
                .offset(x = 120.dp)
                .size(1.dp)
                .focusRequester(passage)
                .onFocusChanged {
                    if (!it.isFocused) return@onFocusChanged
                    if (down) {
                        down = false
                        focusManager.moveFocus(FocusDirection.Down)
                    } else {
                        // ↑ from the first row
                        up = true
                        area.tryRequestFocus()
                    }
                }.focusable(),
        )
    }
}

/**
 * Laid out over the whole width & at the same height on the screen, whether the header over it is
 * there or not: nothing moves when the tabs hide. The content reaches the bottom of the screen
 */
@Composable
private fun Modifier.wholeScreen(sidePadding: Dp): Modifier {
    val screenHeight = LocalWindowInfo.current.containerSize.height
    return layout { measurable, constraints ->
        val side = sidePadding.roundToPx()
        val top = RowsTop.roundToPx()
        val header = screenHeight - constraints.maxHeight
        val width = constraints.maxWidth + side * 2
        val placeable =
            measurable.measure(
                constraints.copy(minWidth = width, maxWidth = width, minHeight = screenHeight - top, maxHeight = screenHeight - top),
            )
        layout(constraints.maxWidth, constraints.maxHeight) { placeable.place(-side, top - header) }
    }
}
