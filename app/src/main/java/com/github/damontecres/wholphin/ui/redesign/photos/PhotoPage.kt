package com.github.damontecres.wholphin.ui.redesign.photos

/*
 * Wholphin-Personal redesign: the photo or video full screen. It is the app's slideshow view model
 */

import com.github.damontecres.wholphin.ui.redesign.NEW_INTERFACE
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.compose.PlayerSurface
import androidx.media3.ui.compose.SURFACE_TYPE_SURFACE_VIEW
import androidx.media3.ui.compose.modifiers.resizeWithContentScale
import androidx.media3.ui.compose.state.rememberPlayPauseButtonState
import androidx.media3.ui.compose.state.rememberPresentationState
import com.github.damontecres.wholphin.data.model.VideoFilter
import com.github.damontecres.wholphin.preferences.UserPreferences
import com.github.damontecres.wholphin.ui.components.ErrorMessage
import com.github.damontecres.wholphin.ui.components.LoadingPage
import com.github.damontecres.wholphin.ui.nav.Destination
import com.github.damontecres.wholphin.ui.redesign.TakesFocus
import com.github.damontecres.wholphin.ui.slideshow.ImageState
import com.github.damontecres.wholphin.ui.slideshow.SlideshowPage
import com.github.damontecres.wholphin.ui.slideshow.SlideshowViewModel
import com.github.damontecres.wholphin.util.LoadingState

/** The new page with "New interface" on, the app's one otherwise */
@Composable
fun PhotoSlideshow(
    preferences: UserPreferences,
    destination: Destination.Slideshow,
    modifier: Modifier = Modifier,
) {
    if (NEW_INTERFACE) {
        PhotoPage(destination, modifier)
    } else {
        SlideshowPage(slideshow = destination)
    }
}

@OptIn(UnstableApi::class)
@Composable
fun PhotoPage(
    destination: Destination.Slideshow,
    modifier: Modifier = Modifier,
    viewModel: SlideshowViewModel =
        hiltViewModel<SlideshowViewModel, SlideshowViewModel.Factory>(
            creationCallback = { it.create(destination) },
        ),
) {
    val state by viewModel.state.collectAsState()
    when (val st = state.loading) {
        is LoadingState.Error -> {
            TakesFocus { ErrorMessage(st, modifier.fillMaxSize().then(it)) }
        }

        LoadingState.Loading,
        LoadingState.Pending,
        -> {
            LoadingPage(modifier.fillMaxSize())
        }

        LoadingState.Success -> {
            val filter by viewModel.imageFilter.collectAsState()
            val active by viewModel.slideshowActive.collectAsState(false)
            val player = viewModel.player
            val playPause = rememberPlayPauseButtonState(player)
            LaunchedEffect(active) {
                player.repeatMode = if (state.enabled) Player.REPEAT_MODE_OFF else Player.REPEAT_MODE_ONE
            }
            PhotoScreen(
                image = state.imageLoading,
                position = state.position,
                count = state.items.size,
                filter = filter,
                slideshowEnabled = state.enabled,
                canSaveAlbum = destination.parentId != null,
                videoPaused = playPause.showPlay,
                actions =
                    object : PhotoActions {
                        override fun previous() = viewModel.previousImage()

                        override fun next() = viewModel.nextImage()

                        override fun start() = viewModel.startSlideshow()

                        override fun stop() = viewModel.stopSlideshow()

                        override fun pause() = viewModel.pauseSlideshow()

                        override fun unpause() = viewModel.unpauseSlideshow()

                        override fun pulse() {
                            viewModel.pulseSlideshow()
                        }

                        override fun hold() {
                            viewModel.pulseSlideshow(Long.MAX_VALUE)
                        }

                        override fun playPauseVideo() = playPause.onClick()

                        override fun changeFilter(filter: VideoFilter) = viewModel.updateImageFilter(filter)

                        override fun saveForImage() = viewModel.saveImageFilter()

                        override fun saveForAlbum() = viewModel.saveGalleryFilter()
                    },
                video = { image, transform -> PhotoVideo(viewModel, image, state.enabled, transform) },
                modifier = modifier,
            )
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun PhotoVideo(
    viewModel: SlideshowViewModel,
    image: ImageState,
    slideshowEnabled: Boolean,
    transform: Modifier,
) {
    val player = viewModel.player
    val presentation = rememberPresentationState(player)
    LaunchedEffect(image.id) {
        player.setMediaItem(MediaItem.Builder().setUri(image.url).build())
        player.repeatMode = if (slideshowEnabled) Player.REPEAT_MODE_OFF else Player.REPEAT_MODE_ONE
        player.prepare()
        player.play()
        viewModel.pulseSlideshow(Long.MAX_VALUE)
    }
    LifecycleStartEffect(Unit) {
        onStopOrDispose { player.stop() }
    }
    PlayerSurface(
        player = player,
        surfaceType = SURFACE_TYPE_SURFACE_VIEW,
        modifier =
            Modifier
                .resizeWithContentScale(ContentScale.Fit, presentation.videoSizeDp)
                .fillMaxSize()
                .then(transform),
    )
    if (presentation.coverSurface) {
        Box(Modifier.fillMaxSize().background(Color.Black))
    }
}
