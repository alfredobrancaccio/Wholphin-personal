package com.github.damontecres.wholphin.ui.redesign.library

/*
 * Wholphin-Personal redesign: which library pages DestinationContent shows, the new ones with
 * "New interface" on and the app's ones otherwise
 */

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.github.damontecres.wholphin.data.filter.DefaultFilterOptions
import com.github.damontecres.wholphin.data.filter.ItemFilterBy
import com.github.damontecres.wholphin.data.model.CollectionFolderFilter
import com.github.damontecres.wholphin.preferences.UserPreferences
import com.github.damontecres.wholphin.ui.components.ItemGrid
import com.github.damontecres.wholphin.ui.data.VideoSortOptions
import com.github.damontecres.wholphin.ui.detail.CollectionFolderGeneric
import com.github.damontecres.wholphin.ui.detail.CollectionFolderMovie
import com.github.damontecres.wholphin.ui.detail.CollectionFolderTv
import com.github.damontecres.wholphin.ui.detail.FavoritesPage
import com.github.damontecres.wholphin.ui.detail.HomeRowGrid
import com.github.damontecres.wholphin.ui.nav.Destination
import org.jellyfin.sdk.model.api.ItemSortBy
import java.util.UUID

private val UserPreferences.newInterface get() = appPreferences.interfacePreferences.newInterface

@Composable
fun MovieLibrary(
    preferences: UserPreferences,
    destination: Destination.MediaItem,
    modifier: Modifier = Modifier,
) {
    if (preferences.newInterface) {
        MovieLibraryPage(preferences, destination, modifier)
    } else {
        CollectionFolderMovie(preferences, destination, modifier)
    }
}

@Composable
fun TvLibrary(
    preferences: UserPreferences,
    destination: Destination.MediaItem,
    modifier: Modifier = Modifier,
) {
    if (preferences.newInterface) {
        TvLibraryPage(preferences, destination, modifier)
    } else {
        CollectionFolderTv(preferences, destination, modifier)
    }
}

@Composable
fun FilteredLibrary(
    preferences: UserPreferences,
    itemId: UUID,
    usePosters: Boolean,
    recursive: Boolean,
    playEnabled: Boolean,
    modifier: Modifier = Modifier,
    filter: CollectionFolderFilter = CollectionFolderFilter(),
    filterOptions: List<ItemFilterBy<*>> = DefaultFilterOptions,
    sortOptions: List<ItemSortBy> = VideoSortOptions,
) {
    if (preferences.newInterface) {
        FilteredLibraryPage(
            preferences = preferences,
            itemId = itemId,
            usePosters = usePosters,
            recursive = recursive,
            playEnabled = playEnabled,
            modifier = modifier,
            filter = filter,
            filterOptions = filterOptions,
            sortOptions = sortOptions,
        )
    } else {
        CollectionFolderGeneric(
            preferences = preferences,
            itemId = itemId,
            usePosters = usePosters,
            recursive = recursive,
            playEnabled = playEnabled,
            modifier = modifier,
            filter = filter,
            filterOptions = filterOptions,
            sortOptions = sortOptions,
        )
    }
}

@Composable
fun Favorites(
    preferences: UserPreferences,
    modifier: Modifier = Modifier,
) {
    if (preferences.newInterface) {
        FavoritesLibraryPage(preferences, modifier)
    } else {
        FavoritesPage(preferences, modifier)
    }
}

@Composable
fun MoreHomeRow(
    preferences: UserPreferences,
    destination: Destination.MoreHomeRow,
    modifier: Modifier = Modifier,
) {
    if (preferences.newInterface) {
        HomeRowLibraryPage(preferences, destination, modifier)
    } else {
        HomeRowGrid(preferences, destination, modifier)
    }
}

@Composable
fun AllItems(
    preferences: UserPreferences,
    destination: Destination.ItemGrid<*>,
    modifier: Modifier = Modifier,
) {
    if (preferences.newInterface) {
        ItemLibraryPage(preferences, destination, modifier)
    } else {
        ItemGrid(preferences, destination, modifier)
    }
}
