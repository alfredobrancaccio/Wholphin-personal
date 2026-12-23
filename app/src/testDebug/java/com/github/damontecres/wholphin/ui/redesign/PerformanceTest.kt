package com.github.damontecres.wholphin.ui.redesign

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.annotation.DelicateCoilApi
import coil3.asImage
import coil3.decode.DataSource
import coil3.intercept.Interceptor
import coil3.request.SuccessResult
import com.github.damontecres.wholphin.preferences.BackdropStyle
import com.github.damontecres.wholphin.services.BackdropResult
import com.github.damontecres.wholphin.ui.theme.WholphinTheme
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** What the common base of the redesigned pages does while the focus moves */
@OptIn(ExperimentalTestApi::class, DelicateCoilApi::class)
@Config(sdk = [34], qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@RunWith(RobolectricTestRunner::class)
class PerformanceTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private var pageCompositions = 0
    private var storyCompositions = 0
    private val rowCompositions = mutableMapOf<Int, Int>()
    private val composedCards = mutableSetOf<String>()

    @After
    fun reset() = SingletonImageLoader.reset()

    private fun settle(time: Long = 1500) {
        composeTestRule.waitForIdle()
        composeTestRule.mainClock.advanceTimeBy(time)
        composeTestRule.waitForIdle()
    }

    private fun press(key: Key) {
        composeTestRule.onRoot().performKeyInput { pressKey(key) }
        settle()
    }

    /** A page built like the movie one: the story reads the focused key, the rows do not */
    @Composable
    private fun Page(
        rowCount: Int,
        cardCount: Int,
    ) {
        val memory = rememberFocusMemory("")
        val rows =
            List(rowCount) { row ->
                LiftRow("row$row", mediaRowHeight(172.dp, true)) {
                    SideEffect { rowCompositions.merge(row, 1, Int::plus) }
                    MediaRow(title = "Row $row", items = List(cardCount) { it }, key = { it }) { index, _, modifier ->
                        SideEffect { composedCards.add("$row:$index") }
                        MediaCard(
                            width = 115.dp,
                            height = 172.dp,
                            onClick = {},
                            onLongClick = {},
                            title = "Card $index",
                            modifier = modifier.then(memory.element("$row:$index")).testTag("card_${row}_$index"),
                        ) {}
                    }
                }
            }
        SideEffect { pageCompositions++ }
        LiftLayout(
            rows = rows,
            story = { _, level ->
                val focused = memory.focused
                SideEffect { storyCompositions++ }
                Story(title = focused, compact = true, level = level)
            },
            controls = { ResumeButton(label = "Play", remaining = null, progress = 0f, onClick = {}) },
        )
    }

    private fun show(
        rowCount: Int,
        cardCount: Int,
    ) {
        composeTestRule.setContent { WholphinTheme { Page(rowCount, cardCount) } }
        settle()
    }

    @Test
    fun movingAlongARowRecomposesOnlyTheStory() {
        show(3, 40)
        press(Key.DirectionDown)
        press(Key.DirectionDown)
        composeTestRule.onNodeWithTag("card_0_0").assertIsFocused()
        pageCompositions = 0
        storyCompositions = 0
        rowCompositions.clear()
        repeat(20) { press(Key.DirectionRight) }
        composeTestRule.onNodeWithTag("card_0_20").assertIsFocused()
        assertEquals("page", 0, pageCompositions)
        assertEquals("rows", emptyMap<Int, Int>(), rowCompositions)
        assertEquals("story", 20, storyCompositions)
    }

    @Test
    fun rowsAndCardsOffScreenAreNotComposed() {
        show(30, 100)
        assertTrue("rows ${rowCompositions.keys}", rowCompositions.size <= 3)
        assertTrue("cards ${composedCards.size}", composedCards.size <= 30)
    }

    @Test
    fun fastScrollingRequestsOneBackdrop() {
        val requests = mutableListOf<String>()
        SingletonImageLoader.setUnsafe(
            ImageLoader
                .Builder(ApplicationProvider.getApplicationContext())
                .components {
                    add(
                        Interceptor { chain ->
                            requests.add(chain.request.data.toString())
                            val image = Bitmap.createBitmap(96, 54, Bitmap.Config.ARGB_8888).asImage()
                            SuccessResult(image, chain.request, DataSource.MEMORY)
                        },
                    )
                }.build(),
        )
        var url by mutableStateOf<String?>(null)
        composeTestRule.setContent {
            WholphinTheme {
                Box(Modifier.size(960.dp, 540.dp)) {
                    RedesignBackdrop(BackdropResult(url, url), BackdropStyle.BACKDROP_IMAGE_ONLY)
                }
            }
        }
        composeTestRule.mainClock.autoAdvance = false
        repeat(20) {
            url = "backdrop/$it"
            composeTestRule.mainClock.advanceTimeBy(50)
            composeTestRule.waitForIdle()
        }
        assertEquals(emptyList<String>(), requests)
        // Only the one where it stopped, and soon
        composeTestRule.mainClock.advanceTimeBy(350)
        composeTestRule.waitForIdle()
        assertEquals(listOf("backdrop/19"), requests)
        composeTestRule.mainClock.advanceTimeBy(1500)
        composeTestRule.waitForIdle()
        assertEquals(1, requests.size)
    }

    @Test
    fun keysAndInitials() {
        assertEquals(listOf("a", "b", "a#2", "a#3"), uniqueKeys(listOf("a", "b", "a", "a")))
        assertEquals("AR", initials("Anna de Rossi"))
        assertEquals("C", initials("Cher"))
        assertEquals(null, initials("  "))
        assertEquals(null, initials(null))
    }
}
