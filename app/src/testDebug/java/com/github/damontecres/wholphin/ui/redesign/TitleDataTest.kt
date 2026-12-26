package com.github.damontecres.wholphin.ui.redesign

import android.content.Context
import android.content.res.Resources
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.test.core.app.ApplicationProvider
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.test.movie
import com.github.damontecres.wholphin.ui.cards.ItemCardImageType
import org.jellyfin.sdk.model.api.BaseItemKind
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/** The line of data, the times and the sign on the cards */
@Config(sdk = [34], qualifiers = "it")
@RunWith(RobolectricTestRunner::class)
class TitleDataTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private val resources: Resources = ApplicationProvider.getApplicationContext<Context>().resources

    @Test
    fun timesAreInWords() {
        assertEquals("2 h 14 min", resources.inWords(134.minutes))
        assertEquals("2 h", resources.inWords(120.minutes))
        assertEquals("47 min", resources.inWords(47.minutes))
    }

    @Test
    fun chaptersSayWhereTheyStart() {
        assertEquals("Inizio", chapterTime(resources, 0.seconds))
        assertEquals("8:05", chapterTime(resources, 485.seconds))
        assertEquals("1:02:03", chapterTime(resources, 3723.seconds))
    }

    @Test
    fun whatIsMissingIsNotSaid() {
        val full =
            movie(
                name = "Film",
            ).copy(productionYear = 2021, runTimeTicks = 134.minutes.inWholeMilliseconds * 10_000, genres = listOf("Dramma", "Altro"))
        assertEquals(listOf("2021", "2 h 14 min", "Dramma"), titleData(resources, BaseItem(full)))
        val empty = full.copy(productionYear = null, runTimeTicks = null, genres = null)
        assertEquals(emptyList<String>(), titleData(resources, BaseItem(empty)))
        val episode = full.copy(type = BaseItemKind.EPISODE, parentIndexNumber = 0, indexNumber = 3, premiereDate = null)
        assertEquals(listOf("Speciali, episodio 3", "2 h 14 min"), titleData(resources, BaseItem(episode)))
    }

    private data class Sign(
        val favorite: Boolean = false,
        val watched: Boolean = false,
        val left: Int = 0,
        val percent: Double? = null,
        val versions: Int = 0,
        val text: String? = null,
    )

    @Test
    fun oneSignOnACard() {
        val sign = mutableStateOf(Sign())
        composeTestRule.setContent {
            Box {
                with(sign.value) {
                    CardMarks(ItemCardImageType.MOVIE, favorite, watched, left, percent, versions, text)
                }
            }
        }
        val tags = listOf("watched", "count", "favorite", "versions", "text").map { "mark_$it" } + "card_progress"

        fun shown(value: Sign): List<String> {
            sign.value = value
            composeTestRule.waitForIdle()
            return tags.filter { composeTestRule.onAllNodesWithTag(it).fetchSemanticsNodes().isNotEmpty() }
        }
        assertEquals(emptyList<String>(), shown(Sign()))
        assertEquals(listOf("mark_watched"), shown(Sign(favorite = true, watched = true, versions = 2, text = "E1")))
        assertEquals(listOf("mark_count"), shown(Sign(favorite = true, left = 4, versions = 2)))
        assertEquals(listOf("mark_favorite"), shown(Sign(favorite = true, versions = 2, text = "E1")))
        assertEquals(listOf("mark_versions"), shown(Sign(versions = 2, text = "E1")))
        assertEquals(listOf("mark_text"), shown(Sign(text = "E1")))
        // Started again: how far, not that it was watched
        assertEquals(listOf("card_progress"), shown(Sign(watched = true, percent = 40.0)))
    }
}
