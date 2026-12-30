package com.github.damontecres.wholphin.ui.redesign.music

import androidx.activity.OnBackPressedDispatcher
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.unit.dp
import coil3.SingletonImageLoader
import coil3.annotation.DelicateCoilApi
import com.github.damontecres.wholphin.data.model.BaseItem
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.UUID
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalTestApi::class, DelicateCoilApi::class)
@Config(sdk = [34], qualifiers = "it-w960dp-h540dp-land-xhdpi")
@RunWith(RobolectricTestRunner::class)
class MusicTest {
    @get:Rule
    val rule = createComposeRule()

    private val calls = mutableListOf<String>()

    @Before
    fun images() = fakeImages()

    @After
    fun reset() = SingletonImageLoader.reset()

    private fun press(
        first: Key,
        second: Key? = null,
        third: Key? = null,
        fourth: Key? = null,
        fifth: Key? = null,
    ) = listOfNotNull(first, second, third, fourth, fifth).forEach { key ->
            rule.onRoot().performKeyInput { pressKey(key) }
            rule.waitForIdle()
        }

    private fun artist() =
        rule.setContent {
            MusicStage("porto") {
                MusicTitleContent(
                    title = "I Fari del Nord",
                    meta = listOf("7 album", "Pop"),
                    overview = "Gruppo inventato.",
                    imageUrl = "cover/fari",
                    favorite = false,
                    commands =
                        MusicCommands(
                            onPlay = { calls += "play" },
                            onShuffle = { calls += "shuffle" },
                            onInstantMix = { calls += "mix" },
                            onFavorite = { calls += "favorite" },
                            onMore = { calls += "more" },
                        ),
                    playingId = songs[1].id,
                    queuedIds = emptySet(),
                    songs =
                        SongList(
                            title = "Brani popolari",
                            items = songs.take(4),
                            numbered = false,
                            showArtist = false,
                            onClick = { index, _ -> calls += "song $index" },
                            onLongClick = { index, _ -> calls += "held $index" },
                            onMore = { index, _ -> calls += "dots $index" },
                        ),
                    rows = listOf(CardRow("albums", "Album", albums, { calls += "open ${it.name}" }, null)),
                )
            }
        }

    @Test
    fun timesAreAlwaysWrittenAsClocks() {
        assertEquals("0:05", trackTime(5.seconds))
        assertEquals("3:41", trackTime(221.seconds))
        assertEquals("1:02:09", trackTime(3729.seconds))
    }

    @Test
    fun onlyAnotherAlbumPlaysItselfFromItsMenu() {
        val album: BaseItem = albums[0]
        assertTrue(playsItself(albums[1], album.id))
        assertFalse(playsItself(album, album.id))
        assertFalse(playsItself(songs[0], album.id))
        assertFalse(playsItself(songs[0], UUID(9, 9)))
    }

    @Test
    fun theArtistOpensOnPlayAndTheDotsFollowTheFocus() {
        artist()
        rule.waitForIdle()
        rule.onNodeWithTag("music_play").assertIsFocused()
        rule.onNodeWithText("Elimina").assertDoesNotExist()
        rule.onNodeWithText("3:41").assertExists()
        press(Key.DirectionCenter, Key.DirectionRight, Key.DirectionCenter)
        assertEquals(listOf("play", "shuffle"), calls)
        rule.onNodeWithTag("song_0_more").assertDoesNotExist()
        press(Key.DirectionDown)
        rule.onNodeWithTag("song_0").assertIsFocused()
        rule.onNodeWithTag("song_0_more").assertExists()
        rule.onNodeWithTag("song_1_more").assertDoesNotExist()
        calls.clear()
        press(Key.DirectionCenter, Key.DirectionRight)
        rule.onNodeWithTag("song_0_more").assertIsFocused()
        press(Key.DirectionCenter, Key.DirectionLeft)
        rule.onNodeWithTag("song_0").assertIsFocused()
        assertEquals(listOf("song 0", "dots 0"), calls)
    }

    private val controls = FakeControls()
    private var ui =
        NowPlayingUi(
            current = queue[1],
            queue = queue,
            currentIndex = 1,
            lyrics = lyrics,
            currentLyric = 2,
            durationMs = 214_000,
        )

    private var dispatcher: OnBackPressedDispatcher? = null

    private fun playing() =
        rule.setContent {
            dispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
            MusicStage(null) {
                NowPlayingContent(
                    ui = ui,
                    actions =
                        NowPlayingActions(
                            onPlayPause = { calls += "pause" },
                            onPlayIndex = { calls += "index $it" },
                            onMove = { index, up -> calls += "move $index $up" },
                            onOption = { option, on -> calls += "$option $on" },
                        ),
                    controls = controls,
                    position = { 72_000 },
                    viz = { IntArray(96) { it * 2 } },
                )
            }
        }

    @Test
    fun playIsInTheMiddleOfTheScreen() {
        playing()
        rule.waitForIdle()
        rule.onNodeWithTag("now_playing_play").assertIsFocused()
        val play = rule.onNodeWithTag("now_playing_play").getUnclippedBoundsInRoot()
        assertEquals(480.dp.value, ((play.left + play.right) / 2).value, 1f)
        val cover = rule.onNodeWithTag("now_playing_cover").getUnclippedBoundsInRoot()
        assertEquals(480.dp.value, ((cover.left + cover.right) / 2).value, 1f)
    }

    @Test
    fun theQueueOpensOnTheSongPlayingAndGivesTheFocusBack() {
        playing()
        rule.waitForIdle()
        press(Key.DirectionDown)
        rule.onNodeWithTag("queue_1").assertIsFocused()
        assertTrue(controls.kept)
        press(Key.DirectionDown, Key.DirectionCenter)
        press(Key.DirectionRight)
        rule.onNodeWithTag("queue_2_key0").assertIsFocused()
        press(Key.DirectionCenter, Key.DirectionRight, Key.DirectionCenter, Key.DirectionLeft, Key.DirectionLeft)
        rule.onNodeWithTag("queue_2").assertIsFocused()
        assertEquals(listOf("index 2", "move 2 true", "move 2 false"), calls)
        press(Key.Back)
        // Back on the key which opened it: both the panel & the key are tagged "queue"
        rule.onNodeWithTag("queue").assertIsFocused()
    }

    @Test
    fun theOptionsAreTheFourOfTheApp() {
        playing()
        rule.waitForIdle()
        repeat(4) { press(Key.DirectionRight) }
        press(Key.DirectionCenter)
        rule.onNodeWithTag("option_COVER").assertIsFocused()
        press(Key.DirectionCenter)
        assertEquals(listOf("COVER false"), calls)
        listOf("option_VISUALIZER", "option_BACKDROP", "option_LYRICS").forEach { rule.onNodeWithTag(it).assertExists() }
        press(Key.Back)
        rule.onNodeWithTag("options").assertIsFocused()
    }

    @Test
    fun backHidesTheKeysAndTheyComeBack() {
        playing()
        rule.waitForIdle()
        rule.runOnUiThread { dispatcher!!.onBackPressed() }
        rule.waitForIdle()
        rule.onNodeWithTag("now_playing_play").assertDoesNotExist()
        press(Key.DirectionCenter)
        rule.onNodeWithTag("now_playing_play").assertIsFocused()
    }
}
