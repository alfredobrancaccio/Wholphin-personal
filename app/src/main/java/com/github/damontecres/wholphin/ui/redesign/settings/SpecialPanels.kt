package com.github.damontecres.wholphin.ui.redesign.settings

/*
 * Wholphin-Personal redesign: the panels which are not a list of values: the entries of the menu,
 * the app's language, Quick Connect & the preferred languages of the profile
 */

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.ui.FontAwesome
import com.github.damontecres.wholphin.ui.main.settings.MoveDirection
import com.github.damontecres.wholphin.ui.playback.personal.PanelList
import com.github.damontecres.wholphin.ui.playback.personal.PanelRow
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import com.github.damontecres.wholphin.ui.preferences.LocaleChoiceViewModel
import com.github.damontecres.wholphin.ui.preferences.NavDrawerPin
import com.github.damontecres.wholphin.ui.preferences.NavDrawerPreferencesViewModel
import com.github.damontecres.wholphin.ui.preferences.user.PreferredLanguageType
import com.github.damontecres.wholphin.ui.redesign.AppText
import com.github.damontecres.wholphin.ui.redesign.FormField
import com.github.damontecres.wholphin.ui.tryRequestFocus
import com.github.damontecres.wholphin.util.LoadingState
import com.github.damontecres.wholphin.util.WholphinDispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.time.Duration.Companion.milliseconds

/** The entries of the menu: OK shows or hides one, the arrows at its end move it. Saved on closing */
@Composable
internal fun NavItemsRow(
    title: String,
    description: String?,
    modifier: Modifier = Modifier,
    viewModel: NavDrawerPreferencesViewModel = hiltViewModel(),
) {
    val items by viewModel.state.collectAsState()
    var open by remember { mutableStateOf(false) }
    SettingRow(
        title = title,
        description = description,
        onClick = { open = true },
        opensPanel = true,
        modifier = modifier,
        trailing = { RowArrow() },
    )
    if (open) {
        NavItemsPanel(
            title = stringResource(R.string.nav_drawer_pins),
            items = items,
            onUpdate = viewModel::update,
            onDismiss = {
                viewModel.save()
                open = false
            },
        )
    }
}

@Composable
internal fun NavItemsPanel(
    title: String,
    items: List<NavDrawerPin>,
    onUpdate: (List<NavDrawerPin>) -> Unit,
    onDismiss: () -> Unit,
) {
    val state = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val first = remember { FocusRequester() }
    LaunchedEffect(items.isNotEmpty()) { if (items.isNotEmpty()) first.tryRequestFocus() }

    fun move(
        index: Int,
        direction: MoveDirection,
    ) {
        val other = if (direction == MoveDirection.UP) index - 1 else index + 1
        if (other !in items.indices) return
        onUpdate(
            items.toMutableList().apply {
                set(index, items[other])
                set(other, items[index])
            },
        )
        scope.launch {
            if (state.layoutInfo.visibleItemsInfo.none { it.index == other }) state.animateScrollToItem(other)
        }
    }
    SidePanel(
        title = title,
        onBack = onDismiss,
        width = WidePanelWidth,
        // Left goes from the arrows back to their line
        leftIsBack = false,
    ) {
        LazyColumn(
            state = state,
            verticalArrangement = Arrangement.spacedBy(2.dp),
            contentPadding = PaddingValues(2.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            itemsIndexed(items, key = { _, item -> item.id }) { index, item ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.animateItem(),
                ) {
                    SettingRow(
                        title = item.title,
                        onClick = {
                            onUpdate(
                                items.toMutableList().apply { set(index, item.copy(pinned = !item.pinned)) },
                            )
                        },
                        modifier =
                            Modifier
                                .weight(1f)
                                .then(if (index == 0) Modifier.focusRequester(first) else Modifier)
                                .testTag("pin_$index"),
                        trailing = { RowSwitch(item.pinned) },
                    )
                    MoveKey(R.string.fa_caret_up, index > 0, "up_$index") { move(index, MoveDirection.UP) }
                    MoveKey(R.string.fa_caret_down, index < items.lastIndex, "down_$index") {
                        move(index, MoveDirection.DOWN)
                    }
                }
            }
        }
    }
}

