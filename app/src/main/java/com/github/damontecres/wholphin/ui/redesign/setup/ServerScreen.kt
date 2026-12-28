package com.github.damontecres.wholphin.ui.redesign.setup

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Warning
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.data.model.JellyfinServer
import com.github.damontecres.wholphin.ui.AppColors
import com.github.damontecres.wholphin.ui.components.CircularProgress
import com.github.damontecres.wholphin.ui.components.DialogItem
import com.github.damontecres.wholphin.ui.components.LoadingPage
import com.github.damontecres.wholphin.ui.isNotNullOrBlank
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import com.github.damontecres.wholphin.ui.redesign.AppText
import com.github.damontecres.wholphin.ui.redesign.ContextMenuPopup
import com.github.damontecres.wholphin.ui.redesign.LocalContextMenuAsPanel
import com.github.damontecres.wholphin.ui.redesign.LongKeySurface
import com.github.damontecres.wholphin.ui.redesign.dialogs.CenterPanel
import com.github.damontecres.wholphin.ui.redesign.dialogs.ConfirmPanel
import com.github.damontecres.wholphin.ui.redesign.settings.PanelButton
import com.github.damontecres.wholphin.ui.redesign.settings.SettingRow
import com.github.damontecres.wholphin.ui.setup.ServerConnectionStatus
import com.github.damontecres.wholphin.ui.setup.ServerState
import com.github.damontecres.wholphin.ui.setup.ServerVersionSupported
import com.github.damontecres.wholphin.ui.setup.SwitchErrorMessage
import com.github.damontecres.wholphin.ui.setup.SwitchServerViewModel
import com.github.damontecres.wholphin.ui.setup.rememberIdColor
import com.github.damontecres.wholphin.ui.setup.serverErrorMessage
import com.github.damontecres.wholphin.ui.tryRequestFocus
import com.github.damontecres.wholphin.util.LoadingState
import timber.log.Timber

/** Wholphin-Personal redesign: the choice of the server. The view model & its steps are the current ones */
@Composable
fun NewServerScreen(
    modifier: Modifier = Modifier,
    viewModel: SwitchServerViewModel = hiltViewModel(),
) = SetupLook(modifier) {
    ServerPage(Modifier.fillMaxSize(), viewModel)
}

