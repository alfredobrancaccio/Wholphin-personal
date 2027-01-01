package com.github.damontecres.wholphin.ui.redesign

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.github.damontecres.wholphin.ui.theme.WholphinTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import kotlin.math.abs

/** The line of how far a title has been watched, inside the shape of its key */
@Config(sdk = [34], qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@RunWith(RobolectricTestRunner::class)
class KeyProgressTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    // The first one with no line: what the others are compared with
    private val parts = listOf(0f, .01f, .05f, .5f, 1f)
    private val withLine = 1 until parts.size

    private fun show(direction: LayoutDirection) {
        composeTestRule.setContent {
            WholphinTheme {
                CompositionLocalProvider(LocalLayoutDirection provides direction) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.testTag("keys").background(PageBackground).padding(8.dp),
                    ) {
                        parts.forEachIndexed { index, part ->
                            Box(Modifier.testTag("key$index")) {
                                MainKey(label = "Riprendi", onClick = {}, progress = part, modifier = Modifier.width(220.dp))
                            }
                        }
                    }
                }
            }
        }
        composeTestRule.waitForIdle()
    }

    private fun image(tag: String): Bitmap = composeTestRule.onNodeWithTag(tag).captureToImage().asAndroidBitmap()

    private fun shot(name: String) {
        val dir = System.getenv("REDESIGN_SHOTS") ?: return
        File(dir, "$name.png").outputStream().use { image("keys").compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun light(color: Int) = android.graphics.Color.red(color)

    private fun focus(index: Int) {
        composeTestRule.onAllNodesWithTag("resume_button")[index].performSemanticsAction(SemanticsActions.RequestFocus)
        composeTestRule.waitForIdle()
    }

    /**
     * The shape is the same with the line & without: how much each pixel is covered, which the key with
     * the focus & no line tells exactly, being white on the page. Outside of it nothing changes, on its
     * smooth edge nothing is covered more, & along the bottom it goes on with no break
     */
    private fun check(
        direction: LayoutDirection,
        name: String,
    ) {
        show(direction)
        shot(name)
        val rest = parts.indices.map { image("key$it") }
        val focused =
            parts.indices.map {
                focus(it)
                shot("${name}_focus$it")
                image("key$it")
            }
        val page = light(rest[0].getPixel(0, 0))
        val full = light(focused[0].getPixel(focused[0].width / 2, 2))

        fun coverage(
            key: Bitmap,
            inside: Int,
            x: Int,
            y: Int,
        ) = (light(key.getPixel(x, y)) - page).toFloat() / (inside - page)

        // xhdpi: the line is the last 6 px. The color of its middle & the one of the key above it
        fun check(
            key: Bitmap,
            plain: Bitmap,
            line: Boolean,
        ) {
            val middle = key.width / 2
            val start = if (direction == LayoutDirection.Rtl) key.width - 24 else 24
            val under = light(key.getPixel(start, key.height - 3))
            val above = light(plain.getPixel(middle, 2))
            for (y in 0 until key.height) {
                for (x in 0 until key.width) {
                    val shape = coverage(focused[0], full, x, y)
                    val at = "x $x y $y shape $shape"
                    if (shape == 0f) {
                        assertEquals(at, plain.getPixel(x, y), key.getPixel(x, y))
                    } else if (line && y >= key.height - 6 && shape < 1f) {
                        // Either of the two colors, as much as the shape covers
                        val found = listOf(coverage(key, under, x, y), coverage(key, above, x, y))
                        assertTrue("$at found $found", found.any { abs(it - shape) <= EDGE_TOLERANCE })
                    }
                }
            }
        }
        withLine.forEach {
            check(rest[it], rest[0], line = true)
            check(focused[it], focused[0], line = true)
        }
        // The line is there, up to the edge, grey with the focus
        val x = if (direction == LayoutDirection.Rtl) rest[0].width - 24 else 24
        val y = rest[0].height - 3
        withLine.forEach {
            assertTrue(light(rest[it].getPixel(x, y)) > 180)
            assertTrue("${light(focused[it].getPixel(x, y))}", light(focused[it].getPixel(x, y)) in 120..180)
        }
    }

    @Test
    fun theBarStaysInsideTheKey() = check(LayoutDirection.Ltr, "barra")

    @Test
    fun alsoRightToLeft() = check(LayoutDirection.Rtl, "barra_rtl")
}

/** The rounding of a pixel of the edge, on the few levels between the key at rest & the page */
private const val EDGE_TOLERANCE = .06f
