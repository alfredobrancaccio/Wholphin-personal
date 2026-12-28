package com.github.damontecres.wholphin.ui.redesign

import android.app.Activity
import android.view.View
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.lazy.layout.PrefetchRequest
import androidx.compose.foundation.lazy.layout.PrefetchRequestScope
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowChoreographer
import java.lang.reflect.Proxy
import java.time.Duration

@OptIn(ExperimentalFoundationApi::class)
@Config(sdk = [34])
@RunWith(RobolectricTestRunner::class)
class RowPrefetchTest {
    /** Goes on only with more time than it once took, as those of Compose */
    private class Slow(
        needs: Long,
    ) {
        var tries = 0
        var done = false

        // Compose does not let others implement it
        val request =
            Proxy.newProxyInstance(javaClass.classLoader, arrayOf(PrefetchRequest::class.java)) { _, _, arguments ->
                tries++
                done = (arguments[0] as PrefetchRequestScope).availableTimeNanos() > needs
                !done
            } as PrefetchRequest
    }

    private val view: View =
        Robolectric.buildActivity(Activity::class.java).setup().get().let { activity ->
            // Robolectric says no window is ever visible
            object : View(activity) {
                override fun getWindowVisibility() = VISIBLE
            }.also { activity.setContentView(it) }
        }

    @Before
    fun aFrameAtATime() {
        ShadowChoreographer.setPaused(true)
        ShadowChoreographer.setFrameDelay(Duration.ofMillis(16))
    }

    private fun frames(times: Int) = repeat(times) { shadowOf(view.context.mainLooper).idleFor(Duration.ofMillis(16)) }

    @Test
    fun whatOnceTookLongerThanAFrameIsStillPrepared() {
        val slow = Slow(needs = 60_000_000)
        val next = Slow(needs = 0)
        RowPrefetch(view) { true }.apply {
            schedulePrefetch(slow.request)
            schedulePrefetch(next.request)
        }
        frames(60)
        assertTrue(slow.done && next.done)
        // Not at the first chance: a press would have to wait for it
        assertTrue("${slow.tries}", slow.tries > 12)
    }

    @Test
    fun neverWhileAPageMoves() {
        val slow = Slow(needs = 60_000_000)
        var still = false
        RowPrefetch(view) { still }.schedulePrefetch(slow.request)
        frames(60)
        assertEquals(false, slow.done)
        still = true
        frames(60)
        assertTrue(slow.done)
    }
}
