package com.github.damontecres.wholphin.ui.redesign.together

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.requestFocus
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.ui.redesign.menu.MainMenuPanel
import com.github.damontecres.wholphin.ui.redesign.menu.MenuContent
import com.github.damontecres.wholphin.ui.redesign.menu.MenuEntry
import com.github.damontecres.wholphin.ui.redesign.menu.MenuGroup
import com.github.damontecres.wholphin.ui.theme.WholphinTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** "Watch together" comes & goes in the open main menu: the focus stays where it is */
@OptIn(ExperimentalTestApi::class)
@Config(sdk = [34], qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@RunWith(RobolectricTestRunner::class)
class TogetherMenuFocusTest {
    @get:Rule
    val rule = createComposeRule()

    private fun content(vararg keys: String) =
        MenuContent(
            listOf(
                MenuGroup(
                    "main",
                    keys.map { key ->
                        MenuEntry(key = key, label = key, icon = R.drawable.personal_ic_home, onClick = {})
                    },
                ),
            ),
        )

    @Test
    fun theFocusDoesNotMove() {
        val shown = mutableStateOf(content("home", "movies", "settings"))
        rule.setContent {
            WholphinTheme {
                MainMenuPanel(open = true, content = shown.value, onDismiss = {}, onClose = {})
            }
        }
        rule.onNodeWithTag("menu_settings").requestFocus()
        rule.waitForIdle()
        shown.value = content("home", "movies", "together", "settings")
        rule.waitForIdle()
        rule.onNodeWithTag("menu_settings").assertIsFocused()
        shown.value = content("home", "movies", "settings")
        rule.waitForIdle()
        rule.onNodeWithTag("menu_settings").assertIsFocused()
    }
}
