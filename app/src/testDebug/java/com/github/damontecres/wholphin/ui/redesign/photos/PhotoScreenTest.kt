package com.github.damontecres.wholphin.ui.redesign.photos

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import coil3.SingletonImageLoader
import coil3.annotation.DelicateCoilApi
import com.github.damontecres.wholphin.data.model.VideoFilter
import com.github.damontecres.wholphin.ui.redesign.NewLook
import com.github.damontecres.wholphin.ui.slideshow.ImageLoadingState
import com.github.damontecres.wholphin.ui.slideshow.ImageState
import com.github.damontecres.wholphin.ui.theme.WholphinTheme
import org.jellyfin.sdk.model.api.MediaType
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalTestApi::class, DelicateCoilApi::class)
@Config(sdk = [34], qualifiers = "it-w960dp-h540dp-land-xhdpi")
@RunWith(RobolectricTestRunner::class)
class PhotoScreenTest {
    @get:Rule
    val rule = createComposeRule()

    private var filter by mutableStateOf(VideoFilter())
    private val actions =
        object : FakeActions() {
            override fun changeFilter(filter: VideoFilter) {
                super.changeFilter(filter)
                this@PhotoScreenTest.filter = filter
            }
        }

    @Before
    fun images() = fakeImages()

    @After
    fun reset() = SingletonImageLoader.reset()

    private fun show(
        image: ImageState = picture(),
        canSaveAlbum: Boolean = true,
    ) {
        rule.setContent {
            WholphinTheme {
                NewLook {
                    PhotoScreen(
                        image = ImageLoadingState.Success(image),
                        position = 11,
                        count = 248,
                        filter = filter,
                        slideshowEnabled = false,
                        canSaveAlbum = canSaveAlbum,
                        videoPaused = false,
                        actions = actions,
                        video = { _, _ -> },
                    )
                }
            }
        }
        settle()
    }

    private fun settle() {
        rule.waitForIdle()
        rule.mainClock.advanceTimeBy(1000)
        rule.waitForIdle()
    }

    private fun press(
        key: Key,
        times: Int = 1,
    ) = repeat(times) {
        val focused = rule.onAllNodes(isFocused())
        focused[focused.fetchSemanticsNodes().size - 1].performKeyInput { pressKey(key) }
        settle()
    }

    private fun exists(tag: String) = rule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()

    private fun focused(tag: String) =
        rule
            .onAllNodesWithTag(tag)
            .fetchSemanticsNodes()
            .any { it.config.getOrElse(SemanticsProperties.Focused) { false } }

    @Test
    fun theImageAloneHasTheFocusAndArrowsChangeIt() {
        show()
        assert(focused("photo_page"))
        assert(!exists("photo_slideshow"))
        press(Key.DirectionRight)
        press(Key.DirectionLeft)
        assertEquals(listOf("next", "previous"), actions.calls)
    }

    @Test
    fun okShowsTheCommandsAndBackHidesThem() {
        show()
        press(Key.DirectionCenter)
        assert(focused("photo_slideshow"))
        assert(exists("photo_adjust"))
        assert(!exists("photo_video"))
        press(Key.Back)
        assert(!exists("photo_slideshow"))
        assert(focused("photo_page"))
        assertEquals(listOf("pause", "unpause"), actions.calls)
    }

    @Test
    fun aVideoHasItsTwoKeys() {
        show(picture(MediaType.VIDEO))
        press(Key.DirectionCenter)
        assert(exists("photo_video"))
        assert(!exists("photo_adjust"))
        press(Key.DirectionRight)
        press(Key.DirectionCenter)
        assertEquals("playPause", actions.calls.last())
    }

    @Test
    fun zoomedTheArrowsMoveAndBackUnzooms() {
        show()
        press(Key.DirectionCenter)
        press(Key.DirectionRight, 3)
        assert(focused("photo_zoom_in"))
        press(Key.DirectionCenter)
        assert(exists("photo_full"))
        press(Key.Back)
        actions.calls.clear()
        press(Key.DirectionRight)
        assertEquals(emptyList<String>(), actions.calls)
        press(Key.Back)
        assert(!exists("photo_full"))
        press(Key.DirectionRight)
        assertEquals(listOf("next"), actions.calls)
    }

    private fun openAdjust() {
        press(Key.DirectionCenter)
        press(Key.DirectionRight, 6)
        assert(focused("photo_adjust"))
        press(Key.DirectionCenter)
    }

    @Test
    fun theValueTurnsWithUpAndDownAndNotWithLeftAndRight() {
        show()
        openAdjust()
        press(Key.DirectionLeft)
        assertEquals(null, actions.filter)
        press(Key.DirectionCenter)
        press(Key.DirectionUp, 2)
        assertEquals(102, actions.filter?.brightness)
        press(Key.DirectionDown)
        assertEquals(101, actions.filter?.brightness)
        press(Key.DirectionCenter)
        assertEquals(101, actions.filter?.brightness)
        press(Key.Back)
        assert(focused("photo_adjust"))
    }

    @Test
    fun itStopsAtTheEnd() {
        filter = VideoFilter(brightness = 199)
        show()
        openAdjust()
        press(Key.DirectionCenter)
        press(Key.DirectionUp, 4)
        assertEquals(200, actions.filter?.brightness)
    }

    @Test
    fun saveAndClear() {
        filter = VideoFilter(red = 150)
        show()
        openAdjust()
        press(Key.DirectionDown, 6)
        press(Key.DirectionCenter)
        press(Key.DirectionDown)
        press(Key.DirectionCenter)
        press(Key.DirectionDown)
        press(Key.DirectionCenter)
        assertEquals(listOf("saveImage", "saveAlbum"), actions.calls.filter { it.startsWith("save") })
        assertEquals(VideoFilter(), actions.filter)
    }
}