@Composable
private fun ServerPage(
    modifier: Modifier,
    viewModel: SwitchServerViewModel,
) {
    val state by viewModel.state.collectAsState()
    LaunchedEffect(Unit) { viewModel.init() }

    when (val loading = state.loading) {
        is LoadingState.Error -> {
            SetupError(loading, onRetry = viewModel::init, modifier = modifier)
        }

        LoadingState.Loading,
        LoadingState.Pending,
        -> {
            LoadingPage(modifier)
        }

        LoadingState.Success -> {
            Servers(state.servers, viewModel, modifier)
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun Servers(
    servers: List<ServerState>,
    viewModel: SwitchServerViewModel,
    modifier: Modifier = Modifier,
) {
    val resources = LocalResources.current
    var showAdd by remember { mutableStateOf(false) }
    var menuServer by remember { mutableStateOf<JellyfinServer?>(null) }
    var deleteServer by remember { mutableStateOf<JellyfinServer?>(null) }
    var focusedIndex by remember { mutableStateOf(0) }
    val row = remember { FocusRequester() }
    val first = remember { FocusRequester() }
    // Also after a server was removed, whose circle had the focus
    LaunchedEffect(servers.size) { row.tryRequestFocus() }

    Box(modifier = modifier) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(40.dp),
            modifier = Modifier.fillMaxWidth().align(Alignment.Center),
        ) {
            SetupTitle(stringResource(R.string.select_server), "")
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(32.dp),
                contentPadding = PaddingValues(horizontal = PlayerTheme.ScreenPadding, vertical = 8.dp),
                modifier =
                    Modifier
                        .wrapContentWidth()
                        .focusRestorer(first)
                        .focusRequester(row)
                        .testTag("servers"),
            ) {
                itemsIndexed(servers) { index, server ->
                    ServerTile(
                        server = server,
                        onClick = {
                            when (server.status) {
                                is ServerConnectionStatus.Success -> {
                                    viewModel.switchServer(server.server)
                                }

                                // Nothing while it is being tried
                                ServerConnectionStatus.Pending -> {}

                                is ServerConnectionStatus.Error -> {
                                    viewModel.testServer(server.server)
                                }
                            }
                        },
                        onLongClick = { menuServer = server.server },
                        modifier =
                            (if (index == 0) Modifier.focusRequester(first) else Modifier)
                                .onFocusChanged { if (it.isFocused) focusedIndex = index }
                                .testTag("server_$index"),
                    )
                }
                item {
                    RoundTile(
                        name = stringResource(R.string.add_server),
                        color = LongKeySurface,
                        onClick = { showAdd = true },
                        modifier =
                            (if (servers.isEmpty()) Modifier.focusRequester(first) else Modifier)
                                .onFocusChanged { if (it.isFocused) focusedIndex = -1 }
                                .testTag("add_server"),
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(48.dp))
                    }
                }
            }
        }
        val message =
            remember(resources, focusedIndex, servers) {
                serverErrorMessage(servers.getOrNull(focusedIndex), resources)
            }
        AnimatedContent(
            targetState = message,
            transitionSpec = { slideInVertically { it / 2 } togetherWith slideOutVertically { it } },
            modifier = Modifier.fillMaxWidth().align(Alignment.BottomCenter),
        ) { text ->
            Box(Modifier.fillMaxWidth()) { SwitchErrorMessage(text ?: "") }
        }
    }

    menuServer?.let { server ->
        CompositionLocalProvider(LocalContextMenuAsPanel provides true) {
            ContextMenuPopup(
                title = server.name ?: server.url,
                dialogItems =
                    listOf(
                        DialogItem(stringResource(R.string.switch_servers), R.string.fa_arrow_left_arrow_right) {
                            viewModel.switchServer(server)
                        },
                        DialogItem(
                            stringResource(R.string.delete),
                            Icons.Default.Delete,
                            Color.Red.copy(alpha = .8f),
                        ) {
                            deleteServer = server
                        },
                    ),
                onDismissRequest = { menuServer = null },
                dismissOnClick = true,
                fromLongClick = true,
            )
        }
    }
    deleteServer?.let { server ->
        ConfirmPanel(
            title = "${stringResource(R.string.delete)}: ${server.name ?: server.url}",
            body = stringResource(R.string.personal_delete_confirm),
            confirmLabel = stringResource(R.string.delete),
            onCancel = { deleteServer = null },
            onConfirm = {
                viewModel.removeServer(server)
                deleteServer = null
            },
        )
    }
    if (showAdd) {
        AddServerPanel(viewModel, onDismiss = { showAdd = false })
    }
}

/** A server in its colour: being tried, in trouble or ready */
@Composable
private fun ServerTile(
    server: ServerState,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val name = server.server.name?.ifBlank { null } ?: server.server.url
    val initial =
        remember(server.server) {
            (server.server.name ?: server.server.url.replace(Regex("^https?://"), ""))
                .firstOrNull()
                ?.uppercase() ?: "?"
        }
    val status = server.status
    RoundTile(
        name = name,
        color = rememberIdColor(server.server.id).copy(alpha = .5f),
        onClick = onClick,
        onLongClick = onLongClick,
        modifier = modifier,
    ) {
        when {
            status == ServerConnectionStatus.Pending -> {
                CircularProgress(Modifier.size(36.dp))
            }

            status is ServerConnectionStatus.Error || server.versionSupported != ServerVersionSupported.SUPPORTED -> {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = (status as? ServerConnectionStatus.Error)?.message,
                        tint =
                            if (server.versionSupported == ServerVersionSupported.NOT_SUPPORTED_IN_FUTURE) {
                                AppColors.GoldenYellow
                            } else {
                                MaterialTheme.colorScheme.error
                            },
                        modifier = Modifier.size(36.dp),
                    )
                    Text(text = initial, fontSize = 22.sp)
                }
            }

            else -> {
                Text(text = initial, fontSize = 44.sp)
            }
        }
    }
}

