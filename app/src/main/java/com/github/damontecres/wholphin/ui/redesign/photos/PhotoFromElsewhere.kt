package com.github.damontecres.wholphin.ui.redesign.photos

/*
 * Wholphin-Personal: a photo opened from the home, the search, the favorites or "Go to". It opens in
 * the slideshow of its folder
 */

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.github.damontecres.wholphin.data.model.CollectionFolderFilter
import com.github.damontecres.wholphin.ui.components.ErrorMessage
import com.github.damontecres.wholphin.ui.components.LoadingPage
import com.github.damontecres.wholphin.ui.data.SortAndDirection
import com.github.damontecres.wholphin.ui.launchIO
import com.github.damontecres.wholphin.ui.nav.Destination
import com.github.damontecres.wholphin.ui.redesign.TakesFocus
import com.github.damontecres.wholphin.util.DataLoadingState
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import org.jellyfin.sdk.api.client.ApiClient
import org.jellyfin.sdk.api.client.extensions.libraryApi
import org.jellyfin.sdk.model.api.ItemSortBy
import org.jellyfin.sdk.model.api.SortOrder
import timber.log.Timber
import java.util.UUID

/** The slideshow of the folder of [photoId], starting from it */
internal fun slideshowOf(
    photoId: UUID,
    folderId: UUID?,
) = Destination.Slideshow(
    parentId = folderId,
    // Its place is not known
    index = -1,
    filter = CollectionFolderFilter(),
    sortAndDirection = SortAndDirection(ItemSortBy.SORT_NAME, SortOrder.ASCENDING),
    recursive = false,
    startSlideshow = false,
    startId = photoId,
)

@HiltViewModel(assistedFactory = PhotoFolderViewModel.Factory::class)
class PhotoFolderViewModel
    @AssistedInject
    constructor(
        private val api: ApiClient,
        @Assisted private val photoId: UUID,
    ) : ViewModel() {
        @AssistedFactory
        interface Factory {
            fun create(photoId: UUID): PhotoFolderViewModel
        }

        internal val destination = MutableStateFlow<DataLoadingState<Destination.Slideshow>>(DataLoadingState.Loading)

        init {
            viewModelScope.launchIO {
                destination.value =
                    try {
                        val photo = api.libraryApi.getItem(photoId).content
                        DataLoadingState.Success(slideshowOf(photoId, photo.parentId))
                    } catch (ex: Exception) {
                        Timber.e(ex, "Could not find the folder of photo %s", photoId)
                        DataLoadingState.Error(ex)
                    }
            }
        }
    }

@Composable
fun PhotoFromElsewhere(
    photoId: UUID,
    modifier: Modifier = Modifier,
    viewModel: PhotoFolderViewModel =
        hiltViewModel<PhotoFolderViewModel, PhotoFolderViewModel.Factory>(
            key = "photo_$photoId",
            creationCallback = { it.create(photoId) },
        ),
) {
    val state by viewModel.destination.collectAsState()
    when (val st = state) {
        is DataLoadingState.Success -> PhotoPage(st.data, modifier)
        is DataLoadingState.Error -> TakesFocus { ErrorMessage(st, modifier.fillMaxSize().then(it)) }
        else -> LoadingPage(modifier.fillMaxSize())
    }
}
