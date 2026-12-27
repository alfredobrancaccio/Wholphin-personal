package com.github.damontecres.wholphin.ui.playback.personal

import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically

/** The controls move by this part of the height of the screen */
internal const val CONTROLS_TRAVEL = 12

/** How a part of the controls comes & goes, [travel] pixels away from its place: the same way back */
internal class ControlsMotion(
    travel: () -> Int,
) {
    val enter = slideInVertically(tween(PlayerTheme.OVERLAY_IN_MS)) { travel() }
    val exit = slideOutVertically(tween(PlayerTheme.OVERLAY_OUT_MS)) { travel() }
}
