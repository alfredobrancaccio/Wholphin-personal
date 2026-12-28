package com.github.damontecres.wholphin.ui.redesign

import android.view.Choreographer
import android.view.View
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.lazy.layout.PrefetchRequest
import androidx.compose.foundation.lazy.layout.PrefetchRequestScope
import androidx.compose.foundation.lazy.layout.PrefetchScheduler
import java.util.concurrent.TimeUnit
import androidx.compose.foundation.R as FoundationR

/** What a page of rows is prepared by: lists look for it in their view */
@OptIn(ExperimentalFoundationApi::class)
internal interface PagePrefetch : PrefetchScheduler

/**
 * Prepares rows & cards in the time a frame has left, as Compose does. But Compose remembers how long
 * each step took, and never tries again one which once took longer than a frame, as all do when the
 * app has just started on a slow device: from then on no row would be ready before it is seen. Here
 * what does not go on gets more time, while every page stands still
 */
@OptIn(ExperimentalFoundationApi::class)
internal class RowPrefetch(
    private val view: View,
    private val still: () -> Boolean = PageScroll::isStill,
) : PagePrefetch,
    PrefetchRequestScope,
    Runnable,
    Choreographer.FrameCallback {
    private val requests = ArrayDeque<PrefetchRequest>()
    private val frameNanos = (NANOS_IN_SECOND / (view.display?.refreshRate?.takeIf { it > 0 } ?: 60f)).toLong()
    private var scheduled = false
    private var frameStart = 0L
    private var until = 0L

    /** For how many frames the first of the [requests] has been going on */
    private var tries = 0

    override fun availableTimeNanos(): Long = (until - System.nanoTime()).coerceAtLeast(0)

    override fun schedulePrefetch(prefetchRequest: PrefetchRequest) {
        requests += prefetchRequest
        if (!scheduled) {
            scheduled = true
            view.post(this)
        }
    }

    override fun doFrame(frameTimeNanos: Long) {
        frameStart = frameTimeNanos
        // After what the frame itself has to do
        view.post(this)
    }

    override fun run() {
        if (!view.isAttachedToWindow || view.windowVisibility != View.VISIBLE) {
            // The next request starts it again
            scheduled = false
            return
        }
        val now = System.nanoTime()
        until = minOf(maxOf(frameStart, TimeUnit.MILLISECONDS.toNanos(view.drawingTime)), now) + frameNanos
        if (still()) {
            // Nothing has been drawn for a while
            if (until + frameNanos < now) until = now + frameNanos
            if (tries > PATIENCE) until = maxOf(until, now + frameNanos * (tries - PATIENCE))
        }
        while (requests.isNotEmpty() && availableTimeNanos() > 0) {
            if (with(requests.first()) { execute() }) break
            requests.removeFirst()
            tries = 0
        }
        if (requests.isEmpty()) {
            scheduled = false
        } else {
            tries = if (still()) tries + 1 else 0
            Choreographer.getInstance().postFrameCallback(this)
        }
    }

    companion object {
        /** In frames: a row which goes on takes fewer */
        private const val PATIENCE = 12
        private const val NANOS_IN_SECOND = 1_000_000_000f

        /** Before the first list of a page is there */
        fun install(view: View) {
            if (view.getTag(FoundationR.id.compose_prefetch_scheduler) !is PagePrefetch) {
                view.setTag(FoundationR.id.compose_prefetch_scheduler, RowPrefetch(view))
            }
        }
    }
}
