package com.github.damontecres.wholphin.ui.redesign

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.ui.AppColors
import com.github.damontecres.wholphin.ui.AspectRatios
import com.github.damontecres.wholphin.ui.LocalImageUrlService
import com.github.damontecres.wholphin.ui.cards.FavoriteIndicator
import com.github.damontecres.wholphin.ui.cards.ItemCardImageType
import com.github.damontecres.wholphin.ui.cards.PlayedPercentBar
import com.github.damontecres.wholphin.ui.cards.WatchedIcon
import com.github.damontecres.wholphin.ui.playback.isPlayKeyUp
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import com.github.damontecres.wholphin.ui.util.LocalInterfaceCustomization
import org.jellyfin.sdk.model.api.ImageType

/** The height of the episode cards, as in the episodes page */
internal val EpisodeHeight = 120.dp

private val ChipHeight = 26.dp

/** As tall as a row with its title: the seasons take the title's place */
@Composable
fun episodeRowHeight(): Dp = mediaRowHeight(EpisodeHeight, false, LocalDensity.current.fontScale)

/**
 * The seasons as chips and, below, the episodes of the chosen one. Entering the chips goes to the
 * chosen season, entering the episodes to [entryEpisode]
 */
@OptIn(ExperimentalFoundationApi::class, ExperimentalComposeUiApi::class)
@Composable
fun SeasonsAndEpisodes(
    state: SeriesPageState,
    memory: FocusMemory,
    seasonList: LazyListState,
    episodeList: LazyListState,
    entryEpisode: Int,
    target: FocusRequester,
    onSeason: (Int) -> Unit,
    onSeasonMenu: (BaseItem) -> Unit,
    onEpisode: (BaseItem) -> Unit,
    onEpisodeMenu: (BaseItem) -> Unit,
    onEpisodeFocused: (Int) -> Unit,
) {
    val chosenSeason = remember { FocusRequester() }
    Column {
        LazyRow(
            state = seasonList,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = LocalStartMargin.current),
            verticalAlignment = Alignment.CenterVertically,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(RedesignTokens.RowTitleHeight)
                    .focusProperties { onEnter = { chosenSeason.requestFocus() } }
                    .focusGroup(),
        ) {
            items(state.seasons.size) { index ->
                val season = state.seasons[index]
                SeasonChip(
                    season = season,
                    chosen = index == state.season,
                    onClick = { onSeason(index) },
                    onLongClick = { season?.let(onSeasonMenu) },
                    modifier =
                        (if (index == state.season) Modifier.focusRequester(chosenSeason) else Modifier)
                            .then(memory.element("season:$index"))
                            .testTag("season_$index"),
                )
            }
        }
        val height = EpisodeHeight + RedesignTokens.FocusOutline * 2
        if (state.episodesFailed) {
            Box(
                contentAlignment = Alignment.CenterStart,
                modifier = Modifier.height(height).padding(horizontal = LocalStartMargin.current),
            ) {
                Text(
                    text = stringResource(R.string.personal_episodes_failed),
                    color = PlayerTheme.ContentMuted,
                    fontSize = PlayerTheme.BodySize,
                    modifier = Modifier.testTag("episodes_failed"),
                )
            }
        } else {
            LazyRow(
                state = episodeList,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding =
                    PaddingValues(horizontal = LocalStartMargin.current, vertical = RedesignTokens.FocusOutline),
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(height)
                        .focusProperties { onEnter = { target.requestFocus() } }
                        .focusGroup(),
            ) {
                items(state.episodes.size, key = { "${state.episodesSeason}:$it" }) { index ->
                    val episode = state.episodes[index]
                    EpisodeCard(
                        episode = episode,
                        onClick = { episode?.let(onEpisode) },
                        onLongClick = { episode?.let(onEpisodeMenu) },
                        modifier =
                            (if (index == entryEpisode) Modifier.focusRequester(target) else Modifier)
                                .then(memory.element("episode:$index"))
                                .then(
                                    Modifier.onKeyEvent {
                                        if (episode != null && isPlayKeyUp(it)) {
                                            onEpisode(episode)
                                            true
                                        } else {
                                            false
                                        }
                                    },
                                ).testTag("episode_$index"),
                        onFocused = { onEpisodeFocused(index) },
                    )
                }
            }
        }
    }
}

