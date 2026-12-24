package com.github.damontecres.wholphin.services.personal

/*
 * Wholphin-Personal: no lone episodes on a series library's Recommended tab & its "View more",
 * with the new interface. Recently released & added show the series, once. Continue watching keeps
 * the episode, one card a series
 */

import androidx.compose.runtime.mutableStateListOf
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.util.GetResumeItemsRequestHandler
import kotlinx.coroutines.CoroutineScope
import org.jellyfin.sdk.api.client.ApiClient
import org.jellyfin.sdk.api.client.extensions.libraryApi
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.request.GetItemsRequest
import org.jellyfin.sdk.model.api.request.GetNextUpRequest
import org.jellyfin.sdk.model.api.request.GetResumeItemsRequest
import java.util.UUID

private val episodes = listOf(BaseItemKind.EPISODE)

/** The request of a row of a library's latest episodes, the ones which become series */
private fun Any.latestEpisodes(): GetItemsRequest? =
    (this as? GetItemsRequest)?.takeIf {
        it.includeItemTypes?.toList() == episodes && it.recursive == true && it.parentId != null && it.ids == null
    }

/** The episodes being watched, one card a series */
private suspend fun resumed(
    api: ApiClient,
    request: GetResumeItemsRequest,
): List<BaseItem> =
    GetResumeItemsRequestHandler
        .execute(api, request)
        .content.items
        .map { BaseItem.from(it, api, true) }
        .onePerSeries()

/**
 * A row of the tab with [request]
 *
 * @param plain what the app shows, for the rows which only need one card a series
 * @return the row & whether there is more than it shows, null if the app's row stays
 */
suspend fun recommendedSeriesRow(
    api: ApiClient,
    userId: UUID,
    request: Any,
    limit: Int,
    plain: suspend () -> List<BaseItem?>,
): Pair<List<BaseItem?>, Boolean>? {
    request.latestEpisodes()?.let {
        return SeriesGrouping(api, userId, true).row(it, limit)
    }
    if (request is GetResumeItemsRequest && request.includeItemTypes?.toList() == episodes) {
        // Some are left out, so more are asked
        val all = resumed(api, request.copy(startIndex = 0, limit = limit * 2))
        return all.take(limit) to (all.size >= limit)
    }
    if (request is GetNextUpRequest) {
        val all = plain()
        return all.filterNotNull().onePerSeries() to (all.size >= limit)
    }
    return null
}

/** All of a row, for "View more": null if the app's grid stays */
suspend fun recommendedSeriesMore(
    api: ApiClient,
    userId: UUID,
    request: Any,
    initialPosition: Int,
    scope: CoroutineScope,
): List<BaseItem?>? {
    request.latestEpisodes()?.let {
        return SeriesGrouping(api, userId, true).paged(it, scope, initialPosition)
    }
    if (request is GetResumeItemsRequest && request.includeItemTypes?.toList() == episodes) {
        return mutableStateListOf<BaseItem?>().apply { addAll(resumed(api, request)) }
    }
    return null
}

/** After a change to a title of [recommendedSeriesMore]'s list: it is read again, in its place */
@Suppress("UNCHECKED_CAST")
suspend fun refreshSeriesMore(
    api: ApiClient,
    items: List<BaseItem?>,
    position: Int,
    itemId: UUID,
) {
    if (items is GroupedSeriesList) {
        items.refreshItem(position, itemId)
    } else if (items.getOrNull(position)?.id == itemId) {
        val fresh = BaseItem.from(api.libraryApi.getItem(itemId).content, api, true)
        (items as? MutableList<BaseItem?>)?.set(position, fresh)
    }
}
