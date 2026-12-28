package com.github.damontecres.wholphin.ui.redesign.discover

/*
 * Wholphin-Personal redesign: the filter & order panels of Films, Series & "View more". They look and
 * close like the libraries' ones (LibraryPanels): those take a Jellyfin filter, these Seerr's one
 */

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.key
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.data.filter.DiscoverFilter
import com.github.damontecres.wholphin.data.filter.DiscoverFilterBy
import com.github.damontecres.wholphin.data.filter.DiscoverRatingFilter
import com.github.damontecres.wholphin.data.filter.DiscoverSort
import com.github.damontecres.wholphin.data.filter.DiscoverSortAndDirection
import com.github.damontecres.wholphin.data.filter.FilterValueOption
import com.github.damontecres.wholphin.ui.data.flip
import com.github.damontecres.wholphin.ui.playback.personal.PanelList
import com.github.damontecres.wholphin.ui.playback.personal.PanelRow
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import com.github.damontecres.wholphin.ui.redesign.AppText
import com.github.damontecres.wholphin.ui.redesign.library.LeftPress
import com.github.damontecres.wholphin.ui.redesign.library.PanelWindow
import com.github.damontecres.wholphin.ui.tryRequestFocus
import org.jellyfin.sdk.model.api.SortOrder
import kotlin.coroutines.cancellation.CancellationException

internal enum class DiscoverGridPanel { FILTER, SORT }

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
    filter: DiscoverFilterBy<*>,
    values: suspend (DiscoverFilterBy<*>) -> List<FilterValueOption>,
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

private fun FilterValueOption.label(filter: DiscoverFilterBy<*>) = if (filter == DiscoverRatingFilter) "$name+" else name

/** The rating is one value, the others are lists */
internal fun isChosen(
    chosen: Any?,
    option: FilterValueOption,
): Boolean = if (chosen is List<*>) option.value in chosen else chosen != null && chosen == option.value

/** [current] after OK on [option], as the app's filter button does */
@Suppress("UNCHECKED_CAST")
internal fun chosenFilter(
    current: DiscoverFilter,
    filter: DiscoverFilterBy<*>,
    option: FilterValueOption,
): DiscoverFilter {
    filter as DiscoverFilterBy<Any>
    val value = option.value ?: return current
    if (filter == DiscoverRatingFilter) return filter.set(value, current)
    val list = (filter.get(current) as? List<Any>).orEmpty()
    val next = if (value in list) list - value else list + value
    return filter.set(next.takeIf { it.isNotEmpty() }, current)
}

@Composable
internal fun DiscoverFilterPanel(
    top: Dp,
    filterOptions: List<DiscoverFilterBy<*>>,
    current: DiscoverFilter,
    values: suspend (DiscoverFilterBy<*>) -> List<FilterValueOption>,
    onChange: (DiscoverFilter) -> Unit,
    onDismissRequest: () -> Unit,
    left: LeftPress,
) {
    var open by remember { mutableStateOf<DiscoverFilterBy<*>?>(null) }
    // Where to be again when coming back from the values
    var last by rememberSaveable { mutableIntStateOf(0) }
    val filter = open
    PanelWindow(
        title = stringResource(filter?.stringRes ?: R.string.personal_key_filter),
        parent = if (filter != null) stringResource(R.string.personal_key_filter) else null,
        top = top,
        left = left,
        onBack = { if (open != null) open = null else onDismissRequest() },
        onDismissRequest = onDismissRequest,
    ) {
        if (filter == null) {
            val all = stringResource(R.string.personal_filter_all)
            val rows =
                filterOptions.mapIndexed { index, option ->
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
            // Only the filters of the page: the genre of a genre's page stays
            val cleared = current.delete(filterOptions)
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

private const val UNKNOWN = "…"

/** Every chosen value of every filter, for the line of the state. Null without any, or until they are known */
@Composable
internal fun chosenFilters(
    filterOptions: List<DiscoverFilterBy<*>>,
    current: DiscoverFilter,
    values: suspend (DiscoverFilterBy<*>) -> List<FilterValueOption>,
): String? {
    val names =
        filterOptions.filter { it.get(current) != null }.map { filter ->
            key(filter) { chosenText(filter, current, values) }
        }
    return names.takeIf { it.isNotEmpty() && it.none { name -> name == null || name == UNKNOWN } }?.joinToString()
}

/** The names of the chosen values, null when the filter is not set */
@Composable
private fun chosenText(
    filter: DiscoverFilterBy<*>,
    current: DiscoverFilter,
    values: suspend (DiscoverFilterBy<*>) -> List<FilterValueOption>,
): String? {
    val value = filter.get(current) ?: return null
    val ready = rememberValues(filter, values) as? Values.Ready ?: return UNKNOWN
    return ready.options
        .filter { isChosen(value, it) }
        .joinToString { it.label(filter) }
        .ifEmpty { UNKNOWN }
}

@Suppress("UNCHECKED_CAST")
@Composable
private fun FilterValues(
    filter: DiscoverFilterBy<*>,
    current: DiscoverFilter,
    values: suspend (DiscoverFilterBy<*>) -> List<FilterValueOption>,
    onChange: (DiscoverFilter) -> Unit,
    onChosen: () -> Unit,
) {
    when (val loaded = rememberValues(filter, values)) {
        Values.Loading -> {
            PanelMessage(stringResource(R.string.loading))
        }

        Values.Failed -> {
            PanelMessage(stringResource(R.string.personal_filter_failed))
        }

        is Values.Ready -> {
            val chosen = filter.get(current)
            val all =
                PanelRow(
                    title = stringResource(R.string.personal_filter_all),
                    selected = chosen == null,
                    testTag = "value_all",
                ) {
                    onChange((filter as DiscoverFilterBy<Any>).set(null, current))
                    if (!filter.supportMultiple) onChosen()
                }
            val rows =
                loaded.options.mapIndexed { index, option ->
                    PanelRow(
                        title = option.label(filter),
                        selected = isChosen(chosen, option),
                        testTag = "value_$index",
                    ) {
                        onChange(chosenFilter(current, filter, option))
                        if (!filter.supportMultiple) onChosen()
                    }
                }
            PanelList(listOf(all) + rows)
        }
    }
}

@Composable
internal fun DiscoverSortPanel(
    top: Dp,
    sortOptions: List<DiscoverSort>,
    current: DiscoverSortAndDirection,
    onChange: (DiscoverSortAndDirection) -> Unit,
    onDismissRequest: () -> Unit,
    left: LeftPress,
) {
    PanelWindow(
        title = stringResource(R.string.personal_key_sort),
        top = top,
        left = left,
        onBack = onDismissRequest,
        onDismissRequest = onDismissRequest,
    ) {
        PanelList(
            sortOptions.mapIndexed { index, sort ->
                val selected = sort == current.sort
                PanelRow(
                    title = stringResource(sort.stringRes),
                    selected = selected,
                    value = current.arrow().takeIf { selected },
                    chosenValue = true,
                    testTag = "sort_$index",
                ) {
                    onChange(
                        DiscoverSortAndDirection(sort, if (selected) current.direction.flip() else current.direction),
                    )
                }
            },
        )
    }
}

internal fun DiscoverSortAndDirection.arrow() = if (direction == SortOrder.ASCENDING) "↑" else "↓"
