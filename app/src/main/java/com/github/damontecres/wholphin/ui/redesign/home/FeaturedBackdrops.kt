package com.github.damontecres.wholphin.ui.redesign.home

/*
 * How wide the image behind a featured title has to be. The server is asked for the size of each
 * candidate, only for those about to be shown, & the answers are kept on the device
 */

import com.github.damontecres.wholphin.data.model.BaseItem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.serialization.Serializable
import org.jellyfin.sdk.api.client.exception.InvalidStatusException
import org.jellyfin.sdk.model.api.ImageInfo
import org.jellyfin.sdk.model.api.ImageType
import timber.log.Timber
import java.util.UUID
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource

/** The least width of the image shown behind a title, lowest first */
@Serializable
enum class BackdropQuality(
    val minWidth: Int? = null,
) {
    ANY,
    HD(1280),
    FULL_HD(1920),
    QHD(2560),
    UHD(3840),
}

/** Asked at once */
private const val AT_ONCE = 4

/** The most asked for one choice of titles. Those already known do not count */
internal const val BACKDROPS_ASKED_MAX = 60

/** After this the titles found are enough: the Home does not wait longer */
private val PATIENCE = 5.seconds

/** The sizes kept, the oldest leave */
private const val REMEMBERED = 1000

/** The width of the image of each title, by the title & the tag of that image */
@Serializable
data class BackdropSizes(
    val widths: Map<String, Int> = emptyMap(),
) {
    fun with(new: Map<String, Int>) =
        BackdropSizes(
            (widths + new)
                .entries
                .toList()
                .takeLast(REMEMBERED)
                .associate { it.toPair() },
        )
}

private val BaseItem.backdropKey: String get() = "$id/${data.backdropImageTags?.firstOrNull()}"

/** The width of the image shown for this title, null if the server does not say */
private fun List<ImageInfo>.shownWidth(item: BaseItem): Int? {
    val backdrops = filter { it.imageType == ImageType.BACKDROP }
    val tag = item.data.backdropImageTags?.firstOrNull()
    val shown = backdrops.firstOrNull { it.imageTag == tag } ?: backdrops.firstOrNull { (it.imageIndex ?: 0) == 0 }
    return shown?.width?.takeIf { it > 0 }
}

/**
 * The titles [pick] chooses, all with an image at least [minWidth] wide: those which are not are
 * rejected & it chooses again. A title of unknown size is not shown
 *
 * @param pick the titles to show without those rejected, the same ones for the same rejected
 * @param images the server's answer for one title
 * @param keep told the sizes just learnt
 * @throws Exception if the server does not answer
 */
internal suspend fun wideBackdrops(
    minWidth: Int,
    known: BackdropSizes,
    images: suspend (UUID) -> List<ImageInfo>,
    keep: suspend (Map<String, Int>) -> Unit,
    pick: (rejected: Set<UUID>) -> List<BaseItem>,
): List<BaseItem> {
    val widths = known.widths.toMutableMap()
    val rejected = mutableSetOf<UUID>()
    val start = TimeSource.Monotonic.markNow()
    var asked = 0
    var answered = false
    while (true) {
        val chosen = pick(rejected)
        val narrow = chosen.filter { item -> widths[item.backdropKey]?.let { it < minWidth } == true }
        if (narrow.isNotEmpty()) {
            rejected += narrow.map { it.id }
            continue
        }
        val unknown = chosen.filter { it.backdropKey !in widths }
        if (unknown.isEmpty()) return chosen
        if (asked >= BACKDROPS_ASKED_MAX || start.elapsedNow() > PATIENCE) {
            rejected += unknown.map { it.id }
            continue
        }
        val now = unknown.take(minOf(AT_ONCE, BACKDROPS_ASKED_MAX - asked))
        asked += now.size
        val answers =
            coroutineScope {
                now
                    .map { item ->
                        async {
                            item to
                                try {
                                    Result.success(images(item.id).shownWidth(item))
                                } catch (ex: CancellationException) {
                                    throw ex
                                } catch (ex: Exception) {
                                    // Gone since it was listed: only this one is unknown
                                    if (ex is InvalidStatusException && ex.status == 404) {
                                        Result.success(null)
                                    } else {
                                        Result.failure(ex)
                                    }
                                }
                        }
                    }.awaitAll()
            }
        answered = answered || answers.any { it.second.isSuccess }
        val learnt = mutableMapOf<String, Int>()
        answers.forEach { (item, answer) ->
            val failure = answer.exceptionOrNull()
            if (failure != null) {
                // Never an answer: the server is not there
                if (!answered) throw failure
                Timber.w(failure, "No size of a featured image")
            }
            val width = answer.getOrNull()
            if (width == null) rejected += item.id else learnt[item.backdropKey] = width
        }
        widths += learnt
        if (learnt.isNotEmpty()) keep(learnt)
    }
}
