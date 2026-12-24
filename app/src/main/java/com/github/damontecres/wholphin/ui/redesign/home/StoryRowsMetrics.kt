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

/** Where the story starts, under the section's name */
internal val StoryTop = 58.dp

/** The top of the active row on a 540 dp screen */
internal val ActiveRowTop = 286.dp

private val StoryToRow = 8.dp

/** Kicker, logo, data & the spaces between them */
private const val BASE_DP = 102
private const val SUBTITLE_DP = 26
private const val PLOT_LINE_DP = 20
private const val PLOT_GAP_DP = 6
private const val DATA_DP = 26
private const val TITLE_DP = 70

internal data class StoryRowsMetrics(
    val rowTop: Dp,
    /** The room between [StoryTop] and the row */
    val storyRoom: Dp,
)

/**
 * All rows share the same top, so it depends on the tallest one: the whole row is seen, with the name
 * of the next one under it. A card is never shrunk, the story is
 */
internal fun storyRowsMetrics(
    screenHeight: Dp,
    tallestRow: Dp,
    fontScale: Float = 1f,
): StoryRowsMetrics {
    val withNext = screenHeight - tallestRow - RedesignTokens.RowGap - RedesignTokens.RowTitleHeight
    val lowest = StoryTop + TITLE_DP.dp * fontScale + StoryToRow
    val rowTop = max(min(ActiveRowTop, withNext), lowest)
    return StoryRowsMetrics(rowTop, rowTop - StoryTop - StoryToRow)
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
