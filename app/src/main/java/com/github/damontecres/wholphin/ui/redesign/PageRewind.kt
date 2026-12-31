package com.github.damontecres.wholphin.ui.redesign

/*
 * Wholphin-Personal redesign: Back from a row takes the page of a title to how it was when opened,
 * instead of leaving it. See LiftLayout
 */

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * What a page gives its [LiftLayout] to go back to the start
 *
 * @param toStart puts the focus on the main command
 * @param rewind what only the page knows how to take back, such as the season
 * @param isOn false while Back has to leave as usual, asked in composition
 */
class PageStart(
    val toStart: () -> Unit,
    val rewind: suspend () -> Unit = {},
    val isOn: () -> Boolean = { true },
)

/** The lists of the rows on screen, to take them back to their first card while the page goes up */
internal class RowLists {
    val lists = mutableSetOf<LazyListState>()
}

internal val LocalRowLists = staticCompositionLocalOf<RowLists?> { null }

@Composable
internal fun RewindsWithPage(list: LazyListState) {
    val rows = LocalRowLists.current ?: return
    DisposableEffect(rows, list) {
        rows.lists += list
        onDispose { rows.lists -= list }
    }
}
