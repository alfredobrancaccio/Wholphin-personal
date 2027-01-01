package com.github.damontecres.wholphin.ui.redesign

/*
 * The rows of the movie page. Images, proportions, sizes, spacing, titles, order & content are the
 * ones of MovieDetails.kt and of the cards it uses (ChapterRow, ExtrasRow, ItemRow +
 * SeasonCard, DiscoverRow): only the frame & the focus are new. Keep them aligned with upstream
 */

import android.content.res.Resources
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.data.ExtrasItem
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.data.model.Chapter
import com.github.damontecres.wholphin.data.model.DiscoverItem
import com.github.damontecres.wholphin.data.model.Person
import com.github.damontecres.wholphin.ui.AspectRatios
import com.github.damontecres.wholphin.ui.Cards
import com.github.damontecres.wholphin.ui.FontAwesome
import com.github.damontecres.wholphin.ui.LocalImageUrlService
import com.github.damontecres.wholphin.ui.cards.ItemCardImage
import com.github.damontecres.wholphin.ui.cards.ItemCardImageFallback
import com.github.damontecres.wholphin.ui.cards.ItemCardImageOverlay
import com.github.damontecres.wholphin.ui.cards.ItemCardImageType
import com.github.damontecres.wholphin.ui.cards.rememberImageUrl
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import com.github.damontecres.wholphin.ui.redesign.discover.discoverTitlesRow
import com.github.damontecres.wholphin.ui.redesign.home.ViewMoreCard
import com.github.damontecres.wholphin.ui.roundSeconds
import com.github.damontecres.wholphin.ui.util.spoilerFree
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.ImageType
import java.util.UUID
import kotlin.time.Duration

private val ChapterHeight = 120.dp

/** How dark the poster under the words of an action is */
private const val ACTION_VEIL = .68f

/** The first letters of the first and last word of a name */
internal fun initials(name: String?): String? {
    val words = name.orEmpty().split(' ').filter { word -> word.any { it.isLetterOrDigit() } }
    return listOfNotNull(words.firstOrNull(), words.drop(1).lastOrNull())
        .joinToString("") { word -> word.first { it.isLetterOrDigit() }.uppercase() }
        .takeIf { it.isNotEmpty() }
}

/** A portrait 2:3, cropped from the bottom so that faces stay. The same in all the new pages */
@Composable
internal fun PersonImage(
    person: Person,
    imageHeight: Dp,
) {
    var failed by remember(person.imageUrl) { mutableStateOf(false) }
    val height = with(LocalDensity.current) { imageHeight.roundToPx() }
    val imageUrl = remember(person.imageUrl, height) { sizedImageUrl(person.imageUrl, height) }
    if (imageUrl != null && !failed) {
        CoverImage(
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
            modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceVariant, PlayerTheme.ImageShape),
        ) {
            val initials = remember(person.name) { initials(person.name) }
            Text(
                text = initials ?: stringResource(R.string.fa_user),
                fontFamily = if (initials == null) FontAwesome else null,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = with(LocalDensity.current) { (imageHeight * .24f).toSp() },
            )
        }
    }
}

/** Where a chapter starts: "Start", "0:12", "1:04:30" */
internal fun chapterTime(
    resources: Resources,
    position: Duration,
): String =
    position.roundSeconds.toComponents { hours, minutes, seconds, _ ->
        when {
            hours > 0 -> "%d:%02d:%02d".format(hours, minutes, seconds)
            minutes > 0 || seconds > 0 -> "%d:%02d".format(minutes, seconds)
            else -> resources.getString(R.string.personal_chapter_start)
        }
    }

