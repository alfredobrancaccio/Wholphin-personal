package com.github.damontecres.wholphin.ui.redesign.library

/*
 * Wholphin-Personal redesign: a collection, built as the movie page. The story, the commands, then
 * what is in it: a row for each type, or one grid. Data, actions & menus are the ones of
 * CollectionDetails, on the same view model
 */

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.data.filter.DefaultFilterOptions
import com.github.damontecres.wholphin.data.filter.FilterValueOption
import com.github.damontecres.wholphin.data.filter.ItemFilterBy
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.data.model.GetItemsFilter
import com.github.damontecres.wholphin.preferences.AppPreference
import com.github.damontecres.wholphin.preferences.UserPreferences
import com.github.damontecres.wholphin.ui.AspectRatio
import com.github.damontecres.wholphin.ui.Cards
import com.github.damontecres.wholphin.ui.components.ContextMenu
import com.github.damontecres.wholphin.ui.components.ContextMenuActions
import com.github.damontecres.wholphin.ui.components.ContextMenuDialog
import com.github.damontecres.wholphin.ui.components.ErrorMessage
import com.github.damontecres.wholphin.ui.components.HiddenFocusBox
import com.github.damontecres.wholphin.ui.components.LoadingPage
import com.github.damontecres.wholphin.ui.components.ViewOptions
import com.github.damontecres.wholphin.ui.data.AddToPlaylistDialog
import com.github.damontecres.wholphin.ui.data.ItemDetailsDialog
import com.github.damontecres.wholphin.ui.data.ItemDetailsDialogInfo
import com.github.damontecres.wholphin.ui.data.MovieSortOptions
import com.github.damontecres.wholphin.ui.data.RowColumn
import com.github.damontecres.wholphin.ui.data.SortAndDirection
import com.github.damontecres.wholphin.ui.data.rememberAddToPlaylistDialog
import com.github.damontecres.wholphin.ui.detail.collection.CollectionState
import com.github.damontecres.wholphin.ui.detail.collection.CollectionViewModel
import com.github.damontecres.wholphin.ui.detail.collection.CollectionViewOptions
import com.github.damontecres.wholphin.ui.formatTypeName
import com.github.damontecres.wholphin.ui.nav.Destination
import com.github.damontecres.wholphin.ui.playback.isPlayKeyUp
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import com.github.damontecres.wholphin.ui.redesign.ActionKey
import com.github.damontecres.wholphin.ui.redesign.AppText
import com.github.damontecres.wholphin.ui.redesign.FocusMemory
import com.github.damontecres.wholphin.ui.redesign.ItemStory
import com.github.damontecres.wholphin.ui.redesign.LiftLayout
import com.github.damontecres.wholphin.ui.redesign.LiftPlaces
import com.github.damontecres.wholphin.ui.redesign.LiftRow
import com.github.damontecres.wholphin.ui.redesign.LocalContextMenuAsPanel
import com.github.damontecres.wholphin.ui.redesign.LocalStartMargin
import com.github.damontecres.wholphin.ui.redesign.MainKey
import com.github.damontecres.wholphin.ui.redesign.MediaRow
import com.github.damontecres.wholphin.ui.redesign.NamedKeys
import com.github.damontecres.wholphin.ui.redesign.PageVeil
import com.github.damontecres.wholphin.ui.redesign.RedesignTokens
import com.github.damontecres.wholphin.ui.redesign.Story
import com.github.damontecres.wholphin.ui.redesign.StoryLevel
import com.github.damontecres.wholphin.ui.redesign.TitleData
import com.github.damontecres.wholphin.ui.redesign.TitleStory
import com.github.damontecres.wholphin.ui.redesign.mediaRowHeight
import com.github.damontecres.wholphin.ui.redesign.pageVeil
import com.github.damontecres.wholphin.ui.redesign.rememberFocusMemory
import com.github.damontecres.wholphin.ui.redesign.rememberRested
import com.github.damontecres.wholphin.ui.redesign.rememberSizedLogoUrl
import com.github.damontecres.wholphin.ui.redesign.requestFocusUntilTaken
import com.github.damontecres.wholphin.ui.tryRequestFocus
import com.github.damontecres.wholphin.util.HomeRowLoadingState
import com.github.damontecres.wholphin.util.LoadingState
import kotlinx.coroutines.delay
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.ItemSortBy
import java.util.UUID

