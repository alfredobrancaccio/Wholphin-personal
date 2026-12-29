package com.github.damontecres.wholphin.ui.redesign

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.unit.dp
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.services.ImageUrlService
import com.github.damontecres.wholphin.ui.LocalImageUrlService
import com.github.damontecres.wholphin.ui.main.HomePageHeader
import com.github.damontecres.wholphin.ui.redesign.search.CardShape
import com.github.damontecres.wholphin.ui.redesign.search.EntryCard
import com.github.damontecres.wholphin.ui.theme.WholphinTheme
import com.github.damontecres.wholphin.ui.util.LocalClock
import com.github.damontecres.wholphin.ui.util.LocalSpoilers
import com.github.damontecres.wholphin.ui.util.Spoilers
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.jellyfin.sdk.model.api.BaseItemDto
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.UserItemDataDto
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.UUID

/** "No spoilers" on a card & on the header of the original Home, one episode seen & one not */
@Config(sdk = [34], qualifiers = "it-w960dp-h540dp-land-xhdpi")
@RunWith(RobolectricTestRunner::class)
class SpoilerScreensTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private fun episode(
        number: Int,
        played: Boolean,
    ) = BaseItem(
        BaseItemDto(
            id = UUID(0, number.toLong()),
            type = BaseItemKind.EPISODE,
            name = "Segreto $number",
            seriesName = "Le maree",
            overview = "Trama $number",
            parentIndexNumber = 1,
            indexNumber = number,
            userData =
                UserItemDataDto(
                    playbackPositionTicks = 0,
                    playCount = 0,
                    isFavorite = false,
                    lastPlayedDate = null,
                    played = played,
                    key = "",
                    itemId = UUID(0, number.toLong()),
                ),
        ),
    )

    private fun written(text: String) =
        composeTestRule.onAllNodesWithText(text, substring = true, useUnmergedTree = true).fetchSemanticsNodes().size

    @Test
    fun onlyTheEpisodeNotSeenIsHidden() {
        val images = mockk<ImageUrlService>(relaxed = true)
        every { images.getItemImageUrl(any<BaseItem>(), any(), any(), any(), any(), any()) } returns null
        val seen = episode(1, true)
        val unseen = episode(2, false)
        composeTestRule.setContent {
            WholphinTheme {
                CompositionLocalProvider(
                    LocalImageUrlService provides images,
                    LocalSpoilers provides Spoilers(hidden = true, titlesToo = true),
                    LocalClock provides
                        com.github.damontecres.wholphin.ui.util
                            .Clock(),
                ) {
                    Column {
                        listOf(seen, unseen).forEach {
                            EntryCard(it, CardShape(200.dp, 112.dp), {}, {})
                        }
                        HomePageHeader(item = unseen, showLogo = false)
                    }
                }
            }
        }
        composeTestRule.waitForIdle()

        assertEquals(0, written("Segreto 2"))
        assertEquals(0, written("Trama 2"))
        assert(written("Segreto 1") > 0)
        assert(written("Episodio 2") > 0)
        verify { images.getItemImageUrl(match<BaseItem> { it.id == unseen.id }, any(), any(), any(), any(), true) }
        verify(exactly = 0) { images.getItemImageUrl(match<BaseItem> { it.id == seen.id }, any(), any(), any(), any(), true) }
    }
}
