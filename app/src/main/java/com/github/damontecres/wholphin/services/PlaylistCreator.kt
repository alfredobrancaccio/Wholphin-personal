package com.github.damontecres.wholphin.services

import android.content.Context
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.data.ServerRepository
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.data.model.GetItemsFilter
import com.github.damontecres.wholphin.data.model.Playlist
import com.github.damontecres.wholphin.data.model.PlaylistInfo
import com.github.damontecres.wholphin.data.model.PlaylistItem
import com.github.damontecres.wholphin.ui.QueueItemFields
import com.github.damontecres.wholphin.ui.components.baseItemKinds
import com.github.damontecres.wholphin.ui.data.SortAndDirection
import com.github.damontecres.wholphin.ui.gt
import com.github.damontecres.wholphin.ui.indexOfFirstOrNull
import com.github.damontecres.wholphin.ui.playback.playable
import com.github.damontecres.wholphin.ui.toServerString
import com.github.damontecres.wholphin.util.GetEpisodesRequestHandler
import com.github.damontecres.wholphin.util.GetItemsRequestHandler
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import org.jellyfin.sdk.api.client.ApiClient
import org.jellyfin.sdk.api.client.exception.InvalidStatusException
import org.jellyfin.sdk.api.client.extensions.libraryApi
import org.jellyfin.sdk.api.client.extensions.playlistApi
import org.jellyfin.sdk.api.client.extensions.showApi
import org.jellyfin.sdk.api.client.extensions.videoApi
import org.jellyfin.sdk.model.api.BaseItemDto
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.CollectionType
import org.jellyfin.sdk.model.api.CreatePlaylistDto
import org.jellyfin.sdk.model.api.ImageType
import org.jellyfin.sdk.model.api.ItemFields
import org.jellyfin.sdk.model.api.ItemSortBy
import org.jellyfin.sdk.model.api.LocationType
import org.jellyfin.sdk.model.api.MediaType
import org.jellyfin.sdk.model.api.PlaylistUserPermissions
import org.jellyfin.sdk.model.api.SortOrder
import org.jellyfin.sdk.model.api.request.GetEpisodesRequest
import org.jellyfin.sdk.model.api.request.GetItemsRequest
import org.jellyfin.sdk.model.serializer.toUUIDOrNull
import timber.log.Timber
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Create [Playlist]s (not Jellyfin server playlist) for playback
 *
 * Used to create a queue of episodes or from Play All button
 */