private const val PLAY = "collection_play"
private const val FOCUS_RETRIES = 20
private const val FOCUS_RETRY_MS = 30L

/** The room of the full story above the commands of the grid layout, and of the focused card's one */
private val FullStoryHeight = 250.dp
private val CardStoryHeight = 170.dp

/** The order & the filters are at the end of the story's last line, as what a film is made of */
private val StateRise = 44.dp
private val StateWidth = 300.dp

/** What the page can do, from its view model */
internal class CollectionActions(
    val navigateTo: (Destination) -> Unit,
    val playAll: (shuffle: Boolean) -> Unit,
    val favorite: () -> Unit,
    val menu: (item: BaseItem, position: RowColumn?) -> Unit,
    val overview: () -> Unit,
)

@Composable
fun CollectionPage(
    preferences: UserPreferences,
    itemId: UUID,
    modifier: Modifier = Modifier,
    viewModel: CollectionViewModel =
        hiltViewModel<CollectionViewModel, CollectionViewModel.Factory>(
            creationCallback = { it.create(itemId) },
        ),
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
) {
    val state by viewModel.state.collectAsState()
    var contextMenu by remember { mutableStateOf<ContextMenu?>(null) }
    var overview by remember { mutableStateOf<ItemDetailsDialogInfo?>(null) }
    var panel by rememberSaveable { mutableStateOf<LibraryPanel?>(null) }
    // What is there stays until the new results have arrived: the view model empties it meanwhile
    var loaded by remember { mutableStateOf<CollectionState?>(null) }
    if (state.loadingState == LoadingState.Success) {
        val before = Snapshot.withoutReadObservation { loaded }
        if (before !== state) loaded = state
    }

    fun contextActions(position: RowColumn?) =
        ContextMenuActions(
            navigateTo = viewModel::navigateTo,
            onClickWatch = { id, watched -> viewModel.setWatched(id, watched, position) },
            onClickFavorite = { id, favorite -> viewModel.setFavorite(id, favorite, position) },
            onClickAddPlaylist = addToPlaylist::showFor,
            onSendMediaInfo = viewModel.serverReportService::sendMediaReportFor,
            onDeleteItem = { viewModel.deleteItem(it, position) },
            onShowOverview = { overview = ItemDetailsDialogInfo(it) },
            onChooseVersion = { _, _ -> },
            onChooseTracks = {},
            onClearChosenStreams = {},
        )

    // The old results stay on screen while the new ones load: a press on one of their places would
    // act on the new order, so it is ignored
    fun ready() = viewModel.state.value.loadingState == LoadingState.Success

    val actions =
        CollectionActions(
            navigateTo = { if (ready()) viewModel.navigateTo(it) },
            playAll = playAll@{ shuffle ->
                val current = viewModel.state.value
                // While loading, a press would act on the old results with the new order
                if (current.loadingState != LoadingState.Success) return@playAll
                viewModel.navigateTo(
                    Destination.PlaybackList(
                        itemId = itemId,
                        startIndex = 0,
                        shuffle = shuffle,
                        recursive = true,
                        sortAndDirection = current.sortAndDirection,
                        filter = current.itemFilter,
                    ),
                )
            },
            favorite = {
                viewModel.state.value.collection
                    ?.let { viewModel.setFavorite(it.id, !it.favorite, null) }
            },
            // A null position is the collection itself
            menu = menu@{ item, position ->
                if (position != null && !ready()) return@menu
                contextMenu =
                    ContextMenu.ForBaseItem(
                        fromLongClick = position != null,
                        item = item,
                        chosenStreams = null,
                        showGoTo = position != null,
                        showStreamChoices = false,
                        canDelete = viewModel.canDelete(item, preferences.appPreferences),
                        canRemoveContinueWatching = false,
                        canRemoveNextUp = false,
                        actions = contextActions(position),
                    )
            },
            overview = {
                viewModel.state.value.collection
                    ?.let { overview = ItemDetailsDialogInfo(it) }
            },
        )

    val collection = state.collection
    val content = loaded
    val error = state.loadingState as? LoadingState.Error
    if (error != null) {
        ErrorMessage(error, modifier)
    } else if (collection == null || content == null) {
        LoadingPage(modifier)
    } else {
        // Results & their layout are the loaded ones, everything else is the current one
        val shown =
            state.copy(
                items = content.items,
                separateItems = content.separateItems,
                viewOptions = state.viewOptions.copy(separateTypes = content.viewOptions.separateTypes),
            )
        CollectionContent(
            preferences = preferences,
            state = shown,
            actions = actions,
            panel = panel,
            onPanel = { panel = it },
            onFilter = viewModel::changeFilter,
            onSort = viewModel::changeSort,
            onBackdrop = viewModel::updateBackdrop,
            letterPosition = { if (ready()) viewModel.letterPosition(it) else -1 },
            modifier = modifier,
            filterValues = viewModel::getPossibleFilterValues,
        )
    }

    // Outside of the results: a panel stays while they change
    val left = remember { LeftPress() }
    val top = PlayerTheme.TopPadding
    when (panel) {
        LibraryPanel.FILTER -> {
            FilterPanel(
                top = top,
                filterOptions = DefaultFilterOptions,
                current = state.itemFilter,
                cleared = clearedFilter(state.itemFilter),
                values = viewModel::getPossibleFilterValues,
                onChange = viewModel::changeFilter,
                onDismissRequest = { panel = null },
                left = left,
            )
        }

        LibraryPanel.SORT -> {
            SortPanel(
                top = top,
                sortOptions = MovieSortOptions,
                current = state.sortAndDirection,
                onChange = viewModel::changeSort,
                onDismissRequest = { panel = null },
                left = left,
                defaultName = R.string.personal_order_collection,
            )
        }

        LibraryPanel.VIEW -> {
            val options = state.viewOptions

            @Suppress("UNCHECKED_CAST")
            val entries =
                (if (options.separateTypes) CollectionViewOptions.SeparateOptions else CollectionViewOptions.MixedOptions)
                    as List<AppPreference<ViewOptions, *>>
            ViewPanel(
                top = top,
                viewOptions = options.cardViewOptions,
                defaultViewOptions = CollectionViewOptions().cardViewOptions,
                showArtistSource = false,
                onChange = {
                    viewModel.changeViewOptions(
                        viewModel.state.value.viewOptions
                            .copy(cardViewOptions = it),
                    )
                },
                onDismissRequest = { panel = null },
                left = left,
                options = entries,
                pageSwitch =
                    ViewSwitch(R.string.separate_types, options.separateTypes) {
                        viewModel.changeViewOptions(
                            viewModel.state.value.viewOptions
                                .copy(separateTypes = it),
                        )
                    },
                onReset = { viewModel.changeViewOptions(CollectionViewOptions()) },
            )
        }

        null -> {}
    }

    contextMenu?.let {
        CompositionLocalProvider(LocalContextMenuAsPanel provides true) {
            menu(it) { contextMenu = null }
        }
    }
    overview?.let {
        ItemDetailsDialog(
            info = it,
            showFilePath =
                viewModel.serverRepository.currentUserDto
                    ?.policy
                    ?.isAdministrator == true,
            onDismissRequest = { overview = null },
        )
    }
    playlists(addToPlaylist)
}

