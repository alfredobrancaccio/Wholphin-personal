package com.github.damontecres.wholphin.ui.redesign

/*
 * Wholphin-Personal: a page with nothing over it always has the focus somewhere. Each part of a page
 * says here where its content takes it; MainMenuScaffold gives it back there when nothing has it
 */

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.focus.FocusRequester

/** The higher is tried first: it is nearer to what the user was on */
internal enum class FocusLevel { CARDS, CONTENT }

internal class PageFocus {
    private val targets = mutableListOf<Pair<FocusLevel, () -> FocusRequester?>>()

    /** The chosen tab of the page, for the log: its place only, never its name */
    var tab: Int? = null

    fun add(
        level: FocusLevel,
        target: () -> FocusRequester?,
    ): () -> Unit {
        val entry = level to target
        targets += entry
        return { targets -= entry }
    }

    /** @return whether one of the targets, the nearest first, or else [page] took the focus */
    fun take(page: FocusRequester): Boolean =
        targets.sortedBy { it.first }.any { (_, target) ->
            target()?.let { requester ->
                // Entering a group may send it to another of its titles: asked again from inside, it stays
                requester.take().also { if (it) requester.take() }
            } == true
        } || page.take()
}

/** Null where there is no menu around the page */
internal val LocalPageFocus = staticCompositionLocalOf<PageFocus?> { null }

@Composable
internal fun PageFocusTarget(
    level: FocusLevel,
    target: () -> FocusRequester?,
) {
    val page = LocalPageFocus.current ?: return
    val current by rememberUpdatedState(target)
    DisposableEffect(page, level) {
        val remove = page.add(level) { current() }
        onDispose { remove() }
    }
}
