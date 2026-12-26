package com.github.damontecres.wholphin.ui.playback.personal

/*
 * Wholphin-Personal: the pause screen, shown after a while over the paused video, below the controls
 */

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.LocalTextStyle
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.ui.LocalImageUrlService
import com.github.damontecres.wholphin.ui.isNotNullOrBlank
import com.github.damontecres.wholphin.ui.redesign.AppText
import com.github.damontecres.wholphin.ui.redesign.Veil
import kotlinx.coroutines.delay
import org.jellyfin.sdk.model.api.ImageType

/** Where the logo is centered, from the top of the screen: 250 dp on a screen 540 dp high */
private const val LOGO_CENTER_FRACTION = 250f / 540f

private val LogoWidth = 340.dp
private val LogoHeight = 120.dp
private val TitleWidth = 620.dp

/** Darkens the left side, where the logo is, more than the right one */
private val PauseScrim =
    Brush.horizontalGradient(
        0f to Veil.copy(alpha = .88f),
        .30f to Veil.copy(alpha = .74f),
        .60f to Veil.copy(alpha = .34f),
        .85f to Veil.copy(alpha = .12f),
        1f to Veil.copy(alpha = .12f),
    )

/**
 * A darkened video with the logo, or the title, of the paused content
 *
 * @param eligible paused with the controls visible & nothing else going on
 * @param resetKey the wait starts again when it changes, such as after a seek
 */
@Composable
internal fun PauseScreen(
    eligible: Boolean,
    resetKey: Any?,
    item: BaseItem?,
    showLogos: Boolean,
    modifier: Modifier = Modifier,
) {
    // A new state for every wait, so it is hidden as soon as the key changes
    var waited by remember(eligible, resetKey, item?.id) { mutableStateOf(false) }
    LaunchedEffect(eligible, resetKey, item?.id) {
        if (eligible) {
            delay(PlayerTheme.PAUSE_DELAY_MS)
            waited = true
        }
    }
    AnimatedVisibility(
        visible = eligible && waited,
        enter = fadeIn(tween(PlayerTheme.PAUSE_IN_MS)),
        exit = fadeOut(tween(PlayerTheme.OVERLAY_OUT_MS)),
        modifier = modifier,
    ) {
        BoxWithConstraints(
            Modifier
                .fillMaxSize()
                .background(PauseScrim)
                .testTag("pause_screen"),
        ) {
            val logoUrl = LocalImageUrlService.current.rememberImageUrl(item, ImageType.LOGO)
            var logoFailed by remember(logoUrl) { mutableStateOf(false) }
            val withLogo = showLogos && logoUrl.isNotNullOrBlank() && !logoFailed
            Box(
                contentAlignment = AbsoluteAlignment.CenterLeft,
                modifier =
                    Modifier
                        .align(AbsoluteAlignment.TopLeft)
                        .offset(y = maxHeight * LOGO_CENTER_FRACTION - LogoHeight / 2)
                        .absoluteOffset(x = PlayerTheme.ScreenPadding)
                        .size(width = if (withLogo) LogoWidth else TitleWidth, height = LogoHeight),
            ) {
                if (withLogo) {
                    AsyncImage(
                        model = logoUrl,
                        contentDescription = item?.title,
                        contentScale = ContentScale.Fit,
                        alignment = AbsoluteAlignment.CenterLeft,
                        onError = { logoFailed = true },
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .testTag("pause_logo"),
                    )
                } else {
                    // The series name for episodes, the name otherwise
                    item?.title?.let {
                        Text(
                            text = it,
                            color = PlayerTheme.Content,
                            style = LocalTextStyle.current.merge(AppText.title(AppText.Title)),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("pause_title"),
                        )
                    }
                }
            }
        }
    }
}
