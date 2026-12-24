package com.github.damontecres.wholphin.ui.redesign.library

/*
 * Wholphin-Personal redesign: the filter, order & view panels of the libraries, on the player's panel.
 * Each is a window of its own: the focus cannot reach the grid while one is open, however the grid
 * changes, and Back or left always go one level up. The grid stays visible & changes at once
 */

import android.view.Gravity
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.data.filter.CommunityRatingFilter
import com.github.damontecres.wholphin.data.filter.FilterValueOption
import com.github.damontecres.wholphin.data.filter.ItemFilterBy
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
import com.github.damontecres.wholphin.ui.tryRequestFocus
import org.jellyfin.sdk.model.api.ItemSortBy
import org.jellyfin.sdk.model.api.SortOrder
import kotlin.coroutines.cancellation.CancellationException

private val PanelWidth = 340.dp

// Over the player's surface it makes 99% of black: at 97% titles could still be read through
private val PanelBacking = Color.Black.copy(alpha = .9f)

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
 * @param onBack one level up, also asked by left unless [leftIsBack] says no
 */
@Composable
private fun PanelWindow(
    title: String,
    top: Dp,
    end: Dp,
    onBack: () -> Unit,
    onDismissRequest: () -> Unit,
    left: LeftPress,
    leftIsBack: Boolean = true,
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
        Box(
            contentAlignment = Alignment.TopEnd,
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(top = top, end = end, bottom = 16.dp),
        ) {
            PlayerPanel(
                title = title,
                width = PanelWidth,
                onBack = onBack,
                // The player's surface is meant for a video: over posters it needs more behind it
                modifier =
                    Modifier.background(PanelBacking, PlayerTheme.PanelShape).onPreviewKeyEvent {
                        if (!leftIsBack || it.key != towardsStart) return@onPreviewKeyEvent false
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

/** A line which holds the focus while there is nothing to choose */
@Composable
private fun PanelMessage(text: String) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.tryRequestFocus() }
    Text(
        text = text,
        color = PlayerTheme.Content,
        fontSize = PlayerTheme.BodySize,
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

private fun FilterValueOption.label(filter: ItemFilterBy<*>) = if (filter == CommunityRatingFilter) "$name+" else name

@Composable
internal fun FilterPanel(
    top: Dp,
    end: Dp,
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
    PanelWindow(
        title = stringResource(filter?.stringRes ?: R.string.personal_key_filter),
        top = top,
        end = end,
        onBack = { if (open != null) open = null else onDismissRequest() },
        onDismissRequest = onDismissRequest,
        left = left,
    ) {
        if (filter == null) {
            val all = stringResource(R.string.personal_filter_all)
            val rows =
                filterOptions.mapIndexed { index, option ->
                    PanelRow(
                        title = stringResource(option.stringRes),
                        value = chosenText(option, current, values) ?: all,
                        submenu = true,
                        testTag = "filter_$index",
                    ) {
                        last = index
                        open = option
                    }
                }
            val reset =
                if (cleared != current) {
                    PanelRow(
                        title = stringResource(R.string.personal_filter_reset),
                        endIcon = R.drawable.personal_ic_filter_reset,
                        testTag = "filter_reset",
                    ) {
                        last = 0
                        onChange(cleared)
                    }
                } else {
                    null
                }
            // The reset comes first, the focus starts below it: it cannot be chosen by mistake.
            // A new list when it goes, so the focus lands on the first filter
            key(reset != null) {
                PanelList(listOfNotNull(reset) + rows, initialIndex = last + if (reset != null) 1 else 0)
            }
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
    val ready = rememberValues(filter, values) as? Values.Ready ?: return "…"
    return ready.options
        .filter { isFilterOptionSelected(filter, it, value) }
        .joinToString { it.label(filter) }
        .ifEmpty { "…" }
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
    end: Dp,
    sortOptions: List<ItemSortBy>,
    current: SortAndDirection,
    onChange: (SortAndDirection) -> Unit,
    onDismissRequest: () -> Unit,
    left: LeftPress,
) {
    PanelWindow(
        title = stringResource(R.string.personal_key_sort),
        top = top,
        end = end,
        onBack = onDismissRequest,
        onDismissRequest = onDismissRequest,
        left = left,
    ) {
        PanelList(
            sortOptions.mapIndexed { index, sort ->
                val selected = sort == current.sort
                PanelRow(
                    title = stringResource(getStringRes(sort)),
                    selected = selected,
                    value = current.arrow().takeIf { selected },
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
 * Every entry of the app's view options dialog, from the same list: choices go to the next value
 * with OK, numbers change with left & right
 */
@Suppress("UNCHECKED_CAST")
@Composable
internal fun ViewPanel(
    top: Dp,
    end: Dp,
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
        options ?: when (viewOptions.type) {
            ViewOptionsType.GRID -> ViewOptions.buildGridOptions(showArtistSource)
            ViewOptionsType.LIST, ViewOptionsType.DENSE_LIST -> ViewOptions.buildListOptions(showArtistSource)
        }
    PanelWindow(
        title = stringResource(R.string.personal_key_view),
        top = top,
        end = end,
        onBack = onDismissRequest,
        onDismissRequest = onDismissRequest,
        left = left,
        // Left changes a number: the rows say whether it goes back
        leftIsBack = false,
    ) {
        val first = remember { FocusRequester() }
        LaunchedEffect(Unit) { first.tryRequestFocus() }
        val towardsStart = if (LocalLayoutDirection.current == LayoutDirection.Rtl) Key.DirectionRight else Key.DirectionLeft
        Column(
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(2.dp),
        ) {
            pageSwitch?.let { switch ->
                ViewRow(
                    title = stringResource(switch.title),
                    value = stringResource(if (switch.checked) R.string.enabled else R.string.disabled),
                    stepper = false,
                    onClick = { switch.onChange(!switch.checked) },
                    modifier =
                        Modifier
                            .focusRequester(first)
                            .onPreviewKeyEvent {
                                if (it.key != Key.DirectionLeft && it.key != Key.DirectionRight) return@onPreviewKeyEvent false
                                if (it.type == KeyEventType.KeyDown && it.key == towardsStart && it.nativeKeyEvent.repeatCount == 0) {
                                    left.use()
                                    onDismissRequest()
                                }
                                true
                            }.testTag("view_switch"),
                )
            }
            entries.forEachIndexed { index, entry ->
                val preference = entry as AppPreference<ViewOptions, Any>
                key(preference.title) {
                    val value = preference.getter(viewOptions)
                    val text: String?
                    var onClick: () -> Unit = {}
                    var onStep: ((Int) -> Unit)? = null
                    when (entry) {
                        is AppChoicePreference<*, *> -> {
                            val choice = entry as AppChoicePreference<ViewOptions, Any>
                            val names = stringArrayResource(choice.displayValues)
                            val chosen = choice.valueToIndex(value)
                            text = names.getOrNull(chosen)
                            onClick = { onChange(choice.setter(viewOptions, choice.indexToValue((chosen + 1) % names.size))) }
                        }

                        is AppSwitchPreference<*> -> {
                            text = stringResource(if (value as Boolean) R.string.enabled else R.string.disabled)
                            onClick = { onChange(preference.setter(viewOptions, !value)) }
                        }

                        is AppSliderPreference<*> -> {
                            val number = value as Long
                            text = number.toString()
                            onStep = { direction ->
                                val next = (number + direction * entry.interval).coerceIn(entry.min, entry.max)
                                if (next != number) onChange(preference.setter(viewOptions, next))
                            }
                        }

                        is AppClickablePreference<*> -> {
                            text = null
                            onClick = { onReset?.invoke() ?: onChange(defaultViewOptions) }
                        }

                        else -> {
                            text = value.toString()
                        }
                    }
                    ViewRow(
                        title = stringResource(preference.title),
                        value = text,
                        stepper = onStep != null,
                        onClick = onClick,
                        modifier =
                            Modifier
                                .then(if (index == 0 && pageSwitch == null) Modifier.focusRequester(first) else Modifier)
                                .onPreviewKeyEvent {
                                    if (it.key != Key.DirectionLeft && it.key != Key.DirectionRight) return@onPreviewKeyEvent false
                                    if (it.type != KeyEventType.KeyDown) return@onPreviewKeyEvent true
                                    val step = onStep
                                    if (step != null) {
                                        // Held, it keeps changing the number
                                        step(if (it.key == towardsStart) -1 else 1)
                                    } else if (it.key == towardsStart && it.nativeKeyEvent.repeatCount == 0) {
                                        left.use()
                                        onDismissRequest()
                                    }
                                    true
                                }.testTag("view_$index"),
                    )
                }
            }
        }
    }
}

/** An option of the page itself, shown with the view options */
internal class ViewSwitch(
    @param:StringRes val title: Int,
    val checked: Boolean,
    val onChange: (Boolean) -> Unit,
)

/** A row of the view panel, looking like the panel's ones */
@Composable
private fun ViewRow(
    title: String,
    value: String?,
    stepper: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = ClickableSurfaceDefaults.shape(PlayerTheme.RowShape),
        colors =
            ClickableSurfaceDefaults.colors(
                containerColor = Color.Transparent,
                contentColor = PlayerTheme.Content,
                focusedContainerColor = PlayerTheme.FocusContainer,
                focusedContentColor = PlayerTheme.FocusContent,
                pressedContainerColor = PlayerTheme.FocusContainer,
                pressedContentColor = PlayerTheme.FocusContent,
            ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp).heightIn(min = 24.dp),
        ) {
            Text(text = title, fontSize = PlayerTheme.BodySize, maxLines = 2, modifier = Modifier.weight(1f))
            value?.let {
                Text(
                    text = if (stepper) "‹  $it  ›" else it,
                    color = LocalContentColor.current.copy(alpha = .65f),
                    fontSize = PlayerTheme.CaptionSize,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}
