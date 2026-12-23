package com.github.damontecres.wholphin.ui.playback.personal

/*
 * Wholphin-Personal: the trickplay sheets downloaded ahead of time. See personal/docs/PLAYBACK_UI.md
 */

import android.content.Context
import coil3.ImageLoader
import coil3.decode.BlackholeDecoder
import coil3.request.CachePolicy
import coil3.request.ImageRequest

/** The order to download [sheetCount] sheets in: from the one of the start position to the end, then the earlier ones */
internal fun trickplayPrefetchOrder(
    sheetCount: Int,
    firstSheet: Int,
): List<Int> {
    if (sheetCount <= 0) return emptyList()
    val first = firstSheet.coerceIn(0, sheetCount - 1)
    return List(sheetCount) { (first + it) % sheetCount }
}

/**
 * Downloads [urls] into the disk cache only: nothing is decoded nor kept in memory. One at a time, so that the video
 * comes first on the network. Without a disk cache nothing is downloaded.
 */
internal suspend fun prefetchToDiskCache(
    context: Context,
    imageLoader: ImageLoader,
    urls: List<String>,
) {
    if (imageLoader.diskCache == null) return
    urls.forEach { url ->
        imageLoader.execute(
            ImageRequest
                .Builder(context)
                .data(url)
                .memoryCachePolicy(CachePolicy.DISABLED)
                .decoderFactory(BlackholeDecoder.Factory())
                .build(),
        )
    }
}
