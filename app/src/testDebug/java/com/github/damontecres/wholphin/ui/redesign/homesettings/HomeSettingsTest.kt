package com.github.damontecres.wholphin.ui.redesign.homesettings

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.services.HomePageSettingsSource
import com.github.damontecres.wholphin.ui.main.settings.HomePageSettingsState
import io.mockk.verify
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog

@OptIn(ExperimentalTestApi::class)
@Config(sdk = [34], qualifiers = "it-w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@RunWith(RobolectricTestRunner::class)
class HomeSettingsTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private val fixture = HomeSettingsFixture()

    private fun show() {
        composeTestRule.setContent { fixture.Page() }
        composeTestRule.waitForIdle()
    }

    private fun back(times: Int = 1) =
        repeat(times) {
            if (ShadowDialog.getLatestDialog()?.isShowing == true) {
                press(Key.Back)
            } else {
                composeTestRule.runOnUiThread { fixture.back() }
                composeTestRule.waitForIdle()
            }
        }

    private fun press(
        key: Key,
        times: Int = 1,
    ) = repeat(times) {
        composeTestRule.onAllNodes(isRoot()).let { roots ->
            roots[roots.fetchSemanticsNodes().lastIndex].performKeyInput { pressKey(key) }
        }
        composeTestRule.waitForIdle()
    }

    private fun focused(tag: String) = composeTestRule.onNodeWithTag(tag).assertIsFocused()

    private val order get() =
        fixture.state.value.rows
            .map { it.id }

    @Test
    fun theFirstRowHasTheFocusAtOnce() {
        show()
        focused("home_row_0")
    }

    @Test
    fun theFocusGoesToTheRowsOnceTheyAreRead() {
        fixture.state.value = HomePageSettingsState.EMPTY
        show()
        focused("loading")
        fixture.state.value = fixture.loadedState
        composeTestRule.waitForIdle()
        focused("home_row_0")
    }

    @Test
    fun thePreviewNeverTakesTheFocus() {
        show()
        press(Key.DirectionRight, 2)
        focused("home_row_0")
    }

    @Test
    fun theMenuMovesTheRowAndStaysWithIt() {
        show()
        press(Key.DirectionDown)
        press(Key.DirectionCenter)
        focused("row_up")
        press(Key.DirectionDown)
        press(Key.DirectionCenter)
        assertEquals(listOf(0, 2, 1, 3, 4, 5), order)
        press(Key.DirectionCenter)
        assertEquals(listOf(0, 2, 3, 1, 4, 5), order)
        back()
        composeTestRule.onNodeWithTag("home_row_menu").assertDoesNotExist()
        focused("home_row_1")
    }

    @Test
    fun removingARowGoesToTheNextOne() {
        show()
        press(Key.DirectionCenter)
        press(Key.DirectionDown, 3)
        press(Key.DirectionCenter)
        assertEquals(listOf(1, 2, 3, 4, 5), order)
        focused("home_row_1")
    }

    @Test
    fun editShowsTheOptionsAndBackReturnsToTheRow() {
        show()
        press(Key.DirectionDown)
        press(Key.DirectionCenter)
        press(Key.DirectionDown, 2)
        press(Key.DirectionCenter)
        composeTestRule.onNodeWithText("Altezza").assertExists()
        back()
        focused("home_row_1")
    }

    @Test
    fun aRowNeverRemovesTheLastOne() {
        fixture.state.value =
            fixture.loadedState.let { it.copy(rows = it.rows.take(1), rowData = it.rowData.take(1)) }
        show()
        press(Key.DirectionCenter)
        press(Key.DirectionDown, 3)
        press(Key.DirectionCenter)
        assertEquals(listOf(0), order)
    }

    @Test
    fun backWhileLoadingOffersNoSave() {
        // As the view model says before the rows are there
        fixture.state.value = HomePageSettingsState.EMPTY.copy(source = HomePageSettingsSource.UNSET)
        fixture.changed.value = true
        show()
        press(Key.DirectionUp)
        press(Key.DirectionCenter)
        composeTestRule.onNodeWithTag("center_panel").assertDoesNotExist()
        assertEquals(1, fixture.backs)
    }

    @Test
    fun backWithChangesAsksThenSaves() {
        show()
        fixture.changed.value = true
        composeTestRule.waitForIdle()
        back()
        composeTestRule.onNodeWithTag("center_panel").assertExists()
        press(Key.DirectionCenter)
        composeTestRule.waitForIdle()
        assertEquals(1, fixture.saved)
        assertEquals(1, fixture.backs)
    }

    @Test
    fun anEntryOfTheMainMenuAsksFirstWithChanges() {
        show()
        var went = false
        assertTrue(fixture.menu.leaving?.invoke {} != true)
        fixture.changed.value = true
        composeTestRule.waitForIdle()
        assertTrue(fixture.menu.leaving?.invoke { went = true } == true)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("center_panel").assertExists()
        press(Key.DirectionDown, 2)
        press(Key.DirectionCenter)
        assertTrue(went)
        verify { fixture.viewModel.discardChanges() }
    }

    @Test
    fun addRowIsAtTheEndAndItsLibrariesAreTheUsersOnes() {
        show()
        press(Key.DirectionDown, 6)
        focused("add_row")
        press(Key.DirectionCenter)
        focused("meta_CONTINUE_WATCHING")
        // Nothing for libraries which are not there
        composeTestRule.onAllNodesWithTag("type_TV_CHANNELS").fetchSemanticsNodes().let { assertTrue(it.isEmpty()) }
        back()
        focused("add_row")
    }

    @Test
    fun theKeysAreAboveTheRows() {
        show()
        press(Key.DirectionUp)
        press(Key.DirectionLeft)
        focused("key_options")
        press(Key.DirectionCenter)
        focused("pref_${R.string.max_homepage_items}_null")
        press(Key.DirectionDown, 6)
        composeTestRule.onNodeWithText("Aspetto pronto").assertExists()
        back()
    }
}
