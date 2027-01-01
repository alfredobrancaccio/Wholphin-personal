package com.github.damontecres.wholphin.ui.redesign

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.data.ExtrasItem
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.data.model.DiscoverItem
import com.github.damontecres.wholphin.data.model.Trailer
import com.github.damontecres.wholphin.ui.Cards
import com.github.damontecres.wholphin.ui.components.TrailerDialog
import com.github.damontecres.wholphin.ui.seasonEpisode
import com.github.damontecres.wholphin.ui.timeRemaining
import com.github.damontecres.wholphin.ui.tryRequestFocus
import com.github.damontecres.wholphin.ui.util.spoilerFree
import kotlinx.coroutines.delay
import org.jellyfin.sdk.model.extensions.ticks
import kotlin.time.Duration

/** What the series page does */
data class SeriesActions(
    val onPlayNext: () -> Unit,
    val onShuffle: () -> Unit,
    val onShowOverview: () -> Unit,
    val onWatched: () -> Unit,
    val onFavorite: () -> Unit,
    /** With the people of the series, of the season & of the chosen episode */
    val onMore: () -> Unit,
    val onTrailer: (Trailer) -> Unit,
    val onSeason: (Int) -> Unit,
    val onSeasonMenu: (BaseItem) -> Unit,
    val onEpisode: (BaseItem) -> Unit,
    val onEpisodeMenu: (BaseItem) -> Unit,
    /** The focus rests on an episode: its people and tracks are wanted */
    val onEpisodeRested: (BaseItem) -> Unit,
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
    val episodeList = rememberCardListState()
    val crossing = remember { SeasonCrossing() }

    // The last episode which had the focus in this season: entering the row goes back to it
    var lastEpisode by rememberSaveable(state.episodesSeason) { mutableIntStateOf(-1) }
    // The same for every season seen
    val visited = rememberSaveable { HashMap<String, Int>() }
    // The last episode which had the focus at all: its tracks are told
    var picked by remember { mutableStateOf<BaseItem?>(null) }
    var appliedEntry by rememberSaveable { mutableIntStateOf(0) }
    // Keys really pressed on the page: the focus may move by itself
    var presses by rememberSaveable { mutableIntStateOf(0) }
    val mainMenu = LocalMainMenu.current
    // Whether the key last pressed is held down. Not state: read only when the episode changes
    val held = remember { BooleanArray(1) }
    val entry = state.entry
    // Where the page opened, for Back from the rows: -1 until the episodes are known
    var openSeason by rememberSaveable { mutableIntStateOf(-1) }
    var openEpisode by rememberSaveable { mutableIntStateOf(0) }
    var openedOnEpisode by rememberSaveable { mutableStateOf(false) }
    val untouched by remember { derivedStateOf { presses == 0 } }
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
        // Come from the season beside: where to go is already known
        if (crossing.pending != null) {
            appliedEntry = entry.id
            return@LaunchedEffect
        }
        val first = appliedEntry == 0
        // A season opened by the focus is found as it was left, everything else says where to go
        val season = currentState.episodesSeason.toString()
        val index = if (entry.focus || first) entry.episode else visited[season] ?: entry.episode
        if (first) {
            openSeason = currentState.season
            openEpisode = index
            openedOnEpisode = entry.focus
        }
        // The card which [target] is on: composed before the focus is asked
        lastEpisode = index
        if (index < currentState.episodes.size) episodeList.scrollToItem((index - 1).coerceAtLeast(0))
        if ((entry.focus || first) && currentState.season < currentState.seasons.size) {
            seasonList.scrollToItem((currentState.season - 1).coerceAtLeast(0))
        }
        // Nothing is taken from where the user has gone in the meantime. Opening the page on an
        // episode, only a key says so: the focus may be elsewhere without the user
        val focused = memory.focused
        val wanted =
            focused.startsWith("episode:") ||
                (entry.focus && if (first) presses == 0 else focused.startsWith("season:"))
        if (wanted) {
            val before = presses
            var frames = 0
            // Until it is really there: its card may be drawn late, and a row entered may send it elsewhere
            do {
                // The card stays the one asked for, also if the focus passed on another
                lastEpisode = index
                withFrameNanos {}
                target.take()
            } while (
                memory.focused != "episode:$index" &&
                presses == before &&
                mainMenu?.isOpen != true &&
                ++frames < FOCUS_FRAMES
            )
        }
        appliedEntry = entry.id
    }

    // Wholphin-Personal: to the season beside, from an end of the row. Its name first
    LaunchedEffect(state.season) {
        if (crossing.pending?.season == state.season) seasonList.reveal(state.season)
    }
    // Then the episode, as soon as there is one
    LaunchedEffect(
        crossing.pending,
        state.season,
        state.episodesLoading,
        state.episodesFailed,
        memory.focused,
        mainMenu?.isOpen,
    ) {
        val to = crossing.pending ?: return@LaunchedEffect
        // Gone elsewhere meanwhile: it is left there
        if (!memory.focused.startsWith("episode:")) {
            crossing.pending = null
            return@LaunchedEffect
        }
        if (to.season != state.season || state.episodesLoading || mainMenu?.isOpen == true) return@LaunchedEffect
        var frames = 0
        if (state.episodesFailed || state.episodes.isEmpty()) {
            // Nothing to go to: its name. Arriving there ends the wait, see above
            do {
                withFrameNanos {}
                crossing.name.take()
            } while (++frames < FOCUS_FRAMES)
        } else {
            val index = to.episode(state.episodes.size)
            lastEpisode = index
            visited[state.episodesSeason.toString()] = index
            episodeList.scrollToItem((index - 1).coerceAtLeast(0))
            do {
                withFrameNanos {}
                target.take()
            } while ((crossing.holding || memory.focused != "episode:$index") && ++frames < FOCUS_FRAMES)
        }
        crossing.pending = null
    }

    // Wholphin-Personal: a focus given back goes to the episode, also while it is still on its way
    PageFocusTarget(FocusLevel.CARDS) {
        val opening = currentState.entry?.focus == true && presses == 0
        target.takeIf { opening || memory.focused.startsWith("episode:") }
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

    val extras = remember(state.seriesExtras, state.seasonExtras) { state.extras }

    LaunchedEffect(state.collections) { state.collections.forEach { collectionRows.request(it, series.id) } }
    val collections = collectionRows.arranged(state.collections)

    val rows =
        buildList {
            // Its place is there while loading: nothing moves when the episodes arrive
            if (state.seasons.isNotEmpty() || state.episodesLoading) {
                add(
                    LiftRow("episodes", episodeRowHeight(), stays = true) {
                        SeasonsAndEpisodes(
                            state = state,
                            memory = memory,
                            seasonList = seasonList,
                            episodeList = episodeList,
                            entryEpisode = entryEpisode,
                            target = target,
                            crossing = crossing,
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
            if (extras.isNotEmpty()) {
                add(extrasRow(extras, memory, actions.onClickExtra))
            }
            collections.forEachIndexed { number, collection ->
                add(
                    collectionRow(
                        collection = collection,
                        contents = collectionRows,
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

    // The focus is on an episode, or on its way there: the episode takes the place of all above the seasons
    val onEpisode = {
        memory.focused.startsWith("episode:") ||
            (currentState.entry?.focus == true && presses == 0 && currentState.entry?.id != appliedEntry)
    }
    val covered by remember { derivedStateOf(onEpisode) }
    // Opened or taken up again there, it is there at once
    val change = remember { Animatable(if (onEpisode()) 1f else 0f) }
    LaunchedEffect(covered) {
        val to = if (covered) 1f else 0f
        if (presses == 0) change.snapTo(to) else change.animateTo(to, tween(Motion.MOVE_MS))
    }
    // The darkening behind goes as far as a wider plot
    var plotWidth by remember { mutableStateOf(RedesignTokens.PlotWidth) }
    val margin = LocalStartMargin.current
    val reach = remember { Animatable(1f) }
    val wanted = if (covered) (margin + plotWidth) / (margin + RedesignTokens.PlotWidth) else 1f
    LaunchedEffect(wanted) {
        if (presses == 0) reach.snapTo(wanted) else reach.animateTo(wanted, tween(Motion.MOVE_MS))
    }
    // The one shown, kept while it leaves
    val shownEpisode = remember { arrayOfNulls<BaseItem>(1) }
    val shownPlace = remember { IntArray(1) }

    LiftLayout(
        rows = rows,
        places = LiftPlaces.Series,
        modifier =
            modifier.pageVeil(PageVeil.Series) { reach.value }.onPreviewKeyEvent {
                if (it.type == KeyEventType.KeyDown && it.key != Key.Back) {
                    presses++
                    held[0] = it.nativeKeyEvent.repeatCount > 0
                }
                false
            },
        backdrop = { backdrop() },
        start =
            PageStart(
                toStart = { resume.tryRequestFocus() },
                rewind = {
                    picked = null
                    visited.clear()
                    val season = openSeason
                    if (season >= 0) {
                        val first = (season - 1).coerceAtLeast(0)
                        if (season != currentState.season) {
                            // The season says where its row goes once shown: see entry
                            currentState.seasons.getOrNull(season)?.let { visited[it.id.toString()] = openEpisode }
                            actions.onSeason(season)
                        } else if (openEpisode < currentState.episodes.size) {
                            lastEpisode = openEpisode
                            episodeList.animateScrollToItem((openEpisode - 1).coerceAtLeast(0))
                        }
                        seasonList.animateScrollToItem(first)
                    }
                },
                // Opened on an episode & not touched yet: Back leaves at once
                isOn = { !(untouched && openedOnEpisode) },
            ),
        panel =
            LiftPanel(
                on = { covered },
                progress = { change.value },
                top = EpisodeStoryTop,
                gap = EpisodeStoryGap,
            ) {
                val focused = memory.focused
                val to = crossing.pending
                val index =
                    to?.episode(state.episodes.size)
                        ?: if (focused.startsWith("episode:")) focused.substringAfter(':').toInt() else entryEpisode
                if (covered && !state.episodesLoading && (to == null || to.season == state.season)) {
                    state.episodes
                        .takeIf { index in it.indices }
                        ?.get(index)
                        ?.let {
                            shownEpisode[0] = it
                            // Across seasons too, so the text goes the way one is going
                            shownPlace[0] = state.season * SEASON_PLACES + index
                        }
                }
                // Wholphin-Personal: "No spoilers"
                shownEpisode[0]?.let { spoilerFree(it) }?.let { episode ->
                    val streams = state.chosenStreams?.takeIf { it.first == episode.id }?.second
                    EpisodeStory(
                        episode = episode,
                        streams = remember(streams, resources) { episodeStreamLine(resources, streams) },
                        place = shownPlace[0],
                        moving = { change.value == 1f },
                        held = { held[0] },
                        onPlotWidth = { plotWidth = it },
                    )
                }
            },
        story = { lifted, level ->
            if (lifted) {
                SeriesRowStory(series, state, collectionRows, memory.focused, showLogos, level)
            } else {
                Story(
                    title = series.title.orEmpty(),
                    compact = false,
                    level = level,
                    logoUrl = logoUrl,
                    plot = series.data.overview,
                    plotLines = PLOT_LINES,
                    onClickPlot = actions.onShowOverview,
                    plotModifier = memory.element(PLOT),
                    details = { TitleData(series, seasons = state.seasons.size) },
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
            CommandRow(null) {
                MainKey(
                    label = label,
                    remaining =
                        next?.data?.timeRemaining?.takeIf { resumable }?.let {
                            stringResource(R.string.personal_time_left, resources.inWords(it))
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
                NamedKeys(
                    buildList {
                        add(
                            ActionKey(
                                icon = R.drawable.personal_ic_shuffle,
                                label = stringResource(R.string.personal_key_shuffle),
                                testTag = "control_shuffle",
                                onClick = actions.onShuffle,
                            ),
                        )
                        add(
                            ActionKey(
                                icon = R.drawable.personal_ic_watched,
                                label = stringResource(R.string.player_watched),
                                description = stringResource(if (watched) R.string.mark_unwatched else R.string.mark_watched),
                                activeIcon = R.drawable.personal_ic_watched_filled,
                                testTag = "control_watched",
                                active = watched,
                                onClick = actions.onWatched,
                            ),
                        )
                        add(
                            ActionKey(
                                icon = R.drawable.personal_ic_favorite,
                                label = stringResource(R.string.personal_key_favorite),
                                description =
                                    stringResource(if (series.favorite) R.string.remove_favorite else R.string.add_favorite),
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
                                    label = stringResource(R.string.personal_key_trailer),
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

private const val PLOT_LINES = 2

/** More than the episodes of any season */
private const val SEASON_PLACES = 100_000

/** Some ten seconds, as [requestFocusUntilTaken] */
private const val FOCUS_FRAMES = 600

/** The story while a row below the episodes has the focus: only another title changes it */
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

    val collection = state.collections.firstOrNull { collectionRowKey(it) == row }
    if (collection != null) {
        CollectionStory(collectionRows[collection.id]?.items?.getOrNull(index), showLogos, rested, level)
        return
    }
    when (row) {
        "similar" -> {
            state.similar.getOrNull(index)?.let { ItemStory(it, showLogos, rested, level) }
        }

        "discover" -> {
            state.discovered.getOrNull(index)?.let { DiscoverStory(it, showLogos, rested, level) }
        }

        // Extras are of the series, which stays above
        else -> {
            TitleStory(series, showLogos, emptyList(), level, state.seasons.size)
        }
    }
}
