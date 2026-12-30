package com.github.damontecres.wholphin.ui.redesign.photos

/*
 * Wholphin-Personal redesign: what the full screen photo shows & what the remote does there. The keys
 * do what they do in the app's slideshow. Commands show only when asked for
 */

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrixColorFilter
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.size.Size
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.data.model.VideoFilter
import com.github.damontecres.wholphin.ui.components.LoadingPage
import com.github.damontecres.wholphin.ui.formatDate
import com.github.damontecres.wholphin.ui.playback.isDirectionalDpad
import com.github.damontecres.wholphin.ui.playback.isDpad
import com.github.damontecres.wholphin.ui.playback.isEnterKey
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import com.github.damontecres.wholphin.ui.redesign.ActionKey
import com.github.damontecres.wholphin.ui.redesign.AppText
import com.github.damontecres.wholphin.ui.redesign.DATA_SEPARATOR
import com.github.damontecres.wholphin.ui.redesign.NamedKeys
import com.github.damontecres.wholphin.ui.redesign.PlayerKeyHeight
import com.github.damontecres.wholphin.ui.redesign.requestFocusUntilTaken
import com.github.damontecres.wholphin.ui.redesign.streamLine
import com.github.damontecres.wholphin.ui.slideshow.ImageLoadingState
import com.github.damontecres.wholphin.ui.slideshow.ImageState
import kotlinx.coroutines.launch
import org.jellyfin.sdk.model.api.MediaType
import timber.log.Timber
import kotlin.math.abs

private const val ZOOM_STEP = .15f
private const val ZOOM_HELD_STEP = .05f
private const val MOST_ZOOM = 5f
private const val PAN_STEP = 30
private const val PAN_LIMIT = .75f
private const val IMAGE_FADE_MS = 750
private const val CONTROLS_IN_MS = 180
private const val CONTROLS_OUT_MS = 220

/** What the page asks of the slideshow */
internal interface PhotoActions {
    /** False at the first one */
    fun previous(): Boolean

    /** False at the last one */
    fun next(): Boolean

    fun start()

    fun stop()

    fun pause()

    fun unpause()

    /** Starts the wait for the next image again */
    fun pulse()

    /** No next image until [pulse] */
    fun hold()

    fun playPauseVideo()

    fun changeFilter(filter: VideoFilter)

    fun saveForImage()

    fun saveForAlbum()
}

/** Where the image is: its zoom, place & turn. None of it is saved */
private class PhotoView(
    zoom: Float = 1f,
    x: Float = 0f,
    y: Float = 0f,
    rotation: Float = 0f,
) {
    var zoom by mutableFloatStateOf(zoom)
    var x by mutableFloatStateOf(x)
    var y by mutableFloatStateOf(y)
    var rotation by mutableFloatStateOf(rotation)

    val zoomed get() = zoom * 100 > 102

    /** Back to the whole image, turned as it is */
    fun unzoom() {
        zoom = 1f
        x = 0f
        y = 0f
    }

    fun reset() {
        unzoom()
        rotation = 0f
    }

    /** As the app: zooming out brings the image back towards the middle */
    fun zoomBy(factor: Float) {
        val wasZoomed = zoomed
        if (factor < 0) {
            val part = factor / (zoom - 1f)
            val towardsX = abs(x * part)
            val towardsY = abs(y * part)
            if (x > 0f) {
                x -= towardsX
            } else if (x < 0f) {
                x += towardsX
            }
            if (y > 0f) {
                y -= towardsY
            } else if (y < 0f) {
                y += towardsY
            }
        }
        zoom = (zoom + factor).coerceIn(1f, MOST_ZOOM)
        if (!wasZoomed) {
            x = 0f
            y = 0f
        }
    }

    companion object {
        val Saver =
            listSaver<PhotoView, Float>(
                save = { listOf(it.zoom, it.x, it.y, it.rotation) },
                restore = { PhotoView(it[0], it[1], it[2], it[3]) },
            )
    }
}

