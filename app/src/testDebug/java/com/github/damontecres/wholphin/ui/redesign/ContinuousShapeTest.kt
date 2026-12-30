package com.github.damontecres.wholphin.ui.redesign

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.github.damontecres.wholphin.ui.playback.personal.ContinuousShape
import com.github.damontecres.wholphin.ui.playback.personal.continuousQuarter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.pow

/** Narrow key, wide key, tall line & small box, in dp */
private val elements = listOf(62f to 46f, 220f to 36f, 880f to 100f, 39f to 39f)

@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@RunWith(RobolectricTestRunner::class)
class ContinuousShapeTest {
    @Test
    fun theQuarterIsOnTheCurveAndInside() {
        elements.forEach { (w, h) ->
            val r = minOf(w, h, 46f)
            val quarter = continuousQuarter(w, h, 46f)
            quarter.forEach {
                val sum = (it.x / (w / 2)).pow(4.6f * w / r) + (it.y / (h / 2)).pow(4.6f * h / r)
                assertEquals("$w x $h at $it", 1f, sum, .01f)
                assertTrue(it.x in 0f..w / 2 && it.y in 0f..h / 2)
            }
            // From the middle of a side to the middle of the other, always the same way
            assertEquals(w / 2, quarter.first().x, .001f)
            assertEquals(h / 2, quarter.last().y, .001f)
            quarter.zipWithNext().forEach { (a, b) -> assertTrue("$w x $h $a $b", b.x <= a.x && b.y >= a.y) }
        }
    }

    @Test
    fun theOutlineFillsTheElementAndIsSymmetric() {
        elements.forEach { (w, h) ->
            val bounds = outline(w, h).path.getBounds()
            assertEquals(0f, bounds.left, .01f)
            assertEquals(0f, bounds.top, .01f)
            assertEquals(w, bounds.right, .01f)
            assertEquals(h, bounds.bottom, .01f)
        }
    }

    @Test
    fun theSameSizeKeepsItsOutline() {
        val first = outline(220f, 36f)
        assertSame(first, outline(220f, 36f))
        assertNotSame(first, outline(221f, 36f))
    }

    private fun outline(
        width: Float,
        height: Float,
    ) = ContinuousShape.createOutline(Size(width, height), LayoutDirection.Ltr, Density(1f)) as Outline.Generic
}
