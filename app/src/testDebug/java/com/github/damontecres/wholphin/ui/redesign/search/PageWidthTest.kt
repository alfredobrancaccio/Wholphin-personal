package com.github.damontecres.wholphin.ui.redesign.search

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.unit.dp
import com.github.damontecres.wholphin.ui.nav.Destination
import com.github.damontecres.wholphin.ui.redesign.menu.pagePadding
import org.jellyfin.sdk.model.api.BaseItemKind
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.UUID

class PageWidthTest {
    @Test
    fun searchAndPeopleHaveTheWholeScreen() {
        val none = PaddingValues(0.dp)
        assertEquals(none, pagePadding(Destination.Search()))
        assertEquals(none, pagePadding(Destination.MediaItem(UUID.randomUUID(), BaseItemKind.PERSON)))
    }
}