@Composable
internal fun PhotoScreen(
    image: ImageLoadingState,
    position: Int,
    count: Int,
    filter: VideoFilter,
    slideshowEnabled: Boolean,
    canSaveAlbum: Boolean,
    videoPaused: Boolean,
    actions: PhotoActions,
    video: @Composable (ImageState, Modifier) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val screen = LocalWindowInfo.current.containerSize
    val view = rememberSaveable(saver = PhotoView.Saver) { PhotoView() }
    var showControls by rememberSaveable { mutableStateOf(false) }
    var showAdjust by rememberSaveable { mutableStateOf(false) }
    val page = remember { FocusRequester() }
    val firstKey = remember { FocusRequester() }
    val adjustKey = remember { FocusRequester() }
    val scope = rememberCoroutineScope()
    var held by remember { mutableStateOf(false) }

    // The image alone has the remote; asked again each time the commands leave
    LaunchedEffect(showControls) {
        if (!showControls && !showAdjust) requestFocusUntilTaken { page }
    }

    fun pan(
        x: Int,
        y: Int,
    ) {
        val maxX = screen.width * PAN_LIMIT
        val maxY = screen.height * PAN_LIMIT
        with(density) {
            view.x = (view.x + x.dp.toPx()).coerceIn(-maxX, maxX)
            view.y = (view.y + y.dp.toPx()).coerceIn(-maxY, maxY)
        }
    }

    fun toast(text: Int) = Toast.makeText(context, text, Toast.LENGTH_SHORT).show()

    fun onKey(event: KeyEvent): Boolean {
        val shown = showControls || showAdjust
        var result = false
        if (!shown) {
            if (held && event.type == KeyEventType.KeyUp) {
                held = false
                return true
            }
            held = event.nativeKeyEvent.isLongPress || event.nativeKeyEvent.repeatCount > 0
            if (held) {
                when (event.key) {
                    Key.DirectionUp -> view.zoomBy(ZOOM_HELD_STEP)
                    Key.DirectionDown -> view.zoomBy(-ZOOM_HELD_STEP)
                }
                return true
            }
        }
        if (event.type != KeyEventType.KeyUp) return false
        if (!shown && view.zoomed && isDirectionalDpad(event)) {
            when (event.key) {
                Key.DirectionLeft -> pan(PAN_STEP, 0)
                Key.DirectionRight -> pan(-PAN_STEP, 0)
                Key.DirectionUp -> pan(0, PAN_STEP)
                Key.DirectionDown -> pan(0, -PAN_STEP)
            }
            result = true
        } else if (!shown && view.zoomed && event.key == Key.Back) {
            view.unzoom()
            result = true
        } else if (!shown && event.key == Key.DirectionLeft) {
            if (!actions.previous()) toast(R.string.slideshow_at_beginning)
        } else if (!shown && event.key == Key.DirectionRight) {
            if (!actions.next()) toast(R.string.no_more_images)
        } else if (shown && event.key == Key.Back) {
            showControls = false
            actions.unpause()
            result = true
        } else if (!shown && (isDpad(event) || isEnterKey(event))) {
            showControls = true
            actions.pause()
            result = true
        }
        if (result) actions.pulse()
        return result
    }

    val loaded = (image as? ImageLoadingState.Success)?.image
    Box(
        modifier
            .fillMaxSize()
            .background(Color.Black)
            .focusRequester(page)
            .onKeyEvent(::onKey)
            .focusable()
            .testTag("photo_page"),
    ) {
        when (image) {
            ImageLoadingState.Error -> {
                Message(stringResource(R.string.personal_photo_error))
            }

            ImageLoadingState.Loading -> {
                LoadingPage(Modifier.fillMaxSize(), focusEnabled = false)
            }

            is ImageLoadingState.Success -> {
                LaunchedEffect(image.image) { view.reset() }
                val rotation by animateFloatAsState(view.rotation, label = "image_rotation")
                val zoom by animateFloatAsState(view.zoom, label = "image_zoom")
                val x by animateFloatAsState(view.x, label = "image_panX")
                val y by animateFloatAsState(view.y, label = "image_panY")
                Crossfade(
                    targetState = image.image,
                    animationSpec = tween(durationMillis = IMAGE_FADE_MS, easing = LinearEasing),
                    modifier = Modifier.fillMaxSize(),
                ) { shown ->
                    if (shown.image.data.mediaType == MediaType.VIDEO) {
                        video(
                            shown,
                            Modifier
                                .graphicsLayer {
                                    scaleX = zoom
                                    scaleY = zoom
                                    translationX = x
                                    translationY = y
                                }.rotate(rotation),
                        )
                    } else {
                        Photo(
                            image = shown,
                            filter = filter,
                            full = view.zoomed,
                            actions = actions,
                            modifier =
                                Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        scaleX = zoom
                                        scaleY = zoom
                                        translationX = x
                                        translationY = y
                                        transformOrigin =
                                            TransformOrigin(
                                                (screen.width - x) / (screen.width * 2),
                                                (screen.height - y) / (screen.height * 2),
                                            )
                                    }.rotate(rotation),
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            showControls && loaded != null,
            enter = fadeIn(tween(CONTROLS_IN_MS)) + slideInVertically(tween(CONTROLS_IN_MS)) { it / 6 },
            exit = fadeOut(tween(CONTROLS_OUT_MS)) + slideOutVertically(tween(CONTROLS_OUT_MS)) { it / 6 },
            modifier = Modifier.align(Alignment.BottomStart),
        ) {
            if (loaded != null) {
                val isVideo = loaded.image.data.mediaType == MediaType.VIDEO
                LaunchedEffect(Unit) { requestFocusUntilTaken(left = { showAdjust || !showControls }) { firstKey } }
                val slideshow =
                    ActionKey(
                        icon = if (slideshowEnabled) R.drawable.personal_ic_stop else R.drawable.baseline_play_arrow_24,
                        label =
                            stringResource(
                                if (slideshowEnabled) R.string.personal_key_slideshow_stop else R.string.personal_key_slideshow,
                            ),
                        testTag = "photo_slideshow",
                        modifier = Modifier.focusRequester(firstKey),
                        onClick = {
                            if (slideshowEnabled) {
                                actions.stop()
                            } else {
                                showControls = false
                                actions.start()
                            }
                        },
                    )
                val others =
                    if (isVideo) {
                        listOf(
                            ActionKey(
                                icon = if (videoPaused) R.drawable.baseline_play_arrow_24 else R.drawable.baseline_pause_24,
                                label =
                                    stringResource(
                                        if (videoPaused) R.string.personal_key_video_resume else R.string.personal_key_video_pause,
                                    ),
                                testTag = "photo_video",
                                onClick = actions::playPauseVideo,
                            ),
                        )
                    } else {
                        listOf(
                            key("rotate_left", R.drawable.personal_ic_rotate_left, R.string.personal_key_rotate_left) {
                                view.rotation -= 90
                            },
                            key("rotate_right", R.drawable.personal_ic_rotate_right, R.string.personal_key_rotate_right) {
                                view.rotation += 90
                            },
                            key("zoom_in", R.drawable.personal_ic_zoom_in, R.string.personal_key_zoom_in) {
                                view.zoomBy(ZOOM_STEP)
                            },
                            key("zoom_out", R.drawable.personal_ic_zoom_out, R.string.personal_key_zoom_out) {
                                view.zoomBy(-ZOOM_STEP)
                            },
                            key("reset", R.drawable.personal_ic_fit, R.string.reset) { view.reset() },
                            ActionKey(
                                icon = R.drawable.personal_ic_adjust,
                                label = stringResource(R.string.personal_key_adjust),
                                testTag = "photo_adjust",
                                modifier = Modifier.focusRequester(adjustKey),
                                open = showAdjust,
                                onClick = { showAdjust = true },
                            ),
                        )
                    }
                PhotoControls(loaded, position, count, listOf(slideshow) + others)
            }
        }

        if (showAdjust) {
            PhotoAdjustPanel(
                filter = filter,
                canSaveAlbum = canSaveAlbum,
                onChange = actions::changeFilter,
                onSaveImage = actions::saveForImage,
                onSaveAlbum = actions::saveForAlbum,
                onBack = {
                    showAdjust = false
                    showControls = true
                    scope.launch { requestFocusUntilTaken { adjustKey } }
                },
                modifier =
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = PlayerTheme.TopPadding, end = PlayerTheme.ScreenPadding),
            )
        }
    }
}

@Composable
private fun key(
    tag: String,
    icon: Int,
    name: Int,
    onClick: () -> Unit,
) = ActionKey(icon = icon, label = stringResource(name), testTag = "photo_$tag", onClick = onClick)

@Composable
private fun Message(text: String) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(text = text, color = PlayerTheme.Content, fontSize = AppText.Body, lineHeight = AppText.BodyLine)
    }
}

