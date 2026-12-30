package com.github.damontecres.wholphin.services

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.test.core.app.ApplicationProvider
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.annotation.DelicateCoilApi
import coil3.request.ErrorResult
import coil3.request.ImageRequest
import com.github.damontecres.wholphin.preferences.AppPreferences
import com.github.damontecres.wholphin.preferences.BackdropStyle
import com.github.damontecres.wholphin.util.WholphinDispatchers
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Moving fast: no image until the focus rests, and nothing asked for the titles passed by */
@OptIn(ExperimentalCoroutinesApi::class, DelicateCoilApi::class)
@Config(sdk = [34])
@RunWith(RobolectricTestRunner::class)
class BackdropServiceTest {
    private val requests = mutableListOf<String>()

    @After
    fun reset() {
        SingletonImageLoader.reset()
        WholphinDispatchers.IO = Dispatchers.IO
    }

    private fun service(style: BackdropStyle): BackdropService {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val loader = mockk<ImageLoader>(relaxed = true)
        coEvery { loader.execute(any()) } answers {
            val request = firstArg<ImageRequest>()
            requests += request.data.toString()
            ErrorResult(null, request, RuntimeException("no image"))
        }
        SingletonImageLoader.setUnsafe(loader)
        val preferences =
            AppPreferences
                .getDefaultInstance()
                .toBuilder()
                .apply { interfacePreferences = interfacePreferences.toBuilder().setBackdropStyle(style).build() }
                .build()
        val store = mockk<DataStore<AppPreferences>>()
        every { store.data } returns flowOf(preferences)
        return BackdropService(context, mockk(), store)
    }

    @Test
    fun tenFastMovesAskOnlyForTheLast() =
        runTest {
            WholphinDispatchers.IO = StandardTestDispatcher(testScheduler)
            val service = service(BackdropStyle.BACKDROP_DYNAMIC_COLOR)
            launch { service.submit("first", "backdrop/first") }
            advanceUntilIdle()
            requests.clear()

            repeat(10) {
                launch { service.submit("item $it", "backdrop/$it") }
                advanceTimeBy(100)
                runCurrent()
                assertNull("move $it", service.backdropFlow.value.imageUrl)
            }
            assertEquals(emptyList<String>(), requests)

            advanceUntilIdle()
            assertEquals("backdrop/9", service.backdropFlow.value.imageUrl)
            assertEquals(listOf("backdrop/9"), requests)
        }

    @Test
    fun aClearedBackdropAsksForNothing() =
        runTest {
            WholphinDispatchers.IO = StandardTestDispatcher(testScheduler)
            val service = service(BackdropStyle.BACKDROP_DYNAMIC_COLOR)
            launch { service.submit("one", "backdrop/1") }
            advanceTimeBy(100)
            launch { service.clearBackdrop() }
            advanceUntilIdle()
            assertEquals(BackdropResult.NONE, service.backdropFlow.value)
            assertEquals(emptyList<String>(), requests)
        }

    /** Between two pages with the whole screen for the image: who asked must not wait for it */
    @Test
    fun whoAsksDoesNotWaitWhileTheWholeScreenIsInUse() =
        runTest {
            WholphinDispatchers.IO = StandardTestDispatcher(testScheduler)
            val service = service(BackdropStyle.BACKDROP_DYNAMIC_COLOR)
            service.fullScreen.value = true
            val asking = launch { service.submit("one", "backdrop/1") }
            advanceUntilIdle()
            val returned = asking.isCompleted
            asking.cancel()
            assertTrue("submit() is still waiting", returned)
            assertEquals("one", service.wanted.value?.itemId)
            assertEquals(emptyList<String>(), requests)

            // Once that page is gone the colors are still prepared
            service.fullScreen.value = false
            advanceUntilIdle()
            assertEquals("backdrop/1", service.backdropFlow.value.imageUrl)
        }
}
