package com.github.damontecres.wholphin.ui.redesign.library

/*
 * Wholphin-Personal redesign: the grid of the libraries. It is the app's CardGrid, with its letters,
 * jumps, "back to the top" and remembered position, given the new cards & scrolling
 */

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.ui.AspectRatios
import com.github.damontecres.wholphin.ui.detail.CardGrid
import com.github.damontecres.wholphin.ui.detail.CardGridItem
import com.github.damontecres.wholphin.ui.detail.GridItemDetails
import com.github.damontecres.wholphin.ui.playback.isBackwardButton
import com.github.damontecres.wholphin.ui.playback.isForwardButton
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import com.github.damontecres.wholphin.ui.redesign.AppText
import com.github.damontecres.wholphin.ui.redesign.LocalPageColors
import kotlinx.coroutines.delay
import kotlin.math.floor

private const val SCROLL_MS = 250

/** How long the counter stays after the last move */
private const val COUNTER_MS = 1500L

/** The room the letters take at the side of CardGrid: its padding & a letter */
internal val LettersWidth = 34.dp

/** The space above the first row in CardGrid, where the focused row stays */
private val GridTop = 16.dp

/** The focused row stays at the top and the grid moves below it, until there is nothing more to scroll */
@OptIn(ExperimentalFoundationApi::class)
private class TopRowScroll(
    val top: Float,
) : BringIntoViewSpec {
    @Suppress("DEPRECATION", "OVERRIDE_DEPRECATION")
    override val scrollAnimationSpec: AnimationSpec<Float> = tween(SCROLL_MS)

    override fun calculateScrollDistance(
        offset: Float,
        size: Float,
        containerSize: Float,
    ): Float = offset - top
}

/**
 * The position shown by the counter. Only the counter reads it: moving composes nothing else
 */
private class Counter(
    start: Int,
) {
    var position by mutableIntStateOf(start)
    var moves by mutableIntStateOf(0)

    /** The height of a row, to know which one is first once the end is reached */
    var rowHeight = 0

    fun moveTo(index: Int) {
        if (index == position) return
        position = index
        moves++
    }

    /** Where CardGrid's jumps go: they scroll the grid without moving the focus */
    fun jump(
        forward: Boolean,
        size: Int,
        columns: Int,
        viewport: Float,
        padding: Float,
        spacing: Float,
    ) {
        if (size == 0) return
        val rows =
            when {
                size >= 25_000 -> 500
                size >= 7_000 -> 50
                size >= 2_000 -> 15
                else -> 6
            }
        val last = (size - 1) / columns
        val pitch = rowHeight + spacing
        val scrollEnd = padding * 2 + (last + 1) * pitch - spacing - viewport
        val lastFirst = if (pitch > 0) (floor((scrollEnd - padding - rowHeight) / pitch).toInt() + 1).coerceAtLeast(0) else last
        val first = minOf(position / columns, lastFirst) * columns
        moveTo((first + (if (forward) 1 else -1) * rows * columns).coerceIn(0, size - 1))
    }
}

/** A small label at the corner, only while moving around the grid */
@Composable
private fun PositionCounter(
    counter: Counter,
    size: Int,
    modifier: Modifier = Modifier,
) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(counter.moves) {
        if (counter.moves == 0) return@LaunchedEffect
        visible = true
        delay(COUNTER_MS)
        visible = false
    }
    AnimatedVisibility(visible, modifier, enter = fadeIn(), exit = fadeOut()) {
        Text(
            text = "${counter.position + 1} / $size",
            color = PlayerTheme.Content,
            fontSize = AppText.Note,
            modifier =
                Modifier
                    .background(LocalPageColors.current.panel.copy(alpha = .95f), PlayerTheme.RowShape)
                    .padding(horizontal = 12.dp, vertical = 6.dp)
                    .testTag("library_counter"),
        )
    }
}

