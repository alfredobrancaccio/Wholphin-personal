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
import com.github.damontecres.wholphin.ui.components.ViewOptionsSquare
import com.github.damontecres.wholphin.ui.data.PlaylistSortOptions
import com.github.damontecres.wholphin.ui.data.VideoSortOptions
import com.github.damontecres.wholphin.ui.detail.CollectionFolderGeneric
import com.github.damontecres.wholphin.ui.detail.CollectionFolderMovie
import com.github.damontecres.wholphin.ui.detail.CollectionFolderPlaylist
import com.github.damontecres.wholphin.ui.detail.CollectionFolderTv
import com.github.damontecres.wholphin.ui.detail.FavoritesPage
import com.github.damontecres.wholphin.ui.detail.HomeRowGrid
import com.github.damontecres.wholphin.ui.detail.PlaylistDetails
import com.github.damontecres.wholphin.ui.detail.collection.CollectionDetails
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

// The two sides of each route are parameters for the tests, which cannot build the pages' view models

@Composable
fun CollectionRoute(
    preferences: UserPreferences,
    itemId: UUID,
    modifier: Modifier = Modifier,
    new: @Composable () -> Unit = { CollectionPage(preferences, itemId, modifier) },
    old: @Composable () -> Unit = { CollectionDetails(preferences = preferences, itemId = itemId, modifier = modifier) },
) {
    if (preferences.newInterface) new() else old()
}

@Composable
fun PlaylistRoute(
    preferences: UserPreferences,
    destination: Destination.MediaItem,
    modifier: Modifier = Modifier,
    new: @Composable () -> Unit = { PlaylistPage(preferences, destination, modifier) },
    old: @Composable () -> Unit = {
        PlaylistDetails(preferences = preferences, destination = destination, modifier = modifier)
    },
) {
    if (preferences.newInterface) new() else old()
}

/** The library of the playlists, a grid as the other libraries */
@Composable
fun PlaylistLibrary(
    preferences: UserPreferences,
    itemId: UUID,
    modifier: Modifier = Modifier,
    new: @Composable () -> Unit = {
        FilteredLibraryPage(
            preferences = preferences,
            itemId = itemId,
            usePosters = false,
            recursive = true,
            playEnabled = false,
            modifier = modifier,
            sortOptions = PlaylistSortOptions,
            defaultViewOptions = ViewOptionsSquare,
            passIndex = false,
        )
    },
    old: @Composable () -> Unit = { CollectionFolderPlaylist(preferences, itemId, true, modifier) },
) {
    if (preferences.newInterface) new() else old()
}
