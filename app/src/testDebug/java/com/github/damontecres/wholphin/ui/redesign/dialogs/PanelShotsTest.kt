package com.github.damontecres.wholphin.ui.redesign.dialogs

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.data.model.PlaylistInfo
import com.github.damontecres.wholphin.ui.components.ConfirmDialog
import com.github.damontecres.wholphin.ui.components.DialogItem
import com.github.damontecres.wholphin.ui.components.DialogPopup
import com.github.damontecres.wholphin.ui.data.ItemDetailsDialog
import com.github.damontecres.wholphin.ui.data.ItemDetailsDialogInfo
import com.github.damontecres.wholphin.ui.detail.ConfirmMediaTypeDialog
import com.github.damontecres.wholphin.ui.detail.PlaylistDialog
import com.github.damontecres.wholphin.ui.detail.PlaylistLoadingState
import com.github.damontecres.wholphin.ui.redesign.NewLook
import com.github.damontecres.wholphin.ui.redesign.search.VoicePanel
import com.github.damontecres.wholphin.ui.redesign.settings.LicenseContent
import com.github.damontecres.wholphin.ui.redesign.settings.UpdateContent
import com.github.damontecres.wholphin.ui.theme.WholphinTheme
import com.mikepenz.aboutlibraries.entity.Library
import com.mikepenz.aboutlibraries.entity.License
import org.jellyfin.sdk.model.api.MediaType
import org.junit.Assume.assumeTrue
import org.junit.BeforeClass
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog
import java.io.File
import java.util.UUID

/** Pictures of the windows in the new look, only drawn when PANEL_SHOTS names a folder */
@Config(sdk = [34], qualifiers = "it-w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@RunWith(RobolectricTestRunner::class)
class PanelShotsTest {
    companion object {
        @BeforeClass
        @JvmStatic
        fun onlyWhenAsked() = assumeTrue(System.getenv("PANEL_SHOTS") != null)
    }

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun picture(
        name: String,
        window: @Composable () -> Unit,
    ) {
        composeTestRule.setContent {
            WholphinTheme {
                NewLook {
                    CompositionLocalProvider(LocalPanelWindows provides true) {
                        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) { window() }
                    }
                }
            }
        }
        composeTestRule.waitForIdle()
        val folder = File(System.getenv("PANEL_SHOTS")!!).apply { mkdirs() }
        val page =
            composeTestRule
                .onAllNodes(isRoot())[0]
                .captureToImage()
                .asAndroidBitmap()
                .copy(Bitmap.Config.ARGB_8888, true)
        ShadowDialog.getLatestDialog()?.window?.decorView?.let {
            val canvas = android.graphics.Canvas(page)
            canvas.drawColor(0x99000000.toInt())
            // A window as small as its content sits in the middle of the screen
            canvas.translate((page.width - it.width) / 2f, (page.height - it.height) / 2f)
            it.draw(canvas)
        }
        File(folder, "$name.png").outputStream().use { page.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun list() =
        picture("finestra-elenco") {
            DialogPopup(
                showDialog = true,
                title = "Riproduci trailer",
                dialogItems =
                    listOf(
                        DialogItem("Trailer ufficiale") {},
                        DialogItem("Secondo trailer") {},
                        DialogItem.divider(),
                        DialogItem("Dietro le quinte") {},
                    ),
                onDismissRequest = {},
                waitToLoad = false,
            )
        }

    @Test
    fun question() =
        picture("finestra-conferma") {
            ConfirmDialog("Segnare tutta la serie come vista?", "Vale per tutti gli episodi", {}, {})
        }

    @Test
    fun text() =
        picture("finestra-informazioni") {
            ItemDetailsDialog(
                info =
                    ItemDetailsDialogInfo(
                        title = "Film inventato",
                        overview = "Una trama inventata per la schermata. ".repeat(12),
                        genres = listOf("Avventura", "Commedia"),
                        files = emptyList(),
                        studios = listOf("Studio di prova"),
                    ),
                showFilePath = false,
                onDismissRequest = {},
            )
        }

    @Test
    fun playlists() =
        picture("playlist") {
            PlaylistDialog(
                title = "Aggiungi a playlist",
                state =
                    PlaylistLoadingState.Success(
                        listOf(
                            PlaylistInfo(UUID(1, 1), "Serata", 3, MediaType.VIDEO),
                            PlaylistInfo(UUID(1, 2), "Da rivedere", 12, MediaType.VIDEO),
                        ),
                        "",
                    ),
                onDismissRequest = {},
                onClick = {},
                onSearch = {},
                createEnabled = true,
                onCreatePlaylist = {},
            )
        }

    @Test
    fun playAs() = picture("riproduci_come") { ConfirmMediaTypeDialog({}, {}) }

    @Test
    fun voice() = picture("voce") { VoicePanel(.5f, "", false, false, null, false, {}, {}) }

    @Test
    fun voiceError() = picture("voce_errore") { VoicePanel(0f, "", false, false, "Errore di rete", true, {}, {}) }

    @Test
    fun licenses() =
        picture("licenze") {
            LicenseContent(
                List(9) {
                    Library(
                        uniqueId = "libreria:$it",
                        artifactVersion = "1.$it.0",
                        name = "Libreria $it",
                        description = null,
                        website = null,
                        developers = emptyList(),
                        organization = null,
                        scm = null,
                        licenses = setOf(License("Apache License 2.0", null, hash = "a")),
                    )
                },
            )
        }

    @Test
    fun update() =
        picture("aggiornamento") {
            UpdateContent("v1.0.0", "v1.1.0", {}, {}) { Text("Novità di esempio di questa versione.") }
        }
}
