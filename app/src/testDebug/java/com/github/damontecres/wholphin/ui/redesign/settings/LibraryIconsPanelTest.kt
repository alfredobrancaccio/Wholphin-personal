package com.github.damontecres.wholphin.ui.redesign.settings

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import com.github.damontecres.wholphin.ui.nav.Destination
import com.github.damontecres.wholphin.ui.nav.ServerNavDrawerItem
import com.github.damontecres.wholphin.ui.redesign.menu.LibraryIcon
import com.github.damontecres.wholphin.ui.theme.WholphinTheme
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.CollectionType
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.UUID

/** The list of libraries & the grid of their icons, with the remote only */
@OptIn(ExperimentalTestApi::class)
@Config(sdk = [34], qualifiers = "it-w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@RunWith(RobolectricTestRunner::class)
class LibraryIconsPanelTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private val libraries =
        listOf("Film", "Cartoni", "Serie").mapIndexed { index, name ->
            val id = UUID(0, index.toLong())
            ServerNavDrawerItem(id, name, Destination.MediaItem(id, BaseItemKind.FOLDER), CollectionType.MOVIES)
        }
    private var chosen by mutableStateOf(emptyMap<UUID, LibraryIcon>())
    private var closed = 0

    private fun show() {
        composeTestRule.setContent {
            WholphinTheme {
                LibraryIconsPanel(
                    title = "Icone delle librerie",
                    libraries = libraries,
                    contents = emptyMap(),
                    chosen = chosen,
                    onChoose = { id, icon -> chosen = if (icon == null) chosen - id else chosen + (id to icon) },
                    onDismiss = { closed++ },
                )
            }
        }
        composeTestRule.waitForIdle()
    }

    private fun press(
        first: Key,
        second: Key? = null,
        third: Key? = null,
    ) {
        listOfNotNull(first, second, third).forEach {
            composeTestRule.onAllNodes(isRoot())[1].performKeyInput { pressKey(it) }
            composeTestRule.waitForIdle()
        }
    }

    private fun library(index: Int) = composeTestRule.onNodeWithTag("library_${libraries[index].itemId}")

    private fun node(tag: String) = composeTestRule.onNodeWithTag(tag)

    private fun gridOpen() = composeTestRule.onAllNodesWithTag("icon_grid").fetchSemanticsNodes().isNotEmpty()

    @Test
    fun theFocusGoesFromTheLibraryToTheChoiceInUseAndBack() {
        show()
        library(0).assertIsFocused()
        press(Key.DirectionDown, Key.DirectionCenter)
        node("icon_automatic").assertIsFocused().assertIsSelected()
        press(Key.DirectionDown)
        node("icon_movies").assertIsFocused()
        press(Key.DirectionRight, Key.DirectionDown, Key.DirectionCenter)
        assertEquals(mapOf(libraries[1].itemId to LibraryIcon.VIDEO), chosen)
        library(1).assertIsFocused()
        // Open again: on the one chosen
        press(Key.DirectionCenter)
        node("icon_video").assertIsFocused().assertIsSelected()
    }

    @Test
    fun automaticTakesTheChoiceAway() {
        chosen = mapOf(libraries[0].itemId to LibraryIcon.MOVIES)
        show()
        press(Key.DirectionCenter)
        node("icon_movies").assertIsFocused()
        press(Key.DirectionUp, Key.DirectionCenter)
        assertEquals(emptyMap<UUID, LibraryIcon>(), chosen)
        library(0).assertIsFocused()
    }

    @Test
    fun theEdgesOfTheGridKeepTheFocusAndBackChangesNothing() {
        show()
        press(Key.DirectionCenter, Key.DirectionDown)
        repeat(6) { press(Key.DirectionLeft) }
        node("icon_movies").assertIsFocused()
        repeat(6) { press(Key.DirectionDown) }
        node("icon_popcorn").assertIsFocused()
        repeat(6) { press(Key.DirectionRight) }
        node("icon_blossom").assertIsFocused()
        press(Key.DirectionDown)
        node("icon_blossom").assertIsFocused()
        press(Key.Back)
        assert(!gridOpen())
        assertEquals(emptyMap<UUID, LibraryIcon>(), chosen)
        assertEquals(0, closed)
        library(0).assertIsFocused()
        press(Key.Back)
        assertEquals(1, closed)
    }

    @Test
    fun theKeyTowardsTheStartClosesTheList() {
        show()
        press(Key.DirectionLeft)
        assertEquals(1, closed)
    }
}
