package com.github.damontecres.wholphin.ui.redesign.discover

/*
 * Wholphin-Personal redesign: what the main button of a Discover page says & does in each state. The
 * conditions are the ones of ExpandableDiscoverButtons, keep them aligned with upstream
 */

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.tv.material3.LocalTextStyle
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.data.model.SeerrAvailability
import com.github.damontecres.wholphin.data.model.SeerrItemType
import com.github.damontecres.wholphin.ui.components.rememberQuickDetailsContentMap
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import com.github.damontecres.wholphin.ui.redesign.AppText
import com.github.damontecres.wholphin.ui.redesign.DATA_SEPARATOR
import com.github.damontecres.wholphin.ui.redesign.DataLine
import java.util.Locale

/** What OK on the main button does */
internal enum class MainAction { REQUEST, GO_TO, UNBLOCK, NONE }

internal data class MainButton(
    @param:StringRes val label: Int,
    @param:DrawableRes val icon: Int,
    val action: MainAction,
)

/**
 * @param series a pending request of a series can be opened again, to ask for other seasons
 */
internal fun mainButton(
    availability: SeerrAvailability,
    series: Boolean,
    canRequest: Boolean,
    canManageBlocklist: Boolean,
): MainButton {
    val whilePending = if (series) MainAction.REQUEST else MainAction.NONE
    return when (availability) {
        SeerrAvailability.UNKNOWN -> {
            if (canRequest) {
                MainButton(R.string.request, R.drawable.personal_ic_request, MainAction.REQUEST)
            } else {
                MainButton(R.string.personal_discover_not_available, R.drawable.personal_ic_excluded, MainAction.NONE)
            }
        }

        SeerrAvailability.PENDING -> {
            MainButton(R.string.personal_discover_requested, R.drawable.personal_ic_pending, whilePending)
        }

        SeerrAvailability.PROCESSING -> {
            MainButton(R.string.personal_discover_coming, R.drawable.personal_ic_pending, whilePending)
        }

        SeerrAvailability.PARTIALLY_AVAILABLE,
        SeerrAvailability.AVAILABLE,
        -> {
            MainButton(R.string.personal_discover_go_to, R.drawable.personal_ic_open, MainAction.GO_TO)
        }

        SeerrAvailability.DELETED -> {
            MainButton(R.string.personal_discover_gone, R.drawable.personal_ic_excluded, MainAction.NONE)
        }

        SeerrAvailability.BLOCKLISTED -> {
            if (canManageBlocklist) {
                MainButton(R.string.personal_discover_unblock, R.drawable.personal_ic_request, MainAction.UNBLOCK)
            } else {
                MainButton(R.string.personal_discover_excluded, R.drawable.personal_ic_excluded, MainAction.NONE)
            }
        }
    }
}

/** A request button beside the main one, as for a partially available title */
internal fun hasRequestKey(availability: SeerrAvailability) = availability == SeerrAvailability.PARTIALLY_AVAILABLE

internal fun hasExcludeKey(
    availability: SeerrAvailability,
    canManageBlocklist: Boolean,
) = canManageBlocklist && availability != SeerrAvailability.BLOCKLISTED

/** The sign of a state, one shape for each. Asked & on its way share it, as in the app: the words tell them apart */
@DrawableRes
internal fun statusIcon(availability: SeerrAvailability): Int? =
    when (availability) {
        SeerrAvailability.PENDING, SeerrAvailability.PROCESSING -> R.drawable.personal_ic_pending
        SeerrAvailability.PARTIALLY_AVAILABLE -> R.drawable.personal_ic_partial
        SeerrAvailability.AVAILABLE -> R.drawable.personal_ic_available
        SeerrAvailability.BLOCKLISTED -> R.drawable.personal_ic_excluded
        SeerrAvailability.UNKNOWN, SeerrAvailability.DELETED -> null
    }

@StringRes
internal fun statusText(availability: SeerrAvailability): Int? =
    when (availability) {
        SeerrAvailability.PENDING -> R.string.personal_discover_requested
        SeerrAvailability.PROCESSING -> R.string.personal_discover_coming
        SeerrAvailability.PARTIALLY_AVAILABLE -> R.string.personal_discover_status_partial
        SeerrAvailability.AVAILABLE -> R.string.personal_discover_status_available
        SeerrAvailability.BLOCKLISTED -> R.string.personal_discover_excluded
        SeerrAvailability.UNKNOWN, SeerrAvailability.DELETED -> null
    }

/** What a title is. Nothing for what the app has no name for */
@Composable
internal fun typeText(type: SeerrItemType): String? =
    when (type) {
        SeerrItemType.MOVIE -> R.plurals.movies
        SeerrItemType.TV -> R.plurals.tv_shows
        SeerrItemType.PERSON -> R.plurals.people
        SeerrItemType.UNKNOWN -> null
    }?.let { pluralStringResource(it, 1) }

/** The line of data of a Discover title: the words, the ratings, then its state, which stands out */
@Composable
internal fun DiscoverData(
    words: List<String>,
    availability: SeerrAvailability,
    modifier: Modifier = Modifier,
    audience: Float? = null,
    critic: Float? = null,
) {
    val status = statusText(availability)?.let { stringResource(it) }
    val text =
        remember(words, status, audience, critic) {
            buildAnnotatedString {
                fun part(write: AnnotatedString.Builder.() -> Unit) {
                    if (length > 0) append(DATA_SEPARATOR)
                    write()
                }
                words.filter { it.isNotBlank() }.forEach { part { append(it) } }
                audience?.let {
                    part {
                        append(String.format(Locale.getDefault(), "%.1f", it))
                        appendInlineContent("star")
                    }
                }
                critic?.let {
                    part {
                        append("${it.toInt()}%")
                        appendInlineContent(if (it >= FRESH) "fresh" else "rotten")
                    }
                }
                status?.let {
                    part {
                        withStyle(SpanStyle(color = PlayerTheme.Content, fontWeight = FontWeight.SemiBold)) { append(it) }
                    }
                }
            }
        }
    DataLine(text, modifier, rememberQuickDetailsContentMap(LocalTextStyle.current.copy(fontSize = AppText.Body)))
}

/** As in the app's ratings */
private const val FRESH = 60f
