package com.github.damontecres.wholphin.ui.redesign.dialogs

/*
 * Wholphin-Personal redesign: a yes or no question. The focus starts on the answer which changes
 * nothing, and Back gives it
 */

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.ui.playback.isBackKey
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import com.github.damontecres.wholphin.ui.redesign.AppText
import com.github.damontecres.wholphin.ui.redesign.LocalPageColors
import com.github.damontecres.wholphin.ui.redesign.settings.PanelButton
import com.github.damontecres.wholphin.ui.tryRequestFocus

@Composable
fun ConfirmPanel(
    title: String,
    body: String?,
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
    cancelLabel: String = stringResource(R.string.cancel),
    confirmLabel: String = stringResource(R.string.confirm),
    bodyColor: Color = PlayerTheme.ContentMuted,
) {
    Dialog(
        onDismissRequest = onCancel,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        val cancel = remember { FocusRequester() }
        LaunchedEffect(Unit) { cancel.tryRequestFocus() }
        val focusManager = LocalFocusManager.current
        val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier =
                Modifier
                    .width(400.dp)
                    .background(LocalPageColors.current.panel, PlayerTheme.PanelShape)
                    .border(1.dp, PlayerTheme.Hairline, PlayerTheme.PanelShape)
                    .backGoesUp(onCancel)
                    .leftGoesUp(focusManager, rtl, onCancel)
                    .focusGroup()
                    .padding(20.dp)
                    .testTag("confirm_panel"),
        ) {
            Text(
                text = title,
                color = PlayerTheme.Content,
                fontSize = AppText.Heading,
                fontWeight = FontWeight.SemiBold,
            )
            body?.let { Text(text = it, color = bodyColor, fontSize = AppText.Body) }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                modifier = Modifier.fillMaxWidth(),
            ) {
                PanelButton(cancelLabel, onCancel, Modifier.focusRequester(cancel))
                PanelButton(confirmLabel, onConfirm)
            }
        }
    }
}
