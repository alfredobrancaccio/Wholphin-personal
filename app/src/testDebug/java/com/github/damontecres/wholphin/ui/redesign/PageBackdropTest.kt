package com.github.damontecres.wholphin.ui.redesign

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.test.junit4.createComposeRule
import coil3.network.HttpException
import coil3.network.NetworkResponse
import com.github.damontecres.wholphin.services.BackdropWanted
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.random.Random

/** Which images the full screen backdrop asks for, and how many it keeps */
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@RunWith(RobolectricTestRunner::class)
class PageBackdropTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private val state = PageBackdropState()
    private val wanted = MutableStateFlow<BackdropWanted?>(null)
    private val asked = mutableListOf<String>()
    private val late = mutableMapOf<String, CompletableDeferred<Unit>>()
    private lateinit var scope: CoroutineScope

    @Before
    fun start() {
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            scope = rememberCoroutineScope()
            PageBackdropImages(state)
        }
        scope.launch {
            state.follow(wanted, scope) {
                asked += it.itemId
                late[it.itemId]?.await()
                if (it.itemId ==
                    "none"
                ) {
                    null
                } else {
                    BackdropImage(it.itemId, Bitmap.createBitmap(16, 9, Bitmap.Config.ARGB_8888).asImageBitmap())
                }
            }
        }
        elapse(50)
    }

    private fun elapse(ms: Long) {
        composeTestRule.mainClock.advanceTimeBy(ms)
        composeTestRule.waitForIdle()
    }

    private fun want(id: String) {
        wanted.value = BackdropWanted(id) { _, _ -> id }
        elapse(32)
    }

    /** The images there are, the ones fading away with a minus */
    private fun shown() = state.layers.map { (if (it.goal == 0f) "-" else "") + it.image.itemId }

    @Test
    fun theFirstIsNotWaitedForAndTheNextComesInAsSoonAsTheFocusRests() {
        want("a")
        assertEquals(listOf("a"), asked)
        elapse(500)
        assertEquals(listOf("a"), shown())
        want("b")
        elapse(BACKDROP_REST_MS)
        assertEquals("b", shown().last())
        elapse(500)
        assertEquals(listOf("b"), shown())
        assertEquals(
            1f,
            state.layers
                .single()
                .alpha.value,
        )
    }

    @Test
    fun theImageGoesAtTheFirstMoveAndItsColorsStay() {
        want("a")
        elapse(500)
        val colors = state.colors
        want("b")
        // At once, not when the next one is ready
        assertEquals(listOf("-a"), shown())
        assertTrue(state.layers[0].alpha.value < 1f)
        for (id in listOf("c", "d", "e")) {
            want(id)
            elapse(110)
        }
        assertEquals(emptyList<String>(), shown())
        assertEquals(colors, state.colors)
        // None of the titles passed by was asked for
        elapse(1000)
        assertEquals(listOf("a", "e"), asked)
        assertEquals(listOf("e"), shown())
        assertTrue(state.colors != colors)
    }

    @Test
    fun aLateImageLeavesTheColorsOfTheLastOne() {
        want("a")
        elapse(500)
        val colors = state.colors
        late["b"] = CompletableDeferred()
        want("b")
        elapse(5000)
        assertEquals(emptyList<String>(), shown())
        assertEquals(colors, state.colors)
        // No longer wanted before it was ready: it never shows
        want("c")
        late["b"]!!.complete(Unit)
        elapse(1000)
        assertEquals(listOf("c"), shown())
    }

    @Test
    fun backBeforeItHasGone() {
        want("a")
        elapse(500)
        want("b")
        elapse(60)
        want("a")
        elapse(500)
        assertEquals(listOf("a"), shown())
        assertEquals(
            1f,
            state.layers
                .single()
                .alpha.value,
        )
        assertEquals(listOf("a"), asked)
    }

    @Test
    fun neverMoreThanTwoImages() {
        val random = Random(7)
        want("a")
        repeat(200) {
            want("t${random.nextInt(5)}")
            repeat(random.nextInt(40)) {
                elapse(16)
                assertTrue("${shown()}", state.layers.size <= 2)
            }
        }
        want("z")
        elapse(2000)
        assertEquals(listOf("z"), shown())
    }

    @Test
    fun withoutAnImageTheColorsAndWithoutATitleThePlainBackground() {
        want("a")
        elapse(500)
        want("none")
        elapse(1000)
        assertEquals(emptyList<String>(), shown())
        assertTrue(!state.isEmpty)
        wanted.value = null
        elapse(1000)
        assertTrue(state.isEmpty)
        want("b")
        elapse(1000)
        assertEquals(listOf("b"), shown())
        state.drop()
        assertTrue(state.isEmpty)
    }

    /** Whatever the image, what is behind the page is neither black nor white, and has its hue */
    @Test
    fun theColorsAreTheOnesOfTheImage() {
        val image = Bitmap.createBitmap(192, 108, Bitmap.Config.ARGB_8888)
        image.eraseColor(0xFF04060A.toInt())
        Canvas(image).drawRect(96f, 0f, 192f, 108f, Paint().apply { color = 0xFFFF9020.toInt() })
        val colors = imageColors(image)
        assertTrue(colors.width <= 128)
        val left = Color(colors.getPixel(2, colors.height / 2))
        val right = Color(colors.getPixel(colors.width - 3, colors.height / 2))
        assertTrue("$left", maxOf(left.red, left.green, left.blue) > .12f)
        assertTrue("$right", right.red > right.blue + .3f && right.luminance() < .4f)
    }

    @Test
    fun theVeilIsDarkWhateverTheImage() {
        listOf(0xFFFF2020, 0xFFFFFFFF, 0xFF20FF40, 0xFF000000).forEach { color ->
            val image = Bitmap.createBitmap(32, 32, Bitmap.Config.ARGB_8888).apply { eraseColor(color.toInt()) }
            val veil: Color = veilColor(image)
            assertTrue("$veil", veil.luminance() < .01f)
        }
    }

    @Test
    fun aFailedImageIsAskedForAgainTwiceAndThenGivenUp() {
        val times = mutableListOf<String>()
        var works = 1

        fun load(wanted: BackdropWanted): suspend (Int) -> BackdropAnswer =
            { attempt ->
                times += "${wanted.itemId}$attempt"
                if (attempt == works) {
                    BackdropAnswer(BackdropImage(wanted.itemId, Bitmap.createBitmap(16, 9, Bitmap.Config.ARGB_8888).asImageBitmap()))
                } else {
                    BackdropAnswer(failure = BackdropFailure(java.net.SocketTimeoutException("http://server")))
                }
            }
        val flow = MutableStateFlow<BackdropWanted?>(null)
        val page = PageBackdropState()
        scope.launch { page.follow(flow, scope) { askBackdrop(it.itemId, 1920, 1080, ask = load(it)) } }

        fun want(id: String) {
            flow.value = BackdropWanted(id) { _, _ -> id }
            elapse(100)
        }
        want("a")
        assertTrue(page.layers.isEmpty())
        elapse(2_000)
        assertEquals(listOf("a0", "a1"), times)
        assertEquals(
            "a",
            page.layers
                .single()
                .image.itemId,
        )

        // Never more than three times
        works = 9
        want("b")
        elapse(20_000)
        assertEquals(listOf("a0", "a1", "b0", "b1", "b2"), times)

        // Another title cancels what was left
        times.clear()
        want("c")
        elapse(400)
        want("d")
        elapse(20_000)
        assertEquals(listOf("c0", "d0", "d1", "d2"), times)
    }

    @Test
    fun theLogHasNoAddress() {
        val failure = BackdropFailure(java.io.IOException("http://server/x?secret", java.net.SocketTimeoutException("server")))
        assertEquals("IOException < SocketTimeoutException", failure.toString())
        assertFalse(failure.isFinal)

        fun http(code: Int) = BackdropFailure(HttpException(NetworkResponse(code)))
        assertEquals("HTTP 404", http(404).toString())
        assertTrue(http(404).isFinal)
        assertFalse(http(500).isFinal)
    }

    @Test
    fun backdropsAreJpegs() {
        assertEquals(
            "http://server/Items/1/Images/Backdrop?quality=90&tag=a&format=Jpg",
            lightBackdropUrl("http://server/Items/1/Images/Backdrop?quality=96&tag=a")!!.let {
                val url = it.toHttpUrl()
                "http://server${url.encodedPath}?quality=${url.queryParameter("quality")}&tag=${url.queryParameter("tag")}" +
                    "&format=${url.queryParameter("format")}"
            },
        )
        assertEquals(null, lightBackdropUrl(null))
    }

    /** A server which takes its time, as with a very large image */
    @Test
    fun onlyBackdropsWaitLongerForTheServer() {
        val server = java.net.ServerSocket(0, 5, java.net.InetAddress.getLoopbackAddress())
        val heads = java.util.concurrent.CopyOnWriteArrayList<String>()
        val answers =
            kotlin.concurrent.thread(isDaemon = true) {
                runCatching {
                    while (true) {
                        val socket = server.accept()
                        kotlin.concurrent.thread(isDaemon = true) {
                            runCatching {
                                socket.use {
                                    val reader = it.getInputStream().bufferedReader()
                                    heads += generateSequence { reader.readLine().takeIf { line -> !line.isNullOrEmpty() } }.joinToString()
                                    Thread.sleep(700)
                                    it.getOutputStream().write(
                                        "HTTP/1.1 200 OK\r\nContent-Length: 0\r\nConnection: close\r\n\r\n".toByteArray(),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        val client =
            OkHttpClient
                .Builder()
                .proxy(java.net.Proxy.NO_PROXY)
                .retryOnConnectionFailure(false)
                .readTimeout(200, java.util.concurrent.TimeUnit.MILLISECONDS)
                .build()
                .withPatientBackdrops(10_000)
        val plain = Request.Builder().url("http://localhost:${server.localPort}/").build()
        val patient =
            plain
                .newBuilder()
                .apply { PatientHeaders.asMap().forEach { (name, values) -> header(name, values.single()) } }
                .build()
        assertTrue(runCatching { client.newCall(plain).execute() }.exceptionOrNull() is java.net.SocketTimeoutException)
        client.newCall(patient).execute().use { assertEquals(200, it.code) }
        server.close()
        answers.join(1_000)
        assertFalse(heads.any { "Wholphin" in it })
    }
}