/** In place of the titles when there are none */
@Composable
internal fun EmptyText(
    text: String = stringResource(R.string.no_results),
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        color = PlayerTheme.ContentMuted,
        fontSize = AppText.Heading,
        textAlign = TextAlign.Center,
        modifier = modifier.testTag("empty_text"),
    )
}

/** The page's margins around [LibraryGrid]: the letters are past the last card, in the margin */
internal val GridSides = PaddingValues(start = SideRoom, end = SideRoom - LettersWidth)

/** The size of an image in a grid */
internal data class CellSize(
    val width: Dp,
    val height: Dp,
    val widthPx: Int,
)

/**
 * @param aspectRatio width / height of the images
 * @param card a card of [CellSize], with [GridItemDetails.mod] for the focus
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun <T : CardGridItem> LibraryGrid(
    items: List<T?>,
    columns: Int,
    spacing: Dp,
    aspectRatio: Float,
    onClickItem: (Int, T) -> Unit,
    onLongClickItem: (Int, T) -> Unit,
    onClickPlay: (Int, T) -> Unit,
    letterPosition: suspend (Char) -> Int,
    focusRequester: FocusRequester,
    showLetters: Boolean,
    initialPosition: Int,
    onPosition: (columns: Int, position: Int) -> Unit,
    modifier: Modifier = Modifier,
    card: @Composable (GridItemDetails<T>, CellSize) -> Unit,
) {
    val density = LocalDensity.current
    BoxWithConstraints(modifier.fillMaxSize().testTag("card_grid_area")) {
        // Known before the first card is measured, so the cards have their size from the start
        val cell =
            remember(maxWidth, columns, spacing, aspectRatio, density) {
                val width = ((maxWidth - LettersWidth - spacing * (columns - 1)) / columns).coerceAtLeast(1.dp)
                CellSize(
                    width = width,
                    height = width / aspectRatio.coerceAtLeast(AspectRatios.MIN),
                    widthPx = with(density) { width.roundToPx() },
                )
            }
        val scroll = remember(density) { TopRowScroll(with(density) { GridTop.toPx() }) }
        val counter = remember { Counter(initialPosition) }
        val content: @Composable (GridItemDetails<T>) -> Unit =
            remember(cell, card) {
                {
                    Box(Modifier.onSizeChanged { size -> counter.rowHeight = size.height }, propagateMinConstraints = true) {
                        card(it, cell)
                    }
                }
            }
        val moved by rememberUpdatedState(onPosition)
        val onMoved: (Int, Int) -> Unit =
            remember {
                { columnCount, index ->
                    counter.moveTo(index)
                    moved(columnCount, index)
                }
            }
        CardGrid(
            pager = items,
            onClickItem = onClickItem,
            onLongClickItem = onLongClickItem,
            onClickPlay = onClickPlay,
            letterPosition = letterPosition,
            gridFocusRequester = focusRequester,
            showJumpButtons = false,
            showLetterButtons = showLetters,
            modifier =
                Modifier.fillMaxSize().onPreviewKeyEvent {
                    val forward = isForwardButton(it)
                    if (it.type == KeyEventType.KeyUp && (forward || isBackwardButton(it))) {
                        with(density) {
                            counter.jump(forward, items.size, columns, maxHeight.toPx(), GridTop.toPx(), spacing.toPx())
                        }
                    }
                    // CardGrid makes the jump
                    false
                },
            showFooter = false,
            initialPosition = initialPosition,
            positionCallback = onMoved,
            cardContent = content,
            columns = columns,
            spacing = spacing,
            bringIntoViewSpec = scroll,
            letterButtons = { letters, current, onClick, lettersModifier -> Letters(letters, current, onClick, lettersModifier) },
            emptyText = { EmptyText() },
        )
        PositionCounter(
            counter,
            items.size,
            Modifier.align(Alignment.BottomEnd).padding(end = LettersWidth + 8.dp, bottom = 12.dp),
        )
    }
}
