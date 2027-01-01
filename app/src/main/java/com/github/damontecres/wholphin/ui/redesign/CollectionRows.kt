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
import org.jellyfin.sdk.model.api.LocationType
import org.jellyfin.sdk.model.api.request.GetItemsRequest
import timber.log.Timber
import java.util.UUID
import javax.inject.Inject

/** How many titles of a collection its row shows, the rest is on the collection's page */
internal const val COLLECTION_ROW_LIMIT = 25

/**
 * What the row of a collection shows
 *
 * @param more the collection has something else than [items] & the open title, so the row ends with
 * "View more"
 * @param size how many elements the collection has besides the open title, null if it could not be loaded
 */
data class CollectionContents(
    val items: List<BaseItem>,
    val more: Boolean,
    val size: Int?,
)

/** The contents of the collections a title is in */
interface CollectionRows {
    /** Null until it arrives */
    operator fun get(collection: UUID): CollectionContents?

    fun request(
        collection: BaseItem,
        openTitle: UUID,
    )
}

/**
 * The collections which have a row, smallest first: none until all of them are known, so no row moves
 * or goes away once it is shown. Without anything besides the open title there is no row
 */
internal fun CollectionRows.arranged(collections: List<BaseItem>): List<BaseItem> {
    val known = collections.map { it to (get(it.id) ?: return emptyList()) }
    return known
        .filter { (_, contents) -> contents.size != 0 }
        // Stable: equal ones stay in the server's order, what could not be loaded goes last
        .sortedBy { (_, contents) -> contents.size ?: Int.MAX_VALUE }
        .map { it.first }
}

private val NotLoaded = CollectionContents(emptyList(), more = true, size = null)

/** Without contents: every row only opens its collection */
object NoCollectionRows : CollectionRows {
    override fun get(collection: UUID): CollectionContents = NotLoaded

    override fun request(
        collection: BaseItem,
        openTitle: UUID,
    ) = Unit
}

/**
 * The movies & series of [collection] except the open one. Not recursive & without a sort: the server
 * answers in the collection's own order, whichever its display order is
 */
internal fun collectionRequest(
    collection: BaseItem,
    openTitle: UUID,
): GetItemsRequest =
    GetItemsRequest(
        parentId = collection.id,
        includeItemTypes = listOf(BaseItemKind.MOVIE, BaseItemKind.SERIES),
        excludeItemIds = listOf(openTitle),
        fields = ItemRowFields + ItemFields.GENRES,
        enableImageTypes = listOf(ImageType.PRIMARY, ImageType.LOGO),
        excludeLocationTypes = listOf(LocationType.VIRTUAL),
        limit = COLLECTION_ROW_LIMIT,
    )

/** Everything in [collection] besides the open title, of any kind: asked only to be counted */
internal fun collectionSizeRequest(
    collection: BaseItem,
    openTitle: UUID,
): GetItemsRequest =
    GetItemsRequest(
        parentId = collection.id,
        excludeItemIds = listOf(openTitle),
        excludeLocationTypes = listOf(LocationType.VIRTUAL),
        enableImages = false,
        enableUserData = false,
        limit = 1,
    )

@HiltViewModel
class CollectionRowsViewModel
    @Inject
    constructor(
        private val api: ApiClient,
    ) : ViewModel(),
        CollectionRows {
        private val loaded = mutableStateMapOf<UUID, CollectionContents>()
        private val asked = mutableSetOf<UUID>()
        private val oneAtATime = Mutex()

        override fun get(collection: UUID): CollectionContents? = loaded[collection]

        override fun request(
            collection: BaseItem,
            openTitle: UUID,
        ) {
            if (!asked.add(collection.id)) return
            viewModelScope.launch {
                oneAtATime.withLock {
                    try {
                        val items =
                            GetItemsRequestHandler
                                .execute(api, collectionRequest(collection, openTitle))
                                .content.items
                                .filter { it.id != openTitle }
                                .map { BaseItem(it) }
                        val size = GetItemsRequestHandler.countMatching(api, collectionSizeRequest(collection, openTitle))
                        loaded[collection.id] = CollectionContents(items, more = size > items.size, size = size)
                    } catch (ex: CancellationException) {
                        throw ex
                    } catch (ex: Exception) {
                        Timber.e(ex, "Error loading collection %s", collection.id)
                        loaded[collection.id] = NotLoaded
                        // Asked again the next time the page is shown
                        asked.remove(collection.id)
                    }
                }
            }
        }
    }

internal fun collectionRowKey(collection: BaseItem) = "collection_${collection.id}"
