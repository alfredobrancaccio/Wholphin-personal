package com.github.damontecres.wholphin.ui.redesign

/*
 * Wholphin-Personal: an arrow or OK with nothing focused is taken by the app before Android looks for
 * something to give it to. On Android 7 that search can end in a crash of Compose, "Searching for
 * active node in inactive hierarchy", when its focus & the one of its view no longer agree
 */

import android.view.KeyEvent

internal object FocusRescue {
    private val keys =
        setOf(
            KeyEvent.KEYCODE_DPAD_UP,
            KeyEvent.KEYCODE_DPAD_DOWN,
            KeyEvent.KEYCODE_DPAD_LEFT,
            KeyEvent.KEYCODE_DPAD_RIGHT,
            KeyEvent.KEYCODE_DPAD_CENTER,
            KeyEvent.KEYCODE_ENTER,
            KeyEvent.KEYCODE_NUMPAD_ENTER,
        )

    private val pages = mutableListOf<() -> Boolean>()

    /** The key whose press was taken: its repeats & its release are too */
    private var taken: Int? = null

    /** @param page gives its focus back if it has none, and says whether it had to */
    fun add(page: () -> Boolean): () -> Unit {
        pages += page
        return { pages -= page }
    }

    /** To be asked by the activity before it passes the event on */
    fun onKey(event: KeyEvent): Boolean {
        val code = event.keyCode
        if (code !in keys) return false
        if (event.action != KeyEvent.ACTION_DOWN) {
            return (taken == code).also { if (it) taken = null }
        }
        if (event.repeatCount > 0 && taken == code) return true
        // The one in front is the last added
        val helped = pages.asReversed().any { it() }
        taken = code.takeIf { helped }
        return helped
    }
}
