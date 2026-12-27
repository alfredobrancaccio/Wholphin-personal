package com.github.damontecres.wholphin.ui.redesign

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.tv.material3.ListItem
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.ui.components.DialogItem
import com.github.damontecres.wholphin.ui.components.DialogPopup
import com.github.damontecres.wholphin.ui.nav.Destination
import com.github.damontecres.wholphin.ui.playback.personal.PanelList
import com.github.damontecres.wholphin.ui.playback.personal.PanelRow
import com.github.damontecres.wholphin.ui.playback.personal.PlayerPanel
import com.github.damontecres.wholphin.ui.redesign.dialogs.LocalPanelWindows
import com.github.damontecres.wholphin.ui.redesign.library.onHoldOk
import com.github.damontecres.wholphin.ui.theme.WholphinTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.UUID

/** ☰ does what holding OK does, once, & never what OK does */
@OptIn(ExperimentalTestApi::class)
@Config(sdk = [34], qualifiers = "w960dp-h540dp-land-mdpi")
@RunWith(RobolectricTestRunner::class)
class MenuKeyTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private val done = mutableListOf<String>()
    private var on by mutableStateOf(true)
    private var player by mutableStateOf(false)

    /** The windows of the new interface, or those kept by music & live TV */
    private var panels = true

    @Composable
    private fun Page() {
        var menu by remember { mutableStateOf(false) }
        var list by remember { mutableStateOf(false) }
        var cast by remember { mutableStateOf(false) }
        var text by remember { mutableStateOf("abc") }
        val held = remember { mutableStateOf(false) }
        val size = Modifier.size(120.dp, 40.dp)
        Column(Modifier.menuKey { !player }) {
            Surface(onClick = { done += "ok" }, onLongClick = { done += "long" }, modifier = size.testTag("card")) {}
            Surface(onClick = { done += "ok" }, modifier = size.testTag("plain")) {}
            ListItem(
                selected = false,
                onClick = { done += "ok" },
                onLongClick = { done += "long" },
                headlineContent = { Text("Riga") },
                modifier = Modifier.testTag("line"),
            )
            Surface(onClick = { done += "ok" }, modifier = size.onHoldOk(held) { done += "flip" }.testTag("key")) {}
            Surface(onClick = { done += "ok" }, onLongClick = { menu = true }, modifier = size.testTag("title")) {}
            Surface(onClick = { list = true }, modifier = size.testTag("list")) {}
            Surface(onClick = { cast = true }, modifier = size.testTag("cast")) {}
            Surface(
                onClick = {},
                onLongClick = { done += "long" },
                modifier =
                    size.testTag("own").onKeyEvent {
                        (it.key == Key.Menu).also { mine -> if (mine) done += "own" }
                    },
            ) {}
            BasicTextField(text, { text = it }, Modifier.testTag("field"))
        }
        DialogPopup(
            showDialog = menu || list,
            title = "Voci",
            dialogItems = listOf(DialogItem("Prima") { done += "first" }),
            onDismissRequest = {
                menu = false
                list = false
            },
            waitToLoad = menu,
        )
        if (cast) {
            Dialog(onDismissRequest = { cast = false }) {
                PlayerPanel("Cast", 300.dp, onBack = { cast = false }) {
                    PanelList(listOf(PanelRow("Ada", onLongClick = { done += "person" }, onClick = { done += "open" })))
                }
            }
        }
    }

    private fun show() {
        composeTestRule.setContent {
            WholphinTheme {
                CompositionLocalProvider(LocalMenuKey provides on, LocalPanelWindows provides panels) { Page() }
            }
        }
    }

    private fun on(tag: String) {
        composeTestRule.onNodeWithTag(tag).requestFocus()
        composeTestRule.waitForIdle()
    }

    private fun press(key: Key = Key.Menu) {
        // A window over the page has its own focus
        val inWindow = isFocused() and hasAnyAncestor(isDialog())
        val focused = if (composeTestRule.onAllNodes(inWindow).fetchSemanticsNodes().isEmpty()) isFocused() else inWindow
        composeTestRule.onNode(focused).performKeyInput { pressKey(key) }
        composeTestRule.waitForIdle()
    }

    private fun told(vararg what: String) {
        assertEquals(what.toList(), done)
        done.clear()
    }

    private fun windows() = composeTestRule.onAllNodesWithText("Prima").fetchSemanticsNodes().size

    @Test
    fun itDoesWhatHoldingOkDoes() {
        show()
        for ((tag, what) in listOf("card" to "long", "line" to "long", "key" to "flip")) {
            on(tag)
            press()
            told(what)
            composeTestRule.onNodeWithTag(tag).assertIsFocused()
            // OK is as before
            press(Key.DirectionCenter)
            told("ok")
        }
    }

    @Test
    fun heldItActsOnceAndAtThePress() {
        show()
        on("card")
        composeTestRule.onNode(isFocused()).performKeyInput {
            keyDown(Key.Menu)
        }
        told("long")
        composeTestRule.onNode(isFocused()).performKeyInput {
            advanceEventTime(3000)
            keyUp(Key.Menu)
        }
        told()
    }

    @Test
    fun withoutAnActionItDoesNothing() {
        show()
        on("plain")
        press()
        told()
    }

    @Test
    fun aCommandOfThePageComesFirst() {
        show()
        on("own")
        composeTestRule.onNode(isFocused()).performKeyInput { keyDown(Key.Menu) }
        told("own")
    }

    @Test
    fun aFieldKeepsIt() {
        show()
        on("field")
        press()
        told()
        composeTestRule.onNodeWithTag("field").assertIsFocused()
    }

    @Test
    fun itClosesTheMenuItHasOpened() {
        show()
        on("title")
        press()
        assertEquals(1, windows())
        press()
        assertEquals(0, windows())
        told()
        composeTestRule.onNodeWithTag("title").assertIsFocused()
        // The first entry answers to the first OK
        press()
        // The current windows wait for the release, or this long: here the release stays with the page
        if (!panels) composeTestRule.mainClock.advanceTimeBy(1100)
        composeTestRule.onNode(isFocused() and hasAnyAncestor(isDialog())).performKeyInput { pressKey(Key.DirectionCenter) }
        composeTestRule.waitForIdle()
        told("first")
    }

    @Test
    fun alsoWithTheWindowsOfThePagesStillToRedesign() {
        panels = false
        itClosesTheMenuItHasOpened()
    }

    /** A list opened by a key is not the menu of an element */
    @Test
    fun aListStaysOpen() {
        show()
        on("list")
        press(Key.DirectionCenter)
        press()
        assertEquals(1, windows())
        told()
    }

    @Test
    fun inAPanelToo() {
        show()
        on("cast")
        press(Key.DirectionCenter)
        composeTestRule.onNode(isFocused() and hasAnyAncestor(hasTestTag("player_panel"))).performKeyInput { pressKey(Key.Menu) }
        composeTestRule.waitForIdle()
        told("person")
    }

    @Test
    fun notInThePlayerNorWithTheCurrentInterface() {
        show()
        on("card")
        player = true
        press()
        told()
        player = false
        on = false
        composeTestRule.waitForIdle()
        press()
        told()
        assertTrue(Destination.Playback(UUID.randomUUID(), 0L).keepsMenuKey())
        assertTrue(!Destination.Home().keepsMenuKey())
        assertTrue(!Destination.NowPlaying.keepsMenuKey())
    }
}
