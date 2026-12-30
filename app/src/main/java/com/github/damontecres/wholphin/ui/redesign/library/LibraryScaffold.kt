package com.github.damontecres.wholphin.ui.redesign.library

/*
 * Wholphin-Personal redesign: a library page. The section's name with the state beside it, the tabs &
 * the keys on a line under it, then the grid. The header hides while the focus is down in the grid, as in the app
 */

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.tv.material3.LocalTextStyle
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.preferences.UserPreferences
import com.github.damontecres.wholphin.ui.components.ContextMenuUtils
import com.github.damontecres.wholphin.ui.data.SortAndDirection
import com.github.damontecres.wholphin.ui.data.getStringRes
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import com.github.damontecres.wholphin.ui.redesign.ActionKey
import com.github.damontecres.wholphin.ui.redesign.AppText
import com.github.damontecres.wholphin.ui.redesign.DATA_SEPARATOR
import com.github.damontecres.wholphin.ui.redesign.LocalClearBackdrop
import com.github.damontecres.wholphin.ui.redesign.LocalMainMenu
import com.github.damontecres.wholphin.ui.redesign.NamedKeys
import com.github.damontecres.wholphin.ui.redesign.PageVeil
import com.github.damontecres.wholphin.ui.redesign.PlayerKeyHeight
import com.github.damontecres.wholphin.ui.redesign.PlayerKeyWidth
import com.github.damontecres.wholphin.ui.redesign.SectionName
import com.github.damontecres.wholphin.ui.redesign.SectionNamePadding
import com.github.damontecres.wholphin.ui.redesign.TabPadding
import com.github.damontecres.wholphin.ui.redesign.pageVeil
import com.github.damontecres.wholphin.ui.tryRequestFocus
import com.github.damontecres.wholphin.util.DataLoadingState
import kotlinx.coroutines.delay
import org.jellyfin.sdk.model.api.ItemSortBy

/** What a library page leaves at its sides: it has the whole screen */
internal val SideRoom = PlayerTheme.ScreenPadding
internal val HeaderTop = 14.dp
internal val StateLineGap = 4.dp

/** From the top of the header to the line of the tabs & keys, whose middle is as low as the tabs' */
internal val SecondLine = 41.dp

/** Under the line of the tabs & keys */
private val UnderLines = 5.dp

/** Between the name & the state */
private val NameGap = 12.dp

private val NameMaxWidth = 480.dp

/** What a key has at each side of its name, as NamedKey */
private val KeyNamePadding = 8.dp

/** Under the line of the tabs */
internal val PanelGap = 6.dp

/** Around the tabs, so the first name lines up with the title */
internal val TabMargin = SideRoom - TabPadding

// As in FocusTabs
private val TabGap = 8.dp

/** Where the focus is on a library page, kept when coming back from a title */
internal class LibraryFocus {
    val filter = FocusRequester()
    val sort = FocusRequester()
    val view = FocusRequester()
    val playAll = FocusRequester()
    val shuffle = FocusRequester()
    val surprise = FocusRequester()

    /** The name of the section, and what is under the header */
    val name = FocusRequester()
    val content = FocusRequester()
}

/** How many titles the last results had, told while the next ones are loading */
private class LastCount {
    var value: Int? = null
}

/** Holding OK on the key does [onLongPress] instead of its action */
internal fun Modifier.onHoldOk(
    held: androidx.compose.runtime.MutableState<Boolean>,
    onLongPress: () -> Unit,
): Modifier =
    semantics {
        // Told as any long press, for ☰
        onLongClick {
            onLongPress()
            true
        }
    }.onPreviewKeyEvent {
        if (it.key != Key.DirectionCenter && it.key != Key.Enter && it.key != Key.NumPadEnter) return@onPreviewKeyEvent false
        when {
            it.type == KeyEventType.KeyDown && it.nativeKeyEvent.repeatCount == 1 -> {
                held.value = true
                onLongPress()
                true
            }

            it.type == KeyEventType.KeyDown -> {
                if (it.nativeKeyEvent.repeatCount == 0) held.value = false
                held.value
            }

            // The release of a held OK must not open the panel
            else -> {
                val wasHeld = held.value
                held.value = false
                wasHeld
            }
        }
    }

