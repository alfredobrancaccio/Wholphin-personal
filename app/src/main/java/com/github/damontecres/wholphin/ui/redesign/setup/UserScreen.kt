package com.github.damontecres.wholphin.ui.redesign.setup

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.tv.material3.Icon
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.data.model.JellyfinServer
import com.github.damontecres.wholphin.data.model.JellyfinUser
import com.github.damontecres.wholphin.services.SetupDestination
import com.github.damontecres.wholphin.ui.components.DialogItem
import com.github.damontecres.wholphin.ui.components.LoadingPage
import com.github.damontecres.wholphin.ui.nav.Destination
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import com.github.damontecres.wholphin.ui.redesign.AppText
import com.github.damontecres.wholphin.ui.redesign.ContextMenuPopup
import com.github.damontecres.wholphin.ui.redesign.LocalContextMenuAsPanel
import com.github.damontecres.wholphin.ui.redesign.LocalPageColors
import com.github.damontecres.wholphin.ui.redesign.LongKeySurface
import com.github.damontecres.wholphin.ui.redesign.NewLook
import com.github.damontecres.wholphin.ui.redesign.dialogs.ConfirmPanel
import com.github.damontecres.wholphin.ui.redesign.settings.PanelButton
import com.github.damontecres.wholphin.ui.serverSupportedMessage
import com.github.damontecres.wholphin.ui.setup.JellyfinUserAndImage
import com.github.damontecres.wholphin.ui.setup.SwitchErrorMessage
import com.github.damontecres.wholphin.ui.setup.SwitchUserResult
import com.github.damontecres.wholphin.ui.setup.SwitchUserViewModel
import com.github.damontecres.wholphin.ui.setup.rememberIdColor
import com.github.damontecres.wholphin.ui.setup.rememberPinCheck
import com.github.damontecres.wholphin.ui.tryRequestFocus
import com.github.damontecres.wholphin.util.LoadingState
import kotlinx.coroutines.launch

/** The access pages have the letters & the background of the others, with nothing behind them */
@Composable
internal fun SetupLook(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) = NewLook {
    CompositionLocalProvider(LocalContentColor provides PlayerTheme.Content) {
        Box(modifier.background(LocalPageColors.current.background)) { content() }
    }
}

/** The title of an access page, with the server or nothing below */
@Composable
internal fun SetupTitle(
    title: String,
    below: String,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = title,
            color = PlayerTheme.Content,
            style = AppText.title(AppText.TitleSmall),
        )
        if (below.isNotBlank()) {
            Text(
                text = below,
                color = PlayerTheme.ContentMuted,
                fontSize = AppText.Body,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** A page which could not be loaded: what happened, try again & the way out */
@Composable
internal fun SetupError(
    state: LoadingState.Error,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    leave: (@Composable () -> Unit)? = null,
) {
    val retry = remember { FocusRequester() }
    LaunchedEffect(Unit) { retry.tryRequestFocus() }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        modifier = modifier.fillMaxSize(),
    ) {
        Text(
            text = stringResource(R.string.error),
            color = PlayerTheme.Content,
            style = AppText.title(AppText.TitleSmall),
        )
        Box(Modifier.size(width = 560.dp, height = androidx.compose.ui.unit.Dp.Unspecified)) { PanelError(state) }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PanelButton(
                stringResource(R.string.retry),
                onRetry,
                Modifier.focusRequester(retry).testTag("retry"),
            )
            leave?.invoke()
        }
    }
}

