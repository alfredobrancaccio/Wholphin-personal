package com.github.damontecres.wholphin.ui.redesign.home

import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.lazy.layout.PrefetchRequest
import androidx.compose.foundation.lazy.layout.PrefetchRequestScope
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.annotation.DelicateCoilApi
import coil3.asImage
import coil3.decode.DataSource
import coil3.intercept.Interceptor
import coil3.memory.MemoryCache
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.target.Target
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.data.model.HomeRowViewOptions
import com.github.damontecres.wholphin.services.ImageUrlService
import com.github.damontecres.wholphin.ui.LocalImageUrlService
import com.github.damontecres.wholphin.ui.cards.BannerCard
import com.github.damontecres.wholphin.ui.data.RowColumn
import com.github.damontecres.wholphin.ui.redesign.ImageQueue
import com.github.damontecres.wholphin.ui.redesign.PagePrefetch
import com.github.damontecres.wholphin.ui.theme.WholphinTheme
import com.github.damontecres.wholphin.ui.util.StringStringProvider
import com.github.damontecres.wholphin.util.HomeRowLoadingState
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import org.jellyfin.sdk.model.api.BaseItemDto
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.ImageType
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowBuild
import java.util.UUID
import androidx.compose.foundation.R as FoundationR

/** The app's one waits for idle frames, which never come here: this one prepares what it is asked for at once */
@OptIn(ExperimentalFoundationApi::class)
private class EagerScheduler : PagePrefetch {
    private val handler = Handler(Looper.getMainLooper())
    private val scope =
        object : PrefetchRequestScope {
            override fun availableTimeNanos() = Long.MAX_VALUE
        }

    override fun schedulePrefetch(prefetchRequest: PrefetchRequest) {
        handler.post { if (with(prefetchRequest) { scope.execute() }) schedulePrefetch(prefetchRequest) }
    }
}

