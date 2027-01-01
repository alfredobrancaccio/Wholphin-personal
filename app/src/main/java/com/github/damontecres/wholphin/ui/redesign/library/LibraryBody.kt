package com.github.damontecres.wholphin.ui.redesign.library

/*
 * Wholphin-Personal redesign: the content of a library page, a grid or a list as the view options say
 */

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.data.model.CollectionFolderFilter
import com.github.damontecres.wholphin.preferences.UserPreferences
import com.github.damontecres.wholphin.ui.components.CircularProgress
import com.github.damontecres.wholphin.ui.components.ContextMenuUtils
import com.github.damontecres.wholphin.ui.components.ErrorMessage
import com.github.damontecres.wholphin.ui.components.LoadingPage
import com.github.damontecres.wholphin.ui.components.ViewOptionsType
import com.github.damontecres.wholphin.ui.components.rememberContextMenu
import com.github.damontecres.wholphin.ui.detail.GridItemDetails
import com.github.damontecres.wholphin.ui.nav.Destination
import com.github.damontecres.wholphin.ui.redesign.FocusLevel
import com.github.damontecres.wholphin.ui.redesign.LocalContextMenuAsPanel
import com.github.damontecres.wholphin.ui.redesign.LocalMainMenu
import com.github.damontecres.wholphin.ui.redesign.PageFocusTarget
import com.github.damontecres.wholphin.ui.redesign.Story
import com.github.damontecres.wholphin.ui.redesign.StoryLevel
import com.github.damontecres.wholphin.ui.redesign.TitleData
import com.github.damontecres.wholphin.ui.redesign.rememberRested
import com.github.damontecres.wholphin.ui.redesign.rememberSizedLogoUrl
import com.github.damontecres.wholphin.ui.redesign.requestFocusUntilTaken
import com.github.damontecres.wholphin.ui.util.spoilerFree
import com.github.damontecres.wholphin.util.DataLoadingState
import com.github.damontecres.wholphin.util.LoadingState
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.ItemSortBy
import org.jellyfin.sdk.model.serializer.toUUIDOrNull

/** The story above the grid keeps its height, so the grid does not move with the text's length */
private val StoryHeight = 198.dp
private val StoryTop = 16.dp

/** The app's menu, which needs the app around it: tests replace it */
internal val ShowContextMenu: @Composable (ContextMenuUtils) -> Unit = { it.Compose() }

/** Where the focus is, without composing anything when it moves */
private class FocusHolder {
    var inside = false
    var restore = false
}

/** Plays the whole grid, in its order & with its filters */
internal fun playAllAction(model: LibraryModel): (Boolean) -> Unit =
    { shuffle ->
        val state = model.state
        model.itemId.toUUIDOrNull()?.let {
            val item = (state.item as? DataLoadingState.Success)?.data
            model.actions.navigateTo(
                if (item?.type == BaseItemKind.PHOTO_ALBUM) {
                    Destination.Slideshow(
                        parentId = it,
                        index = 0,
                        filter = CollectionFolderFilter(filter = state.filter),
                        sortAndDirection = state.sortAndDirection,
                        recursive = true,
                        startSlideshow = true,
                    )
                } else {
                    Destination.PlaybackList(
                        itemId = it,
                        startIndex = 0,
                        shuffle = shuffle,
                        recursive = model.recursive,
                        sortAndDirection = state.sortAndDirection,
                        filter = state.filter,
                    )
                },
            )
        }
    }

/** The play key on a card */
private fun playItem(
    model: LibraryModel,
    index: Int,
    item: BaseItem,
) {
    model.playItem?.let { return it(index, item) }
    model.actions.navigateTo(
        if (item.type == BaseItemKind.PHOTO_ALBUM) {
            Destination.Slideshow(
                parentId = item.id,
                // The place of the album in this grid says nothing about its photos
                index = 0,
                filter = CollectionFolderFilter(filter = model.state.filter),
                sortAndDirection = model.state.sortAndDirection,
                recursive = true,
                startSlideshow = true,
            )
        } else {
            Destination.Playback(item)
        },
    )
}

