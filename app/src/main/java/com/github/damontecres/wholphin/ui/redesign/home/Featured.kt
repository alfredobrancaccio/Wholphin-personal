package com.github.damontecres.wholphin.ui.redesign.home

/*
 * Which titles the top of the Home shows: films & series just added, not watched yet, with a backdrop
 */

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.github.damontecres.wholphin.data.ServerRepository
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.data.model.HomeRowConfig
import com.github.damontecres.wholphin.ui.HomeItemFields
import com.github.damontecres.wholphin.ui.launchIO
import com.github.damontecres.wholphin.util.GetItemsRequestHandler
import com.github.damontecres.wholphin.util.HomeRowLoadingState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withTimeoutOrNull
import org.jellyfin.sdk.api.client.ApiClient
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.ImageType
import org.jellyfin.sdk.model.api.ItemSortBy
import org.jellyfin.sdk.model.api.SortOrder
import org.jellyfin.sdk.model.api.request.GetItemsRequest
import timber.log.Timber
import javax.inject.Inject

internal const val FEATURED_MAX = 6

/** How far into a row titles are looked for */
private const val LOOKED_AT = 30

private val featuredTypes = listOf(BaseItemKind.MOVIE, BaseItemKind.SERIES)

internal fun isFeaturable(item: BaseItem): Boolean =
    item.type in featuredTypes && !item.played && !item.data.backdropImageTags.isNullOrEmpty()

private fun HomeRowLoadingState.isRecentlyAdded() = this is HomeRowLoadingState.Success && rowType is HomeRowConfig.RecentlyAdded

/** Whether the Home has no row to take them from */
internal fun needsFeaturedRequest(rows: List<HomeRowLoadingState>): Boolean =
    rows.none { it.isRecentlyAdded() || (it is HomeRowLoadingState.Error) }

/** From the "Recently added" rows, one library after the other, each title once */
internal fun featuredFromRows(rows: List<HomeRowLoadingState>): List<BaseItem> {
    val libraries =
        rows.filter { it.isRecentlyAdded() }.map { row ->
            val items = (row as HomeRowLoadingState.Success).items
            (0 until minOf(items.size, LOOKED_AT)).mapNotNull { items[it] }.filter(::isFeaturable)
        }
    return (0 until (libraries.maxOfOrNull { it.size } ?: 0))
        .flatMap { at -> libraries.mapNotNull { it.getOrNull(at) } }
        .distinctBy { it.id }
        .take(FEATURED_MAX)
}

private const val REQUEST_TIMEOUT_MS = 3000L

/** One request, only for a Home without "Recently added" rows */
@HiltViewModel
class FeaturedViewModel
    @Inject
    constructor(
        private val api: ApiClient,
        private val serverRepository: ServerRepository,
    ) : ViewModel() {
        private val _items = MutableStateFlow<List<BaseItem>?>(null)

        /** Null until the answer */
        val items: StateFlow<List<BaseItem>?> = _items

        private var asked = false

        fun load() {
            if (asked) return
            asked = true
            viewModelScope.launchIO {
                _items.value =
                    try {
                        withTimeoutOrNull(REQUEST_TIMEOUT_MS) { request() }.orEmpty()
                    } catch (ex: Exception) {
                        Timber.w(ex, "No featured titles")
                        emptyList()
                    }
            }
        }

        private suspend fun request(): List<BaseItem> =
            GetItemsRequestHandler
                .execute(
                    api,
                    GetItemsRequest(
                        userId = serverRepository.currentUser?.id,
                        includeItemTypes = featuredTypes,
                        recursive = true,
                        sortBy = listOf(ItemSortBy.DATE_CREATED),
                        sortOrder = listOf(SortOrder.DESCENDING),
                        isPlayed = false,
                        imageTypes = listOf(ImageType.BACKDROP),
                        fields = HomeItemFields,
                        limit = FEATURED_MAX,
                    ),
                ).content.items
                .map { BaseItem(it, false) }
                .filter(::isFeaturable)
    }
