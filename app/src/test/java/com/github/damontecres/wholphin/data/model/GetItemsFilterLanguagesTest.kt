package com.github.damontecres.wholphin.data.model

import kotlinx.serialization.json.Json
import org.jellyfin.sdk.model.api.request.GetItemsRequest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GetItemsFilterLanguagesTest {
    @Test
    fun `A filter saved before has no languages`() {
        val saved = Json.decodeFromString<GetItemsFilter>("""{"played":true}""")
        assertNull(saved.audioLanguages)
        assertNull(saved.subtitleLanguages)
        assertNull(saved.applyTo(GetItemsRequest()).audioLanguages)
    }

    @Test
    fun `The request has the chosen languages`() {
        val filter = GetItemsFilter(audioLanguages = listOf("it", "ita"), subtitleLanguages = listOf("eng"))
        val request = filter.applyTo(GetItemsRequest())
        // Wholphin-Personal: also the other ways to write them
        assertTrue(request.audioLanguages!!.containsAll(listOf("it", "ita", "Italian")))
        assertTrue(request.subtitleLanguages!!.containsAll(listOf("eng", "en", "English")))
        // Kept when saved, and merged with what a page starts from
        assertEquals(filter, Json.decodeFromString<GetItemsFilter>(Json.encodeToString(filter)))
        assertEquals(listOf("eng"), GetItemsFilter().merge(filter).subtitleLanguages)
    }
}
