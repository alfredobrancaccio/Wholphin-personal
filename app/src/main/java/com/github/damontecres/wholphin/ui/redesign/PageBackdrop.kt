package com.github.damontecres.wholphin.ui.redesign

/*
 * Wholphin-Personal redesign: the image behind Home, movies & series. It fills the screen and stays
 * until the next one is ready, then the two cross. There are never more than two, at the screen's size
 */

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.graphics.ColorUtils
import androidx.palette.graphics.Palette
import androidx.tv.material3.MaterialTheme
import coil3.BitmapImage
import coil3.imageLoader
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.size.Scale
import com.github.damontecres.wholphin.preferences.BackdropStyle
import com.github.damontecres.wholphin.services.BackdropService
import com.github.damontecres.wholphin.services.BackdropWanted
import com.github.damontecres.wholphin.ui.nav.Destination
import com.github.damontecres.wholphin.ui.redesign.dialogs.keepsOwnWindows
import com.github.damontecres.wholphin.ui.redesign.menu.isDetailsPage
import com.github.damontecres.wholphin.util.WholphinDispatchers
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.roundToInt

/** How long a title must stay before its image is asked for: none for those passed by */
internal const val BACKDROP_REST_MS = 200L

private const val HIDE_MS = 280

/** How long at most it gives way to the images of the cards */
private const val CARDS_WAIT_MS = 500L

/** An image ready to be drawn, with the color to darken it with */
internal class BackdropImage(
    val itemId: String,
    val bitmap: ImageBitmap,
    val veil: Color = Veil,
)

/** The image shown and, while they cross, the one before it */
@Stable
class PageBackdropState internal constructor() {
    internal var current by mutableStateOf<BackdropImage?>(null)
        private set
    internal var previous by mutableStateOf<BackdropImage?>(null)
        private set
    internal val fade = Animatable(1f)
    private var fading: Job? = null

    /** What the pages darken the image with, it changes together with the image */
    val veil: Color
        get() = lerp(previous?.veil ?: Veil, current?.veil ?: Veil, fade.value)

    /** Follows what is wanted, one image at a time: a newer title takes the place of the one on its way */
    internal suspend fun follow(
        wanted: Flow<BackdropWanted?>,
        scope: CoroutineScope,
        load: suspend (BackdropWanted) -> BackdropImage?,
    ) {
        wanted.collectLatest { next ->
            if (next?.itemId == current?.itemId) return@collectLatest
            // The first one is not waited for
            if (current != null) delay(BACKDROP_REST_MS)
            // A third image is not even decoded while two are crossing
            fading?.join()
            show(next?.let { load(it) }, scope)
        }
    }

    private suspend fun show(
        image: BackdropImage?,
        scope: CoroutineScope,
    ) {
        if (image == null && current == null) return
        // Whole or not at all, even if another title is wanted right now
        withContext(NonCancellable) {
            fade.snapTo(0f)
            previous = current
            current = image
            fading =
                scope.launch {
                    fade.animateTo(1f, tween(Motion.IMAGE_MS))
                    previous = null
                }
        }
    }

    /** Nothing is kept behind a page which does not show it, the player above all */
    internal fun drop() {
        fading?.cancel()
        fading = null
        previous = null
        current = null
    }
}

/** Null where there is no backdrop, as in the tests of a single page */
val LocalPageBackdrop = staticCompositionLocalOf<PageBackdropState?> { null }

/**
 * @param visible whether the page on screen is one which shows it
 */
@Composable
fun PageBackdrop(
    service: BackdropService,
    style: BackdropStyle,
    visible: Boolean,
    state: PageBackdropState,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val screen = LocalWindowInfo.current.containerSize
    val scope = rememberCoroutineScope()
    val shown = visible && style != BackdropStyle.BACKDROP_NONE
    val alpha by animateFloatAsState(if (shown) 1f else 0f, tween(HIDE_MS), label = "backdrop") {
        if (it == 0f) state.drop()
    }
    DisposableEffect(service, visible) {
        service.fullScreen.value = visible
        onDispose { service.fullScreen.value = false }
    }
    if (shown) {
        LaunchedEffect(service, state, style, screen) {
            val colored = style != BackdropStyle.BACKDROP_IMAGE_ONLY
            state.follow(service.wanted, scope) { loadBackdrop(context, it, screen, colored) }
        }
    }
    PageBackdropImages(state, modifier.graphicsLayer { this.alpha = alpha })
}

@Composable
internal fun PageBackdropImages(
    state: PageBackdropState,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier.fillMaxSize().testTag("page_backdrop")) {
        val fade = state.fade.value
        state.previous?.let { drawCover(it.bitmap, if (state.current == null) 1f - fade else 1f) }
        state.current?.let { drawCover(it.bitmap, fade) }
    }
}

/** Filling the screen, cut at the bottom if it is taller: faces are at the top */
private fun DrawScope.drawCover(
    image: ImageBitmap,
    alpha: Float,
) {
    if (image.width == 0 || image.height == 0 || alpha == 0f) return
    val scale = max(size.width / image.width, size.height / image.height)
    val part = IntSize((size.width / scale).roundToInt(), (size.height / scale).roundToInt())
    drawImage(
        image = image,
        srcOffset = IntOffset(((image.width - part.width) / 2).coerceAtLeast(0), 0),
        srcSize = part,
        dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
        alpha = alpha,
        filterQuality = FilterQuality.Low,
    )
}

