package com.github.damontecres.wholphin.ui.redesign

import android.content.res.Resources
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.tv.material3.LocalTextStyle
import com.github.damontecres.wholphin.ui.components.DialogItem
import com.github.damontecres.wholphin.ui.components.DialogItemEntry
import com.github.damontecres.wholphin.ui.components.DialogPopup
import com.github.damontecres.wholphin.ui.playback.personal.PanelList
import com.github.damontecres.wholphin.ui.playback.personal.PanelRow
import com.github.damontecres.wholphin.ui.playback.personal.PlayerPanel

/** Set by the redesigned screens: the context menu then opens beside what was pressed */
val LocalContextMenuAsPanel = compositionLocalOf { false }

/** Of the menus, as wide as their entries between these two */
private val PanelMinWidth = 180.dp
internal val PanelWidth = 320.dp

/** What a row has around its label: the panel, the room for the mark, the paddings */
private val AroundLabel = 74.dp
private val AroundTitle = 42.dp

/** A title alone does not make the menu wider than this */
private val TitleMaxWidth = 240.dp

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
    initialIndex: Int = 0,
) {
    if (LocalContextMenuAsPanel.current) {
        val view = LocalView.current
        // Where it is now: the page may change under the menu
        val pressed = remember { view.pressedElement() }
        val width = menuWidth(title, dialogItems)
        Dialog(
            onDismissRequest = onDismissRequest,
            properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
        ) {
            val menu = @Composable {
                ContextMenuPanel(
                    title,
                    dialogItems,
                    onDismissRequest,
                    dismissOnClick,
                    fromLongClick,
                    width = width,
                    initialIndex = initialIndex,
                )
            }
            // Opened by a key, such as "More", & not by holding OK on a card
            PlacedMenu(pressed, width, overTexts = !fromLongClick, menu)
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

private fun DialogItem.label(resources: Resources): String =
    when (val value = label) {
        is Int -> resources.getString(value)
        else -> value?.toString().orEmpty()
    }

/** No wider than what is written in it. A long title is cut, the entries go on two lines */
@Composable
internal fun menuWidth(
    title: String,
    dialogItems: List<DialogItemEntry>,
): Dp {
    val resources = LocalResources.current
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    val style = LocalTextStyle.current.merge(TextStyle(fontSize = AppText.Body, fontWeight = FontWeight.SemiBold))
    return remember(title, dialogItems, style, density) {
        fun width(text: String) =
            with(density) {
                measurer
                    .measure(text, style, maxLines = 1)
                    .size.width
                    .toDp()
            }
        val items = dialogItems.filterIsInstance<DialogItem>()
        // With more than a name in them, all the room there is
        if (items.any { it.label == null || it.supportingContent != null }) return@remember PanelWidth
        val entries = items.maxOfOrNull { width(it.label(resources)) } ?: 0.dp
        maxOf(entries + AroundLabel, minOf(width(title) + AroundTitle, TitleMaxWidth)).coerceIn(PanelMinWidth, PanelWidth)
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
    width: Dp = PanelWidth,
    initialIndex: Int = 0,
) {
    val resources = LocalResources.current
    // Opened by holding OK: what is still being held must not act on the first entry
    var armed by remember { mutableStateOf(!fromLongClick) }
    val rows =
        dialogItems.filterIsInstance<DialogItem>().map { item ->
            PanelRow(
                title = item.label(resources),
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
        width = width,
        onBack = onDismissRequest,
        // Its own menu is already open: ☰ closes it
        onMenu = onDismissRequest,
        modifier =
            modifier.onPreviewKeyEvent {
                if (it.key.nativeKeyCode !in selectKeys) return@onPreviewKeyEvent false
                if (it.type == KeyEventType.KeyDown && it.nativeKeyEvent.repeatCount == 0) armed = true
                !armed
            },
    ) {
        PanelList(rows, initialIndex = initialIndex.coerceAtLeast(0))
    }
}

private val selectKeys =
    setOf(Key.DirectionCenter.nativeKeyCode, Key.Enter.nativeKeyCode, Key.NumPadEnter.nativeKeyCode)