private val ArrowKeys = setOf(Key.DirectionUp, Key.DirectionDown, Key.DirectionLeft, Key.DirectionRight)

private class UserMoves {
    var pressed = false
    var hadFocus: Boolean? = null
}

/**
 * @param title the name of the section
 * @param tabs the tabs of the page, at the start of the keys' line
 * @param model the grid of the chosen tab, null for the tabs which have their own content
 * @param emptyFocus where the focus goes when a grid has nothing, the chosen tab if there are tabs
 * @param headerVisible whether to show the header over [content], for the tabs without a [model]
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun LibraryScaffold(
    preferences: UserPreferences,
    title: String?,
    model: LibraryModel?,
    modifier: Modifier = Modifier,
    tabs: (@Composable () -> Unit)? = null,
    emptyFocus: FocusRequester? = null,
    headerVisible: Boolean = true,
    /** A page the menu opens: its name opens the menu */
    section: Boolean = false,
    /** Over the image behind the page: a tab made of rows has the Home's one */
    veil: PageVeil = PageVeil.Page,
    menu: @Composable (ContextMenuUtils) -> Unit = ShowContextMenu,
    /** For a tab without a grid: what stands beside the name */
    ownState: (@Composable () -> Unit)? = null,
    /** For a tab without a grid: the keys of the page */
    ownKeys: (@Composable (LibraryFocus) -> List<ActionKey>)? = null,
    content: @Composable () -> Unit = {},
) {
    val focus = remember { LibraryFocus() }
    // Wholphin-Personal: what the user did since the grid began to wait for its titles
    val moves = remember(model?.key) { UserMoves() }
    var panel by rememberSaveable(model?.key) { mutableStateOf<LibraryPanel?>(null) }
    var atTop by rememberSaveable(model?.key) { mutableStateOf(true) }
    var gridFocused by remember { mutableStateOf(false) }
    val left = remember { LeftPress() }
    val towardsStart = if (LocalLayoutDirection.current == LayoutDirection.Rtl) Key.DirectionRight else Key.DirectionLeft
    var clickedSurprise by rememberSaveable { mutableStateOf(false) }
    var panelTop by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val showHeader =
        if (model == null) {
            headerVisible
        } else {
            panel != null || !gridFocused || atTop
        }

    // Closing a panel goes back to the key which opened it, whatever the grid is doing
    var opened by remember { mutableStateOf<LibraryPanel?>(null) }
    LaunchedEffect(panel) {
        val closed = opened
        opened = panel
        if (panel == null && closed != null) {
            val requester =
                when (closed) {
                    LibraryPanel.FILTER -> focus.filter
                    LibraryPanel.SORT -> focus.sort
                    LibraryPanel.VIEW -> focus.view
                }
            repeat(3) {
                requester.tryRequestFocus()
                delay(50)
            }
        }
    }

    // Changing order or filters empties the results for a moment: the keys & the number stay
    val last = remember(model?.key) { LastCount() }
    val count =
        when (val items = model?.state?.items) {
            is DataLoadingState.Success -> items.data.size
            is DataLoadingState.Error -> null
            else -> last.value
        }
    last.value = count

    // The name can be reached from the line of the tabs & keys only, so up from a grid stops there
    var belowFocused by remember { mutableStateOf(false) }
    val line = remember { FocusRequester() }

    // What the page before showed must not stay: on entering, on coming back, and once more when it
    // has gone, as it can ask again on its way out. The rows of the Home look have their own images
    val noCardImage = model?.let { !it.state.viewOptions.showBackdrop } ?: (veil != PageVeil.Home)
    if (noCardImage) {
        val clearBackdrop = LocalClearBackdrop.current
        LifecycleResumeEffect(model?.key) {
            clearBackdrop()
            onPauseOrDispose {}
        }
        LaunchedEffect(model?.key) { clearBackdrop() }
    }

    Column(
        modifier
            .fillMaxSize()
            .pageVeil(veil)
            // A held left which closed a panel stops at the key which had opened it
            .onPreviewKeyEvent {
                if (it.type == KeyEventType.KeyDown && it.key in ArrowKeys) moves.pressed = true
                it.key == towardsStart && left.isSpent(it)
            }
            // With no focus anywhere the first arrow does not reach the page: the focus coming does
            .onFocusChanged {
                if (it.hasFocus && moves.hadFocus == false) moves.pressed = true
                if (moves.hadFocus == null) moves.hadFocus = it.hasFocus
            },
    ) {
        AnimatedVisibility(showHeader, enter = expandVertically(), exit = shrinkVertically()) {
            val named = section && title != null && LocalMainMenu.current != null
            val keys =
                model
                    ?.let {
                        libraryKeys(
                            model = it,
                            focus = focus,
                            onPanel = { opening -> panel = opening },
                            openPanel = panel,
                            count = count,
                            onSurprise = {
                                clickedSurprise = true
                                it.actions.onClickRandom()
                            },
                        )
                    } ?: ownKeys?.invoke(focus).orEmpty()
            LibraryHeader(
                title = title.orEmpty(),
                named = named,
                keys = keys,
                focus = focus,
                canReachName = { !belowFocused },
                line = line,
                tabs = tabs,
                tabFocus = emptyFocus,
                state = model?.let { { room -> LibraryState(it, count, room) } } ?: ownState?.let { own -> { _ -> own() } },
                onBottom = { panelTop = it },
            )
        }
        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .focusRequester(focus.content)
                .onFocusChanged { belowFocused = it.hasFocus },
        ) {
            if (model == null) {
                content()
            } else {
                key(model.key) {
                    LibraryBody(
                        preferences = preferences,
                        model = model,
                        userMoved = { moves.pressed },
                        panelOpen = panel != null,
                        emptyFocus = emptyFocus ?: focus.filter.takeIf { model.filterOptions.isNotEmpty() } ?: focus.view,
                        surpriseFocus = focus.surprise.takeIf { clickedSurprise },
                        onSurpriseFocused = { clickedSurprise = false },
                        onAtTop = { atTop = it },
                        modifier = Modifier.fillMaxSize().onFocusChanged { gridFocused = it.hasFocus },
                        menu = menu,
                    )
                }
            }
        }
    }
    if (model != null) {
        val top = with(density) { panelTop.toDp() } + PanelGap
        val state = model.state
        when (panel) {
            LibraryPanel.FILTER -> {
                FilterPanel(
                    left = left,
                    top = top,
                    filterOptions = model.filterOptions,
                    current = state.filter,
                    cleared = model.clearedFilter(),
                    values = model.actions::getFilterOptionValues,
                    onChange = { model.actions.onFilterChange(it, model.recursive) },
                    onDismissRequest = { panel = null },
                )
            }

            LibraryPanel.SORT -> {
                SortPanel(
                    left = left,
                    top = top,
                    sortOptions = model.sortOptions,
                    current = state.sortAndDirection,
                    onChange = { model.actions.onSortChange(it, model.recursive, state.filter) },
                    onDismissRequest = { panel = null },
                )
            }

            LibraryPanel.VIEW -> {
                ViewPanel(
                    left = left,
                    top = top,
                    viewOptions = state.viewOptions,
                    defaultViewOptions = model.defaultViewOptions,
                    showArtistSource = state.filter.override == com.github.damontecres.wholphin.data.model.GetItemsFilterOverride.ARTIST,
                    onChange = model.actions::saveViewOptions,
                    onDismissRequest = { panel = null },
                )
            }

            null -> {}
        }
    }
}

