package com.github.damontecres.wholphin.ui.redesign.dialogs

/*
 * Wholphin-Personal redesign: the playlists to add to, & the name of a new one
 */

import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.data.model.PlaylistInfo
import com.github.damontecres.wholphin.ui.components.DialogItem
import com.github.damontecres.wholphin.ui.components.DialogItemDivider
import com.github.damontecres.wholphin.ui.redesign.settings.PanelButton
import com.github.damontecres.wholphin.ui.redesign.setup.LabelledField
import com.github.damontecres.wholphin.ui.tryRequestFocus
import org.jellyfin.sdk.model.api.MediaType

/** Each playlist with its kind & count, then creating one */
@Composable
fun PanelPlaylists(
    playlists: List<PlaylistInfo>,
    onClick: (PlaylistInfo) -> Unit,
    createEnabled: Boolean,
    onCreate: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val create = stringResource(R.string.create_playlist)
    val rows =
        playlists.map { playlist ->
            DialogItem(
                headlineContent = { Text(playlist.name) },
                supportingContent = {
                    Text(
                        stringResource(
                            when (playlist.mediaType) {
                                MediaType.VIDEO -> R.string.video
                                MediaType.AUDIO -> R.string.audio
                                MediaType.PHOTO -> R.string.photos
                                MediaType.UNKNOWN, MediaType.BOOK -> R.string.unknown
                            },
                        ),
                    )
                },
                trailingContent = {
                    Text(pluralStringResource(R.plurals.items, playlist.count, playlist.count))
                },
                onClick = { onClick(playlist) },
            )
        }
    val last =
        if (createEnabled) {
            listOf(
                DialogItemDivider,
                DialogItem(
                    headlineContent = { Text(create) },
                    leadingContent = { Icon(Icons.Default.Add, contentDescription = null) },
                    onClick = onCreate,
                ),
            )
        } else {
            emptyList()
        }
    PanelEntries(items = rows + last, onClick = { it.onClick() }, modifier = modifier)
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
