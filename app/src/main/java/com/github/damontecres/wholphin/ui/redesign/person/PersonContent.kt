package com.github.damontecres.wholphin.ui.redesign.person

/*
 * Wholphin-Personal redesign: the person page, without its data source. The data, the order of the
 * rows & what they do are the ones of PersonPage.kt
 */

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.data.model.DiscoverItem
import com.github.damontecres.wholphin.ui.AspectRatios
import com.github.damontecres.wholphin.ui.Cards
import com.github.damontecres.wholphin.ui.formatDate
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import com.github.damontecres.wholphin.ui.redesign.ActionKey
import com.github.damontecres.wholphin.ui.redesign.AppText
import com.github.damontecres.wholphin.ui.redesign.DATA_SEPARATOR
import com.github.damontecres.wholphin.ui.redesign.DataLine
import com.github.damontecres.wholphin.ui.redesign.DiscoverStory
import com.github.damontecres.wholphin.ui.redesign.FocusMemory
import com.github.damontecres.wholphin.ui.redesign.ItemStory
import com.github.damontecres.wholphin.ui.redesign.LiftLayout
import com.github.damontecres.wholphin.ui.redesign.LiftPlaces
import com.github.damontecres.wholphin.ui.redesign.LiftRow
import com.github.damontecres.wholphin.ui.redesign.LocalStartMargin
import com.github.damontecres.wholphin.ui.redesign.MediaRow
import com.github.damontecres.wholphin.ui.redesign.NamedKeys
import com.github.damontecres.wholphin.ui.redesign.PageVeil
import com.github.damontecres.wholphin.ui.redesign.RedesignTokens
import com.github.damontecres.wholphin.ui.redesign.Story
import com.github.damontecres.wholphin.ui.redesign.StoryLevel
import com.github.damontecres.wholphin.ui.redesign.StoryPlot
import com.github.damontecres.wholphin.ui.redesign.StoryTitle
import com.github.damontecres.wholphin.ui.redesign.TitleKeyHeight
import com.github.damontecres.wholphin.ui.redesign.discover.DiscoverCard
import com.github.damontecres.wholphin.ui.redesign.home.RowPlaces
import com.github.damontecres.wholphin.ui.redesign.mediaRowHeight
import com.github.damontecres.wholphin.ui.redesign.pageVeil
import com.github.damontecres.wholphin.ui.redesign.rememberFocusMemory
import com.github.damontecres.wholphin.ui.redesign.rememberRested
import com.github.damontecres.wholphin.ui.redesign.search.CardShape
import com.github.damontecres.wholphin.ui.redesign.search.EntryCard
import com.github.damontecres.wholphin.ui.redesign.search.Grouped
import com.github.damontecres.wholphin.ui.redesign.search.MoreCard
import com.github.damontecres.wholphin.ui.redesign.search.Picture
import com.github.damontecres.wholphin.ui.tryRequestFocus
import com.github.damontecres.wholphin.util.DataLoadingState
import org.jellyfin.sdk.model.api.BaseItemKind
import java.time.LocalDate

/** What the page shows of the person */
data class PersonInfo(
    val name: String,
    val overview: String?,
    val imageUrl: String?,
    val birthDate: LocalDate?,
    val deathDate: LocalDate?,
    val birthPlace: String?,
    val favorite: Boolean,
)

data class PersonActions(
    val onShowOverview: () -> Unit,
    val onFavorite: () -> Unit,
    val onClickItem: (BaseItem) -> Unit,
    val onClickSeries: (Grouped) -> Unit,
    val onClickDiscover: (DiscoverItem) -> Unit,
    val onClickViewMore: () -> Unit,
    /** What the page is about now, for the image behind it: the title with the focus, null for the person */
    val onTold: (Told?) -> Unit = {},
)

/** The title of the focused card */
sealed interface Told {
    val key: String

    data class Item(
        val item: BaseItem,
    ) : Told {
        override val key get() = item.id.toString()
    }

    data class Discover(
        val item: DiscoverItem,
    ) : Told {
        override val key get() = "discover_${item.type}_${item.id}"
    }
}

internal val PersonPhotoWidth = 180.dp
internal val PersonPhotoHeight = 270.dp
private val PhotoGap = 28.dp
private val PhotoTop = 112.dp
private val KeyTop = PhotoTop + PersonPhotoHeight - TitleKeyHeight
private val PersonStoryGap = 12.dp

/** The key ends with the photo, the first row starts to be seen */
private val PersonPlaces =
    LiftPlaces(
        controlsTop = KeyTop,
        firstRowTop = 414.dp,
        storyGap = PersonStoryGap,
        lifted = RowPlaces.OfATitle,
    )

