package com.github.damontecres.wholphin.ui.redesign

// Previews of the common base of the redesign. Sample data, debug builds only

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.preferences.AppThemeColors
import com.github.damontecres.wholphin.ui.playback.personal.ControlsCapsule
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import com.github.damontecres.wholphin.ui.theme.WholphinTheme

data class PreviewContent(
    val title: String = "Il faro sulla scogliera",
    val plot: String? =
        "Dopo anni lontano, una cartografa torna sull'isola dove è cresciuta per completare la mappa " +
            "lasciata a metà da suo padre, e scopre che la costa non è più quella che ricordava. " +
            "Con l'aiuto del guardiano del faro ripercorre ogni cala prima dell'inverno.",
    val kicker: String? = null,
    val badges: List<String> = listOf("4K", "HDR", "5.1"),
    val hasBackdrop: Boolean = true,
    val resumable: Boolean = true,
    val trailerCount: Int = 1,
    val versionCount: Int = 2,
    /** The user's card sizes: the app's defaults */
    val cardHeight: Dp = 172.dp,
    val cardSpacing: Dp = 16.dp,
    val showLabels: Boolean = true,
    val rows: Boolean = true,
)

private val artwork =
    listOf(
        Color(0xFF2B5876) to Color(0xFF4E4376),
        Color(0xFF134E5E) to Color(0xFF71B280),
        Color(0xFF614385) to Color(0xFF516395),
        Color(0xFF373B44) to Color(0xFF4286F4),
        Color(0xFF603813) to Color(0xFFB29F94),
    )

@Composable
private fun SampleImage(index: Int) {
    val (a, b) = artwork[index % artwork.size]
    Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(a, b))))
}

@Composable
fun RedesignPreview(
    content: PreviewContent = PreviewContent(),
    theme: AppThemeColors = AppThemeColors.PURPLE,
) {
    WholphinTheme(appThemeColors = theme) {
        val fontScale = LocalDensity.current.fontScale
        val resume = remember { FocusRequester() }
        var favorite by remember { mutableStateOf(true) }
        val names = listOf("Anna Ferri", "Luca Moretti", "Sara Conti", "Paolo Gallo", "Irene Riva", "Marco Villa", "Elena Sala")

        fun posters(
            key: String,
            title: String,
            width: Dp,
            height: Dp,
        ) = LiftRow(key, mediaRowHeight(height, content.showLabels, fontScale)) {
            MediaRow(title = title, items = names, spacing = content.cardSpacing) { index, name, modifier ->
                MediaCard(
                    width = width,
                    height = height,
                    onClick = {},
                    onLongClick = {},
                    title = name,
                    subtitle = "Sottotitolo",
                    showLabels = content.showLabels,
                    modifier = modifier,
                ) { SampleImage(index) }
            }
        }

        LiftLayout(
            backdrop = {
                // Stands for RedesignBackdrop, which needs a server's image
                if (content.hasBackdrop) {
                    Box(
                        Modifier.fillMaxSize().background(
                            Brush.linearGradient(listOf(Color(0xFF1F4057), Color(0xFF8A5A6E), Color(0xFFD99A6C))),
                        ),
                    )
                } else {
                    Box(Modifier.fillMaxSize().background(androidx.tv.material3.MaterialTheme.colorScheme.background))
                }
                BackdropScrim()
            },
            story = { lifted, level ->
                Story(
                    title = content.title,
                    compact = lifted,
                    level = level,
                    kicker = content.kicker,
                    plot = content.plot,
                    onClickPlot = {},
                    badges = content.badges,
                    details = { Text("2024  ·  2 h 14 min  ·  16+", color = PlayerTheme.Content, fontSize = PlayerTheme.BodySize) },
                )
            },
            controls = {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ResumeButton(
                        label = if (content.resumable) "Riprendi" else "Riproduci",
                        remaining = if (content.resumable) "1 h 6 min rimasti" else null,
                        progress = if (content.resumable) .5f else 0f,
                        onClick = {},
                        modifier = Modifier.focusRequester(resume),
                    )
                    ControlsCapsule(
                        detailControls(
                            resumable = content.resumable,
                            favorite = favorite,
                            watched = false,
                            trailerCount = content.trailerCount,
                            versionCount = content.versionCount,
                            onRestart = {},
                            onFavorite = { favorite = !favorite },
                            onWatched = {},
                            onTrailer = {},
                            onVersion = {},
                            onMore = {},
                        ),
                    )
                }
            },
            rows =
                if (content.rows) {
                    listOf(
                        posters("similar", "Simili", content.cardHeight * (2f / 3f), content.cardHeight),
                        posters("chapters", "Capitoli", 128.dp * (16f / 9f), 128.dp),
                    )
                } else {
                    emptyList()
                },
        )
        LaunchedEffect(Unit) { resume.requestFocus() }
    }
}

@Preview(device = "spec:width=960dp,height=540dp,dpi=320")
@Composable
private fun RedesignDefaultPreview() = RedesignPreview()

@Preview(device = "spec:width=960dp,height=540dp,dpi=320")
@Composable
private fun RedesignMissingDataPreview() =
    RedesignPreview(
        PreviewContent(plot = null, badges = emptyList(), hasBackdrop = false, resumable = false, trailerCount = 0, versionCount = 1),
        AppThemeColors.OLED_BLACK,
    )
