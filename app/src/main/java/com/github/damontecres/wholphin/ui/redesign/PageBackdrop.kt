package com.github.damontecres.wholphin.ui.redesign

/*
 * Wholphin-Personal redesign: the image behind Home, movies & series. It fills the screen. As soon as
 * the focus goes to another title it fades into its own colors, which stay until the next image is
 * ready: never the image of another title, never the plain background. There are never more than two
 * images, at the screen's size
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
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
import androidx.core.graphics.scale
import androidx.palette.graphics.Palette
import androidx.tv.material3.MaterialTheme
import coil3.BitmapImage
import coil3.imageLoader
import coil3.network.httpHeaders
import coil3.request.CachePolicy
import coil3.request.ErrorResult
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.size.Scale
import com.github.damontecres.wholphin.preferences.BackdropStyle
import com.github.damontecres.wholphin.services.BackdropService
import com.github.damontecres.wholphin.services.BackdropWanted
import com.github.damontecres.wholphin.ui.nav.Destination
import com.github.damontecres.wholphin.ui.redesign.dialogs.keepsOwnWindows
import com.github.damontecres.wholphin.ui.redesign.menu.hasBackdrop
import com.github.damontecres.wholphin.util.WholphinDispatchers
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber
import kotlin.math.max
import kotlin.math.roundToInt

/** How long a title must stay before its image is asked for: none for those passed by */
internal const val BACKDROP_REST_MS = 200L

private const val HIDE_MS = 280

/** How long at most it gives way to the images of the cards */
private const val CARDS_WAIT_MS = 500L

/** An image ready to be drawn, with its colors & the one to darken it with */
internal class BackdropImage(
    val itemId: String,
    val bitmap: ImageBitmap,
    val veil: Color = Veil,
    val colors: ImageBitmap = bitmap,
)

/** What is left of an image without it: a few pixels, drawn as large as the screen */
internal class BackdropColors(
    val bitmap: ImageBitmap,
    val veil: Color,
)

/** An image coming in or fading away */
@Stable
internal class BackdropLayer(
    val image: BackdropImage,
) {
    val alpha = Animatable(0f)

    /** Where [alpha] is going */
    var goal = 0f
    var fading: Job? = null
}

/** The colors & the images over them, the last one on top */
@Stable
class PageBackdropState internal constructor() {
    internal val layers = mutableStateListOf<BackdropLayer>()

    internal var colors by mutableStateOf<BackdropColors?>(null)
        private set
    internal var colorsBefore by mutableStateOf<BackdropColors?>(null)
        private set

    /** From the colors before to these ones */
    internal var mix by mutableStateOf(Animatable(1f))
        private set

    internal val isEmpty: Boolean get() = layers.isEmpty() && colors == null && colorsBefore == null

    /** What the pages darken the image with, it changes together with the colors */
    val veil: Color
        get() = lerp(colorsBefore?.veil ?: Veil, colors?.veil ?: Veil, mix.value)

    /** Follows what is wanted, one image at a time: a newer title takes the place of the one on its way */
    internal suspend fun follow(
        wanted: Flow<BackdropWanted?>,
        scope: CoroutineScope,
        load: suspend (BackdropWanted) -> BackdropImage?,
    ) {
        wanted.collectLatest { next ->
            val last = layers.lastOrNull()
            if (last != null && last.image.itemId == next?.itemId) {
                // Still wanted, or wanted again before it had gone
                if (last.goal != 1f) fade(last, 1f, scope)
                return@collectLatest
            }
            layers.filter { it.goal != 0f }.forEach { fade(it, 0f, scope) }
            if (next == null) {
                mixTo(null, scope)
                return@collectLatest
            }
            // The first one is not waited for
            if (colors != null) {
                delay(BACKDROP_REST_MS)
                PageScroll.allStill()
            }
            // A third image is not even decoded while there are two
            while (layers.size > 1) layers.first().fading?.join() ?: break
            // Without one of its own the colors stay
            val image = load(next) ?: return@collectLatest
            if (!next.colorsOnly) {
                val layer = BackdropLayer(image)
                layers += layer
                fade(layer, 1f, scope)
            }
            mixTo(BackdropColors(image.colors, image.veil), scope)
        }
    }

    private fun fade(
        layer: BackdropLayer,
        to: Float,
        scope: CoroutineScope,
    ) {
        layer.goal = to
        layer.fading?.cancel()
        layer.fading =
            scope.launch {
                layer.alpha.animateTo(to, tween(if (to == 0f) Motion.MOVE_MS else Motion.IMAGE_MS))
                if (to == 0f) layers -= layer
            }
    }

    private fun mixTo(
        next: BackdropColors?,
        scope: CoroutineScope,
    ) {
        if (next == null && colors == null) return
        colorsBefore = colors
        colors = next
        val change = Animatable(0f)
        mix = change
        scope.launch {
            change.animateTo(1f, tween(Motion.IMAGE_MS))
            if (mix === change) colorsBefore = null
        }
    }