/**
 * The name & the state of the contents on a line, the tabs & the keys under it. The names of the keys end
 * where the last card does
 *
 * @param named whether the title is the name of a section, which opens the menu
 * @param tabFocus the chosen tab, before the first key
 * @param state how the contents are, given the room it has
 * @param onBottom where it ends in the window, in pixels: panels open below
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun LibraryHeader(
    title: String,
    named: Boolean,
    keys: List<ActionKey>,
    focus: LibraryFocus,
    canReachName: () -> Boolean,
    line: FocusRequester,
    tabs: (@Composable () -> Unit)?,
    tabFocus: FocusRequester?,
    state: (@Composable (room: Dp) -> Unit)?,
    onBottom: (Int) -> Unit,
) {
    val towardsEnd = if (LocalLayoutDirection.current == LayoutDirection.Rtl) FocusDirection.Left else FocusDirection.Right
    // What is beside & around the keys is not where the system would look for it
    val placedKeys =
        keys.mapIndexed { index, key ->
            key.copy(
                modifier =
                    Modifier
                        .focusProperties {
                            down = focus.content
                            if (named) up = focus.name
                            if (index == 0 && tabs != null && tabFocus != null) start = tabFocus
                            // The letters are past the last one
                            if (index == keys.lastIndex) end = FocusRequester.Cancel
                        }.then(key.modifier),
            )
        }
    val two = tabs != null || placedKeys.isNotEmpty()
    Box(
        Modifier
            .fillMaxWidth()
            .padding(top = HeaderTop)
            .height(if (two) SecondLine + PlayerKeyHeight + UnderLines else PlayerKeyHeight)
            .testTag("library_header"),
    ) {
        Box(Modifier.fillMaxWidth().height(PlayerKeyHeight), contentAlignment = Alignment.CenterStart) {
            // The name & what is beside it stand on the same line of writing
            Row(Modifier.fillMaxWidth().padding(end = SideRoom)) {
                if (named) {
                    // The key is inside a box of its own, which is what the row lines up
                    Box(Modifier.alignByBaseline()) {
                        LibrarySectionName(title, line, Modifier.focusRequester(focus.name), canFocus = canReachName)
                    }
                } else {
                    Text(
                        text = title,
                        color = PlayerTheme.Content,
                        fontSize = AppText.Heading,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier =
                            Modifier
                                .alignByBaseline()
                                .padding(start = SideRoom)
                                .widthIn(max = NameMaxWidth)
                                .testTag("library_title"),
                    )
                }
                if (state != null) {
                    // The name is whole: the state takes what it leaves. The key around a name has its own room
                    val gap = if (named) NameGap - SectionNamePadding else NameGap
                    BoxWithConstraints(Modifier.weight(1f).alignByBaseline().padding(start = gap)) { state(maxWidth) }
                }
            }
        }
        if (two) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End,
                modifier =
                    Modifier
                        .padding(top = SecondLine)
                        .fillMaxWidth()
                        .height(PlayerKeyHeight)
                        .focusRequester(line)
                        // Kept for coming down from the name
                        .focusProperties { onExit = { line.saveFocusedChild() } }
                        .focusGroup()
                        .onGloballyPositioned { onBottom((it.positionInWindow().y + it.size.height).toInt()) },
            ) {
                if (tabs != null) {
                    // The keys are whole: with no room for all, the tabs scroll
                    Box(
                        Modifier
                            .weight(1f)
                            .focusProperties {
                                onExit = {
                                    when (requestedFocusDirection) {
                                        towardsEnd -> {
                                            if (keys.isNotEmpty()) firstKey(keys, focus)?.requestFocus()
                                        }

                                        FocusDirection.Up -> {
                                            if (named) focus.name.requestFocus()
                                        }

                                        else -> {}
                                    }
                                }
                            }.focusGroup(),
                    ) { tabs() }
                }
                if (placedKeys.isNotEmpty()) {
                    NamedKeys(
                        placedKeys,
                        modifier = Modifier.padding(end = keysEnd(keys.last().label)),
                        height = PlayerKeyHeight,
                    )
                }
            }
        }
    }
}

/** How far from the side the last key stops, so that its name ends on [SideRoom] */
@Composable
private fun keysEnd(last: String): Dp {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val style = LocalTextStyle.current.merge(fontSize = AppText.Note, fontWeight = FontWeight.Medium)
    val name =
        remember(last, style, density) {
            with(density) {
                measurer
                    .measure(last, style)
                    .size.width
                    .toDp()
            }
        }
    // A short name stands in the middle of the least width of a key
    return SideRoom - maxOf(KeyNamePadding, (PlayerKeyWidth - name) / 2)
}

