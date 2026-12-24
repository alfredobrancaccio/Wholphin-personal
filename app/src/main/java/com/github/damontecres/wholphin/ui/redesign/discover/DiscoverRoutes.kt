package com.github.damontecres.wholphin.ui.redesign.discover

/*
 * Wholphin-Personal redesign: which Discover page is shown, the app's one or the new one
 */

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import com.github.damontecres.wholphin.data.model.DiscoverItem
import com.github.damontecres.wholphin.preferences.UserPreferences
import com.github.damontecres.wholphin.ui.detail.discover.DiscoverMovieDetails
import com.github.damontecres.wholphin.ui.detail.discover.DiscoverPersonPage
import com.github.damontecres.wholphin.ui.detail.discover.DiscoverSeriesDetails
import com.github.damontecres.wholphin.ui.nav.Destination
import com.github.damontecres.wholphin.ui.redesign.menu.pagePadding

/**
 * Takes back the room [padding] which the container of the menu leaves at the sides, so these pages
 * have the whole screen & use [com.github.damontecres.wholphin.ui.redesign.LocalStartMargin] like the
 * movie page. Nothing happens once the container counts them as details pages
 */
internal fun Modifier.wholeScreen(padding: PaddingValues): Modifier =
    layout { measurable, constraints ->
        val start = padding.calculateStartPadding(layoutDirection).roundToPx()
        val end = padding.calculateEndPadding(layoutDirection).roundToPx()
        val placeable =
            measurable.measure(
                Constraints.fixed(constraints.maxWidth + start + end, constraints.maxHeight),
            )
        layout(constraints.maxWidth, constraints.maxHeight) {
            placeable.placeRelative(-start, 0)
        }
    }

private val UserPreferences.newInterface get() = appPreferences.interfacePreferences.newInterface

@Composable
fun DiscoverMoviePage(
    preferences: UserPreferences,
    destination: Destination.DiscoveredItem,
    modifier: Modifier = Modifier,
) {
    if (preferences.newInterface) {
        DiscoverMovieScreen(preferences, destination, modifier.wholeScreen(pagePadding(destination)))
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
        DiscoverSeriesScreen(preferences, destination, modifier.wholeScreen(pagePadding(destination)))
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
        val padding = pagePadding(Destination.DiscoveredItem(person))
        DiscoverPersonScreen(person, startIndex, modifier.wholeScreen(padding))
    } else {
        DiscoverPersonPage(person = person, startIndex = startIndex, modifier = modifier)
    }
}
