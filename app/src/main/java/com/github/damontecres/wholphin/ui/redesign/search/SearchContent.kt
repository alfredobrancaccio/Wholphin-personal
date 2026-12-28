package com.github.damontecres.wholphin.ui.redesign.search

/*
 * Wholphin-Personal redesign: the search page, without its data source: the name of the section, the
 * field with its keys, then the results
 */

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.data.model.DiscoverItem
import com.github.damontecres.wholphin.ui.AspectRatios
import com.github.damontecres.wholphin.ui.components.TabDetails
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import com.github.damontecres.wholphin.ui.redesign.ActionKey
import com.github.damontecres.wholphin.ui.redesign.ActionKeys
import com.github.damontecres.wholphin.ui.redesign.FocusMemory
import com.github.damontecres.wholphin.ui.redesign.LocalPageScroll
import com.github.damontecres.wholphin.ui.redesign.LocalStartMargin
import com.github.damontecres.wholphin.ui.redesign.MediaRow
import com.github.damontecres.wholphin.ui.redesign.RedesignTokens
import com.github.damontecres.wholphin.ui.redesign.SectionName
import com.github.damontecres.wholphin.ui.redesign.SectionNamePadding
import com.github.damontecres.wholphin.ui.redesign.StayingSpec
import com.github.damontecres.wholphin.ui.redesign.TabPadding
import com.github.damontecres.wholphin.ui.redesign.library.LibraryGrid
import com.github.damontecres.wholphin.ui.redesign.library.LibraryTabRow
import com.github.damontecres.wholphin.ui.redesign.library.TabMargin
import com.github.damontecres.wholphin.ui.redesign.readyAgain
import com.github.damontecres.wholphin.ui.redesign.rememberFocusMemory
import com.github.damontecres.wholphin.ui.redesign.rememberPageScroll
import com.github.damontecres.wholphin.ui.redesign.rememberRowsListState
import com.github.damontecres.wholphin.ui.titleStringRes
import com.github.damontecres.wholphin.ui.tryRequestFocus
import kotlinx.coroutines.delay
import org.jellyfin.sdk.model.api.BaseItemKind

data class SearchActions(
    val onQueryChange: (String) -> Unit,
    /** Search now, without waiting */
    val onSearch: () -> Unit,
    /** [row] is null in the combined results, [index] the position in its row or grid */
    val onClickItem: (row: BaseItemKind?, index: Int, entry: Grouped) -> Unit,
    val onLongClickItem: (row: BaseItemKind?, index: Int, entry: Grouped) -> Unit,
    val onPlay: (Grouped) -> Unit,
    val onClickDiscover: (DiscoverItem) -> Unit,
)

private const val FIELD = "field"
private const val OPTIONS = "options"
private const val VOICE = "voice"
private const val GRID_COLUMNS = 6
private val GridSpacing = 16.dp

// What a row finishing its search needs to be drawn
private const val SETTLE_MS = 50L
private const val LOST_FOCUS_MS = 150L
private const val RETRIES = 20
private const val RETRY_MS = 30L

/** Where the focus is, to give it back to the same place */
private const val AREA_HEADER = 0
private const val AREA_ROWS = 1
private const val AREA_GRID = 2

/**
 * @param query read by the field only: typing does not compose the results again
 * @param searches grows with each search asked by the keyboard or the voice: the focus then goes to
 * the first result
 * @param voiceKey null when there is no voice search on this device
 */
