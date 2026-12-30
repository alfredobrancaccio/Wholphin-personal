package com.github.damontecres.wholphin.ui.redesign.settings

import android.graphics.Bitmap
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import com.github.damontecres.wholphin.ui.theme.WholphinTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog
import java.io.File

@OptIn(ExperimentalTestApi::class)
@Config(sdk = [34], qualifiers = "it-w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@RunWith(RobolectricTestRunner::class)
class YearPopupTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private val chosen = mutableListOf<Int?>()
    private var dismissed = 0

    private fun show(
        year: Int?,
        years: Set<Int>?,
    ) {
        composeTestRule.setContent {
            WholphinTheme {
                YearPopup(year, years, 2026, 214 to 690, {}, { chosen += it }, { dismissed++ })
            }
        }
        composeTestRule.waitForIdle()
    }

    private fun press(key: Key) {
        composeTestRule.onNode(isFocused()).performKeyInput { pressKey(key) }
        composeTestRule.waitForIdle()
    }

    private fun on(year: Int) = composeTestRule.onNodeWithTag("year_$year").assertIsFocused()

    private fun count(tag: String) = composeTestRule.onAllNodesWithTag(tag).fetchSemanticsNodes().size

    private fun subtitle(text: String) = composeTestRule.onNodeWithTag("popup_subtitle", useUnmergedTree = true).assertTextEquals(text)

    @Test
    fun theLastFigureIsTheColumn() {
        val rows = yearRows(2026, 2004)
        assertEquals(3, rows.size)
        assertEquals(listOf(null, null, null, 2026, 2025, 2024, 2023, 2022, 2021, 2020), rows[0])
        assertEquals(2016, rows[1][rows[0].indexOf(2026)])
        assertEquals(2006, rows[2][rows[0].indexOf(2026)])
        assertEquals(1, yearRows(2026, 2021).size)
        assertEquals(11, yearRows(2026, 1920).size)
    }

    @Test
    fun theArrowsSkipWhatIsMissingAndGoRoundTheRow() {
        val rows = yearRows(2026, 1990)
        val there = setOf(2026, 2021, 2019, 2016, 2011, 1995)

        fun step(
            year: Int,
            key: Key,
        ) = yearStep(rows, { it in there }, year, key)
        assertEquals(2021, step(2026, Key.DirectionRight))
        assertEquals(2026, step(2021, Key.DirectionRight))
        assertEquals(2021, step(2026, Key.DirectionLeft))
        // The column of 2026 has 2016; that of 2021 has 2011
        assertEquals(2016, step(2026, Key.DirectionDown))
        assertEquals(2011, step(2021, Key.DirectionDown))
        // A decade with nothing is passed, & the nearest of the next taken
        assertEquals(1995, step(2016, Key.DirectionDown))
        assertEquals(1995, step(1995, Key.DirectionDown))
        assertEquals(null, step(2021, Key.DirectionUp))
    }

    /** The server answers late: a year without titles under the focus hands it to the nearest one */
    @Test
    fun theFocusStaysWhenTheYearsCome() {
        var years by mutableStateOf<Set<Int>?>(null)
        composeTestRule.setContent {
            WholphinTheme { YearPopup(2015, years, 2026, null, {}, { chosen += it }, { dismissed++ }) }
        }
        composeTestRule.waitForIdle()
        press(Key.DirectionRight)
        on(2014)
        years = setOf(2026, 2015, 2011, 1990)
        composeTestRule.waitForIdle()
        on(2015)
    }

    @Test
    fun itOpensOnTheChosenYearAndOkKeepsIt() {
        show(2015, (1951..2026).toSet() - 1971)
        on(2015)
        subtitle("Dal 2015 in poi · 214 titoli su 690")
        press(Key.DirectionRight)
        on(2014)
        subtitle("Dal 2014 in poi · 214 titoli su 690")
        press(Key.DirectionUp)
        on(2024)
        press(Key.DirectionUp)
        composeTestRule.onNodeWithTag("year_any").assertIsFocused()
        subtitle("Tutti gli anni · 214 titoli su 690")
        press(Key.DirectionDown)
        on(2020)
        press(Key.DirectionCenter)
        assertEquals(listOf<Int?>(2020), chosen)
    }

    @Test
    fun yearsWithoutTitlesCannotBeChosenAndBackChangesNothing() {
        show(null, setOf(2026, 2024, 2003))
        composeTestRule.onNodeWithTag("year_any").assertIsFocused()
        assertEquals(0, count("year_2025"))
        press(Key.DirectionDown)
        on(2024)
        press(Key.DirectionLeft)
        on(2026)
        press(Key.DirectionDown)
        on(2003)
        composeTestRule.onNodeWithTag("year_2003").performKeyInput { pressKey(Key.Back) }
        composeTestRule.waitForIdle()
        assertEquals(1, dismissed)
        assertEquals(emptyList<Int?>(), chosen)
    }

    @Test
    fun withoutAnAnswerEveryYearCanBeChosen() {
        show(null, null)
        assertEquals(1, count("year_2025"))
        assertEquals(1, count("year_1920"))
    }

    @Test
    fun screenshot() {
        val dir = System.getenv("REDESIGN_SHOTS") ?: return
        show(2015, (1950..2026).toSet() - setOf(1951, 1952, 1955, 1958, 1962, 1964, 1969, 1971))
        val view = ShadowDialog.getLatestDialog().window!!.decorView
        val image = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(image)
        canvas.drawColor(0xFF07060A.toInt())
        view.draw(canvas)
        File(dir, "anno_minimo.png").outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
