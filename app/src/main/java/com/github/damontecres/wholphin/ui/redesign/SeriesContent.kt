package com.github.damontecres.wholphin.ui.redesign

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.data.ExtrasItem
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.data.model.DiscoverItem
import com.github.damontecres.wholphin.data.model.Person
import com.github.damontecres.wholphin.data.model.Trailer
import com.github.damontecres.wholphin.data.model.studioNames
import com.github.damontecres.wholphin.ui.Cards
import com.github.damontecres.wholphin.ui.components.TrailerDialog
import com.github.damontecres.wholphin.ui.formatDuration
import com.github.damontecres.wholphin.ui.roundMinutes
import com.github.damontecres.wholphin.ui.seasonEpisode
import com.github.damontecres.wholphin.ui.timeRemaining
import com.github.damontecres.wholphin.ui.tryRequestFocus
import kotlinx.coroutines.delay
import org.jellyfin.sdk.model.api.PersonKind
import org.jellyfin.sdk.model.extensions.ticks
import kotlin.time.Duration

/** What the series page does */
data class SeriesActions(
    val onPlayNext: () -> Unit,
    val onShuffle: () -> Unit,
    val onShowOverview: () -> Unit,
    val onWatched: () -> Unit,
    val onFavorite: () -> Unit,
    val onMore: () -> Unit,
    val onTrailer: (Trailer) -> Unit,
    val onSeason: (Int) -> Unit,
    val onSeasonMenu: (BaseItem) -> Unit,
    val onEpisode: (BaseItem) -> Unit,
    val onEpisodeMenu: (BaseItem) -> Unit,
    /** The focus rests on an episode: its people and tracks are wanted */
    val onEpisodeRested: (BaseItem) -> Unit,
    val onClickPerson: (Person) -> Unit,
    val onLongClickPerson: (Person) -> Unit,
    val onClickItem: (BaseItem) -> Unit,
    val onLongClickItem: (BaseItem) -> Unit,
    val onClickExtra: (ExtrasItem) -> Unit,
    val onClickDiscover: (DiscoverItem) -> Unit,
    /** The focus is still on a season: its episodes are wanted */
    val onSeasonRested: (Int) -> Unit = {},
)

private const val RESUME = "resume"
private const val PLOT = "plot"

/** How long the focus rests on an episode before asking for its people */
internal const val EPISODE_WAIT_MS = 250L

/** How long the main command takes to fit a new label */
private const val RESUME_RESIZE_MS = 150

/**
 * The new series page, without its data source. The series and its episodes on one page
 */
