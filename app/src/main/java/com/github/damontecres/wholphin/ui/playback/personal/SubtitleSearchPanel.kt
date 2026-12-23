package com.github.damontecres.wholphin.ui.playback.personal

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.ui.abbreviateNumber
import com.github.damontecres.wholphin.ui.components.EditTextBox
import com.github.damontecres.wholphin.ui.playback.SubtitleSearchStatus
import com.github.damontecres.wholphin.ui.tryRequestFocus
import com.github.damontecres.wholphin.ui.util.StreamFormatting
import org.jellyfin.sdk.model.api.RemoteSubtitleInfo

/**
 * Search & download of remote subtitles: same states & actions as before, in the style of the player panels
 */
@Composable
fun SubtitleSearchPanel(
    state: SubtitleSearchStatus,
    language: String,
    onSearch: (String) -> Unit,
    onClickDownload: (RemoteSubtitleInfo) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    PlayerPanel(stringResource(R.string.search_and_download_subtitles), 480.dp, onBack, modifier) {
        when (state) {
            SubtitleSearchStatus.Inactive -> {}

            SubtitleSearchStatus.Searching -> {
                Message(stringResource(R.string.searching))
            }

            SubtitleSearchStatus.Downloading -> {
                Message(stringResource(R.string.downloading))
            }

            is SubtitleSearchStatus.Error -> {
                Message(
                    listOfNotNull(stringResource(R.string.error), state.message, state.ex?.localizedMessage)
                        .joinToString("\n"),
                )
            }

            is SubtitleSearchStatus.Success -> {
                Results(state.options, language, onSearch, onClickDownload)
            }
        }
    }
}

/** A status which holds the focus, so that Back keeps working */
@Composable
private fun Message(text: String) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.tryRequestFocus() }
    Text(
        text = text,
        color = PlayerTheme.Content,
        fontSize = PlayerTheme.BodySize,
        modifier =
            Modifier
                .fillMaxWidth()
                .focusRequester(focusRequester)
                .focusable()
                .padding(12.dp),
    )
}

@Composable
private fun Results(
    options: List<RemoteSubtitleInfo>,
    language: String,
    onSearch: (String) -> Unit,
    onClickDownload: (RemoteSubtitleInfo) -> Unit,
) {
    var lang by rememberSaveable { mutableStateOf(language) }
    val textFocus = remember { FocusRequester() }
    LaunchedEffect(options) { if (options.isEmpty()) textFocus.tryRequestFocus() }
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Text(
            text = stringResource(R.string.language),
            color = PlayerTheme.ContentMuted,
            fontSize = PlayerTheme.BodySize,
        )
        EditTextBox(
            value = lang,
            onValueChange = { lang = it },
            keyboardActions = KeyboardActions(onSearch = { onSearch(lang) }),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            modifier = Modifier.focusRequester(textFocus),
        )
    }
    if (options.isEmpty()) {
        Text(
            text = stringResource(R.string.no_subtitles_found),
            color = PlayerTheme.Content,
            fontSize = PlayerTheme.BodySize,
            modifier = Modifier.padding(12.dp),
        )
    } else {
        val resources = LocalResources.current
        PanelList(
            options.mapIndexed { index, option ->
                val details =
                    listOfNotNull(
                        resources.getString(R.string.hash_matches).takeIf { option.isHashMatch == true },
                        option.providerName,
                        StreamFormatting.formatSubtitleCodec(option.format),
                        resources.getString(R.string.forced_track).takeIf { option.forced == true },
                        resources.getString(R.string.subtitles_hearing_impaired).takeIf { option.hearingImpaired == true },
                        resources.getQuantityString(
                            R.plurals.downloads,
                            option.downloadCount ?: 0,
                            abbreviateNumber(option.downloadCount ?: 0),
                        ),
                    ).joinToString(" · ")
                PanelRow(
                    title = option.name ?: "",
                    secondary = details,
                    value = option.communityRating?.let { "★ $it" },
                    testTag = "remote_subtitle_$index",
                ) { onClickDownload(option) }
            },
        )
    }
}
