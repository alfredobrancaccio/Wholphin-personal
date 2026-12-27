package com.github.damontecres.wholphin.ui.redesign

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import androidx.compose.ui.unit.min
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import com.github.damontecres.wholphin.ui.redesign.home.RowPlaces
import com.github.damontecres.wholphin.ui.redesign.home.storyFit
import com.github.damontecres.wholphin.ui.redesign.home.storyRowsMetrics

/** How much of the story fits above the controls. The card is never shrunk, the story is */
enum class StoryLevel {
    FULL,
    NO_PLOT,
    TITLE_ONLY,
}

data class LiftMetrics(
    val rowTop: Dp,
    val story: StoryLevel,
    val storyHeight: Dp,
    val plotLines: Int = RedesignTokens.PLOT_LINES_COMPACT,
)

/** Where a page puts its commands & its first row at rest, on a 960x540 dp screen */
data class LiftPlaces(
    val controlsTop: Dp,
    val firstRowTop: Dp,
    /** Between the story and the commands */
    val storyGap: Dp = StoryGap,
    /** Every row which is lifted takes the place of the commands: then all is where a page of rows has it */
    val lifted: RowPlaces? = null,
) {
    val controlsToRow: Dp get() = firstRowTop - controlsTop

    companion object {
        val Default = LiftPlaces(RedesignTokens.ControlsTop, RedesignTokens.FirstRowTop)

        /** The image has the screen, the first row starts to be seen */
        val Movie =
            LiftPlaces(
                controlsTop = 360.dp,
                firstRowTop = 444.dp,
                storyGap = 20.dp,
                lifted = RowPlaces.OfATitle,
            )

        /** Room for the seasons, a whole row of episodes & the name of the next row */
        val Series =
            LiftPlaces(
                controlsTop = 210.dp,
                // Closer than this ↑ from the seasons goes past the commands
                firstRowTop = 290.dp,
                lifted = RowPlaces.OfATitle,
            )
    }
}

val StoryGap = 16.dp

private val BottomGap = 6.dp
private val CompactFullHeight = 152.dp
private val CompactNoPlotHeight = 96.dp
private val MinStoryHeight = 48.dp

/**
 * The room kept for the compact story. It does not depend on what is shown: the story leans on what is
 * below it
 */
fun compactStoryHeight(
    level: StoryLevel,
    fontScale: Float = 1f,
): Dp =
    when (level) {
        StoryLevel.FULL -> CompactFullHeight
        StoryLevel.NO_PLOT -> CompactNoPlotHeight
        StoryLevel.TITLE_ONLY -> MinStoryHeight
    } * fontScale

/**
 * Where the focused row goes and what is left of the story
 *
 * All rows of a page share the same top, so it depends on the tallest one
 */
fun liftMetrics(
    screenHeight: Dp,
    tallestRow: Dp,
    fontScale: Float = 1f,
    places: LiftPlaces = LiftPlaces.Default,
): LiftMetrics {
    if (places.lifted != null) {
        val rows = storyRowsMetrics(screenHeight, tallestRow, fontScale, places.lifted)
        val fit = storyFit(rows.storyRoom, false, fontScale)
        return LiftMetrics(rows.rowTop, fit.level, rows.storyRoom, fit.plotLines)
    }
    val lowestTop = screenHeight - tallestRow - BottomGap
    val between = places.controlsToRow + StoryGap
    val minTop = PlayerTheme.TopPadding + MinStoryHeight * fontScale + between
    val rowTop = max(min(RedesignTokens.LiftedRowTop, lowestTop), minTop)
    val available = rowTop - between - PlayerTheme.TopPadding
    val story =
        when {
            available >= CompactFullHeight * fontScale -> StoryLevel.FULL
            available >= CompactNoPlotHeight * fontScale -> StoryLevel.NO_PLOT
            else -> StoryLevel.TITLE_ONLY
        }
    return LiftMetrics(rowTop, story, compactStoryHeight(story, fontScale))
}

/**
 * The space each row takes in the list: its height, plus what is needed so that the title of a
 * following row is never cut by the bottom edge. It is either whole or off screen
 *
 * @param rowTops where the focused row can be on screen, at rest and lifted
 */
fun rowExtents(
    heights: List<Dp>,
    screenHeight: Dp,
    rowTops: List<Dp>,
): List<Dp> {
    val extents =
        heights
            .mapIndexed { index, height ->
                if (index < heights.lastIndex) height + RedesignTokens.RowGap else height
            }.toMutableList()
    // From the end, so that the following rows are already placed
    for (first in heights.lastIndex - 1 downTo 0) {
        rowTops.forEach { top ->
            var next = top
            for (index in first until heights.lastIndex) {
                next += extents[index]
                if (next >= screenHeight) break
                if (next + RedesignTokens.RowTitleHeight > screenHeight) {
                    extents[first] += screenHeight - next
                    break
                }
            }
        }
    }
    return extents
}
