package com.github.damontecres.wholphin.ui.redesign.discover

/*
 * Wholphin-Personal redesign: the Discover page. The section's name, the app's five tabs (they open
 * with OK & the chosen one is remembered), then their contents. The tabs hide going down, as today.
 * ViewModels, filters & saved values are the app's ones
 */

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.data.model.DiscoverItem
import com.github.damontecres.wholphin.preferences.UserPreferences
import com.github.damontecres.wholphin.ui.components.TabDetails
import com.github.damontecres.wholphin.ui.components.TabViewModel
import com.github.damontecres.wholphin.ui.discover.DiscoverRequestViewModel
import com.github.damontecres.wholphin.ui.discover.DiscoverSearchViewModel
import com.github.damontecres.wholphin.ui.discover.RequestGridItem
import com.github.damontecres.wholphin.ui.discover.SeerrDiscoverViewModel
import com.github.damontecres.wholphin.ui.discover.SeerrRequestsViewModel
import com.github.damontecres.wholphin.ui.nav.Destination
import com.github.damontecres.wholphin.ui.nav.NavDrawerItem
import com.github.damontecres.wholphin.ui.playback.personal.PlayerSpinner
import com.github.damontecres.wholphin.ui.redesign.ActionKey
import com.github.damontecres.wholphin.ui.redesign.AppText
import com.github.damontecres.wholphin.ui.redesign.LocalMainMenu
import com.github.damontecres.wholphin.ui.redesign.LocalStartMargin
import com.github.damontecres.wholphin.ui.redesign.PageVeil
import com.github.damontecres.wholphin.ui.redesign.PlayerKeyHeight
import com.github.damontecres.wholphin.ui.redesign.RedesignTokens
import com.github.damontecres.wholphin.ui.redesign.SectionName
import com.github.damontecres.wholphin.ui.redesign.SectionNamePadding
import com.github.damontecres.wholphin.ui.redesign.TabHeight
import com.github.damontecres.wholphin.ui.redesign.library.HeaderTop
import com.github.damontecres.wholphin.ui.redesign.library.LeftPress
import com.github.damontecres.wholphin.ui.redesign.library.LibraryFocus
import com.github.damontecres.wholphin.ui.redesign.library.LibraryHeader
import com.github.damontecres.wholphin.ui.redesign.library.LibraryTabRow
import com.github.damontecres.wholphin.ui.redesign.library.PanelGap
import com.github.damontecres.wholphin.ui.redesign.library.StateLine
import com.github.damontecres.wholphin.ui.redesign.library.StateLineGap
import com.github.damontecres.wholphin.ui.redesign.library.onHoldOk
import com.github.damontecres.wholphin.ui.redesign.pageVeil
import com.github.damontecres.wholphin.ui.redesign.search.SearchField
import com.github.damontecres.wholphin.ui.redesign.search.VoiceKey
import com.github.damontecres.wholphin.ui.search.SearchResult
import com.github.damontecres.wholphin.ui.tryRequestFocus
import com.github.damontecres.wholphin.util.DataLoadingState
import com.github.damontecres.wholphin.util.DiscoverRequestType
import kotlinx.coroutines.delay

private const val TAB_DISCOVER = 0
private const val TAB_REQUESTS = 1
private const val TAB_SEARCH = 2
private const val TAB_MOVIES = 3
private const val TAB_TV = 4

/** As on the app's search tab */
private const val TYPING_MS = 750L
private const val COLUMNS = 6

/** The tabs of the libraries are here too, see LibraryHeader */
private val TabsTop = HeaderTop + PlayerKeyHeight + StateLineGap

@Composable
private fun requestViewModel(
    key: String?,
    destination: Destination.DiscoverMoreResult,
): DiscoverRequestViewModel =
    hiltViewModel<DiscoverRequestViewModel, DiscoverRequestViewModel.Factory>(
        key = key,
        creationCallback = { it.create(destination.type, destination.startIndex, destination.initialFilter) },
    )

/**
 * Opens & closes as an AnimatedVisibility, but the contents stay ready: making the tabs again is a lot
 * of work, and it would fall on the page while it goes back up
 */
