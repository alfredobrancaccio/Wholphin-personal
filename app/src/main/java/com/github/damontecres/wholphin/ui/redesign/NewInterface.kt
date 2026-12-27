package com.github.damontecres.wholphin.ui.redesign

/*
 * The switch between the app's pages & the redesigned ones
 */

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.data.model.SeerrItemType
import com.github.damontecres.wholphin.preferences.AppDestinationPreference
import com.github.damontecres.wholphin.preferences.AppPreferences
import com.github.damontecres.wholphin.preferences.AppSwitchPreference
import com.github.damontecres.wholphin.preferences.BackdropStyle
import com.github.damontecres.wholphin.preferences.UserPreferences
import com.github.damontecres.wholphin.preferences.updateInterfacePreferences
import com.github.damontecres.wholphin.services.BackdropService
import com.github.damontecres.wholphin.ui.detail.movie.MovieDetails
import com.github.damontecres.wholphin.ui.detail.series.SeriesDetails
import com.github.damontecres.wholphin.ui.detail.series.SeriesOverview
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

/** The page of the titles at the top of the Home */
val HomeFeaturedPagePreference =
    AppDestinationPreference<AppPreferences>(
        title = R.string.personal_home_featured,
        destination = Destination.FeaturedSettings,
    )

/** The titles at the top of the Home of the new interface. On by default */
val HomeFeaturedPreference =
    AppSwitchPreference<AppPreferences>(
        title = R.string.personal_featured_show,
        defaultValue = true,
        getter = { !it.interfacePreferences.homeFeaturedHidden },
        setter = { prefs, value ->
            prefs.updateInterfacePreferences { homeFeaturedHidden = !value }
        },
        summaryOn = R.string.enabled,
        summaryOff = R.string.disabled,
    )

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

/** The page of a series, one in place of the series' and the episodes' ones */
@Composable
fun SeriesPage(
    preferences: UserPreferences,
    destination: Destination.MediaItem,
    modifier: Modifier = Modifier,
) {
    if (preferences.appPreferences.interfacePreferences.newInterface) {
        SeriesScreen(preferences, destination.itemId, null, modifier)
    } else {
        SeriesDetails(preferences, destination, modifier)
    }
}

/** The page opened on a season or episode */
@Composable
fun SeriesEpisodesPage(
    preferences: UserPreferences,
    destination: Destination.SeriesOverview,
    modifier: Modifier = Modifier,
) {
    if (preferences.appPreferences.interfacePreferences.newInterface) {
        SeriesScreen(preferences, destination.itemId, destination.seasonEpisode, modifier)
    } else {
        SeriesOverview(preferences, destination, destination.seasonEpisode, modifier)
    }
}
