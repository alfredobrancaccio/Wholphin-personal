package com.github.damontecres.wholphin.ui.redesign

/*
 * The rows of the movie page. Images, proportions, sizes, spacing, titles, order & content are the
 * ones of MovieDetails.kt and of the cards it uses (PersonRow, ChapterRow, ExtrasRow, ItemRow +
 * SeasonCard, DiscoverRow): only the frame & the focus are new. Keep them aligned with upstream
 */

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.data.ExtrasItem
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.data.model.Chapter
import com.github.damontecres.wholphin.data.model.DiscoverItem
import com.github.damontecres.wholphin.data.model.Person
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
import com.github.damontecres.wholphin.ui.formatDuration
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import com.github.damontecres.wholphin.ui.roundSeconds
import org.jellyfin.sdk.model.api.ImageType
import java.util.UUID

private val ChapterHeight = 120.dp

@Composable
fun peopleRow(
    people: List<Person>,
    memory: FocusMemory,
    onClick: (Person) -> Unit,
    onLongClick: (Person) -> Unit,
): LiftRow {
    val title = stringResource(R.string.people_title)
    return LiftRow("people", rowHeight(Cards.height2x3, true), hidesControls = true) {
        MediaRow(title = title, items = people, key = { it.id }) { index, person, modifier ->
            MediaCard(
                width = Cards.height2x3 * AspectRatios.TALL,
                height = Cards.height2x3,
                onClick = { onClick(person) },
                onLongClick = { onLongClick(person) },
                title = person.name,
                subtitle = person.role,
                base = true,
                modifier = modifier.then(memory.element("people:$index")).testTag("card_people_$index"),
            ) {
                PersonImage(person)
            }
        }
    }
}

/** The first letters of the first and last word of a name */
internal fun initials(name: String?): String? {
    val words = name.orEmpty().split(' ').filter { word -> word.any { it.isLetterOrDigit() } }
    return listOfNotNull(words.firstOrNull(), words.drop(1).lastOrNull())
        .joinToString("") { word -> word.first { it.isLetterOrDigit() }.uppercase() }
        .takeIf { it.isNotEmpty() }
}

/** A portrait 2:3, cropped from the bottom so that faces stay. The same in all the new pages */
@Composable
private fun PersonImage(person: Person) {
    var failed by remember(person.imageUrl) { mutableStateOf(false) }
    val height = with(LocalDensity.current) { Cards.height2x3.roundToPx() }
    val imageUrl = remember(person.imageUrl, height) { sizedImageUrl(person.imageUrl, height) }
    if (imageUrl != null && !failed) {
        AsyncImage(
            model = imageUrl,
            contentDescription = person.name,
            contentScale = ContentScale.Crop,
            alignment = Alignment.TopCenter,
            onError = { failed = true },
            modifier = Modifier.fillMaxSize(),
        )
    } else {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceVariant),
        ) {
            val initials = remember(person.name) { initials(person.name) }
            Text(
                text = initials ?: stringResource(R.string.fa_user),
                fontFamily = if (initials == null) FontAwesome else null,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 40.sp,
            )
        }
    }
}

