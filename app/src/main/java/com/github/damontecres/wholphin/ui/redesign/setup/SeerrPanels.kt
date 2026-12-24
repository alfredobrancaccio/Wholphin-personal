package com.github.damontecres.wholphin.ui.redesign.setup

import android.widget.Toast
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.data.model.SeerrAuthMethod
import com.github.damontecres.wholphin.services.SeerrState
import com.github.damontecres.wholphin.ui.components.CircularProgress
import com.github.damontecres.wholphin.ui.isNotNullOrBlank
import com.github.damontecres.wholphin.ui.preferences.rememberSeerrDialogBody
import com.github.damontecres.wholphin.ui.redesign.dialogs.CenterPanel
import com.github.damontecres.wholphin.ui.redesign.dialogs.ConfirmPanel
import com.github.damontecres.wholphin.ui.redesign.settings.PanelButton
import com.github.damontecres.wholphin.ui.redesign.settings.SettingRow
import com.github.damontecres.wholphin.ui.setup.seerr.SeerrDialogMode
import com.github.damontecres.wholphin.ui.setup.seerr.SwitchSeerrViewModel
import com.github.damontecres.wholphin.ui.tryRequestFocus
import com.github.damontecres.wholphin.util.LoadingState

/** The panels of the Seerr server: the ones of the current dialogs, with the new look */
@Composable
internal fun SeerrPanels(
    mode: SeerrDialogMode,
    connection: SeerrState,
    onDismiss: () -> Unit,
    seerrVm: SwitchSeerrViewModel,
) {
    when (mode) {
        is SeerrDialogMode.Remove -> {
            val body = rememberSeerrDialogBody(mode.current.user, mode.current.server, connection.pluginProvided)
            if (connection.pluginProvided) {
                // The server provides it: only to be read
                CenterPanel(onDismiss = onDismiss) {
                    androidx.tv.material3.Text(
                        text = body,
                        color = com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme.Content,
                    )
                    val close = remember { FocusRequester() }
                    LaunchedEffect(Unit) { close.tryRequestFocus() }
                    PanelButton(stringResource(R.string.cancel), onDismiss, Modifier.focusRequester(close))
                }
            } else {
                ConfirmPanel(
                    title = stringResource(R.string.remove_seerr_server),
                    body = body,
                    onCancel = onDismiss,
                    onConfirm = {
                        seerrVm.removeServer()
                        onDismiss()
                    },
                )
            }
        }

        SeerrDialogMode.Add -> {
            AddSeerr(onDismiss, seerrVm)
        }

        is SeerrDialogMode.Error -> {
            val body = rememberSeerrDialogBody(mode.user, mode.server, connection.pluginProvided, mode.ex)
            ConfirmPanel(
                title =
                    stringResource(
                        if (connection.pluginProvided) R.string.error else R.string.remove_seerr_server,
                    ),
                body = body,
                bodyColor = MaterialTheme.colorScheme.error,
                confirmLabel = stringResource(if (connection.pluginProvided) R.string.retry else R.string.confirm),
                onCancel = onDismiss,
                onConfirm = {
                    if (connection.pluginProvided) seerrVm.retryServerFromPlugin() else seerrVm.removeServer()
                    onDismiss()
                },
            )
        }

        SeerrDialogMode.None -> {}
    }
}

