package com.github.damontecres.wholphin.ui.redesign

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.github.damontecres.wholphin.data.ItemPlaybackRepository
import com.github.damontecres.wholphin.data.ServerRepository
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.data.model.ItemPlayback
import com.github.damontecres.wholphin.data.model.Person
import com.github.damontecres.wholphin.preferences.AppPreferences
import com.github.damontecres.wholphin.services.BackdropService
import com.github.damontecres.wholphin.services.ExtrasService
import com.github.damontecres.wholphin.services.FavoriteWatchManager
import com.github.damontecres.wholphin.services.MediaManagementService
import com.github.damontecres.wholphin.services.NavigationManager
import com.github.damontecres.wholphin.services.PeopleFavorites
import com.github.damontecres.wholphin.services.SeerrService
import com.github.damontecres.wholphin.services.ServerReportService
import com.github.damontecres.wholphin.services.StreamChoiceService
import com.github.damontecres.wholphin.services.ThemeSongPlayer
import com.github.damontecres.wholphin.services.TrailerService
import com.github.damontecres.wholphin.services.UserPreferencesService
import com.github.damontecres.wholphin.services.deleteItem
import com.github.damontecres.wholphin.ui.ItemRowFields
import com.github.damontecres.wholphin.ui.SlimItemFields
import com.github.damontecres.wholphin.ui.detail.series.SeasonEpisodeIds
import com.github.damontecres.wholphin.ui.detail.series.findIndexByNumberOrIdFast
import com.github.damontecres.wholphin.ui.launchDefault
import com.github.damontecres.wholphin.ui.launchIO
import com.github.damontecres.wholphin.ui.nav.Destination
import com.github.damontecres.wholphin.ui.toBaseItems
import com.github.damontecres.wholphin.util.ApiRequestPager
import com.github.damontecres.wholphin.util.DataLoadingState
import com.github.damontecres.wholphin.util.GetEpisodesRequestHandler
import com.github.damontecres.wholphin.util.GetItemsRequestHandler
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import org.jellyfin.sdk.api.client.ApiClient
import org.jellyfin.sdk.api.client.extensions.libraryApi
import org.jellyfin.sdk.api.client.extensions.showApi
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.ItemFields
import org.jellyfin.sdk.model.api.ItemSortBy
import org.jellyfin.sdk.model.api.MediaStreamType
import org.jellyfin.sdk.model.api.SortOrder
import org.jellyfin.sdk.model.api.request.GetEpisodesRequest
import org.jellyfin.sdk.model.api.request.GetItemsRequest
import org.jellyfin.sdk.model.api.request.GetSimilarItemsRequest
import timber.log.Timber
import java.util.UUID

private const val PEOPLE_CACHE = 25

/**
 * The data of the new series page, in place of the two pages of SeriesViewModel.kt: keep its actions
 * aligned with that file
 */
