package com.github.damontecres.wholphin.ui.redesign

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.nativeKeyCode
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.github.damontecres.wholphin.ui.components.DialogItem
import com.github.damontecres.wholphin.ui.components.DialogItemEntry
import com.github.damontecres.wholphin.ui.components.DialogPopup
import com.github.damontecres.wholphin.ui.playback.personal.PanelList
import com.github.damontecres.wholphin.ui.playback.personal.PanelRow
import com.github.damontecres.wholphin.ui.playback.personal.PlayerPanel
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme

/** Set by the redesigned screens: the context menu is then a side panel */
val LocalContextMenuAsPanel = compositionLocalOf { false }

internal val PanelWidth = 320.dp

/**
 * The list of a context menu. The entries, their conditions & actions are the ones built by
 * [ContextMenu][com.github.damontecres.wholphin.ui.components.ContextMenu], only the look changes
 */
@Composable
fun ContextMenuPopup(
    title: String,
    dialogItems: List<DialogItemEntry>,
    onDismissRequest: () -> Unit,
    dismissOnClick: Boolean,
    fromLongClick: Boolean,
) {
    if (LocalContextMenuAsPanel.current) {
        Dialog(
            onDismissRequest = onDismissRequest,
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Box(
                contentAlignment = Alignment.CenterEnd,
                modifier = Modifier.fillMaxSize().padding(PlayerTheme.ScreenPadding),
            ) {
                ContextMenuPanel(title, dialogItems, onDismissRequest, dismissOnClick, fromLongClick)
            }
        }
    } else {
        DialogPopup(
            showDialog = true,
            title = title,
            dialogItems = dialogItems,
            onDismissRequest = onDismissRequest,
            dismissOnClick = dismissOnClick,
            waitToLoad = fromLongClick,
        )
    }
}

@Composable
fun ContextMenuPanel(
    title: String,
    dialogItems: List<DialogItemEntry>,
    onDismissRequest: () -> Unit,
    dismissOnClick: Boolean,
    fromLongClick: Boolean,
    modifier: Modifier = Modifier,
) {
    val resources = LocalResources.current
    // Opened by holding OK: what is still being held must not act on the first entry
    var armed by remember { mutableStateOf(!fromLongClick) }
    val rows =
        dialogItems.filterIsInstance<DialogItem>().map { item ->
            val label =
                when (val value = item.label) {
                    is Int -> resources.getString(value)
                    else -> value?.toString().orEmpty()
                }
            PanelRow(
                title = label,
                selected = item.selected,
                enabled = item.enabled,
                image =
                    item.leadingContent?.let { leading ->
                        { Box(Modifier.size(18.dp), contentAlignment = Alignment.Center) { leading() } }
                    },
                onClick = {
                    if (dismissOnClick || item.dismissOnClick) onDismissRequest()
                    item.onClick()
                },
            )
        }
    PlayerPanel(
        title = title,
        width = PanelWidth,
        onBack = onDismissRequest,
        // Its own menu is already open: ☰ closes it
        modifier =
            modifier.menuKey(onClose = onDismissRequest).onPreviewKeyEvent {
                if (it.key.nativeKeyCode !in selectKeys) return@onPreviewKeyEvent false
                if (it.type == KeyEventType.KeyDown && it.nativeKeyEvent.repeatCount == 0) armed = true
                !armed
            },
    ) {
        PanelList(rows, initialIndex = 0, wrap = true)
    }
}

private val selectKeys =
    setOf(Key.DirectionCenter.nativeKeyCode, Key.Enter.nativeKeyCode, Key.NumPadEnter.nativeKeyCode)
