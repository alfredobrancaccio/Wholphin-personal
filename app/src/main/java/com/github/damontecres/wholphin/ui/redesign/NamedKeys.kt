package com.github.damontecres.wholphin.ui.redesign

/*
 * Wholphin-Personal redesign: the commands of an open title & of the player. The icon with its name
 * always under it, nothing around them: only the focus has a background
 */

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Shader
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import kotlin.math.roundToInt

/** The main command of the player & of its windows */
val MainKeySurface = Color(0xD953575D)

/** The long commands of a title at rest: only a light, the page darkens the image behind them */
val LongKeySurface = Color.White.copy(alpha = .11f)
val LongKeyWidth = 220.dp
val LongKeyHeight = 36.dp
private val LongKeyStart = 16.dp
private val LongKeyIconSize = 16.dp
private val LongKeyIconGap = 10.dp
val TitleKeyHeight = 56.dp
private val TitleKeyWidth = 84.dp
val PlayerKeyHeight = PlayerTheme.CapsuleHeight
internal val PlayerKeyWidth = 62.dp
private val NamedKeyMaxWidth = 132.dp

private const val NAME_ALPHA = .9f
private const val OTHERS_ALPHA = .45f

@Composable
internal fun keyColors(rest: Color = Color.Transparent) =
    ClickableSurfaceDefaults.colors(
        containerColor = rest,
        contentColor = PlayerTheme.Content.copy(alpha = NAME_ALPHA),
        focusedContainerColor = PlayerTheme.FocusContainer,
        focusedContentColor = PlayerTheme.FocusContent,
        pressedContainerColor = PlayerTheme.FocusContainer,
        pressedContentColor = PlayerTheme.FocusContent,
    )

/**
 * The secondary commands of an open title.
 *
 * What is in use has its icon filled, never another color. While the panel of one is open that one
 * stays white and the others step back.
 *
 * The focus stays on the same key while others come & go. If that very one goes, the nearest takes it
 *
 * @param keepsFocus false where the page already chooses where it goes
 */
@Composable
fun NamedKeys(
    keys: List<ActionKey>,
    modifier: Modifier = Modifier,
    height: Dp = TitleKeyHeight,
    keepsFocus: Boolean = true,
) {
    val keeper = rememberFocusKeeper(keys.map { it.testTag }, keepsFocus)
    Row(
        horizontalArrangement = Arrangement.spacedBy(RedesignTokens.KeyGap),
        modifier = modifier.testTag("action_keys"),
    ) {
        val anyOpen = keys.any { it.open }
        keys.forEach {
            // By name, not by place
            key(it.testTag) {
                NamedKey(it, height, modifier = keeper.modifier(it.testTag), dimmed = anyOpen && !it.open)
            }
        }
    }
}

