package com.github.damontecres.wholphin.ui.redesign.search

/*
 * Wholphin-Personal redesign: the series of the episodes, asked to the server all together
 */

import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.ui.ItemRowFields
import com.github.damontecres.wholphin.ui.toBaseItems
import com.github.damontecres.wholphin.util.ApiRequestPager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import org.jellyfin.sdk.api.client.ApiClient
import org.jellyfin.sdk.api.client.extensions.libraryApi
import org.jellyfin.sdk.model.api.request.GetItemsRequest
import timber.log.Timber
import java.util.UUID

/** Ids in one request: more would make its address too long */
private const val IDS_PER_REQUEST = 100

fun interface ItemFetcher {
    suspend fun fetch(request: GetItemsRequest): List<BaseItem>
}

fun apiItemFetcher(api: ApiClient) = ItemFetcher { api.libraryApi.getItems(it).toBaseItems(api, false) }

/**
 * The series with these [ids]. One asked for and not given back is in the map as null: the caller
 * falls back to what the episode knows. A failed request counts the same
 */
suspend fun ItemFetcher.series(ids: List<UUID>): Map<UUID, BaseItem?> =
    coroutineScope {
        ids
            .chunked(IDS_PER_REQUEST)
            .map { chunk ->
                async {
                    val items =
                        try {
                            fetch(GetItemsRequest(ids = chunk, fields = ItemRowFields))
                        } catch (ex: CancellationException) {
                            throw ex
                        } catch (ex: Exception) {
                            Timber.e(ex, "Error getting %s series", chunk.size)
                            emptyList()
                        }
                    val byId = items.associateBy { it.id }
                    chunk.associateWith { byId[it] }
                }
            }.awaitAll()
            .fold(emptyMap()) { all, part -> all + part }
    }

/**
 * All of a list: a paged one is asked again in one request, its pages would be loaded one by one
 */
suspend fun ItemFetcher.all(items: List<BaseItem?>): List<BaseItem> {
    val request = (items as? ApiRequestPager<*>)?.request as? GetItemsRequest
    return if (request != null) {
        fetch(request.copy(startIndex = null, limit = null, enableTotalRecordCount = false))
    } else {
        items.filterNotNull()
    }
}
