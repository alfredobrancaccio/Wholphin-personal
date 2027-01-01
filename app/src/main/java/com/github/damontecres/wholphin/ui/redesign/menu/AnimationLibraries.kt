package com.github.damontecres.wholphin.ui.redesign.menu

/*
 * Wholphin-Personal redesign: what the films' & series' libraries are mostly made of, which gives their
 * automatic icon in the main menu. The server is asked for numbers only, once a day for each library,
 * after the Home is ready. Nothing about the libraries or the server is logged
 */

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import androidx.lifecycle.ViewModel
import com.github.damontecres.wholphin.data.ServerRepository
import com.github.damontecres.wholphin.services.NavDrawerService
import com.github.damontecres.wholphin.services.hilt.DefaultCoroutineScope
import com.github.damontecres.wholphin.ui.main.settings.Library
import com.github.damontecres.wholphin.util.GetItemsRequestHandler
import com.github.damontecres.wholphin.util.WholphinDispatchers
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.jellyfin.sdk.api.client.ApiClient
import org.jellyfin.sdk.api.client.extensions.localizationApi
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.CollectionType
import org.jellyfin.sdk.model.api.request.GetItemsRequest
import timber.log.Timber
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.seconds

/** The names servers give the genre. A title with more than one of them is counted once by the server */
internal val AnimationGenres = listOf("Animazione", "Animation", "Anime")

/** Both the genre & the tag: the server ignores the case */
internal val AnimeNames = listOf("Anime")

internal val FamilyGenres = listOf("Famiglia", "Family")

private const val FEWEST_TITLES = 5

/** Of a saved result: those of older rules are counted anew */
private const val RULES = "2"

/** Lets the Home finish drawing its images first */
private val AFTER_HOME = 3.seconds

/** What a library is mostly made of */
enum class LibraryContent {
    ANIME,

    /** Animation which is not mostly anime */
    CARTOONS,

    /** Films for all ages, or for the family */
    FAMILY,

    /** Mostly animation by the older rules, which gave the star: kept until counted anew */
    ANIMATION,
}

/** Which titles of a library are counted: with no list, all of them. Several lists must all match */
internal data class TitleFilter(
    val genres: List<String>? = null,
    val tags: List<String>? = null,
    val officialRatings: List<String>? = null,
)

/**
 * What the titles of a library say, null when none of the rules does. Nothing is asked which is not
 * needed to decide
 *
 * @param count how many titles of the library match
 * @param allAges the ratings the server has with no age limit
 */
internal suspend fun libraryContent(
    films: Boolean,
    count: suspend (TitleFilter) -> Int,
    allAges: suspend () -> List<String>,
): LibraryContent? {
    val titles = count(TitleFilter())
    if (titles < FEWEST_TITLES) return null

    fun overHalf(part: Int) = part * 2L > titles

    val tagged = count(TitleFilter(tags = AnimeNames))

    // Those with one of the genres or the tag, each once
    suspend fun withGenreOrTag(genres: List<String>): Int =
        count(TitleFilter(genres = genres)) + tagged -
            if (tagged > 0) count(TitleFilter(genres = genres, tags = AnimeNames)) else 0

    // An anime title is animation too
    val animation = withGenreOrTag(AnimationGenres)
    if (overHalf(animation)) {
        val anime = withGenreOrTag(AnimeNames)
        return if (anime * 2L >= animation) LibraryContent.ANIME else LibraryContent.CARTOONS
    }
    if (!films) return null
    val ratings = allAges()
    // With no rating to look for the server would count every title
    val forAll = ratings.isNotEmpty() && overHalf(count(TitleFilter(officialRatings = ratings)))
    return LibraryContent.FAMILY.takeIf { forAll || overHalf(count(TitleFilter(genres = FamilyGenres))) }
}

/**
 * What is known of each library, kept on the device for one server & user
 *
 * @param count how many titles of a kind a library has, only those matching the filter
 * @param allAges the ratings the server has with no age limit
 */
