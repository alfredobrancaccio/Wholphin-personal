package com.github.damontecres.wholphin.ui.redesign.library

/*
 * Wholphin-Personal redesign: the filter, order & view panels of the libraries, on the player's panel.
 * Each is a window of its own: the focus cannot reach the grid while one is open, however the grid
 * changes, and Back or left always go one level up. The grid stays visible & changes at once
 */

import android.view.Gravity
import androidx.annotation.StringRes
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.data.filter.AudioLanguageFilter
import com.github.damontecres.wholphin.data.filter.CommunityRatingFilter
import com.github.damontecres.wholphin.data.filter.FavoriteFilter
import com.github.damontecres.wholphin.data.filter.FilterValueOption
import com.github.damontecres.wholphin.data.filter.ItemFilterBy
import com.github.damontecres.wholphin.data.filter.PlayedFilter
import com.github.damontecres.wholphin.data.filter.SubtitleLanguageFilter
import com.github.damontecres.wholphin.data.model.GetItemsFilter
import com.github.damontecres.wholphin.preferences.AppChoicePreference
import com.github.damontecres.wholphin.preferences.AppClickablePreference
import com.github.damontecres.wholphin.preferences.AppPreference
import com.github.damontecres.wholphin.preferences.AppSliderPreference
import com.github.damontecres.wholphin.preferences.AppSwitchPreference
import com.github.damontecres.wholphin.ui.components.ViewOptions
import com.github.damontecres.wholphin.ui.components.ViewOptionsType
import com.github.damontecres.wholphin.ui.components.isFilterOptionSelected
import com.github.damontecres.wholphin.ui.components.updateFilter
import com.github.damontecres.wholphin.ui.data.SortAndDirection
import com.github.damontecres.wholphin.ui.data.getStringRes
import com.github.damontecres.wholphin.ui.playback.personal.PanelList
import com.github.damontecres.wholphin.ui.playback.personal.PanelRow
import com.github.damontecres.wholphin.ui.playback.personal.PlayerPanel
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import com.github.damontecres.wholphin.ui.redesign.AppText
import com.github.damontecres.wholphin.ui.redesign.dialogs.LocalPanelWindows
import com.github.damontecres.wholphin.ui.redesign.settings.LocalLeftPress
import com.github.damontecres.wholphin.ui.redesign.settings.LocalRowSides
import com.github.damontecres.wholphin.ui.redesign.settings.LocalSelector
import com.github.damontecres.wholphin.ui.redesign.settings.SelectorHost
import com.github.damontecres.wholphin.ui.redesign.settings.SelectorRow
import com.github.damontecres.wholphin.ui.redesign.settings.valueList
import com.github.damontecres.wholphin.ui.tryRequestFocus
import org.jellyfin.sdk.model.api.ItemSortBy
import org.jellyfin.sdk.model.api.SortOrder
import kotlin.coroutines.cancellation.CancellationException

private val PanelWidth = 340.dp

/** Its rows end where the page does */
private val PanelEnd = PlayerTheme.ScreenPadding - 8.dp

internal enum class LibraryPanel { FILTER, SORT, VIEW }

/**
 * One press of left goes one level up. Its repeats do nothing until it is released, neither in the
 * panel nor, once that has closed, in the page under it
 */
internal class LeftPress {
    private var used = false

    fun use() {
        used = true
    }

    /** Whether the event is a repeat of a press which has already gone a level up */
    fun isSpent(event: KeyEvent): Boolean {
        if (event.type == KeyEventType.KeyDown && event.nativeKeyEvent.repeatCount > 0) return used
        used = false
        return false
    }
}

/**
 * The window of a panel: at the end of the screen, from [top] to the bottom
 *
 * @param onBack one level up, also asked by left
 * @param parent the panel this is a level of
 */
@Composable
internal fun PanelWindow(
    title: String,
    top: Dp,
    onBack: () -> Unit,
    onDismissRequest: () -> Unit,
    left: LeftPress,
    parent: String? = null,
    content: @Composable () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        (LocalView.current.parent as? DialogWindowProvider)?.window?.let { window ->
            window.setGravity(Gravity.END)
            // The grid stays as visible as it is
            window.setDimAmount(0f)
        }
        val towardsStart = if (LocalLayoutDirection.current == LayoutDirection.Rtl) Key.DirectionRight else Key.DirectionLeft
        SelectorHost(Modifier.fillMaxSize()) {
            val selector = LocalSelector.current
            Box(
                contentAlignment = Alignment.TopEnd,
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(top = top, end = PanelEnd, bottom = 16.dp),
            ) {
                // Over a page, not over a video: in its color, nothing is seen through
                CompositionLocalProvider(LocalPanelWindows provides true, LocalLeftPress provides left) {
                    PlayerPanel(
                        title = title,
                        width = PanelWidth,
                        parent = parent,
                        onBack = onBack,
                        modifier =
                            Modifier.onPreviewKeyEvent {
                                // A line choosing its value has left for itself
                                if (it.key != towardsStart || selector?.owner != null) return@onPreviewKeyEvent false
                                if (!left.isSpent(it) && it.type == KeyEventType.KeyDown && it.nativeKeyEvent.repeatCount == 0) {
                                    left.use()
                                    onBack()
                                }
                                true
                            },
                        content = content,
                    )
                }
            }
        }
    }
}

