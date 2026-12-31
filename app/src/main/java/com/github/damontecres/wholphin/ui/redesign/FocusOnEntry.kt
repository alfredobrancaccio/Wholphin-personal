package com.github.damontecres.wholphin.ui.redesign

/*
 * Wholphin-Personal: giving the focus to what a page has just opened. Its target may not be drawn yet,
 * and then asking does nothing without saying so: `tryRequestFocus` answers true all the same
 */

import androidx.compose.foundation.focusable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester

/** Some ten seconds: what has not been drawn by then is not going to be */
private const val MOST_FRAMES = 600

/** Whether it was taken */
internal fun FocusRequester.take(): Boolean =
    try {
        requestFocus(FocusDirection.Enter)
    } catch (_: IllegalStateException) {
        false
    }

/**
 * Asks at each frame until the focus is really taken
 *
 * @param left whether the user has meanwhile gone elsewhere: then it is left where it is
 * @return false if it was not taken
 */
internal suspend fun requestFocusUntilTaken(
    left: () -> Boolean = { false },
    frames: Int = MOST_FRAMES,
    target: () -> FocusRequester,
): Boolean {
    repeat(frames) {
        if (left()) return false
        if (target().take()) return true
        withFrameNanos {}
    }
    return false
}

/** What stands in place of a page's content, such as an error: nothing else may be able to take it */
@Composable
internal fun TakesFocus(content: @Composable (Modifier) -> Unit) {
    val requester = remember { FocusRequester() }
    LaunchedEffect(Unit) { requestFocusUntilTaken { requester } }
    content(Modifier.focusRequester(requester).focusable())
}
