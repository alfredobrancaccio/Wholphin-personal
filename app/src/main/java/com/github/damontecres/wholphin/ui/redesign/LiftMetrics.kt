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

/** Distance between the top of the controls and the top of the first row */
val ControlsToRow = RedesignTokens.FirstRowTop - RedesignTokens.ControlsTop

val StoryGap = 16.dp

private val BottomGap = 6.dp
private val CompactFullHeight = 124.dp
private val CompactNoPlotHeight = 80.dp
private val MinStoryHeight = 48.dp

/**
 * Where the focused row goes and what is left of the story
 *
 * All rows of a page share the same top, so it depends on the tallest one
 */
fun liftMetrics(
    screenHeight: Dp,
    tallestRow: Dp,
    fontScale: Float = 1f,
): LiftMetrics {
    val lowestTop = screenHeight - tallestRow - BottomGap
    val minTop = PlayerTheme.TopPadding + MinStoryHeight * fontScale + StoryGap + ControlsToRow
    val rowTop = max(min(RedesignTokens.LiftedRowTop, lowestTop), minTop)
    val available = rowTop - ControlsToRow - StoryGap - PlayerTheme.TopPadding
    val story =
        when {
            available >= CompactFullHeight * fontScale -> StoryLevel.FULL
            available >= CompactNoPlotHeight * fontScale -> StoryLevel.NO_PLOT
            else -> StoryLevel.TITLE_ONLY
        }
    return LiftMetrics(rowTop, story)
}
