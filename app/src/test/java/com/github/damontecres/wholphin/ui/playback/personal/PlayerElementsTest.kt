package com.github.damontecres.wholphin.ui.playback.personal

import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextReplacement
import com.github.damontecres.wholphin.ui.components.ErrorViewModel
import com.github.damontecres.wholphin.ui.playback.SubtitleSearchStatus
import com.github.damontecres.wholphin.ui.theme.WholphinTheme
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class PlayerElementsTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun theKeyOfTheErrorPageHasTheFocus() {
        val viewModel = mockk<ErrorViewModel>(relaxed = true)
        composeTestRule.setContent {
            WholphinTheme { PlayerError("message", RuntimeException("cause"), viewModel = viewModel) }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("player_error_send_logs").assertIsFocused()
    }

    @Test
    fun theLanguageFieldSearchesWhatIsTyped() {
        var searched: String? = null
        composeTestRule.setContent {
            WholphinTheme {
                SubtitleSearchPanel(
                    state = SubtitleSearchStatus.Success(emptyList()),
                    language = "en",
                    onSearch = { searched = it },
                    onClickDownload = {},
                    onBack = {},
                )
            }
        }
        composeTestRule.waitForIdle()
        // With no result it is where the focus starts
        composeTestRule.onNodeWithTag("subtitle_language").assertIsFocused()
        composeTestRule.onNodeWithTag("subtitle_language").performTextReplacement("it")
        composeTestRule.onNodeWithTag("subtitle_language").performImeAction()
        assertEquals("it", searched)
    }
}
