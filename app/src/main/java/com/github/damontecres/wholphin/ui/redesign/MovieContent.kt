package com.github.damontecres.wholphin.ui.redesign

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.data.ExtrasItem
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.data.model.DiscoverItem
import com.github.damontecres.wholphin.data.model.Person
import com.github.damontecres.wholphin.data.model.Trailer
import com.github.damontecres.wholphin.ui.Cards
import com.github.damontecres.wholphin.ui.components.DialogPopup
import com.github.damontecres.wholphin.ui.components.QuickDetails
import com.github.damontecres.wholphin.ui.components.TrailerDialog
import com.github.damontecres.wholphin.ui.components.chooseVersionParams
import com.github.damontecres.wholphin.ui.detail.movie.MovieState
import com.github.damontecres.wholphin.ui.dot
import com.github.damontecres.wholphin.ui.formatDuration
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import com.github.damontecres.wholphin.ui.roundMinutes
import com.github.damontecres.wholphin.ui.roundSeconds
import com.github.damontecres.wholphin.ui.seriesProductionYears
import com.github.damontecres.wholphin.ui.timeRemaining
import com.github.damontecres.wholphin.ui.tryRequestFocus
import kotlinx.coroutines.delay
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.MediaSourceInfo
import org.jellyfin.sdk.model.api.PersonKind
import org.jellyfin.sdk.model.extensions.ticks
import org.jellyfin.sdk.model.serializer.toUUIDOrNull
import kotlin.time.Duration

/** What the movie page does, see MovieDetails.kt */
data class MovieActions(
    val onPlay: (Duration) -> Unit,
    val onShowOverview: () -> Unit,
    val onWatched: () -> Unit,
    val onFavorite: () -> Unit,
    val onMore: () -> Unit,
    val onTrailer: (Trailer) -> Unit,
    val onChooseVersion: (MediaSourceInfo) -> Unit,
    val onClickPerson: (Person) -> Unit,
    val onLongClickPerson: (Person) -> Unit,
    val onClickItem: (BaseItem) -> Unit,
    val onLongClickItem: (BaseItem) -> Unit,
    val onClickExtra: (ExtrasItem) -> Unit,
    val onClickDiscover: (DiscoverItem) -> Unit,
)

private const val RESUME = "resume"
private const val PLOT = "plot"

/**
 * The new movie page, without its data source
 *
 * @param showLogos the user's preference for logos instead of titles
 */
