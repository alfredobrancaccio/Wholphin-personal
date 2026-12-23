package com.github.damontecres.wholphin.ui.playback.personal

/*
 * Wholphin-Personal: remote control input for seeking. Pure logic, no UI. See personal/docs/PLAYBACK_UI.md
 */

/**
 * Tells a short press of a directional key apart from a long press
 *
 * A short press fires on key up. A long press fires once, on the first key repeat, and then suppresses the short press,
 * so a single press never seeks twice. Key ups & repeats without a matching key down are ignored.
 */
class DirectionalPressDetector(
    private val onShortPress: (forward: Boolean) -> Unit,
    private val onLongPress: (forward: Boolean) -> Unit,
) {
    private var pressed: Boolean? = null
    private var longPressed = false

    fun onKeyDown(
        forward: Boolean,
        repeatCount: Int,
    ) {
        if (repeatCount == 0) {
            pressed = forward
            longPressed = false
        } else if (pressed == forward && !longPressed) {
            longPressed = true
            onLongPress(forward)
        }
    }

    fun onKeyUp(forward: Boolean) {
        if (pressed != forward) return
        pressed = null
        if (!longPressed) onShortPress(forward)
    }
}