/** A season: its name and how many episodes are left to watch. The chosen one is filled */
@Composable
private fun SeasonChip(
    season: BaseItem?,
    chosen: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val active = activeKeyColors(MaterialTheme.colorScheme.border)
    Surface(
        onClick = onClick,
        onLongClick = onLongClick,
        shape = ClickableSurfaceDefaults.shape(PlayerTheme.RowShape),
        colors =
            ClickableSurfaceDefaults.colors(
                containerColor = if (chosen) active.first else PlayerTheme.ControlSurface,
                contentColor = if (chosen) active.second else PlayerTheme.Content,
                focusedContainerColor = PlayerTheme.FocusContainer,
                focusedContentColor = PlayerTheme.FocusContent,
                pressedContainerColor = PlayerTheme.FocusContainer,
                pressedContentColor = PlayerTheme.FocusContent,
            ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
        modifier = modifier.height(ChipHeight).semantics { selected = chosen },
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.height(ChipHeight).padding(horizontal = 12.dp),
        ) {
            Text(
                text =
                    season?.name ?: season
                        ?.indexNumber
                        ?.let {
                            com.github.damontecres.wholphin.ui
                                .formatSeasonNumber(it)
                        }.orEmpty(),
                fontSize = PlayerTheme.CaptionSize,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
            val unwatched = season?.data?.userData?.unplayedItemCount ?: 0
            if (unwatched > 0) {
                Text(text = unwatched.toString(), fontSize = PlayerTheme.CaptionSize, maxLines = 1)
            }
        }
    }
}

/** An episode, the image and marks of the episodes page's BannerCard */
@Composable
private fun EpisodeCard(
    episode: BaseItem?,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onFocused: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val aspect = episode?.aspectRatio?.coerceAtLeast(AspectRatios.FOUR_THREE) ?: AspectRatios.WIDE
    MediaCard(
        width = EpisodeHeight * aspect,
        height = EpisodeHeight,
        onClick = onClick,
        onLongClick = onLongClick,
        showLabels = false,
        modifier = modifier.onFocusChanged { if (it.isFocused) onFocused() },
    ) {
        EpisodeImage(episode)
    }
}

@Composable
private fun BoxScope.EpisodeImage(episode: BaseItem?) {
    val prefs = LocalInterfaceCustomization.current
    val imageUrlService = LocalImageUrlService.current
    val fillHeight = with(LocalDensity.current) { EpisodeHeight.roundToPx() }
    val imageUrl =
        remember(episode, fillHeight) {
            episode?.let {
                it.imageUrlOverride
                    ?: imageUrlService.getItemImageUrl(it, ImageType.PRIMARY, fillHeight = fillHeight, useSeriesForPrimary = false)
            }
        }
    var failed by remember(imageUrl) { mutableStateOf(false) }
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceVariant))
    if (imageUrl != null && !failed) {
        AsyncImage(
            model = imageUrl,
            contentDescription = episode?.name,
            contentScale = ContentScale.FillBounds,
            onError = { failed = true },
            modifier = Modifier.fillMaxSize(),
        )
    } else {
        Text(
            text = episode?.name.orEmpty(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.align(Alignment.Center).padding(16.dp),
        )
    }
    if (episode == null) return
    val percent = episode.data.userData?.playedPercentage ?: 0.0
    val type = ItemCardImageType.from(episode.type)
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.align(Alignment.TopEnd).padding(4.dp),
    ) {
        if (episode.played && (percent <= 0 || percent >= 100) && prefs.watchedIndicator.contains(type)) {
            WatchedIcon(Modifier.size(24.dp))
        }
        episode.ui.episodeCornerText.takeIf { prefs.episodeNum }?.let { number ->
            Text(
                text = number,
                style = MaterialTheme.typography.bodySmall,
                color = Color.White,
                modifier =
                    Modifier
                        .background(AppColors.TransparentBlack50, RoundedCornerShape(25))
                        .padding(4.dp),
            )
        }
    }
    if (episode.favorite && prefs.favoriteIndicator) {
        Box(Modifier.align(Alignment.TopStart).padding(4.dp)) { FavoriteIndicator() }
    }
    if (percent > 0 && percent < 100 && prefs.watchProgress.contains(type)) {
        PlayedPercentBar(percent = percent, modifier = Modifier.align(Alignment.BottomStart))
    }
}
