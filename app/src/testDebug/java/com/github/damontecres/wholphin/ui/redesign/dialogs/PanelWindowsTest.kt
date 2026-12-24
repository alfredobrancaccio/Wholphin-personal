package com.github.damontecres.wholphin.ui.redesign.dialogs

import android.view.KeyEvent
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performKeyPress
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Button
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.data.model.PlaylistInfo
import com.github.damontecres.wholphin.ui.components.BasicDialog
import com.github.damontecres.wholphin.ui.components.ConfirmDeleteDialog
import com.github.damontecres.wholphin.ui.components.ConfirmDialog
import com.github.damontecres.wholphin.ui.components.DialogItem
import com.github.damontecres.wholphin.ui.components.DialogPopup
import com.github.damontecres.wholphin.ui.components.ErrorMessage
import com.github.damontecres.wholphin.ui.data.ItemDetailsDialog
import com.github.damontecres.wholphin.ui.data.ItemDetailsDialogInfo
import com.github.damontecres.wholphin.ui.detail.PlaylistList
import com.github.damontecres.wholphin.ui.nav.Destination
import com.github.damontecres.wholphin.ui.theme.WholphinTheme
import io.mockk.mockk
import io.mockk.verify
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.CollectionType
import org.jellyfin.sdk.model.api.MediaType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.UUID
import kotlin.random.Random

