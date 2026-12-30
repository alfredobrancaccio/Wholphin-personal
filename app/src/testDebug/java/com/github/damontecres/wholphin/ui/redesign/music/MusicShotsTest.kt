package com.github.damontecres.wholphin.ui.redesign.music

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import coil3.SingletonImageLoader
import coil3.annotation.DelicateCoilApi
import org.junit.After
import org.junit.Assume.assumeNotNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog
import java.io.File

/** Screenshots of the music pages, saved when MUSIC_SHOTS names a folder */
@OptIn(ExperimentalTestApi::class, DelicateCoilApi::class)
@Config(sdk = [34], qualifiers = "it-w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@RunWith(RobolectricTestRunner::class)
class MusicShotsTest {
    @get:Rule
    val rule = createComposeRule()

    private val folder = System.getenv("MUSIC_SHOTS")

    @Before
    fun images() {
        assumeNotNull(folder)
        fakeImages()
    }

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

    private fun shot(name: String) {
        rule.mainClock.advanceTimeBy(2_000)
        rule.waitForIdle()
        shadowOf(Looper.getMainLooper()).idle()
        rule.waitForIdle()
        val activity = ShadowDialog.getLatestDialog()?.takeIf { it.isShowing }
        val bitmap = Bitmap.createBitmap(1920, 1080, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        rule.activityView().draw(canvas)
        activity?.window?.decorView?.let { window ->
            canvas.drawColor(0x66000000)
            val at = IntArray(2)
            window.getLocationOnScreen(at)
            canvas.translate(at[0].toFloat(), at[1].toFloat())
            window.draw(canvas)
        }
        File(folder, "$name.png").apply { parentFile?.mkdirs() }.outputStream().use {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    private fun title(
        name: String,
        meta: List<String>,
        list: SongList,
        rows: List<CardRow>,
        shuffle: Boolean = true,
    ) = rule.setContent {
        rememberView()
        MusicStage("porto") {
            MusicTitleContent(
                title = name,
                meta = meta,
                overview = "Un gruppo inventato per queste immagini: canzoni di mare, di porto e di luci lontane, suonate piano.",
                imageUrl = "cover/$name",
                favorite = true,
                commands = MusicCommands({}, if (shuffle) ({}) else null, {}, {}, {}),
                playingId = songs[1].id,
                queuedIds = setOf(songs[2].id),
                songs = list,
                rows = rows,
            )
        }
    }

    private var view: android.view.View? = null

    @androidx.compose.runtime.Composable
    private fun rememberView() {
        view = androidx.compose.ui.platform.LocalView.current
    }

    private fun androidx.compose.ui.test.junit4.ComposeContentTestRule.activityView() = view!!.rootView

    private fun list(
        title: String,
        numbered: Boolean,
        artist: Boolean = false,
    ) = SongList(title, songs.take(if (numbered) 8 else 5), numbered, artist, { _, _ -> }, { _, _ -> }, { _, _ -> })

    @Test
    fun artist() {
        title(
            "I Fari del Nord",
            listOf("7 album", "Pop, Rock", "★ 7,9"),
            list("Brani popolari", false),
            listOf(CardRow("albums", "Album", albums, {}, null)),
        )
        rule.waitForIdle()
        shot("1_artista")
        press(Key.DirectionDown, Key.DirectionDown)
        shot("2_artista_brano")
    }

    @Test
    fun album() {
        title(
            "Carte nautiche",
            listOf("I Fari del Nord", "2024", "8 brani", "31:12", "Pop"),
            list("Brani", true),
            listOf(CardRow("similar", "Altri come questo", albums.drop(1), {}, null)),
        )
        rule.waitForIdle()
        press(Key.DirectionDown, Key.DirectionDown, Key.DirectionDown)
        press(Key.DirectionRight)
        shot("3_album")
    }

    private fun playing(
        ui: NowPlayingUi =
            NowPlayingUi(
                current = queue[1],
                queue = queue,
                currentIndex = 1,
                lyrics = lyrics,
                currentLyric = 3,
                showVisualizer = true,
                shuffle = true,
                repeatMode = 2,
                durationMs = 214_000,
            ),
    ) = rule.setContent {
        rememberView()
        MusicStage(null) {
            NowPlayingContent(
                ui = ui,
                actions = NowPlayingActions(),
                controls = controls,
                position = { 72_000 },
                viz = { IntArray(96) { (60 + 150 * kotlin.math.abs(kotlin.math.sin(it / 7.0))).toInt() } },
                backdrop = { FakeBackdrop() },
            )
        }
    }

    private val controls = FakeControls()

    @Test
    fun nowPlaying() {
        playing()
        rule.waitForIdle()
        shot("4_in_riproduzione")
        press(Key.DirectionDown)
        shot("5_coda")
        press(Key.DirectionDown, Key.DirectionRight)
        shot("6_coda_sposta")
        press(Key.DirectionRight, Key.DirectionRight, Key.DirectionCenter)
        shot("7_coda_menu")
    }

    @Test
    fun options() {
        playing()
        rule.waitForIdle()
        repeat(4) { press(Key.DirectionRight) }
        press(Key.DirectionCenter)
        shot("8_opzioni")
    }
}