/** A line which holds the focus while there is nothing to choose */
@Composable
private fun PanelMessage(text: String) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.tryRequestFocus() }
    Text(
        text = text,
        color = PlayerTheme.Content,
        fontSize = AppText.Body,
        modifier =
            Modifier
                .fillMaxWidth()
                .focusRequester(focusRequester)
                .focusable()
                .padding(12.dp),
    )
}

private sealed interface Values {
    data object Loading : Values

    data object Failed : Values

    data class Ready(
        val options: List<FilterValueOption>,
    ) : Values
}

@Composable
private fun rememberValues(
    filter: ItemFilterBy<*>,
    values: suspend (ItemFilterBy<*>) -> List<FilterValueOption>,
): Values =
    produceState<Values>(Values.Loading, filter) {
        value =
            try {
                Values.Ready(values(filter))
            } catch (ex: CancellationException) {
                throw ex
            } catch (ex: Exception) {
                timber.log.Timber.w(ex, "Error getting the values of %s", filter)
                Values.Failed
            }
    }.value

/** Yes & no say nothing without the name of the filter: these are read on their own too */
@Composable
private fun FilterValueOption.label(filter: ItemFilterBy<*>): String =
    when (filter) {
        CommunityRatingFilter -> {
            "$name+"
        }

        PlayedFilter -> {
            stringResource(if (name.toBoolean()) R.string.personal_filter_watched else R.string.personal_filter_unwatched)
        }

        FavoriteFilter -> {
            stringResource(if (name.toBoolean()) R.string.personal_filter_favorite else R.string.personal_filter_not_favorite)
        }

        else -> {
            name
        }
    }

/** Every chosen value of every filter, such as "Drama, Not watched". Null without any, or until they are known */
@Composable
internal fun chosenFilters(
    filterOptions: List<ItemFilterBy<*>>,
    current: GetItemsFilter,
    values: suspend (ItemFilterBy<*>) -> List<FilterValueOption>,
): String? {
    val names =
        filterOptions.filter { it.get(current) != null }.map { filter ->
            key(filter) { chosenText(filter, current, values) }
        }
    return names.takeIf { it.isNotEmpty() && it.none { name -> name == null || name == UNKNOWN } }?.joinToString()
}

private const val UNKNOWN = "…"

@Composable
internal fun FilterPanel(
    top: Dp,
    filterOptions: List<ItemFilterBy<*>>,
    current: GetItemsFilter,
    cleared: GetItemsFilter,
    values: suspend (ItemFilterBy<*>) -> List<FilterValueOption>,
    onChange: (GetItemsFilter) -> Unit,
    onDismissRequest: () -> Unit,
    left: LeftPress,
) {
    var open by remember { mutableStateOf<ItemFilterBy<*>?>(null) }
    // Where to be again when coming back from the values
    var last by rememberSaveable { mutableIntStateOf(0) }
    val filter = open
    // Wholphin-Personal: the languages are offered only if the server has some. Read here, to stay while
    // the values of a filter are open
    val offered =
        filterOptions.filter { option ->
            if (option != AudioLanguageFilter && option != SubtitleLanguageFilter) {
                true
            } else {
                val loaded = key(option) { rememberValues(option, values) }
                option.get(current) != null || (loaded as? Values.Ready)?.options?.isNotEmpty() == true
            }
        }
    PanelWindow(
        title = stringResource(filter?.stringRes ?: R.string.personal_key_filter),
        parent = if (filter != null) stringResource(R.string.personal_key_filter) else null,
        top = top,
        onBack = { if (open != null) open = null else onDismissRequest() },
        onDismissRequest = onDismissRequest,
        left = left,
    ) {
        if (filter == null) {
            val all = stringResource(R.string.personal_filter_all)
            val rows =
                offered.mapIndexed { index, option ->
                    val chosen = chosenText(option, current, values)
                    PanelRow(
                        title = stringResource(option.stringRes),
                        value = chosen ?: all,
                        chosenValue = chosen != null,
                        submenu = true,
                        testTag = "filter_$index",
                    ) {
                        last = index
                        open = option
                    }
                }
            // Always there, so nothing moves. The focus starts below it: it cannot be chosen by mistake
            val reset =
                PanelRow(
                    title = stringResource(R.string.personal_filter_reset),
                    endIcon = R.drawable.personal_ic_filter_reset,
                    faint = cleared == current,
                    testTag = "filter_reset",
                ) {
                    if (cleared != current) onChange(cleared)
                }
            PanelList(listOf(reset) + rows, initialIndex = last + 1)
        } else {
            key(filter) { FilterValues(filter, current, values, onChange) { open = null } }
        }
    }
}