@Composable
fun NamedKey(
    key: ActionKey,
    height: Dp,
    modifier: Modifier = Modifier,
    dimmed: Boolean = false,
) {
    val alpha by animateFloatAsState(if (dimmed) OTHERS_ALPHA else 1f, tween(Motion.FOCUS_MS), label = "others")
    val inPlayer = height < TitleKeyHeight
    Surface(
        onClick = key.onClick,
        onLongClick = key.onLongClick,
        shape = ClickableSurfaceDefaults.shape(PlayerTheme.RowShape),
        colors =
            if (key.open) {
                ClickableSurfaceDefaults.colors(
                    containerColor = PlayerTheme.FocusContainer,
                    contentColor = PlayerTheme.FocusContent,
                    focusedContainerColor = PlayerTheme.FocusContainer,
                    focusedContentColor = PlayerTheme.FocusContent,
                )
            } else {
                keyColors()
            },
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
        modifier =
            key.modifier
                .then(modifier)
                .graphicsLayer { this.alpha = alpha }
                .height(height)
                .widthIn(min = if (inPlayer) PlayerKeyWidth else TitleKeyWidth, max = NamedKeyMaxWidth)
                .semantics { contentDescription = key.description ?: key.label }
                .testTag(key.testTag)
                .keyShaped(),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (inPlayer) 1.dp else 3.dp, Alignment.CenterVertically),
            modifier =
                Modifier
                    .height(height)
                    .widthIn(min = if (inPlayer) PlayerKeyWidth else TitleKeyWidth)
                    .padding(horizontal = if (inPlayer) 8.dp else 9.dp),
        ) {
            Icon(
                painter = painterResource(key.activeIcon?.takeIf { key.active } ?: key.icon),
                contentDescription = null,
                modifier = Modifier.size(RedesignTokens.KeyIconSize),
            )
            Text(
                text = key.label,
                fontSize = AppText.Note,
                lineHeight = AppText.Note * 1.15f,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Play or resume: the name, the time left next to it and how far it is along the bottom, in the color
 * of the text
 *
 * @param progress from 0 to 1, no line at 0
 */
@Composable
fun MainKey(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    remaining: String? = null,
    progress: Float = 0f,
) {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    LongKey(
        label = label,
        onClick = onClick,
        modifier = modifier.testTag("resume_button"),
        playIcon = true,
        note = remaining,
        progress = progress,
        rtl = rtl,
    )
}

/**
 * A main command of a title, long & thin. The names start at the same point, with the icon or not
 *
 * @param note next to the name: the key gets longer if it does not fit
 */
@Composable
internal fun LongKey(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    playIcon: Boolean = false,
    @DrawableRes icon: Int? = null,
    note: String? = null,
    progress: Float = 0f,
    rtl: Boolean = false,
) = BackedKey(
    onClick = onClick,
    onLongClick = onLongClick,
    modifier = modifier.widthIn(min = LongKeyWidth),
    progress = progress,
    rtl = rtl,
) {
    val shown = icon ?: R.drawable.baseline_play_arrow_24.takeIf { playIcon }
    if (shown != null) {
        Icon(
            painter = painterResource(shown),
            contentDescription = null,
            modifier = Modifier.size(LongKeyIconSize),
        )
    } else {
        Spacer(Modifier.width(LongKeyIconSize))
    }
    Spacer(Modifier.width(LongKeyIconGap))
    Text(text = label, fontSize = AppText.Body, lineHeight = AppText.Body * 1.2f, fontWeight = FontWeight.Medium, maxLines = 1)
    note?.let {
        Text(
            text = it,
            fontSize = AppText.Note,
            lineHeight = AppText.Note * 1.2f,
            color = LocalContentColor.current.copy(alpha = .72f),
            maxLines = 1,
            modifier = Modifier.padding(start = 12.dp),
        )
    }
}

/** A long key without what is written on it */
@Composable
private fun BackedKey(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    progress: Float = 0f,
    rtl: Boolean = false,
    onLongClick: (() -> Unit)? = null,
    content: @Composable RowScope.() -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val pressed by interaction.collectIsPressedAsState()
    val lit = focused || pressed
    Surface(
        onClick = onClick,
        onLongClick = onLongClick,
        shape = ClickableSurfaceDefaults.shape(PlayerTheme.RowShape),
        // Wholphin-Personal: the background is drawn here below, together with the line
        colors =
            ClickableSurfaceDefaults.colors(
                containerColor = Color.Transparent,
                contentColor = PlayerTheme.Content.copy(alpha = NAME_ALPHA),
                focusedContainerColor = Color.Transparent,
                focusedContentColor = PlayerTheme.FocusContent,
                pressedContainerColor = Color.Transparent,
                pressedContentColor = PlayerTheme.FocusContent,
            ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
        interactionSource = interaction,
        modifier =
            modifier
                .height(LongKeyHeight)
                .keyShaped()
                // The line is a part of the background, not something over it: the key is filled once, in
                // two colors. So its smooth edge is covered as much with the line as without
                .drawWithCache {
                    val key = Path().apply { addOutline(PlayerTheme.RowShape.createOutline(size, layoutDirection, this@drawWithCache)) }
                    val rest = if (lit) PlayerTheme.FocusContainer else LongKeySurface
                    val line =
                        if (lit) {
                            PlayerTheme.FocusContent.copy(alpha = FOCUS_LINE_ALPHA)
                        } else {
                            PlayerTheme.Content.copy(alpha = NAME_ALPHA)
                        }.compositeOver(rest)
                    val strip =
                        progressStrip(
                            size,
                            progress,
                            thickness = RedesignTokens.ProgressHeight.toPx(),
                            least = LeastProgress.toPx(),
                            rtl = rtl,
                        )
                    val fill = strip?.let { twoColors(it, rest, line, rtl) }
                    onDrawBehind {
                        if (fill == null) {
                            drawPath(key, rest)
                        } else {
                            drawIntoCanvas { it.nativeCanvas.drawPath(key.asAndroidPath(), fill) }
                        }
                    }
                },
    ) {
        Box(contentAlignment = Alignment.CenterStart, modifier = Modifier.fillMaxHeight()) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = LongKeyStart), content = content)
        }
    }
}

