package com.github.damontecres.wholphin.ui.redesign.discover

/*
 * Wholphin-Personal redesign: the cards & rows of the Discover pages. Content, order & marks are the
 * ones of DiscoverItemCard and DiscoverPersonRow, the frame & the focus are the ones of the new pages
 */

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.data.model.DiscoverItem
import com.github.damontecres.wholphin.data.model.SeerrAvailability
import com.github.damontecres.wholphin.ui.AspectRatios
import com.github.damontecres.wholphin.ui.Cards
import com.github.damontecres.wholphin.ui.FontAwesome
import com.github.damontecres.wholphin.ui.cards.ItemCardImage
import com.github.damontecres.wholphin.ui.cards.ItemCardImageFallback
import com.github.damontecres.wholphin.ui.cards.ItemCardImageType
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import com.github.damontecres.wholphin.ui.redesign.CoverImage
import com.github.damontecres.wholphin.ui.redesign.DATA_SEPARATOR
import com.github.damontecres.wholphin.ui.redesign.FocusMemory
import com.github.damontecres.wholphin.ui.redesign.IconMark
import com.github.damontecres.wholphin.ui.redesign.LiftRow
import com.github.damontecres.wholphin.ui.redesign.LocalPageColors
import com.github.damontecres.wholphin.ui.redesign.MediaCard
import com.github.damontecres.wholphin.ui.redesign.MediaRow
import com.github.damontecres.wholphin.ui.redesign.NameInside
import com.github.damontecres.wholphin.ui.redesign.initials
import com.github.damontecres.wholphin.ui.redesign.mediaRowHeight
import com.github.damontecres.wholphin.ui.redesign.sizedImageUrl

/** The widths TMDB serves posters in, the service asks for the 500 one */
private val TmdbWidths = listOf(92, 154, 185, 342, 500)

private const val TMDB_POSTER = "/t/p/w500/"

/**
 * The address of a poster at the size closest to the card's one, never the original: of TMDB (direct
 * or through Seerr's cache) or of the Jellyfin server, for a title already in the library
 */
internal fun posterUrl(
    url: String?,
    widthPx: Int,
    heightPx: Int,
): String? =
    if (url != null && TMDB_POSTER in url) {
        val width = TmdbWidths.firstOrNull { it >= widthPx } ?: TmdbWidths.last()
        url.replace(TMDB_POSTER, "/t/p/w$width/")
    } else {
        sizedImageUrl(url, heightPx)
    }

/** A row of titles of a movie or series page, such as the similar ones: posters alone */
@Composable
internal fun discoverTitlesRow(
    key: String,
    title: String,
    items: List<DiscoverItem>,
    memory: FocusMemory,
    showLogos: Boolean,
    onClick: (DiscoverItem) -> Unit,
    rowKey: String = key,
): LiftRow =
    LiftRow(rowKey, mediaRowHeight(Cards.height2x3, false, LocalDensity.current.fontScale), hidesControls = true) {
        val width = Cards.height2x3 * AspectRatios.TALL
        val (widthPx, heightPx) = with(LocalDensity.current) { width.roundToPx() to Cards.height2x3.roundToPx() }
        val logos = remember(items, showLogos) { items.map { item -> item.logoUrl.takeIf { showLogos } } }
        MediaRow(title = title, items = items, key = { "${it.type}_${it.id}" }, logos = logos) { index, item, modifier ->
            DiscoverCard(
                item = item,
                width = width,
                height = Cards.height2x3,
                onClick = { onClick(item) },
                modifier = modifier.then(memory.element("$key:$index")).testTag("card_${key}_$index"),
                showLabels = false,
                describedAlone = true,
            )
        }
    }

/** The cast & crew, portraits as in the other new pages */
@Composable
internal fun discoverPeopleRow(
    people: List<DiscoverItem>,
    memory: FocusMemory,
    onClick: (DiscoverItem) -> Unit,
    rowKey: String = "people",
): LiftRow {
    val title = stringResource(R.string.people_title)
    return LiftRow(rowKey, mediaRowHeight(Cards.height2x3, true, LocalDensity.current.fontScale), hidesControls = true) {
        MediaRow(title = title, items = people, key = { "${it.id}_${it.subtitle}" }) { index, person, modifier ->
            MediaCard(
                width = Cards.height2x3 * AspectRatios.TALL,
                height = Cards.height2x3,
                onClick = { onClick(person) },
                onLongClick = {},
                title = person.title,
                subtitle = person.subtitle,
                modifier = modifier.then(memory.element("people:$index")).testTag("card_people_$index"),
            ) {
                Portrait(person)
            }
        }
    }
}

