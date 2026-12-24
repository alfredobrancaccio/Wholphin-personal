package com.github.damontecres.wholphin.ui.redesign

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.tv.material3.Surface
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.annotation.DelicateCoilApi
import coil3.asImage
import coil3.decode.DataSource
import coil3.intercept.Interceptor
import coil3.request.SuccessResult
import com.github.damontecres.wholphin.ui.theme.WholphinTheme
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Logos loaded ahead must end, and the one on screen must stay */
@OptIn(ExperimentalTestApi::class, DelicateCoilApi::class)
@Config(sdk = [34], qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@RunWith(RobolectricTestRunner::class)
class LogosTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private val requests = mutableListOf<String>()

    @Before
    fun images() {
        val logo = Bitmap.createBitmap(840, 180, Bitmap.Config.ARGB_8888)
        SingletonImageLoader.setUnsafe(
            ImageLoader
                .Builder(ApplicationProvider.getApplicationContext())
                .components {
                    add(
                        Interceptor { chain ->
                            requests.add(chain.request.data.toString())
                            SuccessResult(logo.asImage(), chain.request, DataSource.MEMORY)
                        },
                    )
                }.build(),
        )
    }

    @After
    fun reset() {
        Logos.clear()
        SingletonImageLoader.reset()
    }

    private fun settle() {
        repeat(20) {
            composeTestRule.mainClock.advanceTimeBy(500)
            composeTestRule.waitForIdle()
        }
    }

    @Test
    fun threeRowsOfLargeLogosAreLoadedOnce() {
        val rows = List(3) { row -> List(20) { "logo/$row/$it" } }
        composeTestRule.setContent {
            WholphinTheme {
                Column {
                    StoryTitle("Titolo", compact = false, logoUrl = rows[0][0])
                    rows.forEachIndexed { row, logos ->
                        MediaRow(title = "Riga $row", items = logos, key = { it }, logos = logos) { index, _, modifier ->
                            Surface(onClick = {}, modifier = modifier.size(80.dp, 120.dp).testTag("card_${row}_$index")) {}
                        }
                    }
                }
            }
        }
        settle()
        val first = requests.size
        assert(first > 0)
        repeat(5) {
            settle()
            assertEquals(1, composeTestRule.onAllNodesWithTag("story_logo").fetchSemanticsNodes().size)
        }
        assertEquals(first, requests.size)
    }
}
