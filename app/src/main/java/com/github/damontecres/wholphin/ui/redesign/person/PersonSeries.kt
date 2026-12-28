package com.github.damontecres.wholphin.ui.redesign.person

/*
 * Wholphin-Personal redesign: the series of a person, the ones they are only in some episodes of
 * included. It works on the two lists of PersonViewModel
 */

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.services.BackdropService
import com.github.damontecres.wholphin.ui.redesign.search.Grouped
import com.github.damontecres.wholphin.ui.redesign.search.ItemFetcher
import com.github.damontecres.wholphin.ui.redesign.search.all
import com.github.damontecres.wholphin.ui.redesign.search.apiItemFetcher
import com.github.damontecres.wholphin.ui.redesign.search.groupSeries
import com.github.damontecres.wholphin.ui.redesign.search.missingSeries
import com.github.damontecres.wholphin.ui.redesign.search.series
import com.github.damontecres.wholphin.util.DataLoadingState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import org.jellyfin.sdk.api.client.ApiClient
import timber.log.Timber
import javax.inject.Inject

@Stable
class PersonSeries(
    private val fetcher: ItemFetcher,
) {
    var state by mutableStateOf<DataLoadingState<List<Grouped>>>(DataLoadingState.Loading)
        private set

    private var done: Pair<Any, Any>? = null

    /**
     * The credited series show as soon as they are known, the ones found through the episodes are
     * added after them when ready
     */
    suspend fun load(
        series: DataLoadingState<List<BaseItem?>>,
        episodes: DataLoadingState<List<BaseItem?>>,
    ) {
        // By identity: comparing two paged lists would load all of their pages
        if (done?.first === series && done?.second === episodes) return
        val seriesList = (series as? DataLoadingState.Success)?.data
        val episodeList = (episodes as? DataLoadingState.Success)?.data
        val error = series as? DataLoadingState.Error ?: episodes as? DataLoadingState.Error
        val seriesPending = seriesList == null && series !is DataLoadingState.Error
        val episodesPending = episodeList == null && episodes !is DataLoadingState.Error
        if (seriesPending) return

        val named =
            try {
                seriesList?.let { fetcher.all(it) }.orEmpty()
            } catch (ex: CancellationException) {
                throw ex
            } catch (ex: Exception) {
                Timber.e(ex, "Error getting the series of a person")
                state = DataLoadingState.Error(ex)
                return
            }
        // Something to show already
        if (named.isNotEmpty() && state !is DataLoadingState.Success) {
            state = DataLoadingState.Success(named.map { Grouped(it) })
        }
        if (episodesPending) return

        val found =
            try {
                episodeList?.let { fetcher.all(it) }.orEmpty()
            } catch (ex: CancellationException) {
                throw ex
            } catch (ex: Exception) {
                Timber.e(ex, "Error getting the episodes of a person")
                if (named.isEmpty()) {
                    state = DataLoadingState.Error(ex)
                    return
                }
                emptyList()
            }
        val all = groupSeries(named, found, fetcher.series(missingSeries(named, found)))
        state =
            if (all.isEmpty() && error != null) {
                error
            } else {
                DataLoadingState.Success(all)
            }
        done = series to episodes
    }
}

@HiltViewModel
class PersonSeriesViewModel
    @Inject
    constructor(
        api: ApiClient,
        /** The colors of the photo behind the page */
        val backdrop: BackdropService,
    ) : ViewModel() {
        val series = PersonSeries(apiItemFetcher(api))
    }
