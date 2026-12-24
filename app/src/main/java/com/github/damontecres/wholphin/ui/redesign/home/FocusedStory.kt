package com.github.damontecres.wholphin.ui.redesign.home

/*
 * The story above the rows: what the focused card is. Only what is already at hand, nothing is asked
 */

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.tv.material3.MaterialTheme
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.ui.components.QuickDetails
import com.github.damontecres.wholphin.ui.redesign.ItemDetails
import com.github.damontecres.wholphin.ui.redesign.Story
import com.github.damontecres.wholphin.ui.redesign.rememberRested
import com.github.damontecres.wholphin.ui.redesign.rememberSizedLogoUrl
import com.github.damontecres.wholphin.util.HomeRowLoadingState
import org.jellyfin.sdk.model.api.BaseItemKind

/** These are only names: there is nothing else to tell about them */
private val nameOnly = setOf(BaseItemKind.GENRE, BaseItemKind.STUDIO, BaseItemKind.TV_CHANNEL, BaseItemKind.CHANNEL)

@Composable
internal fun FocusedStory(
    row: HomeRowLoadingState?,
    column: Int,
    room: Dp,
    showLogo: Boolean,
    modifier: Modifier = Modifier,
) {
    val items = (row as? HomeRowLoadingState.Success)?.items
    val item = items?.getOrNull(column)
    Box(modifier.testTag("home_story")) {
        if (item == null) {
            // "View more" is a name too
            if (items != null && items.isNotEmpty() && column >= items.size) {
                NameStory(stringResource(R.string.view_more), room)
            }
        } else if (item.type in nameOnly) {
            NameStory(item.title ?: item.name.orEmpty(), room)
        } else {
            ItemStory(item, room, showLogo)
        }
    }
}

@Composable
private fun NameStory(
    name: String,
    room: Dp,
) {
    Story(title = name, compact = true, level = storyFit(room, false).level, kicker = "")
}

@Composable
private fun ItemStory(
    item: BaseItem,
    room: Dp,
    showLogo: Boolean,
) {
    val partOfSeries =
        (item.type == BaseItemKind.EPISODE || item.type == BaseItemKind.SEASON) && item.data.seriesName != null
    val logo = rememberSizedLogoUrl(item).takeIf { showLogo }
    // With the series' logo its name is not written: the episode's goes under it
    val underLogo = partOfSeries && logo != null
    val fit = storyFit(room, underLogo)
    // The title at once, the rest once the focus rests
    val rested = rememberRested(item.id.toString())
    Story(
        title =
            when {
                underLogo -> item.data.seriesName.orEmpty()
                partOfSeries -> item.name.orEmpty()
                else -> item.title ?: item.name.orEmpty()
            },
        compact = true,
        level = fit.level,
        // Always a line above the title, so it stays at the same height
        kicker = if (partOfSeries && logo == null) item.data.seriesName else "",
        logoUrl = logo,
        subtitle = item.name.takeIf { underLogo },
        plot = item.data.overview.takeIf { rested },
        plotLines = fit.plotLines,
        details =
            if (rested) {
                { StoryData(item) }
            } else {
                null
            },
    )
}

/** The data Home shows today */
@Composable
private fun StoryData(item: BaseItem) {
    if (item.type == BaseItemKind.SERIES) {
        ItemDetails(item)
    } else {
        val details = remember(item) { item.ui.quickDetails }
        QuickDetails(
            details = details,
            timeRemaining = item.timeRemainingOrRuntime,
            textStyle = MaterialTheme.typography.titleSmall,
            endsAt = item.data.endDate,
        )
    }
}
