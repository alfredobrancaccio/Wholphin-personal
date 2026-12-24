package com.github.damontecres.wholphin.ui.redesign.home

/*
 * The featured titles: a band across the whole screen, the first row of the Home. It is not a card:
 * no frame, no corners, no margins. The focus is seen from the indicator which fills
 */

import android.provider.Settings
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import coil3.imageLoader
import coil3.request.ImageRequest
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.ui.LocalImageUrlService
import com.github.damontecres.wholphin.ui.playback.isPlayKeyUp
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import com.github.damontecres.wholphin.ui.playback.playable
import com.github.damontecres.wholphin.ui.redesign.LocalMainMenu
import com.github.damontecres.wholphin.ui.redesign.Logos
import com.github.damontecres.wholphin.ui.redesign.StoryTitle
import com.github.damontecres.wholphin.ui.redesign.logoSize
import com.github.damontecres.wholphin.ui.redesign.sizedLogoUrl
import com.github.damontecres.wholphin.ui.roundMinutes
import kotlinx.coroutines.launch
import org.jellyfin.sdk.model.api.ImageType
import org.jellyfin.sdk.model.extensions.ticks

/** Where the image ends, on a 540 dp screen */
internal val FeaturedHeight = 465.dp

/** Where the image starts fading into the page */
private val FadeFrom = 290.dp

/** What is left between the data & the title of the first row */
private val StoryGap = 35.dp

internal const val FEATURED_MS = 8000
internal const val FEATURED_FADE_MS = 500

/** What the keys do on a featured title */
class FeaturedActions(
    val open: (BaseItem) -> Unit,
    val play: (BaseItem) -> Unit,
    val menu: (BaseItem) -> Unit,
)

/**
 * @param index the title shown
 * @param rowTop where the first row starts, under the band
 * @param onDown ↓
 * @param onUp ↑
 */
@Composable
internal fun FeaturedBand(
    items: List<BaseItem>,
    index: Int,
    onIndex: (Int) -> Unit,
    actions: FeaturedActions,
    showLogo: Boolean,
    rowTop: androidx.compose.ui.unit.Dp,
    requester: FocusRequester,
    canFocus: () -> Boolean,
    onUp: () -> Unit,
    onDown: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val at = index.coerceIn(0, items.lastIndex)
    val item = items[at]
    val context = LocalContext.current
    val density = LocalDensity.current
    val images = LocalImageUrlService.current
    val screen = LocalWindowInfo.current.containerSize
    val menu = LocalMainMenu.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    var focused by remember { mutableStateOf(false) }

    // Asked at the size shown
    val width = screen.width.coerceAtLeast(1)
    val height = with(density) { FeaturedHeight.roundToPx() }

    fun request(title: BaseItem): ImageRequest =
        ImageRequest
            .Builder(context)
            .data(images.getItemImageUrl(title, ImageType.BACKDROP, fillWidth = width, fillHeight = height))
            .size(width, height)
            .build()

    fun logoUrl(title: BaseItem): String? = sizedLogoUrl(images, title, logoSize(density)).takeIf { showLogo }

    // It moves on by itself only while it is looked at
    val lifecycle by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val animations =
        remember { Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) != 0f }
    val running =
        focused &&
            animations &&
            items.size > 1 &&
            LocalWindowInfo.current.isWindowFocused &&
            menu?.isOpen != true &&
            lifecycle.isAtLeast(Lifecycle.State.RESUMED)
    val progress = remember { Animatable(0f) }
    val currentOnIndex by rememberUpdatedState(onIndex)
    LaunchedEffect(at, running, items.size) {
        if (!running) return@LaunchedEffect
        progress.snapTo(0f)
        val next = (at + 1) % items.size
        // The next one is loaded while this one is shown, & waited for
        val ready =
            launch {
                context.imageLoader.execute(request(items[next]))
                logoUrl(items[next])?.let { Logos.load(context, it, logoSize(density)) }
            }
        progress.animateTo(1f, tween(FEATURED_MS, easing = LinearEasing))
        ready.join()
        currentOnIndex(next)
    }

    fun move(step: Int) = onIndex((at + step + items.size) % items.size)

    val towardsStart = if (rtl) Key.DirectionRight else Key.DirectionLeft
    val towardsEnd = if (rtl) Key.DirectionLeft else Key.DirectionRight
    val background = MaterialTheme.colorScheme.background

    Box(modifier.fillMaxSize().background(background).testTag("featured")) {
        Crossfade(item, animationSpec = tween(FEATURED_FADE_MS), label = "featured") { shown ->
            Box(Modifier.fillMaxSize()) {
                AsyncImage(
                    model = remember(shown.id, width, height) { request(shown) },
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    alignment = Alignment.TopCenter,
                    modifier = Modifier.fillMaxWidth().height(FeaturedHeight).testTag("featured_image"),
                )
                Scrims(background, rtl)
                FeaturedStory(
                    item = shown,
                    logoUrl = logoUrl(shown),
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height(rowTop - StoryGap)
                            .padding(start = PlayerTheme.ScreenPadding),
                )
            }
        }
        // What has the focus: nothing to see, it is the band itself
        Surface(
            onClick = { actions.open(item) },
            onLongClick = { actions.menu(item) },
            shape = ClickableSurfaceDefaults.shape(RectangleShape),
            scale = ClickableSurfaceDefaults.scale(focusedScale = 1f, pressedScale = 1f),
            colors =
                ClickableSurfaceDefaults.colors(
                    containerColor = Color.Transparent,
                    focusedContainerColor = Color.Transparent,
                    pressedContainerColor = Color.Transparent,
                ),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(rowTop)
                    .focusRequester(requester)
                    .focusProperties { this.canFocus = canFocus() }
                    .onFocusChanged { focused = it.isFocused }
                    .onPreviewKeyEvent {
                        if (isPlayKeyUp(it)) {
                            if (item.type.playable) actions.play(item)
                            return@onPreviewKeyEvent true
                        }
                        val down = it.type == KeyEventType.KeyDown
                        val first = down && it.nativeKeyEvent.repeatCount == 0
                        when (it.key) {
                            towardsEnd -> {
                                if (first) move(1)
                                true
                            }

                            towardsStart -> {
                                // On the first one, as in any page: the menu
                                if (first) {
                                    if (at > 0) move(-1) else menu?.open()
                                }
                                true
                            }

                            Key.DirectionUp -> {
                                if (down) onUp()
                                true
                            }

                            Key.DirectionDown -> {
                                if (down) onDown()
                                true
                            }

                            else -> {
                                false
                            }
                        }
                    }.testTag("featured_focus"),
        ) {}
        if (items.size > 1) {
            Indicators(
                count = items.size,
                active = at,
                progress = { if (running) progress.value else 1f },
                modifier =
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = rowTop - StoryGap - 14.dp, end = PlayerTheme.ScreenPadding),
            )
        }
    }
}

