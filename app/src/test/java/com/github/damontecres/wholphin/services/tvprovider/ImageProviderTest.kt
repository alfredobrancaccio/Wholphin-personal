package com.github.damontecres.wholphin.services.tvprovider

import com.sun.net.httpserver.HttpServer
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.Request
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.io.IOException
import java.net.InetSocketAddress

class ImageProviderTest {
    @Test
    fun onlyTheSavedServers() {
        val servers = listOf("http://media.lan:8096", "https://example.invalid/jellyfin/")

        fun allowed(url: String) = isOfServer(url.toHttpUrl(), servers)
        assertEquals(true, allowed("http://media.lan:8096/Items/1/Images/Primary?maxWidth=300"))
        assertEquals(true, allowed("https://example.invalid/jellyfin/Items/1/Images/Primary"))
        assertEquals(false, allowed("https://media.lan:8096/Items/1"))
        assertEquals(false, allowed("http://media.lan/Items/1"))
        assertEquals(false, allowed("http://media.lan.evil.invalid:8096/Items/1"))
        assertEquals(false, allowed("http://media.lan:8096@evil.invalid/Items/1"))
        assertEquals(false, allowed("https://example.invalid/other"))
        assertEquals(false, allowed("https://example.invalid/jellyfin/../other"))
    }

    @Test
    fun aRedirectStaysOnASavedServer() {
        var elsewhereAsked = 0
        val elsewhere =
            server { exchange ->
                elsewhereAsked++
                exchange.sendResponseHeaders(200, -1)
            }
        val saved =
            server { exchange ->
                val path = exchange.requestURI.path
                if (path == "/image") {
                    exchange.sendResponseHeaders(200, -1)
                } else {
                    val to = if (path == "/away") "http://127.0.0.1:${elsewhere.address.port}/image" else "/image"
                    exchange.responseHeaders.add("Location", to)
                    exchange.sendResponseHeaders(302, -1)
                }
            }
        try {
            val base = "http://127.0.0.1:${saved.address.port}"
            val client = imageClient { listOf(base) }

            fun get(path: String) = client.newCall(Request.Builder().url(base + path).build()).execute().use { it.code }
            assertEquals(200, get("/here"))
            assertThrows(IOException::class.java) { get("/away") }
            assertEquals(0, elsewhereAsked)
        } finally {
            saved.stop(0)
            elsewhere.stop(0)
        }
    }

    private fun server(handle: (com.sun.net.httpserver.HttpExchange) -> Unit) =
        HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0).apply {
            createContext("/") { exchange -> exchange.use { handle(it) } }
            start()
        }
}
