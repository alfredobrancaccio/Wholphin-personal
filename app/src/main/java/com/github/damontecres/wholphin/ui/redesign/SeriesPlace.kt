package com.github.damontecres.wholphin.ui.redesign

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.preferences.UserPreferences
import com.github.damontecres.wholphin.ui.components.ErrorMessage
import com.github.damontecres.wholphin.ui.components.LoadingPage
import com.github.damontecres.wholphin.ui.detail.series.SeasonEpisodeIds
import com.github.damontecres.wholphin.ui.launchIO
import com.github.damontecres.wholphin.ui.nav.Destination
import com.github.damontecres.wholphin.ui.redesign.discover.Message
import com.github.damontecres.wholphin.ui.tryRequestFocus
import com.github.damontecres.wholphin.util.DataLoadingState
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.jellyfin.sdk.api.client.ApiClient
import org.jellyfin.sdk.api.client.extensions.libraryApi
import org.jellyfin.sdk.api.client.extensions.showApi
import org.jellyfin.sdk.model.api.BaseItemDto
import org.jellyfin.sdk.model.api.BaseItemKind
import timber.log.Timber
import java.util.UUID

/*
 * An episode or season opened on its own, e.g. from the rows of the Android TV home, has no page in the
 * new interface: it is shown in the one of its series. Without a series an episode is shown as a video,
 * a season cannot be. It is decided in the destination it was opened with, so the back stack holds a
 * single page
 */

/** Where an episode or season is shown */
sealed interface SeriesPlace {
    /** @param initial null if the episode is not among the ones of its series */
    data class InSeries(
        val seriesId: UUID,
        val initial: SeasonEpisodeIds?,
    ) : SeriesPlace

    /** An episode without a series */
    data object Alone : SeriesPlace

    /** A season without a series */
    data object Nowhere : SeriesPlace
}

@HiltViewModel(assistedFactory = SeriesPlaceViewModel.Factory::class)
class SeriesPlaceViewModel
    @AssistedInject
    constructor(
        private val api: ApiClient,
        @Assisted private val itemId: UUID,
    ) : ViewModel() {
        @AssistedFactory
        interface Factory {
            fun create(itemId: UUID): SeriesPlaceViewModel
        }

        private val _place = MutableStateFlow<DataLoadingState<SeriesPlace>>(DataLoadingState.Loading)
        val place: StateFlow<DataLoadingState<SeriesPlace>> = _place

        init {
            viewModelScope.launchIO {
                _place.value =
                    try {
                        DataLoadingState.Success(find())
                    } catch (ex: CancellationException) {
                        throw ex
                    } catch (ex: Exception) {
                        Timber.e(ex, "Error getting %s", itemId)
                        DataLoadingState.Error(ex)
                    }
            }
        }

        private suspend fun find(): SeriesPlace {
            val item = api.libraryApi.getItem(itemId).content
            val isSeason = item.type == BaseItemKind.SEASON
            val seriesId = item.seriesId ?: return if (isSeason) SeriesPlace.Nowhere else SeriesPlace.Alone
            val seasonId = item.seasonId
            val initial =
                when {
                    isSeason -> SeasonEpisodeIds(item.id, item.indexNumber, null, null)
                    seasonId != null -> item.inSeason(seasonId)
                    else -> findInSeries(seriesId)
                }
            return SeriesPlace.InSeries(seriesId, initial)
        }

        /** Its series is shown anyway: neither a missing episode nor a failure is an error */
        private suspend fun findInSeries(seriesId: UUID): SeasonEpisodeIds? =
            try {
                val found =
                    api.showApi
                        .getEpisodes(seriesId)
                        .content.items
                        .firstOrNull { it.id == itemId }
                val seasonId =
                    found?.seasonId ?: found?.parentIndexNumber?.let { number ->
                        api.showApi
                            .getSeasons(seriesId)
                            .content.items
                            .firstOrNull { it.indexNumber == number }
                            ?.id
                    }
                seasonId?.let { found?.inSeason(it) }
            } catch (ex: CancellationException) {
                throw ex
            } catch (ex: Exception) {
                Timber.w(ex, "Error looking for episode %s in series %s", itemId, seriesId)
                null
            }

        private fun BaseItemDto.inSeason(seasonId: UUID) = SeasonEpisodeIds(seasonId, parentIndexNumber, id, indexNumber)
    }

/** An episode or season on its own. [original] is what is shown while "New interface" is off */
@Composable
fun InSeriesPage(
    preferences: UserPreferences,
    destination: Destination.MediaItem,
    modifier: Modifier = Modifier,
    redesigned: @Composable () -> Unit = { SeriesPlacePage(preferences, destination, modifier) },
    original: @Composable () -> Unit,
) {
    if (preferences.appPreferences.interfacePreferences.newInterface) redesigned() else original()
}

@Composable
fun SeriesPlacePage(
    preferences: UserPreferences,
    destination: Destination.MediaItem,
    modifier: Modifier = Modifier,
    viewModel: SeriesPlaceViewModel =
        hiltViewModel<SeriesPlaceViewModel, SeriesPlaceViewModel.Factory>(
            creationCallback = { it.create(destination.itemId) },
        ),
    // Replaced by the tests, their view models need the whole app
    series: @Composable (SeriesPlace.InSeries) -> Unit = { SeriesScreen(preferences, it.seriesId, it.initial, modifier) },
    failed: @Composable (DataLoadingState.Error) -> Unit = { ErrorMessage(it, modifier) },
    alone: @Composable () -> Unit = { MovieScreen(preferences, destination, modifier) },
) {
    val state by viewModel.place.collectAsState()
    when (val place = state) {
        is DataLoadingState.Error -> {
            failed(place)
        }

        DataLoadingState.Loading,
        DataLoadingState.Pending,
        -> {
            LoadingPage(modifier)
        }

        is DataLoadingState.Success -> {
            when (val found = place.data) {
                is SeriesPlace.InSeries -> series(found)
                SeriesPlace.Alone -> alone()
                SeriesPlace.Nowhere -> NoSeries(modifier)
            }
        }
    }
}

/** It takes the focus, so the menu & Back work */
@Composable
private fun NoSeries(modifier: Modifier) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.tryRequestFocus() }
    Message(stringResource(R.string.personal_season_without_series), error = true, modifier.focusRequester(focus))
}