/** The servers found on the local network, or the address by hand */
@Composable
private fun AddServerPanel(
    viewModel: SwitchServerViewModel,
    onDismiss: () -> Unit,
) {
    val state by viewModel.state.collectAsState()
    var byHand by remember { mutableStateOf(false) }
    val permission =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) viewModel.discoverServers() else byHand = true
        }
    LaunchedEffect(Unit) {
        viewModel.clearAddServerState()
        if (viewModel.hasPermission) {
            viewModel.discoverServers()
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.CINNAMON_BUN) {
            permission.launch(Manifest.permission.ACCESS_LOCAL_NETWORK)
        } else {
            Timber.w("No ACCESS_LOCAL_NETWORK permission on API %s", Build.VERSION.SDK_INT)
        }
    }
    CenterPanel(
        onDismiss = {
            viewModel.clearAddServerState()
            onDismiss()
        },
        title = stringResource(if (byHand) R.string.enter_server_url else R.string.discovered_servers),
        atTop = byHand,
    ) {
        if (!byHand) {
            val manual = remember { FocusRequester() }
            val found = remember { FocusRequester() }
            val any = state.discoveredServers.isNotEmpty()
            LaunchedEffect(any) { (if (any) found else manual).tryRequestFocus() }
            if (!any) {
                Text(
                    text = stringResource(R.string.searching),
                    color = PlayerTheme.ContentMuted,
                    fontSize = AppText.Body,
                )
            } else {
                LazyColumn(Modifier.fillMaxWidth().heightIn(max = 280.dp)) {
                    itemsIndexed(state.discoveredServers, key = { _, server -> server.url }) { index, server ->
                        val name = server.name?.ifBlank { null }
                        SettingRow(
                            title = name ?: server.url,
                            description = name?.let { server.url },
                            onClick = { viewModel.addServer(server.url, showToast = true) },
                            modifier = if (index == 0) Modifier.focusRequester(found) else Modifier,
                        )
                    }
                }
            }
            PanelButton(
                stringResource(R.string.enter_server_address),
                { byHand = true },
                Modifier.focusRequester(manual).testTag("enter_address"),
            )
        } else {
            val add = state.addServerState
            var url by remember { mutableStateOf("") }
            val submit = { viewModel.addServer(url, showToast = false) }
            val field = remember { FocusRequester() }
            LaunchedEffect(Unit) { field.tryRequestFocus() }
            LaunchedEffect(url) { viewModel.clearAddServerState() }
            LabelledField(
                label = stringResource(R.string.url),
                value = url,
                onValueChange = { url = it },
                type = KeyboardType.Uri,
                imeAction = ImeAction.Go,
                actions = KeyboardActions(onGo = { submit() }),
                modifier = Modifier.testTag("server_url_text").focusRequester(field),
            )
            if (add is LoadingState.Error) {
                Text(
                    text = add.message ?: add.exception?.localizedMessage ?: stringResource(R.string.personal_login_server_failed),
                    color = MaterialTheme.colorScheme.error,
                    fontSize = AppText.Body,
                )
            }
            if (add == LoadingState.Loading) {
                CircularProgress(Modifier.size(32.dp))
            } else {
                PanelButton(
                    text = stringResource(R.string.submit),
                    onClick = { submit() },
                    enabled = url.isNotNullOrBlank() && add == LoadingState.Pending,
                    modifier = Modifier.testTag("server_submit"),
                )
            }
        }
    }
}
