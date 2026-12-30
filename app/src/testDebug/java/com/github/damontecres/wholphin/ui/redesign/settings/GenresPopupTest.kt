package com.github.damontecres.wholphin.ui.redesign.settings

import android.graphics.Bitmap
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import com.github.damontecres.wholphin.ui.redesign.NewLook
import com.github.damontecres.wholphin.ui.theme.WholphinTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog
import java.io.File
import java.util.UUID

@OptIn(ExperimentalTestApi::class)
@Config(sdk = [34], qualifiers = "it-w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@RunWith(RobolectricTestRunner::class)
class GenresPopupTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private fun uuid(name: String): UUID = UUID.nameUUIDFromBytes(name.toByteArray())

    private val names =
        listOf(
            "Animazione",
            "Avventura",
            "Azione",
            "Commedia",
            "Crime",
            "Documentario",
            "Dramma",
            "Famiglia",
            "Fantascienza",
            "Fantasy",
            "Giallo",
            "Guerra",
            "Horror",
            "Musica",
            "Reality",
            "Romantico",
            "Storia",
            "Thriller",
            "Western",
        )
    private var marks by mutableStateOf(GenreMarks(emptySet(), emptySet()))
    private var dismissed = 0

    private fun marked(
        only: List<String>,
        never: List<String>,
    ) = GenreMarks(only.map(::uuid).toSet(), never.map(::uuid).toSet())

    private fun show(
        start: GenreMarks = marked(emptyList(), emptyList()),
        genres: List<String> = names,
        letters: Float = 1f,
    ) {
        marks = start
        composeTestRule.setContent {
            WholphinTheme {
                val density = Density(LocalDensity.current.density, letters)
                // The letters of the new interface
                NewLook {
                    CompositionLocalProvider(LocalDensity provides density) {
                        GenresPopup(genres.associateBy { uuid(it) }, marks, 96 to 690, { marks = it }, { dismissed++ })
                    }
                }
            }
        }
        composeTestRule.waitForIdle()
    }

    private fun press(
        key: Key,
        times: Int = 1,
    ) = repeat(times) {
        composeTestRule.onNode(isFocused()).performKeyInput { pressKey(key) }
        composeTestRule.waitForIdle()
    }

    private fun box(name: String) = composeTestRule.onNodeWithTag("genre_$name")

    private fun key(index: Int) = composeTestRule.onNodeWithTag("genres_clear_$index", useUnmergedTree = true)

    private fun sentence(text: String) = composeTestRule.onNodeWithTag("popup_subtitle", useUnmergedTree = true).assertTextEquals(text)

    private fun state(name: String) = box(name).fetchSemanticsNode().config[SemanticsProperties.StateDescription]

    @Test
    fun okGoesRoundTheThreeStatesAndKeepsTheFocus() {
        show()
        box("Animazione").assertIsFocused()
        sentence("Tutti i generi · 96 titoli su 690")
        press(Key.DirectionCenter)
        assertEquals(marked(listOf("Animazione"), emptyList()), marks)
        assertEquals("Mostra solo questi", state("Animazione"))
        press(Key.DirectionCenter)
        assertEquals(marked(emptyList(), listOf("Animazione")), marks)
        assertEquals("Non mostrare mai", state("Animazione"))
        press(Key.DirectionCenter)
        assertEquals(marked(emptyList(), emptyList()), marks)
        assertEquals("Indifferente", state("Animazione"))
        box("Animazione").assertIsFocused()
    }

    @Test
    fun theSentenceIsWholeOrShort() {
        show(marked(listOf("Azione", "Avventura", "Fantascienza"), listOf("Horror", "Reality")))
        sentence("Solo Avventura, Azione o Fantascienza · mai Horror o Reality · 96 titoli su 690")
        marks = marked(names.take(6), names.takeLast(4))
        composeTestRule.waitForIdle()
        sentence("Solo 6 generi · mai 4 generi · 96 titoli su 690")
    }

    @Test
    fun eachKeyTakesItsOwnAwayAndTheFocusGoesOn() {
        show(marked(listOf("Azione", "Avventura", "Fantascienza"), listOf("Horror", "Reality")))
        // Up from the first row, to the nearest key: they are on the right
        press(Key.DirectionUp)
        key(0).assertIsFocused()
        composeTestRule.onNodeWithContentDescription("Azzera 3 generi scelti").assertExists()
        composeTestRule.onNodeWithContentDescription("Azzera 2 generi esclusi").assertExists()
        composeTestRule.onNodeWithContentDescription("Azzera tutto").assertExists()
        press(Key.DirectionRight)
        key(1).assertIsFocused()
        press(Key.DirectionCenter)
        assertEquals(marked(listOf("Azione", "Avventura", "Fantascienza"), emptyList()), marks)
        key(0).assertIsFocused()
        // The one with nothing to take away is passed
        press(Key.DirectionRight)
        key(2).assertIsFocused()
        press(Key.DirectionCenter)
        assertEquals(marked(emptyList(), emptyList()), marks)
        box("Animazione").assertIsFocused()
        // All off: up stays where it is
        press(Key.DirectionUp)
        box("Animazione").assertIsFocused()
        press(Key.Back)
        assertEquals(1, dismissed)
    }

    @Test
    fun theOnlyKeyLeftTakesTheFocus() {
        show(marked(listOf("Azione"), listOf("Horror")))
        press(Key.DirectionUp)
        press(Key.DirectionCenter)
        assertEquals(marked(emptyList(), listOf("Horror")), marks)
        key(1).assertIsFocused()
        press(Key.DirectionCenter)
        box("Animazione").assertIsFocused()
    }

    @Test
    fun fourEqualColumnsFewerWithLongNames() {
        show()
        val first = box("Animazione").getUnclippedBoundsInRoot()
        assertEquals(first.width, box("Commedia").getUnclippedBoundsInRoot().width)
        assertEquals(first.top, box("Commedia").getUnclippedBoundsInRoot().top)
        assertTrue(box("Crime").getUnclippedBoundsInRoot().top > first.top)
    }

    @Test
    fun aLongNameIsNotCut() {
        val long = "Documentarinaturalisticiestoriciinternazionali"
        show(genres = listOf(long, "Azione", "Dramma"))
        assertTrue(box(long).getUnclippedBoundsInRoot().width > box("Azione").getUnclippedBoundsInRoot().width * .9f)
        assertTrue(box(long).getUnclippedBoundsInRoot().width.value > 250f)
    }

    /** The sentence is under the whole first line, however long & however large the letters */
    @Test
    fun theSentenceNeverMeetsTheKeys() {
        show(marked(listOf("Azione", "Avventura", "Fantascienza"), listOf("Horror", "Reality")), letters = 1.5f)

        fun bounds(tag: String) = composeTestRule.onNodeWithTag(tag, useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertTrue(bounds("popup_subtitle").top - bounds("popup_header").bottom >= 6.dp)
        assertTrue(bounds("popup_subtitle").top - key(2).getUnclippedBoundsInRoot().bottom >= 6.dp)
        // The legend stays, whole inside the box: only the genres scroll
        assertTrue(bounds("genres_legend").bottom <= bounds("popup").bottom)
    }

    @Test
    fun theLegendStandsAtTheFootOfATallBox() {
        show()
        val popup = composeTestRule.onNodeWithTag("popup").getUnclippedBoundsInRoot()
        val legend = composeTestRule.onNodeWithTag("genres_legend", useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertEquals(430f, popup.height.value, 1f)
        assertEquals(20f, (popup.bottom - legend.bottom).value, 1f)
    }

    /** Opened before the server answers: it says so, then the first genre takes the focus */
    @Test
    fun theGenresWhichComeLaterTakeTheFocus() {
        var there by mutableStateOf<Map<UUID, String>?>(null)
        composeTestRule.setContent {
            WholphinTheme { GenresPopup(there, marks, null, { marks = it }, { dismissed++ }) }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Caricamento…").assertExists()
        composeTestRule.onNode(isFocused()).assertExists()
        there = names.associateBy { uuid(it) }
        composeTestRule.waitForIdle()
        box("Animazione").assertIsFocused()
    }

    @Test
    fun screenshot() {
        val dir = System.getenv("REDESIGN_SHOTS") ?: return
        show(marked(listOf("Azione", "Avventura", "Fantascienza"), listOf("Horror", "Reality")))
        press(Key.DirectionUp)
        press(Key.DirectionRight)
        val view = ShadowDialog.getLatestDialog().window!!.decorView
        val image = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(image)
        canvas.drawColor(0xFF07060A.toInt())
        view.draw(canvas)
        File(dir, "generi.png").outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
