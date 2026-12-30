package com.github.damontecres.wholphin.ui.redesign.livetv

/*
 * Wholphin-Personal redesign: what is on air on the channel being played, for the player. Null for everything which is not live
 */

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import com.github.damontecres.wholphin.data.ServerRepository
import com.github.damontecres.wholphin.data.model.BaseItem
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import org.jellyfin.sdk.api.client.ApiClient
import org.jellyfin.sdk.api.client.extensions.liveTvApi
import org.jellyfin.sdk.model.api.BaseItemDto
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.GetProgramsDto
import timber.log.Timber
import java.time.Duration
import java.time.LocalDateTime
import java.util.UUID
import javax.inject.Inject

/** A live channel is playing. The program is null while not known */
data class LiveNow(
    val program: String? = null,
    val start: LocalDateTime? = null,
    val end: LocalDateTime? = null,
)

val LocalLiveNow = staticCompositionLocalOf<LiveNow?> { null }

private const val ASK_AGAIN_MS = 60_000L
private const val AFTER_END_MS = 3_000L

private fun BaseItemDto.asLiveNow() = LiveNow(seriesName ?: name, startDate, endDate)

@HiltViewModel
class LiveNowViewModel
    @Inject
    constructor(
        private val api: ApiClient,
        private val serverRepository: ServerRepository,
    ) : ViewModel() {
        suspend fun onAir(channel: UUID): LiveNow? =
            try {
                api.liveTvApi
                    .getPrograms(
                        GetProgramsDto(
                            channelIds = listOf(channel),
                            isAiring = true,
                            userId = serverRepository.currentUser?.id,
                        ),
                    ).content.items
                    .firstOrNull()
                    ?.asLiveNow()
            } catch (ex: CancellationException) {
                throw ex
            } catch (ex: Exception) {
                Timber.w(ex, "Error getting what is on air")
                null
            }
    }

@Composable
fun rememberLiveNow(item: BaseItem?): LiveNow? {
    if (item == null || item.type != BaseItemKind.TV_CHANNEL) return null
    val viewModel: LiveNowViewModel = hiltViewModel()
    val now by
        produceState(item.data.currentProgram?.asLiveNow() ?: LiveNow(), item.id) {
            while (true) {
                value = viewModel.onAir(item.id) ?: LiveNow()
                // Again when the program ends
                val left = value.end?.let { Duration.between(LocalDateTime.now(), it).toMillis() + AFTER_END_MS }
                delay(left?.coerceAtLeast(ASK_AGAIN_MS / 2) ?: ASK_AGAIN_MS)
            }
        }
    return now
}
