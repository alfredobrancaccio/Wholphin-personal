package com.github.damontecres.wholphin.ui.redesign.home

/*
 * The story above the rows: what the focused card is. Only what is already at hand, nothing is asked
 */

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.ui.redesign.Story
import com.github.damontecres.wholphin.ui.redesign.TitleData
import com.github.damontecres.wholphin.ui.redesign.rememberRested
import com.github.damontecres.wholphin.ui.redesign.rememberSizedLogoUrl
import com.github.damontecres.wholphin.ui.util.spoilerFree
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
    // It leans on the row: what is missing leaves its room above
    Box(modifier.testTag("home_story"), contentAlignment = Alignment.BottomStart) {
        if (item == null) {
            // "View more" is a name too
            if (items != null && items.isNotEmpty() && column >= items.size) {
                NameStory(stringResource(R.string.view_more), room, row.collection?.name)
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
    subtitle: String? = null,
) {
    Story(title = name, compact = true, level = storyFit(room, false).level, subtitle = subtitle)
}

@Composable
private fun ItemStory(
    original: BaseItem,
    room: Dp,
    showLogo: Boolean,
) {
    // Wholphin-Personal
    val item = spoilerFree(original)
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
        kicker = if (partOfSeries && logo == null) item.data.seriesName else null,
        logoUrl = logo,
        subtitle = item.name.takeIf { underLogo },
        plot = item.data.overview,
        rested = rested,
        plotLines = fit.plotLines,
        details =
            { TitleData(item, remaining = true) },
    )
}
