package com.github.damontecres.wholphin.ui.redesign.settings

/*
 * Wholphin-Personal redesign of ui/preferences/PreferencesContent.kt: the same lines, conditions &
 * effects through the same view models. Keep it in step with that file
 */

import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.tv.material3.LocalContentColor
import coil3.SingletonImageLoader
import coil3.imageLoader
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.preferences.AppChoicePreference
import com.github.damontecres.wholphin.preferences.AppPreference
import com.github.damontecres.wholphin.preferences.AppPreferences
import com.github.damontecres.wholphin.preferences.AppThemeColors
import com.github.damontecres.wholphin.preferences.ExoPlayerPreferences
import com.github.damontecres.wholphin.preferences.ExperimentalPreference
import com.github.damontecres.wholphin.preferences.HdrFormatPreferences
import com.github.damontecres.wholphin.preferences.MpvPreferences
import com.github.damontecres.wholphin.preferences.PlayerBackend
import com.github.damontecres.wholphin.preferences.ScreensaverPreference
import com.github.damontecres.wholphin.preferences.SkipSegmentPreferences
import com.github.damontecres.wholphin.preferences.advancedPreferences
import com.github.damontecres.wholphin.preferences.basicPreferences
import com.github.damontecres.wholphin.preferences.experimentalPreferences
import com.github.damontecres.wholphin.preferences.screensaverPreferences
import com.github.damontecres.wholphin.preferences.subtitlesOnRewindMax
import com.github.damontecres.wholphin.preferences.updatePlaybackOverrides
import com.github.damontecres.wholphin.preferences.updatePlaybackPreferences
import com.github.damontecres.wholphin.services.SeerrConnectionStatus
import com.github.damontecres.wholphin.services.UpdateChecker
import com.github.damontecres.wholphin.ui.LocalImageUrlService
import com.github.damontecres.wholphin.ui.components.ErrorMessage
import com.github.damontecres.wholphin.ui.components.LoadingPage
import com.github.damontecres.wholphin.ui.components.ScrollableDialog
import com.github.damontecres.wholphin.ui.indexOfFirstOrNull
import com.github.damontecres.wholphin.ui.nav.Destination
import com.github.damontecres.wholphin.ui.playback.personal.LocalWholeTexts
import com.github.damontecres.wholphin.ui.preferences.PreferenceGroup
import com.github.damontecres.wholphin.ui.preferences.PreferenceScreenOption
import com.github.damontecres.wholphin.ui.preferences.PreferenceValidation
import com.github.damontecres.wholphin.ui.preferences.PreferencesViewModel
import com.github.damontecres.wholphin.ui.preferences.ProfileProtection
import com.github.damontecres.wholphin.ui.preferences.subtitle.SubtitleSettings
import com.github.damontecres.wholphin.ui.preferences.subtitlesAfterAudioChoice
import com.github.damontecres.wholphin.ui.redesign.LibraryIconsPreference
import com.github.damontecres.wholphin.ui.redesign.PageColors
import com.github.damontecres.wholphin.ui.redesign.PageThemePreference
import com.github.damontecres.wholphin.ui.redesign.SecondaryColorPreference
import com.github.damontecres.wholphin.ui.redesign.dialogs.ConfirmPanel
import com.github.damontecres.wholphin.ui.redesign.pageThemes
import com.github.damontecres.wholphin.ui.redesign.setup.PinFlowPanel
import com.github.damontecres.wholphin.ui.redesign.setup.SeerrPanels
import com.github.damontecres.wholphin.ui.serverSupportedMessage
import com.github.damontecres.wholphin.ui.setup.ReleaseNotes
import com.github.damontecres.wholphin.ui.setup.UpdateViewModel
import com.github.damontecres.wholphin.ui.setup.rememberIdColor
import com.github.damontecres.wholphin.ui.setup.seerr.SeerrDialogMode
import com.github.damontecres.wholphin.ui.setup.seerr.SwitchSeerrViewModel
import com.github.damontecres.wholphin.ui.showToast
import com.github.damontecres.wholphin.ui.theme.getThemeColors
import com.github.damontecres.wholphin.util.DataLoadingState
import com.github.damontecres.wholphin.util.ExceptionHandler
import com.github.damontecres.wholphin.util.LoadingState
import com.github.damontecres.wholphin.util.profile.AvcLevel
import com.github.damontecres.wholphin.util.profile.HevcLevel
import com.github.damontecres.wholphin.util.profile.ProfileLevel
import kotlinx.coroutines.launch
import timber.log.Timber
import java.util.Locale
import kotlin.enums.EnumEntries

