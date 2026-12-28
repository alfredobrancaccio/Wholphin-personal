package com.github.damontecres.wholphin.ui.redesign.settings

import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.ui.components.LicenseInfo
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import com.github.damontecres.wholphin.ui.redesign.AppText
import com.github.damontecres.wholphin.ui.redesign.dialogs.PanelScrollableDialog
import com.github.damontecres.wholphin.ui.redesign.isNewLook
import com.github.damontecres.wholphin.ui.tryRequestFocus
import com.mikepenz.aboutlibraries.entity.Library
import com.mikepenz.aboutlibraries.ui.compose.android.produceLibraries
import kotlinx.coroutines.launch

/*
 * Wholphin-Personal redesign: the licenses of what the app is made with & the page of an update. What
 * they show & do is the same as LicenseInfo.kt & InstallUpdatePage.kt
 */

@Composable
fun LicenseRoute(modifier: Modifier = Modifier) {
    if (!isNewLook()) {
        LicenseInfo(modifier)
        return
    }
    val libraries by produceLibraries()
    LicenseContent(libraries?.libraries.orEmpty(), modifier)
}

@Composable
internal fun LicenseContent(
    libraries: List<Library>,
    modifier: Modifier = Modifier,
) {
    var open by remember { mutableStateOf<Library?>(null) }
    val first = remember { FocusRequester() }
    LaunchedEffect(libraries.isNotEmpty()) { if (libraries.isNotEmpty()) first.tryRequestFocus() }
    Column(modifier.fillMaxSize().padding(top = PlayerTheme.TopPadding)) {
        PageName(stringResource(R.string.license_info), Modifier.padding(horizontal = PlayerTheme.ScreenPadding))
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(2.dp),
            // The text of the lines is on the page's margin
            contentPadding = PaddingValues(horizontal = PlayerTheme.ScreenPadding - 12.dp, vertical = 16.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            itemsIndexed(libraries) { index, library ->
                SettingRow(
                    title = library.name,
                    description =
                        listOf(
                            library.artifactVersion.orEmpty(),
                            library.licenses.joinToString { it.name },
                        ).filter { it.isNotBlank() }.joinToString("  ·  "),
                    onClick = { open = library },
                    opensPanel = true,
                    modifier =
                        (if (index == 0) Modifier.focusRequester(first) else Modifier).testTag("license_$index"),
                    trailing = { RowArrow() },
                )
            }
        }
    }
    open?.let { library ->
        PanelScrollableDialog(
            onDismiss = { open = null },
            width = 680.dp,
            maxHeight = 440.dp,
            itemSpacing = 12.dp,
        ) {
            item { PageName(library.name) }
            library.description?.takeIf { it.isNotBlank() }?.let { item { Words(it) } }
            library.website?.takeIf { it.isNotBlank() }?.let { item { Words(it) } }
            library.licenses.forEach { license ->
                item { Words(license.name, FontWeight.SemiBold) }
                // In pieces: a whole license is too tall for one
                val text = license.licenseContent?.takeIf { it.isNotBlank() } ?: license.url.orEmpty()
                text.split("\n\n").filter { it.isNotBlank() }.forEach { piece -> item { Words(piece.trim()) } }
            }
        }
    }
}

@Composable
private fun PageName(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        color = PlayerTheme.Content,
        fontSize = AppText.Heading,
        lineHeight = AppText.Heading * 1.3f,
        fontWeight = FontWeight.SemiBold,
        modifier = modifier,
    )
}

@Composable
private fun Words(
    text: String,
    weight: FontWeight = FontWeight.Normal,
) {
    Text(text = text, fontSize = AppText.Body, lineHeight = AppText.BodyLine, fontWeight = weight)
}

/** As far as one press scrolls, as in the app's page */
private const val SCROLL = 100f

@Composable
fun UpdateContent(
    currentVersion: String,
    newVersion: String,
    onInstall: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    notes: @Composable () -> Unit,
) {
    val state = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val install = remember { FocusRequester() }
    LaunchedEffect(Unit) { install.tryRequestFocus() }
    Row(
        horizontalArrangement = Arrangement.spacedBy(48.dp),
        modifier = modifier.fillMaxSize().padding(horizontal = PlayerTheme.ScreenPadding),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.width(280.dp).align(Alignment.CenterVertically),
        ) {
            Text(
                text = stringResource(R.string.update_available),
                color = PlayerTheme.Content,
                fontSize = AppText.TitleSmall,
                lineHeight = AppText.TitleSmall * 1.1f,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = "$currentVersion  →  $newVersion",
                color = PlayerTheme.ContentMuted,
                fontSize = AppText.Body,
                modifier = Modifier.padding(bottom = 16.dp),
            )
            PanelButton(stringResource(R.string.download_and_update), onInstall, Modifier.focusRequester(install).testTag("update_install"))
            PanelButton(stringResource(R.string.cancel), onCancel, Modifier.testTag("update_cancel"))
        }
        LazyColumn(
            state = state,
            contentPadding = PaddingValues(vertical = PlayerTheme.TopPadding),
            modifier =
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .onKeyEvent {
                        val amount =
                            when (it.key) {
                                Key.DirectionDown -> SCROLL
                                Key.DirectionUp -> -SCROLL
                                else -> return@onKeyEvent false
                            }
                        if (it.type == KeyEventType.KeyDown) scope.launch { state.scrollBy(amount) }
                        true
                    }.focusable()
                    .testTag("update_notes"),
        ) {
            item { CompositionLocalProvider(LocalContentColor provides PlayerTheme.Content, content = notes) }
        }
    }
}