/** The names of the chosen values, null when the filter is not set */
@Composable
private fun chosenText(
    filter: ItemFilterBy<*>,
    current: GetItemsFilter,
    values: suspend (ItemFilterBy<*>) -> List<FilterValueOption>,
): String? {
    val value = filter.get(current) ?: return null
    val ready = rememberValues(filter, values) as? Values.Ready ?: return UNKNOWN
    return ready.options
        .filter { isFilterOptionSelected(filter, it, value) }
        .map { it.label(filter) }
        .joinToString()
        .ifEmpty { UNKNOWN }
}

@Suppress("UNCHECKED_CAST")
@Composable
private fun FilterValues(
    filter: ItemFilterBy<*>,
    current: GetItemsFilter,
    values: suspend (ItemFilterBy<*>) -> List<FilterValueOption>,
    onChange: (GetItemsFilter) -> Unit,
    onChosen: () -> Unit,
) {
    filter as ItemFilterBy<Any>
    val currentValue = filter.get(current)
    when (val loaded = rememberValues(filter, values)) {
        Values.Loading -> {
            PanelMessage(stringResource(R.string.loading))
        }

        Values.Failed -> {
            PanelMessage(stringResource(R.string.personal_filter_failed))
        }

        is Values.Ready -> {
            val all =
                PanelRow(
                    title = stringResource(R.string.personal_filter_all),
                    selected = currentValue == null,
                    testTag = "value_all",
                ) {
                    onChange(filter.set(null, current))
                    if (!filter.supportMultiple) onChosen()
                }
            val rows =
                loaded.options.mapIndexed { index, option ->
                    val selected = isFilterOptionSelected(filter, option, currentValue)
                    PanelRow(
                        title = option.label(filter),
                        selected = selected,
                        testTag = "value_$index",
                    ) {
                        onChange(updateFilter(current, filter, selected, option, currentValue))
                        if (!filter.supportMultiple) onChosen()
                    }
                }
            PanelList(listOf(all) + rows)
        }
    }
}

@Composable
internal fun SortPanel(
    top: Dp,
    sortOptions: List<ItemSortBy>,
    current: SortAndDirection,
    onChange: (SortAndDirection) -> Unit,
    onDismissRequest: () -> Unit,
    left: LeftPress,
    /** What the order of the list itself is called here */
    defaultName: Int = getStringRes(ItemSortBy.DEFAULT),
) {
    PanelWindow(
        title = stringResource(R.string.personal_key_sort),
        top = top,
        onBack = onDismissRequest,
        onDismissRequest = onDismissRequest,
        left = left,
    ) {
        PanelList(
            sortOptions.mapIndexed { index, sort ->
                val selected = sort == current.sort
                PanelRow(
                    title = stringResource(if (sort == ItemSortBy.DEFAULT) defaultName else getStringRes(sort)),
                    selected = selected,
                    value = current.arrow().takeIf { selected },
                    chosenValue = true,
                    testTag = "sort_$index",
                ) {
                    onChange(if (selected) current.flip() else SortAndDirection(sort, current.direction))
                }
            },
        )
    }
}

/** Which way the order goes, random has none */
internal fun SortAndDirection.arrow(): String? =
    when {
        sort == ItemSortBy.RANDOM -> null
        direction == SortOrder.ASCENDING -> "↑"
        else -> "↓"
    }

/**
 * Every entry of the app's view options dialog, from the same list. On & off change in their line, the
 * others open their values: the grid changes at once, and Back or left go back to the entries
 */