@Composable
fun MovieContent(
    movie: BaseItem,
    state: MovieState,
    showLogos: Boolean,
    actions: MovieActions,
    modifier: Modifier = Modifier,
    backdrop: @Composable () -> Unit = {},
    collectionRows: CollectionRows = NoCollectionRows,
) {
    val memory = rememberFocusMemory(RESUME)
    val resume = remember { FocusRequester() }
    // What had the focus may be gone, e.g. a removed card: never leave the page without one
    LaunchedEffect(Unit) {
        if (!memory.restoreFocus()) resume.tryRequestFocus()
    }

    var showTrailers by remember { mutableStateOf(false) }
    var showVersions by remember { mutableStateOf(false) }
    val resources = LocalResources.current
    val sources = movie.data.mediaSources.orEmpty()

    // Collections have the same posters as the similar titles
    val similarHeight = if (movie.type == BaseItemKind.MOVIE) Cards.height2x3 else Cards.heightEpisode

    val rows =
        buildList {
            if (state.people.isNotEmpty()) {
                add(peopleRow(state.people, memory, actions.onClickPerson, actions.onLongClickPerson))
            }
            if (state.chapters.isNotEmpty()) {
                add(chaptersRow(state.chapters, memory) { actions.onPlay(it.position) })
            }
            if (state.extras.isNotEmpty()) {
                add(extrasRow(state.extras, memory, actions.onClickExtra))
            }
            state.collections.forEachIndexed { number, collection ->
                add(
                    collectionRow(
                        collection = collection,
                        contents = collectionRows,
                        openTitle = movie.id,
                        tag = "collection$number",
                        imageHeight = similarHeight,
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
                        imageHeight = similarHeight,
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

    val logoUrl = rememberSizedLogoUrl(movie).takeIf { showLogos }

    LiftLayout(
        rows = rows,
        modifier = modifier,
        backdrop = { backdrop() },
        story = { lifted, level ->
            if (lifted) {
                RowStory(movie, state, collectionRows, memory.focused, showLogos, level)
            } else {
                val directors =
                    remember(movie) {
                        movie.data.people
                            ?.filter { it.type == PersonKind.DIRECTOR && !it.name.isNullOrBlank() }
                            ?.joinToString(", ") { it.name!! }
                            ?.takeIf { it.isNotBlank() }
                    }
                val genres =
                    movie.data.genres
                        ?.takeIf { it.isNotEmpty() }
                        ?.joinToString(", ")
                val directedBy = directors?.let { stringResource(R.string.directed_by, it) }
                Story(
                    title = movie.title.orEmpty(),
                    compact = false,
                    level = level,
                    logoUrl = logoUrl,
                    tagline = movie.data.taglines?.firstOrNull(),
                    plot = movie.data.overview,
                    onClickPlot = actions.onShowOverview,
                    plotModifier = memory.element(PLOT),
                    credits = listOfNotNull(genres, directedBy).joinToString("  ·  "),
                    badges =
                        remember(state.chosenStreams, movie) {
                            streamBadges(resources, state.chosenStreams, movie.data.mediaSourceCount ?: 0)
                        },
                    details = { ItemDetails(movie) },
                )
            }
        },
        controls = {
            val position = movie.playbackPosition
            val resumable = position > Duration.ZERO
            val runtime = movie.data.runTimeTicks?.ticks
            val remaining =
                movie.data.timeRemaining
                    ?.takeIf { resumable }
                    ?.let { stringResource(R.string.time_left, resources.formatDuration(it.roundMinutes)) }
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ResumeButton(
                    label = stringResource(if (resumable) R.string.resume else R.string.play),
                    remaining = remaining,
                    progress =
                        if (resumable && runtime != null && runtime > Duration.ZERO) {
                            (position / runtime).toFloat()
                        } else {
                            0f
                        },
                    onClick = { actions.onPlay(position) },
                    modifier = Modifier.focusRequester(resume).then(memory.element(RESUME)),
                )
                ActionKeys(
                    detailControls(
                        resumable = resumable,
                        favorite = movie.favorite,
                        watched = movie.played,
                        trailerCount = state.trailers.size,
                        versionCount = sources.size,
                        onRestart = { actions.onPlay(Duration.ZERO) },
                        onFavorite = actions.onFavorite,
                        onWatched = actions.onWatched,
                        onTrailer = {
                            if (state.trailers.size == 1) {
                                actions.onTrailer(state.trailers.first())
                            } else {
                                showTrailers = true
                            }
                        },
                        onVersion = { showVersions = true },
                        onMore = actions.onMore,
                    ).map { it.copy(modifier = memory.element(it.testTag)) },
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
    if (showVersions) {
        val params =
            remember(movie, state.chosenStreams) {
                chooseVersionParams(
                    resources,
                    sources,
                    state.chosenStreams
                        ?.source
                        ?.id
                        ?.toUUIDOrNull(),
                ) { actions.onChooseVersion(sources[it]) }
            }
        DialogPopup(
            showDialog = true,
            title = params.title,
            dialogItems = params.items,
            onDismissRequest = { showVersions = false },
            dismissOnClick = true,
            waitToLoad = false,
        )
    }
}

/** The line with year, duration & ratings */
@Composable
internal fun ItemDetails(
    item: BaseItem,
    seasons: Int? = null,
) {
    var details = item.ui.quickDetails
    // A series has no time of its own: its years and seasons, never "ends at"
    if (item.type == BaseItemKind.SERIES) {
        val count = seasons?.takeIf { it > 0 } ?: item.data.childCount?.takeIf { it > 0 }
        val years = item.data.seriesProductionYears
        val seasonsText = count?.let { pluralStringResource(R.plurals.personal_seasons, it, it) }
        details =
            details.copy(
                basic =
                    buildAnnotatedString {
                        years?.let { append(it) }
                        if (years != null && seasonsText != null) dot()
                        seasonsText?.let { append(it) }
                    },
            )
    }
    QuickDetails(
        details = details,
        timeRemaining = item.timeRemainingOrRuntime.takeIf { item.type != BaseItemKind.SERIES },
        textStyle = MaterialTheme.typography.titleSmall,
    )
}

/**
 * The story while a row has the focus: it tells about the focused card. Chapters & people belong to
 * the movie, so its title stays above; nothing is invented for what a card does not have
 */
@Composable
private fun RowStory(
    movie: BaseItem,
    state: MovieState,
    collectionRows: CollectionRows,
    focused: String,
    showLogos: Boolean,
    level: StoryLevel,
) {
    val row = focused.substringBefore(':')
    val index = focused.substringAfter(':', "").toIntOrNull() ?: 0
    val resources = LocalResources.current
    // While scrolling fast only the title follows, the rest comes when the focus rests
    val rested = rememberRested(focused)

    val collection = state.collections.firstOrNull { collectionRowKey(it) == row }
    if (collection != null) {
        // The card after the titles, or one still loading, is the collection itself
        ItemStory(collectionRows[collection.id]?.getOrNull(index) ?: collection, showLogos, rested, level)
        return
    }
    when (row) {
        // People do not change what is above: it stays the open title
        "people" -> {
            TitleStory(
                item = movie,
                showLogos = showLogos,
                badges =
                    remember(state.chosenStreams, movie) {
                        streamBadges(
                            resources,
                            state.chosenStreams,
                            movie.data.mediaSourceCount ?: 0,
                        )
                    },
                level = level,
            )
        }

        "chapters" -> {
            state.chapters.getOrNull(index)?.let { chapter ->
                val time = resources.formatDuration(chapter.position.roundSeconds)
                Story(
                    title = chapter.name ?: time,
                    compact = true,
                    level = level,
                    kicker = movie.title,
                    details = if (rested && chapter.name != null) ({ StoryText(time) }) else null,
                )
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
    }
}

@Composable
internal fun ExtraStory(
    extra: ExtrasItem,
    rested: Boolean,
    level: StoryLevel,
) {
    Story(
        title = extra.title,
        compact = true,
        level = level,
        details = extra.subtitle?.takeIf { rested }?.let { subtitle -> { StoryText(subtitle) } },
    )
}

@Composable
internal fun DiscoverStory(
    item: DiscoverItem,
    showLogos: Boolean,
    rested: Boolean,
    level: StoryLevel,
) {
    Story(
        title = item.title.orEmpty(),
        compact = true,
        level = level,
        logoUrl = item.logoUrl.takeIf { showLogos },
        plot = item.overview.takeIf { rested },
        details =
            item.releaseDate
                ?.year
                ?.takeIf { rested }
                ?.let { year -> { StoryText(year.toString()) } },
    )
}

@Composable
private fun StoryText(value: String) {
    androidx.tv.material3.Text(
        text = value,
        color = PlayerTheme.Content,
        fontSize = PlayerTheme.BodySize,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

/** The story of another title: what it is called, what it is about */
@Composable
internal fun ItemStory(
    item: BaseItem,
    showLogos: Boolean,
    rested: Boolean,
    level: StoryLevel,
) {
    Story(
        title = item.title.orEmpty(),
        compact = true,
        level = level,
        logoUrl = rememberSizedLogoUrl(item).takeIf { showLogos },
        plot = item.data.overview.takeIf { rested },
        details = if (rested) ({ ItemDetails(item) }) else null,
    )
}

/** The title of the page, compact, above a row which does not change it */
@Composable
internal fun TitleStory(
    item: BaseItem,
    showLogos: Boolean,
    badges: List<Badge>,
    level: StoryLevel,
    seasons: Int? = null,
) {
    Story(
        title = item.title.orEmpty(),
        compact = true,
        level = level,
        logoUrl = rememberSizedLogoUrl(item).takeIf { showLogos },
        plot = item.data.overview,
        badges = badges,
        details = { ItemDetails(item, seasons) },
    )
}

/** Whether [key] has not changed for a moment */
@Composable
internal fun rememberRested(key: String): Boolean {
    var rested by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(key) {
        delay(RedesignTokens.STORY_WAIT_MS)
        rested = key
    }
    return rested == key
}
