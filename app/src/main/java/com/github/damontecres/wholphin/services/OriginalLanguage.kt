package com.github.damontecres.wholphin.services

/*
 * Wholphin-Personal: the language a title was made in, as the server knows it. Episodes rarely have
 * it, their series does: it is read once for each series and user
 */

import com.github.damontecres.wholphin.data.ServerRepository
import com.github.damontecres.wholphin.util.WholphinDispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.jellyfin.sdk.api.client.ApiClient
import org.jellyfin.sdk.api.client.extensions.libraryApi
import org.jellyfin.sdk.model.api.BaseItemDto
import org.jellyfin.sdk.model.api.BaseItemKind
import timber.log.Timber
import java.util.Optional
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Duration.Companion.seconds

private val TIMEOUT = 2.seconds

/** `ja`, `jpn`, `pt-BR`: a name such as «English», which some sources write, is not a code */
private val languageCode = Regex("[A-Za-z]{2,3}([-_][A-Za-z0-9]+)*")

private fun String?.asLanguageCode() = this?.takeIf { languageCode.matches(it) && it.lowercase() !in setOf("und", "xx") }

@Singleton
class OriginalLanguage
    @Inject
    constructor(
        private val api: ApiClient,
        private val serverRepository: ServerRepository,
    ) {
        /** By user & series, also when the series has none */
        private val series = ConcurrentHashMap<Pair<UUID?, UUID>, Optional<String>>()

        /** Null when not known: no error is remembered */
        suspend fun of(item: BaseItemDto): String? {
            item.originalLanguage.asLanguageCode()?.let { return it }
            val seriesId = item.seriesId.takeIf { item.type == BaseItemKind.EPISODE } ?: return null
            val key = serverRepository.currentUser?.id to seriesId
            series[key]?.let { return it.orElse(null) }
            return try {
                val found =
                    withContext(WholphinDispatchers.IO) {
                        withTimeoutOrNull(TIMEOUT) {
                            Optional.ofNullable(
                                api.libraryApi
                                    .getItem(seriesId)
                                    .content.originalLanguage
                                    .asLanguageCode(),
                            )
                        }
                    }
                found?.let {
                    series[key] = it
                    it.orElse(null)
                }
            } catch (ex: CancellationException) {
                throw ex
            } catch (ex: Exception) {
                Timber.w(ex, "Could not read the original language of series %s", seriesId)
                null
            }
        }
    }
