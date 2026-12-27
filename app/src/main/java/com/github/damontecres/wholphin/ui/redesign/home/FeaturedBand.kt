package com.github.damontecres.wholphin.ui.redesign.home

/*
 * The featured titles, at the top of the Home: what each one is, over its image, with a key to play it
 * and one to open it
 */

import android.provider.Settings
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import androidx.tv.material3.Text
import coil3.imageLoader
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.ui.LocalImageUrlService
import com.github.damontecres.wholphin.ui.playback.isPlayKeyUp
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import com.github.damontecres.wholphin.ui.playback.personal.prefetchToDiskCache
import com.github.damontecres.wholphin.ui.redesign.AppText
import com.github.damontecres.wholphin.ui.redesign.BackedKey
import com.github.damontecres.wholphin.ui.redesign.LocalMainMenu
import com.github.damontecres.wholphin.ui.redesign.Logos
import com.github.damontecres.wholphin.ui.redesign.MainKeySurface
import com.github.damontecres.wholphin.ui.redesign.Motion
import com.github.damontecres.wholphin.ui.redesign.PlayIcon
import com.github.damontecres.wholphin.ui.redesign.RedesignTokens
import com.github.damontecres.wholphin.ui.redesign.SideKeySurface
import com.github.damontecres.wholphin.ui.redesign.Story
import com.github.damontecres.wholphin.ui.redesign.StoryLevel
import com.github.damontecres.wholphin.ui.redesign.TitleData
import com.github.damontecres.wholphin.ui.redesign.logoSize
import com.github.damontecres.wholphin.ui.redesign.sizedLogoUrl
import com.github.damontecres.wholphin.ui.tryRequestFocus
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jellyfin.sdk.model.api.ImageType

/** The commands, one under the other, & their end above the first row */
private val KeyHeight = 44.dp
private val KeyGap = 8.dp
private val KeysToRow = 24.dp
private val KeysBottom = KeyHeight * 2 + KeyGap + KeysToRow

/** Between the data & the commands */
private val StoryGap = 20.dp

/** From the top of the screen to the longest story, under the name of the section */
private val LongestStoryTop = 56.dp
private val IndicatorsBottom = 45.dp
private const val PLOT_LINES = 2

internal const val FEATURED_MS = 8000

/** What the keys do on a featured title */
class FeaturedActions(
    val open: (BaseItem) -> Unit,
    val play: (BaseItem) -> Unit,
    val menu: (BaseItem) -> Unit,
)

