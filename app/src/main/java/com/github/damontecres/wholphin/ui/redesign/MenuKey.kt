package com.github.damontecres.wholphin.ui.redesign

/*
 * Wholphin-Personal redesign: the ☰ key of the remote. On a page with the main menu it opens that
 * menu, whatever has the focus, except what keeps the key for its own menu. In the windows & where
 * there is no main menu it does what holding OK does, the action the focused element declares
 */

import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.node.RootForTest
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.getAllSemanticsNodes
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.semantics.semantics
import com.github.damontecres.wholphin.ui.nav.Destination

/** Whether ☰ is used: with the new interface, but not in the player */
val LocalMenuKey = compositionLocalOf { false }

/** The player & the photos keep their keys */
internal fun Destination?.keepsMenuKey(): Boolean =
    this is Destination.Playback || this is Destination.PlaybackList || this is Destination.Slideshow

/**
 * One for each window: the page & the panels over it. A command of the page for ☰ comes first, as the
 * key gets here only if nobody has used it
 *
 * @param isOn asked at each press
 * @param onClose for the menu of an element, which ☰ closes
 */
@Composable
internal fun Modifier.menuKey(
    onClose: (() -> Unit)? = null,
    isOn: () -> Boolean = { true },
): Modifier {
    if (!LocalMenuKey.current) return this
    val view = LocalView.current
    return onKeyEvent {
        if (it.key != Key.Menu || !isOn()) return@onKeyEvent false
        val focused = view.focusedNode()
        if (focused?.isField() == true) return@onKeyEvent false
        // Held, it acts once
        if (it.type == KeyEventType.KeyDown && it.nativeKeyEvent.repeatCount == 0) {
            if (onClose != null) {
                onClose()
            } else {
                focused?.holdOk()
            }
        }
        true
    }
}

private val OwnMenu = SemanticsPropertyKey<Unit>("OwnMenu")

/** On a page with the main menu, ☰ opens the menu of this element instead: the episodes of a series */
internal fun Modifier.keepsMenuKeyForItsMenu(): Modifier = semantics { this[OwnMenu] = Unit }

/**
 * The rule of ☰ on the pages with the main menu, all of it here. The windows over a page do not pass
 * their keys to it, & a panel inside the page takes the key first
 *
 * @param open opens the main menu
 */
@Composable
internal fun Modifier.mainMenuKey(open: () -> Unit): Modifier {
    val view = LocalView.current
    return onKeyEvent {
        if (it.key != Key.Menu) return@onKeyEvent false
        val focused = view.focusedNode()
        if (focused?.isField() == true) return@onKeyEvent false
        // Held, it acts once
        if (it.type == KeyEventType.KeyDown && it.nativeKeyEvent.repeatCount == 0) {
            if (generateSequence(focused) { node -> node.parent }.any { node -> node.config.contains(OwnMenu) }) {
                focused?.holdOk()
            } else {
                open()
            }
        }
        true
    }
}

/** A field & its keyboard may use ☰ */
private fun SemanticsNode.isField() = config.contains(SemanticsActions.SetText)

private fun SemanticsNode.holdOk() {
    config.getOrNull(SemanticsActions.OnLongClick)?.action?.invoke()
}

/** Everything the window of this view shows, as it is described */
internal fun View.allNodes(): List<SemanticsNode> =
    (this as? RootForTest)?.semanticsOwner?.getAllSemanticsNodes(mergingEnabled = false).orEmpty()

internal fun View.focusedNode(): SemanticsNode? =
    allNodes()
        .lastOrNull { it.config.getOrNull(SemanticsProperties.Focused) == true }