    /** Nothing is kept behind a page which does not show it, the player above all */
    internal fun drop() {
        layers.forEach { it.fading?.cancel() }
        layers.clear()
        colors = null
        colorsBefore = null
    }
}

/** Takes away the image behind the page, for a page which shows none of its cards' ones */
val LocalClearBackdrop = staticCompositionLocalOf<() -> Unit> { {} }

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
        // Under an image which is all there nothing is seen
        if (state.layers.none { it.alpha.value == 1f }) {
            val mix = state.mix.value
            state.colorsBefore?.let { drawCover(it.bitmap, if (state.colors == null) 1f - mix else 1f) }
            state.colors?.let { drawCover(it.bitmap, mix) }
        }
        state.layers.forEach { drawCover(it.image.bitmap, it.alpha.value) }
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
        if (wanted.colorsOnly && !colored) return@withContext null
        if (url.isNullOrBlank()) {
            // The server says there is none, or not in the data of the page
            Timber.i("No backdrop: id=%s", wanted.itemId)
            return@withContext null
        }
        ImageQueue.afterCards(CARDS_WAIT_MS)
        askBackdrop(wanted.itemId, screen.width, screen.height) { attempt ->
            val request =
                ImageRequest
                    .Builder(context)
                    .data(url)
                    .size(screen.width, screen.height)
                    .scale(Scale.FILL)
                    .memoryCachePolicy(CachePolicy.DISABLED)
                    // What was kept may be what cannot be decoded
                    .diskCachePolicy(if (attempt == 0) CachePolicy.ENABLED else CachePolicy.WRITE_ONLY)
                    .httpHeaders(PatientHeaders)
                    // Its colors cannot be read from a hardware bitmap
                    .allowHardware(false)
                    .build()
            val result = context.imageLoader.execute(request)
            val bitmap = ((result as? SuccessResult)?.image as? BitmapImage)?.bitmap
            if (bitmap == null) {
                BackdropAnswer(failure = BackdropFailure((result as? ErrorResult)?.throwable))
            } else {
                BackdropAnswer(
                    BackdropImage(
                        itemId = wanted.itemId,
                        bitmap = bitmap.asImageBitmap(),
                        veil = if (colored) veilColor(bitmap) else Veil,
                        colors = imageColors(bitmap).asImageBitmap(),
                    ),
                )
            }
        }
    }

/**
 * The colors of an image, each more or less where it is: so few pixels that no shape is left, then
 * larger again a step at a time, so that they blend. Neither black nor dazzling
 */
internal fun imageColors(bitmap: Bitmap): Bitmap {
    var small =
        bitmap
            .scale(
                COLORS_WIDTH * 8,
                COLORS_HEIGHT * 8,
            ).scale(COLORS_WIDTH * 2, COLORS_HEIGHT * 2)
            .scale(COLORS_WIDTH, COLORS_HEIGHT)
    val hsl = FloatArray(3)
    val pixels = IntArray(COLORS_WIDTH * COLORS_HEIGHT)
    small.getPixels(pixels, 0, COLORS_WIDTH, 0, 0, COLORS_WIDTH, COLORS_HEIGHT)
    pixels.indices.forEach {
        ColorUtils.colorToHSL(pixels[it], hsl)
        hsl[2] = hsl[2].coerceIn(COLORS_DARKEST, COLORS_LIGHTEST)
        pixels[it] = ColorUtils.HSLToColor(hsl)
    }
    small = Bitmap.createBitmap(pixels, COLORS_WIDTH, COLORS_HEIGHT, Bitmap.Config.ARGB_8888)
    repeat(COLORS_STEPS) { small = small.scale(small.width * 2, small.height * 2) }
    return small
}

private const val COLORS_WIDTH = 8
private const val COLORS_HEIGHT = 5
private const val COLORS_STEPS = 4
private const val COLORS_DARKEST = .13f
private const val COLORS_LIGHTEST = .4f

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
        /** Behind a page full of cards: only a hint of the image is left */
        val Page =
            PageVeil(
                side = listOf(0f to .84f, 1f to .78f),
                bottom = listOf(0f to .6f, 1f to 0f),
            )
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
fun Modifier.pageVeil(
    veil: PageVeil,
    /** How far the darkening of the start goes, 1 as usual: read only while drawing */
    reach: () -> Float = { 1f },
): Modifier {
    val state = LocalPageBackdrop.current ?: return this
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    // With a theme of its own the page is darkened with it, otherwise with the image's color
    val page = LocalPageColors.current
    return drawWithCache {
        val color = if (page.neutral) state.veil else page.veil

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
            if (!state.isEmpty) {
                scale(reach(), 1f, pivot = Offset(if (rtl) size.width else 0f, 0f)) { drawRect(across) }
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
        val visible = destination != null && hasBackdrop(destination)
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
        val player = destination is Destination.Playback || destination is Destination.PlaybackList
        NewLook(plain = player) { CompositionLocalProvider(LocalPageBackdrop provides state, content = content) }
    } else {
        content()
    }
}
