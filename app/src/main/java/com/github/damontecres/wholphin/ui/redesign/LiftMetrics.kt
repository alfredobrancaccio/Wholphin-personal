package com.github.damontecres.wholphin.ui.redesign

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import androidx.compose.ui.unit.min
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme

/** How much of the story fits above the controls. The card is never shrunk, the story is */
enum class StoryLevel {
    FULL,
    NO_PLOT,
    TITLE_ONLY,
}

data class LiftMetrics(
    val rowTop: Dp,
    val story: StoryLevel,
)

/** Where a page puts its commands & its first row at rest, on a 960x540 dp screen */
data class LiftPlaces(
    val controlsTop: Dp,
    val firstRowTop: Dp,
    /** Between the story and the commands */
    val storyGap: Dp = StoryGap,
    /** The focused row when lifted, unless it is too tall to fit */
    val liftedRowTop: Dp = RedesignTokens.LiftedRowTop,
    /** Every row which is lifted takes the place of the commands: the story has their room too */
    val withoutControls: Boolean = false,
) {
    val controlsToRow: Dp get() = firstRowTop - controlsTop

    companion object {
        val Default = LiftPlaces(RedesignTokens.ControlsTop, RedesignTokens.FirstRowTop)

        /** Lifted so that under a row of posters there is the name of the next one */
        private val WithNextName = 220.dp

        /** The image has the screen, the first row starts to be seen */
        val Movie =
            LiftPlaces(
                controlsTop = 326.dp,
                firstRowTop = 418.dp,
                storyGap = 20.dp,
                liftedRowTop = WithNextName,
                withoutControls = true,
            )

        /** Room for the seasons, a whole row of episodes & the name of the next row */
        val Series =
            LiftPlaces(
                controlsTop = 186.dp,
                // Closer than this ↑ from the seasons goes past the commands
                firstRowTop = 266.dp,
                liftedRowTop = WithNextName,
                withoutControls = true,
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
    val lowestTop = screenHeight - tallestRow - BottomGap
    val between = if (places.withoutControls) StoryGap else places.controlsToRow + StoryGap
    val minTop = PlayerTheme.TopPadding + MinStoryHeight * fontScale + between
    val rowTop = max(min(places.liftedRowTop, lowestTop), minTop)
    val available = rowTop - between - PlayerTheme.TopPadding
    val story =
        when {
            available >= CompactFullHeight * fontScale -> StoryLevel.FULL
            available >= CompactNoPlotHeight * fontScale -> StoryLevel.NO_PLOT
            else -> StoryLevel.TITLE_ONLY
        }
    return LiftMetrics(rowTop, story)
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
