package com.github.damontecres.wholphin.ui.redesign.home

/*
 * One row of [StoryRows]: its cards, or what stands in their place while it loads or if it failed
 */

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.ui.AspectRatios
import com.github.damontecres.wholphin.ui.LocalImageUrlService
import com.github.damontecres.wholphin.ui.cards.ItemCardImage
import com.github.damontecres.wholphin.ui.cards.ItemCardImageType
import com.github.damontecres.wholphin.ui.data.RowColumn
import com.github.damontecres.wholphin.ui.joinNotBlank
import com.github.damontecres.wholphin.ui.playback.isPlayKeyUp
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import com.github.damontecres.wholphin.ui.playback.playable
import com.github.damontecres.wholphin.ui.playback.scale
import com.github.damontecres.wholphin.ui.redesign.AppText
import com.github.damontecres.wholphin.ui.redesign.CardMarks
import com.github.damontecres.wholphin.ui.redesign.CoverImage
import com.github.damontecres.wholphin.ui.redesign.FocusRow
import com.github.damontecres.wholphin.ui.redesign.LocalPageScroll
import com.github.damontecres.wholphin.ui.redesign.LocalStartMargin
import com.github.damontecres.wholphin.ui.redesign.Logos
import com.github.damontecres.wholphin.ui.redesign.MediaCard
import com.github.damontecres.wholphin.ui.redesign.RedesignTokens
import com.github.damontecres.wholphin.ui.redesign.logoSize
import com.github.damontecres.wholphin.ui.redesign.readyAgain
import com.github.damontecres.wholphin.ui.redesign.rememberRowScroll
import com.github.damontecres.wholphin.ui.redesign.sizedLogoUrl
import com.github.damontecres.wholphin.ui.redesign.uniqueKeys
import com.github.damontecres.wholphin.ui.util.LocalInterfaceCustomization
import com.github.damontecres.wholphin.ui.util.LocalSpoilers
import com.github.damontecres.wholphin.ui.util.spoilerFree
import com.github.damontecres.wholphin.util.HomeRowLoadingState
import org.jellyfin.sdk.model.api.BaseItemKind

/** Placeholders while a row loads */
private const val PLACEHOLDERS = 6

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun StoryRow(
    row: Int,
    state: HomeRowLoadingState,
    listState: LazyListState,
    entry: FocusRequester,
    entryColumn: () -> Int,
    showViewMore: Boolean,
    showLogo: Boolean,
    onFocus: (column: Int, id: Any?) -> Unit,
    onClickItem: (RowColumn, BaseItem) -> Unit,
    onLongClickItem: (RowColumn, BaseItem) -> Unit,
    onClickPlay: (RowColumn, BaseItem) -> Unit,
    onClickViewMore: (RowColumn, HomeRowLoadingState.Success) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val margin = LocalStartMargin.current
    Column(modifier.readyAgain().testTag("row_$row")) {
        Text(
            text = state.title.getString(),
            color = PlayerTheme.Content,
            fontSize = AppText.Heading,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.height(RedesignTokens.RowTitleHeight).padding(horizontal = margin),
        )
        if (state !is HomeRowLoadingState.Success || state.items.isEmpty()) {
            Placeholders(
                row = row,
                state = state,
                onRetry = onRetry,
                modifier =
                    Modifier
                        .focusRequester(entry)
                        .onFocusChanged { if (it.isFocused) onFocus(0, null) },
            )
            return@Column
        }
        val options = state.viewOptions
        val height = options.heightDp.dp
        val items = state.items
        val viewMore = showViewMore && state.showViewMore
        val scroll = rememberRowScroll(listState)
        val density = LocalDensity.current
        val imageUrlService = LocalImageUrlService.current
        if (showLogo) {
            val logos = remember(items, density) { items.map { it?.let { sizedLogoUrl(imageUrlService, it, logoSize(density)) } } }
            if (logos.any { it != null }) {
                val context = LocalContext.current
                val page = LocalPageScroll.current
                LaunchedEffect(logos) {
                    page?.rest()
                    Logos.prefetch(context, listState, logos, logoSize(density))
                }
            }
        }
        val keys = remember(items) { uniqueKeys(items.mapIndexed { index, item -> item?.id ?: "at$index" }) }
        FocusRow(
            scroll = scroll,
            horizontalArrangement = Arrangement.spacedBy(options.spacing.dp),
            contentPadding = PaddingValues(horizontal = margin, vertical = RedesignTokens.FocusOutline),
        ) {
            items(items.size + if (viewMore) 1 else 0, key = { keys.getOrNull(it) ?: "view_more" }) { index ->
                // Seen only by the card which gains or loses the place
                val isEntry by remember(index) { derivedStateOf { index == entryColumn() } }
                val cardModifier =
                    scroll
                        .element(index)
                        .then(if (isEntry) Modifier.focusRequester(entry) else Modifier)
                        .testTag("card_${row}_$index")
                if (index == items.size) {
                    ViewMoreTile(
                        state = state,
                        onClick = { onClickViewMore(RowColumn(row, index), state) },
                        modifier = cardModifier.onFocusChanged { if (it.isFocused) onFocus(index, null) },
                    )
                } else {
                    val item = items[index]
                    StoryCard(
                        original = item,
                        state = state,
                        height = height,
                        onClick = { item?.let { onClickItem(RowColumn(row, index), it) } },
                        onLongClick = { item?.let { onLongClickItem(RowColumn(row, index), it) } },
                        modifier =
                            cardModifier
                                .onFocusChanged { if (it.isFocused) onFocus(index, item?.id) }
                                .onKeyEvent {
                                    if (isPlayKeyUp(it) && item?.type?.playable == true) {
                                        onClickPlay(RowColumn(row, index), item)
                                        true
                                    } else {
                                        false
                                    }
                                },
                    )
                }
            }
        }
    }
}