@HiltViewModel(assistedFactory = SeriesPageViewModel.Factory::class)
class SeriesPageViewModel
    @AssistedInject
    constructor(
        private val api: ApiClient,
        @param:ApplicationContext private val context: Context,
        val serverRepository: ServerRepository,
        private val navigationManager: NavigationManager,
        private val itemPlaybackRepository: ItemPlaybackRepository,
        private val themeSongPlayer: ThemeSongPlayer,
        private val favoriteWatchManager: FavoriteWatchManager,
        private val peopleFavorites: PeopleFavorites,
        private val trailerService: TrailerService,
        private val extrasService: ExtrasService,
        val streamChoiceService: StreamChoiceService,
        val serverReportService: ServerReportService,
        private val userPreferencesService: UserPreferencesService,
        private val backdropService: BackdropService,
        private val seerrService: SeerrService,
        private val mediaManagementService: MediaManagementService,
        @Assisted val seriesId: UUID,
        @Assisted private val initial: SeasonEpisodeIds?,
    ) : ViewModel() {
        @AssistedFactory
        interface Factory {
            fun create(
                seriesId: UUID,
                initial: SeasonEpisodeIds?,
            ): SeriesPageViewModel
        }

        private val _state = MutableStateFlow(SeriesPageState())
        val state: StateFlow<SeriesPageState> = _state

        private var entries = 0
        private var seen = false
        private var seasonJob: Job? = null
        private var seasonDataJob: Job? = null
        private val peopleCache = LinkedHashMap<UUID, List<Person>>()
        private var peopleJob: Job? = null
        private var tracksJob: Job? = null

        init {
            addCloseable { themeSongPlayer.stop() }
            load()
        }

        private fun load() =
            viewModelScope.launchIO {
                try {
                    val series = fetchSeries()
                    val seasons = fetchSeasons()
                    val nextUp = fetchNextUp()
                    val season =
                        seasonOf(
                            seasons,
                            initial?.seasonId ?: nextUp?.data?.seasonId,
                            initial?.seasonNumber ?: nextUp?.data?.parentIndexNumber,
                        )
                    val seasonItem = seasons.getOrNull(season)
                    var episodes: List<BaseItem?> = emptyList()
                    var failed = false
                    if (seasonItem != null) {
                        try {
                            episodes = fetchEpisodes(seasonItem.id)
                        } catch (ex: CancellationException) {
                            throw ex
                        } catch (ex: Exception) {
                            Timber.e(ex, "Error loading episodes of %s", seasonItem.id)
                            failed = true
                        }
                    }
                    val entry = firstEntry(episodes, seasonItem, nextUp)
                    _state.update {
                        it.copy(
                            loading = DataLoadingState.Success(series),
                            seasons = seasons,
                            season = season,
                            episodes = episodes,
                            episodesSeason = seasonItem?.id,
                            episodesFailed = failed,
                            entry = entry,
                            nextUp = nextUp,
                        )
                    }
                    backdropService.submit(series)
                    loadRest(series)
                    seasonItem?.let { loadSeasonData(it.id) }
                } catch (ex: CancellationException) {
                    throw ex
                } catch (ex: Exception) {
                    Timber.e(ex, "Error loading series %s", seriesId)
                    _state.update { it.copy(loading = DataLoadingState.Error(ex)) }
                }
            }

        /** An episode takes the focus, a season its first unwatched one, else the row is only placed */
        private suspend fun firstEntry(
            episodes: List<BaseItem?>,
            season: BaseItem?,
            nextUp: BaseItem?,
        ): SeriesEntry {
            val wantsEpisode = initial?.episodeId != null || initial?.episodeNumber != null
            val index =
                when {
                    episodes.isEmpty() -> 0
                    wantsEpisode -> indexOfEpisode(episodes, initial?.episodeId, initial?.episodeNumber, season)
                    initial != null -> firstUnwatched(episodes)
                    nextUp != null -> indexOfEpisode(episodes, nextUp.id, nextUp.indexNumber, season)
                    else -> 0
                }
            return SeriesEntry(++entries, index, focus = initial != null && episodes.isNotEmpty())
        }

        private suspend fun fetchSeries() = BaseItem(api.libraryApi.getItem(seriesId).content)

        private suspend fun fetchSeasons(): ApiRequestPager<GetItemsRequest> =
            ApiRequestPager(
                api,
                GetItemsRequest(
                    parentId = seriesId,
                    recursive = false,
                    includeItemTypes = listOf(BaseItemKind.SEASON),
                    sortBy = listOf(ItemSortBy.INDEX_NUMBER),
                    sortOrder = listOf(SortOrder.ASCENDING),
                    enableUserData = true,
                    fields = listOf(ItemFields.PRIMARY_IMAGE_ASPECT_RATIO, ItemFields.CAN_DELETE),
                ),
                GetItemsRequestHandler,
                viewModelScope,
                pageSize = 20,
            ).init(initial?.seasonNumber ?: 0)

        private suspend fun fetchEpisodes(seasonId: UUID): ApiRequestPager<GetEpisodesRequest> {
            val pager =
                ApiRequestPager(
                    api,
                    GetEpisodesRequest(
                        seriesId = seriesId,
                        seasonId = seasonId,
                        sortBy = ItemSortBy.INDEX_NUMBER,
                        fields =
                            listOf(
                                ItemFields.MEDIA_SOURCES,
                                ItemFields.MEDIA_SOURCE_COUNT,
                                ItemFields.OVERVIEW,
                                ItemFields.CUSTOM_RATING,
                                ItemFields.PRIMARY_IMAGE_ASPECT_RATIO,
                                ItemFields.CAN_DELETE,
                                ItemFields.PARENT_ID,
                            ),
                    ),
                    GetEpisodesRequestHandler,
                    viewModelScope,
                )
            pager.init(0)
            if (pager.isNotEmpty()) pager.getBlocking(0)
            return pager
        }

        /** The same choice as [com.github.damontecres.wholphin.ui.detail.series.SeriesViewModel.playNextUp] */
        private suspend fun fetchNextUp(): BaseItem? =
            try {
                val next =
                    api.showApi
                        .getNextUp(seriesId = seriesId)
                        .content.items
                        .firstOrNull()
                        ?: api.showApi
                            .getEpisodes(seriesId, limit = 1)
                            .content.items
                            .firstOrNull()
                next?.let { BaseItem(it) }
            } catch (ex: CancellationException) {
                throw ex
            } catch (ex: Exception) {
                Timber.e(ex, "Error getting next up of %s", seriesId)
                null
            }

        private suspend fun seasonOf(
            seasons: List<BaseItem?>,
            id: UUID?,
            number: Int?,
        ): Int {
            if (seasons.isEmpty() || (id == null && number == null)) return 0
            return if (seasons is ApiRequestPager<*>) {
                findIndexByNumberOrIdFast(number, id, seasons, null, null)
            } else {
                seasons.indexOfFirst { it?.id == id || (number != null && it?.indexNumber == number) }
            }.coerceIn(0, seasons.lastIndex)
        }

        private suspend fun indexOfEpisode(
            episodes: List<BaseItem?>,
            id: UUID?,
            number: Int?,
            season: BaseItem?,
        ): Int =
            if (episodes is ApiRequestPager<*>) {
                findIndexByNumberOrIdFast(number, id, episodes, season?.id, season?.indexNumber)
            } else {
                episodes.indexOfFirst { it?.id == id || (number != null && it?.indexNumber == number) }
            }.coerceIn(0, (episodes.size - 1).coerceAtLeast(0))

        private suspend fun firstUnwatched(episodes: List<BaseItem?>): Int {
            val index =
                if (episodes is ApiRequestPager<*>) {
                    @Suppress("UNCHECKED_CAST")
                    (episodes as ApiRequestPager<GetEpisodesRequest>).indexOfBlocking { it?.played == false }
                } else {
                    episodes.indexOfFirst { it?.played == false }
                }
            return index.coerceAtLeast(0)
        }

        private fun loadRest(series: BaseItem) {
            viewModelScope.launchDefault {
                mediaManagementService.collectCanDelete(state.map { it.series }) { canDelete ->
                    _state.update { it.copy(canDelete = canDelete) }
                }
            }
            viewModelScope.launchIO {
                val remote = trailerService.getRemoteTrailers(series)
                _state.update { it.copy(trailers = remote) }
                val local = trailerService.getLocalTrailers(series)
                if (local.isNotEmpty()) _state.update { it.copy(trailers = local + remote) }
            }
            viewModelScope.launchIO {
                val extras = extrasService.getExtras(seriesId)
                _state.update { it.copy(seriesExtras = extras) }
            }
            loadSeriesPeople(series)
            viewModelScope.launchIO {
                safely("collections") {
                    val collections = api.libraryApi.getItemCollections(itemId = seriesId, fields = SlimItemFields).toBaseItems()
                    _state.update { it.copy(collections = collections) }
                }
            }
            viewModelScope.launchIO {
                safely("similar") {
                    val similar =
                        api.libraryApi
                            .getSimilarItems(
                                GetSimilarItemsRequest(
                                    userId = serverRepository.currentUser?.id,
                                    itemId = seriesId,
                                    fields = ItemRowFields,
                                    limit = 25,
                                ),
                            ).content.items
                            .map { BaseItem(it, true) }
                    _state.update { it.copy(similar = similar) }
                }
            }
            viewModelScope.launchIO {
                val results = seerrService.similar(series).orEmpty()
                _state.update { it.copy(discovered = results) }
            }
            viewModelScope.launchIO {
                seerrService.active.collectLatest { active ->
                    var found =
                        null as com.github.damontecres.wholphin.data.model.DiscoverItem?
                    if (active) {
                        safely("Seerr series") {
                            found = seerrService.getTvSeries(series)?.let { seerrService.createDiscoverItem(it) }
                        }
                    }
                    _state.update { it.copy(discoverSeries = found) }
                }
            }
        }

        private suspend fun safely(
            what: String,
            block: suspend () -> Unit,
        ) {
            try {
                block()
            } catch (ex: CancellationException) {
                throw ex
            } catch (ex: Exception) {
                Timber.e(ex, "Error loading %s of %s", what, seriesId)
            }
        }

        private fun loadSeriesPeople(series: BaseItem) {
            viewModelScope.launchIO {
                safely("people") {
                    val people = peopleFavorites.getPeopleFor(series)
                    _state.update { it.copy(seriesPeople = people) }
                }
            }
        }

        private fun loadSeasonData(seasonId: UUID) {
            seasonDataJob?.cancel()
            seasonDataJob =
                viewModelScope.launchIO {
                    safely("season extras") {
                        val extras = extrasService.getExtras(seasonId)
                        _state.update { it.copy(seasonExtras = extras) }
                    }
                    safely("season people") {
                        val people = peopleFavorites.getPeopleFor(BaseItem(api.libraryApi.getItem(seasonId).content))
                        _state.update { it.copy(seasonPeople = people) }
                    }
                }
        }

        /**
         * Chooses a season and moves to [episode], or to the first one
         */
        fun selectSeason(
            index: Int,
            episode: UUID? = null,
        ) {
            val current = state.value
            val season = current.seasons.getOrNull(index) ?: return
            if (season.id == current.episodesSeason && !current.episodesFailed && seasonJob?.isActive != true) {
                _state.update { it.copy(season = index, entry = SeriesEntry(++entries, 0, focus = true)) }
                return
            }
            _state.update {
                it.copy(season = index, episodesFailed = false, seasonExtras = emptyList(), seasonPeople = emptyList())
            }
            seasonJob?.cancel()
            seasonJob =
                viewModelScope.launchIO {
                    try {
                        val episodes = fetchEpisodes(season.id)
                        val target = episode?.let { indexOfEpisode(episodes, it, null, season) } ?: 0
                        _state.update {
                            it.copy(
                                episodes = episodes,
                                episodesSeason = season.id,
                                entry = SeriesEntry(++entries, target, focus = episodes.isNotEmpty()),
                            )
                        }
                    } catch (ex: CancellationException) {
                        throw ex
                    } catch (ex: Exception) {
                        Timber.e(ex, "Error loading episodes of %s", season.id)
                        _state.update { it.copy(episodes = emptyList(), episodesSeason = season.id, episodesFailed = true) }
                    }
                }
            loadSeasonData(season.id)
        }

        /** The people & tracks of an episode, asked for once the focus rests on it */
        fun onEpisodeRested(episode: BaseItem) {
            tracksJob?.cancel()
            tracksJob =
                viewModelScope.launchIO {
                    safely("tracks") {
                        val chosen =
                            itemPlaybackRepository.getSelectedTracks(episode.id, episode, userPreferencesService.getCurrent())
                        _state.update { it.copy(chosenStreams = episode.id to chosen) }
                    }
                }
            peopleJob?.cancel()
            peopleCache[episode.id]?.let { people ->
                _state.update { it.copy(episodePeople = EpisodePeople(episode.id, people)) }
                return
            }
            peopleJob =
                viewModelScope.launchIO {
                    safely("episode people") {
                        val people = peopleFavorites.getPeopleFor(BaseItem(api.libraryApi.getItem(episode.id).content))
                        peopleCache[episode.id] = people
                        if (peopleCache.size > PEOPLE_CACHE) peopleCache.remove(peopleCache.keys.first())
                        _state.update { it.copy(episodePeople = EpisodePeople(episode.id, people)) }
                    }
                }
        }

        /**
         * Back on the page, e.g. from the player
         *
         * @param onEpisode the focus is on an episode: if the next one is now another, it goes there
         */
        fun resume(onEpisode: Boolean) {
            val series = state.value.series ?: return
            viewModelScope.launchDefault { backdropService.submit(series) }
            viewModelScope.launchDefault { themeSongPlayer.playThemeFor(seriesId) }
            // The first time the data has just been loaded
            if (!seen) {
                seen = true
                return
            }
            viewModelScope.launchIO {
                val previous = state.value.nextUp
                safely("refresh") {
                    refreshPage()
                    (state.value.episodes as? ApiRequestPager<*>)?.refresh()
                }
                val next = state.value.nextUp
                if (onEpisode && previous != null && next != null && next.id != previous.id) {
                    moveTo(next)
                }
            }
        }

        private suspend fun moveTo(episode: BaseItem) {
            val current = state.value
            val season = seasonOf(current.seasons, episode.data.seasonId, episode.data.parentIndexNumber)
            val seasonItem = current.seasons.getOrNull(season) ?: return
            if (seasonItem.id == current.episodesSeason) {
                val index = indexOfEpisode(current.episodes, episode.id, episode.indexNumber, seasonItem)
                _state.update { it.copy(entry = SeriesEntry(++entries, index, focus = true)) }
            } else {
                selectSeason(season, episode.id)
            }
        }

        /** The series, its seasons with their counts and what comes next */
        private suspend fun refreshPage() {
            val series = fetchSeries()
            _state.update { it.copy(loading = DataLoadingState.Success(series)) }
            (state.value.seasons as? ApiRequestPager<*>)?.refresh()
            val next = fetchNextUp()
            _state.update { it.copy(nextUp = next) }
        }

        fun release() {
            themeSongPlayer.stop()
        }

        fun navigateTo(destination: Destination) {
            release()
            navigationManager.navigateTo(destination)
        }

        fun play(episode: BaseItem) = navigateTo(Destination.Playback(episode.id, episode.playbackPosition.inWholeMilliseconds))

        fun playNextUp() {
            val next = state.value.nextUp
            if (next != null) {
                navigateTo(Destination.Playback(next))
            } else {
                viewModelScope.launchIO {
                    fetchNextUp()?.let { navigateTo(Destination.Playback(it)) }
                }
            }
        }

        /** Something of the page changed: the episode itself, then what counts it */
        private suspend fun changed(itemId: UUID) {
            val episodes = state.value.episodes
            // Looked for only if it can be an episode: the search goes through all their pages
            val container =
                itemId == seriesId || state.value.seasons.let { list -> (0 until list.size).any { list[it]?.id == itemId } }
            val index =
                (episodes as? ApiRequestPager<*>)?.takeIf { !container }?.let { pager ->
                    @Suppress("UNCHECKED_CAST")
                    (pager as ApiRequestPager<GetEpisodesRequest>).indexOfBlocking { it?.id == itemId }
                } ?: -1
            if (index >= 0) {
                (episodes as ApiRequestPager<*>).refreshItem(index, itemId)
            } else {
                // A season or the whole series: every episode may have changed
                (episodes as? ApiRequestPager<*>)?.refresh()
            }
            refreshPage()
        }

        fun setWatched(
            itemId: UUID,
            played: Boolean,
        ) = viewModelScope.launchIO {
            safely("watched") {
                favoriteWatchManager.setWatched(itemId, played)
                changed(itemId)
            }
        }

        fun setFavorite(
            itemId: UUID,
            favorite: Boolean,
        ) = viewModelScope.launchIO {
            safely("favorite") {
                favoriteWatchManager.setFavorite(itemId, favorite)
                val current = state.value
                val people =
                    current.seriesPeople + current.seasonPeople + current.episodePeople?.people.orEmpty()
                if (people.any { it.id == itemId }) {
                    peopleCache.clear()

                    fun List<Person>.marked() = map { if (it.id == itemId) it.copy(favorite = favorite) else it }
                    _state.update { state ->
                        state.copy(
                            seriesPeople = state.seriesPeople.marked(),
                            seasonPeople = state.seasonPeople.marked(),
                            episodePeople = state.episodePeople?.let { it.copy(people = it.people.marked()) },
                        )
                    }
                } else {
                    changed(itemId)
                }
            }
        }

        fun canDelete(
            item: BaseItem,
            appPreferences: AppPreferences,
        ): Boolean = mediaManagementService.canDelete(item, appPreferences)

        fun deleteItem(item: BaseItem) {
            deleteItem(context, mediaManagementService, item) {
                viewModelScope.launchIO {
                    if (item.type == BaseItemKind.SERIES) {
                        navigationManager.goBack()
                        return@launchIO
                    }
                    safely("after delete") {
                        val seasons = fetchSeasons()
                        if (seasons.isEmpty()) {
                            navigationManager.goBack()
                            return@safely
                        }
                        val current = state.value
                        val index =
                            current.episodes.let { list ->
                                (0 until list.size).firstOrNull { list[it]?.id == item.id } ?: 0
                            }
                        val season = current.season.coerceAtMost(seasons.lastIndex)
                        val seasonItem = seasons.getBlocking(season)!!
                        val episodes = fetchEpisodes(seasonItem.id)
                        _state.update {
                            it.copy(
                                seasons = seasons,
                                season = season,
                                episodes = episodes,
                                episodesSeason = seasonItem.id,
                                episodesFailed = false,
                                entry =
                                    SeriesEntry(
                                        ++entries,
                                        index.coerceAtMost((episodes.size - 1).coerceAtLeast(0)),
                                        focus = episodes.isNotEmpty(),
                                    ),
                            )
                        }
                        refreshPage()
                    }
                }
            }
        }

        fun savePlayVersion(
            item: BaseItem,
            sourceId: UUID,
        ) {
            viewModelScope.launchIO {
                val prefs = userPreferencesService.getCurrent()
                val result = itemPlaybackRepository.savePlayVersion(item.id, sourceId)
                val chosen = result?.let { itemPlaybackRepository.getChosenItemFromPlayback(item, result, prefs) }
                _state.update { it.copy(chosenStreams = item.id to chosen) }
            }
        }

        fun saveTrackSelection(
            item: BaseItem,
            itemPlayback: ItemPlayback?,
            trackIndex: Int,
            type: MediaStreamType,
        ) {
            viewModelScope.launchIO {
                val prefs = userPreferencesService.getCurrent()
                val result =
                    itemPlaybackRepository.saveTrackSelection(
                        item = item,
                        itemPlayback = itemPlayback,
                        trackIndex = trackIndex,
                        type = type,
                    )
                val chosen = itemPlaybackRepository.getChosenItemFromPlayback(item, result, prefs)
                _state.update { it.copy(chosenStreams = item.id to chosen) }
            }
        }

        fun clearChosenStreams(chosenStreams: com.github.damontecres.wholphin.data.ChosenStreams?) {
            val (episode, _) = state.value.chosenStreams ?: return
            viewModelScope.launchIO {
                itemPlaybackRepository.deleteChosenStreams(chosenStreams)
                val item =
                    state.value.episodes.let { list ->
                        (0 until list.size).firstNotNullOfOrNull {
                            list[it]?.takeIf { e ->
                                e.id ==
                                    episode
                            }
                        }
                    }
                item?.let { onEpisodeRested(it) }
            }
        }
    }
