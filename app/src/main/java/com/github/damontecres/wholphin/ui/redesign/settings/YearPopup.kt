package com.github.damontecres.wholphin.ui.redesign.settings

/*
 * Wholphin-Personal redesign: the least year, on a table of one row for each decade. The last figure of
 * a year is its column, from 9 on the left to 0 on the right
 */

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import com.github.damontecres.wholphin.ui.redesign.AppText
import com.github.damontecres.wholphin.ui.tryRequestFocus
import kotlin.math.abs

/** When the server does not say which years there are */
private const val OLDEST = 1920

/** One row for each decade, the latest first: null where the year is yet to come */
internal fun yearRows(
    thisYear: Int,
    oldest: Int,
): List<List<Int?>> =
    (thisYear / 10 downTo minOf(oldest, thisYear) / 10).map { decade ->
        (9 downTo 0).map { figure -> (decade * 10 + figure).takeIf { it <= thisYear } }
    }

/**
 * Where [key] goes from [year], among those which can be chosen: null is "Any", above the table.
 * Left & right go round the row, up & down keep the column or take the nearest of the row
 */
internal fun yearStep(
    rows: List<List<Int?>>,
    can: (Int) -> Boolean,
    year: Int,
    key: Key,
): Int? {
    val row = rows.indexOfFirst { year in it }
    val column = rows[row].indexOf(year)

    fun chosenIn(cells: List<Int?>) = cells.mapIndexedNotNull { i, y -> y?.takeIf(can)?.let { i to it } }
    return when (key) {
        Key.DirectionLeft, Key.DirectionRight -> {
            val there = chosenIn(rows[row]).map { it.second }
            val at = there.indexOf(year)
            there[(at + (if (key == Key.DirectionRight) 1 else -1) + there.size) % there.size]
        }

        else -> {
            val next = if (key == Key.DirectionUp) (row - 1 downTo 0) else (row + 1..rows.lastIndex)
            val found = next.map { chosenIn(rows[it]) }.firstOrNull { it.isNotEmpty() }
            when {
                found != null -> found.minBy { abs(it.first - column) }.second
                key == Key.DirectionUp -> null
                else -> year
            }
        }
    }
}

/**
 * @param years those with titles, null if not known: then all of them can be chosen
 * @param count titles from a year on & titles there are, null if not known
 * @param onShown the year with the focus
 */
@Composable
internal fun YearPopup(
    chosen: Int?,
    years: Set<Int>?,
    thisYear: Int,
    count: Pair<Int, Int>?,
    onShown: (Int?) -> Unit,
    onChoose: (Int?) -> Unit,
    onDismiss: () -> Unit,
) {
    val known = years?.takeIf { set -> set.any { it <= thisYear } }
    val rows =
        remember(known, chosen, thisYear) {
            yearRows(thisYear, minOf(known?.min() ?: OLDEST, chosen ?: thisYear))
        }

    fun can(year: Int) = known == null || year in known || year == chosen
    var shown by remember { mutableStateOf(chosen) }
    val requesters = remember(rows) { HashMap<Int, FocusRequester>() }

    fun requester(year: Int) = requesters.getOrPut(year) { FocusRequester() }
    val any = remember { FocusRequester() }
    // The focus as soon as its place is there
    val start = chosen?.takeIf { year -> rows.any { year in it } }
    var started by remember { mutableStateOf(false) }

    fun Modifier.startsHere(here: Boolean) =
        if (here &&
            !started
        ) {
            onGloballyPositioned {
                started =
                    if (start ==
                        null
                    ) {
                        any.tryRequestFocus()
                    } else {
                        requester(start).tryRequestFocus()
                    }
            }
        } else {
            this
        }
    LaunchedEffect(shown) { onShown(shown) }
    // The years which there are may come after: if that of the focus is not one, the nearest takes it
    LaunchedEffect(known) {
        val at = shown ?: return@LaunchedEffect
        if (can(at)) return@LaunchedEffect
        val near = known.orEmpty().filter { it <= thisYear }.minByOrNull { abs(it - at) }
        if (near != null) requester(near).tryRequestFocus() else any.tryRequestFocus()
    }

    val words =
        shown?.let { stringResource(R.string.personal_year_from, it) } ?: stringResource(R.string.personal_year_all)
    val counted = count?.let { stringResource(R.string.personal_featured_count_titles, it.first, it.second) }
    PopupBox(
        title = stringResource(R.string.personal_featured_from_year),
        subtitle = listOfNotNull(words, counted).joinToString(" · "),
        width = 590.dp,
        onDismiss = onDismiss,
        trailing = {
            PopupKey(
                onClick = { onChoose(null) },
                modifier =
                    Modifier
                        .focusRequester(any)
                        .startsHere(start == null)
                        .heightIn(min = PopupKeyHeight)
                        .testTag("year_any")
                        .onFocusChanged { if (it.isFocused) shown = null }
                        .onPreviewKeyEvent {
                            if (it.key != Key.DirectionDown) return@onPreviewKeyEvent false
                            if (it.type == KeyEventType.KeyDown) {
                                rows
                                    .firstNotNullOfOrNull { row -> row.lastOrNull { year -> year != null && can(year) } }
                                    ?.let { year -> requester(year).tryRequestFocus() }
                            }
                            true
                        },
            ) {
                Text(
                    text = stringResource(R.string.personal_featured_any),
                    fontSize = PopupKeySize,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                )
            }
        },
    ) {
        Spacer(Modifier.height(14.dp))
        Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
            rows.forEach { row ->
                Row(Modifier.fillMaxWidth()) {
                    row.forEach { year ->
                        val cell = Modifier.weight(1f).height(42.dp).padding(horizontal = 1.dp, vertical = 3.dp)
                        if (year == null) {
                            Spacer(cell)
                        } else if (!can(year)) {
                            YearText(year, cell, Color.White.copy(alpha = .15f))
                        } else {
                            PopupKey(
                                onClick = { onChoose(year) },
                                container = Color.Transparent,
                                content =
                                    if (year >= (shown ?: Int.MIN_VALUE)) {
                                        PlayerTheme.Content
                                    } else {
                                        Color.White.copy(alpha = .45f)
                                    },
                                shape = RoundedCornerShape(6.dp),
                                modifier =
                                    cell
                                        .focusRequester(requester(year))
                                        .startsHere(year == start)
                                        .testTag("year_$year")
                                        .onFocusChanged { if (it.isFocused) shown = year }
                                        .onPreviewKeyEvent {
                                            val key = it.key
                                            val arrows =
                                                listOf(Key.DirectionUp, Key.DirectionDown, Key.DirectionLeft, Key.DirectionRight)
                                            if (key !in arrows) return@onPreviewKeyEvent false
                                            if (it.type == KeyEventType.KeyDown) {
                                                val to = yearStep(rows, ::can, year, key)
                                                if (to == null) any.tryRequestFocus() else requester(to).tryRequestFocus()
                                            }
                                            true
                                        },
                            ) {
                                YearText(year, Modifier.fillMaxSize(), LocalContentColor.current)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun YearText(
    year: Int,
    modifier: Modifier,
    color: Color,
) {
    Box(contentAlignment = Alignment.Center, modifier = modifier) {
        Text(text = year.toString(), color = color, fontSize = AppText.Body)
    }
}
