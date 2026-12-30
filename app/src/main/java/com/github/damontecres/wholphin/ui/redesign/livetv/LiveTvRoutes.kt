package com.github.damontecres.wholphin.ui.redesign.livetv

/*
 * Wholphin-Personal redesign: the original pages or the new ones, by the "New interface" setting
 */

import com.github.damontecres.wholphin.ui.redesign.NEW_INTERFACE
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.github.damontecres.wholphin.preferences.UserPreferences
import com.github.damontecres.wholphin.ui.data.MovieSortOptions
import com.github.damontecres.wholphin.ui.detail.CollectionFolderLiveTv
import com.github.damontecres.wholphin.ui.detail.CollectionFolderRecordings
import com.github.damontecres.wholphin.ui.nav.Destination
import com.github.damontecres.wholphin.ui.redesign.library.FilteredLibraryPage
import java.util.UUID

private val UserPreferences.newInterface get() = NEW_INTERFACE

@Composable
fun LiveTvRoute(
    preferences: UserPreferences,
    destination: Destination.MediaItem,
    modifier: Modifier = Modifier,
) {
    if (preferences.newInterface) {
        LiveTvPage(preferences, destination, modifier)
    } else {
        CollectionFolderLiveTv(preferences = preferences, destination = destination, modifier = modifier)
    }
}

@Composable
fun RecordingsRoute(
    preferences: UserPreferences,
    itemId: UUID,
    modifier: Modifier = Modifier,
) {
    if (preferences.newInterface) {
        FilteredLibraryPage(
            preferences = preferences,
            itemId = itemId,
            usePosters = true,
            recursive = false,
            playEnabled = false,
            modifier = modifier,
            sortOptions = MovieSortOptions,
            passIndex = false,
        )
    } else {
        CollectionFolderRecordings(preferences, itemId, false, modifier)
    }
}
