package com.github.damontecres.wholphin.ui.redesign.search

/*
 * Wholphin-Personal redesign: the cards of the search & person pages. Images, proportions, sizes &
 * marks are the ones of SearchPageCard.kt, PersonPage.kt and DiscoverItemCard.kt; the frame & the
 * focus are the new ones. Keep them aligned with upstream
 */

import android.text.format.DateUtils
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.ui.AspectRatios
import com.github.damontecres.wholphin.ui.Cards
import com.github.damontecres.wholphin.ui.FontAwesome
import com.github.damontecres.wholphin.ui.LocalImageUrlService
import com.github.damontecres.wholphin.ui.cards.ItemCardImage
import com.github.damontecres.wholphin.ui.cards.ItemCardImageType
import com.github.damontecres.wholphin.ui.cards.rememberImageUrl
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import com.github.damontecres.wholphin.ui.redesign.AppText
import com.github.damontecres.wholphin.ui.redesign.CoverImage
import com.github.damontecres.wholphin.ui.redesign.IconMark
import com.github.damontecres.wholphin.ui.redesign.LocalPageColors
import com.github.damontecres.wholphin.ui.redesign.MediaCard
import com.github.damontecres.wholphin.ui.redesign.initials
import com.github.damontecres.wholphin.ui.util.spoilerFree
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.ImageType
import java.time.OffsetDateTime

/** The size of the image of a card */
data class CardShape(
    val width: Dp,
    val height: Dp,
)

private val programTypes = setOf(BaseItemKind.PROGRAM, BaseItemKind.TV_PROGRAM, BaseItemKind.LIVE_TV_PROGRAM)

/** How high the images of a type are, as in SearchPageCard */
fun typeCardHeight(type: BaseItemKind): Dp =
    when {
        type == BaseItemKind.EPISODE -> Cards.heightEpisode
        type == BaseItemKind.MUSIC_ALBUM || type == BaseItemKind.MUSIC_ARTIST || type == BaseItemKind.AUDIO -> Cards.heightEpisode
        type == BaseItemKind.TV_CHANNEL || type in programTypes -> Cards.HEIGHT_LIVE_TV.dp
        else -> Cards.height2x3
    }

/** The shape of an item of a row of [type]: square music, wide channels & so on */
fun typeCardShape(
    type: BaseItemKind,
    item: BaseItem?,
): CardShape {
    val height = typeCardHeight(type)
    val ratio =
        when {
            type == BaseItemKind.MUSIC_ALBUM || type == BaseItemKind.MUSIC_ARTIST || type == BaseItemKind.AUDIO -> {
                AspectRatios.SQUARE
            }

            type == BaseItemKind.EPISODE || type == BaseItemKind.TV_CHANNEL || type in programTypes -> {
                AspectRatios.WIDE
            }

            // People are portraits in the whole new interface
            type == BaseItemKind.PERSON -> {
                AspectRatios.TALL
            }

            else -> {
                (item?.aspectRatio ?: AspectRatios.TALL).coerceAtLeast(AspectRatios.MIN)
            }
        }
    return CardShape(height * ratio, height)
}

/** The date & time of a program, as in SearchPageCard */
@Composable
private fun programTime(item: BaseItem): String? {
    val context = LocalContext.current
    return remember(item) {
        val start = item.data.startDate
        val end = item.data.endDate
        if (start != null && end != null) {
            val offset = OffsetDateTime.now().offset
            DateUtils.formatDateRange(
                context,
                start.toInstant(offset).epochSecond * 1000,
                end.toInstant(offset).epochSecond * 1000,
                DateUtils.FORMAT_SHOW_TIME or DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_WEEKDAY,
            )
        } else {
            null
        }
    }
}

/**
 * The card of an item: image with its marks, title & subtitle
 *
 * @param subtitle replaces the item's one, such as the episode a series was found by
 * @param showOverlay the marks: watched, favorite, progress
 */