/**
 * The groups of each settings screen, the same lists the current pages use. Only the app's theme is
 * here two lines: the background, and the color it has always changed
 */
internal fun settingsGroups(option: PreferenceScreenOption): List<PreferenceGroup<AppPreferences>> =
    currentGroups(option).map { group ->
        if (AppPreference.ThemeColors !in group.preferences) return@map group
        PreferenceGroup(
            title = group.title,
            preferences =
                group.preferences.flatMap {
                    if (it == AppPreference.ThemeColors) listOf(PageThemePreference, SecondaryColorPreference) else listOf(it)
                },
            conditionalPreferences = group.conditionalPreferences,
        )
    }

private fun currentGroups(option: PreferenceScreenOption): List<PreferenceGroup<AppPreferences>> =
    when (option) {
        PreferenceScreenOption.BASIC -> basicPreferences
        PreferenceScreenOption.ADVANCED -> advancedPreferences
        PreferenceScreenOption.EXO_PLAYER -> ExoPlayerPreferences
        PreferenceScreenOption.MPV -> MpvPreferences
        PreferenceScreenOption.SCREENSAVER -> screensaverPreferences
        PreferenceScreenOption.SKIP_SEGMENTS -> SkipSegmentPreferences
        PreferenceScreenOption.EXPERIMENTAL -> experimentalPreferences
        PreferenceScreenOption.HDR_FORMATS -> HdrFormatPreferences
    }

internal fun settingsTitle(option: PreferenceScreenOption): Int =
    when (option) {
        PreferenceScreenOption.BASIC -> R.string.settings
        PreferenceScreenOption.ADVANCED -> R.string.advanced_settings
        PreferenceScreenOption.EXO_PLAYER -> R.string.exoplayer_options
        PreferenceScreenOption.MPV -> R.string.mpv_options
        PreferenceScreenOption.SCREENSAVER -> R.string.screensaver_settings
        PreferenceScreenOption.SKIP_SEGMENTS -> R.string.skip_behavior
        PreferenceScreenOption.EXPERIMENTAL -> R.string.experimental_settings
        PreferenceScreenOption.HDR_FORMATS -> R.string.hdr_formats
    }

