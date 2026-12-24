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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.data.model.CollectionFolderFilter
import com.github.damontecres.wholphin.preferences.UserPreferences
import com.github.damontecres.wholphin.ui.LocalImageUrlService
import com.github.damontecres.wholphin.ui.components.CircularProgress
import com.github.damontecres.wholphin.ui.components.CollectionFolderList
import com.github.damontecres.wholphin.ui.components.CollectionFolderListItem
import com.github.damontecres.wholphin.ui.components.CollectionFolderViewScope
import com.github.damontecres.wholphin.ui.components.ContextMenuUtils
import com.github.damontecres.wholphin.ui.components.ErrorMessage
import com.github.damontecres.wholphin.ui.components.LoadingPage
import com.github.damontecres.wholphin.ui.components.ViewOptions
import com.github.damontecres.wholphin.ui.components.ViewOptionsType
import com.github.damontecres.wholphin.ui.components.rememberContextMenu
import com.github.damontecres.wholphin.ui.data.SortAndDirection
import com.github.damontecres.wholphin.ui.detail.GridItemDetails
import com.github.damontecres.wholphin.ui.nav.Destination
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import com.github.damontecres.wholphin.ui.redesign.ItemDetails
import com.github.damontecres.wholphin.ui.redesign.LocalContextMenuAsPanel
import com.github.damontecres.wholphin.ui.redesign.Story
import com.github.damontecres.wholphin.ui.redesign.StoryLevel
import com.github.damontecres.wholphin.ui.tryRequestFocus
import com.github.damontecres.wholphin.util.DataLoadingState
import com.github.damontecres.wholphin.util.LoadingState
import kotlinx.coroutines.delay
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.CollectionType
import org.jellyfin.sdk.model.api.ImageType
import org.jellyfin.sdk.model.api.ItemSortBy
import org.jellyfin.sdk.model.serializer.toUUIDOrNull

/** The story above the grid keeps its height, so the grid does not move with the text's length */
private val StoryHeight = 190.dp

