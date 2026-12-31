package com.github.damontecres.wholphin.ui.redesign

/*
 * Wholphin-Personal redesign: where the menu of a title opens. Beside what was pressed, which stays lit
 * while the rest of the page steps back
 */

import android.view.View
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.roundToIntRect
import androidx.compose.ui.unit.toRect
import androidx.compose.ui.window.DialogWindowProvider
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import kotlin.math.roundToInt

private val KeptClear = SemanticsPropertyKey<Unit>("KeptClear")

/** What the focused title says: the menu of an element does not cover it */
internal fun Modifier.keptClear(): Modifier = semantics { this[KeptClear] = Unit }

private val KeyShaped = SemanticsPropertyKey<Unit>("KeyShaped")

/** A key or a line, drawn with [PlayerTheme.RowShape]: what a menu leaves lit around it has its shape */
internal fun Modifier.keyShaped(): Modifier = semantics { this[KeyShaped] = Unit }

private val Cover = SemanticsPropertyKey<Dp>("Cover")

/** A card: an image of [imageHeight] with the white line of its focus around it, its labels under it */
internal fun Modifier.coverShaped(imageHeight: Dp): Modifier = semantics { this[Cover] = imageHeight }

private val Round = SemanticsPropertyKey<Dp>("Round")

/** A circle with a line around it, which sticks out by [line] */
internal fun Modifier.roundShaped(line: Dp): Modifier = semantics { this[Round] = line }

/**
 * A pressed card as it shows with the focus, in pixels
 *
 * @param image the image & the line around it, grown
 * @param bottom where its labels end, the same as [image] without them
 */
internal data class CoverShape(
    val image: Rect,
    val radius: Float,
    val bottom: Float,
)

/** What was pressed & the texts to leave in sight, when the menu opened */
internal class PressedElement(
    val bounds: IntRect,
    val texts: List<IntRect>,
    val keyShaped: Boolean = false,
    val cover: CoverShape? = null,
    /** How far the line of a circle sticks out, null if it is not one */
    val roundLine: Float? = null,
)

internal fun View.pressedElement(): PressedElement? {
    val focused = focusedNode() ?: return null
    val bounds = focused.boundsInWindow.roundToIntRect().takeIf { it.width > 0 && it.height > 0 } ?: return null
    val texts = allNodes().filter { it.config.getOrNull(KeptClear) != null }.map { it.boundsInWindow.roundToIntRect() }
    val keyShaped = focused.config.getOrNull(KeyShaped) != null
    val density = Density(context)
    val cover =
        focused.config.getOrNull(Cover)?.let {
            with(density) {
                coverShape(
                    // The middle stays where it is while the card grows
                    center = focused.boundsInWindow.center,
                    size = focused.size,
                    imageHeight = it.toPx(),
                    line = RedesignTokens.FocusOutline.toPx(),
                    radius = RedesignTokens.ImageRadius.toPx(),
                )
            }
        }
    val round = focused.config.getOrNull(Round)?.let { with(density) { it.toPx() } }
    return PressedElement(bounds, texts.filter { it.width > 0 && it.height > 0 }, keyShaped, cover, round)
}

internal fun coverShape(
    center: Offset,
    size: IntSize,
    imageHeight: Float,
    line: Float,
    radius: Float,
): CoverShape {
    val scale = RedesignTokens.CARD_SCALE
    val left = center.x - size.width * scale / 2
    val top = center.y - size.height * scale / 2
    val image =
        Rect(
            left - line * scale,
            top - line * scale,
            left + (size.width + line) * scale,
            top + (imageHeight + line) * scale,
        )
    val labels = size.height > imageHeight.roundToInt()
    return CoverShape(image, (radius + line) * scale, if (labels) top + size.height * scale else image.bottom)
}

/** What a menu leaves lit: exactly the shape of what was pressed, the labels of a card too */
internal fun litShape(
    pressed: PressedElement,
    density: Density,
    layoutDirection: LayoutDirection,
): Path {
    val bounds = pressed.bounds.toRect()
    val cover = pressed.cover
    return Path().apply {
        when {
            cover != null -> {
                addRoundRect(RoundRect(cover.image, CornerRadius(cover.radius)))
                if (cover.bottom > cover.image.bottom) {
                    // Under the line, as wide as it: the two meet along its straight side
                    val below = with(density) { LabelsMargin.toPx() }
                    val labels =
                        Path().apply {
                            addRoundRect(
                                RoundRect(
                                    Rect(cover.image.left, cover.image.bottom - 1f, cover.image.right, cover.bottom + below),
                                    CornerRadius(cover.radius),
                                ),
                            )
                        }
                    op(Path().also { it.addPath(this) }, labels, PathOperation.Union)
                }
            }

            pressed.roundLine != null -> {
                addOval(bounds.inflate(pressed.roundLine))
            }

            pressed.keyShaped -> {
                addOutline(PlayerTheme.RowShape.createOutline(bounds.size, layoutDirection, density))
                translate(bounds.topLeft)
            }

            else -> {
                addRoundRect(RoundRect(bounds, CornerRadius(with(density) { RedesignTokens.ImageRadius.toPx() })))
            }
        }
    }
}

/** Which way the menu comes out of the element */
internal enum class MenuSide { RIGHT, LEFT, BELOW, ABOVE }

/**
 * @param x the left edge of the menu
 * @param from & [to]: the room it has in height
 */
