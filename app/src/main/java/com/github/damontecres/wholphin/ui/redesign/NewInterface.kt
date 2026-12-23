package com.github.damontecres.wholphin.ui.redesign

/*
 * The switch between the app's pages & the redesigned ones
 */

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.preferences.AppPreferences
import com.github.damontecres.wholphin.preferences.AppSwitchPreference
import com.github.damontecres.wholphin.preferences.BackdropStyle
import com.github.damontecres.wholphin.preferences.UserPreferences
import com.github.damontecres.wholphin.preferences.updateInterfacePreferences
import com.github.damontecres.wholphin.services.BackdropService
import com.github.damontecres.wholphin.ui.detail.movie.MovieDetails
import com.github.damontecres.wholphin.ui.nav.Destination
import org.jellyfin.sdk.model.api.BaseItemKind

/** Settings, Advanced, Interface. Off by default: nothing changes until it is turned on */
val NewInterfacePreference =
    AppSwitchPreference<AppPreferences>(
        title = R.string.personal_new_interface,
        defaultValue = false,
        getter = { it.interfacePreferences.newInterface },
        setter = { prefs, value ->
            prefs.updateInterfacePreferences { newInterface = value }
        },
        summaryOn = R.string.enabled,
        summaryOff = R.string.disabled,
    )

private val movieTypes = setOf(BaseItemKind.MOVIE, BaseItemKind.VIDEO, BaseItemKind.MUSIC_VIDEO)

/** The page of a movie or video */
@Composable
fun MoviePage(
    preferences: UserPreferences,
    destination: Destination.MediaItem,
    modifier: Modifier = Modifier,
) {
    if (preferences.appPreferences.interfacePreferences.newInterface) {
        MovieScreen(preferences, destination, modifier)
    } else {
        MovieDetails(preferences, destination, modifier)
    }
}

/** Whether the page draws its full screen backdrop in place of the app's one */
fun hasOwnBackdrop(
    preferences: UserPreferences,
    destination: Destination?,
): Boolean =
    preferences.appPreferences.interfacePreferences.newInterface &&
        destination is Destination.MediaItem &&
        destination.type in movieTypes

@Composable
fun ScreenBackdrop(
    backdropService: BackdropService,
    style: BackdropStyle,
) {
    val backdrop by backdropService.backdropFlow.collectAsStateWithLifecycle()
    RedesignBackdrop(backdrop, style)
}