@Composable
fun EntryCard(
    item: BaseItem?,
    shape: CardShape,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    showOverlay: Boolean = true,
    /** The top of the page tells the focused title: nothing is written under the poster */
    coverOnly: Boolean = false,
) {
    // Wholphin-Personal: "No spoilers", only what is shown
    @Suppress("NAME_SHADOWING")
    val item = item?.let { spoilerFree(it) }
    val isPerson = item?.type == BaseItemKind.PERSON
    val time = if (item != null && item.type in programTypes) programTime(item) else null
    MediaCard(
        width = shape.width,
        height = shape.height,
        onClick = onClick,
        onLongClick = onLongClick,
        title = item?.title,
        subtitle = subtitle ?: time ?: item?.subtitle?.takeIf { !isPerson },
        showLabels = !coverOnly,
        description =
            if (coverOnly && item != null) {
                listOfNotNull(item.title, item.subtitle, subtitle).distinct().joinToString(", ")
            } else {
                null
            },
        modifier = modifier,
    ) {
        when {
            item == null -> {
                Box(Modifier.fillMaxSize().background(LocalPageColors.current.emptyImage, PlayerTheme.ImageShape))
            }

            isPerson -> {
                Portrait(item, shape.height)
                if (item.favorite) {
                    Box(Modifier.align(Alignment.TopEnd).padding(6.dp)) {
                        IconMark(R.drawable.personal_ic_favorite_filled, R.string.personal_key_favorite, "mark_favorite")
                    }
                }
            }

            else -> {
                ItemCardImage(
                    type = ItemCardImageType.from(item.type),
                    imageUrl = rememberImageUrl(item, shape.height),
                    name = item.name,
                    showOverlay = showOverlay,
                    favorite = item.favorite,
                    watched = item.played,
                    unwatchedCount = item.data.userData?.unplayedItemCount ?: 0,
                    watchedPercent = item.data.userData?.playedPercentage ?: 0.0,
                    numberOfVersions = item.data.mediaSourceCount ?: 0,
                    // Without a line under it, a missing poster has the name inside its frame
                    useFallbackText = coverOnly,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}

/** A person's picture, cropped from the bottom so that faces stay; without one, the initials */
@Composable
fun Portrait(
    person: BaseItem,
    height: Dp,
) {
    val imageUrlService = LocalImageUrlService.current
    val px = with(LocalDensity.current) { height.roundToPx() }
    val url = remember(person, px) { imageUrlService.getItemImageUrl(person, ImageType.PRIMARY, fillHeight = px) }
    Picture(url.takeIf { person.data.imageTags?.containsKey(ImageType.PRIMARY) != false }, person.name)
}

@Composable
fun Picture(
    url: String?,
    name: String?,
    modifier: Modifier = Modifier,
) {
    var failed by remember(url) { mutableStateOf(false) }
    if (url != null && !failed) {
        CoverImage(
            model = url,
            contentDescription = name,
            contentScale = ContentScale.Crop,
            alignment = Alignment.TopCenter,
            onError = { failed = true },
            modifier = modifier.fillMaxSize(),
        )
    } else {
        Box(
            contentAlignment = Alignment.Center,
            modifier =
                modifier
                    .fillMaxSize()
                    .background(LocalPageColors.current.emptyImage, PlayerTheme.ImageShape),
        ) {
            val letters = remember(name) { initials(name) }
            Text(
                text = letters ?: stringResource(R.string.fa_user),
                fontFamily = if (letters == null) FontAwesome else null,
                color = PlayerTheme.ContentMuted,
                fontSize = AppText.TitleSmall,
            )
        }
    }
}

/** The card after the last title of a row which has more */
@Composable
fun MoreCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    MediaCard(
        width = Cards.height2x3 * AspectRatios.TALL,
        height = Cards.height2x3,
        onClick = onClick,
        onLongClick = {},
        title = stringResource(R.string.view_more),
        modifier = modifier,
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxSize().background(LocalPageColors.current.emptyImage, PlayerTheme.ImageShape),
        ) {
            Icon(
                painter = painterResource(R.drawable.personal_ic_chevron),
                contentDescription = null,
                tint = PlayerTheme.Content,
                modifier = Modifier.size(40.dp),
            )
        }
    }
}