/**
 * Wholphin-Personal redesign: who is watching. The view model & its steps are the current ones
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun NewUserScreen(
    server: JellyfinServer,
    modifier: Modifier = Modifier,
    viewModel: SwitchUserViewModel =
        hiltViewModel<SwitchUserViewModel, SwitchUserViewModel.Factory>(
            creationCallback = { it.create(server) },
        ),
) = SetupLook(modifier) {
    Users(server, Modifier.fillMaxSize(), viewModel)
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun Users(
    server: JellyfinServer,
    modifier: Modifier,
    viewModel: SwitchUserViewModel,
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) { viewModel.init() }
    val state by viewModel.state.collectAsState()
    val currentUser by viewModel.serverRepository.currentUserFlow.collectAsState(null)

    var showLogin by remember { mutableStateOf(false) }
    var loginUser by remember(server) { mutableStateOf<JellyfinUser?>(null) }
    var username by remember(loginUser) { mutableStateOf(loginUser?.name ?: "") }
    var pinUser by remember { mutableStateOf<JellyfinUserAndImage?>(null) }
    var menuUser by remember { mutableStateOf<JellyfinUserAndImage?>(null) }
    var deleteUser by remember { mutableStateOf<JellyfinUserAndImage?>(null) }

    fun showLoginFor(user: JellyfinUser?) {
        loginUser = user
        showLogin = true
    }

    fun switchTo(user: JellyfinUser) {
        val result = viewModel.trySwitchUser(user)
        scope.launch {
            when (val r = result.await()) {
                is SwitchUserResult.Error -> {
                    Toast.makeText(context, r.errorMessage, Toast.LENGTH_LONG).show()
                    if (r.showLogin) showLoginFor(user)
                }

                // The view model goes on
                SwitchUserResult.Success -> {}
            }
        }
    }

    fun choose(user: JellyfinUserAndImage) {
        when {
            user.user.accessToken == null || user.user.requireLogin -> showLoginFor(user.user)
            user.user.hasPin -> pinUser = user
            else -> switchTo(user.user)
        }
    }

    LaunchedEffect(state.switchUserState) {
        val s = state.switchUserState
        if (!showLogin && s is LoadingState.Error) {
            Toast
                .makeText(
                    context,
                    resources.getString(R.string.personal_login_error, s.message ?: s.exception?.localizedMessage),
                    Toast.LENGTH_LONG,
                ).show()
        }
    }

    val switchServer = { viewModel.setupNavigationManager.navigateTo(SetupDestination.ServerList) }
    val serverName = server.name ?: server.url

    when (val loading = state.loading) {
        is LoadingState.Error -> {
            SetupError(loading, onRetry = viewModel::init, modifier = modifier) {
                PanelButton(stringResource(R.string.switch_servers), switchServer)
            }
        }

        LoadingState.Loading,
        LoadingState.Pending,
        -> {
            LoadingPage(modifier)
        }

        LoadingState.Success -> {
            Box(modifier = modifier) {
                val row = remember { FocusRequester() }
                val first = remember { FocusRequester() }
                // Also after a user was removed, whose circle had the focus
                LaunchedEffect(state.users.size) { row.tryRequestFocus() }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(40.dp),
                    modifier = Modifier.fillMaxWidth().align(Alignment.Center),
                ) {
                    SetupTitle(stringResource(R.string.personal_who_is_watching), serverName)
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(32.dp),
                        contentPadding = PaddingValues(horizontal = PlayerTheme.ScreenPadding, vertical = 8.dp),
                        modifier =
                            Modifier
                                .wrapContentWidth()
                                .focusRestorer(first)
                                .focusRequester(row)
                                .testTag("users"),
                    ) {
                        itemsIndexed(state.users) { index, user ->
                            val name = user.user.name ?: user.user.id.toString()
                            RoundTile(
                                name = name,
                                color =
                                    rememberIdColor(user.user.id)
                                        .copy(alpha = if (user.user.id == currentUser?.id) .7f else .5f),
                                onClick = { choose(user) },
                                onLongClick = { menuUser = user },
                                modifier =
                                    (if (index == 0) Modifier.focusRequester(first) else Modifier)
                                        .testTag("user_$index"),
                            ) {
                                ProfilePicture(name, user.imageUrl)
                            }
                        }
                        item {
                            RoundTile(
                                name = stringResource(R.string.add_user),
                                color = LongKeySurface,
                                onClick = { showLoginFor(null) },
                                modifier =
                                    (if (state.users.isEmpty()) Modifier.focusRequester(first) else Modifier)
                                        .testTag("add_user"),
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(48.dp))
                            }
                        }
                    }
                    PanelButton(
                        stringResource(R.string.switch_servers),
                        switchServer,
                        Modifier.testTag("switch_server"),
                    )
                }
                SwitchErrorMessage(
                    remember(resources, state.serverVersionSupported) {
                        resources.serverSupportedMessage(state.serverVersionSupported, state.serverVersion)
                    },
                )
            }
        }
    }

    menuUser?.let { user ->
        CompositionLocalProvider(LocalContextMenuAsPanel provides true) {
            ContextMenuPopup(
                title = user.user.name ?: user.user.id.toString(),
                dialogItems =
                    buildList {
                        add(
                            DialogItem(stringResource(R.string.switch_user), R.string.fa_arrow_left_arrow_right) {
                                choose(user)
                            },
                        )
                        if (user.known) {
                            add(
                                DialogItem(
                                    stringResource(R.string.delete),
                                    Icons.Default.Delete,
                                    Color.Red.copy(alpha = .8f),
                                ) {
                                    deleteUser = user
                                },
                            )
                        }
                    },
                onDismissRequest = { menuUser = null },
                dismissOnClick = true,
                fromLongClick = true,
            )
        }
    }
    deleteUser?.let { user ->
        ConfirmPanel(
            title = "${stringResource(R.string.delete)}: ${user.user.name ?: user.user.id}",
            body = stringResource(R.string.personal_delete_confirm),
            confirmLabel = stringResource(R.string.delete),
            onCancel = { deleteUser = null },
            onConfirm = {
                viewModel.removeUser(user.user)
                deleteUser = null
            },
        )
    }

    if (showLogin) {
        var useQuickConnect by remember { mutableStateOf(state.quickConnectEnabled) }
        LaunchedEffect(Unit) {
            viewModel.clearSwitchUserState()
            viewModel.resetAttempts()
            if (useQuickConnect) viewModel.initiateQuickConnect(server, loginUser)
        }
        LoginPanel(
            serverName = serverName,
            state = state,
            useQuickConnect = useQuickConnect,
            username = username,
            onUsernameChange = { username = it },
            onUsePassword = {
                viewModel.cancelQuickConnect()
                viewModel.clearSwitchUserState()
                useQuickConnect = false
            },
            onLogin = { password -> viewModel.login(server, loginUser, username, password) },
            onPasswordChange = viewModel::clearSwitchUserState,
            onDebugInfo = { viewModel.navigationManager.navigateTo(Destination.Debug) },
            onDismiss = {
                viewModel.cancelQuickConnect()
                loginUser = null
                showLogin = false
            },
        )
    }

    pinUser?.let { user ->
        val name = user.user.name ?: user.user.id.toString()
        val checkPin = rememberPinCheck(user.user.rowId, user.user.pin) { switchTo(user.user) }
        PinEntryPanel(
            name = name,
            color = rememberIdColor(user.user.id),
            imageUrl = user.imageUrl,
            onTextChange = checkPin,
            onClickServerAuth = {
                showLoginFor(user.user)
                pinUser = null
            },
            onDismiss = { pinUser = null },
        )
    }
}