/**
 * The image at the size of the screen. The file at its own size is read only while it is zoomed, over
 * the other one, & is not kept in memory
 */
@Composable
private fun Photo(
    image: ImageState,
    filter: VideoFilter,
    full: Boolean,
    actions: PhotoActions,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val colors: ColorFilter? =
        remember(image.id, filter) { if (filter.hasImageFilter()) ColorMatrixColorFilter(filter.colorMatrix) else null }
    var failed by remember(image.id) { mutableStateOf(false) }
    Box(modifier) {
        AsyncImage(
            model = remember(image.url) { ImageRequest.Builder(context).data(image.url).build() },
            contentDescription = null,
            contentScale = ContentScale.Fit,
            colorFilter = colors,
            // A slow image is not skipped
            onLoading = { actions.hold() },
            onSuccess = { actions.pulse() },
            onError = {
                Timber.e(it.result.throwable, "Error loading image %s", image.id)
                failed = true
                actions.pulse()
            },
            modifier = Modifier.fillMaxSize().testTag("photo_image"),
        )
        if (full && !failed) {
            AsyncImage(
                model =
                    remember(image.url) {
                        ImageRequest
                            .Builder(context)
                            .data(image.url)
                            .size(Size.ORIGINAL)
                            .memoryCachePolicy(CachePolicy.DISABLED)
                            .build()
                    },
                contentDescription = null,
                contentScale = ContentScale.Fit,
                colorFilter = colors,
                modifier = Modifier.fillMaxSize().testTag("photo_full"),
            )
        }
        if (failed) Message(stringResource(R.string.personal_photo_error))
    }
}