@Composable
private fun AddSeerr(
    onDismiss: () -> Unit,
    seerrVm: SwitchSeerrViewModel,
) {
    val context = LocalContext.current
    val currentUser by seerrVm.currentUser.collectAsState(null)
    val state by seerrVm.state.collectAsState()
    val added = stringResource(R.string.seerr_server_added)
    var method by remember { mutableStateOf<SeerrAuthMethod?>(null) }
    LaunchedEffect(state.serverConnectionStatus) {
        if (state.serverConnectionStatus == LoadingState.Success) {
            Toast.makeText(context, added, Toast.LENGTH_SHORT).show()
            onDismiss()
        }
    }
    if (state.loading != LoadingState.Success) {
        CenterPanel(onDismiss = onDismiss) { CircularProgress(Modifier.size(32.dp)) }
        return
    }
    val chosen = method
    if (chosen == null) {
        CenterPanel(onDismiss = onDismiss, title = stringResource(R.string.seerr_login)) {
            val first = remember { FocusRequester() }
            LaunchedEffect(Unit) { first.tryRequestFocus() }
            listOf(
                SeerrAuthMethod.API_KEY to R.string.api_key,
                SeerrAuthMethod.JELLYFIN to R.string.seerr_jellyfin_user,
                SeerrAuthMethod.LOCAL to R.string.seerr_local_user,
            ).forEachIndexed { index, (option, label) ->
                SettingRow(
                    title = stringResource(label),
                    onClick = {
                        seerrVm.resetStatus()
                        method = option
                    },
                    modifier = if (index == 0) Modifier.focusRequester(first) else Modifier,
                )
            }
        }
    } else {
        // Back returns to the choice of how to sign in
        CenterPanel(onDismiss = { method = null }, atTop = true) {
            SeerrForm(
                method = chosen,
                initialUrl = state.initialUrl.orEmpty(),
                currentUsername = currentUser?.name.orEmpty(),
                status = state.serverConnectionStatus,
                onSubmit = { url, username, secret -> seerrVm.submitServer(url, username, secret, chosen) },
            )
        }
    }
}

/** URL with an API key, or with name & password */
@Composable
private fun SeerrForm(
    method: SeerrAuthMethod,
    initialUrl: String,
    currentUsername: String,
    status: LoadingState,
    onSubmit: (url: String, username: String, secret: String) -> Unit,
) {
    val withName = method != SeerrAuthMethod.API_KEY
    var error by remember(status) { mutableStateOf((status as? LoadingState.Error)?.localizedMessage) }
    var url by remember { mutableStateOf(initialUrl) }
    var username by remember { mutableStateOf(if (withName) currentUsername else "") }
    var secret by remember { mutableStateOf("") }
    val urlFocus = remember { FocusRequester() }
    val nameFocus = remember { FocusRequester() }
    val secretFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        when {
            url.isBlank() -> urlFocus
            withName && username.isBlank() -> nameFocus
            else -> secretFocus
        }.tryRequestFocus()
    }
    androidx.tv.material3.Text(
        text = stringResource(if (withName) R.string.username_or_password else R.string.enter_url_api_key),
        color = com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme.Content,
    )
    val submit = { onSubmit(url, username, secret) }
    LabelledField(
        label = stringResource(R.string.url),
        value = url,
        onValueChange = {
            error = null
            url = it
        },
        type = KeyboardType.Text,
        imeAction = ImeAction.Next,
        actions = KeyboardActions(onNext = { (if (withName) nameFocus else secretFocus).tryRequestFocus() }),
        modifier = Modifier.focusRequester(urlFocus).testTag("seerr_url"),
    )
    if (withName) {
        LabelledField(
            label = stringResource(R.string.username),
            value = username,
            onValueChange = {
                error = null
                username = it
            },
            type = KeyboardType.Text,
            imeAction = ImeAction.Next,
            actions = KeyboardActions(onNext = { secretFocus.tryRequestFocus() }),
            modifier = Modifier.focusRequester(nameFocus),
        )
    }
    LabelledField(
        label = stringResource(if (withName) R.string.password else R.string.api_key),
        value = secret,
        onValueChange = {
            error = null
            secret = it
        },
        type = KeyboardType.Password,
        imeAction = ImeAction.Go,
        actions = KeyboardActions(onGo = { submit() }),
        modifier = Modifier.focusRequester(secretFocus),
    )
    error?.let {
        androidx.tv.material3.Text(text = it, color = MaterialTheme.colorScheme.error)
    }
    if (status == LoadingState.Loading) {
        CircularProgress(Modifier.size(24.dp))
    } else {
        PanelButton(
            text = stringResource(R.string.submit),
            onClick = { submit() },
            enabled =
                error.isNullOrBlank() && url.isNotNullOrBlank() &&
                    if (withName) username.isNotNullOrBlank() else secret.isNotNullOrBlank(),
        )
    }
}