internal data class MenuRoom(
    val side: MenuSide,
    val x: Int,
    val from: Int,
    val to: Int,
) {
    /** Lined up with the element, moved only as far as needed to stay whole */
    fun top(
        element: IntRect,
        height: Int,
    ): Int =
        when (side) {
            MenuSide.ABOVE -> to - height
            else -> minOf(maxOf(element.top, from), to - height).coerceAtLeast(from)
        }
}

/**
 * On the right if it fits, otherwise on the left. An element as wide as the page has it below or above
 *
 * @param rtl the other way round
 * @param margin at least this much from the edges of the screen
 * @param lowest never less room than this, even if some text ends up under it
 */
internal fun menuRoom(
    pressed: PressedElement,
    width: Int,
    screen: IntSize,
    margin: Int,
    gap: Int,
    rtl: Boolean = false,
    lowest: Int = 0,
): MenuRoom {
    val element = pressed.bounds
    val right = (element.right + gap).takeIf { it + width <= screen.width - margin }
    val left = (element.left - gap - width).takeIf { it >= margin }
    val x = (if (rtl) left ?: right else right ?: left)
    if (x != null) {
        // The texts above it only count if it would be under them
        val texts = pressed.texts.filter { it.left < x + width && it.right > x && it.top < element.top }
        // Never below the element's own top: a text may end lower than where it starts
        val clear = (texts.maxOfOrNull { it.bottom + gap } ?: margin).coerceIn(margin, maxOf(margin, element.top))
        val from = minOf(clear, screen.height - margin - lowest).coerceAtLeast(margin)
        return MenuRoom(if (x == right) MenuSide.RIGHT else MenuSide.LEFT, x, from, screen.height - margin)
    }
    val end = if (rtl) maxOf(element.left, margin) else minOf(element.right, screen.width - margin) - width
    val below = screen.height - margin - element.bottom - gap
    val above = element.top - gap - margin
    return if (below >= above) {
        MenuRoom(MenuSide.BELOW, end, minOf(element.bottom + gap, screen.height / 2), screen.height - margin)
    } else {
        MenuRoom(MenuSide.ABOVE, end, margin, maxOf(element.top - gap, screen.height / 2))
    }
}

private val ScreenMargin = 24.dp
private val Gap = 12.dp

/** About eight entries: with less room a menu covers the texts too, darkened anyway */
private val LowestMenu = 340.dp

/** What is left lit under the labels of a card */
private val LabelsMargin = 3.dp
private val Shade = Color.Black.copy(alpha = .6f)
private const val ENTER_MS = 160
private const val FROM_SCALE = .94f

/**
 * Beside [pressed], or at the end of the screen when what was pressed is not known
 *
 * @param overTexts all the height it needs, over the texts of the page too
 */
@Composable
internal fun PlacedMenu(
    pressed: PressedElement?,
    width: Dp,
    overTexts: Boolean = false,
    menu: @Composable () -> Unit,
) {
    if (pressed != null) {
        MenuBeside(pressed, width, overTexts, menu)
    } else {
        Box(
            contentAlignment = Alignment.CenterEnd,
            modifier = Modifier.fillMaxSize().padding(PlayerTheme.ScreenPadding),
        ) { menu() }
    }
}

/** In a window of its own, as large as the screen: the page darker but for the element, & [menu] beside it */
@Composable
internal fun MenuBeside(
    pressed: PressedElement,
    width: Dp,
    overTexts: Boolean = false,
    menu: @Composable () -> Unit,
) {
    val window = (LocalView.current.parent as? DialogWindowProvider)?.window
    SideEffect {
        // Darkened here, not by the system: it would darken the element too
        window?.setDimAmount(0f)
        window?.setWindowAnimations(0)
    }
    val shown = remember { Animatable(0f) }
    LaunchedEffect(Unit) { shown.animateTo(1f, tween(ENTER_MS, easing = LinearOutSlowInEasing)) }
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    // Where it comes out of the element, known once it is placed
    val origin = remember { arrayOf(TransformOrigin.Center) }
    Layout(
        content = menu,
        modifier =
            Modifier
                .fillMaxSize()
                .drawWithCache {
                    // Filled around the shape & not clipped to it: a clip has jagged edges on the TV
                    val around =
                        Path().apply {
                            fillType = PathFillType.EvenOdd
                            addRect(size.toRect())
                            addPath(litShape(pressed, this@drawWithCache, layoutDirection))
                        }
                    onDrawBehind { drawPath(around, Shade, alpha = shown.value) }
                },
    ) { measurables, constraints ->
        val screen = IntSize(constraints.maxWidth, constraints.maxHeight)
        val lowest = if (overTexts) screen.height else LowestMenu.roundToPx()
        val room = menuRoom(pressed, width.roundToPx(), screen, ScreenMargin.roundToPx(), Gap.roundToPx(), rtl, lowest)
        val placeable =
            measurables.single().measure(
                Constraints(maxWidth = width.roundToPx(), maxHeight = (room.to - room.from).coerceAtLeast(0)),
            )
        val top = room.top(pressed.bounds, placeable.height)
        val along = ((pressed.bounds.center.y - top) / placeable.height.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
        origin[0] =
            when (room.side) {
                MenuSide.RIGHT -> TransformOrigin(0f, along)
                MenuSide.LEFT -> TransformOrigin(1f, along)
                MenuSide.BELOW -> TransformOrigin(1f, 0f)
                MenuSide.ABOVE -> TransformOrigin(1f, 1f)
            }
        layout(screen.width, screen.height) {
            placeable.placeWithLayer(room.x, top) {
                val scale = FROM_SCALE + (1f - FROM_SCALE) * shown.value
                scaleX = scale
                scaleY = scale
                alpha = shown.value
                transformOrigin = origin[0]
            }
        }
    }
}
