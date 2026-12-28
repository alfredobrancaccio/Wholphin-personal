package com.github.damontecres.wholphin.ui.redesign

import android.view.KeyEvent
import android.view.View
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.lazy.layout.PrefetchRequest
import androidx.compose.foundation.lazy.layout.PrefetchRequestScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Composer
import androidx.compose.runtime.CompositionTracer
import androidx.compose.runtime.InternalComposeTracingApi
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import org.robolectric.shadows.ShadowBuild
import kotlin.math.abs
import androidx.compose.foundation.R as FoundationR

/**
 * How a page moves up & down with the remote control, a frame at a time. What the lists prepare ahead
 * has only the time a slow device leaves between two frames: each composable takes [COST_NS] of it
 *
 * @param row the test tags of the rows, their beginning
 */
@OptIn(ExperimentalFoundationApi::class, InternalComposeTracingApi::class)
internal class ScrollBench(
    private val rule: ComposeContentTestRule,
    private val row: String,
) {
    /** @param moved how far down the page went, in pixels: null if no row is still there to tell it */
    data class Frame(
        val moved: Float?,
        val cards: Int,
        val work: Int,
    )

    private lateinit var view: View
    private var frameTime = 0L
    private var lastFrame = 0L
    private var preparing = false
    private var work = 0
    private var cards = 0

    private val scheduler =
        object : PagePrefetch {
            val requests = ArrayDeque<PrefetchRequest>()

            override fun schedulePrefetch(prefetchRequest: PrefetchRequest) {
                requests += prefetchRequest
            }
        }

    /** What is left of a frame after what was composed in it */
    private fun prepare() {
        val budget = FRAME_NS - DRAW_NS - work * COST_NS
        work = 0
        preparing = true
        val scope =
            object : PrefetchRequestScope {
                // Compose also takes the true time off: much smaller than this, however slow the computer is
                override fun availableTimeNanos() = (budget - work * COST_NS).coerceAtLeast(0) * 10_000
            }
        while (scheduler.requests.isNotEmpty() && scope.availableTimeNanos() > 0) {
            val more = with(scheduler.requests.first()) { scope.execute() }
            if (more) break
            scheduler.requests.removeFirst()
        }
        preparing = false
        work = 0
    }

    /** Before the content */
    fun start() {
        // Lists prepare nothing ahead when they see they are in Robolectric
        ShadowBuild.setFingerprint("test")
        rule.mainClock.autoAdvance = false
        Composer.setTracer(
            object : CompositionTracer {
                override fun isTraceInProgress() = true

                override fun traceEventEnd() = Unit

                override fun traceEventStart(
                    key: Int,
                    dirty1: Int,
                    dirty2: Int,
                    info: String,
                ) {
                    work++
                    val name = info.substringBefore(" (").substringAfterLast('.')
                    if (name == "MediaCard" && !preparing) cards++
                }
            },
        )
    }

    fun stop() = Composer.setTracer(null)

    /** Around the content */
    @Composable
    fun Content(content: @Composable () -> Unit) {
        view = LocalView.current
        view.setTag(FoundationR.id.compose_prefetch_scheduler, scheduler)
        LaunchedEffect(Unit) { while (true) withFrameMillis { frameTime = it } }
        content()
    }

    private fun rows(): Map<String, Float> =
        rule
            .onAllNodes(
                SemanticsMatcher("row") { it.config.getOrNull(SemanticsProperties.TestTag)?.startsWith(row) == true },
                useUnmergedTree = true,
            ).fetchSemanticsNodes(false)
            // Those prepared ahead have no place yet, the focused one is kept when out of sight
            .filter { it.layoutInfo.isPlaced && it.boundsInRoot.height > 0 }
            .associate { it.config[SemanticsProperties.TestTag] to it.positionInRoot.y }

    private var before = emptyMap<String, Float>()

    fun frame(): Frame {
        work = 0
        cards = 0
        rule.mainClock.advanceTimeByFrame()
        rule.waitForIdle()
        val now = rows()
        val deltas = now.mapNotNull { (tag, y) -> before[tag]?.let { it - y } }.sorted()
        // Now and then the clock of the tests goes two frames at once
        val frames = ((frameTime - lastFrame) / 16f).coerceAtLeast(1f)
        lastFrame = frameTime
        val moved = if (deltas.isEmpty()) null.takeIf { before.isNotEmpty() } else deltas[deltas.size / 2] / frames
        before = now
        val result = Frame(moved, cards, work)
        rule.runOnUiThread { prepare() }
        return result
    }

    fun frames(ms: Int) = List(ms / 16) { frame() }

    /** Where the focused card is: at rest it is the same place in every row */
    fun focusedTop(): Float =
        rule
            .onNode(isFocused())
            .fetchSemanticsNode()
            .positionInRoot.y

    private fun send(
        action: Int,
        code: Int,
        repeat: Int = 0,
    ) = rule.runOnUiThread {
        view.dispatchKeyEvent(KeyEvent(0L, rule.mainClock.currentTime, action, code, repeat))
    }

    private fun code(down: Boolean) = if (down) KeyEvent.KEYCODE_DPAD_DOWN else KeyEvent.KEYCODE_DPAD_UP

    fun tap(code: Int) {
        send(KeyEvent.ACTION_DOWN, code)
        send(KeyEvent.ACTION_UP, code)
    }

    /** [times] presses, one every [every] ms, then until it stops */
    fun press(
        down: Boolean,
        times: Int = 1,
        every: Int = 100,
    ): List<Frame> =
        List(times) {
            send(KeyEvent.ACTION_DOWN, code(down))
            val held = frames(48)
            send(KeyEvent.ACTION_UP, code(down))
            held + frames(if (it == times - 1) 1000 else every - 48)
        }.flatten()

    /** Held for [ms], repeated by the system after 400 ms & then every 50: before & after the release */
    fun hold(
        down: Boolean,
        ms: Int,
        each: (Int) -> Unit = {},
    ): Pair<List<Frame>, List<Frame>> {
        send(KeyEvent.ACTION_DOWN, code(down))
        var repeats = 0
        val held =
            List(ms / 16) {
                val at = it * 16
                if (at >= 400 + repeats * 50) send(KeyEvent.ACTION_DOWN, code(down), ++repeats)
                frame().also { _ -> each(it) }
            }
        send(KeyEvent.ACTION_UP, code(down))
        return held to frames(1000)
    }

    companion object {
        private const val FRAME_NS = 16_666_667L

        /** Taken by drawing */
        private const val DRAW_NS = 6_000_000L

        /** A card is about 85 composables: 8 ms, as on a small device */
        private const val COST_NS = 100_000L

        fun List<Frame>.text() =
            joinToString(" ") { f -> (f.moved?.let { "%.0f".format(it) } ?: "SALTO") + (if (f.cards > 0) "(${f.cards})" else "") }

        /** How many times it had almost stopped & went off again */
        fun List<Frame>.restarts(): Int {
            var slow = false
            var times = 0
            dropWhile { abs(it.moved ?: 0f) <= FAST }.forEach {
                val speed = abs(it.moved ?: 0f)
                if (speed <= SLOW) slow = true
                if (slow && speed > FAST) {
                    slow = false
                    times++
                }
            }
            return times
        }

        private const val SLOW = 3f
        private const val FAST = 12f
    }
}
