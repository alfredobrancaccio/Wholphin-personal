package com.github.damontecres.wholphin.ui.redesign

import android.content.Context
import androidx.collection.LruCache
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.github.damontecres.wholphin.data.ExtrasItem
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
import com.github.damontecres.wholphin.util.PlaybackReports
import com.github.damontecres.wholphin.util.applying
import com.github.damontecres.wholphin.util.readAfterPlayback
import com.github.damontecres.wholphin.util.withLeftPoint
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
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
import java.util.concurrent.ConcurrentHashMap

private const val PEOPLE_CACHE = 25

/** The places shown while a season's episodes are on their way */
internal val EpisodePlaces = List<BaseItem?>(6) { null }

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

        private val _state = MutableStateFlow(SeriesPageState(episodes = EpisodePlaces, episodesLoading = true))
        val state: StateFlow<SeriesPageState> = _state

        private var entries = 0
        private var seen = false
        private var seasonJob: Job? = null
        private var seasonDataJob: Job? = null
        private var seasonDataFor: UUID? = null
        private var seasonPeopleJob: Job? = null
        private var prefetchJob: Job? = null

        /** The season last asked for: an answer for another is only kept */
        private var requested = 0
        private var openingSeason: UUID? = null

        /** The seasons already opened and the ones beside them, ready to be shown */
        private val episodeCache = ConcurrentHashMap<UUID, List<BaseItem?>>()

        /** By season & episode */
        private val peopleCache = LruCache<UUID, List<Person>>(PEOPLE_CACHE)
        private var peopleJob: Job? = null
        private var tracksJob: Job? = null

        init {
            addCloseable { themeSongPlayer.stop() }
            load()
            // Wholphin-Personal: an episode of the series was played
            viewModelScope.launchIO {
                PlaybackReports.changes.collect { change ->
                    if (state.value.series == null) return@collect
                    val similar = state.value.similar.applying(change)
                    _state.update { it.copy(nextUp = it.nextUp?.applying(change), similar = similar) }
                    // Its counts & what comes next
                    if (change.seriesId == seriesId) safely("played") { changed(change.itemId) }
                }
            }
        }

        private fun load() =
            viewModelScope.launchIO {
                try {
                    coroutineScope {
                        // All at once: the page is shown as soon as the series is here
                        val seriesRequest = async { fetchSeries() }
                        val seasonsRequest = async { fetchSeasons() }
                        val nextRequest = async { fetchNextUp() }
                        val series = seriesRequest.await()
                        _state.update { it.copy(loading = DataLoadingState.Success(series)) }
                        launch { backdropService.submit(series) }
                        loadRest(series)
                        val nextUp = nextRequest.await()
                        _state.update { it.copy(nextUp = nextUp) }
                        openFirstSeason(seasonsRequest.await(), nextUp)
                    }
                } catch (ex: CancellationException) {
                    throw ex
                } catch (ex: Exception) {
                    Timber.e(ex, "Error loading series %s", seriesId)
                    _state.update { it.copy(loading = DataLoadingState.Error(ex)) }
                }
            }

        private suspend fun openFirstSeason(
            seasons: List<BaseItem?>,
            nextUp: BaseItem?,
        ) {
            val season =
                seasonOf(
                    seasons,
                    initial?.seasonId ?: nextUp?.data?.seasonId,
                    initial?.seasonNumber ?: nextUp?.data?.parentIndexNumber,
                )
            val seasonItem = seasons.getOrNull(season)
            requested = season
            openingSeason = seasonItem?.id
            _state.update {
                it.copy(
                    seasons = seasons,
                    season = season,
                    episodes = if (seasonItem == null) emptyList() else EpisodePlaces,
                    episodesSeason = seasonItem?.id,
                    episodesLoading = seasonItem != null,
                )
            }
            if (seasonItem == null) return
            loadSeasonData(seasonItem.id)
            var episodes: List<BaseItem?> = emptyList()
            var failed = false
            try {
                episodes = fetchEpisodes(seasonItem.id)
                episodeCache[seasonItem.id] = episodes
            } catch (ex: CancellationException) {
                throw ex
            } catch (ex: Exception) {
                Timber.e(ex, "Error loading episodes of %s", seasonItem.id)
                failed = true
            }
            val entry = firstEntry(episodes, seasonItem, nextUp)
            openingSeason = null
            // Meanwhile the focus may have opened another season
            if (requested != season) return
            _state.update {
                it.copy(episodes = episodes, episodesLoading = false, episodesFailed = failed, entry = entry)
            }
            prefetch(season)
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

        private suspend fun fetchSeries() = readAfterPlayback { BaseItem(api.libraryApi.getItem(seriesId).content) }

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
                next?.let { BaseItem(it).withLeftPoint() }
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

        /**
         * The episode with [id], else the one numbered [number]. Another may have the same number, so
         * the one found by it is checked
         */
        private suspend fun indexOfEpisode(
            episodes: List<BaseItem?>,
            id: UUID?,
            number: Int?,
            season: BaseItem?,
        ): Int {
            val found =
                if (episodes is ApiRequestPager<*>) {
                    findIndexByNumberOrIdFast(number, id, episodes, season?.id, season?.indexNumber)
                } else {
                    episodes.indexOfFirst { it?.id == id || (number != null && it?.indexNumber == number) }
                }.coerceIn(0, (episodes.size - 1).coerceAtLeast(0))
            if (id == null) return found
            if (episodes !is ApiRequestPager<*>) {
                return episodes.indexOfFirst { it?.id == id }.takeIf { it >= 0 } ?: found
            }
            if (episodes.isEmpty() || episodes.getBlocking(found)?.id == id) return found
            return episodes.indexOfBlocking { it?.id == id }.takeIf { it >= 0 } ?: found
        }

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
                                    fields = ItemRowFields + ItemFields.GENRES,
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
                val content = readPeople { peopleFavorites.getPeopleFor(series) }
                _state.update { it.copy(seriesPeople = content) }
            }
        }

        private suspend fun readPeople(read: suspend () -> List<Person>): CastContent =
            try {
                CastContent.Loaded(read())
            } catch (ex: CancellationException) {
                throw ex
            } catch (ex: Exception) {
                Timber.e(ex, "Error loading people of %s", seriesId)
                CastContent.Failed
            }

        /** The people of a season or an episode, kept once read */
        private suspend fun readPeopleOf(id: UUID): CastContent =
            readPeople {
                peopleCache[id]
                    ?: peopleFavorites.getPeopleFor(BaseItem(api.libraryApi.getItem(id).content)).also { peopleCache.put(id, it) }
            }

        private fun loadSeasonPeople(seasonId: UUID) {
            seasonPeopleJob?.cancel()
            _state.update { it.copy(seasonPeople = PeopleOf(seasonId, CastContent.Loading)) }
            seasonPeopleJob =
                viewModelScope.launchIO {
                    val content = readPeopleOf(seasonId)
                    // Only if it is still the one waited for
                    _state.update {
                        if (it.seasonPeople?.id == seasonId) it.copy(seasonPeople = PeopleOf(seasonId, content)) else it
                    }
                }
        }

        /** The cast is about to be opened: asked for again if missing, also if the focus did not rest on the season */
        fun askSeasonPeople() {
            val current = state.value
            val season = current.seasons.getOrNull(current.season)?.id ?: current.episodesSeason
            val known = current.seasonPeople
            if (season != null && (known?.id != season || known.content is CastContent.Failed)) loadSeasonPeople(season)
            if (current.seriesPeople is CastContent.Failed) {
                current.series?.let {
                    _state.update { state -> state.copy(seriesPeople = CastContent.Loading) }
                    loadSeriesPeople(it)
                }
            }
        }

        private fun loadSeasonData(seasonId: UUID) {
            seasonDataFor = seasonId
            if (state.value.seasonPeople?.id != seasonId) loadSeasonPeople(seasonId)
            seasonDataJob?.cancel()
            // What is on screen stays until the new season has answered
            seasonDataJob =
                viewModelScope.launchIO {
                    var extras = emptyList<ExtrasItem>()
                    safely("season extras") { extras = extrasService.getExtras(seasonId) }
                    _state.update { it.copy(seasonExtras = extras) }
                }
        }

        /**
         * Shows a season: at once if its episodes are ready, else with empty places until
         * [onSeasonRested] asks for them
         *
         * @param episode the one to go to, with the focus
         */
        fun selectSeason(
            index: Int,
            episode: UUID? = null,
        ) {
            val current = state.value
            val season = current.seasons.getOrNull(index)
            if (season == null) {
                // Not loaded yet, with very many seasons
                val pager = current.seasons as? ApiRequestPager<*> ?: return
                if (index !in pager.indices) return
                viewModelScope.launchIO {
                    if (pager.getBlocking(index) != null) selectSeason(index, episode)
                }
                return
            }
            if (index == requested && episode == null && !current.episodesFailed) return
            requested = index
            seasonJob?.cancel()
            prefetchJob?.cancel()
            val ready = episodeCache[season.id]
            if (ready != null) {
                seasonJob = viewModelScope.launch { show(index, season, ready, episode) }
                return
            }
            _state.update {
                it.copy(
                    season = index,
                    episodes = EpisodePlaces,
                    episodesSeason = season.id,
                    episodesLoading = true,
                    episodesFailed = false,
                )
            }
            if (episode != null) fetchSeason(index, season, episode)
        }

        /** The focus is still on a season: now it is worth asking the server */
        fun onSeasonRested(index: Int) {
            val current = state.value
            if (index != current.season) return
            val season = current.seasons.getOrNull(index) ?: return
            if (seasonDataFor != season.id) loadSeasonData(season.id)
            if (!current.episodesLoading) {
                prefetch(index)
            } else if (season.id != openingSeason && seasonJob?.isActive != true) {
                fetchSeason(index, season, null)
            }
        }

        private fun fetchSeason(
            index: Int,
            season: BaseItem,
            episode: UUID?,
        ) {
            seasonJob =
                viewModelScope.launchIO {
                    try {
                        val episodes = fetchEpisodes(season.id)
                        episodeCache[season.id] = episodes
                        show(index, season, episodes, episode)
                        prefetch(index)
                    } catch (ex: CancellationException) {
                        throw ex
                    } catch (ex: Exception) {
                        Timber.e(ex, "Error loading episodes of %s", season.id)
                        if (requested == index) {
                            _state.update { it.copy(episodes = emptyList(), episodesLoading = false, episodesFailed = true) }
                        }
                    }
                }
        }

        /** Where a season's row starts: the next episode, the first unwatched one, else the first */
        private suspend fun show(
            index: Int,
            season: BaseItem,
            episodes: List<BaseItem?>,
            episode: UUID?,
        ) {
            val nextUp = state.value.nextUp
            val target =
                when {
                    episodes.isEmpty() -> 0
                    episode != null -> indexOfEpisode(episodes, episode, null, season)
                    nextUp?.data?.seasonId == season.id -> indexOfEpisode(episodes, nextUp.id, nextUp.indexNumber, season)
                    else -> firstUnwatched(episodes)
                }
            if (requested != index) return
            _state.update {
                it.copy(
                    season = index,
                    episodes = episodes,
                    episodesSeason = season.id,
                    episodesLoading = false,
                    episodesFailed = false,
                    entry = SeriesEntry(++entries, target, focus = episode != null && episodes.isNotEmpty()),
                )
            }
        }

        /** The first page of the seasons beside this one */
        private fun prefetch(index: Int) {
            prefetchJob?.cancel()
            val seasons = state.value.seasons
            prefetchJob =
                viewModelScope.launchIO {
                    listOf(index + 1, index - 1).forEach { beside ->
                        val season = seasons.getOrNull(beside) ?: return@forEach
                        if (!episodeCache.containsKey(season.id)) {
                            safely("episodes ahead") { episodeCache[season.id] = fetchEpisodes(season.id) }
                        }
                    }
                }
        }

        /** Something changed: the seasons kept aside may be out of date */
        private fun forgetOtherSeasons() {
            val shown = state.value.episodesSeason
            episodeCache.keys.retainAll { it == shown }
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
            askEpisodePeople(episode.id)
        }

        /** At once when its menu is opened, whether or not the focus rested on it */
        fun askEpisodePeople(episodeId: UUID) {
            val known = state.value.episodePeople
            if (known?.id == episodeId && known.content !is CastContent.Failed) return
            peopleJob?.cancel()
            _state.update { it.copy(episodePeople = PeopleOf(episodeId, CastContent.Loading)) }
            peopleJob =
                viewModelScope.launchIO {
                    val content = readPeopleOf(episodeId)
                    _state.update {
                        if (it.episodePeople?.id == episodeId) it.copy(episodePeople = PeopleOf(episodeId, content)) else it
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
                forgetOtherSeasons()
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
            if (seasonItem.id == current.episodesSeason && !current.episodesLoading) {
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

        fun play(episode: BaseItem) = navigateTo(Destination.Playback(episode))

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
            forgetOtherSeasons()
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
                val contents = listOf(current.seriesPeople, current.seasonPeople?.content, current.episodePeople?.content)
                if (contents.any { it is CastContent.Loaded && it.people.any { person -> person.id == itemId } }) {
                    peopleCache.evictAll()

                    fun CastContent.marked() =
                        if (this is CastContent.Loaded) {
                            CastContent.Loaded(people.map { if (it.id == itemId) it.copy(favorite = favorite) else it })
                        } else {
                            this
                        }

                    fun PeopleOf.marked() = copy(content = content.marked())
                    _state.update { state ->
                        state.copy(
                            seriesPeople = state.seriesPeople.marked(),
                            seasonPeople = state.seasonPeople?.marked(),
                            episodePeople = state.episodePeople?.marked(),
                        )
                    }
                } else if (!markSeason(itemId)) {
                    changed(itemId)
                }
            }
        }

        /** A season's heart: only that season is asked for again, the episodes are not touched */
        private suspend fun markSeason(itemId: UUID): Boolean {
            val seasons = state.value.seasons
            val index = (0 until seasons.size).firstOrNull { seasons[it]?.id == itemId } ?: return false
            (seasons as? ApiRequestPager<*>)?.refreshItem(index, itemId) ?: return false
            return true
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
                        episodeCache.clear()
                        episodeCache[seasonItem.id] = episodes
                        seasonJob?.cancel()
                        requested = season
                        _state.update {
                            it.copy(
                                seasons = seasons,
                                episodesLoading = false,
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