/** Dark enough to read: at the start side, at the top, & into the page at the bottom */
@Composable
private fun Scrims(
    background: Color,
    rtl: Boolean,
) {
    val side = listOf(background.copy(alpha = .85f), background.copy(alpha = .55f), Color.Transparent)
    Box(Modifier.fillMaxWidth().height(FeaturedHeight)) {
        Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(if (rtl) side.reversed() else side)))
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to background.copy(alpha = .55f),
                        .22f to Color.Transparent,
                        FadeFrom / FeaturedHeight to Color.Transparent,
                        1f to background,
                    ),
                ),
        )
    }
}

@Composable
private fun FeaturedStory(
    item: BaseItem,
    logoUrl: String?,
    modifier: Modifier = Modifier,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.Bottom),
        modifier = modifier,
    ) {
        StoryTitle(item.title ?: item.name.orEmpty(), compact = false, logoUrl = logoUrl)
        item.data.overview?.takeIf { it.isNotBlank() }?.let {
            Text(
                text = it,
                color = PlayerTheme.Content,
                fontSize = PlayerTheme.BodySize,
                lineHeight = 21.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 520.dp).testTag("featured_plot"),
            )
        }
        val data =
            remember(item) {
                listOfNotNull(
                    item.data.genres
                        ?.take(2)
                        ?.joinToString(", ")
                        ?.takeIf { it.isNotBlank() },
                    item.data.productionYear?.toString(),
                    item.data.runTimeTicks
                        ?.ticks
                        ?.roundMinutes
                        ?.toString(),
                )
            }
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.testTag("featured_data")) {
            data.forEach { Text(it, color = PlayerTheme.Content, fontSize = 13.sp, maxLines = 1) }
        }
    }
}

private val DotWidth = 8.dp
private val ActiveWidth = 32.dp
private val DotHeight = 4.dp
private val DotGap = 5.dp

/** Only drawn again while it fills: nothing is composed */
@Composable
private fun Indicators(
    count: Int,
    active: Int,
    progress: () -> Float,
    modifier: Modifier = Modifier,
) {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val track = Color.White.copy(alpha = .35f)
    Canvas(
        modifier
            .width(ActiveWidth + (DotWidth + DotGap) * (count - 1))
            .height(DotHeight)
            .testTag("featured_indicators"),
    ) {
        val radius = CornerRadius(size.height / 2)
        var x = 0f
        repeat(count) { i ->
            val width = (if (i == active) ActiveWidth else DotWidth).toPx()
            val start = if (rtl) size.width - x - width else x
            drawRoundRect(track, Offset(start, 0f), Size(width, size.height), radius)
            if (i == active) {
                val filled = width * progress()
                drawRoundRect(Color.White, Offset(if (rtl) start + width - filled else start, 0f), Size(filled, size.height), radius)
            }
            x += width + DotGap.toPx()
        }
    }
}
