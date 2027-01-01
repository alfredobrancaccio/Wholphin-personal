@file:UseSerializers(UUIDSerializer::class)

package com.github.damontecres.wholphin.ui.redesign.home

/*
 * The "Dynamic" order of the featured titles: a mix of reasons to show a title, each going round its
 * own titles. Pure functions, the server is asked in [dynamicCandidates]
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

/** The novelties go round the most recent ones, this many at least */
private const val NEW_ROUND = 10

/**
 * @param order the place among those of its kind, for [DynamicKind.FOR_YOU] by how similar it is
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
    val order: Int = 0,
)

/**
 * Each title once with its first reason, those never shown first & then those shown longest ago.
 * Among the never shown, the most recent novelties & the most similar titles first. The novelties are
 * only the most recent ones of all
 *
 * @param shown when each title was last on the Home
 */
internal fun inRotation(
    candidates: List<Candidate>,
    shown: Map<UUID, Long>,
    places: Int,
): List<Candidate> {
    val new = dynamicPlaces(places).getValue(DynamicKind.NEW)
    val recent =
        candidates
            .filter { it.kind == DynamicKind.NEW }
            .sortedByDescending { it.fresh }
            .map { it.item.id }
            .distinct()
            .take(if (new > 3) new * 3 else NEW_ROUND)
            .toSet()
    return candidates
        .filter { it.kind != DynamicKind.NEW || it.item.id in recent }
        .groupBy { it.item.id }
        .values
        .map { same -> same.minBy { it.kind } }
        .sortedWith(
            compareBy<Candidate> { shown[it.item.id] ?: 0L }
                .thenBy { if (it.kind == DynamicKind.NEW) -it.fresh else it.order.toLong() },
        )
}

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
 */
internal fun dynamicPick(
    candidates: List<Candidate>,
    places: Int,
    distribution: FeaturedDistribution,
    totals: Map<UUID?, Int> = emptyMap(),
): List<Candidate> {
    val each =
        candidates
            .groupBy { it.item.id }
            .values
            .map { same -> same.minBy { it.kind } }
    val libraries = each.map { it.library }.distinct()
    val left =
        if (distribution == FeaturedDistribution.NONE) {
            null
        } else {
            val available = libraries.map { library -> each.count { it.library == library } }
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
    own.forEach { (kind, many) -> take(each, kind, many) }
    take(each, DynamicKind.NEW, (places + 1) / 2 - chosen.count { it.kind == DynamicKind.NEW })
    val others = DynamicKind.entries - DynamicKind.NEW
    do {
        val before = chosen.size
        others.forEach { take(each, it, 1) }
    } while (chosen.size > before && chosen.size < places)
    take(each, DynamicKind.NEW, places)
    // A library has nothing else
    take(each, null, places, shared = false)
    return chosen.mixed { it.item.id }
}

private const val REMEMBERED = 2000

/**
 * What was shown to a user of a server
 *
 * @param titles when each one was last on the Home
 * @param about the title seen of the last "Because you watched"
 */
@Serializable
data class ShownTitles(
    val titles: Map<UUID, Long> = emptyMap(),
    val about: String? = null,
) {
    fun shown(
        now: List<DrawnTitle>,
        at: Long,
    ): ShownTitles =
        ShownTitles(
            (titles + now.map { it.id to at })
                .entries
                .sortedByDescending { it.value }
                .take(REMEMBERED)
                .associate { it.toPair() },
            now.firstOrNull { it.kind == DynamicKind.FOR_YOU }?.about ?: about,
        )
}