private const val FAVORITE = "favorite"
private const val NOTHING = "nothing"
private const val BIOGRAPHY = "bio"
private const val MOVIES = "movies"
private const val SERIES = "series"
private const val DISCOVER = "discover"

/**
 * @param discovered already cut at the number of items a row has
 * @param viewMore there are more titles of Discover than [discovered]
 */
@Composable
fun PersonContent(
    person: PersonInfo,
    movies: DataLoadingState<List<BaseItem?>>,
    series: DataLoadingState<List<Grouped>>,
    discovered: List<DiscoverItem>,
    viewMore: Boolean,
    showLogos: Boolean,
    actions: PersonActions,
    modifier: Modifier = Modifier,
) {
    val memory = rememberFocusMemory(FAVORITE)
    val favorite = remember { FocusRequester() }
    val biography = remember { FocusRequester() }
    var arrived by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!memory.restoreFocus()) favorite.tryRequestFocus()
        arrived = true
    }
    FollowTold(memory, { arrived }, movies, series, discovered, actions.onTold)
    val hasBiography = !person.overview.isNullOrBlank()

    val rows =
        listOfNotNull(
            moviesRow(movies, memory, actions.onClickItem),
            seriesRow(series, memory, actions.onClickSeries),
            discovered.takeIf { it.isNotEmpty() }?.let { discoverRow(it, viewMore, memory, actions) },
        )

    // With the focus on a row the photo leaves its place to the story of the card
    val onRows by remember { derivedStateOf { ':' in memory.focused } }

    LiftLayout(
        rows = rows,
        modifier = modifier.pageVeil(PageVeil.Movie),
        places = if (rows.isEmpty()) PersonPlaces.copy(lifted = null) else PersonPlaces,
        backdrop = {
            AnimatedVisibility(
                visible = !onRows,
                enter = fadeIn(tween(RedesignTokens.MOVE_MS)),
                exit = fadeOut(tween(RedesignTokens.FADE_MS)),
                modifier = Modifier.padding(start = LocalStartMargin.current, top = PhotoTop),
            ) {
                Box(
                    Modifier
                        .size(PersonPhotoWidth, PersonPhotoHeight)
                        .clip(RoundedCornerShape(RedesignTokens.ImageRadius))
                        .testTag("person_photo"),
                ) {
                    Picture(person.imageUrl, person.name)
                }
            }
        },
        story = { lifted, level ->
            if (lifted) {
                RowStory(person, movies, series, discovered, memory.focused, showLogos, level)
            } else {
                PersonStory(
                    person = person,
                    onShowOverview = actions.onShowOverview,
                    plotModifier =
                        Modifier
                            .focusRequester(biography)
                            .focusProperties { down = favorite }
                            .then(memory.element(BIOGRAPHY)),
                )
            }
        },
        controls = {
            NamedKeys(
                modifier = Modifier.padding(start = PersonPhotoWidth + PhotoGap),
                keys =
                    listOf(
                        ActionKey(
                            icon = R.drawable.personal_ic_favorite,
                            activeIcon = R.drawable.personal_ic_favorite_filled,
                            label = stringResource(R.string.personal_key_favorite),
                            description = stringResource(if (person.favorite) R.string.remove_favorite else R.string.add_favorite),
                            testTag = FAVORITE,
                            active = person.favorite,
                            modifier =
                                Modifier
                                    .focusRequester(favorite)
                                    // The biography is above, but off to the side
                                    .focusProperties { if (hasBiography) up = biography }
                                    .then(memory.element(FAVORITE)),
                            onClick = actions.onFavorite,
                        ),
                    ),
            )
        },
    )
}

/** Name, dates & biography, beside the photo, as long as the commands have the focus */
@Composable
private fun PersonStory(
    person: PersonInfo,
    onShowOverview: () -> Unit,
    plotModifier: Modifier,
) {
    // Its top is the photo's one
    Column(
        Modifier
            .padding(start = PersonPhotoWidth + PhotoGap)
            .height(KeyTop - PersonStoryGap - PhotoTop)
            .testTag("person_text"),
    ) {
        StoryTitle(title = person.name, compact = false)
        val facts = personFacts(person)
        if (facts.isNotEmpty()) {
            DataLine(AnnotatedString(facts.joinToString(DATA_SEPARATOR)), Modifier.padding(top = 10.dp))
        }
        person.overview?.takeIf { it.isNotBlank() }?.let {
            StoryPlot(
                text = it,
                compact = false,
                onClick = onShowOverview,
                lines = BIOGRAPHY_LINES,
                modifier = plotModifier.padding(top = 6.dp).weight(1f, fill = false),
            )
        }
    }
}