@Suppress("UNCHECKED_CAST")
@Composable
internal fun ViewPanel(
    top: Dp,
    viewOptions: ViewOptions,
    defaultViewOptions: ViewOptions,
    showArtistSource: Boolean,
    onChange: (ViewOptions) -> Unit,
    onDismissRequest: () -> Unit,
    left: LeftPress,
    /** The entries of a page whose dialog is not the libraries' one */
    options: List<AppPreference<ViewOptions, *>>? = null,
    /** A switch of the page, above the view options */
    pageSwitch: ViewSwitch? = null,
    /** In place of going back to [defaultViewOptions] */
    onReset: (() -> Unit)? = null,
) {
    val entries =
        (
            options ?: when (viewOptions.type) {
                ViewOptionsType.GRID -> ViewOptions.buildGridOptions(showArtistSource)
                ViewOptionsType.LIST, ViewOptionsType.DENSE_LIST -> ViewOptions.buildListOptions(showArtistSource)
            }
        ).filterNot {
            // Wholphin-Personal: with the details above no title is written under the posters
            viewOptions.showDetails && it === ViewOptions.ViewOptionsShowTitles
        }
    // By name: the entries are others when the layout changes
    var open by rememberSaveable { mutableStateOf<Int?>(null) }
    var last by rememberSaveable { mutableStateOf<Int?>(null) }
    val opened = entries.firstOrNull { it.title == open } as AppPreference<ViewOptions, Any>?
    val name = stringResource(R.string.personal_key_view)
    PanelWindow(
        title = if (opened == null) name else stringResource(opened.title),
        parent = name.takeIf { opened != null },
        top = top,
        onBack = { if (opened != null) open = null else onDismissRequest() },
        onDismissRequest = onDismissRequest,
        left = left,
    ) {
        if (opened != null) {
            key(opened.title) {
                PanelList(viewValues(opened, viewOptions, onChange))
            }
            return@PanelWindow
        }
        val switch =
            pageSwitch?.let {
                PanelRow(
                    title = stringResource(it.title),
                    checked = it.checked,
                    testTag = "view_switch",
                ) { it.onChange(!it.checked) }
            }
        val rows =
            entries.mapIndexed { index, entry ->
                val preference = entry as AppPreference<ViewOptions, Any>
                val value = preference.getter(viewOptions)
                val title = stringResource(preference.title)
                val tag = "view_$index"
                when (entry) {
                    is AppSwitchPreference<*> -> {
                        PanelRow(title = title, checked = value as Boolean, testTag = tag) {
                            onChange(preference.setter(viewOptions, !value))
                        }
                    }

                    is AppChoicePreference<*, *> -> {
                        val choice = entry as AppChoicePreference<ViewOptions, Any>
                        val names = stringArrayResource(choice.displayValues)
                        PanelRow(
                            title = title,
                            value = names.getOrNull(choice.valueToIndex(value)),
                            submenu = true,
                            testTag = tag,
                        ) {
                            last = preference.title
                            open = preference.title
                        }
                    }

                    // A number is scrolled on its line, and the page follows it
                    is AppSliderPreference<*> -> {
                        PanelRow(
                            title = title,
                            content = { modifier ->
                                CompositionLocalProvider(LocalRowSides provides 12.dp) {
                                    SelectorRow(
                                        title = title,
                                        options = valueList(value as Long, entry.min, entry.max, entry.interval),
                                        value = value,
                                        label = { it.toString() },
                                        onSelect = { onChange(preference.setter(viewOptions, it)) },
                                        live = true,
                                        modifier = modifier.testTag(tag),
                                    )
                                }
                            },
                        ) {}
                    }

                    is AppClickablePreference<*> -> {
                        PanelRow(title = title, endIcon = R.drawable.personal_ic_restart, testTag = tag) {
                            onReset?.invoke() ?: onChange(defaultViewOptions)
                        }
                    }

                    else -> {
                        PanelRow(title = title, value = value.toString(), testTag = tag) {}
                    }
                }
            }
        val start = entries.indexOfFirst { it.title == last }.coerceAtLeast(0)
        PanelList(listOfNotNull(switch) + rows, initialIndex = if (switch != null && last != null) start + 1 else start)
    }
}

/** The values of a choice or of a number */
@Suppress("UNCHECKED_CAST")
@Composable
private fun viewValues(
    preference: AppPreference<ViewOptions, Any>,
    viewOptions: ViewOptions,
    onChange: (ViewOptions) -> Unit,
): List<PanelRow> {
    val value = preference.getter(viewOptions)
    val values: List<Pair<String, Any>> =
        when (preference) {
            is AppChoicePreference<*, *> -> {
                val choice = preference as AppChoicePreference<ViewOptions, Any>
                stringArrayResource(choice.displayValues).mapIndexed { index, name -> name to choice.indexToValue(index) }
            }

            else -> {
                emptyList()
            }
        }
    return values.mapIndexed { index, (name, option) ->
        PanelRow(title = name, selected = option == value, testTag = "value_$index") {
            if (option != value) onChange(preference.setter(viewOptions, option))
        }
    }
}

/** An option of the page itself, shown with the view options */
internal class ViewSwitch(
    @param:StringRes val title: Int,
    val checked: Boolean,
    val onChange: (Boolean) -> Unit,
)