/**
 * [SectionName] on the page's margin. Down goes back to what had the focus on the line below
 */
@Composable
private fun LibrarySectionName(
    title: String,
    line: FocusRequester,
    modifier: Modifier = Modifier,
    canFocus: () -> Boolean,
) {
    SectionName(
        title,
        modifier
            .padding(start = SideRoom - SectionNamePadding)
            .widthIn(max = NameMaxWidth)
            .focusProperties { this.canFocus = canFocus() }
            .onPreviewKeyEvent {
                if (it.key != Key.DirectionDown) return@onPreviewKeyEvent false
                if (it.type == KeyEventType.KeyDown && !line.restoreFocusedChild()) line.tryRequestFocus()
                true
            }.testTag("library_title"),
        fontSize = AppText.Heading,
    )
}

/** The first of the keys on screen: which ones there are depends on the page */
private fun firstKey(
    keys: List<ActionKey>,
    focus: LibraryFocus,
): FocusRequester? =
    when (keys.firstOrNull()?.testTag) {
        "key_sort" -> focus.sort
        "key_filter" -> focus.filter
        "key_view" -> focus.view
        else -> null
    }

/** Such as "Name ↑". The order of the server has a name only where the user made it, in a playlist */
@Composable
internal fun SortAndDirection.inWords(ownOrder: Boolean = false): String? =
    if (sort == ItemSortBy.DEFAULT) {
        stringResource(R.string.personal_order_playlist).takeIf { ownOrder }
    } else {
        listOfNotNull(stringResource(getStringRes(sort)), arrow()).joinToString(" ")
    }

