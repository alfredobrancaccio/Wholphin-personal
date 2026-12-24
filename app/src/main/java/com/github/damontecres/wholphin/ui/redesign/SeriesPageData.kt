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

/** The people of one episode */
data class EpisodePeople(
    val episode: UUID,
    val people: List<Person>,
)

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
    val seriesPeople: List<Person> = emptyList(),
    /** Null until a season has answered: the series' cast is not shown in the meantime */
    val seasonPeople: List<Person>? = null,
    val episodePeople: EpisodePeople? = null,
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

/** How many actors of the season come first in the people row */
internal const val MAIN_CAST = 4

private val actorKinds = setOf(PersonKind.ACTOR, PersonKind.GUEST_STAR, PersonKind.UNKNOWN)

/**
 * The people row of a series: the main actors of the season, or of the series if the season has none,
 * then everyone of the chosen episode. Each person once, with all their roles below the name
 *
 * @param episodeLabel such as `S2 E6`, said next to what someone did in that episode only
 * @param kindName the name of a role which is not the one of an actor
 */
fun seriesCast(
    seasonPeople: List<Person>,
    seriesPeople: List<Person>,
    episodePeople: List<Person>,
    episodeLabel: String?,
    kindName: (Person) -> String?,
): List<Person> {
    val main =
        seasonPeople
            .ifEmpty { seriesPeople }
            .filter { it.type == PersonKind.ACTOR }
            .distinctBy { it.id }
            .take(MAIN_CAST)
    val inEpisode = episodePeople.groupBy { it.id }

    fun jobs(roles: List<Person>) =
        roles
            .filter { it.type != PersonKind.ACTOR && it.type != PersonKind.UNKNOWN }
            .mapNotNull(kindName)
            .distinct()
            .joinToString(", ")
            .takeIf { it.isNotEmpty() }

    fun character(roles: List<Person>) = roles.firstOrNull { it.type in actorKinds && !it.role.isNullOrBlank() }?.role

    fun joined(vararg parts: String?) = parts.filterNot { it.isNullOrBlank() }.joinToString(" · ").takeIf { it.isNotEmpty() }

    val mainIds = main.map { it.id }.toSet()
    val first =
        main.map { person ->
            val jobs = inEpisode[person.id]?.let { jobs(it) }
            if (jobs == null) person else person.copy(role = joined(person.role, jobs, episodeLabel))
        }
    val others =
        inEpisode
            .filterKeys { it !in mainIds }
            .values
            // Actors, then guests, then the crew
            .sortedBy { roles ->
                when {
                    roles.any { it.type == PersonKind.ACTOR } -> 0
                    roles.any { it.type == PersonKind.GUEST_STAR } -> 1
                    else -> 2
                }
            }.map { roles ->
                val jobs = jobs(roles)
                val character = character(roles).takeIf { roles.any { it.type == PersonKind.ACTOR } || jobs == null }
                roles.first().copy(role = joined(character, jobs, episodeLabel.takeIf { jobs != null }))
            }
    return first + others
}
