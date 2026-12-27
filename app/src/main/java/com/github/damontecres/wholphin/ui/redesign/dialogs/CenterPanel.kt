package com.github.damontecres.wholphin.ui.redesign.dialogs

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.ui.playback.isBackKey
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import com.github.damontecres.wholphin.ui.redesign.AppText
import com.github.damontecres.wholphin.ui.redesign.LocalPageColors
import com.github.damontecres.wholphin.ui.redesign.menuKey

/**
 * Wholphin-Personal redesign: a panel in the middle of the screen, a window of its own. Back goes one
 * level up
 *
 * @param atTop keeps it in the upper part, so the on screen keyboard does not cover its fields
 */
@Composable
fun CenterPanel(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    width: Dp = 420.dp,
    atTop: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            contentAlignment = if (atTop) Alignment.TopCenter else Alignment.Center,
            modifier = Modifier.fillMaxSize().padding(vertical = PlayerTheme.TopPadding),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier =
                    modifier
                        .menuKey()
                        .width(width)
                        .background(LocalPageColors.current.panel, PlayerTheme.PanelShape)
                        .border(1.dp, PlayerTheme.Hairline, PlayerTheme.PanelShape)
                        .backGoesUp(onDismiss)
                        .focusGroup()
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp)
                        .testTag("center_panel"),
            ) {
                title?.let {
                    Text(
                        text = it,
                        color = PlayerTheme.Content,
                        fontSize = AppText.Heading,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                    )
                }
                content()
            }
        }
    }
}

/** Back goes one level up, as in the other panels */
internal fun Modifier.backGoesUp(onBack: () -> Unit): Modifier =
    onKeyEvent {
        if (!isBackKey(it)) return@onKeyEvent false
        if (it.type == KeyEventType.KeyUp) onBack()
        true
    }