@Composable
fun chaptersRow(
    chapters: List<Chapter>,
    memory: FocusMemory,
    onClick: (Chapter) -> Unit,
): LiftRow {
    val title = stringResource(R.string.chapters)
    return LiftRow("chapters", rowHeight(ChapterHeight, true), hidesControls = true) {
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
            val time = remember(chapter.position) { chapterTime(resources, chapter.position) }
            MediaCard(
                width = width,
                height = ChapterHeight,
                onClick = { onClick(chapter) },
                onLongClick = {},
                title = chapter.name ?: time,
                subtitle = time.takeIf { chapter.name != null },
                modifier = modifier.then(memory.element("chapters:$index")).testTag("card_chapters_$index"),
            ) {
                CoverImage(
                    model = imageUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    onSuccess = {
                        val image = it.result.image
                        if (image.height > 0) width = ChapterHeight * (image.width.toFloat() / image.height)
                    },
                    modifier = Modifier.fillMaxSize(),
                )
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

/**
 * A row of items with their poster, such as the similar titles of a movie or series page. Movies &
 * series go without a name under the poster: the top of the page tells the one with the focus
 */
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
): LiftRow {
    // Wholphin-Personal: other videos keep their name, their image does not tell it
    val labels = items.any { it.type != BaseItemKind.MOVIE && it.type != BaseItemKind.SERIES }
    return LiftRow(key, rowHeight(imageHeight, labels), hidesControls = true) {
        val density = LocalDensity.current
        val imageUrlService = LocalImageUrlService.current
        val logos =
            remember(items, showLogos, density) {
                items.map { if (showLogos) sizedLogoUrl(imageUrlService, it, logoSize(density)) else null }
            }
        MediaRow(title = title, items = items, key = { it.id }, logos = logos) { index, item, modifier ->
            ItemCard(
                item = item,
                imageHeight = imageHeight,
                onClick = { onClick(item) },
                onLongClick = { onLongClick(item) },
                modifier = modifier.then(memory.element("$key:$index")).testTag("card_${key}_$index"),
                showLabels = labels,
            )
        }
    }
}

/**
 * The poster of an item with its marks, title & subtitle. Without an item an empty card of the same
 * kind: what arrives later fills it, and the focus stays where it is
 *
 * @param showLabels title & subtitle under the poster. Without them the name is written inside the
 * frame of a poster which is missing, and both are still read by a screen reader
 * @param action what OK does, written over the darkened poster. Only without labels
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
    showLabels: Boolean = true,
    action: String? = null,
    /** In place of the one of the item's image */
    aspectRatio: Float? = null,
) {
    // Wholphin-Personal: "No spoilers", the line under an episode has its name
    val shown = item?.let { spoilerFree(it) }

    @Suppress("NAME_SHADOWING")
    val subtitle = if (subtitle == item?.subtitle) shown?.subtitle else subtitle

    @Suppress("NAME_SHADOWING")
    val item = shown
    MediaCard(
        width = imageHeight * (aspectRatio ?: item?.aspectRatio ?: AspectRatios.TALL).coerceAtLeast(AspectRatios.MIN),
        height = imageHeight,
        onClick = onClick,
        onLongClick = onLongClick,
        title = title,
        subtitle = subtitle,
        showLabels = showLabels,
        description = if (showLabels || item == null) null else listOfNotNull(title, subtitle).joinToString(", "),
        modifier = modifier,
    ) {
        if (item == null) {
            Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceVariant, PlayerTheme.ImageShape))
        } else {
            val type = ItemCardImageType.from(item.type)
            val imageUrl = rememberImageUrl(item, imageHeight)
            val unwatched = item.data.userData?.unplayedItemCount ?: 0
            val percent = item.data.userData?.playedPercentage ?: 0.0
            val versions = item.data.mediaSourceCount ?: 0
            // Wholphin-Personal: the name goes under the words of the action, if both are needed
            var missing by remember(imageUrl) { mutableStateOf(imageUrl.isNullOrBlank()) }
            ItemCardImage(
                type = type,
                imageUrl = imageUrl,
                // The card says it already
                name = item.name.takeIf { showLabels },
                showOverlay = action == null,
                favorite = item.favorite,
                watched = item.played,
                unwatchedCount = unwatched,
                watchedPercent = percent,
                numberOfVersions = versions,
                useFallbackText = false,
                modifier = Modifier.fillMaxSize(),
                fallback = {
                    when {
                        showLabels -> {
                            ItemCardImageFallback(name = null, useFallbackText = false, modifier = Modifier)
                        }

                        action == null -> {
                            NameInside(item.name)
                        }

                        else -> {
                            SideEffect { missing = true }
                            Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceVariant, PlayerTheme.ImageShape))
                        }
                    }
                },
            )
            if (action != null) {
                ActionOver(action, item.name.takeIf { missing })
                // The marks stay over the darkened poster
                ItemCardImageOverlay(
                    type = type,
                    favorite = item.favorite,
                    watched = item.played,
                    unwatchedCount = unwatched,
                    watchedPercent = percent,
                    numberOfVersions = versions,
                )
            }
        }
    }
}

