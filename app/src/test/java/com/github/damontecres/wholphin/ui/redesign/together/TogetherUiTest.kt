package com.github.damontecres.wholphin.ui.redesign.together

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import com.github.damontecres.wholphin.services.personal.together.GroupLink
import com.github.damontecres.wholphin.services.personal.together.TogetherGroup
import com.github.damontecres.wholphin.services.personal.together.TogetherNotice
import com.github.damontecres.wholphin.services.personal.together.TogetherService
import com.github.damontecres.wholphin.services.personal.together.TogetherState
import com.github.damontecres.wholphin.ui.theme.WholphinTheme
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.UUID

/** The windows & lines of "Watch together", with invented names */
@OptIn(ExperimentalTestApi::class)
@Config(sdk = [34], qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@RunWith(RobolectricTestRunner::class)
class TogetherUiTest {
    @get:Rule
    val rule = createComposeRule()

    private val state = MutableStateFlow(TogetherState())
    private val notices = MutableSharedFlow<TogetherNotice>(extraBufferCapacity = 4)
    private val together =
        mockk<TogetherService>(relaxed = true) {
            every { state } returns this@TogetherUiTest.state
            every { notices } returns this@TogetherUiTest.notices
        }
    private val group = TogetherGroup(UUID.randomUUID(), "Invented night", listOf("Anna", "Bruno"))

    private fun show() {
        rule.setContent {
            WholphinTheme {
                CompositionLocalProvider(LocalTogether provides together) {
                    TogetherEntering(together)
                    TogetherLayer(showCount = true)
                }
            }
        }
    }

    @Test
    fun enteringCanBeCancelled() {
        state.value = TogetherState(joining = "Invented night")
        show()
        rule.onNodeWithText("Joining «Invented night»").assertIsDisplayed()
        rule.onNodeWithText("Cancel").assertIsFocused()
    }

    @Test
    fun aLongLossAsksWhatToDo() {
        state.value = TogetherState(group = group, link = GroupLink.LOST, inPlayer = true)
        show()
        rule.onNodeWithText("Try now").assertIsDisplayed()
        rule.onNodeWithText("Continue without the group").assertIsDisplayed()
    }

    @Test
    fun theNumberShowsForAMomentThenGoes() {
        state.value = TogetherState(group = group, inPlayer = true)
        rule.mainClock.autoAdvance = false
        show()
        rule.mainClock.advanceTimeBy(500)
        rule.onNodeWithTag("together_count").assertIsDisplayed()
        rule.mainClock.advanceTimeBy(4_000)
        rule.onNodeWithTag("together_count").assertDoesNotExist()

        // Somebody leaves: there again, for as long
        state.value = state.value.copy(group = group.copy(members = listOf("Anna")))
        rule.mainClock.advanceTimeBy(500)
        rule.onNodeWithTag("together_count").assertIsDisplayed()
        rule.mainClock.advanceTimeBy(4_000)
        rule.onNodeWithTag("together_count").assertDoesNotExist()
    }

    @Test
    fun aShortNoticeSaysWhoCame() {
        state.value = TogetherState(group = group, inPlayer = true)
        show()
        rule.waitForIdle()
        notices.tryEmit(TogetherNotice.Joined("Carla"))
        rule.mainClock.advanceTimeBy(100)
        rule.onNodeWithText("Carla is in the group").assertIsDisplayed()
    }
}
