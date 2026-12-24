package com.github.damontecres.wholphin.ui.redesign.search

/*
 * Wholphin-Personal redesign: the series found through their episodes. SearchViewModel does not have
 * them in its results, so the actions of their context menu are here
 */

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.services.FavoriteWatchManager
import com.github.damontecres.wholphin.services.MediaManagementService
import com.github.damontecres.wholphin.services.deleteItem
import com.github.damontecres.wholphin.ui.components.ContextMenuProvider
import com.github.damontecres.wholphin.ui.launchIO
import com.github.damontecres.wholphin.util.ExceptionHandler
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import org.jellyfin.sdk.api.client.ApiClient
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class SearchSeriesViewModel
    @Inject
    constructor(
        @param:ApplicationContext private val context: Context,
        api: ApiClient,
        private val favoriteWatchManager: FavoriteWatchManager,
        private val mediaManagementService: MediaManagementService,
    ) : ViewModel() {
        val resolver = SeriesResolver(apiItemFetcher(api))

        /** The context menu of the page: [results] for the items of the search, this for the others */
        fun menuProvider(results: ContextMenuProvider): ContextMenuProvider =
            object : ContextMenuProvider by results {
                override fun setWatched(
                    position: Int,
                    itemId: UUID,
                    played: Boolean,
                ) {
                    // A position in the results: theirs. Else it is a series found through an episode
                    if (position >= 0) return results.setWatched(position, itemId, played)
                    viewModelScope.launchIO(ExceptionHandler(autoToast = true)) {
                        favoriteWatchManager.setWatched(itemId, played)
                        resolver.refresh(itemId)
                    }
                }

                override fun setFavorite(
                    position: Int,
                    itemId: UUID,
                    favorite: Boolean,
                ) {
                    if (position >= 0) return results.setFavorite(position, itemId, favorite)
                    viewModelScope.launchIO(ExceptionHandler(autoToast = true)) {
                        favoriteWatchManager.setFavorite(itemId, favorite)
                        resolver.refresh(itemId)
                    }
                }

                override fun deleteItem(
                    index: Int,
                    item: BaseItem,
                ) {
                    if (index >= 0) return results.deleteItem(index, item)
                    deleteItem(context, mediaManagementService, item) { resolver.remove(item.id) }
                }
            }
    }