/** Date, place in the album & size; for a video how long & what it is made of */
@Composable
private fun photoData(
    image: ImageState,
    position: Int,
    count: Int,
): String {
    val data = image.image.data
    val resources = LocalContext.current.resources
    val isVideo = data.mediaType == MediaType.VIDEO
    val date = data.premiereDate?.let { formatDate(it.toLocalDate()) } ?: data.productionYear?.toString()
    val width = data.width
    val height = data.height
    return listOfNotNull(
        if (isVideo) {
            image.image.ui.quickDetails.basic.text
                .takeIf { it.isNotBlank() }
        } else {
            date
        },
        stringResource(R.string.personal_photo_position, position + 1, count),
        if (isVideo) {
            streamLine(resources, image.chosenStreams)
        } else if (width != null && height != null) {
            "$width\u00d7$height"
        } else {
            null
        },
    ).joinToString(DATA_SEPARATOR)
}

@Composable
private fun PhotoControls(
    image: ImageState,
    position: Int,
    count: Int,
    keys: List<ActionKey>,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    0f to Color.Transparent,
                    .45f to PlayerTheme.Stage.copy(alpha = .6f),
                    1f to PlayerTheme.Stage.copy(alpha = .94f),
                ),
            ).padding(horizontal = PlayerTheme.ScreenPadding)
            .padding(top = 64.dp, bottom = PlayerTheme.BottomPadding),
    ) {
        Column(Modifier.widthIn(max = 600.dp)) {
            image.image.title?.let {
                Text(
                    text = it,
                    color = PlayerTheme.Content,
                    fontSize = 20.sp,
                    lineHeight = 26.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = photoData(image, position, count),
                color = PlayerTheme.ContentMuted,
                fontSize = AppText.Note,
                lineHeight = AppText.NoteLine,
                modifier = Modifier.padding(top = 2.dp).testTag("photo_data"),
            )
            image.image.data.overview?.takeIf { it.isNotBlank() }?.let {
                Text(
                    text = it,
                    color = PlayerTheme.Content,
                    fontSize = AppText.Note,
                    lineHeight = AppText.NoteLine,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
        NamedKeys(keys, height = PlayerKeyHeight, modifier = Modifier.padding(top = 10.dp))
    }
}
