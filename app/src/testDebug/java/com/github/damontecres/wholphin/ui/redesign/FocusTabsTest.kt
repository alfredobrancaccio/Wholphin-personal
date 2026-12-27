package com.github.damontecres.wholphin.ui.redesign

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Surface
import com.github.damontecres.wholphin.ui.theme.WholphinTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The common tabs and how rows move under the focus */
@OptIn(ExperimentalTestApi::class)
@Config(sdk = [34], qualifiers = "it-w960dp-h540dp-land-mdpi")
@RunWith(RobolectricTestRunner::class)
class FocusTabsTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private var chosen by mutableIntStateOf(0)
    private val chose = mutableListOf<Int>()
    private val rested = mutableListOf<Int>()
    private val confirmed = mutableListOf<Int>()

    private fun showTabs(count: Int) {
        val first = FocusRequester()
        composeTestRule.setContent {
            WholphinTheme {
                CompositionLocalProvider(LocalStartMargin provides 48.dp) {
                    FocusTabs(
                        tabs = List(count) { FocusTab("Stagione ${it + 1}") },
                        chosen = chosen,
                        onChoose = {
                            chosen = it
                            chose += it
                        },
                        onConfirm = { confirmed += it },
                        onRest = { rested += it },
                        chosenRequester = first,
                        tabModifier = { Modifier.testTag("tab_$it") },
                    )
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.runOnIdle { first.requestFocus() }
        settle()
        rested.clear()
    }

    private lateinit var cards: LazyListState
    private var frame = 0L
    private var timed by mutableStateOf(false)

    private fun showCards(count: Int) {
        val first = FocusRequester()
        composeTestRule.setContent {
            cards = rememberLazyListState()
            LaunchedEffect(timed) { while (timed) withFrameMillis { frame = it } }
            val scroll = rememberRowScroll(cards)
            FocusRow(
                scroll = scroll,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(horizontal = 48.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                items(count) { index ->
                    Surface(
                        onClick = {},
                        modifier =
                            scroll
                                .element(index)
                                .then(if (index == 0) Modifier.focusRequester(first) else Modifier)
                                .testTag("card_$index"),
                    ) {
                        Box(Modifier.size(200.dp, 100.dp))
                    }
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.runOnIdle { first.requestFocus() }
        settle()
    }

    private fun settle() {
        composeTestRule.waitForIdle()
        composeTestRule.mainClock.advanceTimeBy(800)
        composeTestRule.waitForIdle()
    }

    private fun press(
        key: Key,
        times: Int = 1,
    ) = repeat(times) {
        composeTestRule.onRoot().performKeyInput { pressKey(key) }
        settle()
    }

    /** The left edge of an element, in dp */
    private fun left(tag: String) =
        composeTestRule
            .onNodeWithTag(tag)
            .fetchSemanticsNode()
            .positionInRoot.x

    /**
     * From the second element the focus stays in the second place with the previous one at the
     * margin, until the last one is in sight. The same coming back
     */
    private fun checkRule(
        prefix: String,
        count: Int,
        spacing: Float,
    ) {
        val margin = 48f
        val start = left("${prefix}_0")
        assertEquals(margin, start, 1f)

        fun check(index: Int) {
            composeTestRule.onNodeWithTag("${prefix}_$index").assertIsFocused()
            val node = composeTestRule.onNodeWithTag("${prefix}_$index").fetchSemanticsNode()
            val right = node.positionInRoot.x + node.size.width
            assert(node.positionInRoot.x >= margin - 1 && right <= 960 - margin + 1) { "$index out of the margins" }
            if (index == 0) {
                assertEquals(margin, node.positionInRoot.x, 1f)
                return
            }
            val previous = composeTestRule.onNodeWithTag("${prefix}_${index - 1}").fetchSemanticsNode()
            val atMargin = kotlin.math.abs(previous.positionInRoot.x - margin) <= 1
            // Else the row is at its end, the last element against the margin
            if (!atMargin) {
                val last = composeTestRule.onNodeWithTag("${prefix}_${count - 1}").fetchSemanticsNode()
                assertEquals(960 - margin, last.positionInRoot.x + last.size.width, 2f)
            } else {
                assertEquals(margin + previous.size.width + spacing, node.positionInRoot.x, 2f)
            }
        }
        for (index in 1 until count) {
            press(Key.DirectionRight)
            check(index)
        }
        for (index in count - 2 downTo 0) {
            press(Key.DirectionLeft)
            check(index)
        }
    }

    @Test
    fun theFocusOpensATabAndOkGoesToItsContents() {
        showTabs(4)
        press(Key.DirectionRight)
        assertEquals(listOf(1), chose)
        assertEquals(listOf(1), rested)
        composeTestRule.onNodeWithTag("tab_1").assertIsFocused()
        assertEquals(emptyList<Int>(), confirmed)
        press(Key.DirectionCenter)
        assertEquals(listOf(1), confirmed)
    }

    @Test
    fun aHeldKeyGoesAtItsPaceAndAsksOnlyForWhereItStops() {
        showTabs(20)
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.onRoot().performKeyInput {
            keyDown(Key.DirectionRight)
            // Repeats start after half a second, then every 50 ms
            advanceEventTime(1400)
            keyUp(Key.DirectionRight)
        }
        assert(rested.isEmpty()) { rested }
        composeTestRule.mainClock.autoAdvance = true
        settle()
        // The press, then one every 300 ms of the 900 of repeats
        assert(chosen in 3..5) { chosen }
        assertEquals(listOf(chosen), rested)
    }

    @Test
    fun manyTabsFollowTheRule() {
        showTabs(20)
        checkRule("tab", 20, 8f)
    }

    @Test
    fun manyCardsFollowTheRule() {
        showCards(20)
        checkRule("card", 20, 16f)
    }

    /** How far the row of cards has gone, each one is 216 with its space */
    private fun travelled() = cards.firstVisibleItemIndex * 216 + cards.firstVisibleItemScrollOffset

    /** Holds [key] for [ms], then lets the row stop. How far it went in 16 ms, frame by frame, before & after the release */
    private fun hold(
        key: Key,
        ms: Int,
    ): Pair<List<Float>, List<Float>> {
        composeTestRule.mainClock.autoAdvance = false
        timed = true
        composeTestRule.mainClock.advanceTimeBy(48)
        var last = travelled()
        var time = frame

        fun frames(count: Int) =
            List(count) {
                composeTestRule.onRoot().performKeyInput { advanceEventTime(16) }
                composeTestRule.mainClock.advanceTimeByFrame()
                composeTestRule.waitForIdle()
                // Now and then the clock of the tests goes two frames at once
                val frames = ((frame - time) / 16f).coerceAtLeast(1f)
                time = frame
                val moved = travelled() - last
                last += moved
                moved / frames
            }
        composeTestRule.onRoot().performKeyInput { keyDown(key) }
        val held = frames(ms / 16)
        composeTestRule.onRoot().performKeyInput { keyUp(key) }
        val after = frames(60)
        timed = false
        composeTestRule.mainClock.advanceTimeBy(48)
        composeTestRule.mainClock.autoAdvance = true
        return held to after
    }

    @Test
    fun aHeldKeyMovesTheRowAtOneSpeed() {
        showCards(60)
        press(Key.DirectionRight, 2)
        for ((key, way) in listOf(Key.DirectionRight to 1, Key.DirectionLeft to -1)) {
            val (held, after) = hold(key, 3000)
            // Once it runs: a card every 150 ms, the same in every frame
            val running = held.drop(40)
            running.forEach { assertEquals("$running", 216 * 16 / 150f, it * way.toFloat(), 1.5f) }
            // Released, it only slows down, and stops on a whole card
            val slowing = after.map { it * way }
            slowing.zipWithNext { a, b -> assert(b <= a + 1.5f) { "$slowing" } }
            assert(slowing.count { it > 0 } in 5..30) { "$slowing" }
            assertEquals(0, travelled() % 216)
            composeTestRule.onNodeWithTag("card_${travelled() / 216 + 1}").assertIsFocused()
        }
    }

    @Test
    fun aHeldKeyStopsOnTheFirstAndTheLastCard() {
        showCards(12)
        hold(Key.DirectionRight, 4000)
        composeTestRule.onNodeWithTag("card_11").assertIsFocused()
        hold(Key.DirectionLeft, 4000)
        composeTestRule.onNodeWithTag("card_0").assertIsFocused()
        assertEquals(0, travelled())
    }

    @Test
    fun aSinglePressAnswersAtOnce() {
        showCards(12)
        press(Key.DirectionRight, 2)
        val (held, after) = hold(Key.DirectionRight, 96)
        composeTestRule.onNodeWithTag("card_3").assertIsFocused()
        assert(held.take(3).sum() > 40) { "$held" }
        assertEquals(216 * 2, travelled())
    }

    @Test
    fun aShortRowDoesNotMove() {
        showCards(3)
        press(Key.DirectionRight, 2)
        assertEquals(48f, left("card_0"), 1f)
        composeTestRule.onNodeWithTag("card_2").assertIsFocused()
        press(Key.DirectionLeft, 2)
        assertEquals(48f, left("card_0"), 1f)
    }
}
