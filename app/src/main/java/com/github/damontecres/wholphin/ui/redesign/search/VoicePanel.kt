package com.github.damontecres.wholphin.ui.redesign.search

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import com.github.damontecres.wholphin.ui.redesign.AppText
import com.github.damontecres.wholphin.ui.redesign.LongKeySurface
import com.github.damontecres.wholphin.ui.redesign.dialogs.CenterPanel
import com.github.damontecres.wholphin.ui.redesign.settings.PanelButton
import com.github.damontecres.wholphin.ui.tryRequestFocus

/*
 * Wholphin-Personal redesign: what is heard while speaking, in place of VoiceSearchOverlay. The
 * states & the words are the same. Behind the microphone a light grows with the voice
 */

private const val VOICE_MS = 100
private val MicSize = 56.dp
private val LightSize = 96.dp

@Composable
internal fun VoicePanel(
    soundLevel: Float,
    partialResult: String,
    isStarting: Boolean,
    isProcessing: Boolean,
    errorMessage: String?,
    isRetryable: Boolean,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
) {
    val level by animateFloatAsState(soundLevel.coerceIn(0f, 1f), tween(VOICE_MS), label = "voice")
    val status = remember { FocusRequester() }
    val retry = remember { FocusRequester() }
    val canRetry = errorMessage != null && isRetryable
    CenterPanel(onDismiss = onDismiss) {
        LaunchedEffect(canRetry) { (if (canRetry) retry else status).tryRequestFocus() }
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(LightSize)) {
            Box(
                Modifier
                    .size(LightSize)
                    .graphicsLayer {
                        val scale = MicSize / LightSize + (1f - MicSize / LightSize) * level
                        scaleX = scale
                        scaleY = scale
                    }.background(LongKeySurface, CircleShape),
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(MicSize).background(PlayerTheme.FocusContainer, CircleShape),
            ) {
                Icon(
                    painter = painterResource(R.drawable.personal_ic_mic),
                    contentDescription = stringResource(R.string.voice_search),
                    tint = PlayerTheme.FocusContent,
                    modifier = Modifier.size(28.dp),
                )
            }
        }
        Text(
            text =
                errorMessage
                    ?: partialResult.takeIf { it.isNotBlank() }
                    ?: stringResource(
                        when {
                            isStarting -> R.string.voice_starting
                            isProcessing -> R.string.processing
                            else -> R.string.voice_search_prompt
                        },
                    ),
            color = PlayerTheme.Content,
            fontSize = AppText.Heading,
            lineHeight = AppText.Heading * 1.3f,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .focusRequester(status)
                    .focusable()
                    .testTag("voice_status"),
        )
        if (canRetry) {
            PanelButton(
                text = stringResource(R.string.retry),
                onClick = onRetry,
                modifier = Modifier.focusRequester(retry).testTag("voice_retry"),
            )
        }
        Text(
            text = stringResource(R.string.press_back_to_cancel),
            color = PlayerTheme.ContentMuted,
            fontSize = AppText.Note,
            lineHeight = AppText.NoteLine,
        )
    }
}
