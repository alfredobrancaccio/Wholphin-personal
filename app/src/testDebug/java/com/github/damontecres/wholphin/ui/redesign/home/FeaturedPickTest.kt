package com.github.damontecres.wholphin.ui.redesign.home

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.UUID

/** How the places are shared between the libraries */
class FeaturedPickTest {
    private fun library(
        name: String,
        titles: Int,
        total: Int = titles,
    ) = Pool(List(minOf(titles, 10)) { "$name$it" }, total)

    private fun shared(
        vararg pools: Pool<String>,
        places: Int = 6,
        proportional: Boolean = false,
    ) = featuredShared(pools.toList(), places, proportional) { UUID.nameUUIDFromBytes(it.toByteArray()) }

    private fun List<String>.of(name: String) = count { it.startsWith(name) }

    @Test
    fun oneLibraryTakesAllItCan() {
        assertEquals(listOf("F0", "F1", "F2", "F3", "F4", "F5"), shared(library("F", 10)))
        assertEquals(6, shared(library("F", 10, total = 900), proportional = true).size)
        assertEquals(listOf("F0", "F1"), shared(library("F", 2)))
        assertEquals(emptyList<String>(), shared())
    }

    @Test
    fun inTurnWithTwo() {
        assertEquals(listOf("F0", "S0", "F1", "S1", "F2", "S2"), shared(library("F", 10), library("S", 10)))
    }

    @Test
    fun byTheirSizeWithAtLeastOneEach() {
        val chosen = shared(library("F", 10, total = 3000), library("S", 10, total = 10), proportional = true)
        assertEquals(5, chosen.of("F"))
        assertEquals(1, chosen.of("S"))
        // The same titles, the same order
        assertEquals(chosen, shared(library("F", 10, total = 3000), library("S", 10, total = 10), proportional = true))
        assertEquals(listOf(3, 3), featuredShares(listOf(10, 10), listOf(500, 500), 6, true))
    }

    @Test
    fun whatALibraryLacksGoesToTheOthers() {
        assertEquals(listOf(5, 1), featuredShares(listOf(10, 1), listOf(10, 1), 6, false))
        assertEquals(listOf(2, 4), featuredShares(listOf(2, 10), listOf(3000, 10), 6, true))
        assertEquals(listOf(0, 6), featuredShares(listOf(0, 10), listOf(0, 10), 6, true))
    }

    @Test
    fun moreLibrariesThanPlacesTakeTurns() {
        val libraries = List(8) { library("L$it-", 3, total = 100 - it) }.toTypedArray()
        listOf(false, true).forEach { proportional ->
            val chosen = shared(*libraries, proportional = proportional)
            assertEquals(6, chosen.map { it.substringBefore('-') }.distinct().size)
        }
    }
}
