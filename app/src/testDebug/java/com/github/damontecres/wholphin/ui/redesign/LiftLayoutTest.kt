package com.github.damontecres.wholphin.ui.redesign

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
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
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.ui.theme.WholphinTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Rows which arrive after the others, as the cast after the chapters */
@OptIn(ExperimentalTestApi::class)
@Config(sdk = [34], qualifiers = "w960dp-h540dp-land-mdpi")
@RunWith(RobolectricTestRunner::class)
class LiftLayoutTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private var keys by mutableStateOf(listOf("chapters"))

    private fun show() {
        composeTestRule.setContent {
            WholphinTheme {
                LiftLayout(
                    rows =
                        keys.map { key ->
                            LiftRow(key, 160.dp) {
                                Column {
                                    Text(key, Modifier.testTag("title_$key"))
                                    Surface(onClick = {}, modifier = Modifier.size(100.dp).testTag("card_$key")) {}
                                }
                            }
                        },
                    story = { _, _ -> Text("Titolo") },
                    controls = { Surface(onClick = {}, modifier = Modifier.size(100.dp, 40.dp).testTag("play")) {} },
                )
            }
        }
        composeTestRule.onNodeWithTag("play").requestFocus()
        settle()
    }

    private fun settle() {
        composeTestRule.waitForIdle()
        composeTestRule.mainClock.advanceTimeBy(800)
        composeTestRule.waitForIdle()
    }

    private fun press(key: Key) {
        composeTestRule.onRoot().performKeyInput { pressKey(key) }
        settle()
    }

    private fun arrive(vararg order: List<String>) {
        order.forEach {
            keys = it
            settle()
        }
    }

    private fun firstIs(key: String) {
        press(Key.DirectionDown)
        composeTestRule.onNodeWithTag("card_$key").assertIsFocused()
    }

    @Test
    fun theCastArrivesAfterTheChapters() {
        show()
        arrive(listOf("people", "chapters"))
        firstIs("people")
        press(Key.DirectionDown)
        composeTestRule.onNodeWithTag("card_chapters").assertIsFocused()
    }

    @Test
    fun extrasAndCollectionsThenTheCast() {
        show()
        arrive(
            listOf("chapters", "extras"),
            listOf("chapters", "extras", "collection"),
            listOf("people", "chapters", "extras", "collection"),
        )
        firstIs("people")
    }

    @Test
    fun theCastThenARowBetween() {
        keys = listOf("extras")
        show()
        arrive(listOf("chapters", "extras"), listOf("people", "chapters", "extras"))
        firstIs("people")
    }

    @Test
    fun aRowAddedAboveDoesNotMoveTheFocusedOne() {
        show()
        press(Key.DirectionDown)
        composeTestRule.onNodeWithTag("card_chapters").assertIsFocused()
        val before = composeTestRule.onNodeWithTag("card_chapters").fetchSemanticsNode().positionInRoot
        arrive(listOf("people", "chapters"))
        composeTestRule.onNodeWithTag("card_chapters").assertIsFocused()
        assert(composeTestRule.onNodeWithTag("card_chapters").fetchSemanticsNode().positionInRoot == before)
        press(Key.DirectionUp)
        composeTestRule.onNodeWithTag("card_people").assertIsFocused()
    }
}
