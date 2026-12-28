package com.github.damontecres.wholphin.ui.redesign

/*
 * Wholphin-Personal redesign: how a page of rows moves up & down under the focus. The same for all of
 * them, as RowScroll is for the cards along a row
 */

import androidx.compose.foundation.gestures.ScrollScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameMillis
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.invalidateMeasurement
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sign

/**
 * Brings the focused row to its place, the start of the list, with one movement that never starts
 * again: where the page has to go is looked at in every frame, so a new press only makes it go
 * further, from the speed it has. While a key is held the page runs at one speed, a row every
 * [stepMs], and the focus goes along with it. Released, it slows down on a whole row
 *
 * @param near less than this to go, in pixels, is as good as arrived for who waits for the end
 * @param shift how far above the start of the list the row goes, in pixels
 * @param placeAtOnce the first time the page is put there without a movement
 */
@Stable
class PageScroll(
    val state: LazyListState,
    private val near: Float,
    private val shift: Int = 0,
    placeAtOnce: Boolean = true,
    private val stepMs: Long = Motion.CARD_REPEAT_MS,
) {
    /** The row which has to be in its place, by its index in the list: -1 for none */
    internal var target: () -> Int = { -1 }

    /** Moves the focus by one row that way, false if there is none */
    internal var step: (Int) -> Boolean = { false }

    /** A press, or a repeat with nowhere left to go that way: whether it was handled */
    internal var press: (Int) -> Boolean = { false }

    private var moving by mutableStateOf(false)

    /** Whether it moves, or is about to: what is heavy waits for the end */
    private val busy by derivedStateOf { moving || pressed != 0 }

    /** The way the pressed key goes: 1 down, -1 up, 0 for none */
    private var pressed by mutableIntStateOf(0)

    /** The same, once the key is held */
    private var running by mutableIntStateOf(0)

    /** In pixels a millisecond, down is positive */
    private var speed = 0f
    private var placed = !placeAtOnce
    private var lastPress = 0L

    /** Of the rows seen so far, for those out of sight */
    private val sizes = mutableMapOf<Int, Int>()

    /** For the list */
    val keys: Modifier =
        Modifier
            .onPreviewKeyEvent {
                if (it.key != Key.DirectionUp && it.key != Key.DirectionDown) return@onPreviewKeyEvent false
                if (it.type != KeyEventType.KeyDown) {
                    release()
                    return@onPreviewKeyEvent false
                }
                val way = if (it.key == Key.DirectionDown) 1 else -1
                val event = it.nativeKeyEvent
                if (event.repeatCount == 0) {
                    running = 0
                    pressed = way
                    lastPress = event.eventTime
                    press(way)
                } else {
                    val more = target() + way in 0 until state.layoutInfo.totalItemsCount
                    if (more || moving) {
                        pressed = way
                        running = way
                        true
                    } else if (event.eventTime - lastPress < stepMs) {
                        true
                    } else {
                        // At the end of the rows, and still: on to what comes after them
                        lastPress = event.eventTime
                        press(way)
                    }
                }
            }.onFocusChanged { if (!it.hasFocus) release() }

    private fun release() {
        pressed = 0
        running = 0
    }

    /** The repeats of the system start late: the page would stand still before running */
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

    /** Until it has been still for a moment */
    suspend fun rest() {
        while (true) {
            snapshotFlow { busy }.first { !it }
            delay(RedesignTokens.STORY_WAIT_MS)
            if (!busy) return
        }
    }

    /** Tells [allStill] */
    internal suspend fun tell() {
        snapshotFlow { busy }.collectLatest { on ->
            if (!on) return@collectLatest
            busyPages.update { it + 1 }
            try {
                awaitCancellation()
            } finally {
                busyPages.update { it - 1 }
            }
        }
    }

    internal suspend fun follow() {
        snapshotFlow { target() to running }.collect {
            val index = target()
            if (index < 0) return@collect
            val distance = distanceTo(index)
            if (distance == null || (!placed && distance != 0f)) {
                placed = true
                state.scrollToItem(index, shift)
                return@collect
            }
            placed = true
            if (distance != 0f || running != 0) {
                try {
                    state.scroll { move() }
                } catch (_: CancellationException) {
                    // The list was put elsewhere, unless the page itself is gone
                    currentCoroutineContext().ensureActive()
                } finally {
                    speed = 0f
                    moving = false
                }
            }
        }
    }

    /** How far down the page has to go for that row, null if it is far from what is on screen */
    private fun distanceTo(index: Int): Float? = offsetOf(index)?.plus(shift)

    private fun offsetOf(index: Int): Float? {
        val visible = state.layoutInfo.visibleItemsInfo
        if (visible.isEmpty()) return null
        visible.forEach { sizes[it.index] = it.size }
        visible.firstOrNull { it.index == index }?.let { return it.offset.toFloat() }
        val first = visible.first()
        val last = visible.last()
        val usual = visible.sumOf { it.size } / visible.size

        fun size(range: IntRange) = range.sumOf { sizes[it] ?: usual }.toFloat()
        return when {
            index > last.index + FAR || index < first.index - FAR -> null
            index > last.index -> last.offset + last.size + size(last.index + 1 until index)
            else -> first.offset - size(index until first.index)
        }
    }

    private suspend fun ScrollScope.move() {
        var last = 0L
        var index = target()
        var pace = 0f
        var going = false
        var braking = false
        // The list moves by whole pixels: what it still has to
        var expected = Float.NaN
        while (true) {
            val now = withFrameNanos { it }
            // A frame which took too long is not made up for with a leap
            val time = if (last == 0L) FRAME_MS else min((now - last) / NANOS, MAX_FRAME_MS)
            last = now
            val way = running
            val wanted = target()
            if (wanted >= 0 && wanted != index) {
                // Pressed again: on from here, at the speed it has
                braking = false
                index = wanted
                expected = Float.NaN
            }
            var left = distanceTo(index) ?: return
            if (abs(left - expected) <= 1f) left = expected

            /** On to the next row that way */
            fun next(way: Int): Boolean {
                if (index + way !in 0 until state.layoutInfo.totalItemsCount || !step(way)) return false
                index = target()
                left = distanceTo(index) ?: return false
                return true
            }

            // The last row is stopped at, not run into
            val ran = going
            val more = index + (if (way != 0) way else speed.sign.toInt()) in 0 until state.layoutInfo.totalItemsCount
            going = way != 0 && more
            if (going) {
                if (pace == 0f) pace = (sizes[index] ?: 0).coerceAtLeast(1) / stepMs.toFloat()
                if (left * way <= pace * time) going = next(way)
                braking = going
            } else if (ran && more && abs(left) < (sizes[index] ?: 0) * MIN_BRAKE) {
                // Released too close to stop there without a jolt
                next(speed.sign.toInt())
            }
            val before = speed
            val moved: Float
            if (going) {
                val change = pace * time / START_MS
                speed += (pace * way - speed).coerceIn(-change, change)
                moved = (before + speed) / 2 * time
            } else if (braking && left * speed > 0) {
                speed -= speed * speed / (2 * left) * time
                moved = if (speed * before <= 0 || abs(left) < 1f) left else (before + speed) / 2 * time
            } else {
                // A spring which arrives without going past
                braking = false
                if (left * speed >= 0) speed = min(abs(speed), STIFFNESS * abs(left)) * speed.sign
                val pull = -speed + STIFFNESS * left
                val fade = exp(-STIFFNESS * time)
                moved = left - (left + pull * time) * fade
                speed = -(-speed - STIFFNESS * pull * time) * fade
            }
            val rest = left - moved
            val arrived = !going && abs(rest) < STOP && abs(speed) < STOP / FRAME_MS
            moving = going || abs(rest) > near
            scrollBy(if (arrived) left else moved)
            expected = rest
            // What came in the meantime starts it again: see follow
            if (arrived) return
        }
    }

    companion object {
        private val busyPages = MutableStateFlow(0)

        /** Whether no page is on its way */
        fun isStill(): Boolean = busyPages.value == 0

        /** Until no page is on its way, for what is not in one: the backdrop behind them all */
        suspend fun allStill() {
            busyPages.first { it == 0 }
        }
    }
}