@Composable
fun AppSettingsPage(
    initialPreferences: AppPreferences,
    preferenceScreenOption: PreferenceScreenOption,
    modifier: Modifier = Modifier,
    viewModel: PreferencesViewModel = hiltViewModel(),
    updateVM: UpdateViewModel = hiltViewModel(),
    seerrVm: SwitchSeerrViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()

    val preferences = remember { mutableStateOf(initialPreferences) }
    LaunchedEffect(Unit) {
        viewModel.preferenceDataStore.data.collect { preferences.value = it }
    }
    val currentUser by viewModel.currentUser.collectAsState()
    var showPinFlow by remember { mutableStateOf(false) }
    var showVersionDialog by remember { mutableStateOf(false) }
    var showLocaleChoice by remember { mutableStateOf(false) }
    var showQuickConnect by remember { mutableStateOf(false) }
    var seerrDialogMode by remember { mutableStateOf<SeerrDialogMode>(SeerrDialogMode.None) }
    val players = viewModel.externalPlayers.collectAsState()
    val trailerApps = viewModel.trailerApps.collectAsState()
    val serverSupported by viewModel.serverSupported.collectAsState()
    val serverVersionMessage =
        remember(resources, serverSupported) {
            resources.serverSupportedMessage(serverSupported.second, serverSupported.first)
        }
    val seerrConnection by viewModel.seerrConnection.collectAsState()

    var cacheUsage by remember { mutableStateOf(Triple(0L, 0L, 0L)) }
    var updateCache by remember { mutableStateOf(false) }
    LaunchedEffect(updateCache) {
        cacheUsage =
            Triple(
                context.imageLoader.memoryCache?.size ?: 0L,
                context.imageLoader.memoryCache?.maxSize ?: 0L,
                context.imageLoader.diskCache?.size ?: 0L,
            )
        updateCache = false
    }

    val updateState by updateVM.state.collectAsState()
    val release = updateState.release
    LaunchedEffect(preferences.value.updateUrl, preferences.value.autoCheckForUpdates) {
        if (UpdateChecker.ACTIVE && preferences.value.autoCheckForUpdates) {
            updateVM.init()
        }
    }
    val installedVersion = updateVM.currentVersion
    val updateAvailable =
        remember(release) { release?.version?.isGreaterThan(installedVersion) ?: false }

    LaunchedEffect(preferences.value.playbackPreferences.playerBackend) {
        if (preferences.value.playbackPreferences.playerBackend == PlayerBackend.MPV) {
            Timber.d("Checking for libmpv")
            try {
                System.loadLibrary("mpv")
                System.loadLibrary("player")
            } catch (ex: UnsatisfiedLinkError) {
                Timber.w(ex, "Could not load libmpv")
                showToast(context, "MPV is not supported on this device")
                viewModel.preferenceDataStore.updateData {
                    it.updatePlaybackPreferences { playerBackend = PlayerBackend.EXO_PLAYER }
                }
            }
        }
    }

    fun save(
        pref: AppPreference<AppPreferences, Any>,
        newValue: Any,
    ) {
        when (val validation = pref.validate(preferences.value, newValue)) {
            is PreferenceValidation.Invalid -> {
                Toast.makeText(context, validation.message, Toast.LENGTH_SHORT).show()
            }

            PreferenceValidation.Valid -> {
                scope.launch(ExceptionHandler()) {
                    preferences.value =
                        viewModel.preferenceDataStore.updateData { prefs -> pref.setter(prefs, newValue) }
                }
            }
        }
    }

    val showUpdate =
        UpdateChecker.ACTIVE &&
            preferenceScreenOption == PreferenceScreenOption.BASIC &&
            preferences.value.autoCheckForUpdates &&
            updateAvailable
    val updateExtra =
        if (showUpdate) {
            SettingsExtra("install_update") { rowModifier ->
                SettingRow(
                    title = stringResource(R.string.install_update),
                    onClick = { viewModel.navigationManager.navigateTo(Destination.UpdateApp) },
                    modifier = rowModifier,
                    trailing = { RowValue(release?.version?.toString().orEmpty()) },
                )
            }
        } else {
            null
        }

    SettingsLayout(
        title = stringResource(settingsTitle(preferenceScreenOption)),
        groups = settingsGroups(preferenceScreenOption),
        value = { preferences.value },
        notice = serverVersionMessage,
        extra = updateExtra,
        modifier = modifier,
    ) { preference, rowModifier ->
        @Suppress("UNCHECKED_CAST")
        val pref = preference as AppPreference<AppPreferences, Any>
        when (pref) {
            AppPreference.InstalledVersion -> {
                SettingRow(
                    title = stringResource(R.string.installed_version),
                    onClick = { showVersionDialog = true },
                    onLongClick = { viewModel.navigationManager.navigateTo(Destination.Debug) },
                    modifier = rowModifier,
                    trailing = { RowValue(installedVersion.toString()) },
                )
            }

            AppPreference.Update -> {
                SettingRow(
                    title =
                        stringResource(
                            if (release != null && updateAvailable) {
                                R.string.install_update
                            } else if (!preferences.value.autoCheckForUpdates && release == null) {
                                R.string.check_for_updates
                            } else {
                                R.string.no_update_available
                            },
                        ),
                    onClick = {
                        if (release != null && updateAvailable) {
                            viewModel.navigationManager.navigateTo(Destination.UpdateApp)
                        } else {
                            updateVM.init()
                        }
                    },
                    onLongClick = { viewModel.navigationManager.navigateTo(Destination.UpdateApp) },
                    modifier = rowModifier,
                    trailing =
                        release
                            ?.version
                            ?.toString()
                            ?.takeIf { updateAvailable }
                            ?.let { { RowValue(it) } },
                )
            }

            PageThemePreference -> {
                ColorsRow(
                    PageThemePreference,
                    preferences.value,
                    pageThemes.map { PageColors.of(it).run { if (neutral) background else emptyImage } },
                    ::save,
                    rowModifier,
                )
            }

            SecondaryColorPreference -> {
                ColorsRow(
                    SecondaryColorPreference,
                    preferences.value,
                    AppThemeColors.entries.filter { it != AppThemeColors.UNRECOGNIZED }.map { getThemeColors(it).darkScheme.border },
                    ::save,
                    rowModifier,
                )
            }

            AppPreference.ClearImageCache -> {
                val (memory, memoryMax, disk) = cacheUsage
                SettingRow(
                    title = stringResource(pref.title),
                    state =
                        "Disk: ${disk / AppPreference.MEGA_BIT}mb, " +
                            "Memory: ${memory / AppPreference.MEGA_BIT}mb/${memoryMax / AppPreference.MEGA_BIT}mb",
                    onClick = {
                        SingletonImageLoader.get(context).let {
                            it.memoryCache?.clear()
                            it.diskCache?.clear()
                            updateCache = true
                        }
                    },
                    onLongClick = {},
                    modifier = rowModifier,
                    trailing = { RowArrow() },
                )
            }

            AppPreference.UserPinnedNavDrawerItems -> {
                NavItemsRow(
                    title = stringResource(pref.title),
                    description = pref.summary(context, null),
                    modifier = rowModifier,
                )
            }

            LibraryIconsPreference -> {
                LibraryIconsRow(
                    title = stringResource(pref.title),
                    description = pref.summary(context, null),
                    modifier = rowModifier,
                )
            }

            AppPreference.SendAppLogs -> {
                ActionRow(pref, rowModifier) { viewModel.sendAppLogs() }
            }

            SubtitleSettings.Reset -> {
                ActionRow(pref, rowModifier) { viewModel.resetSubtitleSettings() }
            }

            AppPreference.ProtectProfilePreference -> {
                val selected =
                    when {
                        currentUser?.requireLogin == true -> ProfileProtection.LOGIN
                        currentUser?.hasPin == true -> ProfileProtection.PIN
                        else -> ProfileProtection.NONE
                    }
                val options =
                    listOf(
                        stringResource(R.string.none),
                        stringResource(R.string.require_pin_code),
                        stringResource(R.string.require_login),
                    )
                ChoiceRow(
                    title = stringResource(pref.title),
                    value = options[selected.ordinal],
                    options = options,
                    selected = selected.ordinal,
                    onSelect = {
                        currentUser?.let { user ->
                            when (ProfileProtection.entries[it]) {
                                ProfileProtection.NONE -> viewModel.removeLoginAndPin(user)
                                ProfileProtection.PIN -> showPinFlow = true
                                ProfileProtection.LOGIN -> viewModel.setRequireLogin(user)
                            }
                        }
                    },
                    modifier = rowModifier,
                )
            }

            AppPreference.SeerrIntegration -> {
                SettingRow(
                    title = stringResource(pref.title),
                    onClick = {
                        seerrDialogMode =
                            when (val conn = seerrConnection.connection) {
                                is SeerrConnectionStatus.Error -> {
                                    SeerrDialogMode.Error(conn.server, conn.user, conn.ex)
                                }

                                SeerrConnectionStatus.NotConfigured -> {
                                    SeerrDialogMode.Add
                                }

                                is SeerrConnectionStatus.Success -> {
                                    SeerrDialogMode.Remove(conn.current)
                                }
                            }
                    },
                    onLongClick = {},
                    modifier = rowModifier,
                    trailing = {
                        RowValue(
                            stringResource(
                                when (seerrConnection.connection) {
                                    is SeerrConnectionStatus.Error -> R.string.voice_error_server
                                    SeerrConnectionStatus.NotConfigured -> R.string.add_server
                                    is SeerrConnectionStatus.Success -> R.string.enabled
                                },
                            ),
                        )
                    },
                )
            }

            AppPreference.QuickConnect -> {
                ActionRow(pref, rowModifier) {
                    if (currentUser != null) {
                        viewModel.resetQuickConnectStatus()
                        showQuickConnect = true
                    }
                }
            }

            ScreensaverPreference.Start -> {
                ActionRow(pref, rowModifier) { viewModel.screensaverService.start() }
            }

            AppPreference.ExternalPlayerApp, AppPreference.TrailerApp -> {
                val apps = (if (pref == AppPreference.TrailerApp) trailerApps else players).value
                val value = pref.getter.invoke(preferences.value).toString()
                val selected = apps.indexOfFirstOrNull { it.identifier == value } ?: 0
                ChoiceRow(
                    title = stringResource(pref.title),
                    value = apps.getOrNull(selected)?.name,
                    options = apps.map { it.name },
                    selected = selected,
                    images =
                        apps.map { app ->
                            app.icon?.let { icon ->
                                { Image(bitmap = icon, contentDescription = null, modifier = Modifier.size(24.dp)) }
                            }
                        },
                    onSelect = { index ->
                        scope.launch(ExceptionHandler()) {
                            val newValue = apps.getOrNull(index)?.identifier ?: ""
                            preferences.value =
                                viewModel.preferenceDataStore.updateData { pref.setter.invoke(it, newValue) }
                        }
                    },
                    modifier = rowModifier,
                )
            }

            AppPreference.UserInterfaceLanguage -> {
                val locale =
                    remember(currentUser?.uiLanguage) {
                        currentUser?.uiLanguage?.let { Locale.forLanguageTag(it) } ?: Locale.getDefault()
                    }
                SettingRow(
                    title = stringResource(pref.title),
                    onClick = { showLocaleChoice = true },
                    opensPanel = true,
                    modifier = rowModifier,
                    trailing = { RowValue(locale.getDisplayName(locale)) },
                )
            }

            ExperimentalPreference.Enable -> {
                var confirm by remember { mutableStateOf(false) }
                val checked = pref.getter.invoke(preferences.value) as Boolean

                fun set(value: Boolean) {
                    scope.launch(ExceptionHandler()) {
                        preferences.value =
                            viewModel.preferenceDataStore.updateData { pref.setter.invoke(it, value) }
                    }
                }
                SettingRow(
                    title = stringResource(pref.title),
                    onClick = { if (checked) set(false) else confirm = true },
                    modifier = rowModifier,
                    trailing = { RowSwitch(checked) },
                )
                if (confirm) {
                    ConfirmPanel(
                        title = stringResource(R.string.confirm_enable_experimental_title),
                        body = stringResource(R.string.confirm_enable_experimental_body),
                        onCancel = { confirm = false },
                        onConfirm = {
                            confirm = false
                            set(true)
                        },
                    )
                }
            }

            AppPreference.AvcLevelOverride -> {
                LevelRow(
                    title = stringResource(pref.title),
                    level = preferences.value.playbackPreferences.overrides.avcLevel,
                    values = stringArrayResource(R.array.avc_levels).toList(),
                    entries = AvcLevel.entries,
                    detected = viewModel.detectedAvcLevel,
                    onSelect = { newValue ->
                        scope.launch(ExceptionHandler()) {
                            viewModel.preferenceDataStore.updateData {
                                it.updatePlaybackOverrides { avcLevel = newValue.level }
                            }
                        }
                    },
                    modifier = rowModifier,
                )
            }

            AppPreference.HevcLevelOverride -> {
                LevelRow(
                    title = stringResource(pref.title),
                    level = preferences.value.playbackPreferences.overrides.hevcLevel,
                    values = stringArrayResource(R.array.hevc_levels).toList(),
                    entries = HevcLevel.entries,
                    detected = viewModel.detectedHevcLevel,
                    onSelect = { newValue ->
                        scope.launch(ExceptionHandler()) {
                            viewModel.preferenceDataStore.updateData {
                                it.updatePlaybackOverrides { hevcLevel = newValue.level }
                            }
                        }
                    },
                    modifier = rowModifier,
                )
            }

            // Wholphin-Personal
            AppPreference.SubtitlesAfterAudioChange -> {
                val userDto by viewModel.currentUserDto.collectAsState()
                SettingItem(
                    preference = subtitlesAfterAudioChoice(preferences.value, currentUser, userDto),
                    settings = { preferences.value },
                    onChange = ::save,
                    onNavigate = viewModel.navigationManager::navigateTo,
                    modifier = rowModifier,
                )
            }

            // Wholphin-Personal: its values follow "skip back"
            AppPreference.SubtitlesOnRewindMax -> {
                val skipBack = preferences.value.playbackPreferences.skipBackMs
                SettingItem(
                    preference = remember(skipBack) { subtitlesOnRewindMax(skipBack) },
                    settings = { preferences.value },
                    onChange = ::save,
                    onNavigate = viewModel.navigationManager::navigateTo,
                    modifier = rowModifier,
                )
            }

            else -> {
                SettingItem(
                    preference = pref,
                    settings = { preferences.value },
                    onChange = ::save,
                    onNavigate = viewModel.navigationManager::navigateTo,
                    modifier = rowModifier,
                )
            }
        }
    }

    currentUser?.takeIf { showPinFlow }?.let { user ->
        val images = LocalImageUrlService.current
        CompositionLocalProvider(LocalWholeTexts provides true) {
            PinFlowPanel(
                currentPin = user.pin,
                userRowId = user.rowId,
                name = user.name ?: user.id.toString(),
                color = rememberIdColor(user.id),
                imageUrl = remember(user.id) { images.getUserImageUrl(user.id) },
                onAddPin = {
                    viewModel.setPin(user, it)
                    showPinFlow = false
                },
                onRemovePin = {
                    viewModel.setPin(user, null)
                    showPinFlow = false
                },
                onDismiss = { showPinFlow = false },
            )
        }
    }

    SeerrPanels(
        mode = seerrDialogMode,
        connection = seerrConnection,
        onDismiss = { seerrDialogMode = SeerrDialogMode.None },
        seerrVm = seerrVm,
    )

    if (showQuickConnect) {
        val status by viewModel.quickConnectStatus.collectAsState(LoadingState.Pending)
        val success = stringResource(R.string.quick_connect_success)
        LaunchedEffect(status) {
            when (val result = status) {
                LoadingState.Success -> {
                    Toast.makeText(context, success, Toast.LENGTH_SHORT).show()
                    showQuickConnect = false
                }

                is LoadingState.Error -> {
                    Toast
                        .makeText(context, result.message ?: "Authorization failed", Toast.LENGTH_SHORT)
                        .show()
                }

                else -> {}
            }
        }
        QuickConnectPanel(
            onSubmit = { viewModel.authorizeQuickConnect(it) },
            onDismiss = {
                viewModel.resetQuickConnectStatus()
                showQuickConnect = false
            },
        )
    }

    if (showVersionDialog) {
        LaunchedEffect(Unit) { viewModel.fetchReleaseNotes() }
        val notes by viewModel.releaseNotes.collectAsState()
        ScrollableDialog(onDismissRequest = { showVersionDialog = false }) {
            item {
                when (val r = notes) {
                    is DataLoadingState.Error -> ErrorMessage(message = "Error", exception = r.exception)

                    DataLoadingState.Pending,
                    DataLoadingState.Loading,
                    // The focus stays on the window, to scroll the notes when they arrive
                    -> LoadingPage(focusEnabled = false)

                    is DataLoadingState.Success -> ReleaseNotes(r.data)
                }
            }
        }
    }

    if (showLocaleChoice) {
        LocalePanel(onDismiss = { showLocaleChoice = false })
    }
}