@Composable
private fun KeptWhileHidden(
    visible: Boolean,
    height: Dp,
    content: @Composable () -> Unit,
) {
    val shown by animateDpAsState(
        if (visible) height else 0.dp,
        spring(stiffness = Spring.StiffnessMediumLow, visibilityThreshold = Dp.VisibilityThreshold),
        label = "tabs",
    )
    val gone by remember(visible) { derivedStateOf { !visible && shown == 0.dp } }
    val reachable by rememberUpdatedState(visible)
    Box(
        contentAlignment = Alignment.CenterStart,
        modifier =
            Modifier
                .clipToBounds()
                .layout { measurable, constraints ->
                    val full = height.roundToPx()
                    val content = measurable.measure(constraints.copy(minHeight = full, maxHeight = full))
                    val now = shown.roundToPx()
                    layout(content.width, now) { if (now > 0) content.place(0, now - full) }
                }.focusProperties { onEnter = { if (!reachable) cancelFocusChange() } }
                .focusGroup()
                .then(if (gone) Modifier.clearAndSetSemantics {} else Modifier),
    ) { content() }
}

/**
 * The page of the menu's Discover
 *
 * @param rows, requests, films, series, search the ViewModels of the app's page, one for each tab
 */
@Composable
fun DiscoverMainScreen(
    preferences: UserPreferences,
    modifier: Modifier = Modifier,
    tabsViewModel: TabViewModel =
        hiltViewModel<TabViewModel, TabViewModel.Factory>(
            // As on the app's page
            key = "${NavDrawerItem.Discover.id}-5",
            creationCallback = { it.create(NavDrawerItem.Discover.id, 5) },
        ),
    rows: @Composable () -> SeerrDiscoverViewModel = { hiltViewModel() },
    requests: @Composable () -> SeerrRequestsViewModel = { hiltViewModel() },
    films: @Composable () -> DiscoverRequestViewModel = {
        requestViewModel("movies", Destination.DiscoverMoreResult(DiscoverRequestType.DISCOVER_MOVIES, 0))
    },
    series: @Composable () -> DiscoverRequestViewModel = {
        requestViewModel("tv", Destination.DiscoverMoreResult(DiscoverRequestType.DISCOVER_TV, 0))
    },
    search: @Composable () -> DiscoverSearchViewModel = { hiltViewModel() },
) {
    val selected by tabsViewModel.state.collectAsState()
    val tabs =
        remember {
            listOf(
                TabDetails(R.string.discover),
                // The app's "request" is the action in some languages, not the list
                TabDetails(R.string.personal_discover_requests),
                TabDetails(R.string.search),
                TabDetails(R.string.movies_title),
                TabDetails(R.string.tv_shows_title),
            )
        }
    if (selected !in tabs.indices) {
        DiscoverLoading(modifier)
        return
    }
    val tab = tabs[selected]
    // Each tab says by itself whether its contents are at the top
    var atTop by remember(selected) { mutableStateOf(true) }
    // Whether a key has been pressed on this tab's contents
    var moved by remember(selected) { mutableStateOf(false) }
    val title = stringResource(R.string.discover)
    val margin = LocalStartMargin.current
    val rowsContent = remember { FocusRequester() }

    @Composable
    fun name() {
        Box(
            contentAlignment = Alignment.CenterStart,
            modifier = Modifier.padding(start = margin - SectionNamePadding, top = HeaderTop).height(PlayerKeyHeight),
        ) {
            SectionName(title, Modifier.focusProperties { down = tab.tabFocusRequester }, fontSize = AppText.Heading)
        }
    }

    @Composable
    fun tabRow() {
        Box(
            Modifier
                // ↓ to the rows goes to the card which had the focus. They are behind the whole header,
                // so the system would not look for them below
                .onPreviewKeyEvent {
                    selected == TAB_DISCOVER && it.key == Key.DirectionDown && it.type == KeyEventType.KeyDown &&
                        rowsContent.tryRequestFocus()
                },
        ) {
            LibraryTabRow(tabs = tabs, selected = selected, onOpen = tabsViewModel::updateSelectedTabIndex)
        }
    }

    val page =
        modifier.fillMaxSize().onPreviewKeyEvent {
            if (it.type == KeyEventType.KeyDown) moved = true
            false
        }
    if (selected == TAB_DISCOVER) {
        val viewModel = rows()
        Box(page.pageVeil(PageVeil.Home)) {
            DiscoverRowsTab(
                viewModel = viewModel,
                showLogos = preferences.appPreferences.interfacePreferences.showLogos,
                showTabs = atTop,
                tabs = tab.tabFocusRequester,
                content = rowsContent,
                moved = { moved },
                onAtTop = { atTop = it },
            )
            Column {
                Box(Modifier.height(TabsTop)) { name() }
                KeptWhileHidden(atTop, TabHeight) { tabRow() }
            }
        }
        return
    }

    val focus = remember { LibraryFocus() }
    val line = remember { FocusRequester() }
    var below by remember { mutableStateOf(false) }

    @Composable
    fun header(
        visible: Boolean,
        keys: List<ActionKey> = emptyList(),
        state: (@Composable (Dp) -> Unit)? = null,
        onBottom: (Int) -> Unit = {},
    ) {
        AnimatedVisibility(visible, Modifier.zIndex(1f), enter = expandVertically(), exit = shrinkVertically()) {
            LibraryHeader(
                title = title,
                named = LocalMainMenu.current != null,
                keys = keys,
                focus = focus,
                // From a grid ↑ stops at the tabs & at the keys
                canReachName = { !below },
                line = line,
                tabs = { tabRow() },
                tabLabels = tabs.map { it.title.getString() },
                tabFocus = tab.tabFocusRequester,
                state = state,
                onBottom = onBottom,
            )
        }
    }

    Column(page.pageVeil(PageVeil.Page)) {
        when (selected) {
            TAB_REQUESTS -> {
                val viewModel = requests()
                val state by viewModel.state.collectAsState()
                var inGrid by remember { mutableStateOf(false) }
                header(visible = atTop || !inGrid)
                DiscoverGrid(
                    state = state.requests,
                    toTitle = RequestGridItem::item,
                    emptyText = stringResource(R.string.personal_discover_no_requests),
                    emptyFocus = tab.tabFocusRequester,
                    // As on the app's page: the title of Discover, also if it is in the library
                    onClick = { viewModel.navigationManager.navigateTo(Destination.DiscoveredItem(it)) },
                    onAtTop = { atTop = it },
                    above = tab.tabFocusRequester,
                    modifier =
                        Modifier.weight(1f).onFocusChanged {
                            inGrid = it.hasFocus
                            below = it.hasFocus
                        },
                )
            }

            TAB_SEARCH -> {
                SearchTab(
                    preferences = preferences,
                    viewModel = search(),
                    header = { header(visible = it) },
                    onBelow = { below = it },
                )
            }

            TAB_MOVIES, TAB_TV -> {
                val viewModel = if (selected == TAB_MOVIES) films() else series()
                FilteredGrid(
                    viewModel = viewModel,
                    emptyFocus = tab.tabFocusRequester,
                    above = tab.tabFocusRequester,
                    focus = focus,
                    onBelow = { below = it },
                    header = { visible, keys, state, onBottom -> header(visible, keys, state, onBottom) },
                )
            }
        }
    }
}