@Composable
fun SearchContent(
    query: State<String>,
    searches: Int,
    body: SearchBody,
    options: SearchOptions,
    optionsActions: SearchOptionsActions,
    actions: SearchActions,
    modifier: Modifier = Modifier,
    voiceKey: (@Composable (Modifier) -> Unit)? = null,
) {
    val memory = rememberFocusMemory(FIELD)
    val field = remember { FocusRequester() }
    val optionsKey = remember { FocusRequester() }
    val grid = remember { FocusRequester() }
    val rowRequesters = remember { mutableMapOf<String, FocusRequester>() }
    var area by rememberSaveable { mutableIntStateOf(AREA_HEADER) }
    var pageFocused by remember { mutableStateOf(false) }
    var showOptions by rememberSaveable { mutableStateOf(false) }
    var optionsShown by remember { mutableStateOf(false) }
    var jumped by rememberSaveable { mutableIntStateOf(0) }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var gridAtTop by rememberSaveable { mutableStateOf(true) }
    var libraryPosition by rememberSaveable { mutableIntStateOf(0) }
    var discoverPosition by rememberSaveable { mutableIntStateOf(0) }
    val list = rememberRowsListState()
    // In pixels, as measured: where the options panel opens
    var panelTop by remember { mutableIntStateOf(0) }
    var panelEnd by remember { mutableIntStateOf(0) }
    val rightToLeft = LocalLayoutDirection.current == LayoutDirection.Rtl
    val density = LocalDensity.current
    val chosenTab = if (body.discover == null) 0 else tab

    LaunchedEffect(Unit) {
        when (area) {
            AREA_GRID -> {
                repeat(RETRIES) {
                    if (pageFocused) return@LaunchedEffect
                    delay(RETRY_MS)
                    grid.tryRequestFocus()
                }
                if (!pageFocused) field.tryRequestFocus()
            }

            else -> {
                if (!memory.restoreFocus()) field.tryRequestFocus()
            }
        }
    }

    // The focus goes to the first result, once those before it have finished
    LaunchedEffect(searches, body) {
        if (searches <= jumped) return@LaunchedEffect
        delay(SETTLE_MS)
        if (area != AREA_HEADER) {
            jumped = searches
            return@LaunchedEffect
        }
        val combined = body.combined
        if (combined != null) {
            if (combined == Found.Searching) return@LaunchedEffect
            jumped = searches
            if (combined is Found.Items && combined.items.isNotEmpty()) grid.tryRequestFocus()
            return@LaunchedEffect
        }
        val rows: List<Pair<String, Found<*>?>> =
            body.rows.map { it.type.name to it.found } + (DISCOVER_KEY to body.discover)
        for ((key, found) in rows) {
            if (found == Found.Searching) return@LaunchedEffect
            if (found is Found.Items && found.items.isNotEmpty()) {
                jumped = searches
                list.scrollToItem(0)
                rowRequesters[key]?.tryRequestFocus()
                return@LaunchedEffect
            }
        }
        if (rows.isNotEmpty()) jumped = searches
    }

    // A new search may take away the focused card: the focus goes back to the field
    LaunchedEffect(body) {
        delay(LOST_FOCUS_MS)
        if (!pageFocused && !showOptions && area != AREA_HEADER) field.tryRequestFocus()
    }

    LaunchedEffect(showOptions) {
        if (showOptions) {
            optionsShown = true
        } else if (optionsShown) {
            optionsShown = false
            optionsKey.tryRequestFocus()
        }
    }

    Column(modifier.fillMaxSize().onFocusChanged { pageFocused = it.hasFocus }.testTag("search_page")) {
        val margin = LocalStartMargin.current
        Column(
            Modifier
                .onFocusChanged { if (it.hasFocus) area = AREA_HEADER }
                .focusRestorer(field)
                .focusGroup(),
        ) {
            SectionName(
                title = stringResource(R.string.search),
                modifier =
                    Modifier
                        .padding(top = 16.dp)
                        // Its icon lines up with the contents below
                        .offset(x = margin - SectionNamePadding),
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(RedesignTokens.KeyGap),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = margin).padding(top = 12.dp, bottom = 24.dp),
            ) {
                if (options.voiceKey) {
                    voiceKey?.invoke(memory.element(VOICE))
                }
                SearchField(
                    value = query.value,
                    onValueChange = actions.onQueryChange,
                    onSearch = actions.onSearch,
                    modifier = Modifier.weight(1f).focusRequester(field).then(memory.element(FIELD)),
                )
                ActionKeys(
                    modifier =
                        Modifier.onGloballyPositioned {
                            val start = it.positionInWindow().x
                            val screen = it.findRootCoordinates().size.width
                            panelTop = (it.positionInWindow().y + it.size.height).toInt()
                            panelEnd = if (rightToLeft) start.toInt() else screen - (start + it.size.width).toInt()
                        },
                    keys =
                        listOf(
                            ActionKey(
                                icon = R.drawable.personal_ic_view,
                                // With the panel open the key has no label: the panel has its title
                                label = if (showOptions) "" else stringResource(R.string.personal_search_options),
                                testTag = OPTIONS,
                                open = showOptions,
                                modifier = Modifier.focusRequester(optionsKey).then(memory.element(OPTIONS)),
                                onClick = { showOptions = true },
                            ),
                        ),
                )
            }
        }
        if (body.combined != null) {
            if (body.discover != null && gridAtTop) {
                val tabs = remember { listOf(TabDetails(R.string.library), TabDetails(R.string.discover)) }
                Column(
                    Modifier
                        // Their text is on the margin, as in the libraries
                        .padding(start = margin - TabPadding - TabMargin)
                        .onFocusChanged { if (it.hasFocus) area = AREA_HEADER },
                ) {
                    LibraryTabRow(tabs = tabs, selected = chosenTab, onOpen = { tab = it })
                }
            }
            Column(
                Modifier.onFocusChanged { if (it.hasFocus) area = AREA_GRID },
            ) {
                if (chosenTab == 0) {
                    Grid(
                        found = body.combined,
                        focusRequester = grid,
                        initialPosition = libraryPosition,
                        onPosition = { columns, position ->
                            libraryPosition = position
                            gridAtTop = position < columns
                        },
                        onClick = { index, entry -> actions.onClickItem(null, index, entry) },
                        onLongClick = { index, entry -> actions.onLongClickItem(null, index, entry) },
                        onPlay = { _, entry -> actions.onPlay(entry) },
                    ) { details, cell ->
                        val entry = details.item
                        EntryCard(
                            item = entry?.item,
                            shape = CardShape(cell.width, cell.height),
                            onClick = details.onClick,
                            onLongClick = details.onLongClick,
                            subtitle = entry?.episode?.let(::episodeLine),
                            modifier = details.mod.testTag("card_grid_${details.index}"),
                        )
                    }
                } else {
                    body.discover?.let { found ->
                        Grid(
                            found = found,
                            focusRequester = grid,
                            initialPosition = discoverPosition,
                            onPosition = { columns, position ->
                                discoverPosition = position
                                gridAtTop = position < columns
                            },
                            onClick = { _, item -> actions.onClickDiscover(item) },
                            onLongClick = { _, _ -> },
                            onPlay = { _, _ -> },
                        ) { details, cell ->
                            DiscoverCard(
                                item = details.item,
                                width = cell.width,
                                height = cell.height,
                                onClick = details.onClick,
                                onLongClick = details.onLongClick,
                                modifier = details.mod.testTag("card_grid_${details.index}"),
                            )
                        }
                    }
                }
            }
        } else {
            Rows(
                body = body,
                memory = memory,
                requester = { rowRequesters.getOrPut(it) { FocusRequester() } },
                actions = actions,
                list = list,
                modifier = Modifier.onFocusChanged { if (it.hasFocus) area = AREA_ROWS },
            )
        }
    }

    if (showOptions) {
        SearchOptionsPanel(
            options = options,
            actions = optionsActions,
            onDismiss = { showOptions = false },
            top = with(density) { panelTop.toDp() } + PlayerTheme.PanelGap,
            end = with(density) { panelEnd.toDp() },
        )
    }
}

