package com.github.damontecres.wholphin.ui.redesign

/*
 * Wholphin-Personal redesign: only the values the player does not have. Colors, shapes, paddings and
 * durations of the player stay in PlayerTheme, do not copy them here. See PERSONAL_CHANGES.md
 */

import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object RedesignTokens {
    /** Separate square keys, as high as the player's capsule and with [PlayerTheme.RowShape][com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme] */
    val KeyWidth = 52.dp
    val KeyGap = 6.dp
    val KeyIconSize = 22.dp
    const val FOCUS_SCALE = 1.04f

    val ResumeProgressHeight = 4.dp
    val ResumeMinWidth = 130.dp

    /** Sizes of the large title, the first one in which it fits is used */
    val TitleSteps = listOf(66.sp, 58.sp, 50.sp, 44.sp)
    val TitleCompactSize = 36.sp
    val PlotWidth = 545.dp
    const val PLOT_LINES = 3
    const val PLOT_LINES_COMPACT = 2

    /** Distances from the top of the screen at rest, on a 960x540 dp screen */
    val ControlsTop = 344.dp
    val FirstRowTop = 412.dp

    /** Top of the focused row when lifted, unless the row is too tall to fit */
    val LiftedRowTop = 282.dp

    val RowTitleHeight = 31.dp

    /** Space around the image of a card, so the white focus is visible also without labels */
    val CardInset = 3.dp

    const val MOVE_MS = 270
    const val FADE_MS = 150
    const val BACKDROP_MS = 400

    /** How long a missing backdrop must last before the previous one is removed */
    const val BACKDROP_HOLD_MS = 1000L
}