/**
 * A grid with the Filter & Sort keys where the app has them: Films, Series & "View more"
 *
 * @param focus the keys & what is under them
 * @param header what is above the grid
 * @param emptyFocus where the focus goes when there is nothing & no filter key
 */
@Composable
private fun androidx.compose.foundation.layout.ColumnScope.FilteredGrid(
    viewModel: DiscoverRequestViewModel,
    emptyFocus: FocusRequester?,
    above: FocusRequester?,
    focus: LibraryFocus,
    onBelow: (Boolean) -> Unit,
    header: @Composable (
        visible: Boolean,
        keys: List<ActionKey>,
        state: @Composable (Dp) -> Unit,
        onBottom: (Int) -> Unit,
    ) -> Unit,
) {
    val state by viewModel.state.collectAsState()
    var panel by rememberSaveable { mutableStateOf<DiscoverGridPanel?>(null) }
    var atTop by rememberSaveable { mutableStateOf(true) }
    var inGrid by remember { mutableStateOf(false) }
    val filterKey = focus.filter
    val sortKey = focus.sort
    val left = remember { LeftPress() }
    val held = remember { mutableStateOf(false) }
    val heldSort = remember { mutableStateOf(false) }
    var panelTop by remember { mutableIntStateOf(0) }
    val rightToLeft = LocalLayoutDirection.current == LayoutDirection.Rtl
    val towardsStart = if (rightToLeft) Key.DirectionRight else Key.DirectionLeft

    // Closing a panel goes back to the key which opened it, whatever the grid is doing
    var opened by remember { mutableStateOf<DiscoverGridPanel?>(null) }
    LaunchedEffect(panel) {
        val closed = opened
        opened = panel
        if (panel == null && closed != null) {
            val requester = if (closed == DiscoverGridPanel.FILTER) filterKey else sortKey
            repeat(3) {
                requester.tryRequestFocus()
                delay(50)
            }
        }
    }

    val count = state.filter.countFilters(state.filterOptions)

    val keys =
        listOfNotNull(
            ActionKey(
                icon = R.drawable.personal_ic_sort,
                label = stringResource(R.string.personal_key_sort),
                testTag = "key_sort",
                modifier =
                    Modifier
                        .focusRequester(sortKey)
                        .onHoldOk(heldSort) { viewModel.onSortChange(state.sortAndDirection.flip()) },
                open = panel == DiscoverGridPanel.SORT,
                onClick = { panel = DiscoverGridPanel.SORT },
            ).takeIf { state.sortOptions.isNotEmpty() },
            ActionKey(
                icon = R.drawable.personal_ic_filter,
                label = stringResource(R.string.personal_key_filter),
                testTag = "key_filter",
                modifier =
                    Modifier
                        .focusRequester(filterKey)
                        .onHoldOk(held) {
                            if (count > 0) viewModel.onFilterChange(state.filter.delete(state.filterOptions))
                        },
                active = count > 0,
                activeIcon = R.drawable.personal_ic_filter_filled,
                open = panel == DiscoverGridPanel.FILTER,
                onClick = { panel = DiscoverGridPanel.FILTER },
            ).takeIf { state.filterOptions.isNotEmpty() },
        )

    Column(
        Modifier
            .weight(1f)
            // A held left which closed a panel stops at the key which had opened it
            .onPreviewKeyEvent { it.key == towardsStart && left.isSpent(it) },
    ) {
        header(
            panel != null || !inGrid || atTop,
            keys,
            { room ->
                StateLine(
                    count = null,
                    sort =
                        state.sortAndDirection
                            .takeIf { state.sortOptions.isNotEmpty() }
                            ?.let { "${stringResource(it.sort.stringRes)} ${it.arrow()}" },
                    filterCount = count,
                    filters = chosenFilters(state.filterOptions, state.filter, viewModel::getPossibleFilterValues),
                    room = room,
                )
            },
            { panelTop = it },
        )
        DiscoverGrid(
            state = state.loading,
            toTitle = { it },
            emptyText = stringResource(R.string.no_results),
            emptyFocus = if (state.filterOptions.isNotEmpty()) filterKey else emptyFocus,
            onClick = { viewModel.navigationManager.navigateTo(it.destination) },
            onAtTop = { atTop = it },
            initialPosition = state.startIndex,
            // Without tabs ↑ goes to the keys, which are above
            above = above ?: filterKey.takeIf { state.filterOptions.isNotEmpty() },
            modifier =
                Modifier.weight(1f).focusRequester(focus.content).onFocusChanged {
                    inGrid = it.hasFocus
                    onBelow(it.hasFocus)
                },
        )
    }

    val density = LocalDensity.current
    val top = with(density) { panelTop.toDp() } + PanelGap
    when (panel) {
        DiscoverGridPanel.FILTER -> {
            DiscoverFilterPanel(
                top = top,
                filterOptions = state.filterOptions,
                current = state.filter,
                values = viewModel::getPossibleFilterValues,
                onChange = viewModel::onFilterChange,
                onDismissRequest = { panel = null },
                left = left,
            )
        }

        DiscoverGridPanel.SORT -> {
            DiscoverSortPanel(
                top = top,
                sortOptions = state.sortOptions,
                current = state.sortAndDirection,
                onChange = viewModel::onSortChange,
                onDismissRequest = { panel = null },
                left = left,
            )
        }

        null -> {}
    }
}

