package com.github.damontecres.wholphin.ui.redesign

import android.graphics.Bitmap
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.test.junit4.createComposeRule
import com.github.damontecres.wholphin.services.BackdropWanted
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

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

    private fun shown() = state.previous?.itemId to state.current?.itemId

    @Test
    fun theFirstIsNotWaitedForAndTheOthersCross() {
        want("a")
        assertEquals(listOf("a"), asked)
        elapse(500)
        assertEquals(null to "a", shown())
        want("b")
        // The one before stays until the new one is ready, then the two cross and only one is kept
        assertEquals(null to "a", shown())
        elapse(BACKDROP_REST_MS)
        assertEquals("a" to "b", shown())
        elapse(500)
        assertEquals(null to "b", shown())
    }

    @Test
    fun theTitlesPassedByAreNeverAskedFor() {
        want("a")
        elapse(500)
        for (id in listOf("b", "c", "d", "e")) {
            want(id)
            elapse(60)
            assertEquals("a", state.current?.itemId)
        }
        elapse(1000)
        assertEquals(listOf("a", "e"), asked)
        assertEquals(null to "e", shown())
    }

    @Test
    fun aLateImageLeavesTheLastOne() {
        want("a")
        elapse(500)
        late["b"] = CompletableDeferred()
        want("b")
        elapse(5000)
        assertEquals(null to "a", shown())
        // No longer wanted before it was ready: it never shows
        want("c")
        late["b"]!!.complete(Unit)
        elapse(1000)
        assertEquals(null to "c", shown())
    }

    @Test
    fun neverMoreThanTwoImages() {
        want("a")
        elapse(500)
        want("b")
        elapse(BACKDROP_REST_MS)
        want("c")
        // While two are crossing the third is not even asked for
        elapse(BACKDROP_REST_MS)
        assertEquals("a" to "b", shown())
        assertEquals(listOf("a", "b"), asked)
        elapse(1000)
        assertEquals(null to "c", shown())
    }

    @Test
    fun withoutAnImageThePlainBackground() {
        want("a")
        elapse(500)
        want("none")
        elapse(1000)
        assertEquals(null to null, shown())
        want("b")
        elapse(1000)
        assertEquals("b", state.current?.itemId)
        state.drop()
        assertNull(state.current)
    }

    @Test
    fun theVeilIsDarkWhateverTheImage() {
        listOf(0xFFFF2020, 0xFFFFFFFF, 0xFF20FF40, 0xFF000000).forEach { color ->
            val image = Bitmap.createBitmap(32, 32, Bitmap.Config.ARGB_8888).apply { eraseColor(color.toInt()) }
            val veil: Color = veilColor(image)
            assertTrue("$veil", veil.luminance() < .01f)
        }
    }
}
