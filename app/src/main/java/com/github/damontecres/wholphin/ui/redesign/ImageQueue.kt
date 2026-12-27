package com.github.damontecres.wholphin.ui.redesign

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.layout.LazyLayoutCacheWindow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import coil3.EventListener
import coil3.request.ErrorResult
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withTimeoutOrNull

/*
 * Wholphin-Personal redesign: in which order the images of a page arrive. The server is asked for a
 * few at a time: first the cards in sight, then the next ones, then logos & backdrop
 */

/**
 * What is past the edges is composed, and its images asked for, in the direction of travel. Wholphin's
 * grids go two screens ahead: here there are several rows at once, and little memory
 */
@OptIn(ExperimentalFoundationApi::class)
private val RowWindow = LazyLayoutCacheWindow(aheadFraction = .7f, behindFraction = .4f)

/** Of the page's height: the row after the last one in sight, and the one just left */
@OptIn(ExperimentalFoundationApi::class)
private val PageWindow = LazyLayoutCacheWindow(aheadFraction = .5f, behindFraction = .4f)

/** For every row of cards: about five posters are ready after the last one in sight */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun rememberCardListState(): LazyListState = rememberLazyListState(cacheWindow = RowWindow)

/** For a page of those rows */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun rememberRowsListState(): LazyListState = rememberLazyListState(cacheWindow = PageWindow)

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
