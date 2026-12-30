package com.github.damontecres.wholphin.ui.redesign.discover

/*
 * Wholphin-Personal redesign: which Discover page is shown, the app's one or the new one
 */

import com.github.damontecres.wholphin.ui.redesign.NEW_INTERFACE
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.github.damontecres.wholphin.data.model.DiscoverItem
import com.github.damontecres.wholphin.preferences.UserPreferences
import com.github.damontecres.wholphin.ui.detail.discover.DiscoverMovieDetails
import com.github.damontecres.wholphin.ui.detail.discover.DiscoverPersonPage
import com.github.damontecres.wholphin.ui.detail.discover.DiscoverSeriesDetails
import com.github.damontecres.wholphin.ui.discover.DiscoverPage
import com.github.damontecres.wholphin.ui.discover.DiscoverRequestGrid
import com.github.damontecres.wholphin.ui.nav.Destination

private val UserPreferences.newInterface get() = NEW_INTERFACE

@Composable
fun DiscoverMoviePage(
    preferences: UserPreferences,
    destination: Destination.DiscoveredItem,
    modifier: Modifier = Modifier,
) {
    if (preferences.newInterface) {
        DiscoverMovieScreen(preferences, destination, modifier)
    } else {
        DiscoverMovieDetails(preferences = preferences, destination = destination, modifier = modifier)
    }
}

@Composable
fun DiscoverSeriesPage(
    preferences: UserPreferences,
    destination: Destination.DiscoveredItem,
    modifier: Modifier = Modifier,
) {
    if (preferences.newInterface) {
        DiscoverSeriesScreen(preferences, destination, modifier)
    } else {
        DiscoverSeriesDetails(preferences = preferences, destination = destination, modifier = modifier)
    }
}

@Composable
fun DiscoverPeoplePage(
    preferences: UserPreferences,
    person: DiscoverItem,
    startIndex: Int,
    modifier: Modifier = Modifier,
) {
    if (preferences.newInterface) {
        DiscoverPersonScreen(person, startIndex, modifier)
    } else {
        DiscoverPersonPage(person = person, startIndex = startIndex, modifier = modifier)
    }
}

@Composable
fun DiscoverMainPage(
    preferences: UserPreferences,
    modifier: Modifier = Modifier,
) {
    if (preferences.newInterface) {
        DiscoverMainScreen(preferences, modifier)
    } else {
        DiscoverPage(preferences = preferences, modifier = modifier)
    }
}

@Composable
fun DiscoverMorePage(
    preferences: UserPreferences,
    destination: Destination.DiscoverMoreResult,
    modifier: Modifier = Modifier,
) {
    if (preferences.newInterface) {
        DiscoverMoreScreen(destination, modifier)
    } else {
        DiscoverRequestGrid(
            destination = destination,
            showTitle = true,
            positionCallback = { _, _ -> },
            modifier = modifier,
        )
    }
}