/**
 * How many titles, their order & the chosen filters in words, such as "12 movies · Name ↑ · Drama, Not
 * watched". When [room] is not enough the filters become a number, then the count goes: that there are
 * filters & the order stay
 */
@Composable
internal fun LibraryState(
    model: LibraryModel,
    size: Int?,
    room: Dp,
) {
    val state = model.state
    StateLine(
        count = size?.let { pluralStringResource(model.countPlural, it, it) },
        sort = state.sortAndDirection.takeIf { model.sortOptions.isNotEmpty() }?.inWords(ownOrder = model.list != null),
        filterCount = state.filter.countFilters(model.filterOptions),
        filters = chosenFilters(model.filterOptions, state.filter, model.actions::getFilterOptionValues),
        room = room,
    )
}

@Composable
internal fun StateLine(
    count: String?,
    sort: String?,
    filterCount: Int,
    filters: String?,
    room: Dp,
    modifier: Modifier = Modifier,
) {
    val number = if (filterCount > 0) pluralStringResource(R.plurals.personal_count_filters, filterCount, filterCount) else null
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val style = LocalTextStyle.current.merge(fontSize = AppText.Note, lineHeight = AppText.NoteLine)
    val text =
        remember(sort, filters, number, count, room, density, style) {
            val roomPx = with(density) { room.roundToPx() }

            fun line(
                vararg quiet: String?,
                chosen: String?,
            ) = buildAnnotatedString {
                append(quiet.filterNotNull().joinToString(DATA_SEPARATOR))
                if (chosen != null) {
                    if (length > 0) append(DATA_SEPARATOR)
                    withStyle(SpanStyle(color = PlayerTheme.Content, fontWeight = FontWeight.SemiBold)) { append(chosen) }
                }
            }
            val shorter =
                listOf(line(count, sort, chosen = filters ?: number), line(count, sort, chosen = number), line(sort, chosen = number))
            shorter.firstOrNull { measurer.measure(it, style, maxLines = 1).size.width <= roomPx } ?: shorter.last()
        }
    Text(
        text = text,
        color = PlayerTheme.ContentMuted,
        fontSize = AppText.Note,
        lineHeight = AppText.NoteLine,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier.widthIn(max = room.coerceAtLeast(0.dp)).testTag("library_state"),
    )
}

