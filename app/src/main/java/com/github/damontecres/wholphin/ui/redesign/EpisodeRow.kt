package com.github.damontecres.wholphin.ui.redesign

import android.content.res.Resources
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.ui.AspectRatios
import com.github.damontecres.wholphin.ui.LocalImageUrlService
import com.github.damontecres.wholphin.ui.cards.ItemCardImageType
import com.github.damontecres.wholphin.ui.formatSeasonNumber
import com.github.damontecres.wholphin.ui.playback.isPlayKeyUp
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import com.github.damontecres.wholphin.ui.redesign.AppText
import com.github.damontecres.wholphin.ui.timeRemaining
import com.github.damontecres.wholphin.ui.util.LocalInterfaceCustomization
import com.github.damontecres.wholphin.ui.util.LocalSpoilers
import com.github.damontecres.wholphin.ui.util.spoilerFree
import kotlinx.coroutines.delay
import org.jellyfin.sdk.model.api.ImageType
import org.jellyfin.sdk.model.extensions.ticks
import java.util.UUID
import kotlin.time.Duration

/** The height of the episode cards, as in the episodes page */
internal val EpisodeHeight = 120.dp

/** A season reached with the arrows shows its empty places only after this long without its episodes */
internal const val EMPTY_PLACES_AFTER_MS = 300L

/** Between the seasons and the outline of the episodes */
private val SeasonGap = 14.dp
private val SeasonSize = 18.sp
val EpisodeHeaderHeight = TabHeight + SeasonGap

/** The seasons take the place of the row's title, with more room below them */
fun episodeRowHeight(): Dp = EpisodeHeaderHeight + EpisodeHeight + CardLabelsHeight + RedesignTokens.FocusOutline * 2

/** The episodes last shown, to let them go when another season's take their place */
private class ShownEpisodes {
    var season: UUID? = null
    var episodes: List<BaseItem?> = emptyList()
    var motion: TabMotion? = null
}

/**
 * How the cards come in. From the arrows to a season whose episodes are not there, the episodes come in
 * when they arrive, & the empty places only if that takes long. Otherwise it is [motion] itself
 */
@Composable
private fun rememberEntering(
    motion: TabMotion,
    state: SeriesPageState,
    crossing: SeasonCrossing,
): TabMotion {
    val late =
        remember(motion) {
            Snapshot.withoutReadObservation { state.episodesLoading && crossing.pending?.season == state.season }
        }
    var waited by remember(motion) { mutableStateOf(false) }
    if (late) {
        LaunchedEffect(motion) {
            delay(EMPTY_PLACES_AFTER_MS)
            waited = true
        }
    }
    val entering =
        remember(motion, state.episodesLoading, waited) {
            val gone = Snapshot.withoutReadObservation { motion.clock.value > Motion.OLD_EXIT_MS }
            when {
                !late -> motion

                // Never run: not seen
                state.episodesLoading && !waited -> motion.again(0)

                // Once the old ones have left, from their start
                gone -> motion.again(Motion.NEW_ENTER_DELAY_MS)

                else -> motion
            }
        }
    LaunchedEffect(entering) {
        if (entering !== motion && !(state.episodesLoading && !waited)) entering.run()
    }
    return entering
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
    crossing: SeasonCrossing,
    onSeason: (Int) -> Unit,
    onSeasonConfirm: () -> Unit,
    onSeasonRested: (Int) -> Unit,
    onSeasonMenu: (BaseItem) -> Unit,
    onEpisode: (BaseItem) -> Unit,
    onEpisodeMenu: (BaseItem) -> Unit,
    onEpisodeFocused: (Int) -> Unit,
) {
    val tabs =
        List(state.seasons.size) { index ->
            val season = state.seasons[index]
            FocusTab(
                label = season?.name ?: season?.indexNumber?.let { formatSeasonNumber(it) }.orEmpty(),
                favorite = season?.favorite == true,
            )
        }
    val motion = rememberTabMotion(state.episodesSeason, state.season)
    // These two lists go back to the opening season & episode, not to their start: see SeriesContent
    CompositionLocalProvider(LocalRowLists provides null) {
        SeasonsAndEpisodesRows(
            state,
            memory,
            seasonList,
            episodeList,
            entryEpisode,
            target,
            crossing,
            tabs,
            motion,
            onSeason,
            onSeasonConfirm,
            onSeasonRested,
            onSeasonMenu,
            onEpisode,
            onEpisodeMenu,
            onEpisodeFocused,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalComposeUiApi::class)
@Composable
private fun SeasonsAndEpisodesRows(
    state: SeriesPageState,
    memory: FocusMemory,
    seasonList: LazyListState,
    episodeList: LazyListState,
    entryEpisode: Int,
    target: FocusRequester,
    crossing: SeasonCrossing,
    tabs: List<FocusTab>,
    motion: TabMotion,
    onSeason: (Int) -> Unit,
    onSeasonConfirm: () -> Unit,
    onSeasonRested: (Int) -> Unit,
    onSeasonMenu: (BaseItem) -> Unit,
    onEpisode: (BaseItem) -> Unit,
    onEpisodeMenu: (BaseItem) -> Unit,
    onEpisodeFocused: (Int) -> Unit,
) {
    val scroll = rememberRowScroll(episodeList)
    val entering = rememberEntering(motion, state, crossing)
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
        shown.motion = entering
    }
    val leaving by remember(motion) { derivedStateOf { motion.leaving } }
    val margin = LocalStartMargin.current
    val height = EpisodeHeight + CardLabelsHeight + RedesignTokens.FocusOutline * 2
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
                chosenRequester = crossing.name,
                tabModifier = { memory.element("season:$it").testTag("season_$it") },
                textSize = SeasonSize,
                modifier = Modifier.height(TabHeight),
            )
        }
        Spacer(Modifier.height(SeasonGap))
        Box(Modifier.height(height).fillMaxWidth().then(crossing.keys(state, memory, onSeason))) {
            crossing.Holder()
            when {
                state.episodesFailed -> {
                    Text(
                        text = stringResource(R.string.personal_episodes_failed),
                        color = PlayerTheme.ContentMuted,
                        fontSize = AppText.Body,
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
                                        PlayerTheme.ImageShape,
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
                                        .then(
                                            entering.enter(focused = { memory.focused == "episode:$index" }) {
                                                index - episodeList.firstVisibleItemIndex
                                            },
                                        ).then(if (index == entryEpisode) Modifier.focusRequester(target) else Modifier)
                                        .then(memory.element("episode:$index"))
                                        // Wholphin-Personal: ☰ stays the episode's menu, not the main one
                                        .keepsMenuKeyForItsMenu()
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
                            .testTag("leaving_episode"),
                    ) {
                        EpisodeImage(ghost.episode)
                    }
                }
            }
        }
    }
}