@Suppress("UNCHECKED_CAST")
private fun clearedFilter(filter: GetItemsFilter): GetItemsFilter =
    DefaultFilterOptions.fold(filter) { result, option ->
        (option as ItemFilterBy<Any>).set(null, result)
    }

/** The commands of the page & the keys which open the panels */
@Composable
private fun CollectionKeys(
    state: CollectionState,
    actions: CollectionActions,
    memory: FocusMemory,
    play: FocusRequester,
    panel: LibraryPanel?,
    onPanel: (LibraryPanel?) -> Unit,
    onFilter: (GetItemsFilter) -> Unit,
    onSort: (SortAndDirection) -> Unit,
    filterValues: suspend (ItemFilterBy<*>) -> List<FilterValueOption>,
) {
    val requesters = remember { LibraryPanel.entries.associateWith { FocusRequester() } }
    val heldFilter = remember { mutableStateOf(false) }
    val heldSort = remember { mutableStateOf(false) }
    // Closing a panel goes back to the key which opened it
    var opened by remember { mutableStateOf<LibraryPanel?>(null) }
    LaunchedEffect(panel) {
        val closed = opened
        opened = panel
        if (panel == null && closed != null) {
            repeat(3) {
                requesters.getValue(closed).tryRequestFocus()
                delay(50)
            }
        }
    }

    val favorite = state.collection?.favorite == true
    val keys =
        listOf(
            ActionKey(
                icon = R.drawable.personal_ic_sort,
                label = stringResource(R.string.personal_key_sort),
                testTag = "key_sort",
                modifier =
                    memory
                        .element("key_sort")
                        .focusRequester(requesters.getValue(LibraryPanel.SORT))
                        .onHoldOk(heldSort) { onSort(state.sortAndDirection.flip()) },
                open = panel == LibraryPanel.SORT,
                onClick = { onPanel(LibraryPanel.SORT) },
            ),
            ActionKey(
                icon = R.drawable.personal_ic_filter,
                label = stringResource(R.string.personal_key_filter),
                testTag = "key_filter",
                modifier =
                    memory
                        .element("key_filter")
                        .focusRequester(requesters.getValue(LibraryPanel.FILTER))
                        .onHoldOk(heldFilter) {
                            val cleared = clearedFilter(state.itemFilter)
                            if (cleared != state.itemFilter) onFilter(cleared)
                        },
                active = state.itemFilter.countFilters(DefaultFilterOptions) > 0,
                activeIcon = R.drawable.personal_ic_filter_filled,
                open = panel == LibraryPanel.FILTER,
                onClick = { onPanel(LibraryPanel.FILTER) },
            ),
            ActionKey(
                icon = R.drawable.personal_ic_view,
                label = stringResource(R.string.personal_key_view),
                testTag = "key_view",
                modifier = memory.element("key_view").focusRequester(requesters.getValue(LibraryPanel.VIEW)),
                open = panel == LibraryPanel.VIEW,
                onClick = { onPanel(LibraryPanel.VIEW) },
            ),
            ActionKey(
                icon = R.drawable.personal_ic_shuffle,
                label = stringResource(R.string.personal_key_shuffle),
                testTag = "key_shuffle",
                modifier = memory.element("key_shuffle"),
                onClick = { actions.playAll(true) },
            ),
            ActionKey(
                icon = R.drawable.personal_ic_favorite,
                label = stringResource(R.string.personal_key_favorite),
                description = stringResource(if (favorite) R.string.remove_favorite else R.string.add_favorite),
                testTag = "key_favorite",
                modifier = memory.element("key_favorite"),
                active = favorite,
                activeIcon = R.drawable.personal_ic_favorite_filled,
                onClick = actions.favorite,
            ),
            ActionKey(
                icon = R.drawable.personal_ic_more,
                label = stringResource(R.string.more),
                testTag = "key_more",
                modifier = memory.element("key_more"),
                onClick = { state.collection?.let { actions.menu(it, null) } },
            ),
        )
    Box(Modifier.fillMaxWidth()) {
        StateLine(
            count = null,
            sort = state.sortAndDirection.inWords(),
            filterCount = state.itemFilter.countFilters(DefaultFilterOptions),
            filters = chosenFilters(DefaultFilterOptions, state.itemFilter, filterValues),
            room = StateWidth,
            modifier = Modifier.align(Alignment.TopEnd).offset(y = -StateRise),
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(RedesignTokens.KeyGap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MainKey(
                label = stringResource(R.string.play),
                onClick = { actions.playAll(false) },
                modifier = Modifier.focusRequester(play).then(memory.element(PLAY)).testTag("key_play"),
            )
            NamedKeys(keys)
        }
    }
}

/** The collection itself: title or logo, facts, tagline, genres & plot */
@Composable
private fun CollectionStory(
    collection: BaseItem,
    showLogos: Boolean,
    onClickPlot: () -> Unit,
    level: StoryLevel,
    modifier: Modifier = Modifier,
    plotModifier: Modifier = Modifier,
) {
    Story(
        title = collection.name.orEmpty(),
        compact = false,
        level = level,
        logoUrl = rememberSizedLogoUrl(collection).takeIf { showLogos },
        tagline = collection.data.taglines?.firstOrNull(),
        plot = collection.data.overview,
        onClickPlot = onClickPlot,
        plotModifier = plotModifier,
        credits =
            collection.data.genres
                ?.takeIf { it.isNotEmpty() }
                ?.joinToString(", "),
        details = { TitleData(collection) },
        modifier = modifier,
    )
}

@Composable
internal fun CollectionContent(
    preferences: UserPreferences,
    state: CollectionState,
    actions: CollectionActions,
    panel: LibraryPanel?,
    onPanel: (LibraryPanel?) -> Unit,
    onFilter: (GetItemsFilter) -> Unit,
    onSort: (SortAndDirection) -> Unit,
    onBackdrop: (BaseItem) -> Unit,
    letterPosition: suspend (Char) -> Int,
    modifier: Modifier = Modifier,
    filterValues: suspend (ItemFilterBy<*>) -> List<FilterValueOption> = { emptyList() },
) {
    val memory = rememberFocusMemory(PLAY)
    val play = remember { FocusRequester() }
    val keys: @Composable () -> Unit = {
        CollectionKeys(state, actions, memory, play, panel, onPanel, onFilter, onSort, filterValues)
    }
    val left = remember { LeftPress() }
    val towardsStart = if (LocalLayoutDirection.current == LayoutDirection.Rtl) Key.DirectionRight else Key.DirectionLeft
    // A held left which closed a panel stops at the key which had opened it
    val page = modifier.fillMaxSize().pageVeil(PageVeil.Movie).onPreviewKeyEvent { it.key == towardsStart && left.isSpent(it) }
    if (state.viewOptions.separateTypes) {
        CollectionRowsLayout(preferences, state, actions, memory, play, keys, onBackdrop, page)
    } else {
        CollectionGridLayout(preferences, state, actions, memory, play, keys, onBackdrop, letterPosition, page)
    }
}

/** The backdrop follows what is told, at every move */
@Composable
private fun FollowBackdrop(
    item: BaseItem?,
    onBackdrop: (BaseItem) -> Unit,
) {
    LaunchedEffect(item?.id) {
        item?.let(onBackdrop)
    }
}

/** Reads which card has the focus: apart, so the rows are not composed again when it moves */
@Composable
private fun RowsBackdrop(
    item: () -> BaseItem,
    onBackdrop: (BaseItem) -> Unit,
) {
    FollowBackdrop(item(), onBackdrop)
}

private fun rowKey(type: BaseItemKind) = "type_${type.name}"

/** The sizes of the cards of each type, the ones of the app's rows */
private fun cardSize(type: BaseItemKind): Pair<Dp, AspectRatio> =
    when (type) {
        BaseItemKind.EPISODE, BaseItemKind.VIDEO, BaseItemKind.MUSIC_VIDEO -> Cards.heightEpisode to AspectRatio.WIDE
        BaseItemKind.MUSIC_ARTIST, BaseItemKind.MUSIC_ALBUM -> Cards.heightEpisode to AspectRatio.SQUARE
        else -> Cards.height2x3 to AspectRatio.TALL
    }

@Composable
private fun CollectionRowsLayout(
    preferences: UserPreferences,
    state: CollectionState,
    actions: CollectionActions,
    memory: FocusMemory,
    play: FocusRequester,
    keys: @Composable () -> Unit,
    onBackdrop: (BaseItem) -> Unit,
    modifier: Modifier,
) {
    val collection = state.collection ?: return
    val showLogos = preferences.appPreferences.interfacePreferences.showLogos
    val details = state.viewOptions.cardViewOptions.showDetails
    // With the details above, nothing is written under the posters, whatever was chosen
    val showTitles = state.viewOptions.cardViewOptions.showTitles && !details
    LaunchedEffect(Unit) {
        if (!memory.restoreFocus()) requestFocusUntilTaken { play }
    }
    val types = state.separateItems.keys.toList()

    fun focusedItem(): BaseItem? {
        val key = memory.focused.substringBefore(':')
        val index = memory.focused.substringAfter(':', "").toIntOrNull() ?: return null
        val type = types.firstOrNull { rowKey(it) == key } ?: return null
        return (state.separateItems[type] as? HomeRowLoadingState.Success)?.items?.getOrNull(index)
    }
    RowsBackdrop({ focusedItem() ?: collection }, onBackdrop)

    val fontScale = LocalDensity.current.fontScale
    val empty = stringResource(R.string.no_results)
    val rows =
        types.mapIndexed { row, type ->
            val title = stringResource(formatTypeName(type))
            val (height, aspect) = cardSize(type)
            LiftRow(rowKey(type), mediaRowHeight(height, showTitles, fontScale), hidesControls = true) {
                when (val result = state.separateItems[type]) {
                    is HomeRowLoadingState.Success -> {
                        CollectionRow(
                            title = title,
                            items = result.items,
                            height = height,
                            aspect = aspect,
                            showTitles = showTitles,
                            coverOnly = details,
                            memory = memory,
                            key = rowKey(type),
                            onClick = { _, item -> actions.navigateTo(item.destination()) },
                            onLongClick = { index, item -> actions.menu(item, RowColumn(row, index)) },
                            onPlay = { item -> actions.navigateTo(Destination.Playback(item = item)) },
                        )
                    }

                    else -> {
                        Message("$title: ${(result as? HomeRowLoadingState.Error)?.localizedMessage.orEmpty()}")
                    }
                }
            }
        } +
            listOfNotNull(
                LiftRow("empty", 48.dp) { Message(empty) }.takeIf { types.isEmpty() },
            )

    LiftLayout(
        rows = rows,
        // Without rows there is only a line of text, under the commands
        places = if (types.isEmpty()) LiftPlaces.Movie.copy(lifted = null) else LiftPlaces.Movie,
        modifier = modifier,
        story = { lifted, level ->
            val item = if (lifted && details) focusedItem() else null
            when {
                item != null -> ItemStory(item, showLogos, rememberRested(memory.focused), level)
                lifted -> TitleStory(collection, showLogos, emptyList(), level)
                else -> CollectionStory(collection, showLogos, actions.overview, level, plotModifier = memory.element("plot"))
            }
        },
        controls = keys,
    )
}

@Composable
private fun CollectionRow(
    title: String,
    items: List<BaseItem?>,
    height: Dp,
    aspect: AspectRatio,
    showTitles: Boolean,
    coverOnly: Boolean,
    memory: FocusMemory,
    key: String,
    onClick: (Int, BaseItem) -> Unit,
    onLongClick: (Int, BaseItem) -> Unit,
    onPlay: (BaseItem) -> Unit,
) {
    val width = height * aspect.ratio
    val fillWidth = with(LocalDensity.current) { width.roundToPx() }
    val viewOptions = remember(aspect) { ViewOptions(aspectRatio = aspect) }
    // Only the places: an item is read when its card is, a long collection is loaded in pages
    val places = remember(items.size) { List(items.size) { it } }
    MediaRow(title = title, items = places, key = { it }) { _, index, modifier ->
        val item = items.getOrNull(index)
        LibraryCard(
            item = item,
            width = width,
            height = height,
            fillWidth = fillWidth,
            viewOptions = viewOptions,
            showTitle = showTitles,
            coverOnly = coverOnly,
            onClick = { item?.let { onClick(index, it) } },
            onLongClick = { item?.let { onLongClick(index, it) } },
            modifier =
                modifier
                    .then(memory.element("$key:$index"))
                    .onPlayKey { item?.let(onPlay) }
                    .testTag("card_${key}_$index"),
        )
    }
}

private fun Modifier.onPlayKey(onPlay: () -> Unit): Modifier =
    onKeyEvent {
        isPlayKeyUp(it).also { pressed -> if (pressed) onPlay() }
    }

/** A line of text in place of a row, which can be focused so it can be read */
@Composable
private fun Message(text: String) {
    Text(
        text = text,
        color = PlayerTheme.Content,
        fontSize = AppText.Body,
        lineHeight = AppText.BodyLine,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(horizontal = LocalStartMargin.current).focusable(),
    )
}

/** One grid with every type: the libraries' one, under the story & the commands */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun CollectionGridLayout(
    preferences: UserPreferences,
    state: CollectionState,
    actions: CollectionActions,
    memory: FocusMemory,
    play: FocusRequester,
    keys: @Composable () -> Unit,
    onBackdrop: (BaseItem) -> Unit,
    letterPosition: suspend (Char) -> Int,
    modifier: Modifier,
) {
    val collection = state.collection ?: return
    val showLogos = preferences.appPreferences.interfacePreferences.showLogos
    val viewOptions = state.viewOptions.cardViewOptions
    val items = state.items
    // Down in the grid the commands give their room to it
    var inGrid by rememberSaveable { mutableStateOf(false) }
    var position by rememberSaveable { mutableIntStateOf(0) }
    val gridFocus = remember { FocusRequester() }
    var upFromGrid by remember { mutableStateOf(false) }
    // The commands are back: the focus goes to them, once they are there
    LaunchedEffect(upFromGrid) {
        if (!upFromGrid) return@LaunchedEffect
        repeat(FOCUS_RETRIES) {
            delay(FOCUS_RETRY_MS)
            if (play.tryRequestFocus()) {
                upFromGrid = false
                return@LaunchedEffect
            }
        }
        upFromGrid = false
    }
    LaunchedEffect(Unit) {
        if (inGrid && items.isNotEmpty()) {
            if (requestFocusUntilTaken { gridFocus }) return@LaunchedEffect
        }
        inGrid = false
        if (!memory.restoreFocus()) requestFocusUntilTaken { play }
    }
    // New results are a new grid, starting from the first item
    var seen by remember { mutableStateOf(items) }
    if (seen !== items) {
        seen = items
        position = 0
    }

    Column(modifier.padding(top = PlayerTheme.TopPadding - 8.dp)) {
        AnimatedVisibility(!inGrid) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(horizontal = LocalStartMargin.current).padding(bottom = 8.dp),
            ) {
                FollowBackdrop(collection, onBackdrop)
                Box(Modifier.height(FullStoryHeight).fillMaxWidth(), contentAlignment = Alignment.BottomStart) {
                    CollectionStory(collection, showLogos, actions.overview, StoryLevel.FULL, plotModifier = memory.element("plot"))
                }
                Box(Modifier.focusRestorer(play).focusGroup()) {
                    keys()
                }
            }
        }
        // Up from the first row finds this, which brings the commands back
        if (inGrid) {
            HiddenFocusBox {
                inGrid = false
                upFromGrid = true
            }
            AnimatedVisibility(viewOptions.showDetails) {
                GridStory(items, { position }, collection, showLogos, onBackdrop)
            }
        }
        LibraryGrid(
            items = items,
            columns = viewOptions.columns,
            spacing = viewOptions.spacing.dp,
            aspectRatio = viewOptions.aspectRatio.ratio,
            onClickItem = { index, item ->
                position = index
                actions.navigateTo(item.destination())
            },
            onLongClickItem = { index, item ->
                position = index
                actions.menu(item, RowColumn(0, index))
            },
            onClickPlay = { _, item -> actions.navigateTo(Destination.Playback(item = item)) },
            letterPosition = letterPosition,
            focusRequester = gridFocus,
            showLetters = state.sortAndDirection.sort == ItemSortBy.SORT_NAME,
            initialPosition = Snapshot.withoutReadObservation { position.coerceIn(0, (items.size - 1).coerceAtLeast(0)) },
            onPosition = { _, index -> position = index },
            modifier =
                Modifier
                    .padding(GridSides)
                    .onFocusChanged { if (it.hasFocus) inGrid = true },
        ) { details, cell ->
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
                modifier = details.mod.testTag("card_${details.index}"),
            )
        }
    }
}

/** The story of the focused card of the grid. The position is read here only */
@Composable
private fun GridStory(
    items: List<BaseItem?>,
    position: () -> Int,
    collection: BaseItem,
    showLogos: Boolean,
    onBackdrop: (BaseItem) -> Unit,
) {
    val item = items.getOrNull(position()) ?: collection
    FollowBackdrop(item, onBackdrop)
    Box(
        Modifier
            .fillMaxWidth()
            .height(CardStoryHeight)
            .padding(horizontal = LocalStartMargin.current),
    ) {
        ItemStory(item, showLogos, rememberRested("$item"), StoryLevel.FULL)
    }
}
