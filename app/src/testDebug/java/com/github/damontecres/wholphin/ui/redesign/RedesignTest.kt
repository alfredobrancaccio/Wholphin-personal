package com.github.damontecres.wholphin.ui.redesign

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import com.github.damontecres.wholphin.preferences.AppThemeColors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Remote control navigation of the common base. Set REDESIGN_SHOTS to a folder to save screenshots */
@OptIn(ExperimentalTestApi::class)
@Config(sdk = [34], qualifiers = "it-w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@RunWith(RobolectricTestRunner::class)
class RedesignTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private fun press(keys: List<Key>) {
        keys.forEach { key ->
            composeTestRule.onRoot().performKeyInput { pressKey(key) }
            composeTestRule.waitForIdle()
            composeTestRule.mainClock.advanceTimeBy(600)
        }
    }

    private fun shot(name: String) {
        val dir = System.getenv("REDESIGN_SHOTS") ?: return
        composeTestRule.waitForIdle()
        val bitmap = composeTestRule.onRoot().captureToImage().asAndroidBitmap()
        File(dir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun top(tag: String) =
        composeTestRule
            .onNodeWithTag(tag)
            .fetchSemanticsNode()
            .boundsInRoot
            .top / 2

    private fun show(
        content: PreviewContent = PreviewContent(),
        theme: AppThemeColors = AppThemeColors.PURPLE,
    ) {
        composeTestRule.setContent { RedesignPreview(content, theme) }
        composeTestRule.waitForIdle()
    }

    @Test
    fun rowLiftsAndFocusComesBack() {
        show()
        composeTestRule.onNodeWithTag("resume_button").assertIsFocused()
        assertEquals(344f, top("controls"), 1f)
        shot("01_riposo")

        press(listOf(Key.DirectionRight))
        composeTestRule.onNodeWithTag("control_restart").assertIsFocused()
        shot("02_capsule")
        press(listOf(Key.DirectionLeft, Key.DirectionUp))
        composeTestRule.onNodeWithTag("story_plot").assertIsFocused()
        shot("03_trama")
        press(listOf(Key.DirectionDown))
        composeTestRule.onNodeWithTag("resume_button").assertIsFocused()

        press(listOf(Key.DirectionDown))
        assertEquals(RedesignTokens.LiftedRowTop.value, top("rows"), 1f)
        assertStoryTitle("La marea lunga")
        val titleTop = top("story_title")
        assertRowTitlesWholeOrHidden()
        shot("04_riga_sollevata")
        press(listOf(Key.DirectionRight, Key.DirectionRight))
        shot("05_scorrimento_riga")
        press(listOf(Key.DirectionUp))
        composeTestRule.onNodeWithTag("resume_button").assertIsFocused()
        press(listOf(Key.DirectionDown))
        composeTestRule.onNode(hasText("Nebbia sul molo") and hasClickAction()).assertIsFocused()
        assertStoryTitle("Nebbia sul molo")
        // No plot here, one before: the title leans on the row & is not higher
        assert(top("story_title") >= titleTop)
        press(listOf(Key.DirectionDown))
        assertEquals(RedesignTokens.LiftedRowTop.value, top("rows"), 1f)
        assertRowTitlesWholeOrHidden()
        shot("06_seconda_riga")

        press(listOf(Key.DirectionUp, Key.DirectionUp))
        composeTestRule.onNodeWithTag("resume_button").assertIsFocused()
        assertStoryTitle("Il faro sulla scogliera")
        // The capsule too: leaving it and coming back finds the same command
        press(listOf(Key.DirectionRight, Key.DirectionRight, Key.DirectionDown, Key.DirectionUp))
        composeTestRule.onNodeWithTag("control_favorite").assertIsFocused()
        press(listOf(Key.DirectionLeft, Key.DirectionLeft))
        composeTestRule.onNodeWithTag("resume_button").assertIsFocused()
        assertEquals(344f, top("controls"), 1f)
    }

    @Test
    fun missingDataIsNotShown() {
        show(
            PreviewContent(plot = null, badges = emptyList(), hasBackdrop = false, resumable = false, trailerCount = 0, versionCount = 1),
        )
        listOf("story_plot", "control_restart", "control_trailer", "control_version").forEach {
            assertEquals(it, 0, composeTestRule.onAllNodesWithTag(it).fetchSemanticsNodes().size)
        }
        shot("07_dati_mancanti")
    }

    @Test
    fun liftingOnlyMovesWhatIsAlreadyLaidOut() {
        show()
        composeTestRule.mainClock.autoAdvance = false

        // Read at once: a node follows the layout, its values must be copied while moving
        fun rows() = composeTestRule.onNodeWithTag("rows").fetchSemanticsNode().let { it.positionInRoot.y to it.size }
        composeTestRule.onRoot().performKeyInput { pressKey(Key.DirectionDown) }
        composeTestRule.mainClock.advanceTimeBy(64)
        val (movingY, movingSize) = rows()
        composeTestRule.mainClock.advanceTimeBy(600)
        val (arrivedY, arrivedSize) = rows()
        assertTrue("$movingY then $arrivedY", movingY > arrivedY)
        assertEquals(arrivedSize, movingSize)
    }

    @Test
    fun activeKeys() {
        show(PreviewContent(), AppThemeColors.ORANGE)
        press(listOf(Key.DirectionRight, Key.DirectionRight))
        press(listOf(Key.DirectionLeft, Key.DirectionLeft))
        shot("15_attivo_arancio")
        press(listOf(Key.DirectionRight, Key.DirectionRight))
        composeTestRule.onNodeWithTag("control_favorite").assertIsFocused()
        shot("16_attivo_con_focus")
    }

    @Config(qualifiers = "iw-ldrtl-w960dp-h540dp-land-xhdpi")
    @Test
    fun rightToLeft() {
        show()
        press(listOf(Key.DirectionLeft))
        composeTestRule.onNodeWithTag("control_restart").assertIsFocused()
        shot("13_destra_sinistra")
    }

    /** Frames at 30 fps of a short navigation, to be joined into a video */
    @Test
    fun navigationFrames() {
        val dir = System.getenv("REDESIGN_FRAMES") ?: return
        show()
        composeTestRule.mainClock.autoAdvance = false
        var frame = 0

        fun record(count: Int) =
            repeat(count) {
                composeTestRule.mainClock.advanceTimeBy(33)
                val bitmap = composeTestRule.onRoot().captureToImage().asAndroidBitmap()
                File(dir, "%04d.png".format(frame++)).outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 90, it) }
            }
        record(20)
        with(Key) {
            listOf(
                DirectionRight,
                DirectionRight,
                DirectionLeft,
                DirectionLeft,
                DirectionUp,
                DirectionDown,
                DirectionDown,
                DirectionRight,
                DirectionRight,
                DirectionDown,
                DirectionUp,
                DirectionUp,
            )
        }.forEach { key ->
            composeTestRule.onRoot().performKeyInput { pressKey(key) }
            record(16)
        }
    }

    private fun assertStoryTitle(title: String) = composeTestRule.onNodeWithTag("story_title").assertTextEquals(title)

    /** The screen is 1080 px high, no row title may cross that edge */
    private fun assertRowTitlesWholeOrHidden() {
        listOf("Simili", "Dalla stessa raccolta").forEach { title ->
            composeTestRule.onAllNodesWithText(title).fetchSemanticsNodes().forEach {
                val top = it.positionInRoot.y
                val bottom = top + it.size.height
                assertTrue("$title is cut: $top..$bottom", bottom <= 1080f || top >= 1080f)
            }
        }
    }

    private fun titleLayout(): TextLayoutResult {
        val results = mutableListOf<TextLayoutResult>()
        composeTestRule
            .onNodeWithTag("story_title")
            .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(results) }
        return results.single()
    }

    @Test
    fun aLongerTitleGetsSmallerBeforeBeingCut() {
        show(PreviewContent(title = "Il guardiano del faro che non voleva tornare a terra"))
        val layout = titleLayout()
        assertTrue(layout.layoutInput.style.fontSize.value < 66f)
        assertTrue(layout.lineCount <= 2)
        assertFalse(layout.isLineEllipsized(layout.lineCount - 1))
        shot("14_titolo_ridotto")
    }

    @Test
    fun longTitle() {
        show(PreviewContent(title = "La lunghissima e improbabile cronaca del guardiano del faro che non voleva tornare a terra"))
        assertEquals(
            36f,
            titleLayout()
                .layoutInput.style.fontSize.value,
        )
        assertEquals(2, titleLayout().lineCount)
        shot("08_titolo_lungo")
        press(listOf(Key.DirectionDown))
        shot("09_titolo_lungo_compatto")
    }

    @Test
    fun largestCardsShrinkTheStory() {
        show(PreviewContent(cardHeight = 256.dp))
        press(listOf(Key.DirectionDown))
        shot("10_schede_grandi")
    }

    @Test
    fun otherThemeAndKicker() {
        show(PreviewContent(kicker = "S2 · E4 · La marea"), AppThemeColors.OLED_BLACK)
        shot("11_tema_oled")
        press(listOf(Key.DirectionDown))
        shot("12_tema_oled_sollevata")
    }
}