internal class LibraryCounts(
    private val store: SharedPreferences,
    private val count: suspend (userId: UUID, libraryId: UUID, kind: BaseItemKind, filter: TitleFilter) -> Int,
    private val allAges: suspend () -> List<String>,
    private val now: () -> Long = System::currentTimeMillis,
) {
    /** A saved result: when it was asked & what came of it */
    private class Saved(
        /** Null to count again at once */
        val asked: Long?,
        val content: LibraryContent?,
    )

    private fun saved(value: Any?): Saved? {
        val parts = (value as? String)?.split(":") ?: return null
        // The older rules saved the time & whether it was mostly animation
        if (parts.size == 2) return Saved(null, LibraryContent.ANIMATION.takeIf { parts[1] == "true" })
        if (parts.size != 3 || parts[0] != RULES) return null
        val asked = parts[1].toLongOrNull() ?: return null
        return Saved(asked, LibraryContent.entries.firstOrNull { it.name == parts[2] })
    }

    fun known(
        serverId: UUID,
        userId: UUID,
    ): Map<UUID, LibraryContent> {
        val account = "$serverId/$userId/"
        return store.all.entries
            .mapNotNull { (key, value) ->
                if (!key.startsWith(account)) return@mapNotNull null
                val content = saved(value)?.content ?: return@mapNotNull null
                val id = runCatching { UUID.fromString(key.removePrefix(account)) }.getOrNull()
                id?.let { it to content }
            }.toMap()
    }

    /** Counts the films' & series' libraries not counted today. One the server cannot count stays as it was */
    suspend fun refresh(
        serverId: UUID,
        userId: UUID,
        libraries: List<Library>,
    ) {
        var ratings: List<String>? = null
        for (library in libraries) {
            val kind =
                when (library.collectionType) {
                    CollectionType.MOVIES -> BaseItemKind.MOVIE
                    CollectionType.TVSHOWS -> BaseItemKind.SERIES
                    else -> continue
                }
            val key = "$serverId/$userId/${library.itemId}"
            val saved = saved(store.getString(key, null))
            val time = now()
            val asked = saved?.asked
            if (asked != null && time - asked in 0 until 1.days.inWholeMilliseconds) continue
            var content = saved?.content
            try {
                content =
                    libraryContent(
                        films = kind == BaseItemKind.MOVIE,
                        count = { count(userId, library.itemId, kind, it) },
                        allAges = { ratings ?: allAges().also { ratings = it } },
                    )
            } catch (ex: CancellationException) {
                throw ex
            } catch (ex: Exception) {
                // Its message may have the server's address
                Timber.w("A library could not be counted: %s", ex.javaClass.simpleName)
            }
            store.edit { putString(key, "$RULES:$time:${content?.name.orEmpty()}") }
        }
    }
}

/** Where the counts & the chosen icons are kept */
internal fun menuIconsStore(context: Context): SharedPreferences = context.getSharedPreferences("personal_menu_icons", Context.MODE_PRIVATE)

@Singleton
class AnimationLibraries
    @Inject
    constructor(
        @ApplicationContext context: Context,
        @param:DefaultCoroutineScope private val scope: CoroutineScope,
        api: ApiClient,
        private val serverRepository: ServerRepository,
        private val navDrawerService: NavDrawerService,
    ) {
        private val counts by lazy {
            LibraryCounts(
                store = menuIconsStore(context),
                count = { userId, libraryId, kind, filter ->
                    GetItemsRequestHandler.countMatching(
                        api,
                        GetItemsRequest(
                            userId = userId,
                            parentId = libraryId,
                            recursive = true,
                            includeItemTypes = listOf(kind),
                            genres = filter.genres,
                            tags = filter.tags,
                            officialRatings = filter.officialRatings,
                            limit = 0,
                            enableTotalRecordCount = true,
                        ),
                    )
                },
                allAges = {
                    api.localizationApi
                        .getParentalRatings()
                        .content
                        .filter { (it.ratingScore?.score ?: it.value) == 0 }
                        .map { it.name }
                },
            )
        }
        private val _libraries = MutableStateFlow<Map<UUID, LibraryContent>>(emptyMap())

        /** What those of the server & user in use are mostly made of. Reading it never waits */
        val libraries: StateFlow<Map<UUID, LibraryContent>> = _libraries.asStateFlow()

        private val oneAtATime = Mutex()

        init {
            scope.launch(WholphinDispatchers.IO) {
                serverRepository.current
                    .map { it?.let { current -> current.server.id to current.user.id } }
                    .collect { account ->
                        _libraries.value = account?.let { counts.known(it.first, it.second) }.orEmpty()
                    }
            }
        }

        /** Called once the Home is ready. It goes on if the Home is left */
        fun homeReady() {
            scope.launch(WholphinDispatchers.IO) {
                delay(AFTER_HOME)
                oneAtATime.withLock {
                    val current = serverRepository.current.value ?: return@withLock
                    val libraries = navDrawerService.state.first { it.allLibraries.isNotEmpty() }.allLibraries
                    // Another user in the meantime: their Home asks again
                    if (serverRepository.current.value != current) return@withLock
                    counts.refresh(current.server.id, current.user.id, libraries)
                    if (serverRepository.current.value == current) {
                        _libraries.value = counts.known(current.server.id, current.user.id)
                    }
                }
            }
        }
    }

@HiltViewModel
class AnimationLibrariesViewModel
    @Inject
    constructor(
        val animation: AnimationLibraries,
        val icons: LibraryIcons,
    ) : ViewModel()
