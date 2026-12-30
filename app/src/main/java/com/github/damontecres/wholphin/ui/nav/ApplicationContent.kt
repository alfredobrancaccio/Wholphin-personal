package com.github.damontecres.wholphin.ui.nav

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import androidx.tv.material3.DrawerValue
import androidx.tv.material3.rememberDrawerState
import com.github.damontecres.wholphin.data.model.JellyfinServer
import com.github.damontecres.wholphin.data.model.JellyfinUser
import com.github.damontecres.wholphin.preferences.UserPreferences
import com.github.damontecres.wholphin.services.BackdropService
import com.github.damontecres.wholphin.services.NavigationManager
import com.github.damontecres.wholphin.ui.components.ErrorMessage
import com.github.damontecres.wholphin.ui.launchIO
import com.github.damontecres.wholphin.ui.redesign.AppBackground
import com.github.damontecres.wholphin.ui.redesign.EntryLook
import com.github.damontecres.wholphin.ui.redesign.LocalClearBackdrop
import com.github.damontecres.wholphin.ui.redesign.PageBackdropState
import com.github.damontecres.wholphin.ui.redesign.menu.MainMenuPage
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

// Top scrim configuration for text readability (clock, season tabs)
const val TOP_SCRIM_ALPHA = 0.55f
const val TOP_SCRIM_END_FRACTION = 0.25f // Fraction of backdrop image height

@HiltViewModel
class ApplicationContentViewModel
    @Inject
    constructor(
        val backdropService: BackdropService,
    ) : ViewModel() {
        fun clearBackdrop() {
            viewModelScope.launchIO { backdropService.clearBackdrop() }
        }
    }

/**
 * This is generally the root composable of the of the app
 *
 * Here the navigation backstack is used and pages are rendered in the nav drawer or full screen
 */
@Composable
fun ApplicationContent(
    server: JellyfinServer,
    user: JellyfinUser,
    navigationManager: NavigationManager,
    preferences: UserPreferences,
    modifier: Modifier = Modifier,
    enableTopScrim: Boolean = true,
    viewModel: ApplicationContentViewModel = hiltViewModel(),
) {
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    Box(
        modifier = modifier,
    ) {
        val backdropStyle = preferences.appPreferences.interfacePreferences.backdropStyle
        // Wholphin-Personal: the new interface has its own background, the pages still to come keep this one
        val pageBackdrop = remember { PageBackdropState() }
        AppBackground(
            newInterface = preferences.appPreferences.interfacePreferences.newInterface,
            destination = navigationManager.backStack.lastOrNull(),
            service = viewModel.backdropService,
            style = backdropStyle,
            state = pageBackdrop,
        ) {
            Backdrop(
                drawerIsOpen = drawerState.isOpen,
                backdropStyle = backdropStyle,
                enableTopScrim = enableTopScrim,
                viewModel = viewModel,
            )
        }
        val navDrawerListState = rememberLazyListState()
        // Wholphin-Personal: for the pages of the new interface which show no image of their cards
        val clearBackdrop: () -> Unit = remember(viewModel) { { viewModel.clearBackdrop() } }
        NavDisplay(
            backStack = navigationManager.backStack,
            onBack = { navigationManager.goBack() },
            entryDecorators =
                listOf(
                    rememberSaveableStateHolderNavEntryDecorator(),
                    rememberViewModelStoreNavEntryDecorator(),
                ),
            entryProvider = { key ->
                key as Destination
                val contentKey = "${key}_${server?.id}_${user?.id}"
                NavEntry(key, contentKey = contentKey) {
                    EntryLook(key, preferences.appPreferences.interfacePreferences.newInterface, pageBackdrop) {
                        CompositionLocalProvider(LocalClearBackdrop provides clearBackdrop) {
                            if (key.fullScreen) {
                                DestinationContent(
                                    destination = key,
                                    preferences = preferences,
                                    onClearBackdrop = viewModel::clearBackdrop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            } else if (user != null && server != null && preferences.appPreferences.interfacePreferences.newInterface) {
                                // Wholphin-Personal: the new interface has its own menu, over the page
                                MainMenuPage(
                                    destination = key,
                                    preferences = preferences,
                                    user = user,
                                    server = server,
                                    onClearBackdrop = viewModel::clearBackdrop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            } else if (user != null && server != null) {
                                NavDrawer(
                                    destination = key,
                                    preferences = preferences,
                                    user = user,
                                    server = server,
                                    drawerState = drawerState,
                                    navDrawerListState = navDrawerListState,
                                    onClearBackdrop = viewModel::clearBackdrop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            } else {
                                ErrorMessage("Trying to go to $key without a user logged in", null)
                            }
                        }
                    }
                }
            },
        )
    }
}
