package com.github.damontecres.wholphin.ui.redesign.setup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.ui.components.CircularProgress
import com.github.damontecres.wholphin.ui.isNotNullOrBlank
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import com.github.damontecres.wholphin.ui.redesign.AppText
import com.github.damontecres.wholphin.ui.redesign.FormField
import com.github.damontecres.wholphin.ui.redesign.dialogs.CenterPanel
import com.github.damontecres.wholphin.ui.redesign.settings.PanelButton
import com.github.damontecres.wholphin.ui.setup.SwitchUserState
import com.github.damontecres.wholphin.ui.tryRequestFocus
import com.github.damontecres.wholphin.util.LoadingState
import org.jellyfin.sdk.model.api.QuickConnectResult

@Composable
private fun PanelText(text: String) {
    Text(
        text = text,
        color = PlayerTheme.Content,
        fontSize = AppText.Body,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
internal fun PanelError(state: LoadingState) {
    if (state !is LoadingState.Error) return
    // The view model writes these in English only
    val message =
        when (state.message) {
            "Invalid username or password" -> stringResource(R.string.personal_login_invalid)
            "Error during login" -> stringResource(R.string.personal_login_failed)
            "Error with Quick Connect" -> stringResource(R.string.personal_login_quick_connect_failed)
            else -> state.message
        }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
        listOfNotNull(
            message,
            state.exception?.localizedMessage,
            state.exception
                ?.cause
                ?.localizedMessage
                ?.let { stringResource(R.string.personal_login_cause, it) },
        ).forEach {
            Text(
                text = it,
                color = MaterialTheme.colorScheme.error,
                fontSize = AppText.Body,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/**
 * Signing in: with the Quick Connect code, or with name & password. The same steps, messages & help
 * after several attempts as today
 */
@Composable
internal fun LoginPanel(
    serverName: String,
    state: SwitchUserState,
    useQuickConnect: Boolean,
    username: String,
    onUsernameChange: (String) -> Unit,
    onUsePassword: () -> Unit,
    onLogin: (password: String) -> Unit,
    onPasswordChange: () -> Unit,
    onDebugInfo: () -> Unit,
    onDismiss: () -> Unit,
) {
    // The keyboard comes from the bottom: fields stay above it
    CenterPanel(onDismiss = onDismiss, atTop = true) {
        if (useQuickConnect) {
            QuickConnect(serverName, state.quickConnectStatus, state.switchUserState, onUsePassword)
        } else {
            var password by remember { mutableStateOf("") }
            val user = remember { FocusRequester() }
            val secret = remember { FocusRequester() }
            LaunchedEffect(Unit) {
                if (username.isBlank()) user.tryRequestFocus() else secret.tryRequestFocus()
            }
            LaunchedEffect(password) { onPasswordChange() }
            PanelText(stringResource(R.string.personal_login_enter, serverName))
            PanelError(state.switchUserState)
            LabelledField(
                label = stringResource(R.string.username),
                value = username,
                onValueChange = onUsernameChange,
                type = KeyboardType.Text,
                imeAction = ImeAction.Next,
                actions = KeyboardActions(onNext = { secret.tryRequestFocus() }),
                valid = state.switchUserState !is LoadingState.Error,
                modifier = Modifier.focusRequester(user).testTag("login_username"),
            )
            LabelledField(
                label = stringResource(R.string.password),
                value = password,
                onValueChange = { password = it },
                type = KeyboardType.Password,
                imeAction = ImeAction.Go,
                actions = KeyboardActions(onGo = { onLogin(password) }),
                valid = state.switchUserState !is LoadingState.Error,
                modifier = Modifier.focusRequester(secret).testTag("login_password"),
            )
            PanelButton(
                text = stringResource(R.string.login),
                onClick = { onLogin(password) },
                modifier = Modifier.testTag("login_submit"),
                enabled = username.isNotNullOrBlank(),
            )
        }
        if (state.loginAttempts > 2) {
            PanelText(stringResource(R.string.personal_login_trouble))
            PanelButton(stringResource(R.string.show_debug_info), onDebugInfo)
        }
    }
}

@Composable
private fun QuickConnect(
    serverName: String,
    status: QuickConnectResult?,
    state: LoadingState,
    onUsePassword: () -> Unit,
) {
    val button = remember { FocusRequester() }
    LaunchedEffect(Unit) { button.tryRequestFocus() }
    if (status == null && state !is LoadingState.Error) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CircularProgress(Modifier.size(20.dp))
            Text(
                text = stringResource(R.string.personal_login_waiting),
                color = PlayerTheme.Content,
                fontSize = AppText.Body,
            )
        }
    } else if (status != null) {
        PanelText(stringResource(R.string.personal_login_use_quick_connect, serverName))
        Text(
            text = status.code,
            color = PlayerTheme.Content,
            fontSize = 48.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 6.sp,
            modifier = Modifier.testTag("quick_connect_code"),
        )
    }
    PanelError(state)
    PanelButton(
        text = stringResource(R.string.username_or_password),
        onClick = onUsePassword,
        modifier = Modifier.focusRequester(button).testTag("use_password"),
    )
}

@Composable
internal fun LabelledField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    type: KeyboardType,
    imeAction: ImeAction,
    actions: KeyboardActions,
    modifier: Modifier = Modifier,
    valid: Boolean = true,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            color = PlayerTheme.ContentMuted,
            fontSize = AppText.Note,
            lineHeight = AppText.NoteLine,
        )
        FormField(
            value = value,
            onValueChange = onValueChange,
            keyboardOptions =
                KeyboardOptions(
                    capitalization = KeyboardCapitalization.None,
                    autoCorrectEnabled = false,
                    keyboardType = type,
                    imeAction = imeAction,
                ),
            keyboardActions = actions,
            valid = valid,
            modifier = modifier.fillMaxWidth(),
        )
    }
}