@Composable
internal fun LibraryBody(
    preferences: UserPreferences,
    model: LibraryModel,
    panelOpen: Boolean,
    emptyFocus: FocusRequester,
    surpriseFocus: FocusRequester?,
    onSurpriseFocused: () -> Unit,
    onAtTop: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    /** Whether the user has moved since the page began to wait for its titles */
    userMoved: () -> Boolean = { false },
    menu: @Composable (ContextMenuUtils) -> Unit = ShowContextMenu,
) {
    val state = model.state
    // The old results stay on screen while the new ones load: a press on one of their places would
    // act on the new order, so it is ignored
    val ready = rememberUpdatedState(state.items is DataLoadingState.Success)
    val contextMenu = rememberContextMenu(preferences, model.provider)
    var position by rememberSaveable { mutableIntStateOf(model.savedPosition) }
    val gridFocus = remember { FocusRequester() }
    // Wholphin-Personal: the grid's requester stays on the card it started on, so each card on screen
    // has its own: a focus given back goes to the one it was on
    val cards = remember { mutableMapOf<Int, FocusRequester>() }
    // The grid already there stays until the new one arrives
    var shown by remember { mutableStateOf<List<BaseItem?>?>(null) }
    val focus = remember { FocusHolder() }
    (state.items as? DataLoadingState.Success)?.let {
        val before = Snapshot.withoutReadObservation { shown }
        if (before !== it.data) {
            if (before != null) {
                // New results start from the first one, and keep the focus if they had it
                position = 0
                focus.restore = focus.inside
            }
            shown = it.data
        }
    }
    val items = shown
    // Wholphin-Personal: the focus is not taken from the menu, nor from where the user went meanwhile
    val mainMenu = LocalMainMenu.current
    val userLeft = { mainMenu?.isOpen == true || userMoved() }
    LaunchedEffect(items) {
        if (!focus.restore) return@LaunchedEffect
        focus.restore = false
        val target = if (items.isNullOrEmpty()) emptyFocus else gridFocus
        // After the new results are drawn
        withFrameNanos {}
        requestFocusUntilTaken(left = { mainMenu?.isOpen == true }) { target }
    }

    // Only when the page is entered: changing filters or order leaves the focus where it is
    var entered by remember { mutableStateOf(false) }
    val failed = state.items is DataLoadingState.Error
    // Also when the library itself cannot be read
    val broken = failed || state.item is DataLoadingState.Error
    LaunchedEffect(items != null, broken) {
        if (entered || panelOpen || (items == null && !broken)) return@LaunchedEffect
        entered = true
        if (contextMenu.isShowing) return@LaunchedEffect
        val target = surpriseFocus ?: if (broken || items.isNullOrEmpty()) emptyFocus else gridFocus
        onSurpriseFocused()
        requestFocusUntilTaken(left = userLeft) { target }
    }

    PageFocusTarget(FocusLevel.CARDS) {
        when {
            broken || items.isNullOrEmpty() -> emptyFocus.takeIf { broken || items != null }
            else -> cards[position] ?: gridFocus
        }
    }

    Box(modifier.onFocusChanged { focus.inside = it.hasFocus }) {
        val item = state.item
        if (item is DataLoadingState.Error) {
            ErrorMessage(item, Modifier.fillMaxSize())
        } else if (failed) {
            ErrorMessage(state.items as DataLoadingState.Error, Modifier.fillMaxSize())
        } else if (items == null) {
            LoadingPage(Modifier.fillMaxSize(), focusEnabled = false)
        } else {
            val onClick: (Int, BaseItem) -> Unit = { index, clicked ->
                if (ready.value) {
                    position = index
                    model.onClickItem(index, clicked)
                }
            }
            val onLongClick: (Int, BaseItem) -> Unit = { index, clicked ->
                if (ready.value) {
                    position = index
                    model.longClick?.invoke(index, clicked) ?: contextMenu.showContextMenu(index, clicked)
                }
            }
            val onPlay: (Int, BaseItem) -> Unit = { index, played ->
                if (ready.value) playItem(model, index, played)
            }
            val letterPosition: suspend (Char) -> Int = {
                if (ready.value) model.actions.positionOfLetter(it) ?: -1 else -1
            }
            val onPosition: (Int, Int) -> Unit = { columns, index ->
                position = index
                model.onPosition(index)
                onAtTop(index < columns)
            }
            val showLetters = state.sortAndDirection.sort == ItemSortBy.SORT_NAME
            if (state.viewOptions.showBackdrop) {
                Backdrop(items, { position }, model)
            }
            // A new result is a new grid, as in the app
            key(System.identityHashCode(items)) {
                if (state.viewOptions.type == ViewOptionsType.GRID) {
                    Column(Modifier.fillMaxSize()) {
                        AnimatedVisibility(state.viewOptions.showDetails) {
                            FocusedStory(preferences, items) { position }
                        }
                        val viewOptions = state.viewOptions
                        val card: @Composable (GridItemDetails<BaseItem>, CellSize) -> Unit =
                            remember(viewOptions) {
                                { details, cell ->
                                    val own = remember { FocusRequester() }
                                    DisposableEffect(details.index) {
                                        cards[details.index] = own
                                        onDispose { cards.remove(details.index, own) }
                                    }
                                    LibraryCard(
                                        item = details.item,
                                        width = cell.width,
                                        height = cell.height,
                                        fillWidth = cell.widthPx,
                                        viewOptions = viewOptions,
                                        showTitle = viewOptions.showTitles,
                                        coverOnly = viewOptions.showDetails,
                                        onClick = details.onClick,
                                        onLongClick = details.onLongClick,
                                        modifier = details.mod.focusRequester(own).testTag("card_${details.index}"),
                                    )
                                }
                            }
                        LibraryGrid(
                            items = items,
                            columns = viewOptions.columns,
                            spacing = viewOptions.spacing.dp,
                            aspectRatio = viewOptions.aspectRatio.ratio,
                            onClickItem = onClick,
                            onLongClickItem = onLongClick,
                            onClickPlay = onPlay,
                            letterPosition = letterPosition,
                            focusRequester = gridFocus,
                            showLetters = showLetters,
                            // Only where it starts: reading it here would compose the grid on every move
                            initialPosition = Snapshot.withoutReadObservation { position.coerceIn(0, (items.size - 1).coerceAtLeast(0)) },
                            onPosition = onPosition,
                            modifier = Modifier.padding(GridSides),
                            card = card,
                        )
                    }
                } else if (model.list != null) {
                    model.list.invoke(
                        LibraryListContent(
                            items = items,
                            position = { position },
                            focusRequester = gridFocus,
                            onClick = onClick,
                            onLongClick = onLongClick,
                            onPlay = onPlay,
                            onPosition = onPosition,
                        ),
                    )
                } else {
                    TitleRows(
                        content =
                            LibraryListContent(
                                items = items,
                                position = { position },
                                focusRequester = gridFocus,
                                onClick = onClick,
                                onLongClick = onLongClick,
                                onPlay = onPlay,
                                onPosition = onPosition,
                            ),
                        viewOptions = state.viewOptions,
                        sortAndDirection = state.sortAndDirection,
                        letterPosition = letterPosition,
                    )
                }
            }
            if (state.backgroundLoading == LoadingState.Loading) {
                CircularProgress(Modifier.align(Alignment.Center).padding(16.dp))
            }
        }
    }
    CompositionLocalProvider(LocalContextMenuAsPanel provides true) {
        menu(contextMenu)
    }
}

/** The story of the focused card. The position is read here only, moving does not redraw the page */
@Composable
private fun FocusedStory(
    preferences: UserPreferences,
    items: List<BaseItem?>,
    position: () -> Int,
) {
    // Wholphin-Personal
    val item = spoilerFree(items.getOrNull(position()) ?: return)
    val showLogos = preferences.appPreferences.interfacePreferences.showLogos
    Story(
        title = item.title ?: item.name.orEmpty(),
        compact = true,
        level = StoryLevel.FULL,
        logoUrl = rememberSizedLogoUrl(item).takeIf { showLogos },
        plot = item.data.overview,
        rested = rememberRested(item.id.toString()),
        details = { TitleData(item, remaining = true) },
        modifier =
            Modifier
                .fillMaxWidth()
                .height(StoryHeight)
                .padding(horizontal = SideRoom)
                .padding(top = StoryTop)
                .testTag("library_story"),
    )
}

/** The app's backdrop of the focused card, told at every move */
@Composable
private fun Backdrop(
    items: List<BaseItem?>,
    position: () -> Int,
    model: LibraryModel,
) {
    val item = items.getOrNull(position())
    LaunchedEffect(item?.id) {
        item?.let(model.actions::updateBackdrop)
    }
}
