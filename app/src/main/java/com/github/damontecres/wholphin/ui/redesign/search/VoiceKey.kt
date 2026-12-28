package com.github.damontecres.wholphin.ui.redesign.search

/*
 * Wholphin-Personal redesign: the voice search as a key with its name. It does what VoiceSearchButton does
 * and shows what is heard in VoicePanel: check it when upstream changes that function
 */

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.ui.components.VoiceInputManager
import com.github.damontecres.wholphin.ui.components.VoiceInputState
import com.github.damontecres.wholphin.ui.redesign.ActionKey
import com.github.damontecres.wholphin.ui.redesign.NamedKeys
import com.github.damontecres.wholphin.ui.redesign.PlayerKeyHeight
import kotlinx.coroutines.delay

private const val ERROR_DISMISS_MS = 3000L

@Composable
fun VoiceKey(
    voice: VoiceInputManager,
    onResult: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by voice.state.collectAsStateWithLifecycle()
    val soundLevel by voice.soundLevel.collectAsStateWithLifecycle()
    val partial by voice.partialResult.collectAsStateWithLifecycle()

    LaunchedEffect(state) {
        when (val current = state) {
            is VoiceInputState.Result -> {
                onResult(current.text)
                // The focus is restored before the dialog goes
                delay(50)
                voice.acknowledge()
            }

            is VoiceInputState.Error -> {
                if (!current.isRetryable) {
                    delay(ERROR_DISMISS_MS)
                    voice.acknowledge()
                }
            }

            else -> {}
        }
    }

    val permission =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) voice.onPermissionGranted() else voice.onPermissionDenied()
        }

    val current = state
    val listening = current is VoiceInputState.Starting || current is VoiceInputState.Listening
    if (listening || current is VoiceInputState.Processing || current is VoiceInputState.Error) {
        val error = current as? VoiceInputState.Error
        VoicePanel(
            soundLevel = soundLevel,
            partialResult = partial,
            isStarting = current is VoiceInputState.Starting,
            isProcessing = current is VoiceInputState.Processing,
            errorMessage = error?.messageResId?.let { stringResource(it) },
            isRetryable = error?.isRetryable == true,
            onRetry = { voice.startListening() },
            onDismiss = { voice.stopListening() },
        )
    }

    NamedKeys(
        height = PlayerKeyHeight,
        keys =
            listOf(
                ActionKey(
                    icon = R.drawable.personal_ic_mic,
                    label = stringResource(R.string.voice_search),
                    testTag = "voice",
                    modifier = modifier,
                    onClick = {
                        when {
                            listening -> voice.stopListening()
                            voice.hasPermission -> voice.startListening()
                            else -> permission.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                ),
            ),
    )
}