@Composable
fun chaptersRow(
    chapters: List<Chapter>,
    memory: FocusMemory,
    onClick: (Chapter) -> Unit,
): LiftRow {
    val title = stringResource(R.string.chapters)
    return LiftRow("chapters", rowHeight(ChapterHeight, false)) {
        val density = LocalDensity.current
        val imageUrlService = LocalImageUrlService.current
        val resources = LocalResources.current
        MediaRow(title = title, items = chapters, key = { it.index }) { index, chapter, modifier ->
            val imageUrl =
                remember(chapter, density) {
                    imageUrlService.getItemImageUrl(
                        itemId = chapter.itemId,
                        imageType = ImageType.CHAPTER,
                        tag = chapter.tag,
                        imageIndex = chapter.index,
                        fillHeight = with(density) { ChapterHeight.roundToPx() },
                    )
                }
            // As wide as the image, once it is known
            var width by remember(chapter) { mutableStateOf(ChapterHeight * AspectRatios.WIDE) }
            MediaCard(
                width = width,
                height = ChapterHeight,
                onClick = { onClick(chapter) },
                onLongClick = {},
                showLabels = false,
                modifier = modifier.then(memory.element("chapters:$index")).testTag("card_chapters_$index"),
            ) {
                AsyncImage(
                    model = imageUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    onSuccess = {
                        val size = it.painter.intrinsicSize
                        if (size.height > 0) width = ChapterHeight * (size.width / size.height)
                    },
                    modifier = Modifier.fillMaxSize(),
                )
                Column(
                    Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .background(AppColors.TransparentBlack50)
                        .padding(4.dp),
                ) {
                    chapter.name?.let {
                        Text(
                            text = it,
                            color = PlayerTheme.Content,
                            fontSize = PlayerTheme.BodySize,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = remember(chapter.position) { resources.formatDuration(chapter.position.roundSeconds) },
                        color = PlayerTheme.Content,
                        fontSize = PlayerTheme.CaptionSize,
                    )
                }
            }
        }
    }
}

@Composable
fun extrasRow(
    extras: List<ExtrasItem>,
    memory: FocusMemory,
    onClick: (ExtrasItem) -> Unit,
): LiftRow {
    val title = stringResource(R.string.extras_title)
    return LiftRow("extras", rowHeight(Cards.heightEpisode, true), hidesControls = true) {
        val height = with(LocalDensity.current) { Cards.heightEpisode.roundToPx() }
        MediaRow(title = title, items = extras, key = { "${it.type}_${it.title}" }) { index, extra, modifier ->
            MediaCard(
                width = Cards.heightEpisode * (extra.aspectRatio ?: AspectRatios.WIDE).coerceAtLeast(AspectRatios.MIN),
                height = Cards.heightEpisode,
                onClick = { onClick(extra) },
                onLongClick = {},
                title = extra.title,
                subtitle = extra.subtitle,
                modifier = modifier.then(memory.element("extras:$index")).testTag("card_extras_$index"),
            ) {
                ItemCardImage(
                    type = ItemCardImageType.UNKNOWN,
                    imageUrl = remember(extra.imageUrl, height) { sizedImageUrl(extra.imageUrl, height) },
                    name = null,
                    showOverlay = true,
                    favorite = false,
                    watched = extra.isPlayed,
                    unwatchedCount = -1,
                    watchedPercent = extra.playedPercentage,
                    numberOfVersions = -1,
                    useFallbackText = false,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}

/** A row of items with their poster, such as the collections of the movie or similar titles */
@Composable
fun itemsRow(
    key: String,
    title: String,
    items: List<BaseItem>,
    imageHeight: Dp,
    memory: FocusMemory,
    onClick: (BaseItem) -> Unit,
    onLongClick: (BaseItem) -> Unit,
    showLogos: Boolean,
): LiftRow =
    LiftRow(key, rowHeight(imageHeight, true), hidesControls = true) {
        val density = LocalDensity.current
        val imageUrlService = LocalImageUrlService.current
        val logos =
            remember(items, showLogos, density) {
                items.map { if (showLogos) sizedLogoUrl(imageUrlService, it, logoSize(density)) else null }
            }
        // The same addresses as the cards ask for
        val posters =
            remember(items, imageHeight, density) {
                val height = with(density) { imageHeight.roundToPx() }
                items.map { imageUrlService.getItemImageUrl(it, ImageType.PRIMARY, fillHeight = height) }
            }
        MediaRow(title = title, items = items, key = { it.id }, logos = logos, posters = posters) { index, item, modifier ->
            ItemCard(
                item = item,
                imageHeight = imageHeight,
                onClick = { onClick(item) },
                onLongClick = { onLongClick(item) },
                modifier = modifier.then(memory.element("$key:$index")).testTag("card_${key}_$index"),
            )
        }
    }

/**
 * The poster of an item with its marks, title & subtitle. Without an item an empty card of the same
 * kind: what arrives later fills it, and the focus stays where it is
 */
@Composable
private fun ItemCard(
    item: BaseItem?,
    imageHeight: Dp,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = item?.title,
    subtitle: String? = item?.subtitle,
) {
    MediaCard(
        width = imageHeight * (item?.aspectRatio ?: AspectRatios.TALL).coerceAtLeast(AspectRatios.MIN),
        height = imageHeight,
        onClick = onClick,
        onLongClick = onLongClick,
        title = title,
        subtitle = subtitle,
        modifier = modifier,
    ) {
        if (item == null) {
            Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceVariant))
        } else {
            ItemCardImage(
                type = ItemCardImageType.from(item.type),
                imageUrl = rememberImageUrl(item, imageHeight),
                name = item.name,
                showOverlay = true,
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

/**
 * One row for a collection the open title is in, named after it: its other titles, then a card which
 * opens it, showing the collection's poster. The row has its height from the start, and its cards are
 * told apart by their place, so the focus stays when the titles arrive
 */
@Composable
fun collectionRow(
    collection: BaseItem,
    contents: CollectionRows,
    openTitle: UUID,
    tag: String,
    imageHeight: Dp,
    memory: FocusMemory,
    showLogos: Boolean,
    onClick: (BaseItem) -> Unit,
    onLongClick: (BaseItem) -> Unit,
): LiftRow {
    val key = collectionRowKey(collection)
    val openLabel = stringResource(R.string.personal_open_collection)
    return LiftRow(key, rowHeight(imageHeight, true), hidesControls = true) {
        LaunchedEffect(collection.id) { contents.request(collection, openTitle) }
        val items = contents[collection.id]
        val density = LocalDensity.current
        val imageUrlService = LocalImageUrlService.current
        // Null stands for the card which opens the collection, or for what is still loading
        val cards = remember(items) { items.orEmpty() + null }
        val logos =
            remember(cards, showLogos, density) {
                cards.map { item -> item?.takeIf { showLogos }?.let { sizedLogoUrl(imageUrlService, it, logoSize(density)) } }
            }
        val posters =
            remember(cards, imageHeight, density) {
                val height = with(density) { imageHeight.roundToPx() }
                cards.map { item -> item?.let { imageUrlService.getItemImageUrl(it, ImageType.PRIMARY, fillHeight = height) } }
            }
        MediaRow(
            title = collection.name.orEmpty(),
            items = cards.indices.toList(),
            key = { it },
            logos = logos,
            posters = posters,
        ) { _, index, modifier ->
            val item = cards[index]
            val opens = item == null && items != null
            // One card whatever it shows: it must not be replaced when the titles arrive
            val shown = item ?: collection.takeIf { opens }
            ItemCard(
                item = shown,
                imageHeight = imageHeight,
                onClick = { onClick(item ?: collection) },
                onLongClick = { onLongClick(item ?: collection) },
                modifier = modifier.then(memory.element("$key:$index")).testTag("card_${tag}_$index"),
                title = if (opens) openLabel else shown?.title,
                subtitle = if (opens) collection.name else shown?.subtitle,
            )
        }
    }
}

@Composable
fun discoverRow(
    items: List<DiscoverItem>,
    memory: FocusMemory,
    showLogos: Boolean,
    onClick: (DiscoverItem) -> Unit,
): LiftRow {
    val title = stringResource(R.string.discover)
    return LiftRow("discover", rowHeight(Cards.height2x3, true), hidesControls = true) {
        val logos = remember(items, showLogos) { items.map { it.logoUrl.takeIf { _ -> showLogos } } }
        val posters = remember(items) { items.map { it.posterUrl } }
        MediaRow(title = title, items = items, key = { "${it.type}_${it.id}" }, logos = logos, posters = posters) { index, item, modifier ->
            MediaCard(
                width = Cards.height2x3 * AspectRatios.TALL,
                height = Cards.height2x3,
                onClick = { onClick(item) },
                onLongClick = {},
                title = item.title,
                subtitle = item.releaseDate?.year?.toString(),
                modifier = modifier.then(memory.element("discover:$index")).testTag("card_discover_$index"),
            ) {
                ItemCardImage(
                    type = ItemCardImageType.from(item.type),
                    imageUrl = item.posterUrl,
                    name = item.title,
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
                when (item.availability) {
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
                    -> {}
                }
                DiscoverType(item.type, Modifier.align(Alignment.TopStart))
            }
        }
    }
}

/** The colored label of a Discover card, as in DiscoverItemCard */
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

@Composable
private fun rowHeight(
    cardHeight: Dp,
    labels: Boolean,
) = mediaRowHeight(cardHeight, labels, LocalDensity.current.fontScale)
