package com.github.damontecres.wholphin.ui.playback

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import com.github.damontecres.wholphin.ui.redesign.ActionKey
import com.github.damontecres.wholphin.ui.redesign.AppText
import com.github.damontecres.wholphin.ui.redesign.NamedKeys
import com.github.damontecres.wholphin.ui.redesign.PlayerKeyHeight
import com.github.damontecres.wholphin.ui.tryRequestFocus
import coil3.size.Size as ImageSize

/**
 * The preview image of the next item: a 16:9 thumbnail for episodes, else the poster with its own shape
 */
data class NextUpImage(
    val url: String?,
    val aspectRatio: Float,
)

/** Loaded at its original size: the same bitmap is used when it expands to full screen */
@Composable
fun NextUpArtwork(
    image: NextUpImage,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val request =
        remember(image.url, context) {
            image.url?.let {
                ImageRequest
                    .Builder(context)
                    .data(it)
                    .size(ImageSize.ORIGINAL)
                    .build()
            }
        }
    AsyncImage(
        model = request,
        contentDescription = null,
        // The container has the shape of the image, so only odd sized thumbnails are cropped
        contentScale = ContentScale.Crop,
        modifier = modifier,
    )
}

/**
 * The next item below the video, selectable as a single element
 *
 * Wholphin-Personal, see personal/docs/PLAYBACK_UI.md
 *
 * @param overline series or collection name, when known
 * @param countdownSeconds seconds left before it starts by itself, null when it will not
 * @param countdownProgress elapsed part of the countdown from 0 to 1, read while drawing
 * @param onImageBounds where the preview image is, for the transition to full screen
 */
@Composable
fun NextUpEpisode(
    overline: String?,
    title: String,
    metadata: String,
    description: String?,
    image: NextUpImage,
    countdownSeconds: Long?,
    countdownProgress: () -> Float,
    onClick: () -> Unit,
    onImageBounds: (Rect) -> Unit,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester = remember { FocusRequester() },
    previewFocusRequester: FocusRequester? = null,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    LaunchedEffect(Unit) { focusRequester.tryRequestFocus() }
    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = ClickableSurfaceDefaults.shape(PlayerTheme.StageShape),
        colors =
            ClickableSurfaceDefaults.colors(
                containerColor = Color.Transparent,
                contentColor = PlayerTheme.Content,
                focusedContainerColor = Color.Transparent,
                focusedContentColor = PlayerTheme.Content,
                pressedContainerColor = Color.Transparent,
                pressedContentColor = PlayerTheme.Content,
            ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
        modifier =
            modifier
                .focusRequester(focusRequester)
                .focusProperties {
                    // Only the preview of the current video, above, is reachable
                    up = previewFocusRequester ?: FocusRequester.Cancel
                    down = FocusRequester.Cancel
                    left = FocusRequester.Cancel
                    right = FocusRequester.Cancel
                }.testTag("next_up_card"),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(
                modifier =
                    Modifier
                        .fillMaxHeight()
                        .aspectRatio(image.aspectRatio, matchHeightConstraintsFirst = true)
                        .onGloballyPositioned { onImageBounds(it.boundsInRoot()) }
                        .clip(PlayerTheme.StageShape)
                        .background(PlayerTheme.Hairline),
            ) {
                NextUpArtwork(image, Modifier.fillMaxSize())
                CountdownOverlay(countdownSeconds, countdownProgress)
                // Above the fill, so it is never covered
                if (focused) {
                    Box(Modifier.fillMaxSize().border(2.dp, Color.White, PlayerTheme.StageShape))
                }
            }
            Column(
                verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
                modifier =
                    Modifier
                        .fillMaxHeight()
                        .weight(1f),
            ) {
                overline?.let {
                    Text(
                        text = it,
                        color = PlayerTheme.ContentMuted,
                        fontSize = AppText.Note,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = title,
                    fontSize = AppText.Heading,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = metadata,
                    color = PlayerTheme.ContentMuted,
                    fontSize = AppText.Note,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                description?.let {
                    Text(
                        text = it,
                        color = PlayerTheme.ContentMuted,
                        fontSize = AppText.Note,
                        lineHeight = AppText.NoteLine,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 3.dp),
                    )
                }
            }
        }
    }
}

