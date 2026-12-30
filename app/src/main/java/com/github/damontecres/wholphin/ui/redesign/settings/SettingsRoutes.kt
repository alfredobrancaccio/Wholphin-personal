package com.github.damontecres.wholphin.ui.redesign.settings

/*
 * Wholphin-Personal redesign: the settings screens, the current or the new one by the setting. The
 * app shows settings without its menu: the new ones are drawn inside the new interface's one
 */

import com.github.damontecres.wholphin.ui.redesign.NEW_INTERFACE
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.github.damontecres.wholphin.data.ServerRepository
import com.github.damontecres.wholphin.preferences.UserPreferences
import com.github.damontecres.wholphin.services.NavigationManager
import com.github.damontecres.wholphin.ui.nav.Destination
import com.github.damontecres.wholphin.ui.preferences.PreferencesPage
import com.github.damontecres.wholphin.ui.preferences.card.CardInterfacePreferencesPage
import com.github.damontecres.wholphin.ui.preferences.subtitle.SubtitleStylePage
import com.github.damontecres.wholphin.ui.preferences.user.UserProfilePreferencesPage
import com.github.damontecres.wholphin.ui.redesign.LocalMainMenu
import com.github.damontecres.wholphin.ui.redesign.menu.MainMenuPage
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class SettingsMenuViewModel
    @Inject
    constructor(
        serverRepository: ServerRepository,
        val navigationManager: NavigationManager,
    ) : ViewModel() {
        val current = serverRepository.current
    }

@Composable
fun SettingsRoute(
    preferences: UserPreferences,
    destination: Destination,
    onClearBackdrop: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!NEW_INTERFACE) {
        CurrentSettings(preferences, destination, modifier)
    } else if (LocalMainMenu.current != null) {
        val viewModel: SettingsMenuViewModel = hiltViewModel()
        // Kept as it is while the page leaves
        val backTo = remember(destination) { settingsBackTo(destination, viewModel.navigationManager) }
        CompositionLocalProvider(LocalSettingsBackTo provides backTo) {
            NewSettings(preferences, destination, modifier)
        }
    } else {
        SettingsWithMenu(preferences, destination, onClearBackdrop, modifier)
    }
}

/** The menu asks for this page again, which then finds the menu around it */
@Composable
private fun SettingsWithMenu(
    preferences: UserPreferences,
    destination: Destination,
    onClearBackdrop: () -> Unit,
    modifier: Modifier,
    viewModel: SettingsMenuViewModel = hiltViewModel(),
) {
    val current by viewModel.current.collectAsStateWithLifecycle()
    val session = current
    if (session == null) {
        NewSettings(preferences, destination, modifier)
    } else {
        MainMenuPage(
            destination = destination,
            preferences = preferences,
            user = session.user,
            server = session.server,
            onClearBackdrop = onClearBackdrop,
            modifier = modifier,
        )
    }
}

@Composable
private fun NewSettings(
    preferences: UserPreferences,
    destination: Destination,
    modifier: Modifier,
) {
    when (destination) {
        is Destination.Settings -> {
            AppSettingsPage(preferences.appPreferences, destination.screen, modifier)
        }

        is Destination.SubtitleSettings -> {
            SubtitleSettingsPage(preferences.appPreferences, destination.hdr, modifier)
        }

        Destination.CardSettings -> {
            CardSettingsPage(preferences.appPreferences, modifier)
        }

        Destination.FeaturedSettings -> {
            FeaturedSettingsPage(preferences.appPreferences, modifier)
        }

        Destination.UserAppPreferences -> {
            ProfileSettingsPage(modifier)
        }

        else -> {}
    }
}

@Composable
private fun CurrentSettings(
    preferences: UserPreferences,
    destination: Destination,
    modifier: Modifier,
) {
    when (destination) {
        is Destination.Settings -> {
            PreferencesPage(preferences.appPreferences, destination.screen, modifier)
        }

        is Destination.SubtitleSettings -> {
            SubtitleStylePage(preferences.appPreferences, destination.hdr, modifier)
        }

        Destination.CardSettings -> {
            CardInterfacePreferencesPage(preferences.appPreferences, modifier)
        }

        // Of the new interface only: there is no other page
        Destination.FeaturedSettings -> {
            FeaturedSettingsPage(preferences.appPreferences, modifier)
        }

        Destination.UserAppPreferences -> {
            UserProfilePreferencesPage(modifier)
        }

        else -> {}
    }
}
