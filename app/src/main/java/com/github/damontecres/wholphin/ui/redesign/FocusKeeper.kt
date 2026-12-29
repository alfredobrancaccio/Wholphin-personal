package com.github.damontecres.wholphin.ui.redesign

/*
 * Wholphin-Personal: keys & entries which come & go around the focus
 */

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import com.github.damontecres.wholphin.ui.tryRequestFocus

/** Which one of a row has the focus. The focus stays on it by itself, as long as its identity is kept */
internal class FocusKeeper {
    private var focused: String? = null
    private var ids: List<String> = emptyList()
    private val requesters = HashMap<String, FocusRequester>()

    fun requester(id: String) = requesters.getOrPut(id) { FocusRequester() }

    fun modifier(id: String): Modifier =
        Modifier
            .focusRequester(requester(id))
            .onFocusChanged {
                if (it.isFocused) {
                    focused = id
                } else if (focused == id) {
                    focused = null
                }
            }

    /** The nearest to the one with the focus, when that one is no longer among [now]: the one in its place first */
    fun next(now: List<String>): String? {
        val before = ids
        ids = now
        val gone = focused?.takeIf { it !in now } ?: return null
        focused = null
        val at = before.indexOf(gone)
        return (1..before.size)
            .asSequence()
            .flatMap { sequenceOf(at + it, at - it) }
            .mapNotNull(before::getOrNull)
            .firstOrNull { it in now }
    }
}

/**
 * @param ids of the row, in the order on screen
 * @param enabled false where the page already chooses where the focus goes
 */
@Composable
internal fun rememberFocusKeeper(
    ids: List<String>,
    enabled: Boolean = true,
): FocusKeeper {
    val keeper = remember { FocusKeeper() }
    // While composing: the one which goes still has the focus
    val next = remember(ids) { keeper.next(ids) }
    LaunchedEffect(ids) {
        // Twice: a row which restores its focus sends who comes from outside to its own choice
        if (enabled) next?.let { id -> repeat(2) { keeper.requester(id).tryRequestFocus() } }
    }
    return keeper
}
