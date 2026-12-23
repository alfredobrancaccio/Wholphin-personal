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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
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
import kotlin.time.Duration.Companion.milliseconds

/**
 * Full screen backdrop following the user's style: image, image with dynamic colors, or none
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
    var shownUrl by remember { mutableStateOf(backdrop.imageUrl) }
    LaunchedEffect(backdrop.imageUrl) {
        if (backdrop.imageUrl == null) delay(RedesignTokens.BACKDROP_HOLD_MS)
        shownUrl = backdrop.imageUrl
    }
    val dynamic = style == BackdropStyle.BACKDROP_DYNAMIC_COLOR || style == BackdropStyle.UNRECOGNIZED
    Box(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        if (style != BackdropStyle.BACKDROP_NONE && shownUrl != null) {
            AsyncImage(
                model =
                    ImageRequest
                        .Builder(LocalContext.current)
                        .data(shownUrl)
                        .useExistingImageAsPlaceholder(true)
                        .transitionFactory(CrossFadeFactory(RedesignTokens.BACKDROP_MS.milliseconds))
                        .build(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
        BackdropScrim(tint = if (dynamic) backdrop.primaryColor else Color.Unspecified)
    }
}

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
