package com.github.damontecres.wholphin.ui.redesign.discover

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import com.github.damontecres.wholphin.data.model.SeerrAvailability
import com.github.damontecres.wholphin.data.model.SeerrItemType
import com.github.damontecres.wholphin.services.NavDrawerItemState
import com.github.damontecres.wholphin.ui.nav.Destination
import com.github.damontecres.wholphin.ui.nav.NavDrawerState
import com.github.damontecres.wholphin.ui.redesign.menu.MainMenuScaffold
import com.github.damontecres.wholphin.ui.theme.WholphinTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** ← from the edge of a Discover page opens the menu of the app, → goes back to where the focus was */
@OptIn(ExperimentalTestApi::class)
@Config(sdk = [34], qualifiers = "it-w960dp-h540dp-land-mdpi")
@RunWith(RobolectricTestRunner::class)
class DiscoverMenuTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private var person by mutableStateOf(false)
    private var rows = false

    private fun show() {
        composeTestRule.setContent {
            val type = if (person) SeerrItemType.PERSON else SeerrItemType.MOVIE
            WholphinTheme {
                MainMenuScaffold(
                    destination = Destination.DiscoveredItem(DiscoverFixture.title(1, "x", type)),
                    items = NavDrawerItemState(),
                    state = NavDrawerState(),
                    userName = "Anna",
                    onProfile = {},
                    onNowPlaying = {},
                    onSearch = {},
                    onHome = {},
                    onItem = { _, _ -> },
                    onSettings = {},
                    showClock = false,
                ) { modifier ->
                    if (person) {
                        DiscoverPersonContent("Ada Riva", DiscoverFixture.recommended, 0, {}, modifier)
                    } else {
                        DiscoverDetailContent(
                            detail =
                                DiscoverDetail(
                                    title = "La lanterna sul mare",
                                    series = false,
                                    availability = SeerrAvailability.AVAILABLE,
                                    canRequest = true,
                                    canCancel = true,
                                    canManageBlocklist = false,
                                    facts = listOf("2024"),
                                    similar = if (rows) DiscoverFixture.similar else emptyList(),
                                ),
                            showLogos = false,
                            actions = DiscoverActions({}, {}, {}, {}, {}, {}, {}),
                            requestPanel = { _, _, _ -> },
                            modifier = modifier,
                        )
                    }
                }
            }
        }
        settle()
    }

    private fun settle() {
        composeTestRule.waitForIdle()
        composeTestRule.mainClock.advanceTimeBy(1000)
        composeTestRule.waitForIdle()
    }

    private fun press(key: Key) {
        val roots = composeTestRule.onAllNodes(isRoot())
        roots[roots.fetchSemanticsNodes().lastIndex].performKeyInput { pressKey(key) }
        settle()
    }

    private fun open() = composeTestRule.onAllNodes(hasTestTag("main_menu")).fetchSemanticsNodes().isNotEmpty()

    private fun focused(tag: String) = composeTestRule.onNodeWithTag(tag).assertIsFocused()

    private fun leftOpensAndRightGoesBack(tag: String) {
        focused(tag)
        press(Key.DirectionLeft)
        assert(open())
        press(Key.DirectionRight)
        assert(!open())
        focused(tag)
    }

    private fun back() {
        composeTestRule.runOnUiThread { composeTestRule.activity.onBackPressedDispatcher.onBackPressed() }
        settle()
    }

    @Test
    fun backFromARowOfADiscoverTitleReturnsToTheStart() {
        rows = true
        show()
        press(Key.DirectionDown)
        press(Key.DirectionRight)
        focused("card_similar_1")
        back()
        focused("main_button")
        press(Key.DirectionDown)
        focused("card_similar_0")
    }

    @Test
    fun fromTheTitlePage() {
        show()
        leftOpensAndRightGoesBack("main_button")
        // From another key ← only moves to the main one
        press(Key.DirectionRight)
        focused("control_cancel")
        press(Key.DirectionLeft)
        assert(!open())
        focused("main_button")
    }

    @Test
    fun fromThePersonPage() {
        person = true
        show()
        leftOpensAndRightGoesBack("card_person_0")
    }
}