/**
 * The image is not here: it is the page's one, asked for as that of any other title.
 *
 * @param index the title shown
 * @param rowTop where the first row starts, under the band
 * @param active whether the page is on it & not on the rows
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
    rowTop: Dp,
    requester: FocusRequester,
    active: Boolean,
    onUpdateBackdrop: (BaseItem) -> Unit,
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
    // The key with the focus, also when the page is opened again
    var onDetails by rememberSaveable { mutableStateOf(false) }
    // Any key starts the wait again
    var pressed by remember { mutableIntStateOf(0) }
    // The one which is leaving by itself: OK is still for it, it is what was being looked at
    var leaving by remember { mutableStateOf<BaseItem?>(null) }
    val play = remember { FocusRequester() }
    val details = remember { FocusRequester() }

    fun logoUrl(title: BaseItem): String? = sizedLogoUrl(images, title, logoSize(density)).takeIf { showLogo }

    val currentOnUpdateBackdrop by rememberUpdatedState(onUpdateBackdrop)
    LaunchedEffect(item.id, active) {
        // From the rows ↑ finds the key next to them
        if (active) currentOnUpdateBackdrop(item) else onDetails = true
    }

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
    LaunchedEffect(at, running, items.size, pressed) {
        if (!running) return@LaunchedEffect
        progress.snapTo(0f)
        val next = (at + 1) % items.size
        // The next one is downloaded while this one is shown, & waited for. Only to the disk: in memory
        // there are the images on screen and no other
        val ready =
            launch {
                images
                    .getItemImageUrl(items[next], ImageType.BACKDROP, fillWidth = screen.width, fillHeight = screen.height)
                    ?.let { prefetchToDiskCache(context, context.imageLoader, listOf(it)) }
                logoUrl(items[next])?.let { Logos.load(context, it, logoSize(density)) }
            }
        progress.animateTo(1f, tween(FEATURED_MS, easing = LinearEasing))
        ready.join()
        leaving = item
        currentOnIndex(next)
    }
    LaunchedEffect(leaving) {
        if (leaving != null) {
            delay(Motion.IMAGE_MS.toLong())
            leaving = null
        }
    }

    /** The title a key is for */
    fun chosen(): BaseItem {
        val title = leaving ?: item
        val place = items.indexOfFirst { it.id == title.id }
        if (place >= 0 && place != at) onIndex(place)
        leaving = null
        return title
    }

    fun move(step: Int) {
        leaving = null
        onIndex((at + step + items.size) % items.size)
    }

    val towardsStart = if (rtl) Key.DirectionRight else Key.DirectionLeft
    val towardsEnd = if (rtl) Key.DirectionLeft else Key.DirectionRight

    Box(modifier.fillMaxSize().testTag("featured")) {
        Crossfade(item, animationSpec = tween(Motion.MOVE_MS), label = "featured") { shown ->
            Box(
                contentAlignment = Alignment.BottomStart,
                modifier =
                    Modifier
                        .padding(start = PlayerTheme.ScreenPadding, top = LongestStoryTop)
                        .height(rowTop - KeysBottom - StoryGap - LongestStoryTop),
            ) {
                Story(
                    title = shown.title ?: shown.name.orEmpty(),
                    compact = false,
                    level = StoryLevel.FULL,
                    logoUrl = logoUrl(shown),
                    plot = shown.data.overview,
                    plotLines = PLOT_LINES,
                    details = { TitleData(shown) },
                )
            }
        }
        Column(
            verticalArrangement = Arrangement.spacedBy(KeyGap),
            modifier =
                Modifier
                    .padding(start = PlayerTheme.ScreenPadding, top = rowTop - KeysBottom)
                    // As wide as each other
                    .width(IntrinsicSize.Max)
                    .onFocusChanged { focused = it.hasFocus }
                    .onPreviewKeyEvent {
                        val down = it.type == KeyEventType.KeyDown
                        val first = down && it.nativeKeyEvent.repeatCount == 0
                        if (first) pressed++
                        if (isPlayKeyUp(it)) {
                            actions.play(chosen())
                            return@onPreviewKeyEvent true
                        }
                        when (it.key) {
                            towardsEnd -> {
                                // A held key does not run through the titles
                                if (first && items.size > 1) move(1)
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
                                if (down) {
                                    if (onDetails) {
                                        play.tryRequestFocus()
                                    } else {
                                        onUp()
                                    }
                                }
                                true
                            }

                            Key.DirectionDown -> {
                                if (down) {
                                    if (onDetails) {
                                        onDown()
                                    } else {
                                        details.tryRequestFocus()
                                    }
                                }
                                true
                            }

                            else -> {
                                false
                            }
                        }
                    }.testTag("featured_keys"),
        ) {
            FeaturedKey(
                label = stringResource(R.string.personal_key_play),
                rest = MainKeySurface,
                onClick = { actions.play(chosen()) },
                onLongClick = { actions.menu(chosen()) },
                icon = true,
                modifier =
                    Modifier
                        .then(if (onDetails) Modifier else Modifier.focusRequester(requester))
                        .fillMaxWidth()
                        .focusRequester(play)
                        .focusProperties { canFocus = active }
                        .onFocusChanged { if (it.isFocused) onDetails = false }
                        .testTag("featured_play"),
            )
            FeaturedKey(
                label = stringResource(R.string.personal_key_details),
                rest = SideKeySurface,
                onClick = { actions.open(chosen()) },
                onLongClick = { actions.menu(chosen()) },
                modifier =
                    Modifier
                        .then(if (onDetails) Modifier.focusRequester(requester) else Modifier)
                        .fillMaxWidth()
                        .focusRequester(details)
                        .focusProperties { canFocus = active }
                        .onFocusChanged { if (it.isFocused) onDetails = true }
                        .testTag("featured_details"),
            )
        }
        if (items.size > 1) {
            Indicators(
                count = items.size,
                active = at,
                progress = { if (running) progress.value else 1f },
                modifier =
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = rowTop - IndicatorsBottom, end = PlayerTheme.ScreenPadding),
            )
        }
    }
}

@Composable
private fun FeaturedKey(
    label: String,
    rest: Color,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: Boolean = false,
) {
    BackedKey(
        onClick = onClick,
        onLongClick = onLongClick,
        rest = rest,
        height = KeyHeight,
        // The names start at the same point, with the icon or not
        contentModifier = Modifier.padding(start = if (icon) 16.dp else 24.dp + RedesignTokens.KeyIconSize, end = 20.dp),
        modifier = modifier,
    ) {
        if (icon) {
            PlayIcon()
            Spacer(Modifier.width(8.dp))
        }
        Text(text = label, fontSize = AppText.Body, lineHeight = AppText.BodyLine, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

private val LineWidth = 28.dp
private val LineHeight = 2.dp
private val LineGap = 6.dp

/** One line for each title, the one shown fills. Only drawn again meanwhile: nothing is composed */
@Composable
private fun Indicators(
    count: Int,
    active: Int,
    progress: () -> Float,
    modifier: Modifier = Modifier,
) {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val track = Color.White.copy(alpha = .3f)
    Canvas(
        modifier
            .width(LineWidth * count + LineGap * (count - 1))
            .height(LineHeight)
            .testTag("featured_indicators"),
    ) {
        val width = LineWidth.toPx()
        repeat(count) { i ->
            val x = i * (width + LineGap.toPx())
            val start = if (rtl) size.width - x - width else x
            drawRect(track, Offset(start, 0f), Size(width, size.height))
            if (i == active) {
                val filled = width * progress()
                drawRect(Color.White, Offset(if (rtl) start + width - filled else start, 0f), Size(filled, size.height))
            }
        }
    }
}