/** "View more": the titles of a row, or of a genre */
@Composable
fun DiscoverMoreScreen(
    destination: Destination.DiscoverMoreResult,
    modifier: Modifier = Modifier,
    viewModel: DiscoverRequestViewModel = requestViewModel(null, destination),
) {
    val title = destination.titleOverride?.getString() ?: stringResource(destination.type.stringRes)
    val focus = remember { LibraryFocus() }
    val line = remember { FocusRequester() }
    Column(modifier.fillMaxSize().pageVeil(PageVeil.Page)) {
        FilteredGrid(
            viewModel = viewModel,
            emptyFocus = null,
            above = null,
            focus = focus,
            onBelow = {},
            header = { visible, keys, state, onBottom ->
                AnimatedVisibility(visible, Modifier.zIndex(1f), enter = expandVertically(), exit = shrinkVertically()) {
                    LibraryHeader(
                        title = title,
                        named = false,
                        keys = keys,
                        focus = focus,
                        canReachName = { false },
                        line = line,
                        tabs = null,
                        tabLabels = emptyList(),
                        tabFocus = null,
                        state = state,
                        onBottom = onBottom,
                    )
                }
            },
        )
    }
}

/** The search of Seerr: the field & the voice key of the app's search, the results in a grid */
@Composable
private fun androidx.compose.foundation.layout.ColumnScope.SearchTab(
    preferences: UserPreferences,
    viewModel: DiscoverSearchViewModel,
    header: @Composable (visible: Boolean) -> Unit,
    onBelow: (Boolean) -> Unit,
) {
    val results by viewModel.seerrResults.collectAsState()
    var query by rememberSaveable { mutableStateOf(viewModel.currentQuery) }
    var immediate by remember { mutableStateOf<String?>(null) }
    // A title was opened from the results: coming back the focus is on them, not on the field
    var fromResults by rememberSaveable { mutableStateOf(false) }
    var atTop by remember { mutableStateOf(true) }
    var inResults by remember { mutableStateOf(false) }
    // A search asked by the keyboard or the voice: the focus then goes to the first result
    var jump by remember { mutableStateOf(false) }
    val field = remember { FocusRequester() }
    val resultsArea = remember { FocusRequester() }
    val prefs =
        viewModel.userPreferencesService.flow
            .collectAsState(preferences)
            .value.appPreferences.interfacePreferences.searchPreferences

    fun searchNow(text: String) {
        immediate = text
        jump = true
        fromResults = false
        viewModel.search(text)
    }

    LaunchedEffect(query) {
        if (immediate == query) {
            immediate = null
        } else {
            delay(TYPING_MS)
            viewModel.search(query)
        }
    }
    LaunchedEffect(Unit) {
        // Back from a title the grid takes the focus by itself
        if (!fromResults) field.tryRequestFocus()
    }

    // The results already there stay while the next ones are asked
    var shown by remember { mutableStateOf<SearchResult>(SearchResult.NoQuery) }
    if (results != SearchResult.Searching) shown = results
    val found = shown
    LaunchedEffect(found) {
        if (!jump || results == SearchResult.Searching) return@LaunchedEffect
        jump = false
        if (found is SearchResult.SuccessSeerr && found.items.isNotEmpty()) {
            repeat(10) {
                delay(30)
                if (resultsArea.tryRequestFocus()) return@LaunchedEffect
            }
        }
    }

    header(atTop || !inResults)
    Row(
        horizontalArrangement = Arrangement.spacedBy(RedesignTokens.KeyGap),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(horizontal = LocalStartMargin.current).padding(top = 12.dp, bottom = 8.dp),
    ) {
        if (prefs.showVoiceSearchButton && viewModel.voiceInputManager.isAvailable) {
            VoiceKey(
                voice = viewModel.voiceInputManager,
                onResult = {
                    query = it
                    searchNow(it)
                },
            )
        }
        SearchField(
            value = query,
            onValueChange = { query = it },
            onSearch = { searchNow(query) },
            modifier = Modifier.weight(1f).focusRequester(field),
        )
    }
    Box(
        Modifier
            .weight(1f)
            .fillMaxWidth()
            .onFocusChanged {
                inResults = it.hasFocus
                onBelow(it.hasFocus)
            }.focusRequester(resultsArea)
            .focusGroup(),
    ) {
        when (found) {
            SearchResult.NoQuery, SearchResult.Searching -> {}

            is SearchResult.Error -> {
                Message(found.ex.localizedMessage ?: stringResource(R.string.error), error = true)
            }

            is SearchResult.SuccessSeerr -> {
                DiscoverGrid(
                    state = remember(found) { DataLoadingState.Success(found.items as List<DiscoverItem?>) },
                    toTitle = { it },
                    emptyText = stringResource(R.string.no_results),
                    // The focus is in the field while searching
                    emptyFocus = field,
                    onClick = {
                        fromResults = true
                        viewModel.navigationManager.navigateTo(it.destination)
                    },
                    onAtTop = { atTop = it },
                    takeFocusAtStart = fromResults,
                )
            }

            is SearchResult.Success -> {}
        }
        if (results == SearchResult.Searching) {
            PlayerSpinner(Modifier.align(Alignment.Center).testTag("discover_searching"))
        }
    }
}
