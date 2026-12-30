package com.github.damontecres.wholphin.ui.redesign.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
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

/** A line shows its explanation only while it has the focus */
@OptIn(ExperimentalTestApi::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "it-w960dp-h540dp-land-xhdpi")
@RunWith(RobolectricTestRunner::class)
class SettingsRowTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private val long = "Una spiegazione lunga che va a capo più volte per occupare parecchie righe. ".repeat(4).trim()

    private fun explanation(index: Int) = "Spiegazione $index. $long"

    // Titles only to tell the lines apart: what is read is "Riga n"
    private val titles =
        listOf(
            R.string.enabled,
            R.string.disabled,
            R.string.yes,
            R.string.no,
            R.string.show,
            R.string.hide,
            R.string.automatic,
            R.string.submit,
            R.string.save,
            R.string.cancel,
            R.string.delete,
            R.string.play,
            R.string.confirm,
            R.string.more,
            R.string.favorites,
            R.string.settings,
            R.string.search,
            R.string.home,
            R.string.none,
            R.string.collections,
        )

    private val lines =
        titles.map {
            AppSwitchPreference<Unit>(
                title = it,
                defaultValue = false,
                getter = { false },
                setter = { prefs, _ -> prefs },
            )
        }

    private fun setContent(preview: Boolean = false) {
        composeTestRule.setContent {
            WholphinTheme {
                Box(Modifier.fillMaxSize()) {
                    SettingsLayout<Unit>(
                        title = "Prova",
                        groups = listOf(PreferenceGroup(R.string.enabled, lines.map { it as AppPreference<Unit, out Any?> })),
                        value = {},
                        preview = if (preview) ({ modifier: Modifier -> Box(modifier) }) else null,
                    ) { preference, rowModifier ->
                        val index = lines.indexOfFirst { it === preference }
                        Line(index, rowModifier)
                    }
                }
            }
        }
        settle()
    }

    @Composable
    private fun Line(
        index: Int,
        modifier: Modifier,
    ) = SettingRow(
        title = "Riga $index",
        description = explanation(index),
        onClick = {},
        modifier = modifier,
        trailing = { RowSwitch(false) },
    )

    private fun settle() {
        composeTestRule.waitForIdle()
        composeTestRule.mainClock.advanceTimeBy(600)
        composeTestRule.waitForIdle()
    }

    private fun press(key: Key) {
        composeTestRule.onRoot().performKeyInput { pressKey(key) }
        settle()
    }

    private fun row(index: Int) = composeTestRule.onNodeWithText("Riga $index")

    private fun open() = composeTestRule.onAllNodesWithTag("row_explanation", useUnmergedTree = true).fetchSemanticsNodes()

    private fun openText() = open().map { it.config.getOrNull(SemanticsProperties.Text)!!.joinToString() }

    private fun titleTop(index: Int) = composeTestRule.onNodeWithText("Riga $index", useUnmergedTree = true).getUnclippedBoundsInRoot().top

    private fun assertWholeInSight(index: Int) {
        val bounds = row(index).getUnclippedBoundsInRoot()
        assertTrue("$bounds", bounds.top >= 0.dp && bounds.bottom <= 540.dp)
    }

    @Test
    fun onlyTheFocusedLineIsOpen() {
        setContent()
        assertEquals(listOf(explanation(0)), openText())
        val closed = row(1).getUnclippedBoundsInRoot().height
        assertEquals(38f, closed.value, .6f)
        row(0).assertIsFocused()

        press(Key.DirectionDown)

        row(1).assertIsFocused()
        assertEquals(listOf(explanation(1)), openText())
        assertEquals(38f, row(0).getUnclippedBoundsInRoot().height.value, .6f)
    }

    @Test
    fun theTitleStaysWhereItIsAndTheTextFollows() {
        setContent()
        press(Key.DirectionDown)
        val bounds = row(0).getUnclippedBoundsInRoot()
        val closedTitle = titleTop(0) - bounds.top
        press(Key.DirectionUp)

        val opened = row(0).getUnclippedBoundsInRoot()
        assertEquals(closedTitle.value, (titleTop(0) - opened.top).value, .6f)
        val title = composeTestRule.onNodeWithText("Riga 0", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val text = composeTestRule.onNodeWithTag("row_explanation", useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertEquals(4f, (text.top - title.bottom).value, 1f)
        assertEquals(8f, (opened.bottom - text.bottom).value, 1f)
        assertEquals(16f, (text.left - opened.left).value, 1f)
        assertTrue("${opened.right - text.right}", opened.right - text.right >= 63.dp)
    }

    @Test
    fun aClosedLineStillTellsAScreenReader() {
        setContent()
        val told = row(1).fetchSemanticsNode().config[SemanticsProperties.Text].joinToString { it.text }
        assertTrue(told, told.contains(explanation(1)))
    }

    @Test
    fun withAKeyHeldTheLinesStayClosed() {
        setContent()
        composeTestRule.onRoot().performKeyInput { keyDown(Key.DirectionDown) }
        settle()
        assertEquals(emptyList<Any>(), open())
        composeTestRule.onRoot().performKeyInput { keyUp(Key.DirectionDown) }
        settle()
        assertEquals(listOf(explanation(1)), openText())
    }

    @Test
    fun itOpensOnceTheFocusRests() {
        setContent()
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.onRoot().performKeyInput { pressKey(Key.DirectionDown) }
        composeTestRule.mainClock.advanceTimeBy(100)
        assertTrue(openText().none { it == explanation(1) })
        composeTestRule.mainClock.advanceTimeBy(500)
        assertTrue(openText().any { it == explanation(1) })
    }

    @Test
    fun downTheWholeListEachOpenLineIsInSight() {
        setContent()
        for (index in 1..19) {
            press(Key.DirectionDown)
            row(index).assertIsFocused()
            assertEquals(listOf(explanation(index)), openText())
            assertWholeInSight(index)
        }
        for (index in 18 downTo 0) {
            press(Key.DirectionUp)
            row(index).assertIsFocused()
            assertWholeInSight(index)
        }
    }

    @Test
    fun besideAPreviewTooTheOpenLineIsInSight() {
        setContent(preview = true)
        for (index in 1..19) {
            press(Key.DirectionDown)
            row(index).assertIsFocused()
            assertWholeInSight(index)
        }
        assertEquals(listOf(explanation(19)), openText())
    }
}
