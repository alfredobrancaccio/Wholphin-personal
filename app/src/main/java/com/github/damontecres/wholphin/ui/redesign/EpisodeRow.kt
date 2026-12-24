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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import androidx.compose.ui.unit.IntOffset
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
import com.github.damontecres.wholphin.ui.formatSeasonNumber
import com.github.damontecres.wholphin.ui.playback.isPlayKeyUp
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import com.github.damontecres.wholphin.ui.util.LocalInterfaceCustomization
import org.jellyfin.sdk.model.api.ImageType
import java.util.UUID

/** The height of the episode cards, as in the episodes page */
internal val EpisodeHeight = 120.dp

/** Between the seasons and the outline of the episodes */
private val SeasonGap = 12.dp

val EpisodeHeaderHeight = TabHeight + SeasonGap

/** The seasons take the place of the row's title, with more room below them */
fun episodeRowHeight(): Dp = EpisodeHeaderHeight + EpisodeHeight + RedesignTokens.FocusOutline * 2

/** The episodes last shown, to let them go when another season's take their place */
private class ShownEpisodes {
    var season: UUID? = null
    var episodes: List<BaseItem?> = emptyList()
    var motion: TabMotion? = null
}

private class Ghost(
    val episode: BaseItem?,
    val offset: Int,
)

/**
 * The seasons as tabs and, below, the episodes of the chosen one. Entering the tabs goes to the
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
    onSeasonConfirm: () -> Unit,
    onSeasonRested: (Int) -> Unit,
    onSeasonMenu: (BaseItem) -> Unit,
    onEpisode: (BaseItem) -> Unit,
    onEpisodeMenu: (BaseItem) -> Unit,
    onEpisodeFocused: (Int) -> Unit,
) {
    val chosenSeason = remember { FocusRequester() }
    val tabs =
        List(state.seasons.size) { index ->
            val season = state.seasons[index]
            FocusTab(
                label = season?.name ?: season?.indexNumber?.let { formatSeasonNumber(it) }.orEmpty(),
                favorite = season?.favorite == true,
            )
        }
    val motion = rememberTabMotion(state.episodesSeason, state.season)
    val scroll = rememberRowScroll(episodeList)
    val shown = remember { ShownEpisodes() }
    // Read before the row is laid out again: the cards of the previous season, where they are
    val ghosts =
        remember(state.episodesSeason) {
            Snapshot.withoutReadObservation {
                if (shown.season == null || shown.season == state.episodesSeason || shown.motion?.arrived == false) {
                    emptyList()
                } else {
                    episodeList.layoutInfo.visibleItemsInfo.map { Ghost(shown.episodes.getOrNull(it.index), it.offset) }
                }
            }
        }
    SideEffect {
        shown.season = state.episodesSeason
        shown.episodes = state.episodes
        shown.motion = motion
    }
    val leaving by remember(motion) { derivedStateOf { motion.leaving } }
    val margin = LocalStartMargin.current
    val height = EpisodeHeight + RedesignTokens.FocusOutline * 2
    Column {
        // The names on the page's margin: it is the white base which sticks out on their left
        CompositionLocalProvider(LocalStartMargin provides (margin - TabPadding).coerceAtLeast(0.dp)) {
            FocusTabs(
                tabs = tabs,
                chosen = state.season,
                onChoose = onSeason,
                onConfirm = { onSeasonConfirm() },
                onLongClick = { state.seasons[it]?.let(onSeasonMenu) },
                onRest = onSeasonRested,
                restKey = state.episodesLoading,
                state = seasonList,
                chosenRequester = chosenSeason,
                tabModifier = { memory.element("season:$it").testTag("season_$it") },
                modifier = Modifier.height(TabHeight),
            )
        }
        Spacer(Modifier.height(SeasonGap))
        Box(Modifier.height(height).fillMaxWidth()) {
            when {
                state.episodesFailed -> {
                    Text(
                        text = stringResource(R.string.personal_episodes_failed),
                        color = PlayerTheme.ContentMuted,
                        fontSize = PlayerTheme.BodySize,
                        modifier =
                            Modifier
                                .align(Alignment.CenterStart)
                                .padding(horizontal = margin)
                                .testTag("episodes_failed"),
                    )
                }

                // Before the seasons are known there is nothing to take the focus
                state.seasons.isEmpty() -> {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.padding(start = margin, top = RedesignTokens.FocusOutline),
                    ) {
                        state.episodes.forEach { _ ->
                            Box(
                                Modifier
                                    .size(EpisodeHeight * AspectRatios.WIDE, EpisodeHeight)
                                    .background(
                                        MaterialTheme.colorScheme.surfaceVariant,
                                        RoundedCornerShape(RedesignTokens.ImageRadius),
                                    ),
                            )
                        }
                    }
                }

                else -> {
                    FocusRow(
                        scroll = scroll,
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        contentPadding = PaddingValues(horizontal = margin, vertical = RedesignTokens.FocusOutline),
                        modifier =
                            Modifier
                                .fillMaxSize()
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
                                    scroll
                                        .element(index)
                                        .then(motion.enter { index - episodeList.firstVisibleItemIndex })
                                        .then(if (index == entryEpisode) Modifier.focusRequester(target) else Modifier)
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
            if (leaving) {
                ghosts.forEach { ghost ->
                    Box(
                        Modifier
                            .offset { IntOffset(margin.roundToPx() + ghost.offset, RedesignTokens.FocusOutline.roundToPx()) }
                            .then(motion.exit())
                            .size(episodeWidth(ghost.episode), EpisodeHeight)
                            .clip(RoundedCornerShape(RedesignTokens.ImageRadius))
                            .testTag("leaving_episode"),
                    ) {
                        EpisodeImage(ghost.episode)
                    }
                }
            }
        }
    }
}

private fun episodeWidth(episode: BaseItem?): Dp =
    EpisodeHeight * (episode?.aspectRatio?.coerceAtLeast(AspectRatios.FOUR_THREE) ?: AspectRatios.WIDE)

/** An episode, the image and marks of the episodes page's BannerCard */
@Composable
private fun EpisodeCard(
    episode: BaseItem?,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onFocused: () -> Unit,
    modifier: Modifier = Modifier,
) {
    MediaCard(
        width = episodeWidth(episode),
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
