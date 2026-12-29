package com.github.damontecres.wholphin.ui.redesign.home

/*
 * How the places of the featured titles are shared between the libraries. Pure functions
 */

import java.util.UUID
import kotlin.random.Random

/**
 * What a library may show
 *
 * @param items its titles, the first ones first
 * @param total how many it could show, which may be more than [items]
 */
internal data class Pool<T>(
    val items: List<T>,
    val total: Int = items.size,
)

/**
 * The places each library gets. A library which has too few titles leaves its places to the others
 *
 * @param available how many titles each one can give
 * @param totals how large each one is
 */
internal fun featuredShares(
    available: List<Int>,
    totals: List<Int>,
    places: Int,
    proportional: Boolean,
): List<Int> {
    val shares = MutableList(available.size) { 0 }
    var left = places

    fun give(at: Int) {
        shares[at]++
        left--
    }

    /** One each, in turn */
    fun inTurn() {
        var given = true
        while (left > 0 && given) {
            given = false
            for (at in available.indices) {
                if (left > 0 && shares[at] < available[at]) {
                    give(at)
                    given = true
                }
            }
        }
    }
    if (!proportional) {
        inTurn()
        return shares
    }
    // One for each first
    available.indices.forEach { if (left > 0 && available[it] > 0) give(it) }
    // Then the rest by size, again for what a full library leaves
    while (left > 0) {
        val open = available.indices.filter { shares[it] < available[it] }
        if (open.isEmpty()) break
        val size = open.sumOf { maxOf(totals[it], 1).toLong() }
        val due = open.associateWith { left * maxOf(totals[it], 1).toDouble() / size }
        val before = left
        open.forEach { at -> repeat(minOf(due.getValue(at).toInt(), available[at] - shares[at])) { give(at) } }
        if (left == before) {
            // Less than a whole place for each: the largest parts take one
            open.sortedByDescending { due.getValue(it) }.forEach { if (left > 0 && shares[it] < available[it]) give(it) }
        }
    }
    return shares
}

/**
 * The titles of the libraries, each as many as its share. In turn, or mixed so that a small library is
 * not always the last one: the same titles come out in the same order
 */
internal fun <T> featuredShared(
    pools: List<Pool<T>>,
    places: Int,
    proportional: Boolean,
    id: (T) -> UUID,
): List<T> {
    val seen = mutableSetOf<UUID>()
    val items = pools.map { pool -> pool.items.filter { seen.add(id(it)) } }
    val shares = featuredShares(items.map { it.size }, pools.map { it.total }, places, proportional)
    val chosen = items.mapIndexed { at, list -> list.take(shares[at]) }
    val inTurn =
        (0 until (chosen.maxOfOrNull { it.size } ?: 0)).flatMap { at -> chosen.mapNotNull { it.getOrNull(at) } }
    return if (proportional) inTurn.mixed(id) else inTurn
}

/** Shuffled, the same way for the same titles */
internal fun <T> List<T>.mixed(id: (T) -> UUID): List<T> = shuffled(Random(sumOf { id(it).leastSignificantBits }))
