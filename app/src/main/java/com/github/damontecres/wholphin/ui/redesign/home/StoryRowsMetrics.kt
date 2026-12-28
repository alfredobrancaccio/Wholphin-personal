package com.github.damontecres.wholphin.ui.redesign.home

/*
 * Where the active row goes, and how much of the story is left above it
 */

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import androidx.compose.ui.unit.min
import com.github.damontecres.wholphin.ui.redesign.RedesignTokens
import com.github.damontecres.wholphin.ui.redesign.StoryLevel

/** Where a page of rows puts them, on a 540 dp screen */
data class RowPlaces(
    val storyTop: Dp,
    /** The top of the active row */
    val rowTop: Dp,
    /** How much of the next row is seen under its name, whatever the cards */
    val nextSeen: Dp,
) {
    companion object {
        /** The story has some air under the section's name, the next row shows 20 dp of its images */
        val Home = RowPlaces(storyTop = 58.dp, rowTop = 262.dp, nextSeen = RedesignTokens.FocusOutline + 20.dp)

        /** Under a row of an open title the name of the next one is enough: its story has that room */
        val OfATitle = RowPlaces(storyTop = 58.dp, rowTop = 262.dp, nextSeen = 0.dp)

        /** Discover: no names under its cards, the row is higher & more of the next one is seen */
        val Discover = RowPlaces(storyTop = 68.dp, rowTop = 234.dp, nextSeen = 40.dp)

        /** The recommended titles of a library, which have tabs above */
        val UnderTabs = RowPlaces(storyTop = 68.dp, rowTop = 286.dp, nextSeen = 0.dp)
    }
}

/** The top of the first row while the page is on the featured titles */
internal val BandRowTop = 424.dp

internal val StoryToRow = 8.dp

/** Kicker, logo, data & the spaces between them */
private const val BASE_DP = 104
private const val SUBTITLE_DP = 29
private const val PLOT_LINE_DP = 23
private const val PLOT_GAP_DP = 6
private const val DATA_DP = 29
private const val TITLE_DP = 70

internal data class StoryRowsMetrics(
    val rowTop: Dp,
    /** The room between the top of the story and the row */
    val storyRoom: Dp,
)

/**
 * All rows share the same top, so it depends on the tallest one: the whole row is seen, with the name
 * of the next one & the top of its images under it. A card is never shrunk, the story is
 */
internal fun storyRowsMetrics(
    screenHeight: Dp,
    tallestRow: Dp,
    fontScale: Float = 1f,
    places: RowPlaces = RowPlaces.Home,
): StoryRowsMetrics {
    val withNext = screenHeight - tallestRow - RedesignTokens.RowGap - RedesignTokens.RowTitleHeight - places.nextSeen
    val lowest = places.storyTop + TITLE_DP.dp * fontScale + StoryToRow
    val rowTop = max(min(places.rowTop, withNext), lowest)
    return StoryRowsMetrics(rowTop, rowTop - places.storyTop - StoryToRow)
}

internal data class StoryFit(
    val level: StoryLevel,
    val plotLines: Int,
)

/** What fits in [room]: the plot gives way first, line by line, then the data */
internal fun storyFit(
    room: Dp,
    subtitle: Boolean,
    fontScale: Float = 1f,
): StoryFit {
    val available = room.value / fontScale - if (subtitle) SUBTITLE_DP else 0
    val lines = ((available - BASE_DP - PLOT_GAP_DP) / PLOT_LINE_DP).toInt().coerceIn(0, RedesignTokens.PLOT_LINES)
    return when {
        lines > 0 -> StoryFit(StoryLevel.FULL, lines)
        available >= BASE_DP - DATA_DP -> StoryFit(StoryLevel.NO_PLOT, 0)
        else -> StoryFit(StoryLevel.TITLE_ONLY, 0)
    }
}
