package com.github.damontecres.wholphin.ui.components

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.SoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.requestFocus
import com.github.damontecres.wholphin.ui.theme.WholphinTheme
import org.junit.Assert
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@Config(sdk = [34])
@RunWith(RobolectricTestRunner::class)
class SearchEditTextBoxTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private class RecordingKeyboardController(
        private val events: MutableList<String>,
    ) : SoftwareKeyboardController {
        override fun show() {
            events.add("show")
        }

        override fun hide() {
            events.add("hide")
        }
    }

    @Test
    fun searchImeActionRunsSearchThenHidesKeyboard() {
        val events = mutableListOf<String>()
        val keyboardController = RecordingKeyboardController(events)
        var searchedQuery: String? = null

        composeTestRule.setContent {
            WholphinTheme {
                CompositionLocalProvider(LocalSoftwareKeyboardController provides keyboardController) {
                    var query by remember { mutableStateOf("") }
                    SearchEditTextBox(
                        value = query,
                        onValueChange = { query = it },
                        onSearchClick = {
                            searchedQuery = query
                            events.add("search")
                        },
                        modifier = Modifier.testTag(TAG),
                    )
                }
            }
        }

        val textField = composeTestRule.onNodeWithTag(TAG)
        textField.requestFocus()
        textField.performTextInput("dune")
        events.clear()

        textField.performImeAction()
        composeTestRule.waitForIdle()

        Assert.assertEquals("dune", searchedQuery)
        Assert.assertEquals(listOf("search", "hide"), events)
    }

    companion object {
        private const val TAG = "search_text_box"
    }
}