@Composable
private fun MoveKey(
    icon: Int,
    enabled: Boolean,
    tag: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = ClickableSurfaceDefaults.shape(PlayerTheme.RowShape),
        colors =
            ClickableSurfaceDefaults.colors(
                containerColor = Color.Transparent,
                contentColor = PlayerTheme.Content,
                focusedContainerColor = PlayerTheme.FocusContainer,
                focusedContentColor = PlayerTheme.FocusContent,
                disabledContainerColor = Color.Transparent,
                disabledContentColor = PlayerTheme.Content.copy(alpha = .25f),
            ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
        modifier = Modifier.testTag(tag),
    ) {
        Text(
            text = stringResource(icon),
            fontFamily = FontAwesome,
            fontSize = AppText.Body,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        )
    }
}

@Composable
internal fun LocalePanel(
    onDismiss: () -> Unit,
    viewModel: LocaleChoiceViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val title = stringResource(R.string.user_interface_language)
    val tags = remember(state.availableLocales) { state.availableLocales.map { it.toLanguageTag() } }
    if (state.loading == LoadingState.Success) {
        ChoicePanel(
            title = title,
            options = remember(tags) { state.availableLocales.map { it.getDisplayName(it) } },
            subtitles = remember(tags) { state.availableLocales.map { it.getDisplayName(Locale.ENGLISH) } },
            selected = tags.indexOf(state.userLocale.toLanguageTag()),
            onSelect = { viewModel.changeLocale(state.availableLocales[it]) },
            onDismiss = onDismiss,
        )
    }
}

@Composable
internal fun QuickConnectPanel(
    onSubmit: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var code by remember { mutableStateOf("") }
    var showError by remember { mutableStateOf(false) }
    val valid: (String) -> Boolean = { value ->
        value.trim().let { it.length == 6 && it.all(Char::isDigit) }
    }
    val submit = {
        if (valid(code)) {
            showError = false
            onSubmit(code.trim())
        } else {
            showError = true
        }
    }
    val field = remember { FocusRequester() }
    LaunchedEffect(Unit) { field.tryRequestFocus() }
    SidePanel(
        title = stringResource(R.string.quick_connect_code),
        onBack = onDismiss,
        leftIsBack = false,
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(4.dp),
        ) {
            FormField(
                value = code,
                onValueChange = {
                    code = it
                    showError = false
                },
                keyboardOptions =
                    KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { submit() }),
                valid = !showError || valid(code),
                modifier = Modifier.fillMaxWidth().focusRequester(field),
            )
            if (showError) {
                Text(
                    text = stringResource(R.string.quick_connect_code_error),
                    fontSize = AppText.Note,
                    lineHeight = AppText.NoteLine,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            PanelButton(stringResource(R.string.submit), submit)
        }
    }
}

/** As FilterableLanguagePreference: a field which narrows the languages, half a second after typing */
@Composable
internal fun LanguagePanel(
    title: String,
    selected: PreferredLanguageType,
    options: List<PreferredLanguageType>,
    onSelect: (PreferredLanguageType) -> Unit,
    onDismiss: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var filtered by remember { mutableStateOf(options) }
    LaunchedEffect(query, options) {
        delay(500.milliseconds)
        filtered =
            if (query.isBlank()) {
                options
            } else {
                withContext(WholphinDispatchers.Default) {
                    val q = query.lowercase()
                    options
                        .filterIsInstance<PreferredLanguageType.Language>()
                        .filter { it.name.lowercase().contains(q) || it.iso.contains(q) }
                        .sortedByDescending { it.name.lowercase().startsWith(q) }
                }
            }
    }
    val rows =
        filtered.filterNot { it == PreferredLanguageType.Divider }.map { option ->
            PanelRow(
                title =
                    when (option) {
                        is PreferredLanguageType.ServerProfile -> stringResource(R.string.use_user_profile)
                        else -> option.displayString.getString()
                    },
                secondary = (option as? PreferredLanguageType.ServerProfile)?.name,
                selected = option == selected,
                onClick = {
                    onSelect(option)
                    onDismiss()
                },
            )
        }
    val keyboard = LocalSoftwareKeyboardController.current
    val search = stringResource(R.string.search)
    SidePanel(title = title, onBack = onDismiss, leftIsBack = false) {
        FormField(
            value = query,
            onValueChange = { query = it },
            keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
            icon = painterResource(R.drawable.personal_ic_search),
            modifier = Modifier.fillMaxWidth().padding(4.dp).semantics { contentDescription = search },
        )
        PanelList(rows, initialIndex = 0)
    }
}
