package com.github.damontecres.wholphin.ui.redesign

import android.content.Context
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import coil3.Image
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.size.Scale
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.services.ImageUrlService
import com.github.damontecres.wholphin.ui.LocalImageUrlService
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withTimeoutOrNull
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.ImageType

/** The large logo is the tallest and widest one, the compact story uses the same image */
internal val LogoHeight = 90.dp
internal val LogoMaxWidth = 420.dp

private const val MAX_BYTES = 12L * 1024 * 1024

/**
 * The cards from the focused one onwards whose logos are loaded ahead, one row: with the rows on
 * screen they stay well within [MAX_BYTES], about 20 of the largest ones
 */
private const val AHEAD = 6
private const val PREFETCHES = 2
private const val POSTERS_WAIT_MS = 600L
private const val POSTERS_POLL_MS = 50L

internal sealed interface Logo {
    data class Ready(
        val image: Image,
    ) : Logo

    data object Failed : Logo
}

/**
 * The decoded logos, kept for the whole app so that one which was already loaded is drawn in the
 * same frame as the focus, also on the page opened from its card. Only used on the main thread
 */
internal object Logos {
    private val scope = MainScope()
    private val loaded = mutableStateMapOf<String, Logo>()
    private val running = mutableStateMapOf<String, Job>()
    private val oldestFirst = LinkedHashMap<String, Long>(16, .75f, true)
    private val prefetches = Semaphore(PREFETCHES)

    operator fun get(url: String): Logo? = loaded[url]

    /** Loads the logo unless it is there, a failed one is tried again. Cancelling only stops waiting */
    suspend fun load(
        context: Context,
        url: String,
        size: IntSize,
    ) {
        if (loaded[url] is Logo.Ready) {
            oldestFirst[url] // Used now
            return
        }
        val app = context.applicationContext
        val job =
            running[url] ?: scope
                .launch {
                    val request =
                        ImageRequest
                            .Builder(app)
                            .data(url)
                            .size(size.width, size.height)
                            .scale(Scale.FIT)
                            .build()
                    val result = SingletonImageLoader.get(app).execute(request)
                    if (result is SuccessResult) {
                        keep(url, result.image)
                    } else {
                        loaded[url] = Logo.Failed
                    }
                    running.remove(url)
                }.also { if (!it.isCompleted) running[url] = it }
        job.join()
    }

    private fun keep(
        url: String,
        image: Image,
    ) {
        loaded[url] = Logo.Ready(image)
        oldestFirst[url] = image.size
        var total = oldestFirst.values.sum()
        val oldest = oldestFirst.entries.iterator()
        while (total > MAX_BYTES && oldestFirst.size > 1) {
            val entry = oldest.next()
            total -= entry.value
            loaded.remove(entry.key)
            oldest.remove()
        }
    }

    /**
     * While a row is on screen: loads the logos of the first visible cards and of the next ones in
     * the direction of travel, [AHEAD] in all, two at a time and after the posters. Each set of cards
     * is loaded once: a logo dropped from the cache is asked for again only when the set changes
     */
    suspend fun prefetch(
        context: Context,
        listState: LazyListState,
        logos: List<String?>,
        posters: List<String?>,
        size: IntSize,
    ) = coroutineScope {
        fun visible() = listState.layoutInfo.visibleItemsInfo.map { it.index }
        var start = 0
        var forward = true

        fun wanted(): IntProgression {
            val visible = visible()
            if (visible.isEmpty()) return IntRange.EMPTY
            if (visible.first() != start) {
                forward = visible.first() > start
                start = visible.first()
            }
            // The focused card is the first or the second visible one
            return if (forward) {
                visible.first()..(visible.first() + AHEAD - 1).coerceAtMost(logos.lastIndex)
            } else {
                (visible.first() + 1).coerceAtMost(logos.lastIndex) downTo (visible.first() + 2 - AHEAD).coerceAtLeast(0)
            }
        }

        val shown = snapshotFlow { visible() }.first { it.isNotEmpty() }
        val cache = SingletonImageLoader.get(context).memoryCache
        withTimeoutOrNull(POSTERS_WAIT_MS) {
            while (cache != null && !cache.keys.map { it.key }.containsAll(shown.mapNotNull { posters.getOrNull(it) })) {
                delay(POSTERS_POLL_MS)
            }
        }
        snapshotFlow { wanted() }.collectLatest { range ->
            val missing = range.mapNotNull { logos.getOrNull(it) }.filter { it !in loaded }
            coroutineScope {
                missing.forEach { url -> launch { prefetches.withPermit { load(context, url, size) } } }
            }
        }
    }

    /** For tests */
    fun clear() {
        running.values.forEach { it.cancel() }
        running.clear()
        loaded.clear()
        oldestFirst.clear()
    }
}

internal fun logoSize(density: Density): IntSize = with(density) { IntSize(LogoMaxWidth.roundToPx(), LogoHeight.roundToPx()) }

/** Like the app's `rememberLogoUrl`, but asking the server for the size shown, not the original */
internal fun sizedLogoUrl(
    imageUrlService: ImageUrlService,
    item: BaseItem,
    size: IntSize,
): String? {
    val ofSeries =
        (item.type == BaseItemKind.EPISODE || item.type == BaseItemKind.SEASON) &&
            item.data.seriesId != null &&
            item.data.parentLogoImageTag != null
    val id =
        when {
            ofSeries -> item.data.seriesId!!
            ImageType.LOGO in item.data.imageTags.orEmpty() -> item.id
            else -> return null
        }
    val tag =
        if (ofSeries) {
            item.data.parentLogoImageTag.takeIf { item.data.parentLogoItemId == item.data.seriesId }
        } else {
            item.data.imageTags?.get(ImageType.LOGO)
        }
    return imageUrlService.getItemImageUrl(
        itemId = id,
        imageType = ImageType.LOGO,
        tag = tag,
        maxWidth = size.width,
        maxHeight = size.height,
    )
}

@Composable
internal fun rememberSizedLogoUrl(item: BaseItem): String? {
    val imageUrlService = LocalImageUrlService.current
    val density = LocalDensity.current
    return remember(item.id, density) { sizedLogoUrl(imageUrlService, item, logoSize(density)) }
}

/** The server's images of people & extras come without a size, this asks for the card's one */
internal fun sizedImageUrl(
    url: String?,
    height: Int,
): String? =
    if (url != null && "/Items/" in url && "fillHeight=" !in url) {
        url
            .toUri()
            .buildUpon()
            .appendQueryParameter("fillHeight", height.toString())
            .toString()
    } else {
        url
    }
