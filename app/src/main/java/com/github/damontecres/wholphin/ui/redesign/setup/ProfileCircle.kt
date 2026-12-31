package com.github.damontecres.wholphin.ui.redesign.setup

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import com.github.damontecres.wholphin.ui.isNotNullOrBlank
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import com.github.damontecres.wholphin.ui.redesign.AppText
import com.github.damontecres.wholphin.ui.redesign.roundShaped

internal val ProfileSize = 120.dp

/**
 * A round profile or server with its name below. With the focus only a white outline, it does not grow
 *
 * @param color behind the initial, or behind the picture while it loads
 * @param inside drawn in the circle
 */
@Composable
internal fun RoundTile(
    name: String,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    size: Dp = ProfileSize,
    inside: @Composable BoxScope.() -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Surface(
            onClick = onClick,
            onLongClick = onLongClick,
            shape = ClickableSurfaceDefaults.shape(CircleShape),
            colors =
                ClickableSurfaceDefaults.colors(
                    containerColor = color,
                    contentColor = PlayerTheme.Content,
                    focusedContainerColor = color,
                    focusedContentColor = PlayerTheme.Content,
                    pressedContainerColor = color,
                    pressedContentColor = PlayerTheme.Content,
                ),
            border =
                ClickableSurfaceDefaults.border(
                    focusedBorder = Border(BorderStroke(3.dp, Color.White), shape = CircleShape),
                ),
            scale = ClickableSurfaceDefaults.scale(focusedScale = 1f, pressedScale = 1f),
            modifier = modifier.size(size).roundShaped(1.5.dp),
        ) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center, content = inside)
        }
        Text(
            text = name,
            color = PlayerTheme.Content,
            fontSize = AppText.Body,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.width(size),
        )
    }
}

/** The picture of a profile, or its initial when it has none or it cannot be loaded */
@Composable
internal fun ProfilePicture(
    name: String,
    imageUrl: String?,
    initialSize: Int = 44,
) {
    var failed by remember(imageUrl) { mutableStateOf(false) }
    if (imageUrl.isNotNullOrBlank() && !failed) {
        AsyncImage(
            model = imageUrl,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            onError = { failed = true },
            modifier = Modifier.fillMaxSize().clip(CircleShape),
        )
    } else {
        Text(
            text = name.firstOrNull()?.uppercase() ?: "?",
            fontSize = initialSize.sp,
            color = PlayerTheme.Content,
        )
    }
}
