package com.github.damontecres.wholphin.ui.redesign

import com.github.damontecres.wholphin.data.ChosenStreams
import com.github.damontecres.wholphin.data.ExtrasItem
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.data.model.DiscoverItem
import com.github.damontecres.wholphin.data.model.Person
import com.github.damontecres.wholphin.data.model.Trailer
import com.github.damontecres.wholphin.util.DataLoadingState
import org.jellyfin.sdk.model.api.PersonKind
import java.util.UUID

/**
 * Where the page puts the episode row, and whether the focus goes there. [id] tells a new request
 * apart from the one already done
 */
data class SeriesEntry(
    val id: Int,
    val episode: Int,
    val focus: Boolean,
)

/** People on their way, here, or which could not be read */
sealed interface CastContent {
    data object Loading : CastContent

    data class Loaded(
        val people: List<Person>,
    ) : CastContent

    data object Failed : CastContent
}

/** The people of one season or one episode: never shown for another */
data class PeopleOf(
    val id: UUID,
    val content: CastContent,
)

/** The content if it is of [id], otherwise still loading */
internal fun PeopleOf?.of(id: UUID?): CastContent = this?.takeIf { it.id == id }?.content ?: CastContent.Loading

data class SeriesPageState(
    val loading: DataLoadingState<BaseItem> = DataLoadingState.Pending,
    val seasons: List<BaseItem?> = emptyList(),
    /** The chosen season, in [seasons] */
    val season: Int = 0,
    /** The episodes of the chosen season, empty places while [episodesLoading]: never another's */
    val episodes: List<BaseItem?> = emptyList(),
    val episodesSeason: UUID? = null,
    val episodesFailed: Boolean = false,
    val episodesLoading: Boolean = false,
    val entry: SeriesEntry? = null,
    /** What "Resume" plays, null until known or if there is nothing */
    val nextUp: BaseItem? = null,
    val canDelete: Boolean = false,
    val trailers: List<Trailer> = emptyList(),
    val seriesExtras: List<ExtrasItem> = emptyList(),
    val seasonExtras: List<ExtrasItem> = emptyList(),
    val seriesPeople: CastContent = CastContent.Loading,
    val seasonPeople: PeopleOf? = null,
    val episodePeople: PeopleOf? = null,
    /** The tracks of an episode, by its id */
    val chosenStreams: Pair<UUID, ChosenStreams?>? = null,
    val collections: List<BaseItem> = emptyList(),
    val similar: List<BaseItem> = emptyList(),
    val discovered: List<DiscoverItem> = emptyList(),
    /** The same series on Seerr */
    val discoverSeries: DiscoverItem? = null,
) {
    val series: BaseItem? = (loading as? DataLoadingState.Success<BaseItem>)?.data

    /** Extras of the series and of the chosen season, each once */
    val extras: List<ExtrasItem>
        get() =
            (seriesExtras + seasonExtras).distinctBy {
                when (it) {
                    is ExtrasItem.Single -> it.item.id
                    is ExtrasItem.Group -> it.items.map { item -> item.id }
                }
            }
}

/**
 * The people of the chosen season
 *
 * @param season null when they are the ones of the whole series: the season has none
 */
data class SeasonCast(
    val season: BaseItem?,
    val content: CastContent,
)

fun SeriesPageState.seasonCast(): SeasonCast {
    val item = seasons.getOrNull(season)
    val id = item?.id ?: episodesSeason
    // A series without seasons
    if (id == null && !episodesLoading) return SeasonCast(null, seriesPeople)
    val own = seasonPeople.of(id)
    val none = own is CastContent.Failed || (own is CastContent.Loaded && own.people.isEmpty())
    return if (none) SeasonCast(null, seriesPeople) else SeasonCast(item, own)
}

private val actorKinds = setOf(PersonKind.ACTOR, PersonKind.GUEST_STAR, PersonKind.UNKNOWN)

/** Actors, guests, then who directed & wrote it, then everyone else */
private fun place(person: Person) =
    when (person.type) {
        PersonKind.ACTOR -> 0
        PersonKind.GUEST_STAR -> 1
        PersonKind.DIRECTOR -> 2
        PersonKind.WRITER -> 3
        else -> 4
    }

/**
 * Each person once, in the place of the first thing they did, with all their roles below the name
 *
 * @param kindName the name of a role which is not the one of an actor
 */
fun orderedCast(
    people: List<Person>,
    kindName: (Person) -> String?,
): List<Person> =
    people
        .groupBy { it.id }
        .values
        .sortedBy { roles -> roles.minOf(::place) }
        .map { all ->
            val roles = all.sortedBy(::place)
            val character = roles.firstOrNull { it.type in actorKinds && !it.role.isNullOrBlank() }?.role
            val jobs = roles.filter { it.type != PersonKind.ACTOR && it.type != PersonKind.UNKNOWN }.mapNotNull(kindName)
            val role = (listOfNotNull(character) + jobs).filter { it.isNotBlank() }.distinct().joinToString(" · ")
            roles.first().copy(role = role.takeIf { it.isNotEmpty() })
        }