private const val DISCOVER_KEY = "discover"

@Composable
private fun <T : com.github.damontecres.wholphin.ui.detail.CardGridItem> Grid(
    found: Found<T>,
    focusRequester: FocusRequester,
    initialPosition: Int,
    onPosition: (columns: Int, position: Int) -> Unit,
    onClick: (Int, T) -> Unit,
    onLongClick: (Int, T) -> Unit,
    onPlay: (Int, T) -> Unit,
    card: @Composable (
        com.github.damontecres.wholphin.ui.detail.GridItemDetails<T>,
        com.github.damontecres.wholphin.ui.redesign.library.CellSize,
    ) -> Unit,
) {
    val margin = LocalStartMargin.current
    when {
        found is Found.Items && found.items.isNotEmpty() -> {
            LibraryGrid(
                items = found.items,
                columns = GRID_COLUMNS,
                spacing = GridSpacing,
                aspectRatio = AspectRatios.TALL,
                onClickItem = onClick,
                onLongClickItem = onLongClick,
                onClickPlay = onPlay,
                letterPosition = { -1 },
                focusRequester = focusRequester,
                showLetters = false,
                initialPosition = initialPosition.coerceIn(0, found.items.lastIndex),
                onPosition = onPosition,
                modifier = Modifier.padding(horizontal = margin),
                card = card,
            )
        }

        else -> {
            Message(title = null, found = found)
        }
    }
}

