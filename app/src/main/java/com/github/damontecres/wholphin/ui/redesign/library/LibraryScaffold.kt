package com.github.damontecres.wholphin.ui.redesign.library

/*
 * Wholphin-Personal redesign: a library page. The section's name, the tabs with the state & the keys
 * on their line, then the grid. The header hides while the focus is down in the grid, as in the app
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.nativeKeyCode
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.tv.material3.LocalTextStyle
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.preferences.UserPreferences
import com.github.damontecres.wholphin.ui.components.ContextMenuUtils
import com.github.damontecres.wholphin.ui.data.getStringRes
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import com.github.damontecres.wholphin.ui.redesign.ActionKey
import com.github.damontecres.wholphin.ui.redesign.ActionKeys
import com.github.damontecres.wholphin.ui.redesign.LocalMainMenu
import com.github.damontecres.wholphin.ui.redesign.RedesignTokens
import com.github.damontecres.wholphin.ui.redesign.SectionName
import com.github.damontecres.wholphin.ui.redesign.SectionNamePadding
import com.github.damontecres.wholphin.ui.redesign.TabPadding
import com.github.damontecres.wholphin.ui.tryRequestFocus
import com.github.damontecres.wholphin.util.DataLoadingState
import kotlinx.coroutines.delay
import org.jellyfin.sdk.model.api.ItemSortBy

private val SideRoom = 16.dp
private val RowGap = 12.dp

/** Around the tabs, so the first name lines up with the title */
internal val TabMargin = 4.dp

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
    tabLabels: List<String> = emptyList(),
    emptyFocus: FocusRequester? = null,
    headerVisible: Boolean = true,
    /** A page the menu opens: its name opens the menu */
    section: Boolean = false,
    menu: @Composable (ContextMenuUtils) -> Unit = ShowContextMenu,
    content: @Composable () -> Unit = {},
) {
    val focus = remember { LibraryFocus() }
    var panel by rememberSaveable(model?.key) { mutableStateOf<LibraryPanel?>(null) }
    var atTop by rememberSaveable(model?.key) { mutableStateOf(true) }
    var gridFocused by remember { mutableStateOf(false) }
    val left = remember { LeftPress() }
    val towardsStart = if (LocalLayoutDirection.current == LayoutDirection.Rtl) Key.DirectionRight else Key.DirectionLeft
    var clickedSurprise by rememberSaveable { mutableStateOf(false) }
    var panelTop by remember { mutableIntStateOf(0) }
    // How far the last key ends from the edge of the screen: the panels end there too
    var panelEnd by remember { mutableIntStateOf(0) }
    val rightToLeft = LocalLayoutDirection.current == LayoutDirection.Rtl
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

    Column(
        modifier
            .fillMaxSize()
            // A held left which closed a panel stops at the key which had opened it
            .onPreviewKeyEvent { it.key == towardsStart && left.isSpent(it) },
    ) {
        // Above the grid: the label of a focused key hangs below it
        AnimatedVisibility(showHeader, Modifier.zIndex(1f), enter = expandVertically(), exit = shrinkVertically()) {
            Column(Modifier.fillMaxWidth().padding(top = PlayerTheme.TopPadding - 8.dp)) {
                if (section && title != null && LocalMainMenu.current != null) {
                    LibrarySectionName(title, line, canFocus = { !belowFocused })
                } else {
                    Text(
                        text = title.orEmpty(),
                        color = PlayerTheme.Content,
                        fontSize = PlayerTheme.TitleSize,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = SideRoom).testTag("library_title"),
                    )
                }
                val keys =
                    model?.let {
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
                    }
                BoxWithConstraints(
                    Modifier
                        .fillMaxWidth()
                        .padding(start = if (tabs == null) SideRoom else 0.dp, end = SideRoom, top = 8.dp)
                        .height(PlayerTheme.CapsuleHeight)
                        .focusRequester(line)
                        // Kept for coming down from the name
                        .focusProperties { onExit = { line.saveFocusedChild() } }
                        .focusGroup()
                        .onGloballyPositioned {
                            panelTop = (it.positionInWindow().y + it.size.height).toInt()
                        },
                ) {
                    val room = maxWidth
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(RowGap),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        Box(Modifier.weight(1f)) { tabs?.invoke() }
                        if (model != null && keys != null) {
                            val keysWidth = RedesignTokens.KeyWidth * keys.size + RedesignTokens.KeyGap * (keys.size - 1)
                            // The tabs are whole: the state takes what they & the keys leave
                            LibraryState(model, count, room - libraryTabsWidth(tabLabels) - keysWidth - RowGap * 2)
                            ActionKeys(
                                keys,
                                Modifier.onGloballyPositioned {
                                    val start = it.positionInWindow().x
                                    val screen = it.findRootCoordinates().size.width
                                    panelEnd = if (rightToLeft) start.toInt() else screen - (start + it.size.width).toInt()
                                },
                            )
                        }
                    }
                }
            }
        }
        Box(Modifier.weight(1f).fillMaxWidth().onFocusChanged { belowFocused = it.hasFocus }) {
            if (model == null) {
                content()
            } else {
                key(model.key) {
                    LibraryBody(
                        preferences = preferences,
                        model = model,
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
        val top = with(density) { panelTop.toDp() } + PlayerTheme.PanelGap
        val end = with(density) { panelEnd.toDp() }
        val state = model.state
        when (panel) {
            LibraryPanel.FILTER -> {
                FilterPanel(
                    left = left,
                    top = top,
                    end = end,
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
                    end = end,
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
                    end = end,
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
 * [SectionName] where the title was: it takes the same room, so the grid does not move, and its icon
 * is on the page's margin. Down goes back to what had the focus on the line below
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun LibrarySectionName(
    title: String,
    line: FocusRequester,
    canFocus: () -> Boolean,
) {
    val measurer = rememberTextMeasurer()
    val style = LocalTextStyle.current.merge(fontSize = PlayerTheme.TitleSize, fontWeight = FontWeight.SemiBold)
    val height = remember(style, measurer) { measurer.measure(title, style, maxLines = 1).size.height }
    SectionName(
        title,
        Modifier
            .padding(start = SideRoom - SectionNamePadding)
            .layout { measurable, constraints ->
                val name = measurable.measure(constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity))
                layout(name.width, height) { name.place(0, (height - name.height) / 2) }
            }.focusProperties { this.canFocus = canFocus() }
            .onPreviewKeyEvent {
                if (it.key != Key.DirectionDown) return@onPreviewKeyEvent false
                if (it.type == KeyEventType.KeyDown && !line.restoreFocusedChild()) line.tryRequestFocus()
                true
            }.testTag("library_title"),
    )
}

/** The width the tabs need to show every one of them, as FocusTabs lays them out */
@Composable
private fun libraryTabsWidth(labels: List<String>): Dp {
    if (labels.isEmpty()) return 0.dp
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val style = LocalTextStyle.current.merge(fontSize = PlayerTheme.CaptionSize, fontWeight = FontWeight.SemiBold)
    return remember(labels, density, style) {
        with(density) {
            var width = TabMargin * 2 + TabGap * (labels.size - 1)
            // A dp more for each, for the rounding to pixels
            labels.forEach {
                width += measurer
                    .measure(it, style)
                    .size.width
                    .toDp() + TabPadding * 2 + 1.dp
            }
            width
        }
    }
}

/**
 * The order, how many filters and how many titles, such as "↑ Release date · 2 filters · 214 movies".
 * When [room] is not enough the number goes first, then the filters: the order stays
 */
@Composable
private fun LibraryState(
    model: LibraryModel,
    size: Int?,
    room: Dp,
) {
    val state = model.state
    val sort =
        state.sortAndDirection
            .takeIf { it.sort != ItemSortBy.DEFAULT && model.sortOptions.isNotEmpty() }
            ?.let { listOfNotNull(it.arrow(), stringResource(getStringRes(it.sort))).joinToString(" ") }
    val filterCount = state.filter.countFilters(model.filterOptions)
    val filters = if (filterCount > 0) pluralStringResource(R.plurals.personal_count_filters, filterCount, filterCount) else null
    val count = size?.let { pluralStringResource(model.countPlural, it, it) }
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val style = LocalTextStyle.current.merge(fontSize = PlayerTheme.CaptionSize)
    val text =
        remember(sort, filters, count, room, density, style) {
            val roomPx = with(density) { room.roundToPx() }
            val shorter =
                listOf(listOfNotNull(sort, filters, count), listOfNotNull(sort, filters), listOfNotNull(sort))
                    .map { it.joinToString(" · ") }
            shorter.firstOrNull { measurer.measure(it, style, maxLines = 1).size.width <= roomPx } ?: shorter.last()
        }
    Text(
        text = text,
        color = PlayerTheme.ContentMuted,
        fontSize = PlayerTheme.CaptionSize,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.widthIn(max = room.coerceAtLeast(0.dp)).testTag("library_state"),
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

    // With a panel open the key has no label: the panel has its title
    @Composable
    fun label(id: Int) = if (openPanel == null) stringResource(id) else ""
    return listOfNotNull(
        ActionKey(
            icon = R.drawable.personal_ic_sort,
            label = label(R.string.personal_key_sort),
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
            label = label(R.string.personal_key_filter),
            testTag = "key_filter",
            modifier =
                Modifier
                    .focusRequester(focus.filter)
                    .onHoldOk(heldFilter) {
                        if (model.hasChosenFilters()) model.actions.onFilterChange(model.clearedFilter(), model.recursive)
                    },
            active = state.filter.countFilters(model.filterOptions) > 0,
            open = openPanel == LibraryPanel.FILTER,
            onClick = { onPanel(LibraryPanel.FILTER) },
        ).takeIf { model.filterOptions.isNotEmpty() },
        ActionKey(
            icon = R.drawable.personal_ic_view,
            label = label(R.string.personal_key_view),
            testTag = "key_view",
            modifier = Modifier.focusRequester(focus.view),
            open = openPanel == LibraryPanel.VIEW,
            onClick = { onPanel(LibraryPanel.VIEW) },
        ),
        ActionKey(
            icon = R.drawable.personal_ic_play_all,
            label = label(R.string.personal_key_play_all),
            testTag = "key_play_all",
            modifier = Modifier.focusRequester(focus.playAll),
            onClick = { if (ready) play(false) },
        ).takeIf { model.playEnabled && hasItems },
        ActionKey(
            icon = R.drawable.personal_ic_shuffle,
            label = label(R.string.personal_key_shuffle),
            testTag = "key_shuffle",
            modifier = Modifier.focusRequester(focus.shuffle),
            onClick = { if (ready) play(true) },
        ).takeIf { model.playEnabled && hasItems },
        ActionKey(
            icon = R.drawable.personal_ic_surprise,
            label = label(R.string.personal_key_surprise),
            testTag = "key_surprise",
            modifier = Modifier.focusRequester(focus.surprise),
            onClick = { if (ready) onSurprise() },
        ).takeIf { hasItems },
    )
}
