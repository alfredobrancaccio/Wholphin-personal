package com.github.damontecres.wholphin.util

import androidx.media3.common.C
import androidx.media3.common.Player
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.test.movie
import com.github.damontecres.wholphin.ui.successResponse
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.jellyfin.sdk.api.client.ApiClient
import org.jellyfin.sdk.api.client.extensions.libraryApi
import org.jellyfin.sdk.api.client.extensions.sessionApi
import org.jellyfin.sdk.api.operations.LibraryApi
import org.jellyfin.sdk.api.operations.SessionApi
import org.jellyfin.sdk.model.api.PlayMethod
import org.jellyfin.sdk.model.api.PlaybackProgressInfo
import org.jellyfin.sdk.model.api.PlaybackStartInfo
import org.jellyfin.sdk.model.api.PlaybackStopInfo
import org.jellyfin.sdk.model.api.UserItemDataDto
import org.jellyfin.sdk.model.extensions.inWholeTicks
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.IOException
import java.util.UUID
import kotlin.time.Duration.Companion.minutes

/** What reaches the server while something is played: the point of "Resume" comes from it */
@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE, sdk = [30])
class ResumePointTest {
    private val dispatcher = StandardTestDispatcher()
    private val api = mockk<ApiClient>(relaxed = true)
    private val sessionApi = mockk<SessionApi>()
    private val libraryApi = mockk<LibraryApi>(relaxed = true)
    private val player = mockk<Player>(relaxed = true)
    private val itemId = UUID.randomUUID()

    /** In the order the server got them */
    private val received = mutableListOf<String>()
    private val stops = mutableListOf<PlaybackStopInfo>()
    private var progressGate: CompletableDeferred<Unit>? = null
    private var startFails = false
    private var stopFailures = 0

    @Before
    fun setUp() {
        WholphinDispatchers.configure(dispatcher)
        PlaybackReports.reset()
        every { api.sessionApi } returns sessionApi
        every { api.libraryApi } returns libraryApi
        coEvery { sessionApi.reportPlaybackStart(any<PlaybackStartInfo>()) } coAnswers {
            if (startFails) throw IOException("no network")
            received.add("start")
            successResponse(Unit)
        }
        coEvery { sessionApi.reportPlaybackProgress(any<PlaybackProgressInfo>()) } coAnswers {
            val info = firstArg<PlaybackProgressInfo>()
            progressGate?.await()
            received.add("progress ${info.positionTicks}")
            successResponse(Unit)
        }
        coEvery { sessionApi.reportPlaybackStopped(any<PlaybackStopInfo>()) } coAnswers {
            val info = firstArg<PlaybackStopInfo>()
            stops.add(info)
            if (stopFailures-- > 0) throw IOException("no network")
            received.add("stop ${info.positionTicks}")
            successResponse(Unit)
        }
        every { player.isPlaying } returns true
        every { player.currentPosition } returns at(1).first
    }

    @After
    fun tearDown() = WholphinDispatchers.reset()

    private fun at(minutes: Int) = minutes.minutes.inWholeMilliseconds to minutes.minutes.inWholeTicks

    private fun listener() =
        TrackActivityPlaybackListener(api, player) {
            PlaybackItemState(itemId = itemId, playMethod = PlayMethod.DIRECT_PLAY)
        }

    private fun TestScope.started() =
        listener().also {
            it.init()
            advanceUntilIdle()
        }

    @Test
    fun `The end has the point of a long seek made just before`() =
        runTest(dispatcher) {
            val listener = started()
            every { player.currentPosition } returns at(90).first
            listener.release()
            // The player is closed right after
            every { player.currentPosition } returns at(1).first
            advanceUntilIdle()

            assertEquals("stop ${at(90).second}", received.last())
        }

    @Test
    fun `A report which is late does not come after the end`() =
        runTest(dispatcher) {
            val listener = started()
            val gate = CompletableDeferred<Unit>()
            progressGate = gate
            listener.onIsPlayingChanged(true)
            runCurrent()
            every { player.currentPosition } returns at(90).first
            listener.release()
            runCurrent()
            gate.complete(Unit)
            advanceUntilIdle()

            assertEquals("stop ${at(90).second}", received.last())
        }

    @Test
    fun `The updates go on when the start could not be reported`() =
        runTest(dispatcher) {
            startFails = true
            val listener = started()
            // The timer is a real one
            Thread.sleep(5_500)
            advanceUntilIdle()
            listener.release()
            advanceUntilIdle()

            assertTrue(received.toString(), received.any { it.startsWith("progress") })
        }