/** A row or grid which has no cards: searching, failed or nothing found */
@Composable
private fun Message(
    title: String?,
    found: Found<*>,
) {
    val message =
        when (found) {
            Found.Searching -> stringResource(R.string.searching)
            is Found.Failed -> found.message ?: stringResource(R.string.personal_search_failed)
            is Found.Items -> stringResource(R.string.no_results)
        }
    Column(
        Modifier
            .padding(horizontal = LocalStartMargin.current)
            .padding(bottom = 16.dp)
            .testTag("search_message"),
    ) {
        title?.let {
            Text(
                text = it,
                color = PlayerTheme.Content,
                fontSize = PlayerTheme.TitleSize,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.height(RedesignTokens.RowTitleHeight),
            )
        }
        Text(text = message, color = PlayerTheme.ContentMuted, fontSize = PlayerTheme.BodySize, maxLines = 2)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Rows(
    body: SearchBody,
    memory: FocusMemory,
    requester: (String) -> FocusRequester,
    actions: SearchActions,
    list: androidx.compose.foundation.lazy.LazyListState,
    modifier: Modifier = Modifier,
) {
    if (body.nothingFound) {
        Message(title = null, found = Found.Items(emptyList<Unit>()))
        return
    }
    val rows = body.rows.filterNot { it.found is Found.Items && it.found.items.isEmpty() }
    val discover = body.discover?.takeUnless { it is Found.Items && it.items.isEmpty() }
    val defaultSpec = LocalBringIntoViewSpec.current
    val shown = rows.map { it.type.name } + listOfNotNull(DISCOVER_KEY.takeIf { discover != null })
    val currentShown by rememberUpdatedState(shown)
    var focusedRow by remember { mutableStateOf<String?>(null) }
    val focusManager = LocalFocusManager.current
    // The focused row is at the top, with its title
    val scroll =
        rememberPageScroll(
            state = list,
            target = { currentShown.indexOf(focusedRow) },
            step = { focusManager.moveFocus(if (it > 0) FocusDirection.Down else FocusDirection.Up) },
            shift = RedesignTokens.FocusOutline,
            placeAtOnce = false,
        )
    BoxWithConstraints(modifier.fillMaxSize()) {
        val screen = maxHeight
        CompositionLocalProvider(LocalBringIntoViewSpec provides StayingSpec, LocalPageScroll provides scroll) {
            LazyColumn(
                state = list,
                // Room to bring the last row to the top
                contentPadding = PaddingValues(bottom = screen),
                modifier =
                    Modifier
                        .fillMaxSize()
                        .then(scroll.keys)
                        .onFocusChanged { if (!it.hasFocus) focusedRow = null }
                        .focusGroup()
                        .testTag("search_rows"),
            ) {
                items(rows, key = { it.type.name }, contentType = { it.found::class }) { row ->
                    CompositionLocalProvider(LocalBringIntoViewSpec provides defaultSpec) {
                        Box(Modifier.readyAgain().onFocusChanged { if (it.hasFocus) focusedRow = row.type.name }) {
                            val title = stringResource(row.type.titleStringRes)
                            when (val found = row.found) {
                                is Found.Items -> {
                                    ResultRow(title, row.type, found.items, memory, requester(row.type.name), actions)
                                }

                                else -> {
                                    Message(title, found)
                                }
                            }
                        }
                    }
                }
                if (discover != null) {
                    items(listOf(discover), key = { DISCOVER_KEY }) { found ->
                        CompositionLocalProvider(LocalBringIntoViewSpec provides defaultSpec) {
                            Box(Modifier.onFocusChanged { if (it.hasFocus) focusedRow = DISCOVER_KEY }) {
                                val title = stringResource(R.string.discover)
                                when (found) {
                                    is Found.Items -> {
                                        MediaRow(
                                            title = title,
                                            items = found.items,
                                            key = { "${it.type}_${it.id}" },
                                            modifier = Modifier.padding(bottom = 16.dp).focusRequester(requester(DISCOVER_KEY)),
                                        ) { _, item, cardModifier ->
                                            DiscoverCard(
                                                item = item,
                                                onClick = { actions.onClickDiscover(item) },
                                                modifier =
                                                    cardModifier
                                                        .then(memory.element("d:${item.type}_${item.id}"))
                                                        .testTag("card_discover_${item.id}"),
                                            )
                                        }
                                    }

                                    else -> {
                                        Message(title, found)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ResultRow(
    title: String,
    type: BaseItemKind,
    entries: List<Grouped>,
    memory: FocusMemory,
    requester: FocusRequester,
    actions: SearchActions,
) {
    MediaRow(
        title = title,
        items = entries,
        key = { it.item.id },
        modifier = Modifier.padding(bottom = 16.dp).focusRequester(requester),
    ) { index, entry, modifier ->
        // An episode without a series keeps the shape of an episode
        val shape = typeCardShape(if (entry.item.type == BaseItemKind.EPISODE) BaseItemKind.EPISODE else type, entry.item)
        EntryCard(
            item = entry.item,
            shape = shape,
            onClick = { actions.onClickItem(type, index, entry) },
            onLongClick = { actions.onLongClickItem(type, index, entry) },
            subtitle = entry.episode?.let(::episodeLine),
            modifier =
                modifier
                    .then(memory.element("r:${type.name}:${entry.item.id}"))
                    .testTag("card_${type.name}_$index"),
        )
    }
}