private const val NANOS = 1_000_000f
private const val FRAME_MS = 1000f / 60
private const val MAX_FRAME_MS = 50f

/** Of the spring, for a millisecond: a row is in its place in about [Motion.MOVE_MS] */
private const val STIFFNESS = .022f

/** How long a held key takes to reach its speed */
private const val START_MS = 100f

/** In pixels: closer than this it is there */
private const val STOP = 1f

/** Of a row: with less than this to go the page would stop short */
private const val MIN_BRAKE = .4f

/** Rows further than these from what is on screen are not travelled to */
private const val FAR = 4

private val Near = 6.dp

/** The page a row is in, null elsewhere */
val LocalPageScroll = staticCompositionLocalOf<PageScroll?> { null }

/**
 * @param target the index of the focused row, read in every frame
 * @param step moves the focus by one row, 1 down & -1 up: false if it did not go
 * @param press what a press does, whether it was handled
 * @param shift see [PageScroll]
 */
@Composable
internal fun rememberPageScroll(
    state: LazyListState,
    target: () -> Int,
    step: (Int) -> Boolean,
    press: (Int) -> Boolean = { false },
    shift: Dp = 0.dp,
    placeAtOnce: Boolean = true,
): PageScroll {
    val density = LocalDensity.current
    val scroll =
        remember(state, density) {
            with(density) { PageScroll(state, Near.toPx(), shift.roundToPx(), placeAtOnce) }
        }
    scroll.target = target
    scroll.step = step
    scroll.press = press
    LaunchedEffect(scroll) { scroll.startRunning() }
    LaunchedEffect(scroll) { scroll.follow() }
    LaunchedEffect(scroll) { scroll.tell() }
    return scroll
}

/**
 * For everything between a page of rows & the cards of each one. A list gives the place of a row which
 * is gone to the next one, & prepares it before it is seen: but it is not measured, since it seems the
 * same as before, and that work falls on the frame in which it appears. So it says it has changed
 */
internal fun Modifier.readyAgain(): Modifier = this then ReadyAgain

private data object ReadyAgain : ModifierNodeElement<ReadyAgainNode>() {
    override fun create() = ReadyAgainNode()

    override fun update(node: ReadyAgainNode) = Unit

    override fun InspectorInfo.inspectableProperties() {
        name = "readyAgain"
    }
}

private class ReadyAgainNode :
    Modifier.Node(),
    LayoutModifierNode {
    override fun onAttach() = invalidateMeasurement()

    override fun MeasureScope.measure(
        measurable: Measurable,
        constraints: Constraints,
    ): MeasureResult {
        val content = measurable.measure(constraints)
        return layout(content.width, content.height) { content.place(0, 0) }
    }
}
