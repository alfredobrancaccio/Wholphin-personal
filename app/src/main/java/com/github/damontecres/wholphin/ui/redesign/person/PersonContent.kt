package com.github.damontecres.wholphin.ui.redesign.person

/*
 * Wholphin-Personal redesign: the person page, without its data source. The data, the order of the
 * rows & what they do are the ones of PersonPage.kt
 */

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
import com.github.damontecres.wholphin.ui.redesign.ActionKeys
import com.github.damontecres.wholphin.ui.redesign.DiscoverStory
import com.github.damontecres.wholphin.ui.redesign.FocusMemory
import com.github.damontecres.wholphin.ui.redesign.ItemStory
import com.github.damontecres.wholphin.ui.redesign.LiftLayout
import com.github.damontecres.wholphin.ui.redesign.LiftRow
import com.github.damontecres.wholphin.ui.redesign.LocalStartMargin
import com.github.damontecres.wholphin.ui.redesign.MediaRow
import com.github.damontecres.wholphin.ui.redesign.RedesignTokens
import com.github.damontecres.wholphin.ui.redesign.Story
import com.github.damontecres.wholphin.ui.redesign.StoryGap
import com.github.damontecres.wholphin.ui.redesign.StoryLevel
import com.github.damontecres.wholphin.ui.redesign.StoryPlot
import com.github.damontecres.wholphin.ui.redesign.StoryTitle
import com.github.damontecres.wholphin.ui.redesign.mediaRowHeight
import com.github.damontecres.wholphin.ui.redesign.rememberFocusMemory
import com.github.damontecres.wholphin.ui.redesign.rememberRested
import com.github.damontecres.wholphin.ui.redesign.search.CardShape
import com.github.damontecres.wholphin.ui.redesign.search.DiscoverCard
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
)

internal val PersonPhotoWidth = 180.dp
internal val PersonPhotoHeight = 270.dp
private val PhotoGap = 28.dp

// LiftLayout puts the commands under the story: here they are moved up a little, so that the label of
// a key keeps clear of the first row, and to the right of the photo, which is as high as the two
private val KeyLift = 12.dp
private val KeyTop = RedesignTokens.ControlsTop - KeyLift
private val PhotoTop = KeyTop + PlayerTheme.CapsuleHeight - PersonPhotoHeight
private val KeyGapAbove = 12.dp
private val PersonTextHeight = KeyTop - KeyGapAbove - PhotoTop

private const val FAVORITE = "favorite"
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
    LaunchedEffect(Unit) {
        if (!memory.restoreFocus()) favorite.tryRequestFocus()
    }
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
        modifier = modifier,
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
            ActionKeys(
                modifier = Modifier.offset(y = -KeyLift).padding(start = PersonPhotoWidth + PhotoGap),
                keys =
                    listOf(
                        ActionKey(
                            icon = R.drawable.personal_ic_favorite,
                            activeIcon = R.drawable.personal_ic_favorite_filled,
                            label = stringResource(if (person.favorite) R.string.remove_favorite else R.string.add_favorite),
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

/** Name, biography & dates, beside the photo, as long as the commands have the focus */
@Composable
private fun PersonStory(
    person: PersonInfo,
    onShowOverview: () -> Unit,
    plotModifier: Modifier,
) {
    // Its top is the photo's one
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier =
            Modifier
                .padding(start = PersonPhotoWidth + PhotoGap, bottom = RedesignTokens.ControlsTop - StoryGap - KeyTop + KeyGapAbove)
                .height(PersonTextHeight)
                .testTag("person_text"),
    ) {
        StoryTitle(title = person.name, compact = false)
        person.overview?.takeIf { it.isNotBlank() }?.let {
            StoryPlot(
                text = it,
                compact = false,
                onClick = onShowOverview,
                modifier = plotModifier.weight(1f, fill = false),
            )
        }
        person.birthDate?.let { born ->
            val age = if (person.deathDate == null) born.until(LocalDate.now()).years else null
            DetailLine(stringResource(R.string.born) + ": ${formatDate(born)}" + years(age))
        }
        person.birthPlace?.takeIf { it.isNotBlank() }?.let {
            DetailLine(stringResource(R.string.birthplace) + ": $it")
        }
        person.deathDate?.let { died ->
            val age = person.birthDate?.until(died)?.years
            DetailLine(stringResource(R.string.died) + ": ${formatDate(died)}" + years(age))
        }
    }
}

@Composable
private fun years(age: Int?): String = if (age != null) " (${pluralStringResource(R.plurals.years_old, age, age)})" else ""

@Composable
private fun DetailLine(text: String) {
    Text(
        text = text,
        color = PlayerTheme.Content,
        fontSize = PlayerTheme.BodySize,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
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
    val row = focused.substringBefore(':')
    val index = focused.substringAfter(':', "").toIntOrNull()
    val rested = rememberRested(focused)
    if (index != null) {
        when (row) {
            MOVIES -> {
                (movies as? DataLoadingState.Success)?.data?.getOrNull(index)?.let {
                    ItemStory(it, showLogos, rested, level)
                    return
                }
            }

            SERIES -> {
                (series as? DataLoadingState.Success)?.data?.getOrNull(index)?.let {
                    ItemStory(it.item, showLogos, rested, level)
                    return
                }
            }

            DISCOVER -> {
                discovered.getOrNull(index)?.let {
                    DiscoverStory(it, showLogos, rested, level)
                    return
                }
            }
        }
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
                fontSize = PlayerTheme.TitleSize,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.height(RedesignTokens.RowTitleHeight),
            )
            Text(text = message, color = PlayerTheme.ContentMuted, fontSize = PlayerTheme.BodySize, maxLines = 1)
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
        val height = mediaRowHeight(Cards.height2x3, true, LocalDensity.current.fontScale)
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
        val height = mediaRowHeight(Cards.height2x3, true, LocalDensity.current.fontScale)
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
                    subtitle = if (episodes > 0) pluralStringResource(R.plurals.personal_episodes, episodes, episodes) else null,
                    showOverlay = false,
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
    val height = mediaRowHeight(Cards.height2x3, true, LocalDensity.current.fontScale)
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
                DiscoverCard(item = item, onClick = { actions.onClickDiscover(item) }, modifier = tracked)
            }
        }
    }
}
