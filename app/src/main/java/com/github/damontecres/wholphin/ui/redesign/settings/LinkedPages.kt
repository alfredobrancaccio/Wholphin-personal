package com.github.damontecres.wholphin.ui.redesign.settings

/*
 * Wholphin-Personal redesign of the pages linked from the settings: subtitle style, cards & the
 * preferences of the profile. Keep them in step with ui/preferences/subtitle, card & user
 */

import android.content.pm.ActivityInfo
import android.os.Build
import android.widget.Toast
import androidx.annotation.Dimension
import androidx.annotation.OptIn
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.media3.common.text.Cue
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.SubtitleView
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.preferences.AppChoicePreference
import com.github.damontecres.wholphin.preferences.AppPreference
import com.github.damontecres.wholphin.preferences.AppPreferences
import com.github.damontecres.wholphin.preferences.CardPreferences
import com.github.damontecres.wholphin.preferences.SubtitlePreferences
import com.github.damontecres.wholphin.preferences.UserProfileSettings
import com.github.damontecres.wholphin.preferences.resetSubtitles
import com.github.damontecres.wholphin.preferences.updateInterfacePreferences
import com.github.damontecres.wholphin.ui.findActivity
import com.github.damontecres.wholphin.ui.preferences.PreferenceValidation
import com.github.damontecres.wholphin.ui.preferences.PreferencesViewModel
import com.github.damontecres.wholphin.ui.preferences.card.CardExamples
import com.github.damontecres.wholphin.ui.preferences.card.CardPreferencesViewModel
import com.github.damontecres.wholphin.ui.preferences.subtitle.SubtitleSettings
import com.github.damontecres.wholphin.ui.preferences.subtitle.SubtitleSettings.calculateEdgeSize
import com.github.damontecres.wholphin.ui.preferences.subtitle.SubtitleSettings.toSubtitleStyle
import com.github.damontecres.wholphin.ui.preferences.user.PreferredLanguageType
import com.github.damontecres.wholphin.ui.preferences.user.UserPreferencesViewModel
import com.github.damontecres.wholphin.ui.preferences.user.stringRes
import com.github.damontecres.wholphin.util.ExceptionHandler
import com.github.damontecres.wholphin.util.Media3SubtitleOverride
import kotlinx.coroutines.launch

@OptIn(UnstableApi::class)
@Composable
fun SubtitleSettingsPage(
    initialPreferences: AppPreferences,
    isPageForHdrSettings: Boolean,
    modifier: Modifier = Modifier,
    viewModel: PreferencesViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val preferences = remember { mutableStateOf(initialPreferences) }
    LaunchedEffect(Unit) {
        viewModel.preferenceDataStore.data.collect { preferences.value = it }
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        DisposableEffect(context) {
            if (isPageForHdrSettings) {
                context.findActivity()?.window?.colorMode = ActivityInfo.COLOR_MODE_HDR
            }
            onDispose {
                context.findActivity()?.window?.colorMode = ActivityInfo.COLOR_MODE_DEFAULT
            }
        }
    }
    val style = {
        preferences.value.interfacePreferences.let {
            if (isPageForHdrSettings) it.hdrSubtitlesPreferences else it.subtitlesPreferences
        }
    }
    val save: suspend (SubtitlePreferences) -> Unit = { new ->
        viewModel.preferenceDataStore.updateData {
            it.updateInterfacePreferences {
                if (isPageForHdrSettings) {
                    hdrSubtitlesPreferences = new
                } else {
                    subtitlesPreferences = new
                }
            }
        }
    }
    val display = LocalView.current.display
    val groups =
        remember(isPageForHdrSettings, display) {
            if (!isPageForHdrSettings && SubtitleSettings.shouldShowHdr(display)) {
                SubtitleSettings.preferences + SubtitleSettings.hdrPreferenceGroup
            } else {
                SubtitleSettings.preferences
            }
        }
    var focused by remember { mutableStateOf<AppPreference<SubtitlePreferences, out Any?>?>(null) }
    SettingsLayout(
        title =
            stringResource(
                if (isPageForHdrSettings) R.string.hdr_subtitle_style else R.string.subtitle_style,
            ),
        groups = groups,
        value = style,
        modifier = modifier,
        preview = { previewModifier ->
            SubtitlePreview(
                prefs = style(),
                showMargin = focused == SubtitleSettings.Margin,
                showImageOpacity = focused == SubtitleSettings.ImageOpacity,
                modifier = previewModifier,
            )
        },
        onFocusPreference = { focused = it },
    ) { preference, rowModifier ->
        if (preference == SubtitleSettings.Reset) {
            SettingRow(
                title = stringResource(preference.title),
                onClick = {
                    scope.launch(ExceptionHandler()) {
                        save(SubtitlePreferences.newBuilder().apply { resetSubtitles() }.build())
                    }
                },
                modifier = rowModifier,
                trailing = { RowArrow() },
            )
        } else {
            SettingItem(
                preference = preference,
                settings = style,
                onChange = { pref, newValue ->
                    val current = style()
                    when (val validation = pref.validate(current, newValue)) {
                        is PreferenceValidation.Invalid -> {
                            Toast.makeText(context, validation.message, Toast.LENGTH_SHORT).show()
                        }

                        PreferenceValidation.Valid -> {
                            scope.launch(ExceptionHandler()) { save(pref.setter(current, newValue)) }
                        }
                    }
                },
                onNavigate = viewModel.navigationManager::navigateTo,
                modifier = rowModifier,
            )
        }
    }
}

