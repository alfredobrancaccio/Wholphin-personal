package com.github.damontecres.wholphin.ui.redesign

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.neverEqualPolicy
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.Dp
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filterNotNull

/**
 * How every row of the new interface moves under the focus. The focused element stays in the second
 * place, with the previous one at the left margin, until the end of the row is in sight: then, and
 * in a row which fits, the focus moves instead. That is: scroll = start of the previous element,
 * between 0 and the row's maximum.
 *
 * A new press moves on from where the row is. A held key is taken at most every [repeatMs]
 */
@Stable
class RowScroll(
    val state: LazyListState,
    private val scrollMs: Int,
    private val repeatMs: Long,
) {
    private var focused by mutableStateOf<Int?>(null, neverEqualPolicy())

    /** 1 with the focus in the row: the cards without it step back. Read only while drawing */
    val others = Animatable(0f)
    private var active by mutableStateOf(false)

    /** Whether ← or → is being held down */
    var held by mutableStateOf(false)
        private set

    private var lastStep = 0L
    private val sizes = mutableMapOf<Int, Int>()
    private val elements = mutableMapOf<Int, Modifier>()

    /** For the element at [index], it has to be what takes the focus or around it */
    fun element(index: Int): Modifier =
        elements.getOrPut(index) {
            Modifier.onFocusChanged { if (it.hasFocus) focused = index }
        }

    /** For the row: takes the held keys at their pace */
    val keys: Modifier =
        Modifier
            .onPreviewKeyEvent {
                if (it.key != Key.DirectionLeft && it.key != Key.DirectionRight) return@onPreviewKeyEvent false
                if (it.type != KeyEventType.KeyDown) {
                    held = false
                    return@onPreviewKeyEvent false
                }
                held = true
                val event = it.nativeKeyEvent
                // A single press answers at once, only the repeats of a held key are dropped
                if (event.repeatCount > 0 && event.eventTime - lastStep < repeatMs) {
                    true
                } else {
                    lastStep = event.eventTime
                    false
                }
            }.onFocusChanged {
                active = it.hasFocus
                if (!it.hasFocus) held = false
            }

    internal suspend fun dimOthers() {
        snapshotFlow { active }.collectLatest { others.animateTo(if (it) 1f else 0f, tween(Motion.FOCUS_MS)) }
    }

    internal suspend fun follow() {
        snapshotFlow { focused }.filterNotNull().collectLatest { index ->
            // The element may have just been added to the row
            withFrameNanos {}
            val info = state.layoutInfo
            info.visibleItemsInfo.forEach { sizes[it.index] = it.size }
            val current = info.visibleItemsInfo.firstOrNull { it.index == index }
            if (current == null) {
                state.animateScrollToItem((index - 1).coerceAtLeast(0))
                return@collectLatest
            }
            val previous = info.visibleItemsInfo.firstOrNull { it.index == index - 1 }
            val distance =
                when {
                    index == 0 -> current.offset
                    previous != null -> previous.offset
                    else -> current.offset - info.mainAxisItemSpacing - (sizes[index - 1] ?: current.size)
                }
            if (distance != 0) {
                state.animateScrollBy(distance.toFloat(), tween(scrollMs, easing = LinearOutSlowInEasing))
            }
        }
    }
}

@Composable
fun rememberRowScroll(
    state: LazyListState,
    scrollMs: Int = Motion.ROW_SCROLL_MS,
    repeatMs: Long = Motion.CARD_REPEAT_MS,
): RowScroll {
    val scroll = remember(state) { RowScroll(state, scrollMs, repeatMs) }
    LaunchedEffect(scroll) { scroll.follow() }
    LaunchedEffect(scroll) { scroll.dimOthers() }
    return scroll
}

/** The row a card is in, null in a grid */
val LocalFocusRow = staticCompositionLocalOf<RowScroll?> { null }

/** The row itself never scrolls for the focus: [RowScroll] does */
@OptIn(ExperimentalFoundationApi::class)
internal object StayingSpec : BringIntoViewSpec {
    override fun calculateScrollDistance(
        offset: Float,
        size: Float,
        containerSize: Float,
    ): Float = 0f
}

/** A LazyRow moved by [scroll]. Each item takes [RowScroll.element] */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FocusRow(
    scroll: RowScroll,
    horizontalArrangement: Arrangement.Horizontal,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    verticalAlignment: Alignment.Vertical = Alignment.Top,
    content: LazyListScope.() -> Unit,
) {
    CompositionLocalProvider(LocalBringIntoViewSpec provides StayingSpec, LocalFocusRow provides scroll) {
        LazyRow(
            state = scroll.state,
            horizontalArrangement = horizontalArrangement,
            contentPadding = contentPadding,
            verticalAlignment = verticalAlignment,
            modifier = modifier.then(scroll.keys),
            content = content,
        )
    }
}
