package com.github.damontecres.wholphin.ui.util

import androidx.test.core.app.ApplicationProvider
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.preferences.AppPreferences
import com.github.damontecres.wholphin.services.blurredImageUrl
import org.jellyfin.sdk.model.api.BaseItemDto
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.UserItemDataDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE, sdk = [30], qualifiers = "it")
class SpoilersTest {
    private val resources = ApplicationProvider.getApplicationContext<android.content.Context>().resources
    private val spoilers = Spoilers(hidden = true, titlesToo = true)

    private fun item(
        type: BaseItemKind = BaseItemKind.EPISODE,
        played: Boolean? = false,
        position: Long = 0,
        number: Int? = 4,
    ) = BaseItem(
        BaseItemDto(
            id = UUID(1, 1),
            type = type,
            name = "Il finale",
            overview = "Muore",
            indexNumber = number,
            userData =
                played?.let {
                    UserItemDataDto(
                        playbackPositionTicks = position,
                        playCount = 0,
                        isFavorite = false,
                        lastPlayedDate = null,
                        played = it,
                        key = "",
                        itemId = UUID(1, 1),
                    )
                },
        ),
    )

    @Test
    fun onlyEpisodesNotSeen() {
        assertTrue(spoilers.hides(item()))
        assertTrue(spoilers.hides(item(position = 100)))
        assertTrue(spoilers.hides(item(played = null)))
        assertFalse(spoilers.hides(item(played = true)))
        assertFalse(spoilers.hides(item(BaseItemKind.MOVIE)))
        assertFalse(spoilers.hides(item(BaseItemKind.SERIES)))
        assertFalse(Spoilers().hides(item()))
        assertFalse(Spoilers(titlesToo = true).hidesTitle(item()))
    }

    @Test
    fun whatIsShown() {
        val shown = spoilers.display(item(), resources)
        assertEquals("Episodio 4", shown.name)
        assertNull(shown.data.overview)
        assertEquals("Episodio", spoilers.display(item(number = null), resources).name)
        assertEquals("Il finale", Spoilers(hidden = true).display(item(), resources).name)
        val off = item()
        assertSame(off, Spoilers().display(off, resources))
    }

    @Test
    fun savedPreferencesWithoutThemAreOff() {
        assertEquals(Spoilers(), Spoilers.of(AppPreferences.getDefaultInstance()))
    }

    @Test
    fun onlyTheImageOfTheItemIsBlurred() {
        val id = UUID(1, 1)
        val own = "http://server/Items/$id/Images/Primary?fillHeight=600&quality=96"
        assertEquals("http://server/Items/$id/Images/Primary?quality=96&fillHeight=180&blur=20", blurredImageUrl(own, id))
        val series = "http://server/Items/${UUID(2, 2)}/Images/Primary?quality=96"
        assertEquals(series, blurredImageUrl(series, id))
    }
}
