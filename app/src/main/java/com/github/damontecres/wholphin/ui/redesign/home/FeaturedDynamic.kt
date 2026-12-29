@file:UseSerializers(UUIDSerializer::class)

package com.github.damontecres.wholphin.ui.redesign.home

/*
 * The "Dynamic" order of the featured titles: a mix of reasons to show a title, & a rest for those
 * shown often & never opened. Pure functions, the server is asked in [dynamicCandidates]
 */

import com.github.damontecres.wholphin.data.model.BaseItem
import kotlinx.serialization.Serializable
import kotlinx.serialization.UseSerializers
import org.jellyfin.sdk.model.serializer.UUIDSerializer
import java.util.UUID

/** Why a title is there, the first one which holds is its own */
@Serializable
enum class DynamicKind { FOLLOWED, NEW, FOR_YOU, REDISCOVER, SURPRISE }

/** The places of each kind out of six */
private val weights =
    mapOf(
        DynamicKind.FOLLOWED to 1,
        DynamicKind.NEW to 2,
        DynamicKind.FOR_YOU to 1,
        DynamicKind.REDISCOVER to 1,
        DynamicKind.SURPRISE to 1,
    )

/**
 * @param about the title seen, for [DynamicKind.FOR_YOU]
 * @param fresh when what is new in it was added
 * @param episodes the new ones, for [DynamicKind.FOLLOWED]
 */
internal data class Candidate(
    val item: BaseItem,
    val library: UUID?,
    val kind: DynamicKind,
    val about: String? = null,
    val fresh: Long = 0,
    val newSeason: Boolean = false,
    val episodes: List<UUID> = emptyList(),
)

/** How many places each kind has, in proportion */
internal fun dynamicPlaces(places: Int): Map<DynamicKind, Int> {
    val total = weights.values.sum()
    val whole = weights.mapValues { places * it.value / total }.toMutableMap()
    weights.keys
        .sortedByDescending { places * weights.getValue(it) % total }
        .take(places - whole.values.sum())
        .forEach { whole[it] = whole.getValue(it) + 1 }
    return whole
}

/**
 * The titles to show. The libraries share the places first, then the kinds. A kind without titles
 * leaves its places to the others, new titles first & up to half of all of them
 *
 * @param totals how many titles each library has
 * @param resting those not to show, unless no other is left
 */
internal fun dynamicPick(
    candidates: List<Candidate>,
    places: Int,
    distribution: FeaturedDistribution,
    totals: Map<UUID?, Int> = emptyMap(),
    resting: Set<UUID> = emptySet(),
): List<Candidate> {
    val each =
        candidates
            .groupBy { it.item.id }
            .values
            .map { same -> same.minBy { it.kind } }
    val awake = each.filter { it.item.id !in resting }
    val libraries = awake.map { it.library }.distinct()
    val left =
        if (distribution == FeaturedDistribution.NONE) {
            null
        } else {
            val available = libraries.map { library -> awake.count { it.library == library } }
            val shares =
                featuredShares(
                    available,
                    libraries.mapIndexed { at, library -> totals[library] ?: available[at] },
                    places,
                    distribution == FeaturedDistribution.PROPORTIONAL,
                )
            libraries.zip(shares).toMap().toMutableMap()
        }
    val chosen = mutableListOf<Candidate>()
    val taken = mutableSetOf<UUID>()

    fun take(
        from: List<Candidate>,
        kind: DynamicKind?,
        many: Int,
        shared: Boolean = true,
    ): Int {
        var got = 0
        for (candidate in from) {
            if (got >= many || chosen.size >= places) break
            if (kind != null && candidate.kind != kind) continue
            if (candidate.item.id in taken) continue
            val room = left?.get(candidate.library)
            if (shared && left != null && (room == null || room <= 0)) continue
            if (room != null) left[candidate.library] = room - 1
            chosen.add(candidate)
            taken.add(candidate.item.id)
            got++
        }
        return got
    }
    val own = dynamicPlaces(places)
    own.forEach { (kind, many) -> take(awake, kind, many) }
    take(awake, DynamicKind.NEW, (places + 1) / 2 - chosen.count { it.kind == DynamicKind.NEW })
    val others = DynamicKind.entries - DynamicKind.NEW
    do {
        val before = chosen.size
        others.forEach { take(awake, it, 1) }
    } while (chosen.size > before && chosen.size < places)
    take(awake, DynamicKind.NEW, places)
    // A library has nothing else, then those resting
    take(awake, null, places, shared = false)
    take(each, null, places, shared = false)
    return chosen.mixed { it.item.id }
}

private const val DAYS_BEFORE_REST = 3
private const val REST_DAYS = 21
private const val REMEMBERED = 200

/**
 * @param days those on which it was shown, without being opened
 * @param restUntil the day it may come back, 0 if it is not resting
 */
@Serializable
data class ShownTitle(
    val days: List<Long> = emptyList(),
    val restUntil: Long = 0,
    val fresh: Long = 0,
    val last: Long = 0,
)

/** What was shown to a user of a server. Days are epoch days */
@Serializable
data class ShownTitles(
    val titles: Map<UUID, ShownTitle> = emptyMap(),
) {
    /** Those which rest today: something new in one of them ends its rest */
    internal fun resting(
        candidates: List<Candidate>,
        today: Long,
    ): Set<UUID> =
        candidates
            .filter { candidate ->
                titles[candidate.item.id]?.let { it.restUntil > today && candidate.fresh <= it.fresh } == true
            }.map { it.item.id }
            .toSet()

    /** After showing [now], each title with when it got something new */
    fun shown(
        now: List<Pair<UUID, Long>>,
        today: Long,
    ): ShownTitles {
        val new = titles.toMutableMap()
        now.forEach { (id, fresh) ->
            val before = new[id]?.takeIf { fresh <= it.fresh } ?: ShownTitle(fresh = fresh)
            new[id] =
                if (before.restUntil > today) {
                    before.copy(last = today)
                } else {
                    val days = (before.days + today).distinct()
                    if (days.size >= DAYS_BEFORE_REST) {
                        ShownTitle(restUntil = today + REST_DAYS, fresh = before.fresh, last = today)
                    } else {
                        before.copy(days = days, restUntil = 0, last = today)
                    }
                }
        }
        return ShownTitles(
            new.entries
                .sortedByDescending { it.value.last }
                .take(REMEMBERED)
                .associate { it.toPair() },
        )
    }

    fun opened(id: UUID) = ShownTitles(titles - id)
}
