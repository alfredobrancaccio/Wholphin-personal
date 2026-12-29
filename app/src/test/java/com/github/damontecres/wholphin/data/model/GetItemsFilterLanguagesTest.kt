package com.github.damontecres.wholphin.data.model

import kotlinx.serialization.json.Json
import org.jellyfin.sdk.model.api.request.GetItemsRequest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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
        assertEquals(listOf("it", "ita"), request.audioLanguages?.toList())
        assertEquals(listOf("eng"), request.subtitleLanguages?.toList())
        // Kept when saved, and merged with what a page starts from
        assertEquals(filter, Json.decodeFromString<GetItemsFilter>(Json.encodeToString(filter)))
        assertEquals(listOf("eng"), GetItemsFilter().merge(filter).subtitleLanguages)
    }
}
