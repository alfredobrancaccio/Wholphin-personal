package com.github.damontecres.wholphin.services.personal.together

import io.mockk.every
import io.mockk.mockk
import org.jellyfin.sdk.model.api.MediaSourceInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.UUID

/** Invented data only */
class GroupVersionTest {
    private val item = UUID.randomUUID()

    private fun source(
        id: UUID,
        seconds: Long,
    ) = mockk<MediaSourceInfo> {
        every { this@mockk.id } returns id.toString().replace("-", "")
        every { runTimeTicks } returns seconds * 10_000_000
    }

    private val main = source(item, 6_000)
    private val extended = source(UUID.randomUUID(), 7_000)

    @Test
    fun differentLengthsOpenTheMainOneEvenWhenTheServerPutsAnotherFirst() {
        assertEquals(main, groupSource(item, listOf(main, extended)))
        // Left halfway: the server lists it first
        assertEquals(main, groupSource(item, listOf(extended, main)))
    }

    @Test
    fun theSameLengthOrASingleVersionChangesNothing() {
        assertNull(groupSource(item, listOf(main, source(UUID.randomUUID(), 6_002))))
        assertNull(groupSource(item, listOf(main)))
        assertEquals(5_000_000L, groupStartMs(item, listOf(main), 5_000_000L))
    }

    @Test
    fun withoutTheMainOneTheFirstIsOpened() {
        assertEquals(extended, groupSource(UUID.randomUUID(), listOf(extended, main)))
    }

    @Test
    fun theResumePointCountsOnlyForTheVersionItBelongsTo() {
        val versions = listOf(extended, main)
        assertEquals(1_000_000L, groupStartMs(item, versions, 1_000_000L))
        // Past the end of the main one: saved while watching the longer one
        assertEquals(0L, groupStartMs(item, versions, 6_500_000L))
        assertEquals(0L, groupStartMs(UUID.randomUUID(), versions, 1_000_000L))
    }
}
