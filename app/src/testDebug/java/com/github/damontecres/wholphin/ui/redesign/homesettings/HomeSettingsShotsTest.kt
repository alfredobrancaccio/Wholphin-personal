package com.github.damontecres.wholphin.ui.redesign.homesettings

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.test.core.app.ApplicationProvider
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.annotation.DelicateCoilApi
import coil3.asImage
import coil3.decode.DataSource
import coil3.intercept.Interceptor
import coil3.request.SuccessResult
import com.github.damontecres.wholphin.ui.redesign.scene
import org.junit.After
import org.junit.Assume.assumeNotNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog
import java.io.File

/** Screenshots of "Customize Home", saved when HOMESETTINGS_SHOTS names a folder */
@OptIn(ExperimentalTestApi::class, DelicateCoilApi::class)
@Config(sdk = [34], qualifiers = "it-w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@RunWith(RobolectricTestRunner::class)
class HomeSettingsShotsTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private val fixture = HomeSettingsFixture()
    private val folder = System.getenv("HOMESETTINGS_SHOTS")

    @Before
    fun images() {
        SingletonImageLoader.setUnsafe(
            ImageLoader
                .Builder(ApplicationProvider.getApplicationContext())
                .components {
                    add(
                        Interceptor { chain ->
                            val url = chain.request.data.toString()
                            val (width, height) = if (url.startsWith("Thumb") || url.startsWith("Backdrop")) 480 to 270 else 200 to 300
                            SuccessResult(scene(url, width, height).asImage(), chain.request, DataSource.MEMORY)
                        },
                    )
                }.build(),
        )
    }

    @After
    fun reset() {
        SingletonImageLoader.reset()
    }

    private fun back(times: Int = 1) =
        repeat(times) {
            if (ShadowDialog.getLatestDialog()?.isShowing == true) {
                press(Key.Back)
            } else {
                composeTestRule.runOnUiThread { fixture.back() }
                composeTestRule.waitForIdle()
            }
        }

    private fun press(
        key: Key,
        times: Int = 1,
    ) = repeat(times) {
        val roots = composeTestRule.onAllNodes(isRoot())
        roots[roots.fetchSemanticsNodes().lastIndex].performKeyInput { pressKey(key) }
        composeTestRule.waitForIdle()
    }

    private fun save(name: String) {
        composeTestRule.mainClock.advanceTimeBy(1200)
        composeTestRule.waitForIdle()
        val page =
            composeTestRule
                .onAllNodes(isRoot())[0]
                .captureToImage()
                .asAndroidBitmap()
                .copy(Bitmap.Config.ARGB_8888, true)
        ShadowDialog
            .getLatestDialog()
            ?.takeIf { it.isShowing }
            ?.window
            ?.decorView
            ?.let { it.draw(Canvas(page)) }
        File(folder, "$name.png").outputStream().use { page.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun shots() {
        assumeNotNull(folder)
        File(folder!!).mkdirs()
        composeTestRule.setContent { fixture.Page() }
        save("1_pagina")
        press(Key.DirectionDown)
        press(Key.DirectionCenter)
        save("2_menu_riga")
        press(Key.DirectionDown, 2)
        press(Key.DirectionCenter)
        save("3_modifica")
        press(Key.DirectionCenter)
        save("4_rotella")
        back(2)
        press(Key.DirectionUp, 2)
        press(Key.DirectionLeft)
        press(Key.DirectionCenter)
        save("5_opzioni")
        back()
        press(Key.DirectionRight)
        press(Key.DirectionCenter)
        save("6_salva_e_carica")
        back()
        fixture.changed.value = true
        composeTestRule.waitForIdle()
        back()
        save("7_salvare")
    }
}