/** "4. The register" */
private fun episodeTitle(episode: BaseItem): String =
    listOfNotNull(episode.data.indexNumber?.let { "$it." }, episode.name).joinToString(" ")

/** What there is to know before choosing it: watched, how much is left or how long it is */
internal fun episodeNote(
    resources: Resources,
    episode: BaseItem,
    watched: String,
): String {
    val remaining = episode.data.timeRemaining?.takeIf { episode.playbackPosition > Duration.ZERO }
    return when {
        remaining != null -> {
            resources.getString(R.string.personal_time_left, resources.inWords(remaining))
        }

        episode.played -> {
            watched
        }

        else -> {
            episode.data.runTimeTicks
                ?.let { resources.inWords(it.ticks) }
                .orEmpty()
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
    // Wholphin-Personal
    val spoilers = LocalSpoilers.current
    val shown = episode?.let { spoilerFree(it) }
    MediaCard(
        width = episodeWidth(episode),
        height = EpisodeHeight,
        onClick = onClick,
        onLongClick = onLongClick,
        title = shown?.let { if (spoilers.hidesTitle(it)) it.name.orEmpty() else episodeTitle(it) },
        subtitle = shown?.let { episodeNote(LocalResources.current, it, stringResource(R.string.player_watched)) },
        modifier = modifier.onFocusChanged { if (it.isFocused) onFocused() },
    ) {
        EpisodeImage(episode)
    }
}

@Composable
private fun BoxScope.EpisodeImage(original: BaseItem?) {
    // Wholphin-Personal
    val spoilers = LocalSpoilers.current
    val episode = original?.let { spoilerFree(it) }
    val prefs = LocalInterfaceCustomization.current
    val imageUrlService = LocalImageUrlService.current
    val fillHeight = with(LocalDensity.current) { EpisodeHeight.roundToPx() }
    val imageUrl =
        remember(episode, fillHeight) {
            episode?.let {
                it.imageUrlOverride
                    ?: imageUrlService.getItemImageUrl(
                        it,
                        ImageType.PRIMARY,
                        fillHeight = fillHeight,
                        useSeriesForPrimary = false,
                        blur = spoilers.hides(it),
                    )
            }
        }
    var failed by remember(imageUrl) { mutableStateOf(false) }
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceVariant, PlayerTheme.ImageShape))
    if (imageUrl != null && !failed) {
        CoverImage(
            model = imageUrl,
            contentDescription = episode?.name,
            contentScale = ContentScale.Crop,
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
    // Its number is under the image
    CardMarks(
        type = ItemCardImageType.from(episode.type),
        favorite = episode.favorite,
        watched = episode.played,
        unwatchedCount = 0,
        watchedPercent = episode.data.userData?.playedPercentage,
        versions = 0,
    )
}
