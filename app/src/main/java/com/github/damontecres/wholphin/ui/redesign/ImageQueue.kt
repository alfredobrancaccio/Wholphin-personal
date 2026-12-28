package com.github.damontecres.wholphin.ui.redesign

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.layout.LazyLayoutCacheWindow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import coil3.EventListener
import coil3.request.ErrorResult
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.roundToInt

/*
 * Wholphin-Personal redesign: in which order the images of a page arrive. The server is asked for a
 * few at a time: first the cards in sight, then the next ones, then logos & backdrop
 */

/**
 * What is past the edges is composed, and its images asked for, in the direction of travel. Wholphin's
 * grids go two screens ahead: here there are several rows at once, and little memory. A row which
 * does not move has one card ready past the edge, the others come when it starts: so there is room
 * for one more row
 */
@OptIn(ExperimentalFoundationApi::class)
private class RowWindow : LazyLayoutCacheWindow {
    lateinit var state: LazyListState

    override val isNonScrollCachingEnabled = true

    override fun Density.calculateAheadWindow(viewport: Int): Int {
        val moving = Snapshot.withoutReadObservation { state.isScrollInProgress }
        return (viewport * if (moving) .7f else .1f).roundToInt()
    }

    override fun Density.calculateBehindWindow(viewport: Int): Int = (viewport * .4f).roundToInt()
}

/** Two rows after the last one in sight, so that two quick presses find them ready, and the one just left */
@OptIn(ExperimentalFoundationApi::class)
private object PageWindow : LazyLayoutCacheWindow {
    override val isNonScrollCachingEnabled = true

    override fun Density.calculateAheadWindow(viewport: Int): Int = 400.dp.roundToPx()

    override fun Density.calculateBehindWindow(viewport: Int): Int = 200.dp.roundToPx()
}

/** For every row of cards: about five posters are ready after the last one in sight while it moves */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun rememberCardListState(): LazyListState {
    val window = remember { RowWindow() }
    return rememberLazyListState(cacheWindow = window).also { window.state = it }
}

/** For a page of those rows */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun rememberRowsListState(): LazyListState {
    // The list looks for it as soon as it is composed
    RowPrefetch.install(LocalView.current)
    return rememberLazyListState(cacheWindow = PageWindow)
}

/** How many images of cards are on their way: logos & backdrop wait for them */
internal object ImageQueue {
    private val cards = MutableStateFlow(0)

    /** Waits until no card is waiting for its image, but at most [ms]: nothing is held back forever */
    suspend fun afterCards(ms: Long) {
        withTimeoutOrNull(ms) { cards.first { it == 0 } }
    }

    /** One for each request, given to the image loader of the app */
    fun listener(): EventListener =
        object : EventListener() {
            private var counted = false

            // Only what is drawn by an AsyncImage has a target: logos, backdrops & prefetches do not
            override fun onStart(request: ImageRequest) {
                if (request.target == null || counted) return
                counted = true
                cards.update { it + 1 }
            }

            override fun onSuccess(
                request: ImageRequest,
                result: SuccessResult,
            ) = done()

            override fun onError(
                request: ImageRequest,
                result: ErrorResult,
            ) = done()

            override fun onCancel(request: ImageRequest) = done()

            private fun done() {
                if (!counted) return
                counted = false
                cards.update { it - 1 }
            }
        }
}
