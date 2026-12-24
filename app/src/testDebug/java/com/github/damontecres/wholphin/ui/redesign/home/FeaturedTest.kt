package com.github.damontecres.wholphin.ui.redesign.home

import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.data.model.HomeRowConfig
import com.github.damontecres.wholphin.data.model.HomeRowViewOptions
import com.github.damontecres.wholphin.ui.util.StringStringProvider
import com.github.damontecres.wholphin.util.HomeRowLoadingState
import org.jellyfin.sdk.model.api.BaseItemDto
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.UserItemDataDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.UUID

/** Which titles are featured */
@Config(sdk = [34])
@RunWith(RobolectricTestRunner::class)
class FeaturedTest {
    private fun item(
        name: String,
        type: BaseItemKind = BaseItemKind.MOVIE,
        played: Boolean = false,
        backdrop: Boolean = true,
    ): BaseItem {
        val id = UUID.nameUUIDFromBytes(name.toByteArray())
        return BaseItem(
            BaseItemDto(
                id = id,
                type = type,
                name = name,
                backdropImageTags = if (backdrop) listOf("tag") else emptyList(),
                userData =
                    UserItemDataDto(
                        playbackPositionTicks = 0,
                        playCount = 0,
                        isFavorite = false,
                        played = played,
                        key = name,
                        itemId = id,
                    ),
            ),
        )
    }

    private fun row(
        items: List<BaseItem>,
        type: HomeRowConfig? = HomeRowConfig.RecentlyAdded(UUID.randomUUID(), HomeRowViewOptions()),
    ) = HomeRowLoadingState.Success(StringStringProvider("Riga"), items, rowType = type)

    private fun names(rows: List<HomeRowLoadingState>) = featuredFromRows(rows).map { it.name }

    @Test
    fun onlyUnseenFilmsAndSeriesWithABackdrop() {
        val row =
            row(
                listOf(
                    item("Film"),
                    item("Visto", played = true),
                    item("Senza sfondo", backdrop = false),
                    item("Puntata", BaseItemKind.EPISODE),
                    item("Stagione", BaseItemKind.SEASON),
                    item("Raccolta", BaseItemKind.BOX_SET),
                    item("Serie", BaseItemKind.SERIES),
                ),
            )
        assertEquals(listOf("Film", "Serie"), names(listOf(row)))
    }

    @Test
    fun oneLibraryAfterTheOtherSixAtMostAndEachOnce() {
        val films = row(List(5) { item("F$it") })
        val series = row(listOf(item("S0", BaseItemKind.SERIES), item("F0"), item("S2", BaseItemKind.SERIES)))
        val other = row(listOf(item("Altro")), HomeRowConfig.ContinueWatching())
        assertEquals(listOf("F0", "S0", "F1", "F2", "S2", "F3"), names(listOf(other, films, series)))
        assertTrue(names(listOf(other)).isEmpty())
    }

    @Test
    fun aRequestOnlyWithoutRecentlyAddedRows() {
        assertTrue(needsFeaturedRequest(listOf(row(emptyList(), HomeRowConfig.ContinueWatching()))))
        assertTrue(!needsFeaturedRequest(listOf(row(emptyList()))))
    }
}
