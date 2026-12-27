package com.github.damontecres.wholphin.ui.redesign

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import com.github.damontecres.wholphin.preferences.PageTheme
import com.github.damontecres.wholphin.ui.components.LoadingPage
import com.github.damontecres.wholphin.ui.theme.WholphinTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** From the launch to the Home: one ring, in one place, on one background */
@Config(sdk = [34], qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@RunWith(RobolectricTestRunner::class)
class StartLoadingTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun theRingStaysWhereItIsOnTheSameBackground() {
        var step by mutableIntStateOf(0)
        composeTestRule.setContent {
            when (step) {
                // Before the preferences, as in MainActivity: only the neutral colors
                0 -> {
                    MaterialTheme { StartLoading(showRing = false) }
                }

                1 -> {
                    MaterialTheme { StartLoading() }
                }

                else -> {
                    WholphinTheme {
                        CompositionLocalProvider(LocalPageTheme provides PageTheme.PAGE_NEUTRAL) {
                            NewLook {
                                if (step == 2) {
                                    StartLoading()
                                } else {
                                    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) { LoadingPage() }
                                }
                            }
                        }
                    }
                }
            }
        }

        fun corner(): Color =
            composeTestRule
                .onRoot()
                .captureToImage()
                .toPixelMap()[10, 10]
        composeTestRule.onNodeWithTag("player_spinner").assertDoesNotExist()
        assertEquals(PageBackground, corner())
        for (next in 1..3) {
            step = next
            composeTestRule.waitForIdle()
            val ring = composeTestRule.onNodeWithTag("player_spinner").getUnclippedBoundsInRoot()
            assertEquals("$next", 460.dp, ring.left)
            assertEquals("$next", 250.dp, ring.top)
            assertEquals("$next", 40.dp, ring.right - ring.left)
            assertEquals("$next", PageBackground, corner())
        }
    }
}
