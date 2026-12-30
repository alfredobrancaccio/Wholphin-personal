package com.github.damontecres.wholphin.ui.nav

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.data.filter.DefaultForGenresFilterOptions
import com.github.damontecres.wholphin.data.filter.DefaultForStudiosFilterOptions
import com.github.damontecres.wholphin.data.model.SeerrItemType
import com.github.damontecres.wholphin.preferences.PlayerBackend
import com.github.damontecres.wholphin.preferences.UserPreferences
import com.github.damontecres.wholphin.ui.data.MovieSortOptions
import com.github.damontecres.wholphin.ui.data.rememberSortOptions
import com.github.damontecres.wholphin.ui.detail.CollectionFolderLiveTv
import com.github.damontecres.wholphin.ui.detail.CollectionFolderMusic
import com.github.damontecres.wholphin.ui.detail.CollectionFolderRecordings
import com.github.damontecres.wholphin.ui.detail.DebugPage
import com.github.damontecres.wholphin.ui.detail.episode.EpisodeDetails
import com.github.damontecres.wholphin.ui.detail.music.AlbumDetailsPage
import com.github.damontecres.wholphin.ui.detail.music.ArtistDetailsPage
import com.github.damontecres.wholphin.ui.detail.music.NowPlayingPage
import com.github.damontecres.wholphin.ui.detail.music.SongDetailsPage
import com.github.damontecres.wholphin.ui.redesign.homesettings.HomeSettingsRoute
import com.github.damontecres.wholphin.ui.playback.PlayExternalPage
import com.github.damontecres.wholphin.ui.playback.PlaybackPage
import com.github.damontecres.wholphin.ui.redesign.InSeriesPage
import com.github.damontecres.wholphin.ui.redesign.music.AlbumPage
import com.github.damontecres.wholphin.ui.redesign.music.ArtistPage
import com.github.damontecres.wholphin.ui.redesign.music.MusicLibraryPage
import com.github.damontecres.wholphin.ui.redesign.music.NowPlayingScreen
import com.github.damontecres.wholphin.ui.redesign.music.SongPage
import com.github.damontecres.wholphin.ui.redesign.MoviePage
import com.github.damontecres.wholphin.ui.redesign.SeriesEpisodesPage
import com.github.damontecres.wholphin.ui.redesign.SeriesPage
import com.github.damontecres.wholphin.ui.redesign.dialogs.PanelWindowsFor
import com.github.damontecres.wholphin.ui.redesign.discover.DiscoverMainPage
import com.github.damontecres.wholphin.ui.redesign.discover.DiscoverMorePage
import com.github.damontecres.wholphin.ui.redesign.discover.DiscoverMoviePage
import com.github.damontecres.wholphin.ui.redesign.discover.DiscoverPeoplePage
import com.github.damontecres.wholphin.ui.redesign.discover.DiscoverSeriesPage
import com.github.damontecres.wholphin.ui.redesign.home.HomeRoute
import com.github.damontecres.wholphin.ui.redesign.library.AllItems
import com.github.damontecres.wholphin.ui.redesign.library.CollectionRoute
import com.github.damontecres.wholphin.ui.redesign.library.Favorites
import com.github.damontecres.wholphin.ui.redesign.library.FilteredLibrary
import com.github.damontecres.wholphin.ui.redesign.library.MoreHomeRow
import com.github.damontecres.wholphin.ui.redesign.library.MovieLibrary
import com.github.damontecres.wholphin.ui.redesign.library.PlaylistLibrary
import com.github.damontecres.wholphin.ui.redesign.library.PlaylistRoute
import com.github.damontecres.wholphin.ui.redesign.library.TvLibrary
import com.github.damontecres.wholphin.ui.redesign.person.PersonRoute
import com.github.damontecres.wholphin.ui.redesign.search.SearchRoute
import com.github.damontecres.wholphin.ui.redesign.settings.LicenseRoute
import com.github.damontecres.wholphin.ui.redesign.settings.SettingsRoute
import com.github.damontecres.wholphin.ui.setup.InstallUpdatePage
import com.github.damontecres.wholphin.ui.redesign.photos.PhotoAlbum
import com.github.damontecres.wholphin.ui.redesign.photos.PhotoFromElsewhere
import com.github.damontecres.wholphin.ui.redesign.photos.PhotoSlideshow
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.CollectionType
import timber.log.Timber

/**
 * Chose the page for the [Destination]
 */
