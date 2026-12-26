package com.github.damontecres.wholphin.ui.redesign

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.data.ExtrasItem
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.data.model.DiscoverItem
import com.github.damontecres.wholphin.data.model.Person
import com.github.damontecres.wholphin.data.model.Trailer
import com.github.damontecres.wholphin.ui.Cards
import com.github.damontecres.wholphin.ui.components.DialogPopup
import com.github.damontecres.wholphin.ui.components.TrailerDialog
import com.github.damontecres.wholphin.ui.components.chooseVersionParams
import com.github.damontecres.wholphin.ui.detail.movie.MovieState
import com.github.damontecres.wholphin.ui.timeRemaining
import com.github.damontecres.wholphin.ui.tryRequestFocus
import kotlinx.coroutines.delay
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.MediaSourceInfo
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
        places = LiftPlaces.Movie,
        modifier = modifier.pageVeil(PageVeil.Movie),
        backdrop = { backdrop() },
        story = { lifted, level ->
            if (lifted) {
                RowStory(movie, state, collectionRows, memory.focused, showLogos, level)
            } else {
                Story(
                    title = movie.title.orEmpty(),
                    compact = false,
                    level = level,
                    logoUrl = logoUrl,
                    plot = movie.data.overview,
                    onClickPlot = actions.onShowOverview,
                    plotModifier = memory.element(PLOT),
                    details = { TitleData(movie) },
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
                    ?.let { stringResource(R.string.personal_time_left, resources.inWords(it)) }
            val streams = remember(state.chosenStreams, resources) { streamLine(resources, state.chosenStreams) }
            CommandRow(streams) {
                MainKey(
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
                NamedKeys(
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
                badges = emptyList(),
                level = level,
            )
        }

        "chapters" -> {
            state.chapters.getOrNull(index)?.let { chapter ->
                val time = chapterTime(resources, chapter.position)
                Story(
                    title = chapter.name ?: time,
                    compact = true,
                    level = level,
                    kicker = movie.title,
                    rested = rested,
                    details = if (chapter.name != null) ({ StoryText(time) }) else null,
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
        rested = rested,
        details = extra.subtitle?.let { subtitle -> { StoryText(subtitle) } },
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
        plot = item.overview,
        rested = rested,
        details =
            item.releaseDate
                ?.year
                ?.let { year -> { StoryText(year.toString()) } },
    )
}

@Composable
private fun StoryText(value: String) = DataLine(AnnotatedString(value))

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
        plot = item.data.overview,
        rested = rested,
        details = { TitleData(item, remaining = true) },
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
        details = { TitleData(item, seasons = seasons) },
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
