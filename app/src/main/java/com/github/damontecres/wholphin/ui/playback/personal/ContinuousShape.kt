package com.github.damontecres.wholphin.ui.playback.personal

/*
 * Wholphin-Personal: the shape of keys & lines. One continuous curve, with no point where a corner
 * ends & a side begins
 */

import androidx.collection.LruCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.min
import kotlin.math.pow

private const val EXPONENT = 4.6f

/** Above this the curve of keys & lines does not grow with the element: it stays as its corners */
private val LargestCurve = 46.dp

/** The same for covers & images of that kind */
private val LargestCoverCurve = 23.dp

/** Points of each half of a quarter */
private const val STEPS = 24

/** How many sizes keep their outline: the ones on screen together */
private const val OUTLINES = 96

/**
 * The quarter of |x/(w/2)|^nx + |y/(h/2)|^ny = 1 with positive x & y, from the middle of the right side
 * to the middle of the bottom one, with r the least of w, h & [largest], nx = 4.6 w/r, ny = 4.6 h/r.
 *
 * Each half is walked along the coordinate which changes faster, more closely near the corner
 */
internal fun continuousQuarter(
    width: Float,
    height: Float,
    largest: Float,
): List<Offset> {
    val r = min(min(width, height), largest)
    if (r <= 0f) return emptyList()
    val a = width / 2
    val b = height / 2
    val nx = EXPONENT * width / r
    val ny = EXPONENT * height / r
    // Where the two halves meet: both terms are one half
    val u = 0.5f.pow(1 / nx)
    val v = 0.5f.pow(1 / ny)
    val points = ArrayList<Offset>(2 * STEPS + 1)
    for (step in 0..STEPS) {
        val rest = 1f - step / STEPS.toFloat()
        val y = v * (1f - rest * rest)
        points += Offset(a * (1f - y.pow(ny)).pow(1 / nx), b * y)
    }
    for (step in 1..STEPS) {
        val s = step / STEPS.toFloat()
        val x = u * (1f - s * s)
        points += Offset(a * x, b * (1f - x.pow(nx)).pow(1 / ny))
    }
    return points
}

private val outlines = LruCache<Pair<Size, Float>, Outline>(OUTLINES)

/**
 * The outline is made once for each size: drawing, also while the focus makes an element larger, only
 * reads it
 *
 * @param largestCurve how far from its corner a side starts to bend, at most
 */
open class CurvedShape(
    private val largestCurve: Dp,
    private val name: String,
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        val largest = with(density) { largestCurve.toPx() }
        val key = size to largest
        return outlines[key] ?: outline(size, largest).also { outlines.put(key, it) }
    }

    private fun outline(
        size: Size,
        largest: Float,
    ): Outline {
        val quarter = continuousQuarter(size.width, size.height, largest)
        val cx = size.width / 2
        val cy = size.height / 2
        val path = Path()
        if (quarter.isNotEmpty()) {
            path.moveTo(cx + quarter.first().x, cy)
            quarter.forEach { path.lineTo(cx + it.x, cy + it.y) }
            quarter.asReversed().forEach { path.lineTo(cx - it.x, cy + it.y) }
            quarter.forEach { path.lineTo(cx - it.x, cy - it.y) }
            quarter.asReversed().forEach { path.lineTo(cx + it.x, cy - it.y) }
            path.close()
        }
        return Outline.Generic(path)
    }

    override fun toString(): String = name
}

/** Of keys & lines */
object ContinuousShape : CurvedShape(LargestCurve, "ContinuousShape")

/** Of covers & images of that kind: the only place where their curve is set */
object CoverCurve : CurvedShape(LargestCoverCurve, "CoverCurve")

/** As a path, for what is drawn with it */
fun Outline.path(): Path = (this as? Outline.Generic)?.path ?: Path().also { it.addOutline(this) }