@Composable
fun SeriesContent(
    series: BaseItem,
    state: SeriesPageState,
    showLogos: Boolean,
    actions: SeriesActions,
    modifier: Modifier = Modifier,
    backdrop: @Composable () -> Unit = {},
    collectionRows: CollectionRows = NoCollectionRows,
) {
    val memory = rememberFocusMemory(RESUME)
    val resume = remember { FocusRequester() }
    val target = remember { FocusRequester() }
    val seasonList = rememberLazyListState()
    val episodeList = rememberLazyListState()

    // The last episode which had the focus in this season: entering the row goes back to it
    var lastEpisode by rememberSaveable(state.episodesSeason) { mutableIntStateOf(-1) }
    // The same for every season seen
    val visited = rememberSaveable { HashMap<String, Int>() }
    // The last episode which had the focus at all: its people are the ones shown
    var picked by remember { mutableStateOf<BaseItem?>(null) }
    var appliedEntry by rememberSaveable { mutableIntStateOf(0) }
    val entry = state.entry
    val entryEpisode =
        if (state.episodesLoading) 0 else lastEpisode.takeIf { it >= 0 } ?: entry?.episode ?: 0

    // What had the focus may be gone, e.g. a removed card: never leave the page without one
    LaunchedEffect(Unit) {
        when {
            appliedEntry == 0 -> resume.tryRequestFocus()
            entry?.id == appliedEntry && !memory.restoreFocus() -> resume.tryRequestFocus()
        }
    }
    val currentState by rememberUpdatedState(state)
    LaunchedEffect(state.episodesSeason, state.episodesLoading) {
        if (state.episodesLoading) episodeList.scrollToItem(0)
    }
    LaunchedEffect(entry?.id) {
        if (entry == null || entry.id == appliedEntry) return@LaunchedEffect
        val first = appliedEntry == 0
        // A season opened by the focus is found as it was left, everything else says where to go
        val season = currentState.episodesSeason.toString()
        val index = if (entry.focus || first) entry.episode else visited[season] ?: entry.episode
        // The card which [target] is on: composed before the focus is asked
        lastEpisode = index
        if (index < currentState.episodes.size) episodeList.scrollToItem((index - 1).coerceAtLeast(0))
        if ((entry.focus || first) && currentState.season < currentState.seasons.size) {
            seasonList.scrollToItem((currentState.season - 1).coerceAtLeast(0))
        }
        // Nothing is taken from where the user has gone in the meantime
        val focused = memory.focused
        val wanted =
            focused.startsWith("episode:") ||
                (entry.focus && (focused.startsWith("season:") || (first && focused == RESUME)))
        if (wanted) {
            withFrameNanos {}
            for (attempt in 0 until FOCUS_ATTEMPTS) {
                if (target.tryRequestFocus()) break
                delay(FOCUS_RETRY_MS)
            }
        }
        appliedEntry = entry.id
    }

    // The chosen episode: the last focused one, else the one "Resume" would play
    val chosen = picked ?: state.nextUp
    val currentChosen by rememberUpdatedState(chosen)
    LaunchedEffect(chosen?.id) {
        delay(EPISODE_WAIT_MS)
        currentChosen?.let { actions.onEpisodeRested(it) }
    }

    var showTrailers by remember { mutableStateOf(false) }
    val resources = LocalResources.current
    val title = stringResource(R.string.tv_seasons)

    val guest = stringResource(R.string.personal_role_guest)
    val director = stringResource(R.string.personal_role_director)
    val writer = stringResource(R.string.personal_role_writer)
    val episodePeople =
        state.episodePeople
            ?.takeIf { it.episode == chosen?.id }
            ?.people
            .orEmpty()
    val episodeLabel = chosen?.data?.seasonEpisode
    val people =
        remember(state.seasonPeople, state.seriesPeople, episodePeople, episodeLabel) {
            // Nothing before the season has answered, else the series' actors would give way
            state.seasonPeople
                ?.let { seasonPeople ->
                    seriesCast(seasonPeople, state.seriesPeople, episodePeople, episodeLabel) {
                        when (it.type) {
                            PersonKind.GUEST_STAR -> guest
                            PersonKind.DIRECTOR -> director
                            PersonKind.WRITER -> writer
                            else -> it.role
                        }
                    }
                }.orEmpty()
        }
    val extras = remember(state.seriesExtras, state.seasonExtras) { state.extras }

    val rows =
        buildList {
            // Its place is there while loading: nothing moves when the episodes arrive
            if (state.seasons.isNotEmpty() || state.episodesLoading) {
                add(
                    LiftRow("episodes", episodeRowHeight(), headerHeight = EpisodeHeaderHeight) {
                        SeasonsAndEpisodes(
                            state = state,
                            memory = memory,
                            seasonList = seasonList,
                            episodeList = episodeList,
                            entryEpisode = entryEpisode,
                            target = target,
                            onSeason = actions.onSeason,
                            onSeasonConfirm = {
                                if (state.episodes.isNotEmpty()) target.tryRequestFocus()
                            },
                            onSeasonRested = actions.onSeasonRested,
                            onSeasonMenu = actions.onSeasonMenu,
                            onEpisode = actions.onEpisode,
                            onEpisodeMenu = actions.onEpisodeMenu,
                            onEpisodeFocused = { index ->
                                currentState.episodes.getOrNull(index)?.let {
                                    lastEpisode = index
                                    visited[currentState.episodesSeason.toString()] = index
                                    picked = it
                                }
                            },
                        )
                    },
                )
            }
            if (people.isNotEmpty()) {
                add(peopleRow(people, memory, actions.onClickPerson, actions.onLongClickPerson))
            }
            if (extras.isNotEmpty()) {
                add(extrasRow(extras, memory, actions.onClickExtra))
            }
            state.collections.forEachIndexed { number, collection ->
                add(
                    collectionRow(
                        collection = collection,
                        contents = collectionRows,
                        openTitle = series.id,
                        tag = "collection$number",
                        imageHeight = Cards.height2x3,
                        memory = memory,
                        showLogos = showLogos,
                        onClick = actions.onClickItem,
                        onLongClick = actions.onLongClickItem,
                    ),
                )
            }
            if (state.similar.isNotEmpty()) {
                add(
                    itemsRow(
                        key = "similar",
                        title = stringResource(R.string.more_like_this),
                        items = state.similar,
                        imageHeight = Cards.height2x3,
                        memory = memory,
                        onClick = actions.onClickItem,
                        onLongClick = actions.onLongClickItem,
                        showLogos = showLogos,
                    ),
                )
            }
            if (state.discovered.isNotEmpty()) {
                add(discoverRow(state.discovered, memory, showLogos, actions.onClickDiscover))
            }
        }

    val logoUrl = rememberSizedLogoUrl(series).takeIf { showLogos }

    LiftLayout(
        rows = rows,
        modifier = modifier,
        backdrop = { backdrop() },
        story = { lifted, level ->
            if (lifted) {
                SeriesRowStory(series, state, collectionRows, memory.focused, showLogos, level)
            } else {
                val credits =
                    remember(series) {
                        listOfNotNull(
                            series.data.genres
                                ?.takeIf { it.isNotEmpty() }
                                ?.joinToString(", "),
                            series.studioNames.takeIf { it.isNotEmpty() }?.joinToString(", "),
                        ).joinToString("  ·  ")
                    }
                Story(
                    title = series.title.orEmpty(),
                    compact = false,
                    level = level,
                    logoUrl = logoUrl,
                    tagline = series.data.taglines?.firstOrNull(),
                    plot = series.data.overview,
                    onClickPlot = actions.onShowOverview,
                    plotModifier = memory.element(PLOT),
                    credits = credits,
                    details = { ItemDetails(series, state.seasons.size) },
                )
            }
        },
        controls = {
            val next = state.nextUp
            val position = next?.playbackPosition ?: Duration.ZERO
            val resumable = position > Duration.ZERO
            val runtime = next?.data?.runTimeTicks?.ticks
            val number = next?.data?.seasonEpisode
            val label =
                when {
                    number == null -> stringResource(R.string.play)
                    resumable -> stringResource(R.string.resume) + " " + number
                    else -> stringResource(R.string.play) + " " + number
                }
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ResumeButton(
                    label = label,
                    remaining =
                        next?.data?.timeRemaining?.takeIf { resumable }?.let {
                            stringResource(R.string.time_left, resources.formatDuration(it.roundMinutes))
                        },
                    progress =
                        if (resumable && runtime != null && runtime > Duration.ZERO) {
                            (position / runtime).toFloat()
                        } else {
                            0f
                        },
                    onClick = actions.onPlayNext,
                    modifier =
                        Modifier
                            .animateContentSize(tween(RESUME_RESIZE_MS))
                            .focusRequester(resume)
                            .then(memory.element(RESUME)),
                )
                val watched = series.data.userData?.played ?: false
                ActionKeys(
                    buildList {
                        add(
                            ActionKey(
                                icon = R.drawable.personal_ic_shuffle,
                                label = stringResource(R.string.shuffle),
                                testTag = "control_shuffle",
                                onClick = actions.onShuffle,
                            ),
                        )
                        add(
                            ActionKey(
                                icon = R.drawable.personal_ic_watched,
                                label = stringResource(if (watched) R.string.mark_unwatched else R.string.mark_watched),
                                testTag = "control_watched",
                                active = watched,
                                onClick = actions.onWatched,
                            ),
                        )
                        add(
                            ActionKey(
                                icon = R.drawable.personal_ic_favorite,
                                label = stringResource(if (series.favorite) R.string.remove_favorite else R.string.add_favorite),
                                testTag = "control_favorite",
                                active = series.favorite,
                                activeIcon = R.drawable.personal_ic_favorite_filled,
                                onClick = actions.onFavorite,
                            ),
                        )
                        if (state.trailers.isNotEmpty()) {
                            add(
                                ActionKey(
                                    icon = R.drawable.personal_ic_trailer,
                                    label =
                                        stringResource(
                                            if (state.trailers.size == 1) R.string.play_trailer else R.string.trailers_title,
                                        ),
                                    testTag = "control_trailer",
                                    onClick = {
                                        if (state.trailers.size == 1) {
                                            actions.onTrailer(state.trailers.first())
                                        } else {
                                            showTrailers = true
                                        }
                                    },
                                ),
                            )
                        }
                        add(
                            ActionKey(
                                icon = R.drawable.personal_ic_more,
                                label = stringResource(R.string.more),
                                testTag = "control_more",
                                onClick = actions.onMore,
                            ),
                        )
                    }.map { it.copy(modifier = memory.element(it.testTag)) },
                )
            }
        },
    )

    if (showTrailers) {
        TrailerDialog(
            onDismissRequest = { showTrailers = false },
            trailers = state.trailers,
            onClick = actions.onTrailer,
        )
    }
}

