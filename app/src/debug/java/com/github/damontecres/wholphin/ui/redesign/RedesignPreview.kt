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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.preferences.AppThemeColors
import com.github.damontecres.wholphin.preferences.BackdropStyle
import com.github.damontecres.wholphin.services.BackdropResult
import com.github.damontecres.wholphin.ui.nav.Backdrop
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import com.github.damontecres.wholphin.ui.theme.WholphinTheme

data class PreviewContent(
    val title: String = "Il faro sulla scogliera",
    val plot: String? =
        "Dopo anni lontano, una cartografa torna sull'isola dove è cresciuta per completare la mappa " +
            "lasciata a metà da suo padre, e scopre che la costa non è più quella che ricordava. " +
            "Con l'aiuto del guardiano del faro ripercorre ogni cala prima dell'inverno.",
    val kicker: String? = null,
    val badges: List<Badge> = listOf(Badge("4K"), Badge("HDR"), Badge("5.1")),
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

/** What the story shows for a card */
private data class PreviewItem(
    val title: String,
    val plot: String,
    val details: String,
    val badges: List<Badge>,
)

private val previewItems =
    listOf(
        "La marea lunga",
        "Le saline",
        "Nebbia sul molo",
        "L'ultimo traghetto",
        "Vento di terra",
        "La casa del guardiano",
        "Scirocco",
    ).mapIndexed { index, title ->
        PreviewItem(
            title = title,
            // Short, long and missing plots: the title must stay where it is
            plot =
                when (index % 3) {
                    0 -> "Trama di esempio di «$title»: il racconto in alto segue la scheda con il focus."
                    1 -> "Trama breve."
                    else -> ""
                },
            details = "${2016 + index}  ·  1 h ${40 + index} min",
            badges = if (index % 2 == 0) listOf(Badge("HD"), Badge("5.1")) else listOf(Badge("4K")),
        )
    }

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
        // The card with the focus, the story follows it while a row is lifted
        var focusedItem by remember { mutableStateOf<PreviewItem?>(null) }

        fun posters(
            key: String,
            title: String,
            width: Dp,
            height: Dp,
        ) = LiftRow(key, mediaRowHeight(height, content.showLabels, fontScale)) {
            MediaRow(title = title, items = previewItems, key = { it }, spacing = content.cardSpacing) { index, item, modifier ->
                MediaCard(
                    width = width,
                    height = height,
                    onClick = {},
                    onLongClick = {},
                    title = item.title,
                    subtitle = item.details,
                    showLabels = content.showLabels,
                    modifier = modifier.onFocusChanged { if (it.isFocused) focusedItem = item },
                ) { SampleImage(index) }
            }
        }

        LiftLayout(
            backdrop = {
                // The colors of Wholphin's backdrop: the image needs a server
                Box(Modifier.fillMaxSize().background(androidx.tv.material3.MaterialTheme.colorScheme.background))
                if (content.hasBackdrop) {
                    Backdrop(
                        BackdropResult(
                            "preview",
                            null,
                            primaryColor = Color(0x661F4057),
                            secondaryColor = Color(0x668A5A6E),
                            tertiaryColor = Color(0x59D99A6C),
                        ),
                        false,
                        BackdropStyle.BACKDROP_DYNAMIC_COLOR,
                    )
                }
            },
            story = { lifted, level ->
                val item = focusedItem.takeIf { lifted }
                val details = item?.details ?: "2024  ·  2 h 14 min  ·  16+"
                Story(
                    title = item?.title ?: content.title,
                    compact = lifted,
                    level = level,
                    kicker = content.kicker.takeIf { item == null },
                    plot = if (item != null) item.plot else content.plot,
                    onClickPlot = {},
                    badges = item?.badges ?: content.badges,
                    details = { Text(details, color = PlayerTheme.Content, fontSize = PlayerTheme.BodySize) },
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
                    ActionKeys(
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
                        posters("collection", "Dalla stessa raccolta", 128.dp * (16f / 9f), 128.dp),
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
