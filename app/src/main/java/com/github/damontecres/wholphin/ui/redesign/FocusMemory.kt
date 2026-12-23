package com.github.damontecres.wholphin.ui.redesign

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import com.github.damontecres.wholphin.ui.tryRequestFocus
import kotlinx.coroutines.delay

/**
 * Remembers which element of a page has the focus, to find it again when coming back from the
 * player or from another page
 */
@Stable
class FocusMemory(
    private val state: MutableState<String>,
) {
    /** The key of the last focused element */
    val focused: String get() = state.value

    private val restore = state.value
    private val requester = FocusRequester()

    private var restored = false

    // The same modifier every time, or a card could not be skipped when composed again
    private val elements = mutableMapOf<String, Modifier>()

    @Suppress("ModifierFactoryExtensionFunction")
    fun element(key: String): Modifier =
        elements.getOrPut(key) {
            val track =
                Modifier.onFocusChanged {
                    if (it.isFocused) {
                        state.value = key
                        if (key == restore) restored = true
                    }
                }
            if (key == restore) Modifier.focusRequester(requester).then(track) else track
        }

    /**
     * Gives the focus back to the last element, false if it is not there anymore.
     *
     * It is asked again until it arrives: the element may not be laid out yet, and a row entered for
     * the first time sends the focus to its first card
     */
    suspend fun restoreFocus(): Boolean {
        repeat(RETRIES) {
            if (restored) return true
            delay(RETRY_MS)
            if (!restored) requester.tryRequestFocus()
        }
        return restored
    }
}

private const val RETRIES = 20
private const val RETRY_MS = 30L

@Composable
fun rememberFocusMemory(initial: String): FocusMemory {
    val state = rememberSaveable { mutableStateOf(initial) }
    return remember { FocusMemory(state) }
}
