package com.github.damontecres.wholphin.ui.redesign.music

/*
 * Wholphin-Personal redesign: the music library. Tabs, their contents & the actions are those of
 * CollectionFolderMusic & RecommendedMusic
 */

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.data.filter.DefaultFilterOptions
import com.github.damontecres.wholphin.data.model.CollectionFolderFilter
import com.github.damontecres.wholphin.data.model.GetItemsFilter
import com.github.damontecres.wholphin.data.model.GetItemsFilterOverride
import com.github.damontecres.wholphin.data.model.HomeRowViewOptions
import com.github.damontecres.wholphin.preferences.UserPreferences
import com.github.damontecres.wholphin.ui.AspectRatio
import com.github.damontecres.wholphin.ui.Cards
import com.github.damontecres.wholphin.ui.components.LoadingPage
import com.github.damontecres.wholphin.ui.components.RecommendedViewModel
import com.github.damontecres.wholphin.ui.components.TabDetails
import com.github.damontecres.wholphin.ui.components.TabViewModel
import com.github.damontecres.wholphin.ui.components.ViewOptionsSquare
import com.github.damontecres.wholphin.ui.components.getMusicRecommendedRows
import com.github.damontecres.wholphin.ui.data.AlbumSortOptions
import com.github.damontecres.wholphin.ui.data.ArtistSortOptions
import com.github.damontecres.wholphin.ui.data.SongSortOptions
import com.github.damontecres.wholphin.ui.detail.CollectionFolderMusicViewModel
import com.github.damontecres.wholphin.ui.nav.Destination
import com.github.damontecres.wholphin.ui.redesign.PageVeil
import com.github.damontecres.wholphin.ui.redesign.home.LocalCoverOnly
import com.github.damontecres.wholphin.ui.redesign.library.GenreGrid
import com.github.damontecres.wholphin.ui.redesign.library.LibraryPageViewModel
import com.github.damontecres.wholphin.ui.redesign.library.LibraryScaffold
import com.github.damontecres.wholphin.ui.redesign.library.LibraryTabRow
import com.github.damontecres.wholphin.ui.redesign.library.folderModel
import com.github.damontecres.wholphin.ui.redesign.recommended.RecommendedScreen
import com.github.damontecres.wholphin.ui.toServerString
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.CollectionType
import org.jellyfin.sdk.model.api.ItemSortBy

private class Tab(
    val key: String,
    val filter: GetItemsFilter,
    val sortOptions: List<ItemSortBy>,
    val playEnabled: Boolean,
    val countPlural: Int,
)

private val grids =
    mapOf(
        1 to
            Tab(
                "albums",
                GetItemsFilter(includeItemTypes = listOf(BaseItemKind.MUSIC_ALBUM)),
                AlbumSortOptions,
                true,
                R.plurals.personal_music_albums,
            ),
        2 to
            Tab(
                "artists",
                GetItemsFilter(override = GetItemsFilterOverride.ARTIST),
                ArtistSortOptions,
                false,
                R.plurals.personal_music_artists,
            ),
        4 to
            Tab(
                "songs",
                GetItemsFilter(includeItemTypes = listOf(BaseItemKind.AUDIO)),
                SongSortOptions,
                true,
                R.plurals.personal_music_songs,
            ),
    )

/** Recommended, Albums, Artists, Genres & Songs */
@Composable
fun MusicLibraryPage(
    preferences: UserPreferences,
    destination: Destination.MediaItem,
    modifier: Modifier = Modifier,
    viewModel: CollectionFolderMusicViewModel =
        hiltViewModel<CollectionFolderMusicViewModel, CollectionFolderMusicViewModel.Factory>(
            creationCallback = { it.create(destination.itemId) },
        ),
) {
    val itemId = destination.itemId
    val page =
        hiltViewModel<LibraryPageViewModel, LibraryPageViewModel.Factory>(
            key = "page_${itemId.toServerString()}",
            creationCallback = { it.create(itemId) },
        )
    val tabs =
        remember {
            listOf(
                TabDetails(R.string.recommended),
                TabDetails(R.string.albums),
                TabDetails(R.string.artists),
                TabDetails(R.string.genres),
                TabDetails(R.string.songs),
            )
        }
    val tabViewModel =
        hiltViewModel<TabViewModel, TabViewModel.Factory>(
            key = "$itemId-${tabs.size}",
            creationCallback = { it.create(itemId.toString(), tabs.size) },
        )
    val selected by tabViewModel.state.collectAsState()
    val name by page.name.collectAsState()
    var showHeader by rememberSaveable { mutableStateOf(true) }
    val tab = tabs.getOrNull(selected)
    if (tab == null) {
        LoadingPage(modifier, focusEnabled = false)
        return
    }
    val content = Modifier.fillMaxSize().focusRequester(tab.contentFocusRequester)
    val model =
        grids[selected]?.let {
            folderModel(
                itemId = itemId,
                viewModelKey = "${itemId}_${it.key}",
                initialFilter = CollectionFolderFilter(filter = it.filter),
                recursive = true,
                sortOptions = it.sortOptions,
                filterOptions = DefaultFilterOptions,
                defaultViewOptions = ViewOptionsSquare,
                playEnabled = it.playEnabled,
                countPlural = it.countPlural,
                onClickItem = viewModel::onClick,
            ).copy(
                // As in the app's page: every song of the library, & the play key plays a song only
                playAll = viewModel::onClickPlayAll,
                playItem = viewModel::onClickPlayRemoteButton,
            )
        }
    LibraryScaffold(
        preferences = preferences,
        title = name,
        section = true,
        model = model,
        modifier = modifier,
        tabs = { LibraryTabRow(tabs, selected, tabViewModel::updateSelectedTabIndex) },
        emptyFocus = tab.tabFocusRequester,
        headerVisible = showHeader,
        veil = if (selected == 0) PageVeil.Home else PageVeil.Page,
    ) {
        if (selected == 0) {
            val recommended =
                hiltViewModel<RecommendedViewModel, RecommendedViewModel.Factory>(
                    creationCallback = {
                        it.create(
                            parentId = itemId,
                            suggestionsType = BaseItemKind.MUSIC_ALBUM,
                            recommendedRows = getMusicRecommendedRows(itemId),
                            viewOptions =
                                HomeRowViewOptions(
                                    aspectRatio = AspectRatio.SQUARE,
                                    heightDp = Cards.HEIGHT_EPISODE,
                                    // The top of the page tells the focused album
                                    showTitles = false,
                                ),
                        )
                    },
                )
            CompositionLocalProvider(LocalCoverOnly provides true) {
                RecommendedScreen(
                    preferences = preferences,
                    viewModel = recommended,
                    onFocusPosition = { showHeader = it.row < 1 },
                    modifier = content,
                )
            }
        } else if (selected == 3) {
            LaunchedEffect(Unit) { showHeader = true }
            GenreGrid(
                itemId = itemId,
                includeItemTypes = listOf(BaseItemKind.MUSIC_ALBUM),
                collectionType = CollectionType.MUSIC,
                modifier = content,
            )
        }
    }
}
