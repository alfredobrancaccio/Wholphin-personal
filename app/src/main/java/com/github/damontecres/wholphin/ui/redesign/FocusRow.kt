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
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameMillis
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import kotlinx.coroutines.flow.collectLatest
import kotlin.math.abs
import kotlin.math.min

/**
 * How every row of the new interface moves under the focus. The focused element stays in the second
 * place, with the previous one at the left margin, until the end of the row is in sight: then, and
 * in a row which fits, the focus moves instead. That is: scroll = start of the previous element,
 * between 0 and the row's maximum.
 *
 * A single press moves at once, from where the row is. While a key is held the row runs at one
 * speed, an element every [stepMs], and the focus goes along with it: nothing starts or stops in
 * between. Released, it slows down until the focused element is in its place
 */
@Stable
class RowScroll(
    val state: LazyListState,
    private val scrollMs: Int,
    private val stepMs: Long,
) {
    private var focused by mutableStateOf<Int?>(null)

    /** 1 with the focus in the row: the cards without it step back. Read only while drawing */
    val others = Animatable(0f)
    private var active by mutableStateOf(false)

    /** Whether ← or → is being held down */
    var held by mutableStateOf(false)
        private set

    /** The way the pressed key goes: 1 to the next elements, -1 to the previous ones, 0 for none */
    private var pressed by mutableIntStateOf(0)

    /** The same, once the key is held */
    private var running by mutableIntStateOf(0)

    /** Of the row while running, in pixels a millisecond, & when it was last moved */
    private var speed = 0f
    private var movedAt = 0L
    private var lastWay = 1

    internal var rtl = false

    /** Moves the focus by one element that way, false if it did not go */
    internal var step: (Int) -> Boolean = { false }

    private val sizes = mutableMapOf<Int, Int>()
    private val elements = mutableMapOf<Int, Modifier>()

    /** For the element at [index], it has to be what takes the focus or around it */
    fun element(index: Int): Modifier =
        elements.getOrPut(index) {
            Modifier.onFocusChanged { if (it.hasFocus) focused = index }
        }

    /** For the row: a press goes on as usual, the repeats of a held key only keep it running */
    val keys: Modifier =
        Modifier
            .onPreviewKeyEvent {
                if (it.key != Key.DirectionLeft && it.key != Key.DirectionRight) return@onPreviewKeyEvent false
                if (it.type != KeyEventType.KeyDown) {
                    release()
                    return@onPreviewKeyEvent false
                }
                held = true
                val way = if ((it.key == Key.DirectionRight) != rtl) 1 else -1
                if (it.nativeKeyEvent.repeatCount == 0) {
                    running = 0
                    pressed = way
                    false
                } else {
                    pressed = way
                    running = way
                    true
                }
            }.onFocusChanged {
                active = it.hasFocus
                if (!it.hasFocus) release()
            }

    private fun release() {
        held = false
        pressed = 0
        running = 0
    }

    internal suspend fun dimOthers() {
        snapshotFlow { active }.collectLatest { others.animateTo(if (it) 1f else 0f, tween(Motion.FOCUS_MS)) }
    }

    /** The repeats of the system start late: the row would stand still before running */
    internal suspend fun startRunning() {
        snapshotFlow { pressed }.collectLatest { way ->
            if (way == 0) return@collectLatest
            val start = withFrameMillis { it }
            while (withFrameMillis { it } - start < Motion.HELD_MS) Unit
            // Were the app late, a release would be waiting: the keys are handled between the frames
            withFrameMillis {}
            withFrameMillis {}
            running = way
        }
    }

    internal suspend fun follow() {
        snapshotFlow { if (running != 0) running to null else 0 to focused }.collectLatest { (way, index) ->
            when {
                way != 0 -> run(way)
                index == null -> Unit
                speed > 0f -> brake(index)
                else -> settle(index)
            }
        }
    }

    /** How far the row is from where it has to be with the focus at [index], null if it is out of sight */
    private fun distanceTo(index: Int): Int? {
        val info = state.layoutInfo
        info.visibleItemsInfo.forEach { sizes[it.index] = it.size }
        val current = info.visibleItemsInfo.firstOrNull { it.index == index } ?: return null
        val previous = info.visibleItemsInfo.firstOrNull { it.index == index - 1 }
        return when {
            index == 0 -> current.offset
            previous != null -> previous.offset
            else -> current.offset - info.mainAxisItemSpacing - (sizes[index - 1] ?: current.size)
        }
    }

    private suspend fun settle(index: Int) {
        // The element may have just been added to the row
        withFrameNanos {}
        val distance = distanceTo(index)
        if (distance == null) {
            state.animateScrollToItem((index - 1).coerceAtLeast(0))
        } else if (distance != 0) {
            state.animateScrollBy(distance.toFloat(), tween(scrollMs, easing = LinearOutSlowInEasing))
        }
    }

    /** From an element to the next one */
    private fun pitch(index: Int): Float {
        val info = state.layoutInfo
        val size = sizes[index] ?: info.visibleItemsInfo.firstOrNull()?.size ?: 0
        return (size + info.mainAxisItemSpacing).coerceAtLeast(1).toFloat()
    }

    private fun canStep(way: Int): Boolean {
        val to = (focused ?: return false) + way
        return to >= 0 && to < state.layoutInfo.totalItemsCount
    }

    private suspend fun run(way: Int) {
        val first = focused ?: return
        lastWay = way
        distanceTo(first)
        val pace = pitch(first) / stepMs
        // To where the focus goes on: the row may still be arriving from the press
        var left = distanceTo(first)?.let { it * way }?.coerceAtLeast(0)?.toFloat() ?: 0f
        movedAt = withFrameNanos { it }
        state.scroll {
            while (true) {
                val now = withFrameNanos { it }
                val travel = pace * (now - movedAt) / NANOS
                movedAt = now
                left -= travel
                if (left <= 0f) {
                    if (!canStep(way) || !step(way)) break
                    left += pitch(focused ?: break)
                }
                val wanted = (distanceTo(focused ?: break) ?: break) * way
                val scrolled = if (wanted > 0) scrollBy(min(travel, wanted.toFloat()) * way) else 0f
                speed = if (abs(scrolled) > 0f) pace else 0f
            }
        }
        // At the end of the row: it waits for the key to be released
        speed = 0f
    }

    /** From the speed it has to a stop, on the focused element or, too close to it, on the next one */
    private suspend fun brake(index: Int) {
        val from = speed
        val distance = distanceTo(index)
        val way = lastWay
        speed = 0f
        if (distance == null) return settle(index)
        val scrollable = if (way > 0) state.canScrollForward else state.canScrollBackward && index > 1
        if (scrollable && canStep(way) && distance * way < pitch(index) * MIN_BRAKE) {
            speed = from
            if (step(way)) return
            speed = 0f
        }
        val total = abs(distance).toFloat()
        val sign = if (distance > 0) 1f else -1f
        val duration = 2 * total / from
        val start = movedAt
        var done = 0f
        state.scroll {
            while (done < total) {
                val time = (withFrameNanos { it } - start) / NANOS
                val part = (time / duration).coerceIn(0f, 1f)
                val to = if (part >= 1f) total else total * (2 * part - part * part)
                scrollBy((to - done) * sign)
                done = to
            }
        }
    }
}

private const val NANOS = 1_000_000f

/** Of an element: with less than this to go the row would stop short */
private const val MIN_BRAKE = .4f

@Composable
fun rememberRowScroll(
    state: LazyListState,
    scrollMs: Int = Motion.ROW_SCROLL_MS,
    stepMs: Long = Motion.CARD_REPEAT_MS,
): RowScroll {
    val scroll = remember(state) { RowScroll(state, scrollMs, stepMs) }
    val focusManager = LocalFocusManager.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    RewindsWithPage(state)
    SideEffect {
        scroll.rtl = rtl
        scroll.step = { focusManager.moveFocus(if ((it > 0) != rtl) FocusDirection.Right else FocusDirection.Left) }
    }
    LaunchedEffect(scroll) { scroll.startRunning() }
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
            modifier = modifier.readyAgain().then(scroll.keys),
            content = content,
        )
    }
}