/**
 * In the place of [NextUpEpisode] when nothing starts before someone answers: the same preview, without
 * countdown, & the two answers
 */
@Composable
fun StillWatchingCard(
    title: String,
    metadata: String,
    image: NextUpImage,
    onContinue: () -> Unit,
    onExit: () -> Unit,
    onImageBounds: (Rect) -> Unit,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester = remember { FocusRequester() },
) {
    LaunchedEffect(Unit) { focusRequester.tryRequestFocus() }
    Row(
        horizontalArrangement = Arrangement.spacedBy(20.dp),
        modifier = modifier.testTag("still_watching"),
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxHeight()
                    .aspectRatio(image.aspectRatio, matchHeightConstraintsFirst = true)
                    .onGloballyPositioned { onImageBounds(it.boundsInRoot()) }
                    .clip(PlayerTheme.StageShape)
                    .background(PlayerTheme.Hairline),
        ) {
            NextUpArtwork(image, Modifier.fillMaxSize())
        }
        Column(
            verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
            modifier =
                Modifier
                    .fillMaxHeight()
                    .weight(1f),
        ) {
            Text(
                text = stringResource(R.string.personal_still_watching),
                color = PlayerTheme.Content,
                fontSize = AppText.Heading,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = title,
                color = PlayerTheme.Content,
                fontSize = AppText.Note,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = metadata,
                color = PlayerTheme.ContentMuted,
                fontSize = AppText.Note,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            NamedKeys(
                height = PlayerKeyHeight,
                modifier = Modifier.padding(top = 6.dp),
                keys =
                    listOf(
                        ActionKey(
                            icon = R.drawable.baseline_play_arrow_24,
                            label = stringResource(R.string.personal_still_watching_continue),
                            testTag = "still_watching_continue",
                            modifier =
                                Modifier.focusRequester(focusRequester).focusProperties {
                                    // The video above has ended: there is nothing else to reach
                                    up = FocusRequester.Cancel
                                    down = FocusRequester.Cancel
                                    left = FocusRequester.Cancel
                                },
                            onClick = onContinue,
                        ),
                        ActionKey(
                            icon = R.drawable.personal_ic_exit,
                            label = stringResource(R.string.personal_still_watching_exit),
                            testTag = "still_watching_exit",
                            modifier =
                                Modifier.focusProperties {
                                    up = FocusRequester.Cancel
                                    down = FocusRequester.Cancel
                                    right = FocusRequester.Cancel
                                },
                            onClick = onExit,
                        ),
                    ),
            )
        }
    }
}

/**
 * Over the preview image: a white veil filling it from left to right with the seconds left in the middle,
 * or a play icon when nothing starts by itself
 */
@Composable
fun CountdownOverlay(
    seconds: Long?,
    progress: () -> Float,
    modifier: Modifier = Modifier,
) {
    Box(contentAlignment = Alignment.Center, modifier = modifier.fillMaxSize()) {
        if (seconds != null) {
            Box(
                Modifier
                    .fillMaxSize()
                    .testTag("countdown_fill")
                    .drawBehind {
                        drawRect(PlayerTheme.CountdownFill, size = size.copy(width = size.width * progress()))
                    },
            )
            Text(
                text = seconds.toString(),
                color = Color.White,
                fontSize = 40.sp,
                fontWeight = FontWeight.SemiBold,
                // Only a shadow, to stay readable on bright images
                style = TextStyle(shadow = Shadow(Color.Black.copy(alpha = .6f), blurRadius = 12f)),
                modifier = Modifier.testTag("countdown_seconds"),
            )
        } else {
            Icon(
                painter = painterResource(R.drawable.baseline_play_arrow_24),
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(44.dp).testTag("next_up_play"),
            )
        }
    }
}