@Singleton
class PlaylistCreator
    @Inject
    constructor(
        @param:ApplicationContext private val context: Context,
        private val api: ApiClient,
        private val serverRepository: ServerRepository,
    ) {
        /**
         * Wholphin-Personal: a queue which fails, for example because the server takes too long, is asked once more with fewer items
         */
        private suspend fun <T> withFewerIfFailed(block: suspend (limit: Int) -> T): T =
            try {
                block(Playlist.MAX_SIZE)
            } catch (ex: CancellationException) {
                throw ex
            } catch (ex: Exception) {
                Timber.w(ex, "The queue failed, trying again with %s items", Playlist.RETRY_SIZE)
                block(Playlist.RETRY_SIZE)
            }

        /**
         * Creates a playlist of next up episodes for the given series starting with the given episode
         */
        private suspend fun createFromEpisode(
            seriesId: UUID,
            episodeId: UUID?,
            seasonId: UUID? = null,
            shuffled: Boolean = false,
        ): Playlist =
            withFewerIfFailed { limit ->
                val request =
                    GetEpisodesRequest(
                        seriesId = seriesId,
                        seasonId = seasonId,
                        fields = QueueItemFields,
                        startItemId = episodeId,
                        sortBy = if (shuffled) ItemSortBy.RANDOM else null,
                        limit = limit,
                    )
                val episodes =
                    GetEpisodesRequestHandler
                        .execute(api, request)
                        .content.items
                        .convertAndAddParts(false)
                val startIndex =
                    episodeId?.let { episodes.indexOfFirstOrNull { it.id == episodeId } } ?: 0
                Playlist(episodes.subList(startIndex, episodes.size))
            }

        /**
         * Wholphin-Personal: the episodes of the series before [episodeId], so the queue can go back too
         *
         * At most [Playlist.MAX_SIZE], the closest ones. Empty on errors: playback does not depend on them.
         */
        private suspend fun episodesBefore(
            seriesId: UUID,
            episodeId: UUID,
        ): List<PlaylistItem> =
            try {
                withFewerIfFailed { limit ->
                    // First only the position of the episode
                    val all =
                        GetEpisodesRequestHandler
                            .execute(
                                api,
                                GetEpisodesRequest(seriesId = seriesId, enableImages = false, enableUserData = false),
                            ).content.items
                    val index = all.indexOfFirstOrNull { it.id == episodeId } ?: 0
                    if (index == 0) {
                        emptyList()
                    } else {
                        val from = (index - limit).coerceAtLeast(0)
                        GetEpisodesRequestHandler
                            .execute(
                                api,
                                GetEpisodesRequest(
                                    seriesId = seriesId,
                                    fields = QueueItemFields,
                                    startIndex = from,
                                    limit = index - from,
                                ),
                            ).content.items
                            .convertAndAddParts(false)
                    }
                }
            } catch (ex: CancellationException) {
                throw ex
            } catch (ex: Exception) {
                Timber.w(ex, "Error getting the previous episodes of %s", episodeId)
                emptyList()
            }

        /**
         * Create from a server playlist ID
         */
        private suspend fun createFromPlaylistId(
            playlistId: UUID,
            startIndex: Int?,
            sortAndDirection: SortAndDirection,
            filter: GetItemsFilter,
        ): Playlist =
            withFewerIfFailed { limit ->
                val request =
                    filter.applyTo(
                        GetItemsRequest(
                            userId = serverRepository.currentUser?.id,
                            parentId = playlistId,
                            fields = QueueItemFields,
                            startIndex = startIndex,
                            limit = limit,
                            sortBy = listOf(sortAndDirection.sort),
                            sortOrder = listOf(sortAndDirection.direction),
                            excludeLocationTypes = listOf(LocationType.VIRTUAL),
                        ),
                    )
                val items = GetItemsRequestHandler.execute(api, request).content.items
                Playlist(items.convertAndAddParts())
            }

        private suspend fun createFromCollection(
            item: BaseItemDto,
            startIndex: Int = 0,
            sortAndDirection: SortAndDirection?,
            filter: GetItemsFilter,
            fromMovieCollection: Boolean = false,
            recursive: Boolean = true,
        ): Playlist {
            val includeItemTypes =
                item.collectionType
                    ?.baseItemKinds
                    ?.filter { it.playable }
                    ?.takeIf { it.isNotEmpty() }
                    ?: BaseItemKind.entries.filter { it.playable }
            return withFewerIfFailed { limit ->
                val request =
                    filter.applyTo(
                        overwriteIncludeTypes = false,
                        req =
                            GetItemsRequest(
                                parentId = item.id,
                                enableImageTypes =
                                    listOf(
                                        ImageType.PRIMARY,
                                        ImageType.THUMB,
                                        ImageType.LOGO,
                                    ),
                                includeItemTypes = includeItemTypes,
                                recursive = recursive,
                                excludeItemIds = listOf(item.id),
                                sortBy = sortAndDirection?.let { listOf(sortAndDirection.sort) },
                                sortOrder = sortAndDirection?.let { listOf(sortAndDirection.direction) },
                                fields = QueueItemFields,
                                startIndex = startIndex,
                                limit = limit,
                                excludeLocationTypes = listOf(LocationType.VIRTUAL),
                            ),
                    )
                val items =
                    GetItemsRequestHandler
                        .execute(api, request)
                        .content.items
                        .convertAndAddParts(fromMovieCollection = fromMovieCollection)
                Playlist(items)
            }
        }

        /**
         * Wholphin-Personal: a collection is played in the order its page shows: its own, or the one the
         * user chose there. What it holds is asked without looking inside, which is how the server
         * knows the collection's order, then a series is replaced by its episodes where it stands
         */
        private suspend fun createInCollectionOrder(
            collectionId: UUID,
            startIndex: Int,
            chosen: SortAndDirection?,
            filter: GetItemsFilter,
        ): Playlist =
            withFewerIfFailed { limit ->
                val items = inCollectionOrder(collectionId, startIndex + limit, chosen, filter)
                Playlist(items.drop(startIndex).take(limit).convertAndAddParts())
            }

        /** At most [wanted] of what can be played in a collection */
        private suspend fun inCollectionOrder(
            collectionId: UUID,
            wanted: Int,
            chosen: SortAndDirection?,
            filter: GetItemsFilter,
        ): List<BaseItemDto> {
            val playable = BaseItemKind.entries.filter { it.playable }
            val filtered = filter != GetItemsFilter()
            val request =
                GetItemsRequest(
                    parentId = collectionId,
                    enableImageTypes = listOf(ImageType.PRIMARY, ImageType.THUMB, ImageType.LOGO),
                    sortBy = chosen?.let { listOf(it.sort) },
                    sortOrder = chosen?.let { listOf(it.direction) },
                    fields = QueueItemFields,
                    excludeLocationTypes = listOf(LocationType.VIRTUAL),
                )
            // With a filter all of it is needed for the order, and which of the movies pass is asked apart:
            // a series must not be left out for what only its episodes have
            val children =
                GetItemsRequestHandler
                    .execute(api, if (filtered) request else request.copy(limit = wanted))
                    .content.items
            val passing =
                if (filtered) {
                    GetItemsRequestHandler
                        .execute(
                            api,
                            filter.applyTo(request.copy(includeItemTypes = playable), overwriteIncludeTypes = false),
                        ).content.items
                        .mapTo(mutableSetOf()) { it.id }
                } else {
                    null
                }
            val result = mutableListOf<BaseItemDto>()
            for (child in children) {
                if (result.size >= wanted) break
                when {
                    child.type == BaseItemKind.BOX_SET -> {
                        result += inCollectionOrder(child.id, wanted - result.size, chosen, filter)
                    }

                    child.isFolder == true -> {
                        val inside =
                            filter.applyTo(
                                GetItemsRequest(
                                    parentId = child.id,
                                    recursive = true,
                                    includeItemTypes = playable,
                                    sortBy =
                                        listOf(
                                            ItemSortBy.PARENT_INDEX_NUMBER,
                                            ItemSortBy.INDEX_NUMBER,
                                            ItemSortBy.SORT_NAME,
                                        ),
                                    fields = QueueItemFields,
                                    excludeLocationTypes = listOf(LocationType.VIRTUAL),
                                    limit = wanted - result.size,
                                ),
                                overwriteIncludeTypes = false,
                            )
                        result += GetItemsRequestHandler.execute(api, inside).content.items
                    }

                    child.type in playable && (passing == null || child.id in passing) -> {
                        result += child
                    }
                }
            }
            return result.take(wanted)
        }

        /**
         * Creates a playlist of the given movie followed by the next movies in its collection
         *
         * Only the collection matching the movie's TMDb collection is used, so thematic collections are ignored.
         * Returns null if the movie is not in such a collection.
         *
         * Movies are in the collection's own order, as on its page
         */
        private suspend fun createFromMovieCollection(
            movie: BaseItemDto,
            onEarlierMovies: (List<PlaylistItem>) -> Unit,
        ): Playlist? {
            try {
                val tmdbCollectionId =
                    movie.providerIds?.get("TmdbCollection")?.takeIf { it.isNotBlank() } ?: return null
                val collection =
                    api.libraryApi
                        .getItemCollections(
                            itemId = movie.id,
                            fields = listOf(ItemFields.PROVIDER_IDS),
                        ).content.items
                        .firstOrNull { it.providerIds?.get("Tmdb") == tmdbCollectionId }
                        ?: return null

                val movies =
                    createFromCollection(
                        // Only include movies
                        item = collection.copy(collectionType = CollectionType.MOVIES),
                        // Neither recursive nor sorted: the server answers in the collection's order
                        sortAndDirection = null,
                        filter = GetItemsFilter(),
                        fromMovieCollection = true,
                        recursive = false,
                    ).items
                val startIndex = movies.indexOfFirstOrNull { it.id == movie.id } ?: return null
                onEarlierMovies(movies.subList(0, startIndex))
                return Playlist(movies.subList(startIndex, movies.size))
            } catch (ex: CancellationException) {
                throw ex
            } catch (ex: Exception) {
                Timber.w(ex, "Error creating playlist from collection for movie %s", movie.id)
                return null
            }
        }

        /**
         * Create a [Playlist] contextually based on the given item.
         *
         * For example, an episode creates a queue of next up episodes in the series, or a movie creates one for its parts if needed,
         * optionally followed by the next movies in its collection
         */
        suspend fun createFrom(
            item: BaseItemDto,
            startIndex: Int = 0,
            sortAndDirection: SortAndDirection? = SortAndDirection.DEFAULT,
            shuffled: Boolean = false,
            recursive: Boolean = false,
            filter: GetItemsFilter = GetItemsFilter(),
            movieCollectionNextUp: Boolean = false,
            includePrevious: Boolean = false,
        ): PlaylistCreationResult =
            when (item.type) {
                BaseItemKind.BOX_SET if !shuffled -> {
                    PlaylistCreationResult.Success(
                        createInCollectionOrder(
                            collectionId = item.id,
                            startIndex = startIndex,
                            chosen = sortAndDirection?.takeIf { it.sort != ItemSortBy.DEFAULT },
                            filter = filter,
                        ),
                    )
                }

                BaseItemKind.BOX_SET,
                BaseItemKind.COLLECTION_FOLDER,
                BaseItemKind.USER_VIEW,
                -> {
                    PlaylistCreationResult.Success(
                        createFromCollection(
                            item = item,
                            startIndex = startIndex,
                            sortAndDirection =
                                if (shuffled) {
                                    SortAndDirection(ItemSortBy.RANDOM, SortOrder.ASCENDING)
                                } else {
                                    sortAndDirection
                                },
                            filter = filter,
                        ),
                    )
                }

                BaseItemKind.EPISODE -> {
                    val seriesId = item.seriesId
                    if (seriesId != null) {
                        val playlist =
                            createFromEpisode(
                                seriesId = seriesId,
                                seasonId = null,
                                episodeId = item.id,
                                shuffled = shuffled,
                            )
                        PlaylistCreationResult.Success(
                            playlist = playlist,
                            previous =
                                if (includePrevious && !shuffled) episodesBefore(seriesId, item.id) else emptyList(),
                        )
                    } else {
                        PlaylistCreationResult.Error(null, "Episode has no seriesId")
                    }
                }

                BaseItemKind.SEASON -> {
                    val seriesId = item.seriesId
                    if (seriesId != null) {
                        if (shuffled) {
                            withFewerIfFailed { limit ->
                                api.showApi
                                    .getEpisodes(
                                        seriesId = seriesId,
                                        seasonId = item.id,
                                        limit = limit,
                                        sortBy = ItemSortBy.RANDOM,
                                        fields = QueueItemFields,
                                    ).content.items
                                    .convertAndAddParts()
                            }.let {
                                PlaylistCreationResult.Success(Playlist(it))
                            }
                        } else {
                            PlaylistCreationResult.Success(
                                createFromEpisode(
                                    seriesId = seriesId,
                                    seasonId = item.id,
                                    episodeId = null,
                                    shuffled = shuffled,
                                ),
                            )
                        }
                    } else {
                        PlaylistCreationResult.Error(null, "Episode has no seriesId")
                    }
                }

                BaseItemKind.SERIES -> {
                    if (shuffled) {
                        withFewerIfFailed { limit ->
                            api.showApi
                                .getEpisodes(
                                    seriesId = item.id,
                                    limit = limit,
                                    sortBy = ItemSortBy.RANDOM,
                                    fields = QueueItemFields,
                                ).content.items
                                .convertAndAddParts()
                        }.let {
                            PlaylistCreationResult.Success(Playlist(it))
                        }
                    } else {
                        val result by api.showApi.getNextUp(seriesId = item.id)
                        val nextUp =
                            result.items.firstOrNull() ?: api.showApi
                                .getEpisodes(
                                    item.id,
                                    limit = 1,
                                ).content.items
                                .firstOrNull()
                        if (nextUp != null) {
                            PlaylistCreationResult.Success(
                                createFromEpisode(
                                    seriesId = item.id,
                                    seasonId = null,
                                    episodeId = nextUp.id,
                                    shuffled = shuffled,
                                ),
                            )
                        } else {
                            PlaylistCreationResult.Error(
                                null,
                                "Could not determine next up episode for series: " + item.id,
                            )
                        }
                    }
                }

                BaseItemKind.PLAYLIST -> {
                    PlaylistCreationResult.Success(
                        createFromPlaylistId(
                            playlistId = item.id,
                            startIndex = startIndex,
                            sortAndDirection =
                                if (shuffled) {
                                    SortAndDirection(ItemSortBy.RANDOM, SortOrder.ASCENDING)
                                } else {
                                    sortAndDirection ?: SortAndDirection(
                                        ItemSortBy.DEFAULT,
                                        SortOrder.ASCENDING,
                                    )
                                },
                            filter = filter,
                        ),
                    )
                }

                BaseItemKind.MOVIE,
                BaseItemKind.VIDEO,
                BaseItemKind.MUSIC_VIDEO,
                BaseItemKind.TRAILER,
                -> {
                    var previous = emptyList<PlaylistItem>()
                    val collectionPlaylist =
                        if (movieCollectionNextUp && item.type == BaseItemKind.MOVIE) {
                            createFromMovieCollection(item) { if (includePrevious) previous = it }
                        } else {
                            null
                        }
                    val list =
                        collectionPlaylist?.items ?: buildList {
                            add(PlaylistItem.Media(BaseItem(item, false)))

                            if (item.partCount.gt(1)) {
                                api.videoApi
                                    .getAdditionalPart(item.id)
                                    .content.items
                                    .map {
                                        PlaylistItem.Media(BaseItem(it, false))
                                    }.let(::addAll)
                            }
                        }
                    PlaylistCreationResult.Success(Playlist(list), previous)
                }

                // Not support yet
//                BaseItemKind.AGGREGATE_FOLDER -> TODO()
//                BaseItemKind.FOLDER -> TODO()
//                BaseItemKind.GENRE -> TODO()
//                BaseItemKind.MANUAL_PLAYLISTS_FOLDER -> TODO()
//                BaseItemKind.MUSIC_ALBUM -> TODO()
//                BaseItemKind.MUSIC_ARTIST -> TODO()

                else -> {
                    PlaylistCreationResult.Error(null, "Unsupported type: ${item.type}")
                }
            }

        /**
         * @param fromMovieCollection marks each item (but not its additional parts) as a movie of a movie collection
         */
        private suspend fun List<BaseItemDto>.convertAndAddParts(
            useSeriesForPrimary: Boolean = false,
            fromMovieCollection: Boolean = false,
        ): List<PlaylistItem> =
            buildList {
                this@convertAndAddParts
                    .filter { it.locationType != LocationType.VIRTUAL }
                    .forEach { ep ->
                        add(PlaylistItem.Media(BaseItem(ep, useSeriesForPrimary), fromMovieCollection))
                        if (ep.partCount.gt(1)) {
                            val parts =
                                api.videoApi.getAdditionalPart(ep.id).content.items.map { part ->
                                    PlaylistItem.Media(BaseItem(part, useSeriesForPrimary))
                                }
                            addAll(parts)
                        }
                    }
            }

        /**
         * Get the playlists on the server for a given media type
         */
        suspend fun getServerPlaylists(
            query: String,
            mediaType: MediaType?,
        ): List<PlaylistInfo> {
            val request =
                GetItemsRequest(
                    searchTerm = query.takeIf { it.isNotBlank() },
                    includeItemTypes = listOf(BaseItemKind.PLAYLIST),
                    mediaTypes = mediaType?.let { listOf(mediaType) },
                    recursive = true,
                    limit = 25,
                    sortBy = listOf(ItemSortBy.DATE_LAST_CONTENT_ADDED),
                    sortOrder = listOf(SortOrder.DESCENDING),
                )
            val playlists = GetItemsRequestHandler.execute(api, request).content.items
            val semaphore = Semaphore(4)
            return coroutineScope {
                val jobs =
                    playlists
                        .map { playlist ->
                            async {
                                semaphore.withPermit {
                                    convertPlaylistInfo(playlist)
                                }
                            }
                        }
                jobs.awaitAll().filterNotNull()
            }
        }

        private suspend fun convertPlaylistInfo(playlist: BaseItemDto): PlaylistInfo? =
            try {
                val userId =
                    serverRepository.currentUser?.id ?: throw IllegalStateException("No user found")
                val response =
                    api.playlistApi.getPlaylistUser(playlist.id, userId).content
                if (response.canEdit) {
                    PlaylistInfo(
                        id = playlist.id,
                        name =
                            playlist.name
                                ?: context.getString(R.string.unknown),
                        count = playlist.childCount ?: 0,
                        mediaType = playlist.mediaType,
                    )
                } else {
                    null
                }
            } catch (ex: InvalidStatusException) {
                if (ex.status == 404) {
                    null
                } else {
                    throw ex
                }
            }

        suspend fun createServerPlaylist(
            name: String,
            initialItems: List<UUID>,
        ): UUID? =
            serverRepository.currentUser?.let { user ->
                api.playlistApi
                    .createPlaylist(
                        CreatePlaylistDto(
                            name = name,
                            ids = initialItems,
                            users = listOf(PlaylistUserPermissions(user.id, true)),
                            isPublic = false,
                        ),
                    ).content.id
                    .toUUIDOrNull()
            }

        suspend fun addToServerPlaylist(
            playlistId: UUID,
            itemId: UUID,
        ) {
            api.playlistApi.addItemToPlaylist(playlistId, listOf(itemId))
        }

        suspend fun removeFromServerPlaylist(
            playlistId: UUID,
            itemId: UUID,
        ) {
            api.playlistApi.removeItemFromPlaylist(
                playlistId.toServerString(),
                listOf(itemId.toServerString()),
            )
        }
    }

sealed interface PlaylistCreationResult {
    data class Success(
        val playlist: Playlist,
        /** Items before the first one of [playlist], only when asked for */
        val previous: List<PlaylistItem> = emptyList(),
    ) : PlaylistCreationResult

    data class Error(
        val ex: Exception?,
        val message: String?,
    ) : PlaylistCreationResult
}
