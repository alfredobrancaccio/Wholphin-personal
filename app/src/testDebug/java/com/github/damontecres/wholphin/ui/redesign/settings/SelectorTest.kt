package com.github.damontecres.wholphin.ui.redesign.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.preferences.AppPreference
import com.github.damontecres.wholphin.preferences.AppSwitchPreference
import com.github.damontecres.wholphin.ui.preferences.PreferenceGroup
import com.github.damontecres.wholphin.ui.theme.WholphinTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@OptIn(ExperimentalTestApi::class)
@Config(sdk = [34], qualifiers = "it-w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@RunWith(RobolectricTestRunner::class)
class SelectorTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private var saved by mutableStateOf(3)
    private val applied = mutableListOf<Int>()

    private val titles = listOf(R.string.enabled, R.string.disabled, R.string.yes, R.string.no)
    private val lines =
        titles.map {
            AppSwitchPreference<Unit>(title = it, defaultValue = false, getter = { false }, setter = { p, _ -> p })
        }

    private fun show(
        live: Boolean = false,
        options: List<Int> = (1..40).toList(),
        title: String = "Valore",
        description: String? = null,
        height: Dp? = null,
        selector: Int = 0,
    ) {
        composeTestRule.setContent {
            WholphinTheme {
                Box(height?.let { Modifier.fillMaxWidth().height(it) } ?: Modifier.fillMaxSize()) {
                    SettingsLayout<Unit>(
                        title = "Prova",
                        groups = listOf(PreferenceGroup(R.string.enabled, lines.map { it as AppPreference<Unit, out Any?> })),
                        value = {},
                    ) { preference, modifier ->
                        if (preference === lines[selector] && !removed) {
                            SelectorRow(
                                title = title,
                                description = description,
                                options = options,
                                value = saved,
                                label = { "$it secondi" },
                                onSelect = {
                                    saved = it
                                    applied += it
                                },
                                live = live,
                                modifier = modifier,
                            )
                        } else {
                            SettingRow(title = "Altra ${lines.indexOf(preference)}", onClick = {}, modifier = modifier)
                        }
                    }
                }
            }
        }
        settle()
    }

    /** How far the value above & the one below are from the chosen one */
    private fun distances(): Pair<Float, Float> {
        fun middle(tag: String) =
            composeTestRule.onNodeWithTag(tag, useUnmergedTree = true).getBoundsInRoot().let { (it.top + it.bottom).value / 2 }
        val value = middle("selector_value")
        assertEquals(value, middle("selector_arrows"), 2f)
        return value - middle("selector_above") to middle("selector_below") - value
    }

    private fun evenlyApart(description: String?) {
        show(description = description)
        press(Key.DirectionCenter)
        val (above, below) = distances()
        assertEquals(above, below, 1.5f)
    }

    @Test
    fun evenlyApartWithAnExplanationOfOneLine() = evenlyApart("Vale solo per i film")

    @Test
    fun evenlyApartWithALongExplanation() = evenlyApart("Una spiegazione lunga che va a capo più volte. ".repeat(6))

    @Test
    fun evenlyApartWithoutAnExplanation() = evenlyApart(null)

    private var removed by mutableStateOf(false)

    /** A line low enough to move before it opens. The clock stands: nothing moves between the keys */
    private fun openLow(then: Key) {
        show(height = 200.dp, selector = 2)
        press(Key.DirectionDown, Key.DirectionDown)
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.onRoot().performKeyInput { pressKey(Key.DirectionCenter) }
        composeTestRule.waitForIdle()
        // Still on its way
        assertEquals(0, count("selector_value"))
        composeTestRule.onRoot().performKeyInput { pressKey(then) }
        composeTestRule.mainClock.autoAdvance = true
        settle()
    }

    @Test
    fun aKeyPressedWhileTheLineMovesDoesNotLeaveIt() {
        openLow(Key.DirectionDown)
        assertShown(3)
        press(Key.DirectionUp)
        assertShown(4)
    }

    @Test
    fun aSecondOkDoesNotOpenItTwice() {
        openLow(Key.DirectionCenter)
        assertShown(3)
        press(Key.DirectionUp, Key.DirectionCenter)
        assertEquals(listOf(4), applied)
        assertEquals(0, count("selector_value"))
    }

    @Test
    fun aLineRemovedWhileChoosingLeavesThePageAsItWas() {
        show()
        press(Key.DirectionCenter)
        assertEquals(1, count("selector_above"))
        removed = true
        settle()
        assertEquals(0, count("selector_above"))
        assertEquals(0, count("selector_value"))
    }

    private fun settle() {
        composeTestRule.waitForIdle()
        composeTestRule.mainClock.advanceTimeBy(600)
        composeTestRule.waitForIdle()
    }

    private fun press(
        first: Key,
        second: Key? = null,
        third: Key? = null,
    ) {
        listOfNotNull(first, second, third).forEach { key ->
            composeTestRule.onRoot().performKeyInput { pressKey(key) }
            settle()
        }
    }

    private fun count(tag: String) = composeTestRule.onAllNodesWithTag(tag, useUnmergedTree = true).fetchSemanticsNodes().size

    private fun assertShown(value: Int) = composeTestRule.onNodeWithTag("selector_value", useUnmergedTree = true).assertTextEquals("$value")

    @Test
    fun okOpensAndKeepsBackAndLeftPutBack() {
        show()
        press(Key.DirectionCenter)
        assertShown(3)
        composeTestRule.onNodeWithTag("selector_above", useUnmergedTree = true).assertTextEquals("4")
        composeTestRule.onNodeWithTag("selector_below", useUnmergedTree = true).assertTextEquals("2")
        composeTestRule.onNodeWithText("Da 1 a 40", useUnmergedTree = true).assertExists()
        press(Key.DirectionUp, Key.DirectionUp)
        assertShown(5)
        // Saved on confirm only
        assertEquals(3, saved)
        press(Key.DirectionCenter)
        assertEquals(5, saved)
        assertEquals(0, count("selector_value"))
        for (key in listOf(Key.Back, Key.DirectionLeft)) {
            press(Key.DirectionRight, Key.DirectionDown, key)
            assertEquals(5, saved)
            assertEquals(0, count("selector_value"))
        }
        assertEquals(listOf(5), applied)
    }

    @Test
    fun withAPreviewItIsSeenAtOnceAndPutBack() {
        show(live = true)
        press(Key.DirectionCenter, Key.DirectionUp)
        assertEquals(4, saved)
        press(Key.Back)
        assertEquals(3, saved)
    }

    /** Held or not, it stops at the ends: it never starts again from the other one */
    @Test
    fun itStopsAtTheEnds() {
        show(options = (1..6).toList())
        press(Key.DirectionCenter)
        composeTestRule.onRoot().performKeyInput {
            keyDown(Key.DirectionUp)
            advanceEventTime(3000)
            keyUp(Key.DirectionUp)
        }
        settle()
        assertShown(6)
        press(Key.DirectionUp)
        assertShown(6)
        assertEquals(0, count("selector_above"))
        assertEquals(1, count("selector_up_false"))
        repeat(9) { press(Key.DirectionDown) }
        assertShown(1)
        assertEquals(0, count("selector_below"))
        assertEquals(1, count("selector_down_false"))
    }

    /** Only a single press rolls. Held, or pressed again before it ends, only the words change */
    @Test
    fun quickScrollingDoesNotMove() {
        show()
        press(Key.DirectionCenter)
        composeTestRule.mainClock.autoAdvance = false

        fun frames(ms: Long) {
            repeat((ms / 16).toInt()) {
                composeTestRule.waitForIdle()
                composeTestRule.mainClock.advanceTimeByFrame()
            }
            composeTestRule.waitForIdle()
        }

        fun place() = composeTestRule.onNodeWithTag("selector_value", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val still = place()

        composeTestRule.onRoot().performKeyInput {
            keyDown(Key.DirectionUp)
            keyUp(Key.DirectionUp)
        }
        frames(48)
        assertEquals(1, count("selector_value_old"))
        composeTestRule.onRoot().performKeyInput {
            keyDown(Key.DirectionUp)
            keyUp(Key.DirectionUp)
        }
        frames(32)
        assertEquals(0, count("selector_value_old"))
        assertEquals(0, count("selector_above_old"))
        assertShown(5)
        assertEquals(still.top, place().top)

        frames(500)
        composeTestRule.onRoot().performKeyInput { keyDown(Key.DirectionUp) }
        frames(300)
        repeat(10) {
            composeTestRule.onRoot().performKeyInput { advanceEventTime(50) }
            frames(16)
            assertEquals(0, count("selector_value_old"))
            assertEquals(still.top, place().top)
            assertEquals(still.bottom, place().bottom)
        }
        composeTestRule.onRoot().performKeyInput { keyUp(Key.DirectionUp) }
        // Nothing starts on release
        frames(48)
        assertEquals(0, count("selector_value_old"))
        assertEquals(still.top, place().top)
    }

    @Test
    fun onlyTheNumberRolls() {
        assertEquals("30" to "secondi", valueParts("30 secondi"))
        assertEquals("50" to "%", valueParts("50%"))
        assertEquals("5" to "s", valueParts("5s"))
        assertEquals("1,5" to "Mbps", valueParts("1,5 Mbps"))
        listOf("1080p", "4K", "7 o più", "Disabilitato", "Nessun limite", "4.0").forEach { assertEquals(it to "", valueParts(it)) }
        show()
        press(Key.DirectionCenter)
        composeTestRule.onNodeWithTag("selector_unit", useUnmergedTree = true).assertTextEquals("secondi")

        fun middle(tag: String) =
            composeTestRule.onNodeWithTag(tag, useUnmergedTree = true).getUnclippedBoundsInRoot().let { (it.left + it.right) / 2 }
        // One column for the three of them
        assertEquals(middle("selector_value").value, middle("selector_above").value, 1f)
        assertEquals(middle("selector_value").value, middle("selector_below").value, 1f)
    }

    /** Held, each change dims the value & it comes back. At an end there is no more change to show */
    @Test
    fun everyQuickChangeShows() {
        show(options = (1..400).toList())
        press(Key.DirectionCenter)

        fun opacity() =
            composeTestRule
                .onNodeWithTag("selector_value", useUnmergedTree = true)
                .fetchSemanticsNode()
                .config[ValueOpacity]
                .invoke()
        composeTestRule.mainClock.autoAdvance = false

        fun frames(ms: Long) {
            repeat((ms / 16).toInt()) {
                composeTestRule.waitForIdle()
                composeTestRule.mainClock.advanceTimeByFrame()
            }
            composeTestRule.waitForIdle()
        }

        /** The lowest it goes in the frames after what [key] does */
        fun dimmest(key: () -> Unit): Float {
            key()
            var lowest = 1f
            repeat(3) {
                frames(16)
                lowest = minOf(lowest, opacity())
            }
            frames(160)
            assertEquals(1f, opacity(), .001f)
            return lowest
        }
        // A single press rolls, without this
        assertEquals(
            1f,
            dimmest {
                composeTestRule.onRoot().performKeyInput {
                    keyDown(Key.DirectionUp)
                    keyUp(Key.DirectionUp)
                }
            },
        )
        composeTestRule.onRoot().performKeyInput { keyDown(Key.DirectionUp) }
        // Past the wait before a held key repeats
        composeTestRule.onRoot().performKeyInput { advanceEventTime(520) }
        frames(400)
        // One repeat at a time
        repeat(4) {
            assertTrue(dimmest { composeTestRule.onRoot().performKeyInput { advanceEventTime(50) } } < .97f)
        }
        composeTestRule.onRoot().performKeyInput { advanceEventTime(8000) }
        frames(400)
        assertShown(400)
        // Still held at the end: nothing changes, nothing shows
        repeat(3) {
            assertEquals(1f, dimmest { composeTestRule.onRoot().performKeyInput { advanceEventTime(50) } })
        }
        composeTestRule.onRoot().performKeyInput { keyUp(Key.DirectionUp) }
    }

    @Test
    fun theLineKeepsItsPlaceAndSizeWithItsExplanation() {
        show(description = "Una spiegazione lunga che va a capo più volte. ".repeat(5).trim())

        fun line() = composeTestRule.onNodeWithText("Valore").getUnclippedBoundsInRoot()
        val before = line()

        press(Key.DirectionCenter)
        assertEquals(before, line())
        val above = composeTestRule.onNodeWithTag("selector_above", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val below = composeTestRule.onNodeWithTag("selector_below", useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertTrue("$above $below $before", above.bottom <= before.top && below.top >= before.bottom)
    }

    @Test
    fun aLongTitleHasNoHint() {
        show(title = "Un titolo molto lungo che da solo occupa quasi tutta la riga delle impostazioni, senza altro posto")
        press(Key.DirectionCenter)
        composeTestRule.onNodeWithTag("selector_hint", useUnmergedTree = true).assertIsNotDisplayed()
    }

    @Test
    fun aSavedValueOutOfTheStepsIsOneOfThem() {
        assertEquals(listOf(0L, 5L, 10L, 12L), valueList(5, 0, 12, 5))
        assertEquals(listOf(0L, 5L, 7L, 10L), valueList(7, 0, 10, 5))
        assertEquals(listOf(0L, 1L), valueList(-1, 0, 1, 1))
        assertEquals(listOf(1, 1, 2, 4, 8), listOf(0, 9, 10, 30, 60).map(::stepsAt))
        assertEquals("5" to "300", rangeEnds(listOf("5 secondi", "300 secondi")))
        assertEquals("1" to "300", rangeEnds(listOf("1 secondo", "300 secondi")))
    }
}
