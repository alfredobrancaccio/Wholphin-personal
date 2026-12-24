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
import com.github.damontecres.wholphin.ui.components.ConfirmDialog
import com.github.damontecres.wholphin.ui.components.DialogItem
import com.github.damontecres.wholphin.ui.components.DialogPopup
import com.github.damontecres.wholphin.ui.data.ItemDetailsDialog
import com.github.damontecres.wholphin.ui.data.ItemDetailsDialogInfo
import com.github.damontecres.wholphin.ui.theme.WholphinTheme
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
                CompositionLocalProvider(LocalPanelWindows provides true) {
                    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) { window() }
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
}
