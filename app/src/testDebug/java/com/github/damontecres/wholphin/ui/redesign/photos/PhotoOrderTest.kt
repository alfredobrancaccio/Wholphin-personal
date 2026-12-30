package com.github.damontecres.wholphin.ui.redesign.photos

import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.data.model.GetItemsFilter
import com.github.damontecres.wholphin.ui.components.CollectionFolderState
import com.github.damontecres.wholphin.ui.components.ViewOptionsWide
import com.github.damontecres.wholphin.ui.data.SortAndDirection
import com.github.damontecres.wholphin.ui.nav.Destination
import com.github.damontecres.wholphin.util.DataLoadingState
import com.github.damontecres.wholphin.util.LoadingState
import kotlinx.coroutines.test.runTest
import org.jellyfin.sdk.model.api.BaseItemDto
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.ItemSortBy
import org.jellyfin.sdk.model.api.SortOrder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.UUID
import kotlin.random.Random

class PhotoOrderTest {
    private fun id(n: Long) = UUID(0, n)

    private suspend fun locate(
        ids: List<UUID>,
        from: Int,
        id: UUID,
    ) = locatePhoto(ids.size, from, id) { ids[it] }

    @Test
    fun thePhotoIsFoundBeforeItsPlaceInTheGrid() =
        runTest {
            // The grid had two albums before the photos: place 4 there is 2 here
            val photos = (10L..19L).map(::id)
            assertEquals(2, locate(photos, 4, id(12)))
            assertEquals(0, locate(photos, 0, id(10)))
            assertEquals(9, locate(photos, 40, id(19)))
        }

    @Test
    fun anUnknownPlaceSearchesAll() =
        runTest {
            val photos = (10L..19L).map(::id)
            assertEquals(7, locate(photos, -1, id(17)))
            assertNull(locate(photos, -1, id(3)))
            assertNull(locate(emptyList(), 0, id(3)))
        }

    @Test
    fun theShuffleHasEveryPlaceOnce() {
        val order = shuffledOrder(200, Random(4))
        assertEquals((0 until 200).toList(), order.sorted())
        assertTrue(order.toList() != (0 until 200).toList())
        assertEquals(0, shuffledOrder(0).size)
    }

    private fun item(
        type: BaseItemKind,
        n: Long,
    ) = BaseItem(BaseItemDto(id = id(n), type = type, name = "x"))

    private fun destinations(type: BaseItemKind) =
        PhotoDestinations(id(1), recursive = false) {
            CollectionFolderState(
                item = DataLoadingState.Success(item(type, 1)),
                items = DataLoadingState.Success(emptyList()),
                backgroundLoading = LoadingState.Success,
                sortAndDirection = SortAndDirection(ItemSortBy.SORT_NAME, SortOrder.ASCENDING),
                viewOptions = ViewOptionsWide,
                filter = GetItemsFilter(),
            )
        }

    @Test
    fun aPhotoOpensOnItself() {
        val shown = destinations(BaseItemKind.PHOTO_ALBUM).open(5, item(BaseItemKind.PHOTO, 9)) as Destination.Slideshow
        assertEquals(id(9), shown.startId)
        assertEquals(5, shown.index)
        assertEquals(false, shown.startSlideshow)
    }

    @Test
    fun anAlbumPlaysFromItsFirstPhoto() {
        val shown = destinations(BaseItemKind.PHOTO_ALBUM).play(5, item(BaseItemKind.PHOTO_ALBUM, 9)) as Destination.Slideshow
        assertEquals(id(9), shown.parentId)
        assertEquals(0, shown.index)
    }

    @Test
    fun shuffleMixesAnAlbum() {
        val shown = destinations(BaseItemKind.PHOTO_ALBUM).playAll(true) as Destination.Slideshow
        assertTrue(shown.shuffle && shown.startSlideshow && shown.recursive)
        assertTrue(destinations(BaseItemKind.COLLECTION_FOLDER).playAll(true) is Destination.PlaybackList)
    }
}
