package com.github.damontecres.wholphin.ui.redesign.settings

/*
 * Wholphin-Personal redesign: a box in the middle of the page, for choices seen all at once
 */

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.ui.playback.isBackKey
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import com.github.damontecres.wholphin.ui.redesign.AppText
import com.github.damontecres.wholphin.ui.redesign.LocalPageColors

/**
 * @param subtitle what the choice gives, under the title
 * @param trailing the keys beside the title
 */
@Composable
internal fun PopupBox(
    title: String,
    subtitle: String,
    width: Dp,
    onDismiss: () -> Unit,
    trailing: @Composable () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        (LocalView.current.parent as? DialogWindowProvider)?.window?.setDimAmount(.7f)
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize().padding(vertical = 24.dp)) {
            val shape = RoundedCornerShape(12.dp)
            Column(
                modifier =
                    Modifier
                        .width(width)
                        .background(LocalPageColors.current.panel, shape)
                        .border(1.dp, Color.White.copy(alpha = .1f), shape)
                        .onPreviewKeyEvent {
                            if (!isBackKey(it)) return@onPreviewKeyEvent false
                            if (it.type == KeyEventType.KeyUp) onDismiss()
                            true
                        }.padding(24.dp)
                        .testTag("popup"),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = title,
                        color = PlayerTheme.Content,
                        fontSize = 20.sp,
                        lineHeight = 26.sp,
                        modifier = Modifier.weight(1f),
                    )
                    trailing()
                }
                Text(
                    text = subtitle,
                    color = PlayerTheme.ContentMuted,
                    fontSize = AppText.Note,
                    lineHeight = AppText.NoteLine,
                    modifier = Modifier.testTag("popup_subtitle"),
                )
                content()
            }
        }
    }
}

/** A key or a box of a popup: white with the focus */
@Composable
internal fun PopupKey(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    container: Color = Color.White.copy(alpha = .07f),
    content: Color = PlayerTheme.Content,
    shape: RoundedCornerShape = RoundedCornerShape(6.dp),
    outline: Color? = null,
    inside: @Composable () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = ClickableSurfaceDefaults.shape(shape),
        colors =
            ClickableSurfaceDefaults.colors(
                containerColor = container,
                contentColor = content,
                focusedContainerColor = PlayerTheme.FocusContainer,
                focusedContentColor = PlayerTheme.FocusContent,
                pressedContainerColor = PlayerTheme.FocusContainer,
                pressedContentColor = PlayerTheme.FocusContent,
            ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
        border =
            ClickableSurfaceDefaults.border(
                border = if (outline == null) Border.None else Border(BorderStroke(1.dp, outline), shape = shape),
                focusedBorder = Border.None,
            ),
        modifier = modifier,
    ) {
        inside()
    }
}
