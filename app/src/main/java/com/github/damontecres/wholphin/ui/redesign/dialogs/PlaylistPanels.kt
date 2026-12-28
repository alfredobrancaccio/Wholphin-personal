package com.github.damontecres.wholphin.ui.redesign.dialogs

/*
 * Wholphin-Personal redesign: the playlists to add to, & the name of a new one
 */

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.data.model.PlaylistInfo
import com.github.damontecres.wholphin.ui.detail.PlaylistLoadingState
import com.github.damontecres.wholphin.ui.playback.personal.PanelList
import com.github.damontecres.wholphin.ui.playback.personal.PanelRow
import com.github.damontecres.wholphin.ui.playback.personal.PlayerSpinner
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import com.github.damontecres.wholphin.ui.redesign.AppText
import com.github.damontecres.wholphin.ui.redesign.FormField
import com.github.damontecres.wholphin.ui.redesign.settings.PanelButton
import com.github.damontecres.wholphin.ui.redesign.settings.SidePanel
import com.github.damontecres.wholphin.ui.redesign.setup.LabelledField
import com.github.damontecres.wholphin.ui.tryRequestFocus
import kotlinx.coroutines.delay
import org.jellyfin.sdk.model.api.MediaType

/**
 * Where a title is added: a field which narrows the playlists, then each one with its kind & count,
 * and creating one. What is asked & when is as in PlaylistDialog
 */
@Composable
fun PlaylistPanel(
    title: String,
    state: PlaylistLoadingState,
    onDismiss: () -> Unit,
    onClick: (PlaylistInfo) -> Unit,
    onSearch: (String) -> Unit,
    createEnabled: Boolean,
    onCreatePlaylist: (String) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var searched by remember { mutableStateOf(false) }
    var writing by remember { mutableStateOf(false) }
    var creating by remember { mutableStateOf(false) }
    LaunchedEffect(query) {
        val previous = (state as? PlaylistLoadingState.Success)?.query ?: ""
        if (previous != query) {
            delay(SEARCH_MS)
            if (searched) searched = false else onSearch(query)
        }
    }
    val keyboard = LocalSoftwareKeyboardController.current
    val search = stringResource(R.string.search)
    // Left moves the caret in the field, from the list it closes
    SidePanel(title = title, onBack = onDismiss, leftIsBack = false, wholeTexts = false) {
        FormField(
            value = query,
            onValueChange = { query = it },
            keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, imeAction = ImeAction.Search),
            keyboardActions =
                KeyboardActions(
                    onSearch = {
                        if (query.isNotBlank()) {
                            searched = true
                            onSearch(query)
                        }
                        keyboard?.hide()
                    },
                ),
            icon = painterResource(R.drawable.personal_ic_search),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(4.dp)
                    .onFocusChanged { writing = it.isFocused }
                    .semantics { contentDescription = search }
                    .testTag("playlist_search"),
        )
        val focusManager = LocalFocusManager.current
        val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
        Box(Modifier.leftGoesUp(focusManager, rtl, onDismiss)) {
            when (state) {
                PlaylistLoadingState.Pending, PlaylistLoadingState.Loading -> {
                    Waiting(takeFocus = !writing) { PlayerSpinner() }
                }

                is PlaylistLoadingState.Error -> {
                    Waiting(takeFocus = !writing) { Note(state.localizedMessage) }
                }

                is PlaylistLoadingState.Success -> {
                    val rows = playlistRows(state.items, onClick) + listOfNotNull(createRow { creating = true }.takeIf { createEnabled })
                    if (rows.isEmpty()) {
                        Waiting(takeFocus = !writing) { Note(stringResource(R.string.no_results)) }
                    } else {
                        PanelList(rows, initialIndex = 0, takeFocus = !writing)
                    }
                }
            }
        }
    }
    if (creating) {
        PanelNewPlaylist(
            onDismiss = { creating = false },
            onCreate = {
                creating = false
                onCreatePlaylist(it)
            },
        )
    }
}

private const val SEARCH_MS = 750L

@Composable
private fun playlistRows(
    playlists: List<PlaylistInfo>,
    onClick: (PlaylistInfo) -> Unit,
): List<PanelRow> =
    playlists.mapIndexed { index, playlist ->
        PanelRow(
            title = playlist.name,
            secondary =
                stringResource(
                    when (playlist.mediaType) {
                        MediaType.VIDEO -> R.string.video
                        MediaType.AUDIO -> R.string.audio
                        MediaType.PHOTO -> R.string.photos
                        MediaType.UNKNOWN, MediaType.BOOK -> R.string.unknown
                    },
                ),
            value = pluralStringResource(R.plurals.items, playlist.count, playlist.count),
            // None is in use: no room for a check, so all the lines start together
            image = {},
            testTag = "playlist_$index",
        ) { onClick(playlist) }
    }

@Composable
private fun createRow(onClick: () -> Unit) =
    PanelRow(
        title = stringResource(R.string.create_playlist),
        submenu = true,
        testTag = "playlist_create",
        onClick = onClick,
    )

/** In place of the list: it holds the focus, so Back & left work */
@Composable
private fun Waiting(
    takeFocus: Boolean,
    content: @Composable () -> Unit,
) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { if (takeFocus) focus.tryRequestFocus() }
    Box(
        contentAlignment = Alignment.Center,
        modifier =
            Modifier
                .fillMaxWidth()
                .focusRequester(focus)
                .focusable()
                .padding(20.dp),
    ) { content() }
}

@Composable
private fun Note(text: String) {
    Text(text = text, color = PlayerTheme.ContentMuted, fontSize = AppText.Body, lineHeight = AppText.BodyLine)
}

/** Audio or video, for a playlist which has both */
@Composable
fun MediaTypePanel(
    onConfirm: (MediaType) -> Unit,
    onCancel: () -> Unit,
) {
    val first = remember { FocusRequester() }
    CenterPanel(onDismiss = onCancel, title = stringResource(R.string.play_as_type), width = 340.dp) {
        LaunchedEffect(Unit) { first.tryRequestFocus() }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PanelButton(
                text = stringResource(R.string.audio),
                onClick = { onConfirm(MediaType.AUDIO) },
                modifier = Modifier.focusRequester(first).testTag("play_audio"),
            )
            PanelButton(
                text = stringResource(R.string.video),
                onClick = { onConfirm(MediaType.VIDEO) },
                modifier = Modifier.testTag("play_video"),
            )
        }
    }
}

@Composable
fun PanelNewPlaylist(
    onDismiss: () -> Unit,
    onCreate: (String) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf("") }
    CenterPanel(onDismiss = onDismiss, title = stringResource(R.string.create_playlist), atTop = true) {
        val focus = remember { FocusRequester() }
        LaunchedEffect(Unit) { focus.tryRequestFocus() }
        LabelledField(
            label = stringResource(R.string.name),
            value = name,
            onValueChange = { name = it },
            type = KeyboardType.Text,
            imeAction = ImeAction.Done,
            // As the current window: Done creates, whatever was written
            actions = KeyboardActions(onDone = { onCreate(name) }),
            modifier = Modifier.focusRequester(focus).testTag("playlist_name"),
        )
        PanelButton(
            text = stringResource(R.string.submit),
            onClick = { onCreate(name) },
            enabled = name.isNotBlank(),
            modifier = Modifier.testTag("playlist_submit"),
        )
    }
}