/** What a card does, over its darkened image. [name] only if there is no image to tell it */
@Composable
private fun ActionOver(
    action: String,
    name: String?,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxSize().background(Veil.copy(alpha = ACTION_VEIL), PlayerTheme.ImageShape).padding(6.dp),
    ) {
        // The card reads both to a screen reader
        val unread = Modifier.semantics { hideFromAccessibility() }
        Text(
            text = action,
            color = PlayerTheme.Content,
            fontSize = AppText.Body,
            lineHeight = AppText.Body * 1.25f,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            modifier = unread,
        )
        if (name != null) {
            Text(
                text = name,
                color = PlayerTheme.Content.copy(alpha = .75f),
                fontSize = AppText.Note,
                lineHeight = AppText.NoteLine,
                textAlign = TextAlign.Center,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = unread,
            )
        }
    }
}

/**
 * One row for a collection the open title is in, named after it: its other titles and, when it has
 * more than those, the "View more" card of Home, which opens it. Shown once its contents are known,
 * see [arranged]
 */
@Composable
fun collectionRow(
    collection: BaseItem,
    contents: CollectionRows,
    tag: String,
    imageHeight: Dp,
    memory: FocusMemory,
    showLogos: Boolean,
    onClick: (BaseItem) -> Unit,
    onLongClick: (BaseItem) -> Unit,
): LiftRow {
    val key = collectionRowKey(collection)
    return LiftRow(key, rowHeight(imageHeight, false), hidesControls = true) {
        val shown = contents[collection.id] ?: return@LiftRow
        val density = LocalDensity.current
        val imageUrlService = LocalImageUrlService.current
        // Null stands for "View more"
        val cards = remember(shown) { if (shown.more) shown.items + null else shown.items }
        val logos =
            remember(cards, showLogos, density) {
                cards.map { item -> item?.takeIf { showLogos }?.let { sizedLogoUrl(imageUrlService, it, logoSize(density)) } }
            }
        MediaRow(
            title = collection.name.orEmpty(),
            items = cards.indices.toList(),
            key = { it },
            logos = logos,
        ) { _, index, modifier ->
            val item = cards[index]
            val placed = modifier.then(memory.element("$key:$index")).testTag("card_${tag}_$index")
            if (item == null) {
                ViewMoreCard(
                    width = imageHeight * AspectRatios.TALL,
                    height = imageHeight,
                    onClick = { onClick(collection) },
                    onLongClick = { onLongClick(collection) },
                    description = listOfNotNull(stringResource(R.string.view_more), collection.name).joinToString(", "),
                    showLabels = false,
                    modifier = placed,
                )
            } else {
                ItemCard(
                    item = item,
                    imageHeight = imageHeight,
                    onClick = { onClick(item) },
                    onLongClick = { onLongClick(item) },
                    modifier = placed,
                    title = item.title,
                    subtitle = item.subtitle,
                    showLabels = false,
                    // One shape for all, whatever the kind
                    aspectRatio = AspectRatios.TALL,
                )
            }
        }
    }
}

@Composable
fun discoverRow(
    items: List<DiscoverItem>,
    memory: FocusMemory,
    showLogos: Boolean,
    onClick: (DiscoverItem) -> Unit,
): LiftRow = discoverTitlesRow("discover", stringResource(R.string.discover), items, memory, showLogos, onClick)

@Composable
private fun rowHeight(
    cardHeight: Dp,
    labels: Boolean,
) = mediaRowHeight(cardHeight, labels, LocalDensity.current.fontScale)