/**
 * A title of Discover, with the sign of how available it is
 *
 * @param showLabels its name & what it is under the image
 * @param describedAlone for a card of a movie or series page without labels: a screen reader still
 * gets the name & the year, and a missing poster has the name inside its frame
 */
@Composable
internal fun DiscoverCard(
    item: DiscoverItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    width: Dp = Cards.height2x3 * AspectRatios.TALL,
    height: Dp = Cards.height2x3,
    onLongClick: () -> Unit = {},
    showLabels: Boolean = true,
    describedAlone: Boolean = false,
) {
    // With the focus the state is told in words, unless the page already does it above the rows
    var focused by remember { mutableStateOf(false) }
    val status = if (focused) statusText(item.availability) else null
    val kind =
        if (showLabels || describedAlone) {
            listOfNotNull(typeText(item.type), item.releaseDate?.year?.toString())
        } else {
            emptyList()
        }
    val subtitle =
        when {
            // Every card of a row is made while it moves: nothing is prepared for what does not show
            !showLabels -> null

            status != null -> stringResource(status)

            else -> kind.joinToString(DATA_SEPARATOR)
        }
    MediaCard(
        width = width,
        height = height,
        onClick = onClick,
        onLongClick = onLongClick,
        title = item.title,
        subtitle = subtitle,
        showLabels = showLabels,
        description = if (describedAlone) (listOfNotNull(item.title) + kind).joinToString(", ") else null,
        modifier = if (showLabels) modifier.onFocusChanged { focused = it.isFocused } else modifier,
    ) {
        val (widthPx, heightPx) = with(LocalDensity.current) { width.roundToPx() to height.roundToPx() }
        ItemCardImage(
            type = ItemCardImageType.from(item.type),
            imageUrl = remember(item.posterUrl, widthPx, heightPx) { posterUrl(item.posterUrl, widthPx, heightPx) },
            // The card says it already
            name = item.title.takeIf { !describedAlone },
            showOverlay = false,
            favorite = false,
            watched = false,
            unwatchedCount = 0,
            watchedPercent = null,
            numberOfVersions = -1,
            useFallbackText = false,
            contentScale = ContentScale.FillBounds,
            modifier = Modifier.fillMaxSize(),
            fallback = {
                if (describedAlone) {
                    NameInside(item.title)
                } else {
                    ItemCardImageFallback(name = null, useFallbackText = false, modifier = Modifier)
                }
            },
        )
        AvailabilityMark(item.availability)
    }
}

/** One white sign at most, as on the other cards */
@Composable
private fun BoxScope.AvailabilityMark(availability: SeerrAvailability) {
    val icon = statusIcon(availability) ?: return
    val text = statusText(availability) ?: return
    Box(Modifier.align(Alignment.TopEnd).padding(6.dp)) {
        IconMark(icon, text, "mark_${availability.name.lowercase()}")
    }
}

/** A portrait 2:3, cropped from the bottom so that faces stay. Without a photo, the initials */
@Composable
private fun Portrait(person: DiscoverItem) {
    var failed by remember(person.posterUrl) { mutableStateOf(false) }
    val (widthPx, heightPx) =
        with(LocalDensity.current) { (Cards.height2x3 * AspectRatios.TALL).roundToPx() to Cards.height2x3.roundToPx() }
    val url = remember(person.posterUrl, widthPx, heightPx) { posterUrl(person.posterUrl, widthPx, heightPx) }
    if (url != null && !failed) {
        CoverImage(
            model = url,
            contentDescription = person.title,
            contentScale = ContentScale.Crop,
            alignment = Alignment.TopCenter,
            onError = { failed = true },
            modifier = Modifier.fillMaxSize(),
        )
    } else {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxSize().background(LocalPageColors.current.emptyImage, PlayerTheme.ImageShape),
        ) {
            val initials = remember(person.title) { initials(person.title) }
            Text(
                text = initials ?: stringResource(R.string.fa_user),
                fontFamily = if (initials == null) FontAwesome else null,
                color = PlayerTheme.ContentMuted,
                fontSize = 40.sp,
            )
        }
    }
}
