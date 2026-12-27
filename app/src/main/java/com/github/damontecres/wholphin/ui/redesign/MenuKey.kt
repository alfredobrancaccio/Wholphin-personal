package com.github.damontecres.wholphin.ui.redesign

/*
 * Wholphin-Personal redesign: ☰ on the remote does what holding OK does on what has the focus. It is
 * the action the focused element already declares, so no card has to know about the key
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
import androidx.compose.ui.semantics.getAllSemanticsNodes
import androidx.compose.ui.semantics.getOrNull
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
        // A field & its keyboard may use it
        if (focused?.config?.contains(SemanticsActions.SetText) == true) return@onKeyEvent false
        // Held, it acts once
        if (it.type == KeyEventType.KeyDown && it.nativeKeyEvent.repeatCount == 0) {
            if (onClose != null) {
                onClose()
            } else {
                focused
                    ?.config
                    ?.getOrNull(SemanticsActions.OnLongClick)
                    ?.action
                    ?.invoke()
            }
        }
        true
    }
}

/** Everything the window of this view shows, as it is described */
internal fun View.allNodes(): List<SemanticsNode> =
    (this as? RootForTest)?.semanticsOwner?.getAllSemanticsNodes(mergingEnabled = false).orEmpty()

internal fun View.focusedNode(): SemanticsNode? =
    allNodes()
        .lastOrNull { it.config.getOrNull(SemanticsProperties.Focused) == true }