private const val FOCUS_ATTEMPTS = 20
private const val FOCUS_RETRY_MS = 30L

/** The story while a row has the focus: only an episode or another title change it */
@Composable
private fun SeriesRowStory(
    series: BaseItem,
    state: SeriesPageState,
    collectionRows: CollectionRows,
    focused: String,
    showLogos: Boolean,
    level: StoryLevel,
) {
    val row = focused.substringBefore(':')
    val index = focused.substringAfter(':', "").toIntOrNull() ?: 0
    val rested = rememberRested(focused)
    val resources = LocalResources.current

    val collection = state.collections.firstOrNull { collectionRowKey(it) == row }
    if (collection != null) {
        ItemStory(collectionRows[collection.id]?.getOrNull(index) ?: collection, showLogos, rested, level)
        return
    }
    when (row) {
        "episode" -> {
            val episode = state.episodes.takeIf { index in it.indices }?.get(index)
            if (episode != null) {
                val streams = state.chosenStreams?.takeIf { it.first == episode.id }?.second
                Story(
                    title = episode.name.orEmpty(),
                    compact = true,
                    level = level,
                    kicker = series.title,
                    plot = episode.data.overview,
                    badges =
                        remember(streams, episode) {
                            // Nothing until they arrive, not "no audio"
                            streams?.let { streamBadges(resources, it, episode.data.mediaSourceCount ?: 0) }.orEmpty()
                        },
                    details = { ItemDetails(episode) },
                )
            } else {
                TitleStory(series, showLogos, emptyList(), level, state.seasons.size)
            }
        }

        "extras" -> {
            state.extras.getOrNull(index)?.let { ExtraStory(it, rested, level) }
        }

        "similar" -> {
            state.similar.getOrNull(index)?.let { ItemStory(it, showLogos, rested, level) }
        }

        "discover" -> {
            state.discovered.getOrNull(index)?.let { DiscoverStory(it, showLogos, rested, level) }
        }

        // Seasons & people do not change what is above
        else -> {
            TitleStory(series, showLogos, emptyList(), level, state.seasons.size)
        }
    }
}
