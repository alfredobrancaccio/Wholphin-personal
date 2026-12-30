package com.github.damontecres.wholphin.ui.redesign.photos

/*
 * Wholphin-Personal redesign: the photo & home video libraries & their albums. It is the library page,
 * on the same view model as the app's one
 */

import com.github.damontecres.wholphin.ui.redesign.NEW_INTERFACE
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.data.filter.DefaultFilterOptions
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.data.model.CollectionFolderFilter
import com.github.damontecres.wholphin.preferences.UserPreferences
import com.github.damontecres.wholphin.ui.components.CollectionFolderState
import com.github.damontecres.wholphin.ui.components.CollectionFolderViewActions
import com.github.damontecres.wholphin.ui.components.CollectionFolderViewModel
import com.github.damontecres.wholphin.ui.components.ContextMenuUtils
import com.github.damontecres.wholphin.ui.components.ViewOptionsWide
import com.github.damontecres.wholphin.ui.data.VideoSortOptions
import com.github.damontecres.wholphin.ui.detail.CollectionFolderPhotoAlbum
import com.github.damontecres.wholphin.ui.launchIO
import com.github.damontecres.wholphin.ui.nav.Destination
import com.github.damontecres.wholphin.ui.onMain
import com.github.damontecres.wholphin.ui.redesign.library.LibraryScaffold
import com.github.damontecres.wholphin.ui.redesign.library.ShowContextMenu
import com.github.damontecres.wholphin.ui.redesign.library.folderModel
import com.github.damontecres.wholphin.ui.toServerString
import com.github.damontecres.wholphin.util.BlockingList
import com.github.damontecres.wholphin.util.DataLoadingState
import com.github.damontecres.wholphin.util.ExceptionHandler
import org.jellyfin.sdk.model.api.BaseItemKind
import java.util.UUID
import kotlin.random.Random

/** The new page with "New interface" on, the app's one otherwise */
@Composable
fun PhotoAlbum(
    preferences: UserPreferences,
    itemId: UUID,
    recursive: Boolean,
    modifier: Modifier = Modifier,
) {
    if (NEW_INTERFACE) {
        PhotoAlbumPage(preferences, itemId, recursive, modifier)
    } else {
        CollectionFolderPhotoAlbum(preferences, itemId, recursive, modifier)
    }
}

/** Where the grid's titles lead */
internal class PhotoDestinations(
    private val albumId: UUID,
    private val recursive: Boolean,
    private val state: () -> CollectionFolderState,
) {
    private fun slideshow(
        parentId: UUID,
        index: Int,
        recursive: Boolean,
        start: Boolean,
        startId: UUID? = null,
        shuffle: Boolean = false,
    ) = Destination.Slideshow(
        parentId = parentId,
        index = index,
        filter = CollectionFolderFilter(filter = state().filter),
        sortAndDirection = state().sortAndDirection,
        recursive = recursive,
        startSlideshow = start,
        startId = startId,
        shuffle = shuffle,
    )

    /** A photo opens full screen, on that very photo */
    fun open(
        index: Int,
        item: BaseItem,
    ): Destination =
        if (item.type == BaseItemKind.PHOTO) {
            slideshow(albumId, index, recursive, start = false, startId = item.id)
        } else {
            item.destination(index)
        }

    /** The play key */
    fun play(
        index: Int,
        item: BaseItem,
    ): Destination =
        when (item.type) {
            // From its first photo: the place of the album in this grid says nothing about its own
            BaseItemKind.PHOTO_ALBUM -> slideshow(item.id, 0, recursive = true, start = true)

            BaseItemKind.PHOTO -> slideshow(albumId, index, recursive, start = true, startId = item.id)

            else -> Destination.Playback(item)
        }

    /** "Play all" & "Shuffle": an album is a slideshow, a library plays as in the app */
    fun playAll(shuffle: Boolean): Destination {
        val state = state()
        val item = (state.item as? DataLoadingState.Success)?.data
        return if (item?.type == BaseItemKind.PHOTO_ALBUM) {
            slideshow(albumId, 0, recursive = true, start = true, shuffle = shuffle)
        } else {
            Destination.PlaybackList(
                itemId = albumId,
                startIndex = 0,
                shuffle = shuffle,
                recursive = recursive,
                sortAndDirection = state.sortAndDirection,
                filter = state.filter,
            )
        }
    }
}

@Composable
internal fun PhotoAlbumPage(
    preferences: UserPreferences,
    itemId: UUID,
    recursive: Boolean,
    modifier: Modifier = Modifier,
    viewModel: CollectionFolderViewModel =
        hiltViewModel<CollectionFolderViewModel, CollectionFolderViewModel.Factory>(key = itemId.toServerString()) {
            it.create(
                itemId = itemId.toServerString(),
                initialSortAndDirection = null,
                recursive = recursive,
                collectionFilter = CollectionFolderFilter(),
                useSeriesForPrimary = false,
                defaultViewOptions = ViewOptionsWide,
            )
        },
    menu: @Composable (ContextMenuUtils) -> Unit = ShowContextMenu,
) {
    val scope = rememberCoroutineScope()
    val destinations = remember(viewModel) { PhotoDestinations(itemId, recursive) { viewModel.state.value } }
    val actions =
        remember(viewModel) {
            object : CollectionFolderViewActions by viewModel {
                // The app's "Surprise me" would open the wrong photo of an album
                override fun onClickRandom() {
                    scope.launchIO(ExceptionHandler(autoToast = true)) {
                        val items = (viewModel.state.value.items as? DataLoadingState.Success)?.data
                        if (items.isNullOrEmpty()) return@launchIO
                        val index = Random.nextInt(items.size)

                        @Suppress("UNCHECKED_CAST")
                        val item = (items as? BlockingList<BaseItem?>)?.getBlocking(index) ?: items[index]
                        if (item != null) onMain { viewModel.navigateTo(destinations.open(index, item)) }
                    }
                }
            }
        }
    val model =
        folderModel(
            itemId = itemId,
            initialFilter = CollectionFolderFilter(),
            recursive = recursive,
            sortOptions = VideoSortOptions,
            filterOptions = DefaultFilterOptions,
            playEnabled = true,
            defaultViewOptions = ViewOptionsWide,
            onClickItem = { index, item -> viewModel.navigateTo(destinations.open(index, item)) },
            viewModel = viewModel,
        ).copy(
            actions = actions,
            playAll = { viewModel.navigateTo(destinations.playAll(it)) },
            playItem = { index, item -> viewModel.navigateTo(destinations.play(index, item)) },
        )
    val item = (model.state.item as? DataLoadingState.Success)?.data
    LibraryScaffold(
        preferences = preferences,
        title =
            item?.name
                ?: item?.data?.collectionType?.name
                ?: stringResource(R.string.collection).takeIf { model.state.item is DataLoadingState.Success },
        model = model,
        modifier = modifier,
        // A library of the menu, not an album nor a folder inside one
        section = item != null && item.type != BaseItemKind.FOLDER && item.type != BaseItemKind.PHOTO_ALBUM,
        menu = menu,
    )
}