/** At the screen's size, never kept in the memory cache: the two on screen are all there is */
private suspend fun loadBackdrop(
    context: Context,
    wanted: BackdropWanted,
    screen: IntSize,
    colored: Boolean,
): BackdropImage? =
    withContext(WholphinDispatchers.IO) {
        val url = wanted.url(screen.width, screen.height)
        if (url.isNullOrBlank()) return@withContext null
        ImageQueue.afterCards(CARDS_WAIT_MS)
        val request =
            ImageRequest
                .Builder(context)
                .data(url)
                .size(screen.width, screen.height)
                .scale(Scale.FILL)
                .memoryCachePolicy(CachePolicy.DISABLED)
                // Its colors cannot be read from a hardware bitmap
                .allowHardware(!colored)
                .build()
        val image = (context.imageLoader.execute(request) as? SuccessResult)?.image ?: return@withContext null
        val bitmap = (image as? BitmapImage)?.bitmap ?: return@withContext null
        BackdropImage(wanted.itemId, bitmap.asImageBitmap(), if (colored) veilColor(bitmap) else Veil)
    }

/** The veil with a hint of the image's color, always as dark */
internal fun veilColor(bitmap: Bitmap): Color {
    val palette = Palette.from(bitmap).generate()
    val swatch = palette.darkVibrantSwatch ?: palette.darkMutedSwatch ?: palette.mutedSwatch ?: return Veil
    val hsl = FloatArray(3)
    ColorUtils.colorToHSL(swatch.rgb, hsl)
    hsl[1] = hsl[1].coerceAtMost(VEIL_SATURATION)
    hsl[2] = VEIL_LIGHTNESS
    return Color(ColorUtils.HSLToColor(hsl))
}

private const val VEIL_SATURATION = .45f
private const val VEIL_LIGHTNESS = .055f

/** How a page darkens the image: more at the start and at the bottom, where the text is */
class PageVeil(
    internal val side: List<Pair<Float, Float>>,
    internal val bottom: List<Pair<Float, Float>>,
) {
    companion object {
        val Home =
            PageVeil(
                side = listOf(0f to .85f, .32f to .6f, .66f to 0f),
                bottom = listOf(0f to .95f, .24f to .7f, .56f to 0f),
            )
        val Movie =
            PageVeil(
                side = listOf(0f to .88f, .44f to .75f, .84f to 0f),
                bottom = listOf(0f to .95f, .2f to .75f, .34f to .55f, .6f to 0f),
            )
        val Series =
            PageVeil(
                side = listOf(0f to .88f, .44f to .75f, .84f to 0f),
                bottom = listOf(0f to .95f, .3f to .75f, .56f to .5f, .84f to 0f),
            )
    }
}

/** Darkens what is behind with [veil], in the color of the image. Without images there is nothing to darken */
@Composable
fun Modifier.pageVeil(veil: PageVeil): Modifier {
    val state = LocalPageBackdrop.current ?: return this
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    return drawWithCache {
        val color = state.veil

        fun stops(list: List<Pair<Float, Float>>) = list.map { (at, alpha) -> at to color.copy(alpha = alpha) }
        val side = stops(veil.side)
        val across =
            if (rtl) {
                Brush.horizontalGradient(*side.reversed().map { (at, it) -> 1f - at to it }.toTypedArray())
            } else {
                Brush.horizontalGradient(*side.toTypedArray())
            }
        val up = Brush.verticalGradient(*stops(veil.bottom).reversed().map { (at, it) -> 1f - at to it }.toTypedArray())
        onDrawBehind {
            if (state.current != null || state.previous != null) {
                drawRect(across)
                drawRect(up)
            }
        }
    }
}

/**
 * What is behind every page. In the new interface: the image where the page has one, the plain
 * background or, for the pages still to be redesigned, [original]
 */
@Composable
fun AppBackground(
    newInterface: Boolean,
    destination: Destination?,
    service: BackdropService,
    style: BackdropStyle,
    state: PageBackdropState,
    original: @Composable () -> Unit,
) {
    if (!newInterface) {
        original()
        return
    }
    NewLook {
        val visible = destination != null && isDetailsPage(destination)
        if (destination?.keepsOwnWindows() == true) {
            OriginalLook { PlainBackground(original) }
        } else {
            PlainBackground { if (!visible) original() }
        }
        PageBackdrop(service, style, visible, state)
    }
}

@Composable
private fun PlainBackground(content: @Composable () -> Unit) {
    val background = MaterialTheme.colorScheme.background
    Box(Modifier.fillMaxSize().drawBehind { drawRect(background) }) { content() }
}

/** The look of one page: the player has always the new one, the others only with the new interface */
@Composable
fun EntryLook(
    destination: Destination,
    newInterface: Boolean,
    state: PageBackdropState,
    content: @Composable () -> Unit,
) {
    if (newInterface || destination is Destination.Playback || destination is Destination.PlaybackList) {
        NewLook { CompositionLocalProvider(LocalPageBackdrop provides state, content = content) }
    } else {
        content()
    }
}