/**
 * True where rows without titles, whose focused card is told above them, still say each card to a
 * screen reader & write "View more" inside its card, as on the recommended music
 */
internal val LocalCoverOnly = staticCompositionLocalOf { false }

/** A card with the image, the shape & the marks the row's settings ask for */
@Composable
private fun StoryCard(
    original: BaseItem?,
    state: HomeRowLoadingState.Success,
    height: Dp,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Wholphin-Personal
    val spoilers = LocalSpoilers.current
    val item = original?.let { spoilerFree(it) }
    val options = state.viewOptions
    val episode = item?.type == BaseItemKind.EPISODE
    val named = item?.type == BaseItemKind.GENRE || item?.type == BaseItemKind.STUDIO
    val ratio =
        when {
            named -> AspectRatios.WIDE
            episode -> options.episodeAspectRatio.ratio
            else -> options.aspectRatio.ratio
        }.coerceAtLeast(AspectRatios.MIN)
    MediaCard(
        width = height * ratio,
        height = height,
        onClick = onClick,
        onLongClick = onLongClick,
        title = item?.title,
        subtitle = item?.subtitle,
        showLabels = options.showTitles && !named,
        description =
            if (LocalCoverOnly.current && item != null) {
                listOfNotNull(item.title, item.subtitle).joinToString(", ")
            } else {
                null
            },
        modifier = modifier,
    ) {
        if (item == null) {
            Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceVariant, PlayerTheme.ImageShape))
            return@MediaCard
        }
        val imageUrlService = LocalImageUrlService.current
        val fillHeight = with(LocalDensity.current) { height.roundToPx() }
        val type = if (episode) options.episodeImageType.imageType else options.imageType.imageType
        val url =
            remember(item, type, fillHeight, options.useSeries) {
                item.imageUrlOverride
                    ?: imageUrlService.getItemImageUrl(
                        item,
                        type,
                        fillWidth = null,
                        fillHeight = fillHeight,
                        useSeriesForPrimary = options.useSeries,
                        blur = spoilers.hides(item),
                    )
            }
        if (named) {
            NamedImage(url, item.name.orEmpty())
            return@MediaCard
        }
        val data = item.data.userData
        ItemCardImage(
            type = ItemCardImageType.from(item.type),
            imageUrl = url,
            name = item.data.seriesName ?: item.name.orEmpty(),
            showOverlay = false,
            favorite = item.favorite,
            watched = item.played,
            unwatchedCount = data?.unplayedItemCount ?: 0,
            watchedPercent = data?.playedPercentage ?: 0.0,
            numberOfVersions = item.data.mediaSourceCount ?: 0,
            contentScale = if (episode) options.episodeContentScale.scale else options.contentScale.scale,
            useFallbackText = !options.showTitles,
            modifier = Modifier.fillMaxSize(),
        )
        CardMarks(
            type = ItemCardImageType.from(item.type),
            favorite = item.favorite,
            watched = item.played,
            unwatchedCount = data?.unplayedItemCount ?: 0,
            watchedPercent = data?.playedPercentage,
            versions = item.data.mediaSourceCount ?: 0,
            text = if (episode) episodeNumber(item) else null,
        )
    }
}