/**
 * [line] inside [strip], [rest] everywhere else, with nothing between them. Four pixels, one of the line,
 * stretched from where the two meet to the sides: no clip & no second drawing of the shape, whose
 * smooth edge would not come out the same
 */
private fun twoColors(
    strip: Rect,
    rest: Color,
    line: Color,
    rtl: Boolean,
): Paint {
    // Of the two columns, the one the line starts from & the one where it stops
    val inside = if (rtl) 1 else 0
    val colors = Bitmap.createBitmap(2, 2, Bitmap.Config.ARGB_8888)
    colors.eraseColor(rest.toArgb())
    colors.setPixel(inside, 1, line.toArgb())
    val end = if (rtl) strip.left else strip.right
    val shader = BitmapShader(colors, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
    shader.setLocalMatrix(Matrix().apply { setTranslate(end.roundToInt() - 1f, strip.top.roundToInt() - 1f) })
    return Paint(Paint.ANTI_ALIAS_FLAG).apply {
        isFilterBitmap = false
        this.shader = shader
    }
}

/** With the focus the line is grey, not to be taken for the page: the color of the text at this strength */
private const val FOCUS_LINE_ALPHA = .45f

/** The least of the line which is seen: where the key is still curving */
private val LeastProgress = 16.dp

/** The last [thickness] of [size], as long as [progress] from where the line starts */
internal fun progressStrip(
    size: Size,
    progress: Float,
    thickness: Float,
    least: Float,
    rtl: Boolean,
): Rect? {
    if (progress <= 0f) return null
    val width = (size.width * progress.coerceAtMost(1f)).coerceAtLeast(least.coerceAtMost(size.width))
    val left = if (rtl) size.width - width else 0f
    return Rect(left, size.height - thickness, left + width, size.height)
}

/** The part of [outline] in [progressStrip]: a path, drawn with smooth edges, up to the edge of [outline] */
internal fun progressBar(
    outline: Outline,
    size: Size,
    progress: Float,
    thickness: Float,
    least: Float,
    rtl: Boolean,
): Path? {
    val strip = progressStrip(size, progress, thickness, least, rtl) ?: return null
    val shape = Path().apply { addOutline(outline) }
    return Path.combine(PathOperation.Intersect, shape, Path().apply { addRect(strip) })
}

/** The commands of an open title. [streams], what it is made of, stands above them on the other side */
@Composable
fun CommandRow(
    streams: String?,
    content: @Composable RowScope.() -> Unit,
) {
    Box(Modifier.fillMaxWidth()) {
        streams?.let {
            Text(
                text = it,
                color = PlayerTheme.Content.copy(alpha = .65f),
                fontSize = AppText.Note,
                lineHeight = AppText.NoteLine,
                maxLines = 1,
                modifier = Modifier.align(Alignment.TopEnd).offset(y = -StreamsRise).testTag("title_streams"),
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(RedesignTokens.KeyGap),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}

/** On the last line of the story */
private val StreamsRise = 44.dp
