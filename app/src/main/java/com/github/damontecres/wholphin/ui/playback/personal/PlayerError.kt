package com.github.damontecres.wholphin.ui.playback.personal

/*
 * Wholphin-Personal: the error page of the player, in place of ErrorMessage, with the same texts & action.
 * See personal/docs/PLAYBACK_UI.md
 */

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.ui.components.ErrorViewModel
import com.github.damontecres.wholphin.ui.redesign.AppText
import com.github.damontecres.wholphin.ui.redesign.MainKeySurface
import com.github.damontecres.wholphin.ui.tryRequestFocus

@Composable
internal fun PlayerError(
    message: String?,
    exception: Throwable?,
    modifier: Modifier = Modifier,
    viewModel: ErrorViewModel = hiltViewModel(),
) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.tryRequestFocus() }
    Box(
        modifier
            .fillMaxSize()
            .background(PlayerTheme.Stage),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier =
                Modifier
                    .padding(horizontal = PlayerTheme.ScreenPadding, vertical = PlayerTheme.TopPadding)
                    .widthIn(max = 640.dp),
        ) {
            Text(
                text = stringResource(R.string.compose_error_message_title),
                color = PlayerTheme.Content,
                fontSize = AppText.Heading,
                fontWeight = FontWeight.SemiBold,
            )
            // Above the details, which may be long
            Surface(
                onClick = { viewModel.sendLogs() },
                shape = ClickableSurfaceDefaults.shape(PlayerTheme.RowShape),
                colors = playerButtonColors(MainKeySurface),
                scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
                modifier =
                    Modifier
                        .focusRequester(focusRequester)
                        .testTag("player_error_send_logs"),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.height(PlayerTheme.CapsuleHeight).padding(horizontal = 16.dp),
                ) {
                    Text(text = stringResource(R.string.send_app_logs), fontSize = AppText.Body)
                }
            }
            message?.let { Detail(it, PlayerTheme.Content, 16) }
            exception?.localizedMessage?.let { Detail(it, PlayerTheme.ContentMuted, 14) }
            var cause = exception?.cause
            while (cause != null) {
                cause.localizedMessage?.let { Detail("Caused by: $it", PlayerTheme.ContentMuted, 14) }
                cause = cause.cause
            }
        }
    }
}

@Composable
private fun Detail(
    text: String,
    color: Color,
    size: Int,
) = Text(text = text, color = color, fontSize = size.sp)
