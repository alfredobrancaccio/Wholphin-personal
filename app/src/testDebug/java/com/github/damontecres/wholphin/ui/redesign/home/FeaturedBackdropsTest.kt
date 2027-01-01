package com.github.damontecres.wholphin.ui.redesign.home

import com.github.damontecres.wholphin.data.model.BaseItem
import kotlinx.coroutines.runBlocking
import org.jellyfin.sdk.api.client.exception.InvalidStatusException
import org.jellyfin.sdk.model.api.BaseItemDto
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.ImageInfo
import org.jellyfin.sdk.model.api.ImageType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.UUID

/** Which titles have an image wide enough. Only made up data */
class FeaturedBackdropsTest {
    private val names = mutableMapOf<UUID, String>()
    private val asked = mutableListOf<String>()
    private var sizes = BackdropSizes()

    /** The width of each title's image, null if the server does not say */
    private var widths = mapOf<String, Int?>()

    private fun item(name: String): BaseItem {
        val id = UUID.nameUUIDFromBytes(name.toByteArray())
        names[id] = name
        return BaseItem(BaseItemDto(id = id, type = BaseItemKind.MOVIE, name = name, backdropImageTags = listOf("tag$name")), false)
    }

    private fun info(
        name: String,
        width: Int?,
    ) = ImageInfo(imageType = ImageType.BACKDROP, imageIndex = 0, imageTag = "tag$name", width = width, size = 1)

    private fun choose(
        pool: List<BaseItem>,
        count: Int,
        min: Int = 1920,
        images: suspend (String) -> List<ImageInfo> = { listOf(info(it, widths[it])) },
    ): List<String?> =
        runBlocking {
            wideBackdrops(
                minWidth = min,
                known = sizes,
                images = { id ->
                    val name = names.getValue(id)
                    synchronized(asked) { asked += name }
                    images(name)
                },
                keep = { sizes = sizes.with(it) },
            ) { rejected -> pool.filter { it.id !in rejected }.take(count) }.map { it.name }
        }

    private val pool = listOf("A", "B", "C", "D", "E", "F", "G", "H").map(::item)

    @Test
    fun aboveAndBelowTheLeastWidthAndOnlyThoseNeeded() {
        widths = mapOf("A" to 1920, "B" to 1919, "C" to null, "D" to 3840, "E" to 2000)
        assertEquals(listOf("A", "D"), choose(pool, 2))
        assertEquals(listOf("A", "B", "C", "D"), asked.sorted())
    }

    @Test
    fun theSizesKeptAreNotAskedAgain() {
        widths = mapOf("A" to 1920, "B" to 100, "D" to 3840)
        assertEquals(listOf("A", "D"), choose(pool.take(4).filter { it.name != "C" }, 2))
        asked.clear()
        assertEquals(listOf("A", "D"), choose(pool.take(4).filter { it.name != "C" }, 2))
        assertTrue(asked.isEmpty())
        // Another image of the same title is asked for
        val changed = BaseItem(pool[0].data.copy(backdropImageTags = listOf("new")), false)
        choose(listOf(changed), 1)
        assertEquals(listOf("A"), asked)
    }

    @Test
    fun fewTitlesOrNone() {
        widths = mapOf("A" to 100, "B" to 4000, "C" to 100)
        assertEquals(listOf("B"), choose(pool.take(3), 3))
        assertEquals(emptyList<String>(), choose(pool.take(3), 3, min = 5000))
    }

    @Test
    fun noMoreThanTheMostAreAsked() {
        val many = List(200) { item("T$it") }
        widths = many.associate { it.name!! to 100 }
        assertEquals(emptyList<String>(), choose(many, 5))
        assertEquals(BACKDROPS_ASKED_MAX, asked.size)
    }

    @Test(expected = IllegalStateException::class)
    fun aServerWhichDoesNotAnswerIsSaid() {
        choose(pool, 3, images = { error("offline") })
    }

    @Test
    fun oneGoneSinceIsOnlyUnknown() {
        widths = mapOf("B" to 1920)
        val found =
            choose(pool.take(2), 2, images = {
                if (it == "A") throw InvalidStatusException(404)
                listOf(info(it, widths[it]))
            })
        assertEquals(listOf("B"), found)
    }
}