/** Which images the rows of Home ask for, and when */
@OptIn(ExperimentalTestApi::class, DelicateCoilApi::class, ExperimentalCoroutinesApi::class)
@Config(sdk = [34], qualifiers = "it-w960dp-h540dp-land-xhdpi")
@RunWith(RobolectricTestRunner::class)
class HomeImagesTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    /** What is asked of the network, in order */
    private val asked = mutableListOf<String>()
    private var position by mutableStateOf(RowColumn(-1, -1))

    @Before
    fun images() {
        // Lists prepare nothing ahead when they see they are in Robolectric
        ShadowBuild.setFingerprint("test")
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val picture = Bitmap.createBitmap(20, 30, Bitmap.Config.ARGB_8888)
        val loader =
            ImageLoader
                .Builder(context)
                .memoryCache(MemoryCache.Builder().maxSizeBytes(10_000_000).build())
                .components {
                    add(
                        Interceptor { chain ->
                            val cache = SingletonImageLoader.get(context).memoryCache!!
                            val url = chain.request.data.toString()
                            val key = MemoryCache.Key(url)
                            if (cache[key] == null) {
                                synchronized(asked) { asked += url }
                                cache[key] = MemoryCache.Value(picture.asImage())
                            }
                            SuccessResult(picture.asImage(), chain.request, DataSource.NETWORK)
                        },
                    )
                }.build()
        SingletonImageLoader.setUnsafe(loader)
    }

    @After
    fun reset() = SingletonImageLoader.reset()

    /** The address tells everything the server is asked for */
    private val imageUrlService =
        mockk<ImageUrlService> {
            every { getItemImageUrl(any<BaseItem>(), any(), any(), any(), any()) } answers
                { "${firstArg<BaseItem>().name} ${args.drop(1)}" }
        }

    private fun film(name: String) =
        BaseItem(BaseItemDto(id = UUID.nameUUIDFromBytes(name.toByteArray()), type = BaseItemKind.MOVIE, name = name))

    private fun row(
        name: String,
        count: Int,
        options: HomeRowViewOptions = HomeRowViewOptions(),
    ) = HomeRowLoadingState.Success(StringStringProvider(name), List(count) { film("$name$it") }, options)

    private fun show(vararg rows: HomeRowLoadingState) {
        composeTestRule.setContent {
            CompositionLocalProvider(LocalImageUrlService provides imageUrlService) {
                WholphinTheme {
                    LocalView.current.setTag(FoundationR.id.compose_prefetch_scheduler, remember { EagerScheduler() })
                    StoryRows(
                        homeRows = rows.toList(),
                        position = position,
                        onFocusPosition = { position = it },
                        onClickItem = { _, _ -> },
                        onLongClickItem = { _, _ -> },
                        onClickPlay = { _, _ -> },
                        showClock = false,
                        onUpdateBackdrop = {},
                        showLogo = false,
                        showViewMore = false,
                    )
                }
            }
        }
        settle()
    }

    private fun settle() {
        repeat(20) {
            composeTestRule.mainClock.advanceTimeBy(50)
            composeTestRule.waitForIdle()
        }
    }

    private fun press(key: Key) {
        composeTestRule.onRoot().performKeyInput { pressKey(key) }
        settle()
    }

    /** The cards of a row asked for, by their number */
    private fun cards(row: String) = asked.filter { it.startsWith(row) }.map { it.removePrefix(row).substringBefore(' ').toInt() }

    @Test
    fun theNextCardsAreReadyBeforeTheyAreSeen() {
        show(row("a", 40), row("b", 40))
        repeat(3) { press(Key.DirectionRight) }
        // With the focus on the fourth, the row shows from the third to the tenth: five more are ready
        assertTrue("${cards("a")}", cards("a").max() in 13..17)
        // The visible ones first, then on in the direction of travel
        assertEquals(cards("a").sorted(), cards("a"))
    }

    @Test
    fun aCardAlreadySeenIsNotAskedForAgain() {
        show(row("a", 40))
        repeat(12) { press(Key.DirectionRight) }
        repeat(12) { press(Key.DirectionLeft) }
        assertEquals(asked.distinct(), asked)
    }

    @Test
    fun theNextRowIsReadyBeforeGoingDown() {
        val rows = listOf("a", "b", "c", "d", "e")
        show(*rows.map { row(it, 40) }.toTypedArray())
        val counts = rows.map { cards(it).size }
        // Two in sight & the next two, one card past the edge each, no more
        assertTrue("$counts", counts.take(4).all { it in 7..9 } && counts[4] == 0)
    }

    /** Logos & backdrop wait for the cards, not for each other and not forever */
    @Test
    fun theOthersWaitForTheCards() =
        runTest {
            val card = mockk<ImageRequest> { every { target } returns mockk<Target>() }
            val logo = mockk<ImageRequest> { every { target } returns null }

            suspend fun waited(): Long {
                val start = currentTime
                ImageQueue.afterCards(500)
                return currentTime - start
            }
            ImageQueue.listener().onStart(logo)
            assertEquals(0, waited())
            val listeners = List(3) { ImageQueue.listener().apply { onStart(card) } }
            assertEquals(500, waited())
            listeners[0].onCancel(card)
            listeners[1].onError(card, mockk())
            launch {
                delay(200)
                listeners[2].onSuccess(card, mockk())
            }
            assertEquals(200, waited())
            // Cancelled before it started: it was never counted
            ImageQueue.listener().onCancel(card)
            assertEquals(0, waited())
        }

    /** The same addresses as Wholphin's cards: the server has those pictures ready */
    @Test
    fun theSizesAreTheOnesWholphinAsksFor() {
        val options = HomeRowViewOptions(heightDp = 172)
        val item = film("a0")
        composeTestRule.setContent {
            CompositionLocalProvider(LocalImageUrlService provides imageUrlService) {
                WholphinTheme {
                    Row {
                        // As HomePageCard does
                        BannerCard(
                            name = null,
                            item = item,
                            onClick = {},
                            onLongClick = {},
                            aspectRatio = options.aspectRatio.ratio,
                            cardHeight = options.heightDp.dp,
                            imageType = ImageType.PRIMARY,
                            useSeriesForPrimary = options.useSeries,
                        )
                        StoryRows(
                            homeRows = listOf(row("a", 1, options)),
                            position = position,
                            onFocusPosition = {},
                            onClickItem = { _, _ -> },
                            onLongClickItem = { _, _ -> },
                            onClickPlay = { _, _ -> },
                            showClock = false,
                            onUpdateBackdrop = {},
                            showLogo = false,
                            showViewMore = false,
                        )
                    }
                }
            }
        }
        settle()
        // One address for the two cards
        assertEquals(listOf("a0 [Primary, null, 344, ${options.useSeries}, false]"), asked)
    }
}
