package com.github.damontecres.wholphin.ui.redesign.settings

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import com.github.damontecres.wholphin.data.filter.FilterValueOption
import com.github.damontecres.wholphin.ui.main.settings.Library
import com.github.damontecres.wholphin.ui.redesign.LocalMainMenu
import com.github.damontecres.wholphin.ui.redesign.MainMenu
import com.github.damontecres.wholphin.ui.redesign.dialogs.LocalPanelWindows
import com.github.damontecres.wholphin.ui.redesign.home.BackdropQuality
import com.github.damontecres.wholphin.ui.redesign.home.FEATURED_NEVER
import com.github.damontecres.wholphin.ui.redesign.home.FEATURED_SECONDS
import com.github.damontecres.wholphin.ui.redesign.home.FeaturedFilters
import com.github.damontecres.wholphin.ui.redesign.home.FeaturedOrder
import com.github.damontecres.wholphin.ui.redesign.home.FeaturedQuality
import com.github.damontecres.wholphin.ui.redesign.home.FeaturedTitles
import com.github.damontecres.wholphin.ui.redesign.home.FeaturedVisits
import com.github.damontecres.wholphin.ui.theme.WholphinTheme
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.flowOf
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.CollectionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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

/** The page of the featured titles. Only made up data */
@OptIn(ExperimentalTestApi::class)
@Config(sdk = [34], qualifiers = "it-w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@RunWith(RobolectricTestRunner::class)
class FeaturedSettingsTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private fun uuid(name: String): UUID = UUID.nameUUIDFromBytes(name.toByteArray())

    private val libraries =
        listOf("Film" to CollectionType.MOVIES, "Serie TV" to CollectionType.TVSHOWS, "Documentari" to CollectionType.MOVIES)
            .map { (name, type) -> Library(uuid(name), name, BaseItemKind.COLLECTION_FOLDER, type, false) }
    private var saved = FeaturedFilters()
    private var found = 1
    private val titles =
        mockk<FeaturedTitles> {
            every { filters } answers { flowOf(saved) }
            every { libraries } returns flowOf(this@FeaturedSettingsTest.libraries)
            coEvery { genres() } returns listOf("Giallo", "Azione", "Fantascienza").associateBy { uuid(it) }
            coEvery { find(any()) } answers { List(found) { mockk() } }
            coEvery { save(any()) } answers { saved = firstArg() }
            coEvery { languages(any(), any(), any()) } returns
                listOf(FilterValueOption("Inglese", listOf("eng")), FilterValueOption("Italiano", listOf("it", "ita")))
            coEvery { ratings(any(), any()) } returns listOf("T", "6+", "14+")
            coEvery { qualities(any()) } answers { this@FeaturedSettingsTest.qualities }
            coEvery { count(any()) } answers {
                val asked = firstArg<FeaturedFilters>()
                if (asked == FeaturedFilters(libraries = asked.libraries, type = asked.type, onlyUnwatched = false)) 540 else 312
            }
        }
    private lateinit var models: SettingsModels
    private val visits = mockk<FeaturedVisits> { every { number } returns flowOf(2) }
    private var qualities = listOf(FeaturedQuality.HD, FeaturedQuality.UHD)

    /** 0 general, 1 from where, 2 filters, 3 order */
    private fun line(
        section: Int,
        line: Int,
    ) {
        composeTestRule.onNodeWithTag("section_$section").requestFocus()
        composeTestRule.waitForIdle()
        press(Key.DirectionRight)
        // It may come back to where it was left
        press(Key.DirectionUp, 6)
        press(Key.DirectionDown, line)
    }

    private fun show() {
        models = SettingsModels()
        val viewModel = FeaturedSettingsViewModel(titles, visits, models.store)
        composeTestRule.setContent {
            models.Provide {
                WholphinTheme {
                    CompositionLocalProvider(LocalMainMenu provides MainMenu(), LocalPanelWindows provides true) {
                        Box(Modifier.fillMaxSize()) { FeaturedSettingsPage(models.prefs, viewModel = viewModel) }
                    }
                }
            }
        }
        settle { composeTestRule.onAllNodes(hasText("Da dove")).fetchSemanticsNodes().isNotEmpty() }
    }

    private fun settle(until: () -> Boolean) {
        composeTestRule.waitUntil(5000, until)
        composeTestRule.waitForIdle()
    }

    private fun dialogs() = composeTestRule.onAllNodes(isDialog()).fetchSemanticsNodes().size

    private fun press(
        key: Key,
        times: Int = 1,
    ) = repeat(times) {
        val target =
            if (dialogs() > 0) {
                composeTestRule.onAllNodes(isFocused()).let { it[it.fetchSemanticsNodes().size - 1] }
            } else {
                composeTestRule.onAllNodes(isRoot())[0]
            }
        target.performKeyInput { pressKey(key) }
        composeTestRule.waitForIdle()
    }

    private fun focused(text: String) = composeTestRule.onNode(isFocused() and hasText(text, substring = true)).assertExists()

    private fun shows(text: String) = composeTestRule.onNodeWithText(text, substring = true).assertExists()

    @Test
    fun oneChoiceAndSeveral() {
        show()
        composeTestRule.onNodeWithTag("featured_show").assertIsFocused()
        line(1, 0)
        focused("Tutte")
        press(Key.DirectionCenter)
        press(Key.DirectionDown, 2)
        press(Key.DirectionCenter)
        settle { saved.libraries == setOf(uuid("Serie TV")) }
        // It stays open for more
        assertEquals(1, dialogs())
        press(Key.Back)
        focused("Serie TV")
        line(2, 2)
        press(Key.DirectionCenter)
        press(Key.DirectionUp, 3)
        press(Key.DirectionCenter)
        assertEquals(0, dialogs())
        settle { saved.minRating == 7 }
        focused("7 o più")

        line(0, 3)
        composeTestRule.onNodeWithTag("featured_reset").assertIsFocused()
        press(Key.DirectionCenter)
        settle { saved == FeaturedFilters() }
    }

    @Test
    fun theReasonIsOfferedOnlyWithTheDynamicOrder() {
        saved = FeaturedFilters(order = FeaturedOrder.DYNAMIC, minRating = 7)
        show()
        line(3, 2)
        composeTestRule.onNodeWithTag("featured_reason").assertIsFocused()
        // The check of the filters waits a little, on a real clock
        coVerify(timeout = 5000) { titles.find(any()) }
        press(Key.DirectionCenter)
        settle { saved.showReason }
        Thread.sleep(1500)
        // Only how it looks: the server is asked nothing more
        coVerify(exactly = 1) { titles.find(any()) }
    }

    @Test
    fun theQualitiesAreThoseThereAreAndTheOneChosen() {
        assertEquals(
            listOf(FeaturedQuality.ANY, FeaturedQuality.SD480, FeaturedQuality.FULL_HD),
            qualityChoices(listOf(FeaturedQuality.FULL_HD), FeaturedQuality.SD480),
        )
        assertEquals(listOf(FeaturedQuality.ANY), qualityChoices(emptyList(), FeaturedQuality.ANY))
        // No 4K in the libraries any more: the saved one stays until it is changed
        saved = FeaturedFilters(quality = FeaturedQuality.UHD)
        qualities = listOf(FeaturedQuality.FULL_HD)
        show()
        line(2, 0)
        focused("4K")
        press(Key.DirectionCenter)
        press(Key.DirectionDown)
        press(Key.DirectionCenter)
        settle { saved.quality == FeaturedQuality.FULL_HD }
        press(Key.DirectionCenter)
        composeTestRule.waitForIdle()
        assertTrue(composeTestRule.onAllNodes(hasText("4K")).fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun whileChoosingItSaysHowManyAreLeft() {
        show()
        line(2, 2)
        press(Key.DirectionCenter)
        settle {
            composeTestRule
                .onAllNodes(hasText("312 titoli su 540"), useUnmergedTree = true)
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        press(Key.Back)
        line(2, 0)
        press(Key.DirectionCenter)
        settle { composeTestRule.onAllNodes(hasText("film su", true), useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }
    }

    @Test
    fun withoutAnAnswerNothingIsSaidOfHowMany() {
        coEvery { titles.count(any()) } throws IllegalStateException("offline")
        show()
        line(2, 2)
        press(Key.DirectionCenter)
        coVerify(timeout = 5000) { titles.count(any()) }
        composeTestRule.waitForIdle()
        assertTrue(composeTestRule.onAllNodes(hasText(" su ", true), useUnmergedTree = true).fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun itSaysWhenNoTitleIsLeft() {
        found = 0
        show()
        // The titles of always are not checked
        coVerify(exactly = 0) { titles.find(any()) }
        assertTrue(composeTestRule.onAllNodes(hasText("Nessun titolo", substring = true)).fetchSemanticsNodes().isEmpty())
        line(2, 8)
        press(Key.DirectionCenter)
        settle { composeTestRule.onAllNodes(hasText("Nessun titolo", substring = true)).fetchSemanticsNodes().isNotEmpty() }
        composeTestRule.onNodeWithTag("featured_unwatched").assertIsFocused()
        // Said in every group
        line(0, 0)
        shows("Nessun titolo")
    }

    @Test
    fun theLanguagesAreChosenAsInTheLibraries() {
        show()
        line(2, 6)
        focused("Lingua audio")
        focused("Qualsiasi")
        press(Key.DirectionCenter)
        press(Key.DirectionDown, 2)
        press(Key.DirectionCenter)
        settle { saved.audioLanguages == setOf("it", "ita") }
        press(Key.Back)
        focused("Italiano")
        line(2, 7)
        focused("Lingua sottotitoli")
    }

    @Test
    fun aLanguageTheServerNoLongerHasIsTakenOutAlone() {
        saved = FeaturedFilters(audioLanguages = setOf("it", "ita", "fra"))
        show()
        line(2, 6)
        focused("Francese, Italiano")
        press(Key.DirectionCenter)
        // "Qualsiasi", then "Francese", which the server does not offer, then the others
        press(Key.DirectionDown)
        composeTestRule.onNode(isFocused() and hasText("Francese")).assertExists()
        press(Key.DirectionCenter)
        settle { saved.audioLanguages == setOf("it", "ita") }
        // Its line stays while the panel is open
        composeTestRule.onNode(isFocused() and hasText("Francese")).assertExists()
    }

    @Test
    fun oneLineForTheGenres() {
        saved = FeaturedFilters(genres = setOf(uuid("Azione"), uuid("Giallo")), excludedGenres = setOf(uuid("Giallo")))
        show()
        line(2, 4)
        // Saved both as wanted & as left out: left out
        focused("1 scelto, 1 escluso")
        press(Key.DirectionCenter)
        assertEquals(1, dialogs())
        // The box of "Azione", the first
        press(Key.DirectionCenter)
        settle { saved.excludedGenres == setOf(uuid("Giallo"), uuid("Azione")) && saved.genres.isEmpty() }
        press(Key.Back)
        assertEquals(0, dialogs())
        focused("Generi")
    }

    @Test
    fun whatIsGoneIsIgnored() {
        saved = FeaturedFilters(libraries = setOf(uuid("Film"), uuid("Tolta")), genres = setOf(uuid("Tolto")))
        show()
        line(1, 0)
        focused("Film")
        line(2, 8)
        press(Key.DirectionCenter)
        settle { !saved.onlyUnwatched }
        assertEquals(setOf(uuid("Film")), saved.libraries)
        assertEquals(emptySet<UUID>(), saved.genres)
    }

    @Test
    fun turnedOffOnlyItsSwitchIsLeft() {
        show()
        press(Key.DirectionCenter)
        assertTrue(models.prefs.interfacePreferences.homeFeaturedHidden)
        composeTestRule.onNodeWithTag("featured_show").assertIsFocused()
        assertTrue(composeTestRule.onAllNodes(hasText("Da dove")).fetchSemanticsNodes().isEmpty())
        assertTrue(composeTestRule.onAllNodes(hasText("Numero di titoli")).fetchSemanticsNodes().isEmpty())
        press(Key.DirectionCenter)
        assertFalse(models.prefs.interfacePreferences.homeFeaturedHidden)
        shows("Da dove")
    }

    @Test
    fun theDurationIsScrolledAndResetPutsItBack() {
        show()
        line(0, 2)
        focused("8 secondi")
        press(Key.DirectionCenter)
        press(Key.DirectionUp, 2)
        press(Key.DirectionCenter)
        settle { saved.seconds == 10 }
        // Only how it looks: the same titles
        assertEquals(FeaturedFilters(), saved.chosen)
        assertFalse(saved.asksServer)
        press(Key.DirectionCenter)
        press(Key.DirectionUp, 30)
        press(Key.DirectionCenter)
        settle { saved.seconds == FEATURED_NEVER }
        focused("Mai")
        line(0, 3)
        press(Key.DirectionCenter)
        settle { saved.seconds == FEATURED_SECONDS }
    }

    @Test
    fun newTitlesAreOfferedOnlyForThoseDrawn() {
        listOf(FeaturedOrder.RECENT, FeaturedOrder.RATING).forEach {
            assertFalse(it.name, it in listOf(FeaturedOrder.RANDOM, FeaturedOrder.DYNAMIC))
        }
        show()
        assertTrue(composeTestRule.onAllNodes(hasText("Cambia titoli adesso")).fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun newTitlesAtOnceAndOnlyOnePressAtATime() {
        saved = FeaturedFilters(order = FeaturedOrder.RANDOM, seconds = 12)
        val server = CompletableDeferred<Unit>()
        coEvery { titles.redraw(any(), any()) } coAnswers { server.await() }
        show()
        line(3, 1)
        composeTestRule.onNodeWithTag("featured_redraw").assertIsFocused()
        press(Key.DirectionCenter)
        settle { composeTestRule.onAllNodes(hasText("Aggiornamento in corso", true)).fetchSemanticsNodes().isNotEmpty() }
        press(Key.DirectionCenter, 2)
        server.complete(Unit)
        settle { composeTestRule.onAllNodes(hasText("Titoli aggiornati")).fetchSemanticsNodes().isNotEmpty() }
        composeTestRule.onNodeWithTag("featured_redraw").assertIsFocused()
        coVerify(exactly = 1) { titles.redraw(saved.chosen, 2) }
    }

    @Test
    fun newTitlesWithoutTheServer() {
        saved = FeaturedFilters(order = FeaturedOrder.DYNAMIC)
        coEvery { titles.redraw(any(), any()) } throws IllegalStateException("offline")
        show()
        line(3, 1)
        press(Key.DirectionCenter)
        settle {
            composeTestRule.onAllNodes(hasText("restano i titoli di prima", true)).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("featured_redraw").assertIsFocused()
    }

    @Test
    fun oneAgeOrMore() {
        saved = FeaturedFilters(minRating = 7)
        show()
        line(2, 5)
        focused("Classificazione per età")
        focused("Qualsiasi")
        press(Key.DirectionCenter)
        press(Key.DirectionDown)
        press(Key.DirectionCenter)
        press(Key.DirectionDown)
        press(Key.DirectionCenter)
        settle { saved.ratings == setOf("T", "6+") }
        assertEquals(1, dialogs())
        press(Key.Back)
        focused("T, 6+")
        assertEquals(7, saved.minRating)
        line(0, 3)
        press(Key.DirectionCenter)
        settle { saved == FeaturedFilters() }
    }

    @Test
    fun theBackdropHasNoCount() {
        show()
        line(2, 1)
        focused("Qualità minima dello sfondo")
        settle { composeTestRule.onAllNodes(hasText("Viene controllata dopo", true)).fetchSemanticsNodes().isNotEmpty() }
        press(Key.DirectionCenter)
        press(Key.DirectionUp, 4)
        press(Key.DirectionCenter)
        settle { saved.backdrop == BackdropQuality.UHD }
        focused("4K")
        line(2, 2)
        press(Key.DirectionCenter)
        Thread.sleep(1500)
        composeTestRule.waitForIdle()
        assertTrue(composeTestRule.onAllNodes(hasText(" su ", true), useUnmergedTree = true).fetchSemanticsNodes().isEmpty())
        coVerify(exactly = 0) { titles.count(any()) }
        press(Key.Back)
        line(0, 3)
        press(Key.DirectionCenter)
        settle { saved == FeaturedFilters() }
    }

    @Test
    fun screenshots() {
        saved = FeaturedFilters(minRating = 7, quality = FeaturedQuality.HD, genres = setOf(uuid("Giallo"), uuid("Azione")))
        show()
        line(2, 0)
        shot("impostazioni_evidenza")
        press(Key.DirectionCenter)
        settle { composeTestRule.onAllNodes(hasText("film su", true), useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }
        shot("qualita_minima")
    }

    private fun shot(name: String) {
        val dir = System.getenv("REDESIGN_SHOTS") ?: return
        val page =
            composeTestRule
                .onAllNodes(isRoot())[0]
                .captureToImage()
                .asAndroidBitmap()
                .copy(Bitmap.Config.ARGB_8888, true)
        ShadowDialog.getLatestDialog()?.takeIf { it.isShowing }?.window?.decorView?.let {
            val canvas = android.graphics.Canvas(page)
            canvas.drawColor(0x99000000.toInt())
            it.draw(canvas)
        }
        File(dir, "$name.png").outputStream().use { page.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
