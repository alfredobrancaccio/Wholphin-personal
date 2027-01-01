package com.github.damontecres.wholphin.ui.redesign

/*
 * Wholphin-Personal redesign: the line of data under a title. One style for all the pages: the year,
 * how long, the kind, then the ratings the user asked for
 */

import android.content.res.Resources
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.tv.material3.LocalTextStyle
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.preferences.DisplayToggle
import com.github.damontecres.wholphin.ui.components.rememberQuickDetailsContentMap
import com.github.damontecres.wholphin.ui.getDateFormatter
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import com.github.damontecres.wholphin.ui.roundMinutes
import com.github.damontecres.wholphin.ui.seasonEpisode
import com.github.damontecres.wholphin.ui.seriesProductionYears
import com.github.damontecres.wholphin.ui.timeRemaining
import com.github.damontecres.wholphin.ui.util.LocalInterfaceCustomization
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.extensions.ticks
import kotlin.time.Duration

/** Between two data, wherever they are on the same line */
const val DATA_SEPARATOR = "\u2002·\u2002"

/** "2 h 14 min", "47 min": never seconds, they mean nothing here */
fun Resources.inWords(duration: Duration): String {
    val minutes = duration.roundMinutes.inWholeMinutes.toInt()
    val hours = minutes / 60
    val rest = minutes % 60
    return when {
        hours > 0 && rest > 0 -> getString(R.string.personal_time_hours_minutes, hours, rest)
        hours > 0 -> getString(R.string.personal_time_hours, hours)
        else -> getString(R.string.personal_time_minutes, rest)
    }
}

private fun kind(item: BaseItem): String? =
    item.data.genres
        ?.firstOrNull { it.isNotBlank() }

/** What the line says, before the ratings */
internal fun titleData(
    resources: Resources,
    item: BaseItem,
    seasons: Int? = null,
    remaining: Boolean = false,
): List<String> {
    val data = item.data
    val time =
        data.timeRemaining
            ?.takeIf { remaining && item.playbackPosition > Duration.ZERO }
            ?.let { resources.getString(R.string.personal_time_left, resources.inWords(it)) }
            ?: data.runTimeTicks
                ?.ticks
                ?.takeIf { it > Duration.ZERO }
                ?.let { resources.inWords(it) }
    return when (item.type) {
        BaseItemKind.SERIES -> {
            val count = seasons?.takeIf { it > 0 } ?: data.childCount?.takeIf { it > 0 }
            listOfNotNull(
                data.seriesProductionYears,
                count?.let { resources.getQuantityString(R.plurals.personal_seasons, it, it) },
                kind(item),
            )
        }

        BaseItemKind.EPISODE -> {
            val season = data.parentIndexNumber
            val number = data.indexNumber
            val place =
                when {
                    season == null || number == null -> data.seasonEpisode
                    season == 0 -> resources.getString(R.string.personal_special_place, number)
                    else -> resources.getString(R.string.personal_episode_place, season, number)
                }
            listOfNotNull(place, data.premiereDate?.let { getDateFormatter().format(it) }, time)
        }

        BaseItemKind.MOVIE, BaseItemKind.VIDEO, BaseItemKind.MUSIC_VIDEO -> {
            listOfNotNull(data.productionYear?.toString(), time, kind(item))
        }

        // Collections, playlists, seasons & the rest: what the app says of them
        else -> {
            item.ui.quickDetails.basic.text
                .split("•")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
        }
    }
}

/** The line of data of [item], with the ratings turned on in the settings */
@Composable
fun TitleData(
    item: BaseItem,
    modifier: Modifier = Modifier,
    seasons: Int? = null,
    remaining: Boolean = false,
    maxLines: Int = 1,
    fact: String? = null,
) {
    val resources = LocalResources.current
    val wanted = LocalInterfaceCustomization.current.enabledDisplayToggles
    val text =
        remember(item, seasons, remaining, fact, wanted, resources) {
            val ui = item.ui.quickDetails
            val ratings =
                listOfNotNull(
                    ui.officialRating.takeIf { DisplayToggle.OFFICIAL_RATING in wanted },
                    ui.communityRating.takeIf { DisplayToggle.COMMUNITY_RATING in wanted },
                    ui.criticRating.takeIf { DisplayToggle.CRITIC_RATING in wanted },
                ).map { it.withoutDot() }.filter { it.isNotEmpty() }
            buildAnnotatedString {
                ((titleData(resources, item, seasons, remaining) + listOfNotNull(fact)).map { AnnotatedString(it) } + ratings)
                    .forEachIndexed { index, part ->
                        if (index > 0) append(DATA_SEPARATOR)
                        append(part)
                    }
            }
        }
    if (text.isNotEmpty()) {
        DataLine(text, modifier, rememberQuickDetailsContentMap(LocalTextStyle.current.copy(fontSize = AppText.Body)), maxLines)
    }
}

/** The app puts its own separator before each rating */
private fun AnnotatedString.withoutDot(): AnnotatedString {
    val from = text.indexOfFirst { !it.isWhitespace() && it != '•' }
    return if (from < 0) AnnotatedString("") else subSequence(from, text.length)
}

@Composable
fun DataLine(
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    inline: Map<String, InlineTextContent> = emptyMap(),
    maxLines: Int = 1,
) {
    Text(
        text = text,
        color = PlayerTheme.Content.copy(alpha = DATA_ALPHA),
        fontSize = AppText.Body,
        lineHeight = AppText.BodyLine,
        inlineContent = inline,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier.testTag("title_data"),
    )
}

/** On the darkened image it is easier to read than the 65% of a plain page */
private const val DATA_ALPHA = .72f