    @Test
    fun `An end which fails for the network is tried again`() =
        runTest(dispatcher) {
            stopFailures = 1
            val listener = started()
            listener.release()
            advanceUntilIdle()

            assertEquals(listOf("start", "stop ${at(1).second}"), received)
        }

    @Test
    fun `The end is said once`() =
        runTest(dispatcher) {
            val listener = started()
            listener.release()
            advanceUntilIdle()
            // Changing player: the same listener again, its player closed
            every { player.currentPosition } returns 0L
            listener.release()
            advanceUntilIdle()

            assertEquals(1, stops.size)
        }

    @Test
    fun `A player which cannot say where it is does not send an end without a point`() =
        runTest(dispatcher) {
            val listener = started()
            listener.onIsPlayingChanged(true)
            advanceUntilIdle()
            // MPV while it loads & once closed
            every { player.currentPosition } returns C.TIME_UNSET
            listener.release()
            advanceUntilIdle()

            assertEquals(at(1).second, stops.single().positionTicks)
        }

    @Test
    fun `Without any point the server keeps the one it has`() =
        runTest(dispatcher) {
            every { player.currentPosition } returns C.TIME_UNSET
            val listener = started()
            listener.release()
            advanceUntilIdle()

            // With no position & not failed Jellyfin would mark it as watched
            assertNotNull(stops.singleOrNull())
            assertTrue(stops.single().failed)
        }

    @Test
    fun `Until the server answers the point just left is the one shown & resumed`() =
        runTest(dispatcher) {
            val gate = CompletableDeferred<Unit>()
            coEvery { sessionApi.reportPlaybackStopped(any<PlaybackStopInfo>()) } coAnswers {
                gate.await()
                successResponse(Unit)
            }
            val listener = started()
            listener.release()
            runCurrent()

            assertEquals(at(1).first, PlaybackReports.leftAt(itemId))
            gate.complete(Unit)
            advanceUntilIdle()
            assertNull(PlaybackReports.leftAt(itemId))
        }

    @Test
    fun `An old end is not tried again over a newer viewing`() =
        runTest(dispatcher) {
            stopFailures = 1
            val old = started()
            old.release()
            runCurrent()
            every { player.currentPosition } returns at(2).first
            val newer = started()

            assertEquals(1, stops.size)
            newer.release()
            advanceUntilIdle()
            assertEquals(listOf("start", "start", "stop ${at(2).second}"), received)
        }

    @Test
    fun `Every report names the version which is played`() =
        runTest(dispatcher) {
            val starts = slot<PlaybackStartInfo>()
            coEvery { sessionApi.reportPlaybackStart(capture(starts)) } returns successResponse(Unit)
            val progress = slot<PlaybackProgressInfo>()
            coEvery { sessionApi.reportPlaybackProgress(capture(progress)) } returns successResponse(Unit)
            val listener =
                TrackActivityPlaybackListener(api, player) {
                    PlaybackItemState(itemId = itemId, playMethod = PlayMethod.DIRECT_PLAY, mediaSourceId = "version2")
                }
            listener.init()
            listener.onIsPlayingChanged(true)
            advanceUntilIdle()
            listener.release()
            advanceUntilIdle()

            assertEquals("version2", starts.captured.mediaSourceId)
            assertEquals("version2", progress.captured.mediaSourceId)
            assertEquals("version2", stops.single().mediaSourceId)
        }

    @Test
    fun `In a paged list only the card of what was played changes`() =
        runTest(dispatcher) {
            val scope: CoroutineScope = this
            var fetched = 0
            val movies = listOf(movie(name = "One"), movie(name = "Two")).map { BaseItem(it) }
            val pager =
                object : RequestPager<BaseItem>(scope) {
                    override suspend fun fetchPage(
                        pageNumber: Int,
                        includeTotalCount: Boolean,
                    ): QueryResult<BaseItem> {
                        fetched++
                        return QueryResult(movies, movies.size)
                    }
                }
            pager.init()
            val userData =
                UserItemDataDto(
                    playbackPositionTicks = at(90).second,
                    playCount = 0,
                    isFavorite = false,
                    played = false,
                    key = "key",
                    itemId = movies[1].id,
                )

            pager.applying(PlaybackChange(movies[1].id, null, answered = true, userData = userData))

            assertEquals(at(90).second, pager[1]?.data?.userData?.playbackPositionTicks)
            assertSame(movies[0], pager[0])
            assertEquals(1, fetched)
        }
}
