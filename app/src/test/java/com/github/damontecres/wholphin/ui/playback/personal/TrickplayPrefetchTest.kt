package com.github.damontecres.wholphin.ui.playback.personal

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import coil3.ImageLoader
import coil3.decode.Decoder
import coil3.disk.DiskCache
import coil3.memory.MemoryCache
import coil3.network.ConnectivityChecker
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Path.Companion.toOkioPath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class TrickplayPrefetchTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val requested = mutableListOf<String>()
    private var decoded = 0

    private val client =
        OkHttpClient
            .Builder()
            .addInterceptor {
                requested.add(it.request().url.toString())
                Response
                    .Builder()
                    .request(it.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body(ByteArray(64).toResponseBody("image/jpeg".toMediaType()))
                    .build()
            }.build()

    private fun imageLoader(diskCache: Boolean) =
        ImageLoader
            .Builder(context)
            .memoryCache(MemoryCache.Builder().maxSizeBytes(64L * 1024 * 1024).build())
            .diskCache(
                if (diskCache) {
                    DiskCache.Builder().directory(folder.newFolder().toOkioPath()).build()
                } else {
                    null
                },
            ).components {
                add(
                    OkHttpNetworkFetcherFactory(
                        callFactory = { client },
                        connectivityChecker = { ConnectivityChecker { true } },
                    ),
                )
                // The decoders of the app, which must not be reached
                add(
                    Decoder.Factory { _, _, _ ->
                        decoded++
                        null
                    },
                )
            }.build()

    private val urls = (0..2).map { "http://server/Videos/id/Trickplay/320/$it.jpg" }

    @Test
    fun sheetsDownloadedAheadAreNeitherDecodedNorKeptInMemory() {
        val loader = imageLoader(diskCache = true)
        runBlocking { prefetchToDiskCache(context, loader, urls) }

        assertEquals(urls, requested)
        assertEquals(0, decoded)
        assertEquals(0L, loader.memoryCache!!.size)
        urls.forEach { url -> loader.diskCache!!.openSnapshot(url).use { assertNotNull(url, it) } }
    }

    @Test
    fun nothingIsDownloadedWithoutADiskCache() {
        runBlocking { prefetchToDiskCache(context, imageLoader(diskCache = false), urls) }
        assertEquals(emptyList<String>(), requested)
    }

    @Test
    fun theSheetOfTheStartPositionComesFirst() {
        assertEquals(listOf(2, 3, 0, 1), trickplayPrefetchOrder(4, 2))
        assertEquals(listOf(0, 1), trickplayPrefetchOrder(2, 0))
        // Past the last one
        assertEquals(listOf(1, 0), trickplayPrefetchOrder(2, 7))
        assertEquals(emptyList<Int>(), trickplayPrefetchOrder(0, 0))
    }
}