/** The samples of today's page: the text, or what the focused line changes */
@OptIn(UnstableApi::class)
@Composable
private fun SubtitlePreview(
    prefs: SubtitlePreferences,
    showMargin: Boolean,
    showImageOpacity: Boolean,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    Box(contentAlignment = Alignment.BottomCenter, modifier = modifier) {
        Image(
            painter = painterResource(R.mipmap.eclipse),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = Modifier.fillMaxSize(),
        )
        when {
            showMargin -> {
                AndroidView(
                    factory = { SubtitleView(it) },
                    update = {
                        it.setStyle(prefs.toSubtitleStyle())
                        it.setFixedTextSize(Dimension.SP, prefs.fontSize.toFloat())
                        it.setCues(listOf(Cue.Builder().setText("Subtitles margin below here").build()))
                        it.setBottomPaddingFraction(prefs.margin.toFloat() / 100f)
                    },
                    modifier = Modifier.fillMaxSize(),
                )
            }

            showImageOpacity -> {
                AndroidView(
                    factory = { SubtitleView(it) },
                    update = {
                        it.setStyle(
                            SubtitlePreferences
                                .newBuilder()
                                .apply { resetSubtitles() }
                                .build()
                                .toSubtitleStyle(),
                        )
                        it.setCues(
                            listOf(
                                Cue.Builder().setText("ExoPlayer only:\nImage based subtitles can be dimmed.").build(),
                            ),
                        )
                    },
                    modifier = Modifier.fillMaxSize().alpha(prefs.imageSubtitleOpacity / 100f),
                )
            }

            else -> {
                Column(
                    verticalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.padding(16.dp).fillMaxSize(),
                ) {
                    listOf(
                        "Subtitles will look like this" to 48.dp,
                        "This is another example" to 24.dp,
                        "Longer multi line subtitles will\nlook like this" to 0.dp,
                    ).forEach { (text, padding) ->
                        AndroidView(
                            factory = { SubtitleView(it) },
                            update = {
                                it.setStyle(prefs.toSubtitleStyle())
                                it.setFixedTextSize(Dimension.SP, prefs.fontSize.toFloat())
                                it.setCues(listOf(Cue.Builder().setText(text).build()))
                                Media3SubtitleOverride(prefs.calculateEdgeSize(density)).apply(it)
                            },
                            modifier = Modifier.weight(1f).fillMaxWidth().padding(bottom = padding),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CardSettingsPage(
    initialPreferences: AppPreferences,
    modifier: Modifier = Modifier,
    viewModel: CardPreferencesViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val state by viewModel.state.collectAsState()
    val preferences = remember { mutableStateOf(initialPreferences) }
    LaunchedEffect(Unit) {
        viewModel.preferenceDataStore.data.collect { preferences.value = it }
    }
    val cards = { preferences.value.interfacePreferences.cardInterfacePreferences }
    SettingsLayout(
        title = stringResource(R.string.card_customization),
        groups = CardPreferences.Preferences,
        value = cards,
        modifier = modifier,
        preview = { CardExamples(state = state, modifier = it) },
    ) { preference, rowModifier ->
        SettingItem(
            preference = preference,
            settings = cards,
            onChange = { pref, newValue ->
                val current = cards()
                when (val validation = pref.validate(current, newValue)) {
                    is PreferenceValidation.Invalid -> {
                        Toast.makeText(context, validation.message, Toast.LENGTH_SHORT).show()
                    }

                    PreferenceValidation.Valid -> {
                        scope.launch(ExceptionHandler()) {
                            viewModel.preferenceDataStore.updateData {
                                it.updateInterfacePreferences {
                                    cardInterfacePreferences = pref.setter(current, newValue)
                                }
                            }
                        }
                    }
                }
            },
            onNavigate = {},
            modifier = rowModifier,
        )
    }
}

@Composable
fun ProfileSettingsPage(
    modifier: Modifier = Modifier,
    viewModel: UserPreferencesViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val userDto by viewModel.currentUserDto.collectAsState()
    val preferences = viewModel.userAppPreferences.collectAsState()
    val audio by viewModel.audioLanguage.collectAsState()
    val subtitle by viewModel.subtitleLanguage.collectAsState()
    // Which language is being chosen: true for audio
    var choosing by remember { mutableStateOf<Boolean?>(null) }

    SettingsLayout(
        title = stringResource(R.string.personal_preferred_languages),
        groups = UserProfileSettings.Preferences,
        value = { preferences.value },
        modifier = modifier,
    ) { preference, rowModifier ->
        when (preference) {
            UserProfileSettings.PreferredAudioLang, UserProfileSettings.PreferredSubtitleLang -> {
                val isAudio = preference == UserProfileSettings.PreferredAudioLang
                SettingRow(
                    title = stringResource(preference.title),
                    onClick = { choosing = isAudio },
                    opensPanel = true,
                    modifier = rowModifier,
                    trailing = {
                        RowValue((if (isAudio) audio else subtitle).selected.displayString.getString())
                    },
                )
            }

            UserProfileSettings.SubtitleModePref -> {
                @Suppress("UNCHECKED_CAST")
                val choice = preference as AppChoicePreference<Any, Any>
                val mode = preferences.value.subtitleMode
                val values = stringArrayResource(choice.displayValues).toList()
                val userMode = userDto?.configuration?.subtitleMode?.let { stringResource(it.stringRes) }
                ChoiceRow(
                    title = stringResource(preference.title),
                    value =
                        if (mode.ordinal == 0 && userMode != null) {
                            "${values[0]} - $userMode"
                        } else {
                            values[mode.ordinal]
                        },
                    options = values,
                    selected = mode.ordinal,
                    subtitles = listOf(userMode),
                    onSelect = { index ->
                        viewModel.updatePreferences {
                            it.copy(subtitleMode = UserProfileSettings.SubtitleModePref.indexToValue(index))
                        }
                    },
                    modifier = rowModifier,
                )
            }

            else -> {
                SettingItem(
                    preference = preference,
                    settings = { preferences.value },
                    onChange = { pref, newValue ->
                        val validation = pref.validate(preferences.value, newValue)
                        if (validation is PreferenceValidation.Invalid) {
                            Toast.makeText(context, validation.message, Toast.LENGTH_SHORT).show()
                        } else {
                            viewModel.updatePreferences { pref.setter(preferences.value, newValue) }
                        }
                    },
                    onNavigate = viewModel.navigationManager::navigateTo,
                    modifier = rowModifier,
                )
            }
        }
    }

    choosing?.let { isAudio ->
        val language = if (isAudio) audio else subtitle
        LanguagePanel(
            title =
                stringResource(
                    if (isAudio) R.string.preferred_audio_language else R.string.preferred_subtitle_language,
                ),
            selected = language.selected,
            options = language.options,
            onSelect = { option ->
                val value =
                    when (option) {
                        PreferredLanguageType.AnyLanguage -> UserProfileSettings.PREFER_ANY_LANGUAGE
                        is PreferredLanguageType.Language -> option.iso
                        is PreferredLanguageType.ServerProfile -> UserProfileSettings.USE_USER_PROFILE
                        PreferredLanguageType.Divider -> return@LanguagePanel
                    }
                viewModel.updatePreferences {
                    if (isAudio) {
                        it.copy(preferredAudioLanguage = value)
                    } else {
                        it.copy(preferredSubtitleLanguage = value)
                    }
                }
            },
            onDismiss = { choosing = null },
        )
    }
}