/** The number of an episode, as the settings say */
@Composable
private fun episodeNumber(item: BaseItem): String {
    val settings = LocalInterfaceCustomization.current
    return listOfNotNull(
        item.ui.seasonText.takeIf { settings.seasonNum },
        item.ui.episodeUnplayedCornerText.takeIf { settings.episodeNum },
    ).joinNotBlank(" ").orEmpty()
}

/** A genre or studio: its picture, if any, with the name over it */
@Composable
private fun NamedImage(
    url: String?,
    name: String,
) {
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceVariant, PlayerTheme.ImageShape)) {
        if (url != null) {
            CoverImage(model = url, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxSize().background(Color(0x66000000), PlayerTheme.ImageShape).padding(8.dp),
        ) {
            Text(
                text = name,
                color = PlayerTheme.Content,
                fontSize = AppText.Body,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ViewMoreTile(
    state: HomeRowLoadingState.Success,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val options = state.viewOptions
    val height = options.heightDp.dp
    val last = state.items.lastOrNull()?.type
    val ratio =
        when {
            last == BaseItemKind.EPISODE -> options.episodeAspectRatio.ratio
            last == BaseItemKind.GENRE || last == BaseItemKind.STUDIO -> AspectRatios.WIDE
            else -> options.aspectRatio.ratio
        }.coerceAtLeast(AspectRatios.MIN)
    // Of a collection's row: which one is said too
    val collection = state.collection?.name
    ViewMoreCard(
        width = height * ratio,
        height = height,
        onClick = onClick,
        subtitle = collection,
        description = collection?.let { "${stringResource(R.string.view_more)}, $it" },
        showLabels = options.showTitles,
        modifier = modifier,
    )
}

/** The "View more" card at the end of a row, also of a collection's row on a title's page */
@Composable
internal fun ViewMoreCard(
    width: Dp,
    height: Dp,
    onClick: () -> Unit,
    showLabels: Boolean,
    modifier: Modifier = Modifier,
    onLongClick: () -> Unit = {},
    subtitle: String? = null,
    description: String? = null,
) {
    MediaCard(
        width = width,
        height = height,
        onClick = onClick,
        onLongClick = onLongClick,
        title = stringResource(R.string.view_more),
        subtitle = subtitle,
        description = description,
        showLabels = showLabels,
        modifier = modifier,
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceVariant, PlayerTheme.ImageShape),
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                val inside = LocalCoverOnly.current
                androidx.tv.material3.Icon(
                    painter = painterResource(R.drawable.personal_ic_chevron),
                    contentDescription = stringResource(R.string.view_more).takeIf { !inside && description == null },
                    modifier = Modifier.size(48.dp),
                )
                if (inside) {
                    Text(
                        text = stringResource(R.string.view_more),
                        color = PlayerTheme.Content,
                        fontSize = AppText.Body,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

/** While loading, or after an error: cards of the right size, the first one takes the focus */
@Composable
private fun Placeholders(
    row: Int,
    state: HomeRowLoadingState,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val height = (state as? HomeRowLoadingState.Success)?.viewOptions?.heightDp?.dp ?: com.github.damontecres.wholphin.ui.Cards.height2x3
    val width = height * AspectRatios.TALL
    val error = state as? HomeRowLoadingState.Error
    val message =
        when {
            error != null -> stringResource(R.string.personal_row_failed)
            state is HomeRowLoadingState.Success -> stringResource(R.string.no_results)
            else -> stringResource(R.string.loading)
        }
    Row(
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.padding(horizontal = LocalStartMargin.current, vertical = RedesignTokens.FocusOutline),
    ) {
        MediaCard(
            // The message of an error needs room to be read
            width = if (error != null) width * 4 else width,
            height = height,
            onClick = { if (error != null) onRetry() },
            onLongClick = {},
            showLabels = false,
            modifier = modifier.testTag("card_${row}_0"),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier =
                    Modifier
                        .fillMaxSize()
                        .background(
                            MaterialTheme.colorScheme.surfaceVariant,
                            PlayerTheme.ImageShape,
                        ).padding(12.dp),
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = message,
                        color = PlayerTheme.ContentMuted,
                        fontSize = AppText.Body,
                        lineHeight = AppText.BodyLine,
                        textAlign = TextAlign.Center,
                        maxLines = 5,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (error != null) {
                        Text(
                            text = stringResource(R.string.personal_retry),
                            color = PlayerTheme.Content,
                            fontSize = AppText.Body,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
        if (state is HomeRowLoadingState.Pending || state is HomeRowLoadingState.Loading) {
            repeat(PLACEHOLDERS - 1) {
                Box(
                    Modifier
                        .size(width, height)
                        .background(
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = .5f),
                            PlayerTheme.ImageShape,
                        ),
                )
            }
        }
    }
}
