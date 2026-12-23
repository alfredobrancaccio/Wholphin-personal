package com.github.damontecres.wholphin.ui.redesign

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.LayoutDirection
import androidx.tv.material3.MaterialTheme
import coil3.compose.AsyncImage
import coil3.compose.useExistingImageAsPlaceholder
import coil3.request.ImageRequest
import coil3.request.transitionFactory
import com.github.damontecres.wholphin.preferences.BackdropStyle
import com.github.damontecres.wholphin.services.BackdropResult
import com.github.damontecres.wholphin.ui.CrossFadeFactory
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlin.time.Duration.Companion.milliseconds

/**
 * Full screen backdrop following the user's style: image, image with dynamic colors, or none
 *
 * An image is requested only once it has been the wanted one for [RedesignTokens.BACKDROP_WAIT_MS],
 * so nothing is downloaded while scrolling fast. It also waits for the previous fade to end: there
 * are never more than two backdrops in memory.
 *
 * [BackdropService][com.github.damontecres.wholphin.services.BackdropService] clears the URL on every
 * change before setting the new one, so the previous image is kept to avoid flashing while scrolling
 */
@Composable
fun RedesignBackdrop(
    backdrop: BackdropResult,
    style: BackdropStyle,
    modifier: Modifier = Modifier,
) {
    var shownUrl by remember { mutableStateOf<String?>(null) }
    var fading by remember { mutableStateOf(false) }
    LaunchedEffect(backdrop.imageUrl) {
        val wanted = backdrop.imageUrl
        delay(if (wanted == null) RedesignTokens.BACKDROP_HOLD_MS else RedesignTokens.BACKDROP_WAIT_MS)
        snapshotFlow { fading }.first { !it }
        shownUrl = wanted
    }
    LaunchedEffect(fading) {
        if (fading) {
            delay(RedesignTokens.BACKDROP_MS.toLong())
            fading = false
        }
    }
    val dynamic = style == BackdropStyle.BACKDROP_DYNAMIC_COLOR || style == BackdropStyle.UNRECOGNIZED
    Box(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        if (style != BackdropStyle.BACKDROP_NONE && shownUrl != null) {
            val context = LocalContext.current
            // Decoded as large as the screen, and never more than Full HD
            val screen = LocalWindowInfo.current.containerSize
            val request =
                remember(context, shownUrl, screen) {
                    ImageRequest
                        .Builder(context)
                        .data(shownUrl)
                        .size(screen.width.coerceIn(1, MAX_WIDTH), screen.height.coerceIn(1, MAX_HEIGHT))
                        .useExistingImageAsPlaceholder(true)
                        .transitionFactory(CrossFadeFactory(RedesignTokens.BACKDROP_MS.milliseconds))
                        .build()
                }
            AsyncImage(
                model = request,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                onSuccess = { fading = true },
                modifier = Modifier.fillMaxSize(),
            )
        }
        BackdropScrim(tint = if (dynamic) backdrop.primaryColor else Color.Unspecified)
    }
}

private const val MAX_WIDTH = 1920
private const val MAX_HEIGHT = 1080

/** Shades the bottom and the start side, where the text is. With [tint], in the image's color */
@Composable
fun BackdropScrim(tint: Color = Color.Unspecified) {
    val background = MaterialTheme.colorScheme.background
    val color = if (tint.isSpecified) tint.compositeOver(background) else background
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val side = listOf(color.copy(alpha = .75f), Color.Transparent, Color.Transparent)
    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.horizontalGradient(if (rtl) side.reversed() else side))
            .background(
                Brush.verticalGradient(
                    0f to Color.Black.copy(alpha = .25f),
                    .25f to Color.Transparent,
                    .55f to color.copy(alpha = .55f),
                    .9f to color.copy(alpha = .96f),
                ),
            ),
    )
}
