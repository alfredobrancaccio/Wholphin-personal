package com.github.damontecres.wholphin.ui.redesign.library

/*
 * Wholphin-Personal redesign: what a library page shows & does. It comes from the same view models as
 * the app's pages, so data, filters, order and view options are theirs. See personal/docs/app-ui/fase5.md
 */

import androidx.annotation.PluralsRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.focus.FocusRequester
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.data.filter.DefaultFilterOptions
import com.github.damontecres.wholphin.data.filter.ItemFilterBy
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.data.model.CollectionFolderFilter
import com.github.damontecres.wholphin.data.model.GetItemsFilter
import com.github.damontecres.wholphin.ui.components.CollectionFolderState
import com.github.damontecres.wholphin.ui.components.CollectionFolderViewActions
import com.github.damontecres.wholphin.ui.components.CollectionFolderViewModel
import com.github.damontecres.wholphin.ui.components.ContextMenuProvider
import com.github.damontecres.wholphin.ui.components.ViewOptions
import com.github.damontecres.wholphin.ui.toServerString
import org.jellyfin.sdk.model.api.ItemSortBy
import java.util.UUID

/** One grid of a library, with its filters, order & view options */
data class LibraryModel(
    /** Tells the grids of a page apart, such as its tabs */
    val key: String,
    val state: CollectionFolderState,
    val actions: CollectionFolderViewActions,
    val provider: ContextMenuProvider,
    /** What "play all" plays */
    val itemId: String,
    val recursive: Boolean,
    val sortOptions: List<ItemSortBy>,
    val filterOptions: List<ItemFilterBy<*>>,
    val playEnabled: Boolean,
    val defaultViewOptions: ViewOptions,
    val savedPosition: Int,
    val onPosition: (Int) -> Unit,
    val onClickItem: (Int, BaseItem) -> Unit,
    /** How the titles are counted in the state line, such as "%d movies" */
    @param:PluralsRes val countPlural: Int = R.plurals.personal_count_items,
    /** The filters which define the page, such as the genre it shows: resetting goes back to them */
    val baseFilter: GetItemsFilter = GetItemsFilter(),
    /** In place of playing everything in order */
    val playAll: ((shuffle: Boolean) -> Unit)? = null,
    /** In place of the play key on an item */
    val playItem: ((Int, BaseItem) -> Unit)? = null,
    /** In place of the app's menu of an item */
    val longClick: ((Int, BaseItem) -> Unit)? = null,
    /** In place of the app's list layout, when the view options ask for a list */
    val list: (@Composable (LibraryListContent) -> Unit)? = null,
)

/** What a list of its own needs from the page */
data class LibraryListContent(
    val items: List<BaseItem?>,
    /** The focused item, to be read only where it is shown: rows are not composed when it moves */
    val position: () -> Int,
    val focusRequester: FocusRequester,
    val onClick: (Int, BaseItem) -> Unit,
    val onLongClick: (Int, BaseItem) -> Unit,
    val onPlay: (Int, BaseItem) -> Unit,
    val onPosition: (columns: Int, position: Int) -> Unit,
)

/** The filters without what the user chose */
@Suppress("UNCHECKED_CAST")
internal fun LibraryModel.clearedFilter(): GetItemsFilter =
    filterOptions.fold(state.filter) { filter, option ->
        option as ItemFilterBy<Any>
        option.set(option.get(baseFilter), filter)
    }

internal fun LibraryModel.hasChosenFilters(): Boolean = clearedFilter() != state.filter

/** A [LibraryModel] on the view model of the app's library pages, with the same key & arguments */
@Composable
fun folderModel(
    itemId: UUID,
    initialFilter: CollectionFolderFilter,
    recursive: Boolean,
    sortOptions: List<ItemSortBy>,
    playEnabled: Boolean,
    defaultViewOptions: ViewOptions,
    onClickItem: (Int, BaseItem) -> Unit,
    filterOptions: List<ItemFilterBy<*>> = DefaultFilterOptions,
    viewModelKey: String = itemId.toServerString(),
    @PluralsRes countPlural: Int = R.plurals.personal_count_items,
    viewModel: CollectionFolderViewModel =
        hiltViewModel<CollectionFolderViewModel, CollectionFolderViewModel.Factory>(key = viewModelKey) {
            it.create(
                itemId = itemId.toServerString(),
                initialSortAndDirection = null,
                recursive = recursive,
                collectionFilter = initialFilter,
                useSeriesForPrimary = true,
                defaultViewOptions = defaultViewOptions,
            )
        },
): LibraryModel {
    val state by viewModel.state.collectAsState()
    LifecycleResumeEffect(viewModel) {
        viewModel.onResumePage()
        onPauseOrDispose {
            viewModel.release()
        }
    }
    // Read when the model is built: the grid keeps its own position afterwards
    val savedPosition = remember(viewModel) { viewModel.position }
    return LibraryModel(
        key = viewModelKey,
        state = state,
        actions = viewModel,
        provider = viewModel,
        itemId = itemId.toServerString(),
        recursive = recursive,
        sortOptions = sortOptions,
        filterOptions = filterOptions,
        playEnabled = playEnabled,
        defaultViewOptions = defaultViewOptions,
        savedPosition = savedPosition,
        onPosition = { viewModel.position = it },
        onClickItem = onClickItem,
        countPlural = countPlural,
        baseFilter = initialFilter.filter,
    )
}
