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

    /** Between the end of a row, its focus included, and the title of the next one */
    val RowGap = 16.dp

    /** The outline of a focused card, and the room a row keeps for it */
    val FocusOutline = 3.dp

    /** The corners of the cards' images */
    val ImageRadius = 8.dp

    const val MOVE_MS = 270
    const val FADE_MS = 150
    const val BACKDROP_MS = 400

    /** How long a backdrop must be wanted before it is requested */
    const val BACKDROP_WAIT_MS = 250L

    /** How long the focus must rest on a card before the story tells more than its title */
    const val STORY_WAIT_MS = 120L

    /** How long a logo can be late before its title is shown as text */
    const val LOGO_TIMEOUT_MS = 1500L

    /** How long a missing backdrop must last before the previous one is removed */
    const val BACKDROP_HOLD_MS = 1000L
}
