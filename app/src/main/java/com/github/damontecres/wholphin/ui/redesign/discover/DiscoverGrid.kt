package com.github.damontecres.wholphin.ui.redesign.discover

/*
 * Wholphin-Personal redesign: the grid of Requests, Films, Series, Search & "View more", as the
 * libraries' one
 */

import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.data.model.DiscoverItem
import com.github.damontecres.wholphin.ui.AspectRatios
import com.github.damontecres.wholphin.ui.detail.CardGridItem
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import com.github.damontecres.wholphin.ui.redesign.AppText
import com.github.damontecres.wholphin.ui.redesign.LocalPageColors
import com.github.damontecres.wholphin.ui.redesign.LocalStartMargin
import com.github.damontecres.wholphin.ui.redesign.MediaCard
import com.github.damontecres.wholphin.ui.redesign.library.GridSides
import com.github.damontecres.wholphin.ui.redesign.library.LibraryGrid
import com.github.damontecres.wholphin.ui.tryRequestFocus
import com.github.damontecres.wholphin.util.DataLoadingState
import kotlinx.coroutines.delay

private const val COLUMNS = 6
private val Spacing = 16.dp
private const val FOCUS_RETRIES = 20
private const val FOCUS_RETRY_MS = 30L

private class Inside {
    var value = false
    var restore = false
}

/**
 * The grid already there stays until the new one arrives, then it starts from its first title.
 * Entering, the focus goes to the grid; while the user is elsewhere it is never taken
 *
 * @param emptyText shown when there is nothing
 * @param emptyFocus where the focus goes then, such as the chosen tab or the filter key
 * @param onAtTop whether the focus is on the first row
 * @param toTitle the title of a grid item
 * @param above where ↑ goes from the first row: the section's name is over the tabs, it is not them
 */
@Composable
internal fun <T : CardGridItem> DiscoverGrid(
    state: DataLoadingState<List<T?>>,
    toTitle: (T) -> DiscoverItem,
    emptyText: String,
    emptyFocus: FocusRequester?,
    onClick: (DiscoverItem) -> Unit,
    onAtTop: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    initialPosition: Int = 0,
    takeFocusAtStart: Boolean = true,
    above: FocusRequester? = null,
) {
    var position by rememberSaveable { mutableIntStateOf(initialPosition) }
    val gridFocus = remember { FocusRequester() }
    val messageFocus = remember { FocusRequester() }
    var shown by remember { mutableStateOf<List<T?>?>(null) }
    val inside = remember { Inside() }
    // Back to the page, or a tab opened again: what is already there takes the focus
    val readyAtStart = remember { takeFocusAtStart && (state is DataLoadingState.Success || state is DataLoadingState.Error) }
    var entered by remember { mutableStateOf(false) }

    (state as? DataLoadingState.Success)?.let {
        val before = Snapshot.withoutReadObservation { shown }
        if (before !== it.data) {
            // New results start from the first one
            if (before != null) position = 0
            inside.restore = inside.value
            shown = it.data
        }
    }
    val items = shown
    val failed = state is DataLoadingState.Error
    LaunchedEffect(items, failed) {
        if (items == null && !failed) return@LaunchedEffect
        // Read while the loading page was still there, it takes the focus with it when it goes
        val take = if (entered) inside.restore else readyAtStart || inside.restore
        entered = true
        inside.restore = false
        if (!take) return@LaunchedEffect
        val nothing = failed || items.isNullOrEmpty()
        repeat(FOCUS_RETRIES) {
            val done =
                if (nothing) {
                    emptyFocus?.tryRequestFocus() == true || messageFocus.tryRequestFocus()
                } else {
                    gridFocus.tryRequestFocus()
                }
            if (done) return@LaunchedEffect
            delay(FOCUS_RETRY_MS)
        }
    }

    Box(modifier.fillMaxSize().onFocusChanged { inside.value = it.hasFocus }.upTo(above)) {
        if (failed) {
            Message(
                text = (state as DataLoadingState.Error).localizedMessage,
                error = true,
                modifier = Modifier.focusRequester(messageFocus),
            )
        } else if (items == null) {
            DiscoverLoading()
        } else if (items.isEmpty()) {
            Message(emptyText, error = false, modifier = Modifier.focusRequester(messageFocus))
        } else {
            LibraryGrid(
                items = items,
                columns = COLUMNS,
                spacing = Spacing,
                aspectRatio = AspectRatios.TALL,
                onClickItem = { index, item ->
                    position = index
                    onClick(toTitle(item))
                },
                onLongClickItem = { _, _ -> },
                onClickPlay = { _, _ -> },
                letterPosition = { -1 },
                focusRequester = gridFocus,
                showLetters = false,
                initialPosition = Snapshot.withoutReadObservation { position.coerceIn(0, (items.size - 1).coerceAtLeast(0)) },
                onPosition = { columns, index ->
                    position = index
                    onAtTop(index < columns)
                },
                modifier = Modifier.padding(GridSides),
            ) { details, cell ->
                val item = details.item
                if (item != null) {
                    val title = toTitle(item)
                    DiscoverCard(
                        item = title,
                        width = cell.width,
                        height = cell.height,
                        onClick = details.onClick,
                        onLongClick = details.onLongClick,
                        modifier = details.mod.testTag("card_${details.index}"),
                    )
                } else {
                    // Still on its way
                    MediaCard(
                        width = cell.width,
                        height = cell.height,
                        onClick = {},
                        onLongClick = {},
                        modifier = details.mod.testTag("card_${details.index}"),
                    ) {
                        Box(Modifier.fillMaxSize().background(LocalPageColors.current.emptyImage))
                    }
                }
            }
        }
    }
}

/** ↑ out of this goes to [target] */
@OptIn(ExperimentalComposeUiApi::class)
internal fun Modifier.upTo(target: FocusRequester?): Modifier =
    if (target == null) {
        this
    } else {
        focusProperties { onExit = { if (requestedFocusDirection == FocusDirection.Up) target.tryRequestFocus() } }.focusGroup()
    }

/** In place of the grid: it can take the focus, so that the menu & Back work */
@Composable
internal fun Message(
    text: String,
    error: Boolean,
    modifier: Modifier = Modifier,
) {
    Box(contentAlignment = Alignment.Center, modifier = modifier.fillMaxSize().focusable().testTag("discover_message")) {
        Text(
            text = text,
            color = if (error) PlayerTheme.Content else PlayerTheme.ContentMuted,
            fontSize = AppText.Heading,
            lineHeight = AppText.Heading * 1.3f,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = LocalStartMargin.current),
        )
    }
}
