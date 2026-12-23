package com.github.damontecres.wholphin.ui.playback.personal

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.SoftwareKeyboardController
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextReplacement
import com.github.damontecres.wholphin.ui.components.ErrorViewModel
import com.github.damontecres.wholphin.ui.playback.SubtitleSearchStatus
import com.github.damontecres.wholphin.ui.theme.WholphinTheme
import io.mockk.mockk
import io.mockk.verify
import org.jellyfin.sdk.model.api.RemoteSubtitleInfo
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

    @Test
    fun searchingClosesTheKeyboardAndTheFocusGoesToTheResults() {
        val keyboard = mockk<SoftwareKeyboardController>(relaxed = true)
        var status by mutableStateOf<SubtitleSearchStatus>(SubtitleSearchStatus.Success(emptyList()))
        composeTestRule.setContent {
            WholphinTheme {
                CompositionLocalProvider(LocalSoftwareKeyboardController provides keyboard) {
                    SubtitleSearchPanel(
                        state = status,
                        language = "it",
                        onSearch = { status = SubtitleSearchStatus.Searching },
                        onClickDownload = {},
                        onBack = {},
                    )
                }
            }
        }

        fun search(results: List<RemoteSubtitleInfo>) {
            composeTestRule.onNodeWithTag("subtitle_language").performImeAction()
            composeTestRule.waitForIdle()
            status = SubtitleSearchStatus.Success(results)
            composeTestRule.waitForIdle()
        }

        composeTestRule.waitForIdle()
        verify(exactly = 0) { keyboard.hide() }
        // Nothing found: still on the field, with the keyboard closed again
        search(emptyList())
        composeTestRule.onNodeWithTag("subtitle_language").assertIsFocused()
        verify(exactly = 2) { keyboard.hide() }
        search(listOf(mockk(relaxed = true)))
        composeTestRule.onNodeWithTag("remote_subtitle_0").assertIsFocused()
        verify(exactly = 3) { keyboard.hide() }
    }
}