private const val BACKDROP_WAIT_MS = 250L
private const val FOCUS_RETRIES = 10
private const val FOCUS_RETRY_MS = 30L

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
                index = index,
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
    menu: @Composable (ContextMenuUtils) -> Unit = ShowContextMenu,
) {
    val state = model.state
    // The old results stay on screen while the new ones load: a press on one of their places would
    // act on the new order, so it is ignored
    val ready = rememberUpdatedState(state.items is DataLoadingState.Success)
    val contextMenu = rememberContextMenu(preferences, model.provider)
    var position by rememberSaveable { mutableIntStateOf(model.savedPosition) }
    val gridFocus = remember { FocusRequester() }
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
    LaunchedEffect(items) {
        if (!focus.restore) return@LaunchedEffect
        focus.restore = false
        val target = if (items.isNullOrEmpty()) emptyFocus else gridFocus
        repeat(FOCUS_RETRIES) {
            delay(FOCUS_RETRY_MS)
            if (target.tryRequestFocus()) return@LaunchedEffect
        }
    }

    // Only when the page is entered: changing filters or order leaves the focus where it is
    var entered by remember { mutableStateOf(false) }
    val failed = state.items is DataLoadingState.Error
    LaunchedEffect(items != null, failed) {
        if (entered || panelOpen || (items == null && !failed)) return@LaunchedEffect
        entered = true
        if (contextMenu.isShowing) return@LaunchedEffect
        val target = surpriseFocus ?: if (items.isNullOrEmpty()) emptyFocus else gridFocus
        onSurpriseFocused()
        repeat(FOCUS_RETRIES) {
            if (target.tryRequestFocus()) return@LaunchedEffect
            delay(FOCUS_RETRY_MS)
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
            val collectionType = (item as? DataLoadingState.Success)?.data?.data?.collectionType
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
                                    LibraryCard(
                                        item = details.item,
                                        width = cell.width,
                                        height = cell.height,
                                        fillWidth = cell.widthPx,
                                        viewOptions = viewOptions,
                                        showTitle = viewOptions.showTitles,
                                        onClick = details.onClick,
                                        onLongClick = details.onLongClick,
                                        modifier = details.mod.testTag("card_${details.index}"),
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
                            modifier = Modifier.padding(horizontal = 16.dp),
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
                    LibraryList(
                        preferences = preferences,
                        model = model,
                        items = items,
                        collectionType = collectionType,
                        position = position,
                        focusRequester = gridFocus,
                        onClick = onClick,
                        onLongClick = onLongClick,
                        onPosition = onPosition,
                        onPlay = onPlay,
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

/** The list layouts are the app's ones, their focus being the white of the panels */
@Composable
private fun LibraryList(
    preferences: UserPreferences,
    model: LibraryModel,
    items: List<BaseItem?>,
    collectionType: CollectionType?,
    position: Int,
    focusRequester: FocusRequester,
    onClick: (Int, BaseItem) -> Unit,
    onLongClick: (Int, BaseItem) -> Unit,
    onPosition: (Int, Int) -> Unit,
    onPlay: (Int, BaseItem) -> Unit,
    letterPosition: suspend (Char) -> Int,
) {
    val state = model.state
    val scope =
        object : CollectionFolderViewScope {
            override val viewOptions: ViewOptions get() = state.viewOptions
            override val collectionType: CollectionType? get() = collectionType
            override val sortAndDirection: SortAndDirection get() = state.sortAndDirection
            override val collectionSize: Int get() = items.size
        }
    MaterialTheme(
        colorScheme =
            MaterialTheme.colorScheme.copy(
                inverseSurface = PlayerTheme.FocusContainer,
                inverseOnSurface = PlayerTheme.FocusContent,
            ),
    ) {
        scope.CollectionFolderList(
            preferences = preferences,
            collectionType = collectionType,
            focusedItem = items.getOrNull(position),
            items = items,
            sortAndDirection = state.sortAndDirection,
            onClickItem = onClick,
            onLongClickItem = onLongClick,
            letterPosition = letterPosition,
            onClickPlay = onPlay,
            initialPosition = position,
            gridFocusRequester = focusRequester,
            positionCallback = onPosition,
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
            itemContent = { details ->
                CollectionFolderListItem(
                    item = details.item,
                    dense = viewOptions.type == ViewOptionsType.DENSE_LIST,
                    collectionType = collectionType,
                    onClick = details.onClick,
                    onLongClick = details.onLongClick,
                    modifier = details.mod.testTag("card_${details.index}"),
                )
            },
        )
    }
}

/** The story of the focused card. The position is read here only, moving does not redraw the page */
@Composable
private fun FocusedStory(
    preferences: UserPreferences,
    items: List<BaseItem?>,
    position: () -> Int,
) {
    val item = items.getOrNull(position()) ?: return
    val imageUrlService = LocalImageUrlService.current
    val showLogos = preferences.appPreferences.interfacePreferences.showLogos
    Story(
        title = item.title ?: item.name.orEmpty(),
        compact = true,
        level = StoryLevel.FULL,
        logoUrl = remember(item.id, showLogos) { if (showLogos) imageUrlService.getItemImageUrl(item, ImageType.LOGO) else null },
        plot = item.data.overview,
        details = { ItemDetails(item) },
        modifier =
            Modifier
                .fillMaxWidth()
                .height(StoryHeight)
                .padding(horizontal = 16.dp)
                .testTag("library_story"),
    )
}

/** The app's backdrop of the focused card, asked only once the focus rests */
@Composable
private fun Backdrop(
    items: List<BaseItem?>,
    position: () -> Int,
    model: LibraryModel,
) {
    val item = items.getOrNull(position())
    LaunchedEffect(item?.id) {
        delay(BACKDROP_WAIT_MS)
        item?.let(model.actions::updateBackdrop)
    }
}