/** A line which does something at once */
@Composable
private fun ActionRow(
    pref: AppPreference<AppPreferences, Any>,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val context = LocalContext.current
    SettingRow(
        title = stringResource(pref.title),
        description = pref.summary(context, null),
        onClick = onClick,
        onLongClick = {},
        modifier = modifier,
        trailing = { RowArrow() },
    )
}

/** As ChooseLevelPreference: the detected level is the one marked as default */
@Composable
private fun <E> LevelRow(
    title: String,
    level: Int,
    values: List<String>,
    entries: EnumEntries<E>,
    detected: E,
    onSelect: (E) -> Unit,
    modifier: Modifier = Modifier,
) where E : Enum<E>, E : ProfileLevel {
    val current = entries.firstOrNull { it.level == level } ?: detected
    val defaultWord = stringResource(R.string.default_track)
    SelectorRow(
        title = title,
        options = entries.sortedBy { it.level },
        value = current,
        label = { if (it == detected) "$defaultWord - ${values[it.ordinal]}" else values[it.ordinal] },
        onSelect = onSelect,
        modifier = modifier,
    )
}

/** Each OK colors the whole page, which stays lit, and the panel stays to try another one */
@Suppress("UNCHECKED_CAST")
@Composable
private fun <T : Any> ColorsRow(
    preference: AppChoicePreference<AppPreferences, T>,
    preferences: AppPreferences,
    colors: List<Color>,
    onChange: (AppPreference<AppPreferences, Any>, Any) -> Unit,
    modifier: Modifier,
) {
    val names = stringArrayResource(preference.displayValues).toList()
    val selected = preference.valueToIndex(preference.getter(preferences))
    ChoiceRow(
        title = stringResource(preference.title),
        value = names.getOrNull(selected),
        options = names,
        selected = selected,
        images =
            colors.map { color ->
                {
                    Box(
                        Modifier
                            .size(20.dp)
                            .background(color, CircleShape)
                            .border(1.dp, LocalContentColor.current.copy(alpha = .4f), CircleShape),
                    )
                }
            },
        tryOut = true,
        onSelect = { onChange(preference as AppPreference<AppPreferences, Any>, preference.indexToValue(it)) },
        modifier = modifier,
    )
}
