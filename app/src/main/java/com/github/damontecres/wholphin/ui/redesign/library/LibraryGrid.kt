package com.github.damontecres.wholphin.ui.redesign.library

/*
 * Wholphin-Personal redesign: the grid of the libraries. It is the app's CardGrid, with its letters,
 * jumps, "back to the top" and remembered position, given the new cards & scrolling
 */

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.github.damontecres.wholphin.ui.AspectRatios
import com.github.damontecres.wholphin.ui.detail.CardGrid
import com.github.damontecres.wholphin.ui.detail.CardGridItem
import com.github.damontecres.wholphin.ui.detail.GridItemDetails

private const val SCROLL_MS = 250

/** The room the letters take at the side of CardGrid: its padding & a button */
private val LettersWidth = 34.dp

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
    BoxWithConstraints(modifier.fillMaxSize()) {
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
        val content: @Composable (GridItemDetails<T>) -> Unit = remember(cell, card) { { card(it, cell) } }
        CardGrid(
            pager = items,
            onClickItem = onClickItem,
            onLongClickItem = onLongClickItem,
            onClickPlay = onClickPlay,
            letterPosition = letterPosition,
            gridFocusRequester = focusRequester,
            showJumpButtons = false,
            showLetterButtons = showLetters,
            modifier = Modifier.fillMaxSize(),
            initialPosition = initialPosition,
            positionCallback = onPosition,
            cardContent = content,
            columns = columns,
            spacing = spacing,
            bringIntoViewSpec = scroll,
        )
    }
}
