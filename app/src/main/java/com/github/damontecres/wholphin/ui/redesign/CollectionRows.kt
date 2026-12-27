package com.github.damontecres.wholphin.ui.redesign

import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.ui.ItemRowFields
import com.github.damontecres.wholphin.util.GetItemsRequestHandler
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.jellyfin.sdk.api.client.ApiClient
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.ImageType
import org.jellyfin.sdk.model.api.ItemFields
import org.jellyfin.sdk.model.api.ItemSortBy
import org.jellyfin.sdk.model.api.LocationType
import org.jellyfin.sdk.model.api.SortOrder
import org.jellyfin.sdk.model.api.request.GetItemsRequest
import timber.log.Timber
import java.util.UUID
import javax.inject.Inject

/** How many titles of a collection its row shows, the rest is on the collection's page */
internal const val COLLECTION_ROW_LIMIT = 25

/** The contents of the collections a title is in, asked for one row at a time */
interface CollectionRows {
    /** Null until it arrives, empty if there is nothing else or it could not be loaded */
    operator fun get(collection: UUID): List<BaseItem>?

    fun request(
        collection: BaseItem,
        openTitle: UUID,
    )
}

/** Without contents: every row only opens its collection */
object NoCollectionRows : CollectionRows {
    override fun get(collection: UUID): List<BaseItem> = emptyList()

    override fun request(
        collection: BaseItem,
        openTitle: UUID,
    ) = Unit
}

/**
 * The movies & series of [collection] except the open one, in the collection's display order or by
 * premiere date: the same rule as `PlaylistCreator` for the next movie
 */
internal fun collectionRequest(
    collection: BaseItem,
    openTitle: UUID,
): GetItemsRequest {
    val sort =
        collection.data.displayOrder
            ?.let(ItemSortBy::fromNameOrNull)
            ?.takeIf { it != ItemSortBy.DEFAULT }
            ?: ItemSortBy.PREMIERE_DATE
    return GetItemsRequest(
        parentId = collection.id,
        includeItemTypes = listOf(BaseItemKind.MOVIE, BaseItemKind.SERIES),
        recursive = true,
        excludeItemIds = listOf(openTitle),
        sortBy = listOf(sort),
        sortOrder = listOf(SortOrder.ASCENDING),
        fields = ItemRowFields + ItemFields.GENRES,
        enableImageTypes = listOf(ImageType.PRIMARY, ImageType.LOGO),
        excludeLocationTypes = listOf(LocationType.VIRTUAL),
        limit = COLLECTION_ROW_LIMIT,
    )
}

@HiltViewModel
class CollectionRowsViewModel
    @Inject
    constructor(
        private val api: ApiClient,
    ) : ViewModel(),
        CollectionRows {
        private val loaded = mutableStateMapOf<UUID, List<BaseItem>>()
        private val asked = mutableSetOf<UUID>()
        private val oneAtATime = Mutex()

        override fun get(collection: UUID): List<BaseItem>? = loaded[collection]

        override fun request(
            collection: BaseItem,
            openTitle: UUID,
        ) {
            if (!asked.add(collection.id)) return
            viewModelScope.launch {
                oneAtATime.withLock {
                    try {
                        loaded[collection.id] =
                            GetItemsRequestHandler
                                .execute(api, collectionRequest(collection, openTitle))
                                .content.items
                                .filter { it.id != openTitle }
                                .map { BaseItem(it) }
                    } catch (ex: CancellationException) {
                        throw ex
                    } catch (ex: Exception) {
                        Timber.e(ex, "Error loading collection %s", collection.id)
                        loaded[collection.id] = emptyList()
                        // Asked again the next time the row appears
                        asked.remove(collection.id)
                    }
                }
            }
        }
    }

internal fun collectionRowKey(collection: BaseItem) = "collection_${collection.id}"