/** The windows shared with the current screens, in the new look. Only made up data */
@OptIn(ExperimentalTestApi::class)
@Config(sdk = [34], qualifiers = "it-w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@RunWith(RobolectricTestRunner::class)
class PanelWindowsTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private val chosen = mutableListOf<String>()

    private enum class Window { NONE, LIST, HELD, QUESTION, DELETE, TEXT, PLAYLIST }

    /** A page with one button per window, as the screens which open them */
    private fun show(panels: Boolean = true) {
        composeTestRule.setContent {
            WholphinTheme {
                CompositionLocalProvider(LocalPanelWindows provides panels) { Page() }
            }
        }
        composeTestRule.waitForIdle()
    }

    @Composable
    private fun Page() {
        var window by remember { mutableStateOf(Window.NONE) }
        val close = { window = Window.NONE }
        androidx.compose.foundation.layout.Column {
            Window.entries.drop(1).forEach {
                Button(onClick = { window = it }, modifier = Modifier.testTag(it.name)) { Text(it.name) }
            }
        }
        when (window) {
            Window.NONE -> {}

            Window.LIST, Window.HELD -> {
                DialogPopup(
                    showDialog = true,
                    title = "Scegli",
                    dialogItems =
                        listOf(
                            DialogItem("Prima") { chosen.add("Prima") },
                            DialogItem.divider(),
                            DialogItem("Seconda") { chosen.add("Seconda") },
                        ),
                    onDismissRequest = close,
                    waitToLoad = window == Window.HELD,
                )
            }

            Window.QUESTION -> {
                ConfirmDialog("Segnare tutta la serie?", "Come viste", close, { chosen.add("si") })
            }

            Window.DELETE -> {
                ConfirmDeleteDialog("Film inventato", close, { chosen.add("cancellato") })
            }

            Window.TEXT -> {
                ItemDetailsDialog(
                    info =
                        ItemDetailsDialogInfo(
                            title = "Film inventato",
                            overview = "Una trama molto lunga. ".repeat(200),
                            genres = listOf("Genere"),
                            files = emptyList(),
                        ),
                    showFilePath = false,
                    onDismissRequest = close,
                )
            }

            Window.PLAYLIST -> {
                // The list in a plain window: the app's one, search box included, never settles
                // under Robolectric, with either look
                BasicDialog(onDismissRequest = close) {
                    PlaylistList(
                        playlists = listOf(PlaylistInfo(UUID(1, 1), "Serata", 3, MediaType.VIDEO)),
                        onClick = { chosen.add(it.name) },
                        createEnabled = true,
                        onCreatePlaylist = { chosen.add("nuova $it") },
                        modifier = Modifier.width(360.dp),
                    )
                }
            }
        }
    }

    private fun dialogs() = composeTestRule.onAllNodes(isDialog()).fetchSemanticsNodes().size

    private fun onFocused() = composeTestRule.onAllNodes(isFocused()).let { it[it.fetchSemanticsNodes().size - 1] }

    private fun press(
        key: Key,
        times: Int = 1,
    ) = repeat(times) {
        onFocused().performKeyInput { pressKey(key) }
        composeTestRule.waitForIdle()
    }

    private fun open(window: String) {
        repeat(8) {
            press(Key.DirectionUp)
        }
        repeat(listOf("LIST", "HELD", "QUESTION", "DELETE", "TEXT", "PLAYLIST").indexOf(window)) {
            press(Key.DirectionDown)
        }
        composeTestRule.onNodeWithTag(window).assertIsFocused()
        press(Key.DirectionCenter)
    }

    private fun start(panels: Boolean = true) {
        show(panels)
        composeTestRule.onNodeWithTag("LIST").performSemanticsAction(SemanticsActions.RequestFocus)
        composeTestRule.waitForIdle()
    }

    @Test
    fun aListChoosesAndCloses() {
        start()
        open("LIST")
        composeTestRule.onNodeWithTag("panel_list").assertExists()
        composeTestRule.onNode(hasText("Prima")).assertIsFocused()
        press(Key.DirectionDown)
        press(Key.DirectionCenter)
        assertEquals(listOf("Seconda"), chosen)
        assertEquals(0, dialogs())
        composeTestRule.onNodeWithTag("LIST").assertIsFocused()
    }

    @Test
    fun aListWrapsAtItsEnds() {
        start()
        open("LIST")
        press(Key.DirectionUp)
        composeTestRule.onNode(hasText("Seconda")).assertIsFocused()
        press(Key.DirectionDown)
        composeTestRule.onNode(hasText("Prima")).assertIsFocused()
    }

    @Test
    fun theHeldOkWhichOpenedTheListActsOnNothing() {
        start()
        open("HELD")
        // The press is still down: its repeats & release arrive at the first entry
        listOf(KeyEvent.ACTION_DOWN, KeyEvent.ACTION_UP).forEach { action ->
            val event = KeyEvent(0, 0, action, KeyEvent.KEYCODE_DPAD_CENTER, if (action == KeyEvent.ACTION_DOWN) 3 else 0)
            onFocused().performKeyPress(
                androidx.compose.ui.input.key
                    .KeyEvent(event),
            )
        }
        composeTestRule.waitForIdle()
        assertTrue(chosen.isEmpty())
        press(Key.DirectionCenter)
        assertEquals(listOf("Prima"), chosen)
    }

    @Test
    fun backAndLeftCloseEveryWindowOneLevel() {
        start()
        listOf("LIST", "TEXT", "QUESTION", "DELETE").forEach { window ->
            listOf(Key.Back, Key.DirectionLeft).forEach { key ->
                open(window)
                assertEquals(window, 1, dialogs())
                press(key)
                assertEquals("$window $key", 0, dialogs())
                composeTestRule.onNodeWithTag(window).assertIsFocused()
            }
        }
        assertTrue(chosen.isEmpty())
    }

    @Test
    fun aQuestionStartsOnTheAnswerWhichChangesNothing() {
        start()
        listOf("QUESTION", "DELETE").forEach { window ->
            open(window)
            composeTestRule.onNodeWithTag("confirm_panel").assertExists()
            composeTestRule.onNode(hasText("Annulla")).assertIsFocused()
            press(Key.DirectionCenter)
            assertEquals(0, dialogs())
        }
        assertTrue(chosen.isEmpty())
        open("DELETE")
        press(Key.DirectionRight)
        // Left goes back to Cancel, only the next one closes
        press(Key.DirectionLeft)
        composeTestRule.onNode(hasText("Annulla")).assertIsFocused()
        press(Key.DirectionRight)
        press(Key.DirectionCenter)
        assertEquals(listOf("cancellato"), chosen)
    }

    @Test
    fun theLongTextScrolls() {
        start()
        open("TEXT")
        composeTestRule.onNodeWithTag("panel_text").assertIsFocused()

        fun top() =
            composeTestRule
                .onNodeWithText("Film inventato")
                .fetchSemanticsNode()
                .positionInRoot.y
        val before = top()
        press(Key.DirectionDown)
        assertTrue(top() < before)
        press(Key.DirectionUp)
        assertEquals(before, top(), 1f)
    }

    @Test
    fun aPlaylistIsChosenOrCreated() {
        start()
        open("PLAYLIST")
        press(Key.DirectionDown)
        press(Key.DirectionUp)
        composeTestRule.onNode(hasText("Serata")).assertIsFocused()
        press(Key.DirectionCenter)
        assertEquals(listOf("Serata"), chosen)

        press(Key.DirectionDown)
        press(Key.DirectionCenter)
        composeTestRule.onNodeWithTag("playlist_name").performTextInput("Domenica")
        composeTestRule.onNodeWithTag("playlist_name").performImeAction()
        composeTestRule.waitForIdle()
        assertEquals("nuova Domenica", chosen.last())
        assertEquals(1, dialogs())
        press(Key.DirectionLeft)
        assertEquals(0, dialogs())
    }

    @Test
    fun anErrorKeepsItsContent() {
        val viewModel = mockk<com.github.damontecres.wholphin.ui.components.ErrorViewModel>(relaxed = true)
        composeTestRule.setContent {
            WholphinTheme {
                CompositionLocalProvider(LocalPanelWindows provides true) {
                    ErrorMessage("Non riuscito", Exception("Causa", Exception("Origine")), viewModel = viewModel)
                }
            }
        }
        composeTestRule.onNodeWithTag("panel_error").assertExists()
        listOf("Non riuscito", "Causa", "Origine").forEach { composeTestRule.onNodeWithText(it).assertExists() }
        composeTestRule
            .onNode(
                androidx.compose.ui.test
                    .hasClickAction(),
            ).performSemanticsAction(SemanticsActions.OnClick)
        verify { viewModel.sendLogs() }
    }

    @Test
    fun withTheNewInterfaceOffTheWindowsAreTheCurrentOnes() {
        start(panels = false)
        // The other current windows never settle under Robolectric
        listOf("LIST", "TEXT").forEach { window ->
            composeTestRule.onNodeWithTag(window).performSemanticsAction(SemanticsActions.OnClick)
            composeTestRule.waitForIdle()
            assertEquals(1, dialogs())
            listOf("panel_list", "panel_text", "panel_window", "confirm_panel").forEach {
                composeTestRule.onNodeWithTag(it).assertDoesNotExist()
            }
            press(Key.Back)
            composeTestRule.waitForIdle()
        }
    }

    @Test
    fun musicLiveTvPhotosAndThePlayerKeepTheirWindows() {
        val id = UUID(1, 1)
        assertTrue(Destination.NowPlaying.keepsOwnWindows())
        assertTrue(Destination.Playback(id, 0).keepsOwnWindows())
        assertTrue(Destination.MediaItem(id, BaseItemKind.MUSIC_ALBUM).keepsOwnWindows())
        assertTrue(Destination.MediaItem(id, BaseItemKind.COLLECTION_FOLDER, CollectionType.LIVETV).keepsOwnWindows())
        assertTrue(Destination.MediaItem(id, BaseItemKind.COLLECTION_FOLDER, CollectionType.MUSIC).keepsOwnWindows())
        assertFalse(Destination.MediaItem(id, BaseItemKind.MOVIE).keepsOwnWindows())
        assertFalse(Destination.MediaItem(id, BaseItemKind.COLLECTION_FOLDER, CollectionType.MOVIES).keepsOwnWindows())
        assertFalse(Destination.Search().keepsOwnWindows())
    }

    @Test
    fun randomKeysNeverLoseTheFocus() {
        start()
        val random = Random(20261224)
        val keys =
            listOf(
                Key.DirectionUp,
                Key.DirectionDown,
                Key.DirectionLeft,
                Key.DirectionRight,
                Key.DirectionCenter,
                Key.DirectionCenter,
                Key.Back,
            )
        repeat(200) { step ->
            var key = keys.random(random)
            // There is nothing under this page
            if (key == Key.Back && dialogs() == 0) key = Key.DirectionDown
            press(key)
            assertTrue(
                "focus lost at $step after $key",
                composeTestRule.onAllNodes(isFocused()).fetchSemanticsNodes().isNotEmpty(),
            )
        }
    }
}
