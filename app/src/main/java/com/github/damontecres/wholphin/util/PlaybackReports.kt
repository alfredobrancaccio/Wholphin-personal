package com.github.damontecres.wholphin.util

/*
 * Wholphin-Personal: the reports of what was played reach the server one at a time & in their order.
 * Until it has answered to the end of a playback, the pages show the point just left
 */

import androidx.annotation.VisibleForTesting
import com.github.damontecres.wholphin.data.model.BaseItem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import org.jellyfin.sdk.api.client.exception.ApiClientException
import org.jellyfin.sdk.api.client.exception.InvalidStatusException
import org.jellyfin.sdk.model.api.UserItemDataDto
import org.jellyfin.sdk.model.extensions.inWholeTicks
import timber.log.Timber
import java.io.IOException
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/** A playback ended: [answered] once the server has had its last word about it */
data class PlaybackChange(
    val itemId: UUID,
    val seriesId: UUID?,
    val answered: Boolean,
    /** What the server says of the title, once it has answered */
    val userData: UserItemDataDto? = null,
)

object PlaybackReports {
    private val RETRY_AFTER = listOf(2.seconds, 5.seconds, 10.seconds)
    private val PATIENCE = 15.seconds

    private class Report(
        val session: Any,
        /** A newer one of the same session takes the place of one still waiting */
        val progress: Boolean,
        val send: suspend () -> Unit,
    )

    private class Left(
        val session: Any,
        val positionMs: Long,
    )

    private var scope = CoroutineScope(SupervisorJob())
    private val waiting = ArrayDeque<Report>()
    private var sending = false
    private val latest = ConcurrentHashMap<UUID, Any>()
    private val left = ConcurrentHashMap<UUID, Left>()