@Composable
fun DestinationContent(
    destination: Destination,
    preferences: UserPreferences,
    onClearBackdrop: () -> Unit,
    modifier: Modifier = Modifier,
) = PanelWindowsFor(destination) {
    // Wholphin-Personal: music, live TV, photos & the player keep their windows
    DestinationPage(destination, preferences, onClearBackdrop, modifier)
}

@Composable
private fun DestinationPage(
    destination: Destination,
    preferences: UserPreferences,
    onClearBackdrop: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (destination.fullScreen) {
        LaunchedEffect(Unit) { onClearBackdrop.invoke() }
    }
    when (destination) {
        is Destination.Home -> {
            HomeRoute(
                preferences = preferences,
                modifier = modifier,
            )
        }

        is Destination.HomeSettings -> {
            HomeSettingsRoute(preferences, onClearBackdrop, modifier)
        }

        is Destination.Playback -> {
            val backend =
                destination.backend ?: preferences.appPreferences.playbackPreferences.playerBackend
            if (backend == PlayerBackend.EXTERNAL_PLAYER) {
                PlayExternalPage(
                    preferences = preferences,
                    destination = destination,
                    modifier = modifier,
                )
            } else {
                PlaybackPage(
                    preferences = preferences,
                    destination = destination,
                    modifier = modifier,
                )
            }
        }

        is Destination.PlaybackList -> {
            if (preferences.appPreferences.playbackPreferences.playerBackend == PlayerBackend.EXTERNAL_PLAYER) {
                PlayExternalPage(
                    preferences = preferences,
                    destination = destination,
                    modifier = modifier,
                )
            } else {
                PlaybackPage(
                    preferences = preferences,
                    destination = destination,
                    modifier = modifier,
                )
            }
        }

        is Destination.Settings,
        is Destination.SubtitleSettings,
        Destination.CardSettings,
        Destination.FeaturedSettings,
        Destination.UserAppPreferences,
        -> {
            SettingsRoute(
                preferences = preferences,
                destination = destination,
                onClearBackdrop = onClearBackdrop,
                modifier = modifier,
            )
        }

        is Destination.SeriesOverview -> {
            SeriesEpisodesPage(
                preferences,
                destination,
                modifier,
            )
        }

        is Destination.MediaItem -> {
            when (destination.type) {
                BaseItemKind.SERIES -> {
                    SeriesPage(
                        preferences,
                        destination,
                        modifier,
                    )
                }

                BaseItemKind.MOVIE -> {
                    MoviePage(
                        preferences,
                        destination,
                        modifier,
                    )
                }

                BaseItemKind.VIDEO,
                BaseItemKind.MUSIC_VIDEO,
                -> {
                    // TODO Use VideoDetails
                    MoviePage(
                        preferences,
                        destination,
                        modifier,
                    )
                }

                BaseItemKind.EPISODE -> {
                    InSeriesPage(preferences, destination, modifier) {
                        EpisodeDetails(
                            preferences,
                            destination,
                            modifier,
                        )
                    }
                }

                BaseItemKind.BOX_SET -> {
                    LaunchedEffect(Unit) { onClearBackdrop.invoke() }
                    CollectionRoute(
                        preferences = preferences,
                        itemId = destination.itemId,
                        modifier = modifier,
                    )
                }

                BaseItemKind.PLAYLIST -> {
                    LaunchedEffect(Unit) { onClearBackdrop.invoke() }
                    PlaylistRoute(
                        preferences = preferences,
                        destination = destination,
                        modifier = modifier,
                    )
                }

                BaseItemKind.COLLECTION_FOLDER -> {
                    LaunchedEffect(Unit) { onClearBackdrop.invoke() }
                    CollectionFolder(
                        preferences = preferences,
                        destination = destination,
                        collectionType = destination.collectionType,
                        usePostersOverride = null,
                        recursiveOverride = null,
                        modifier = modifier,
                    )
                }

                BaseItemKind.FOLDER -> {
                    LaunchedEffect(Unit) { onClearBackdrop.invoke() }
                    CollectionFolder(
                        preferences = preferences,
                        destination = destination,
                        collectionType = destination.collectionType,
                        usePostersOverride = true,
                        recursiveOverride = null,
                        modifier = modifier,
                    )
                }

                BaseItemKind.USER_VIEW -> {
                    LaunchedEffect(Unit) { onClearBackdrop.invoke() }
                    CollectionFolder(
                        preferences = preferences,
                        destination = destination,
                        collectionType = destination.collectionType,
                        usePostersOverride = null,
                        recursiveOverride = true,
                        modifier = modifier,
                    )
                }

                BaseItemKind.PERSON -> {
                    LaunchedEffect(Unit) { onClearBackdrop.invoke() }
                    PersonRoute(
                        preferences,
                        destination,
                        modifier,
                    )
                }

                BaseItemKind.PHOTO_ALBUM -> {
                    LaunchedEffect(Unit) { onClearBackdrop.invoke() }
                    PhotoAlbum(
                        preferences = preferences,
                        itemId = destination.itemId,
                        recursive = false,
                        modifier = modifier,
                    )
                }

                BaseItemKind.MUSIC_ALBUM -> {
                    LaunchedEffect(Unit) { onClearBackdrop.invoke() }
                    if (preferences.appPreferences.interfacePreferences.newInterface) {
                        AlbumPage(preferences, destination.itemId, modifier, destination.initialSongId)
                    } else {
                        AlbumDetailsPage(
                            preferences = preferences,
                            itemId = destination.itemId,
                            initialSongId = destination.initialSongId,
                            modifier = modifier,
                        )
                    }
                }

                BaseItemKind.MUSIC_ARTIST -> {
                    LaunchedEffect(Unit) { onClearBackdrop.invoke() }
                    if (preferences.appPreferences.interfacePreferences.newInterface) {
                        ArtistPage(preferences, destination.itemId, modifier)
                    } else {
                        ArtistDetailsPage(
                            preferences = preferences,
                            itemId = destination.itemId,
                            modifier = modifier,
                        )
                    }
                }

                BaseItemKind.AUDIO -> {
                    LaunchedEffect(Unit) { onClearBackdrop.invoke() }
                    if (preferences.appPreferences.interfacePreferences.newInterface) {
                        SongPage(preferences, destination.itemId, modifier)
                    } else {
                        SongDetailsPage(
                            preferences = preferences,
                            itemId = destination.itemId,
                            modifier = modifier,
                        )
                    }
                }

                // Wholphin-Personal: in the page of its series
                BaseItemKind.SEASON -> {
                    InSeriesPage(preferences, destination, modifier) { UnsupportedItem(destination, modifier) }
                }

                // Wholphin-Personal: from the home, the search or "Go to"
                BaseItemKind.PHOTO -> {
                    if (preferences.appPreferences.interfacePreferences.newInterface) {
                        LaunchedEffect(Unit) { onClearBackdrop.invoke() }
                        PhotoFromElsewhere(destination.itemId, modifier)
                    } else {
                        UnsupportedItem(destination, modifier)
                    }
                }

                else -> {
                    UnsupportedItem(destination, modifier)
                }
            }
        }

        is Destination.FilteredCollection -> {
            LaunchedEffect(Unit) { onClearBackdrop.invoke() }
            FilteredLibrary(
                preferences = preferences,
                itemId = destination.itemId,
                filter = destination.filter,
                recursive = destination.recursive,
                usePosters = true,
                playEnabled = true, // TODO only genres use this currently, so might need to change in future
                filterOptions =
                    when (destination.parentType) {
                        BaseItemKind.GENRE -> DefaultForGenresFilterOptions
                        BaseItemKind.STUDIO -> DefaultForStudiosFilterOptions
                        else -> throw IllegalArgumentException("Unsupported parentType ${destination.parentType}")
                    },
                sortOptions = rememberSortOptions(destination.collectionType),
                modifier = modifier,
            )
        }

        is Destination.MoreHomeRow -> {
            LaunchedEffect(Unit) { onClearBackdrop.invoke() }
            MoreHomeRow(
                preferences = preferences,
                destination = destination,
                modifier = modifier,
            )
        }

        is Destination.Recordings -> {
            LaunchedEffect(Unit) { onClearBackdrop.invoke() }
            CollectionFolderRecordings(
                preferences,
                destination.itemId,
                false,
                modifier,
            )
        }

        is Destination.ItemGrid<*> -> {
            LaunchedEffect(Unit) { onClearBackdrop.invoke() }
            AllItems(
                preferences,
                destination,
                modifier,
            )
        }

        is Destination.Slideshow -> {
            // Wholphin-Personal
            PhotoSlideshow(preferences, destination, modifier)
        }

        Destination.Favorites -> {
            LaunchedEffect(Unit) { onClearBackdrop.invoke() }
            Favorites(
                preferences = preferences,
                modifier = modifier,
            )
        }

        Destination.NowPlaying -> {
            if (preferences.appPreferences.interfacePreferences.newInterface) {
                NowPlayingScreen(modifier)
            } else {
                NowPlayingPage(modifier)
            }
        }

        Destination.UpdateApp -> {
            InstallUpdatePage(preferences, modifier)
        }

        Destination.License -> {
            LicenseRoute(modifier)
        }

        is Destination.Search -> {
            LaunchedEffect(Unit) { onClearBackdrop.invoke() }
            SearchRoute(
                initialQuery = destination.query,
                userPreferences = preferences,
                modifier = modifier,
            )
        }

        Destination.Debug -> {
            DebugPage(preferences, modifier)
        }

        Destination.Discover -> {
            LaunchedEffect(Unit) { onClearBackdrop.invoke() }
            DiscoverMainPage(
                preferences = preferences,
                modifier = modifier,
            )
        }

        is Destination.DiscoveredItem -> {
            when (destination.item.type) {
                SeerrItemType.MOVIE -> {
                    DiscoverMoviePage(
                        preferences = preferences,
                        destination = destination,
                        modifier = modifier,
                    )
                }

                SeerrItemType.TV -> {
                    DiscoverSeriesPage(
                        preferences = preferences,
                        destination = destination,
                        modifier = modifier,
                    )
                }

                SeerrItemType.PERSON -> {
                    LaunchedEffect(Unit) { onClearBackdrop.invoke() }
                    DiscoverPeoplePage(
                        preferences = preferences,
                        person = destination.item,
                        startIndex = destination.startIndex,
                        modifier = modifier,
                    )
                }

                SeerrItemType.UNKNOWN -> {
                    Text(
                        text = "Unknown discover type",
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }

        is Destination.DiscoverMoreResult -> {
            LaunchedEffect(Unit) { onClearBackdrop.invoke() }
            DiscoverMorePage(
                preferences = preferences,
                destination = destination,
                modifier = modifier,
            )
        }
    }
}

@Composable
fun CollectionFolder(
    preferences: UserPreferences,
    destination: Destination.MediaItem,
    collectionType: CollectionType?,
    usePostersOverride: Boolean?,
    recursiveOverride: Boolean?,
    modifier: Modifier = Modifier,
) {
    when (collectionType) {
        CollectionType.TVSHOWS -> {
            TvLibrary(
                preferences,
                destination,
                modifier,
            )
        }

        CollectionType.MOVIES -> {
            MovieLibrary(
                preferences,
                destination,
                modifier,
            )
        }

        CollectionType.BOXSETS -> {
            FilteredLibrary(
                preferences = preferences,
                itemId = destination.itemId,
                usePosters = true,
                recursive = false,
                playEnabled = false,
                modifier = modifier,
                sortOptions = MovieSortOptions,
            )
        }

        CollectionType.PLAYLISTS -> {
            PlaylistLibrary(
                preferences,
                destination.itemId,
                modifier,
            )
        }

        CollectionType.LIVETV -> {
            CollectionFolderLiveTv(
                preferences = preferences,
                destination = destination,
                modifier = modifier,
            )
        }

        CollectionType.MUSIC -> {
            if (preferences.appPreferences.interfacePreferences.newInterface) {
                MusicLibraryPage(preferences, destination, modifier)
            } else {
                CollectionFolderMusic(
                    preferences,
                    destination,
                    modifier,
                )
            }
        }

        CollectionType.HOMEVIDEOS,
        CollectionType.PHOTOS,
        -> {
            PhotoAlbum(
                preferences = preferences,
                itemId = destination.itemId,
                recursive = recursiveOverride ?: false,
                modifier = modifier,
            )
        }

        CollectionType.MUSICVIDEOS,
        CollectionType.BOOKS,
        -> {
            FilteredLibrary(
                preferences,
                destination.itemId,
                usePosters = usePostersOverride ?: false,
                recursive = recursiveOverride ?: false,
                playEnabled = true,
                modifier = modifier,
            )
        }

        CollectionType.FOLDERS,
        CollectionType.TRAILERS,
        CollectionType.UNKNOWN,
        null,
        -> {
            FilteredLibrary(
                preferences,
                destination.itemId,
                usePosters = usePostersOverride ?: false,
                recursive = recursiveOverride ?: false,
                playEnabled = false,
                modifier = modifier,
            )
        }
    }
}

@Composable
private fun UnsupportedItem(
    destination: Destination.MediaItem,
    modifier: Modifier,
) {
    Timber.w("Unsupported item type: ${destination.type}")
    Text("Unsupported item type: ${destination.type}", modifier)
}
