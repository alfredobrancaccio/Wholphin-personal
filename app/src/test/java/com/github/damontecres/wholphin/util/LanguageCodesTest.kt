package com.github.damontecres.wholphin.util

import com.github.damontecres.wholphin.ui.preferences.user.inOrder
import com.github.damontecres.wholphin.ui.preferences.user.languagesMatching
import com.github.damontecres.wholphin.ui.preferences.user.preferredLanguages
import org.jellyfin.sdk.model.api.CultureDto
import org.junit.Assert
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class LanguageCodesTest {
    @Test
    fun languageNameResolvesIso639AndBcp47Spanish() {
        val spa = languageName("spa")
        assertNotEquals("spa", spa.lowercase())
        assertEquals(spa, languageName("es"))
        assertEquals(spa, languageName("es-419"))
        assertEquals(spa, languageName("es_419"))
        assertEquals(spa, languageName("ES-419"))
    }

    @Test
    fun languageNameKeepsUnknownPlaceholders() {
        assertEquals("Unknown", languageName(null))
        assertEquals("Unknown", languageName("und"))
    }

    @Test
    fun sameLanguageMatchesSpanishVariants() {
        assertTrue("spa".sameLanguage("es"))
        assertTrue("spa".sameLanguage("es-419"))
        assertTrue("es".sameLanguage("es-419"))
        assertTrue("spa".sameLanguage("ES-419"))
        assertFalse("spa".sameLanguage("eng"))
        assertFalse("spa".sameLanguage("und"))
        assertFalse((null as String?).sameLanguage("spa"))
    }

    @Test
    fun sameLanguageMatchesOtherCultureTags() {
        assertTrue("por".sameLanguage("pt-BR"))
        assertTrue("eng".sameLanguage("en-US"))
        assertTrue("ger".sameLanguage("deu"))
        assertTrue("chi".sameLanguage("zho"))
        assertTrue("chi".sameLanguage("zh-Hans"))
        assertFalse("pt-BR".sameLanguage("spa"))
        // Java writes these in the old or in the new way depending on its version
        assertTrue("he".sameLanguage("heb"))
        assertTrue("id".sameLanguage("ind"))
    }

    @Test
    fun `A list puts the same code before an equivalent one`() {
        val tracks = listOf("eng", "pt-PT", null, "und", "pt-BR", "por")
        Assert.assertEquals(
            listOf("pt-BR", "pt-PT", "por", "eng", null, "und"),
            tracks.sortedByDescending { it.languageRank("pt-BR") },
        )
        Assert.assertEquals(
            listOf("ita", "it", "eng"),
            listOf("eng", "it", "ita").sortedByDescending { it.languageRank("ita") },
        )
    }

    private fun <T> inItalian(block: () -> T): T {
        val before = Locale.getDefault()
        Locale.setDefault(Locale.ITALY)
        return try {
            block()
        } finally {
            Locale.setDefault(before)
        }
    }

    @Test
    fun `Every way to write a language is the same one`() =
        inItalian {
            listOf("it", "ita", "ITA", " it_IT ", "it-IT", "Italian", "Italiano", "italian (Italy)").forEach {
                Assert.assertEquals(it, "Italiano", languageName(it))
            }
            listOf("en", "eng", "English", "inglese", "English [SDH]").forEach { assertTrue(it, it.sameLanguage("eng")) }
            assertTrue("ger".sameLanguage("Deutsch"))
            assertTrue("deu".sameLanguage("Tedesco"))
            assertTrue("fre".sameLanguage("français"))
        }

    @Test
    fun `An unknown code stays as it is, apart from the others`() {
        Assert.assertEquals("Xyz", languageName("Xyz"))
        Assert.assertEquals("qqq", languageName("qqq"))
        assertFalse("qqq".sameLanguage("qqa"))
    }

    @Test
    fun `The server is asked for every way to write a language`() {
        noteLanguages(listOf("it-IT", "ITA"))
        val asked = languageSpellings(listOf("eng", "ita"))
        assertTrue(asked.containsAll(listOf("eng", "en", "English", "ita", "it", "Italian", "Italiano", "it-IT", "ITA")))
        assertTrue(languageSpellings(listOf("ger")).containsAll(listOf("deu", "de")))
        Assert.assertEquals(listOf("qqq"), languageSpellings(listOf("qqq")))
    }

    @Test
    fun `Preferred languages are in the app's language, found by either name or code`() =
        inItalian {
            fun culture(
                three: String,
                two: String,
                name: String,
            ) = CultureDto(
                name = name,
                displayName = name,
                twoLetterIsoLanguageName = two,
                threeLetterIsoLanguageName = three,
                threeLetterIsoLanguageNames = listOf(three),
            )
            val languages =
                preferredLanguages(
                    listOf(
                        culture("por", "pt", "Portuguese"),
                        culture("ita", "it", "Italian"),
                        culture("por", "pt-BR", "Portuguese (Brazil)"),
                        culture("ger", "de", "German"),
                    ),
                ).inOrder()
            Assert.assertEquals(
                listOf("Italiano", "Portoghese", "Portoghese (Brasile)", "Tedesco"),
                languages.map { it.name },
            )
            listOf("tedesco", "German", "ger", "deu", "de").forEach { query ->
                Assert.assertEquals(query, "ger", languages.languagesMatching(query).first().iso)
            }
        }
}