    private val _changes = MutableSharedFlow<PlaybackChange>(extraBufferCapacity = 32, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    val changes: SharedFlow<PlaybackChange> = _changes

    /** Goes up at each change: an answer asked for before may be old */
    @Volatile
    var version = 0
        private set

    /** Where [itemId] was left, while the server has not answered yet */
    fun leftAt(itemId: UUID): Long? = left[itemId]?.positionMs

    /** [session] is now the newest viewing of [itemId] */
    fun opened(
        session: Any,
        itemId: UUID,
    ) {
        latest[itemId] = session
    }

    fun report(
        session: Any,
        progress: Boolean,
        send: suspend () -> Unit,
    ) = enqueue(Report(session, progress, send))

    /**
     * The last report of [session]: those still waiting are dropped
     *
     * @param then run after the server has answered, or after the last attempt
     */
    fun ended(
        session: Any,
        itemId: UUID,
        seriesId: UUID?,
        positionMs: Long?,
        send: suspend () -> Unit,
        read: suspend () -> UserItemDataDto?,
        then: (suspend () -> Unit)?,
    ) {
        synchronized(waiting) { waiting.removeAll { it.session === session } }
        if (positionMs != null) {
            left[itemId] = Left(session, positionMs)
            changed(PlaybackChange(itemId, seriesId, answered = false))
        }
        end(Ending(session, itemId, seriesId, send, read, then), 0)
    }

    private class Ending(
        val session: Any,
        val itemId: UUID,
        val seriesId: UUID?,
        val send: suspend () -> Unit,
        val read: suspend () -> UserItemDataDto?,
        val then: (suspend () -> Unit)?,
    )

    private fun end(
        ending: Ending,
        attempt: Int,
    ) {
        enqueue(
            Report(ending.session, false) {
                val failure =
                    try {
                        withTimeout(PATIENCE) { ending.send() }
                        null
                    } catch (ex: Exception) {
                        Timber.w(ex, "Could not report the end of %s", ending.itemId)
                        ex
                    }
                // Not in the queue: what follows asks the server for other things
                scope.launch(WholphinDispatchers.IO) {
                    if (failure != null && worthRetrying(failure) && attempt < RETRY_AFTER.size) {
                        delay(RETRY_AFTER[attempt])
                        // Never over a newer viewing of the same title
                        if (latest[ending.itemId] === ending.session) {
                            end(ending, attempt + 1)
                            return@launch
                        }
                    }
                    finished(ending)
                }
            },
        )
    }

    private suspend fun finished(ending: Ending) {
        val point = left[ending.itemId]
        if (point != null && point.session === ending.session) left.remove(ending.itemId, point)
        publish(ending)
        ending.then?.let {
            it()
            publish(ending)
        }
    }

    private suspend fun publish(ending: Ending) {
        val userData =
            try {
                withTimeout(PATIENCE) { ending.read() }
            } catch (ex: Exception) {
                Timber.w(ex, "Could not read %s again", ending.itemId)
                null
            }
        changed(PlaybackChange(ending.itemId, ending.seriesId, answered = true, userData = userData))
    }

    private fun worthRetrying(ex: Exception) =
        when (ex) {
            is InvalidStatusException -> ex.status >= 500
            is ApiClientException, is IOException, is kotlinx.coroutines.TimeoutCancellationException -> true
            else -> false
        }

    private fun changed(change: PlaybackChange) {
        version++
        _changes.tryEmit(change)
    }

    private fun enqueue(report: Report) {
        synchronized(waiting) {
            if (report.progress) waiting.removeAll { it.progress && it.session === report.session }
            waiting.addLast(report)
            if (sending) return
            sending = true
        }
        scope.launch(WholphinDispatchers.IO) { drain() }
    }

    private suspend fun drain() {
        while (true) {
            val next =
                synchronized(waiting) {
                    waiting.removeFirstOrNull().also { if (it == null) sending = false }
                } ?: return
            try {
                if (next.progress) withTimeout(PATIENCE) { next.send() } else next.send()
            } catch (ex: CancellationException) {
                Timber.w(ex, "Report given up")
            } catch (ex: Exception) {
                Timber.w(ex, "Exception during playback report")
            }
        }
    }

    @VisibleForTesting
    fun reset() {
        synchronized(waiting) {
            waiting.clear()
            sending = false
        }
        scope = CoroutineScope(SupervisorJob())
        latest.clear()
        left.clear()
    }
}

/** With the point just left, while the server does not know it yet */
fun BaseItem.withLeftPoint(): BaseItem {
    val positionMs = PlaybackReports.leftAt(id) ?: return this
    val userData = data.userData ?: return this
    val ticks = positionMs.milliseconds.inWholeTicks
    val percentage = data.runTimeTicks?.takeIf { it > 0 }?.let { ticks * 100.0 / it }
    return copy(data = data.copy(userData = userData.copy(playbackPositionTicks = ticks, playedPercentage = percentage)))
}

/** This title as it is after [change], any other as it was */
fun BaseItem.applying(change: PlaybackChange): BaseItem =
    when {
        id != change.itemId -> this
        change.userData != null -> copy(data = data.copy(userData = change.userData)).withLeftPoint()
        else -> withLeftPoint()
    }

/**
 * Only the card of what was played changes: nothing is searched or loaded again, so the focus
 * stays & nothing flashes. A pager is changed in place
 */
@Suppress("UNCHECKED_CAST")
suspend fun <L : List<BaseItem?>> L.applying(change: PlaybackChange): L =
    when {
        this is RequestPager<*> -> {
            (this as RequestPager<BaseItem>).patch { it.applying(change) }
            this
        }

        any { it?.id == change.itemId } -> {
            map { it?.applying(change) } as L
        }

        else -> {
            this
        }
    }

/** The same in a row of a page */
suspend fun HomeRowLoadingState.applying(change: PlaybackChange): HomeRowLoadingState {
    if (this !is HomeRowLoadingState.Success) return this
    val changed = items.applying(change)
    return if (changed === items) this else copy(items = changed)
}

/** Asked again if a playback ended meanwhile, as the answer may be from before it */
suspend fun <T> readAfterPlayback(read: suspend () -> T): T {
    var before: Int
    var result: T
    do {
        before = PlaybackReports.version
        result = read()
    } while (before != PlaybackReports.version)
    return result
}