@Composable
private fun libraryKeys(
    model: LibraryModel,
    focus: LibraryFocus,
    openPanel: LibraryPanel?,
    count: Int?,
    onPanel: (LibraryPanel) -> Unit,
    onSurprise: () -> Unit,
): List<ActionKey> {
    val state = model.state
    val hasItems = count != null && count > 0
    // While loading, a press would act on the old results with the new order: it is ignored
    val ready = state.items is DataLoadingState.Success
    val held = remember { mutableStateOf(false) }
    val heldFilter = remember { mutableStateOf(false) }
    val play = model.playAll ?: playAllAction(model)

    return listOfNotNull(
        ActionKey(
            icon = R.drawable.personal_ic_sort,
            label = stringResource(R.string.personal_key_sort),
            testTag = "key_sort",
            modifier =
                Modifier
                    .focusRequester(focus.sort)
                    .onHoldOk(held) {
                        model.actions.onSortChange(state.sortAndDirection.flip(), model.recursive, state.filter)
                    },
            open = openPanel == LibraryPanel.SORT,
            onClick = { onPanel(LibraryPanel.SORT) },
        ).takeIf { model.sortOptions.isNotEmpty() },
        ActionKey(
            icon = R.drawable.personal_ic_filter,
            label = stringResource(R.string.personal_key_filter),
            testTag = "key_filter",
            modifier =
                Modifier
                    .focusRequester(focus.filter)
                    .onHoldOk(heldFilter) {
                        if (model.hasChosenFilters()) model.actions.onFilterChange(model.clearedFilter(), model.recursive)
                    },
            active = state.filter.countFilters(model.filterOptions) > 0,
            activeIcon = R.drawable.personal_ic_filter_filled,
            open = openPanel == LibraryPanel.FILTER,
            onClick = { onPanel(LibraryPanel.FILTER) },
        ).takeIf { model.filterOptions.isNotEmpty() },
        ActionKey(
            icon = R.drawable.personal_ic_view,
            label = stringResource(R.string.personal_key_view),
            testTag = "key_view",
            modifier = Modifier.focusRequester(focus.view),
            open = openPanel == LibraryPanel.VIEW,
            onClick = { onPanel(LibraryPanel.VIEW) },
        ),
        ActionKey(
            icon = R.drawable.personal_ic_play_all,
            label = stringResource(R.string.personal_key_play_all),
            testTag = "key_play_all",
            modifier = Modifier.focusRequester(focus.playAll),
            onClick = { if (ready) play(false) },
        ).takeIf { model.playEnabled && hasItems },
        ActionKey(
            icon = R.drawable.personal_ic_shuffle,
            label = stringResource(R.string.personal_key_shuffle),
            testTag = "key_shuffle",
            modifier = Modifier.focusRequester(focus.shuffle),
            onClick = { if (ready) play(true) },
        ).takeIf { model.playEnabled && hasItems },
        ActionKey(
            icon = R.drawable.personal_ic_surprise,
            label = stringResource(R.string.personal_key_surprise),
            testTag = "key_surprise",
            modifier = Modifier.focusRequester(focus.surprise),
            onClick = { if (ready) onSurprise() },
        ).takeIf { hasItems },
    )
}
