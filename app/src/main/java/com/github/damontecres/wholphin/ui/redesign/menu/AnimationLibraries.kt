package com.github.damontecres.wholphin.ui.redesign.menu

/*
 * Wholphin-Personal redesign: the libraries made mostly of animation, which have the star in the main
 * menu. The server is asked for numbers only, once a day for each library, after the Home is ready.
 * Nothing about the libraries or the server is logged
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

private const val FEWEST_TITLES = 5
private const val ANIMATION_PERCENT = 80

/** Lets the Home finish drawing its images first */
private val AFTER_HOME = 3.seconds

internal fun mostlyAnimation(
    titles: Int,
    animation: Int,
): Boolean = titles >= FEWEST_TITLES && animation.toLong() * 100 >= titles.toLong() * ANIMATION_PERCENT

/**
 * What is known of each library, kept on the device for one server & user
 *
 * @param count how many titles of a kind a library has, only those of [genres] if given
 */
internal class AnimationCounts(
    private val store: SharedPreferences,
    private val count: suspend (userId: UUID, libraryId: UUID, kind: BaseItemKind, genres: List<String>?) -> Int,
    private val now: () -> Long = System::currentTimeMillis,
) {
    fun known(
        serverId: UUID,
        userId: UUID,
    ): Set<UUID> {
        val account = "$serverId/$userId/"
        return store.all
            .filter { (key, value) -> key.startsWith(account) && (value as? String)?.endsWith(":true") == true }
            .mapNotNull { (key, _) -> runCatching { UUID.fromString(key.removePrefix(account)) }.getOrNull() }
            .toSet()
    }

    /** Counts the films' & series' libraries not counted today. One the server cannot count stays as it was */
    suspend fun refresh(
        serverId: UUID,
        userId: UUID,
        libraries: List<Library>,
    ) {
        for (library in libraries) {
            val kind =
                when (library.collectionType) {
                    CollectionType.MOVIES -> BaseItemKind.MOVIE
                    CollectionType.TVSHOWS -> BaseItemKind.SERIES
                    else -> continue
                }
            val key = "$serverId/$userId/${library.itemId}"
            val saved = store.getString(key, null)?.split(":")
            val asked = saved?.first()?.toLongOrNull()
            val time = now()
            if (asked != null && time - asked in 0 until 1.days.inWholeMilliseconds) continue
            var animation = saved?.getOrNull(1).toBoolean()
            try {
                val titles = count(userId, library.itemId, kind, null)
                animation = titles >= FEWEST_TITLES &&
                    mostlyAnimation(titles, count(userId, library.itemId, kind, AnimationGenres))
            } catch (ex: CancellationException) {
                throw ex
            } catch (ex: Exception) {
                // Its message may have the server's address
                Timber.w("A library could not be counted: %s", ex.javaClass.simpleName)
            }
            store.edit { putString(key, "$time:$animation") }
        }
    }
}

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
            AnimationCounts(
                store = context.getSharedPreferences("personal_menu_icons", Context.MODE_PRIVATE),
                count = { userId, libraryId, kind, genres ->
                    GetItemsRequestHandler.countMatching(
                        api,
                        GetItemsRequest(
                            userId = userId,
                            parentId = libraryId,
                            recursive = true,
                            includeItemTypes = listOf(kind),
                            genres = genres,
                            limit = 0,
                            enableTotalRecordCount = true,
                        ),
                    )
                },
            )
        }
        private val _libraries = MutableStateFlow<Set<UUID>>(emptySet())

        /** Those with the star, of the server & user in use. Reading it never waits */
        val libraries: StateFlow<Set<UUID>> = _libraries.asStateFlow()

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
    ) : ViewModel()
