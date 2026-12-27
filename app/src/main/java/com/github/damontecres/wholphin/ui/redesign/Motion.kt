package com.github.damontecres.wholphin.ui.redesign

/*
 * Wholphin-Personal redesign: the timings of tabs, rows and of what moves with them, all here
 */

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.ui.unit.dp

object Motion {
    /** The three timings of the new interface: the focus, what changes place, the images */
    const val FOCUS_MS = 180
    const val MOVE_MS = 280
    const val IMAGE_MS = 400

    /** A held key moves along the tabs one step every */
    const val TAB_REPEAT_MS = 300L

    /** A held key moves along the cards of a row one step every */
    const val CARD_REPEAT_MS = 150L

    /** How long ← or → is down before the row starts to run */
    const val HELD_MS = 280L

    /** The row of tabs moving under the focus */
    const val TAB_SCROLL_MS = 300

    /** A row of cards moving under the focus */
    const val ROW_SCROLL_MS = 250

    /** How long the focus rests on a tab, keys released, before its contents are asked for */
    const val TAB_WAIT_MS = 120L

    /** The contents of the previous tab leaving */
    const val OLD_EXIT_MS = 180

    /** When the new contents start to come in */
    const val NEW_ENTER_DELAY_MS = 160

    /** How long each new card takes to come in */
    const val NEW_ENTER_MS = 380

    /** Between one new card and the next */
    const val NEW_STAGGER_MS = 28

    /** How far the old contents go, away from the side the focus moved to */
    val ExitDistance = 260.dp

    /** How far from their place the new ones start, on the side the focus moved to */
    val EnterDistance = 210.dp

    /** The menu coming in from off the screen */
    const val MENU_ENTER_MS = 320
    val MenuEnterEasing = CubicBezierEasing(.16f, 1f, .3f, 1f)

    /** The page darkening under it */
    const val MENU_SHADE_MS = 280

    /** The menu leaving, the page lighting up with it */
    const val MENU_EXIT_MS = 200
    val MenuExitEasing = CubicBezierEasing(.4f, 0f, 1f, 1f)
}
