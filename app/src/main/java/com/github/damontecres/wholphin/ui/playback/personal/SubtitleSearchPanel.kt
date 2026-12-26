package com.github.damontecres.wholphin.ui.playback.personal

import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.ui.abbreviateNumber
import com.github.damontecres.wholphin.ui.playback.SubtitleSearchStatus
import com.github.damontecres.wholphin.ui.redesign.AppText
import com.github.damontecres.wholphin.ui.redesign.MainKeySurface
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
    val keyboard = LocalSoftwareKeyboardController.current
    // Kept while the results replace the field, to leave the keyboard closed when they arrive
    var searched by remember { mutableStateOf(false) }
    val search = { lang: String ->
        searched = true
        // Some keyboards (e.g. Fire OS) do not dismiss themselves after the search action
        keyboard?.hide()
        onSearch(lang)
    }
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
                Results(state.options, language, searched, search, onClickDownload)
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
        fontSize = AppText.Body,
        modifier =
            Modifier
                .fillMaxWidth()
                .focusRequester(focusRequester)
                .focusable()
                .padding(12.dp),
    )
}

/** Looks like a row of the panel, typing & the keyboard work as in any text field */
@Composable
private fun LanguageField(
    value: String,
    onValueChange: (String) -> Unit,
    onSearch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val color = if (focused) PlayerTheme.FocusContent else PlayerTheme.Content
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = TextStyle(color = color, fontSize = AppText.Body),
        cursorBrush = SolidColor(color),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { onSearch() }),
        interactionSource = interactionSource,
        decorationBox = { text ->
            Box(
                contentAlignment = Alignment.CenterStart,
                modifier =
                    Modifier
                        .background(
                            if (focused) PlayerTheme.FocusContainer else MainKeySurface,
                            PlayerTheme.RowShape,
                        ).heightIn(min = 40.dp)
                        .padding(horizontal = 12.dp),
            ) {
                text()
            }
        },
        modifier = modifier.width(200.dp).testTag("subtitle_language"),
    )
}

@Composable
private fun Results(
    options: List<RemoteSubtitleInfo>,
    language: String,
    searched: Boolean,
    onSearch: (String) -> Unit,
    onClickDownload: (RemoteSubtitleInfo) -> Unit,
) {
    var lang by rememberSaveable { mutableStateOf(language) }
    val textFocus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(options) {
        // With results the first one takes the focus, see PanelList
        if (options.isEmpty()) {
            textFocus.tryRequestFocus()
            // A focused field opens the keyboard by itself
            if (searched) keyboard?.hide()
        }
    }
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Text(
            text = stringResource(R.string.language),
            color = PlayerTheme.ContentMuted,
            fontSize = AppText.Body,
        )
        LanguageField(
            value = lang,
            onValueChange = { lang = it },
            onSearch = { onSearch(lang) },
            modifier = Modifier.focusRequester(textFocus),
        )
    }
    if (options.isEmpty()) {
        Text(
            text = stringResource(R.string.no_subtitles_found),
            color = PlayerTheme.Content,
            fontSize = AppText.Body,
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
