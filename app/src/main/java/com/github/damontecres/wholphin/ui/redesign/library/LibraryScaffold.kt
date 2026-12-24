package com.github.damontecres.wholphin.ui.redesign.library

/*
 * Wholphin-Personal redesign: a library page. The section's name, the tabs with the state & the keys
 * on their line, then the grid. The header hides while the focus is down in the grid, as in the app
 */

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.nativeKeyCode
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.preferences.UserPreferences
import com.github.damontecres.wholphin.ui.components.ContextMenuUtils
import com.github.damontecres.wholphin.ui.data.getStringRes
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import com.github.damontecres.wholphin.ui.redesign.ActionKey
import com.github.damontecres.wholphin.ui.redesign.ActionKeys
import com.github.damontecres.wholphin.ui.tryRequestFocus
import com.github.damontecres.wholphin.util.DataLoadingState
import kotlinx.coroutines.delay
import org.jellyfin.sdk.model.api.ItemSortBy

private val SideRoom = 16.dp

/** Where the focus is on a library page, kept when coming back from a title */
internal class LibraryFocus {
    val filter = FocusRequester()
    val sort = FocusRequester()
    val view = FocusRequester()
    val playAll = FocusRequester()
    val shuffle = FocusRequester()
    val surprise = FocusRequester()
}

/** Holding OK on the key does [onLongPress] instead of its action */
private fun Modifier.onHoldOk(
    held: androidx.compose.runtime.MutableState<Boolean>,
    onLongPress: () -> Unit,
): Modifier =
    onPreviewKeyEvent {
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
@Composable
internal fun LibraryScaffold(
    preferences: UserPreferences,
    title: String?,
    model: LibraryModel?,
    modifier: Modifier = Modifier,
    tabs: (@Composable () -> Unit)? = null,
    emptyFocus: FocusRequester? = null,
    headerVisible: Boolean = true,
    menu: @Composable (ContextMenuUtils) -> Unit = ShowContextMenu,
    content: @Composable () -> Unit = {},
) {
    val focus = remember { LibraryFocus() }
    var panel by rememberSaveable(model?.key) { mutableStateOf<LibraryPanel?>(null) }
    var atTop by rememberSaveable(model?.key) { mutableStateOf(true) }
    var gridFocused by remember { mutableStateOf(false) }
    var clickedSurprise by rememberSaveable { mutableStateOf(false) }
    var panelTop by remember { mutableStateOf(0) }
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

    Column(modifier.fillMaxSize()) {
        // Above the grid: the label of a focused key hangs below it
        AnimatedVisibility(showHeader, Modifier.zIndex(1f), enter = expandVertically(), exit = shrinkVertically()) {
            Column(Modifier.fillMaxWidth().padding(top = PlayerTheme.TopPadding - 8.dp)) {
                Text(
                    text = title.orEmpty(),
                    color = PlayerTheme.Content,
                    fontSize = PlayerTheme.TitleSize,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = SideRoom).testTag("library_title"),
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(start = if (tabs == null) SideRoom else 0.dp, end = SideRoom, top = 8.dp)
                            .height(PlayerTheme.CapsuleHeight)
                            .onGloballyPositioned {
                                panelTop = (it.positionInWindow().y + it.size.height).toInt()
                            },
                ) {
                    Box(Modifier.weight(1f)) { tabs?.invoke() }
                    if (model != null) {
                        LibraryState(model)
                        LibraryKeys(
                            model = model,
                            focus = focus,
                            onPanel = { panel = it },
                            openPanel = panel,
                            onSurprise = {
                                clickedSurprise = true
                                model.actions.onClickRandom()
                            },
                        )
                    }
                }
            }
        }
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
    if (model != null) {
        val top = with(density) { panelTop.toDp() } + PlayerTheme.PanelGap
        val state = model.state
        when (panel) {
            LibraryPanel.FILTER -> {
                FilterPanel(
                    top = top,
                    filterOptions = model.filterOptions,
                    current = state.filter,
                    values = model.actions::getFilterOptionValues,
                    onChange = { model.actions.onFilterChange(it, model.recursive) },
                    onDismissRequest = { panel = null },
                )
            }

            LibraryPanel.SORT -> {
                SortPanel(
                    top = top,
                    sortOptions = model.sortOptions,
                    current = state.sortAndDirection,
                    onChange = { model.actions.onSortChange(it, model.recursive, state.filter) },
                    onDismissRequest = { panel = null },
                )
            }

            LibraryPanel.VIEW -> {
                ViewPanel(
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

/** The order, how many filters and how many titles, such as "↑ Release date · 2 filters · 214 movies" */
@Composable
private fun LibraryState(model: LibraryModel) {
    val state = model.state
    val sort =
        state.sortAndDirection
            .takeIf { it.sort != ItemSortBy.DEFAULT && model.sortOptions.isNotEmpty() }
            ?.let { listOfNotNull(it.arrow(), stringResource(getStringRes(it.sort))).joinToString(" ") }
    val filterCount = state.filter.countFilters(model.filterOptions)
    val filters = if (filterCount > 0) pluralStringResource(R.plurals.personal_count_filters, filterCount, filterCount) else null
    val count = (state.items as? DataLoadingState.Success)?.data?.size?.let { pluralStringResource(model.countPlural, it, it) }
    Text(
        text = listOfNotNull(sort, filters, count).joinToString(" · "),
        color = PlayerTheme.ContentMuted,
        fontSize = PlayerTheme.CaptionSize,
        maxLines = 1,
        modifier = Modifier.testTag("library_state"),
    )
}

@Composable
private fun LibraryKeys(
    model: LibraryModel,
    focus: LibraryFocus,
    openPanel: LibraryPanel?,
    onPanel: (LibraryPanel) -> Unit,
    onSurprise: () -> Unit,
) {
    val state = model.state
    val hasItems = (state.items as? DataLoadingState.Success)?.data?.isNotEmpty() == true
    val held = remember { mutableStateOf(false) }
    val play = playAllAction(model)
    val keys =
        listOfNotNull(
            ActionKey(
                icon = R.drawable.personal_ic_filter,
                label = stringResource(R.string.personal_key_filter),
                testTag = "key_filter",
                modifier = Modifier.focusRequester(focus.filter),
                active = state.filter.countFilters(model.filterOptions) > 0,
                open = openPanel == LibraryPanel.FILTER,
                onClick = { onPanel(LibraryPanel.FILTER) },
            ).takeIf { model.filterOptions.isNotEmpty() },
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
                onClick = { play(false) },
            ).takeIf { model.playEnabled && hasItems },
            ActionKey(
                icon = R.drawable.personal_ic_shuffle,
                label = stringResource(R.string.personal_key_shuffle),
                testTag = "key_shuffle",
                modifier = Modifier.focusRequester(focus.shuffle),
                onClick = { play(true) },
            ).takeIf { model.playEnabled && hasItems },
            ActionKey(
                icon = R.drawable.personal_ic_surprise,
                label = stringResource(R.string.personal_key_surprise),
                testTag = "key_surprise",
                modifier = Modifier.focusRequester(focus.surprise),
                onClick = onSurprise,
            ).takeIf { hasItems },
        )
    ActionKeys(keys)
}
