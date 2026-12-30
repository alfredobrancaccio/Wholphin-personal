package com.github.damontecres.wholphin.ui.redesign.homesettings

/*
 * Wholphin-Personal redesign: "Customize Home". The rows, their options, saving & loading are
 * HomeSettingsViewModel's ones, only the look changes
 */

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.github.damontecres.wholphin.preferences.UserPreferences
import com.github.damontecres.wholphin.ui.main.settings.HomeSettingsPage
import com.github.damontecres.wholphin.ui.main.settings.HomeSettingsViewModel
import com.github.damontecres.wholphin.ui.nav.Destination
import com.github.damontecres.wholphin.ui.redesign.LocalMainMenu
import com.github.damontecres.wholphin.ui.redesign.NEW_INTERFACE
import com.github.damontecres.wholphin.ui.redesign.menu.MainMenuPage
import com.github.damontecres.wholphin.ui.redesign.settings.SettingsMenuViewModel
import com.github.damontecres.wholphin.ui.redesign.settings.settingsBackTo

@Composable
fun HomeSettingsRoute(
    preferences: UserPreferences,
    onClearBackdrop: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!NEW_INTERFACE) {
        HomeSettingsPage(preferences, modifier)
    } else if (LocalMainMenu.current != null) {
        val viewModel: HomeSettingsViewModel = hiltViewModel()
        // Kept as it is while the page leaves
        val backTo = remember { settingsBackTo(Destination.HomeSettings, viewModel.navigationManager).title }
        HomeSettingsScreen(preferences, viewModel, backTo, modifier)
    } else {
        // The page is full screen: the main menu is put around it, & asks for it again
        val menuViewModel: SettingsMenuViewModel = hiltViewModel()
        val current by menuViewModel.current.collectAsStateWithLifecycle()
        current?.let {
            MainMenuPage(
                destination = Destination.HomeSettings,
                preferences = preferences,
                user = it.user,
                server = it.server,
                onClearBackdrop = onClearBackdrop,
                modifier = modifier,
            )
        }
    }
}