private const val BIOGRAPHY_LINES = 3

/** When & where, what is not known is left out */
@Composable
private fun personFacts(person: PersonInfo): List<String> {
    val died = person.deathDate
    return listOfNotNull(
        person.birthDate?.let { born ->
            val age = if (died == null) born.until(LocalDate.now()).years else null
            stringResource(R.string.personal_person_born, formatDate(born)) + years(age)
        },
        person.birthPlace?.takeIf { it.isNotBlank() },
        died?.let {
            stringResource(R.string.personal_person_died, formatDate(it)) + years(person.birthDate?.until(it)?.years)
        },
    )
}

@Composable
private fun years(age: Int?): String = if (age != null) " (${pluralStringResource(R.plurals.years_old, age, age)})" else ""

/** The title at a place of the rows, null for the commands, "More" & what is not loaded yet */
private fun toldAt(
    focused: String,
    movies: DataLoadingState<List<BaseItem?>>,
    series: DataLoadingState<List<Grouped>>,
    discovered: List<DiscoverItem>,
): Told? {
    val index = focused.substringAfter(':', "").toIntOrNull() ?: return null
    return when (focused.substringBefore(':')) {
        MOVIES -> (movies as? DataLoadingState.Success)?.data?.getOrNull(index)?.let { Told.Item(it) }
        SERIES -> (series as? DataLoadingState.Success)?.data?.getOrNull(index)?.let { Told.Item(it.item) }
        DISCOVER -> discovered.getOrNull(index)?.let { Told.Discover(it) }
        else -> null
    }
}

/**
 * Apart, so that the page is not composed again at every move
 *
 * @param arrived coming back, the focus may touch another card before it is where it was
 */
@Composable
private fun FollowTold(
    memory: FocusMemory,
    arrived: () -> Boolean,
    movies: DataLoadingState<List<BaseItem?>>,
    series: DataLoadingState<List<Grouped>>,
    discovered: List<DiscoverItem>,
    onTold: (Told?) -> Unit,
) {
    val told = toldAt(memory.focused, movies, series, discovered)
    val currentOnTold by rememberUpdatedState(onTold)
    // The first one is told at once
    val last = remember { arrayOfNulls<Any>(1) }
    val ready = arrived()
    LaunchedEffect(told?.key, ready) {
        val key = told?.key ?: NOTHING
        if (last[0] == key || (last[0] != null && !ready)) return@LaunchedEffect
        last[0] = key
        currentOnTold(told)
    }
}

/** The story of the focused card */
@Composable
private fun RowStory(
    person: PersonInfo,
    movies: DataLoadingState<List<BaseItem?>>,
    series: DataLoadingState<List<Grouped>>,
    discovered: List<DiscoverItem>,
    focused: String,
    showLogos: Boolean,
    level: StoryLevel,
) {
    val rested = rememberRested(focused)
    when (val told = toldAt(focused, movies, series, discovered)) {
        is Told.Item -> {
            // The episodes they are in, for a series found through them
            val episodes =
                (series as? DataLoadingState.Success)
                    ?.data
                    ?.takeIf { focused.substringBefore(':') == SERIES }
                    ?.firstOrNull { it.item.id == told.item.id }
                    ?.episodes
                    ?.size ?: 0
            val fact = if (episodes > 0) pluralStringResource(R.plurals.personal_episodes, episodes, episodes) else null
            ItemStory(told.item, showLogos, rested, level, fact = fact)
            return
        }

        is Told.Discover -> {
            DiscoverStory(told.item, showLogos, rested, level)
            return
        }

        null -> {}
    }
    Story(title = person.name, compact = true, level = level)
}

/** A row still loading, or which could not be read */
@Composable
private fun messageRow(
    key: String,
    title: String,
    message: String,
): LiftRow =
    LiftRow(key, mediaRowHeight(24.dp, false, LocalDensity.current.fontScale)) {
        Column(Modifier.padding(horizontal = LocalStartMargin.current).testTag("message_$key")) {
            Text(
                text = title,
                color = PlayerTheme.Content,
                fontSize = AppText.Heading,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.height(RedesignTokens.RowTitleHeight),
            )
            Text(text = message, color = PlayerTheme.ContentMuted, fontSize = AppText.Body, maxLines = 1)
        }
    }

