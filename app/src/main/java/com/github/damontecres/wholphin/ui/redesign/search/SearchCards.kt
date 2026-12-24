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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.data.model.DiscoverItem
import com.github.damontecres.wholphin.data.model.SeerrAvailability
import com.github.damontecres.wholphin.data.model.SeerrItemType
import com.github.damontecres.wholphin.ui.AppColors
import com.github.damontecres.wholphin.ui.AspectRatios
import com.github.damontecres.wholphin.ui.Cards
import com.github.damontecres.wholphin.ui.FontAwesome
import com.github.damontecres.wholphin.ui.LocalImageUrlService
import com.github.damontecres.wholphin.ui.cards.AvailableIndicator
import com.github.damontecres.wholphin.ui.cards.BlocklistedIndicator
import com.github.damontecres.wholphin.ui.cards.ItemCardImage
import com.github.damontecres.wholphin.ui.cards.ItemCardImageType
import com.github.damontecres.wholphin.ui.cards.PartiallyAvailableIndicator
import com.github.damontecres.wholphin.ui.cards.PendingIndicator
import com.github.damontecres.wholphin.ui.cards.rememberImageUrl
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import com.github.damontecres.wholphin.ui.redesign.MediaCard
import com.github.damontecres.wholphin.ui.redesign.initials
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.ImageType
import java.time.OffsetDateTime

/**
 * The side margin inside the search & person pages: the menu already leaves the page's margin, see
 * pagePadding(). This is only the room for the outline of a card
 */
internal val PageInset = 4.dp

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
) {
    val isPerson = item?.type == BaseItemKind.PERSON
    val time = if (item != null && item.type in programTypes) programTime(item) else null
    MediaCard(
        width = shape.width,
        height = shape.height,
        onClick = onClick,
        onLongClick = onLongClick,
        title = item?.title,
        subtitle = subtitle ?: time ?: item?.subtitle?.takeIf { !isPerson },
        base = isPerson,
        modifier = modifier,
    ) {
        when {
            item == null -> {
                Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceVariant))
            }

            isPerson -> {
                Portrait(item, shape.height)
                if (item.favorite) {
                    Icon(
                        imageVector = Icons.Default.Favorite,
                        contentDescription = stringResource(R.string.add_favorite),
                        tint = Color.Red,
                        modifier = Modifier.align(Alignment.TopStart).padding(6.dp).size(18.dp),
                    )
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
                    useFallbackText = false,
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
        AsyncImage(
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
                    .background(MaterialTheme.colorScheme.surfaceVariant),
        ) {
            val letters = remember(name) { initials(name) }
            Text(
                text = letters ?: stringResource(R.string.fa_user),
                fontFamily = if (letters == null) FontAwesome else null,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 40.sp,
            )
        }
    }
}

/** A title of Discover, with its availability & type */
@Composable
fun DiscoverCard(
    item: DiscoverItem?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    width: Dp = Cards.height2x3 * AspectRatios.TALL,
    height: Dp = Cards.height2x3,
    onLongClick: () -> Unit = {},
) {
    MediaCard(
        width = width,
        height = height,
        onClick = onClick,
        onLongClick = onLongClick,
        title = item?.title,
        subtitle = item?.releaseDate?.year?.toString(),
        modifier = modifier,
    ) {
        ItemCardImage(
            type = ItemCardImageType.from(item?.type),
            imageUrl = item?.posterUrl,
            name = item?.title,
            showOverlay = false,
            favorite = false,
            watched = false,
            unwatchedCount = 0,
            watchedPercent = null,
            numberOfVersions = -1,
            useFallbackText = false,
            contentScale = ContentScale.FillBounds,
            modifier = Modifier.fillMaxSize(),
        )
        when (item?.availability) {
            SeerrAvailability.PENDING,
            SeerrAvailability.PROCESSING,
            -> {
                PendingIndicator(Modifier.align(Alignment.TopEnd))
            }

            SeerrAvailability.PARTIALLY_AVAILABLE -> {
                PartiallyAvailableIndicator(Modifier.align(Alignment.TopEnd))
            }

            SeerrAvailability.AVAILABLE -> {
                AvailableIndicator(Modifier.align(Alignment.TopEnd))
            }

            SeerrAvailability.BLOCKLISTED -> {
                BlocklistedIndicator(Modifier.align(Alignment.TopEnd))
            }

            SeerrAvailability.UNKNOWN,
            SeerrAvailability.DELETED,
            null,
            -> {}
        }
        item?.let { DiscoverType(it.type, Modifier.align(Alignment.TopStart)) }
    }
}

@Composable
private fun DiscoverType(
    type: SeerrItemType,
    modifier: Modifier = Modifier,
) {
    val (text, color) =
        when (type) {
            SeerrItemType.MOVIE -> R.plurals.movies to AppColors.Discover.Blue
            SeerrItemType.TV -> R.plurals.tv_shows to AppColors.Discover.Purple
            SeerrItemType.PERSON -> R.plurals.people to AppColors.Discover.Green
            SeerrItemType.UNKNOWN -> return
        }
    Text(
        text = pluralStringResource(text, 1),
        color = PlayerTheme.Content,
        fontSize = 10.sp,
        textAlign = TextAlign.Center,
        modifier =
            modifier
                .padding(4.dp)
                .clip(CircleShape)
                .background(color.copy(alpha = .8f))
                .padding(4.dp),
    )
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
            modifier = Modifier.fillMaxSize().background(PlayerTheme.ControlSurface.compositeOver(Color.Black)),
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
