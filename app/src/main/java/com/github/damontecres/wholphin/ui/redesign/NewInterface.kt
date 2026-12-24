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

private val discoverTypes = setOf(SeerrItemType.MOVIE, SeerrItemType.TV)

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

private val folderTypes = setOf(BaseItemKind.COLLECTION_FOLDER, BaseItemKind.USER_VIEW)

/** How many pages with tabs are showing the one tab which wants the full screen backdrop */
internal var ownBackdropTabs by mutableIntStateOf(0)

/** Whether the page draws its full screen backdrop in place of the app's one */
fun hasOwnBackdrop(
    preferences: UserPreferences,
    destination: Destination?,
): Boolean =
    preferences.appPreferences.interfacePreferences.newInterface &&
        (
            destination is Destination.Home ||
                destination is Destination.SeriesOverview ||
                destination == Destination.Discover ||
                (destination is Destination.MediaItem && (destination.type in movieTypes || destination.type == BaseItemKind.SERIES)) ||
                (destination is Destination.DiscoveredItem && destination.item.type in discoverTypes) ||
                (ownBackdropTabs > 0 && destination is Destination.MediaItem && destination.type in folderTypes)
        )

@Composable
fun ScreenBackdrop(
    backdropService: BackdropService,
    style: BackdropStyle,
) {
    val backdrop by backdropService.backdropFlow.collectAsStateWithLifecycle()
    RedesignBackdrop(backdrop, style)
}