/** A row in one of its states, null when there is nothing to show */
@Composable
private fun <T> stateRow(
    key: String,
    title: String,
    state: DataLoadingState<List<T>>,
    loaded: @Composable (List<T>) -> LiftRow,
): LiftRow? =
    when (state) {
        DataLoadingState.Pending,
        DataLoadingState.Loading,
        -> {
            messageRow(key, title, stringResource(R.string.loading))
        }

        is DataLoadingState.Error -> {
            messageRow(key, title, state.localizedMessage)
        }

        is DataLoadingState.Success -> {
            if (state.data.isEmpty()) null else loaded(state.data)
        }
    }

private fun posterShape(item: BaseItem?) =
    CardShape(Cards.height2x3 * (item?.aspectRatio ?: AspectRatios.TALL).coerceAtLeast(AspectRatios.MIN), Cards.height2x3)

@Composable
private fun moviesRow(
    movies: DataLoadingState<List<BaseItem?>>,
    memory: FocusMemory,
    onClick: (BaseItem) -> Unit,
): LiftRow? {
    val name = stringResource(R.string.movies_title)
    return stateRow(MOVIES, name, movies) { items ->
        val height = mediaRowHeight(Cards.height2x3, false, LocalDensity.current.fontScale)
        LiftRow(MOVIES, height, hidesControls = true) {
            // By position: reading every item of a paged list would load all of it
            val positions = remember(items.size) { List(items.size) { it } }
            MediaRow(title = "$name (${items.size})", items = positions, key = { it }) { index, _, modifier ->
                val item = items.getOrNull(index)
                EntryCard(
                    item = item,
                    shape = posterShape(item),
                    onClick = { item?.let(onClick) },
                    onLongClick = {},
                    showOverlay = false,
                    coverOnly = true,
                    modifier = modifier.then(memory.element("$MOVIES:$index")).testTag("card_${MOVIES}_$index"),
                )
            }
        }
    }
}

@Composable
private fun seriesRow(
    series: DataLoadingState<List<Grouped>>,
    memory: FocusMemory,
    onClick: (Grouped) -> Unit,
): LiftRow? {
    val name = stringResource(R.string.tv_shows_title)
    return stateRow(SERIES, name, series) { entries ->
        val height = mediaRowHeight(Cards.height2x3, false, LocalDensity.current.fontScale)
        LiftRow(SERIES, height, hidesControls = true) {
            val count = remember(entries) { entries.count { it.item.type == BaseItemKind.SERIES } }
            MediaRow(title = "$name ($count)", items = entries, key = { it.item.id }) { index, entry, modifier ->
                val item = entry.item
                val episodes = entry.episodes.size
                EntryCard(
                    item = item,
                    // An episode without a series keeps the shape of an episode
                    shape =
                        if (item.type == BaseItemKind.EPISODE) {
                            CardShape(Cards.heightEpisode * (item.aspectRatio ?: AspectRatios.FOUR_THREE), Cards.heightEpisode)
                        } else {
                            posterShape(item)
                        },
                    onClick = { onClick(entry) },
                    onLongClick = {},
                    showOverlay = false,
                    // Read by a screen reader, the line itself is above
                    subtitle = if (episodes > 0) pluralStringResource(R.plurals.personal_episodes, episodes, episodes) else null,
                    coverOnly = true,
                    modifier = modifier.then(memory.element("$SERIES:$index")).testTag("card_${SERIES}_$index"),
                )
            }
        }
    }
}

@Composable
private fun discoverRow(
    items: List<DiscoverItem>,
    viewMore: Boolean,
    memory: FocusMemory,
    actions: PersonActions,
): LiftRow {
    val title = stringResource(R.string.discover)
    // Only the card after the last title has a name under it, and this is the last row
    val height = mediaRowHeight(Cards.height2x3, viewMore, LocalDensity.current.fontScale)
    return LiftRow(DISCOVER, height, hidesControls = true) {
        // Null is the card after the last title
        val entries = remember(items, viewMore) { if (viewMore) items + null else items }
        MediaRow(title = title, items = entries, key = { item -> item?.let { "${it.type}_${it.id}" } ?: "more" }) {
            index,
            item,
            modifier,
            ->
            val tracked = modifier.then(memory.element("$DISCOVER:$index")).testTag("card_${DISCOVER}_$index")
            if (item == null) {
                MoreCard(onClick = actions.onClickViewMore, modifier = tracked)
            } else {
                DiscoverCard(
                    item = item,
                    onClick = { actions.onClickDiscover(item) },
                    modifier = tracked,
                    showLabels = false,
                    describedAlone = true,
                )
            }
        }
    }
}
