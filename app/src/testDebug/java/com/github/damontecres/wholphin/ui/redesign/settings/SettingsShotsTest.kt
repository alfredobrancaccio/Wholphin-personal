package com.github.damontecres.wholphin.ui.redesign.settings

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.tv.material3.MaterialTheme
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.preferences.AppPreference
import com.github.damontecres.wholphin.preferences.AppThemeColors
import com.github.damontecres.wholphin.ui.preferences.PreferenceScreenOption
import com.github.damontecres.wholphin.ui.redesign.LocalMainMenu
import com.github.damontecres.wholphin.ui.redesign.LocalPageTheme
import com.github.damontecres.wholphin.ui.redesign.MainMenu
import com.github.damontecres.wholphin.ui.redesign.NewLook
import com.github.damontecres.wholphin.ui.redesign.dialogs.LocalPanelWindows
import com.github.damontecres.wholphin.ui.redesign.shownPageTheme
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

/** Pictures of the new settings, only drawn when SETTINGS_SHOTS names a folder */
@OptIn(ExperimentalTestApi::class)
@Config(sdk = [34], qualifiers = "it-w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@RunWith(RobolectricTestRunner::class)
class SettingsShotsTest {
    companion object {
        @BeforeClass
        @JvmStatic
        fun onlyWhenAsked() = assumeTrue(System.getenv("SETTINGS_SHOTS") != null)
    }

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun show(
        option: PreferenceScreenOption,
        theme: AppThemeColors = AppThemeColors.PURPLE,
    ) {
        val models = SettingsModels()
        models.store.state.value = AppPreference.ThemeColors.setter(models.prefs, theme)
        composeTestRule.setContent {
            models.Provide {
                val prefs by models.store.state.collectAsState()
                WholphinTheme(appThemeColors = prefs.interfacePreferences.appThemeColors) {
                    CompositionLocalProvider(LocalPageTheme provides prefs.interfacePreferences.shownPageTheme) {
                        NewLook {
                            // As in the app, where the panels hide what is behind them
                            CompositionLocalProvider(
                                LocalMainMenu provides MainMenu(),
                                LocalPanelWindows provides true,
                                LocalSettingsBackTo provides
                                    SettingsBackTo(if (option == PreferenceScreenOption.BASIC) R.string.home else R.string.settings) {},
                            ) {
                                Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                                    AppSettingsPage(
                                        models.prefs,
                                        option,
                                        viewModel = models.preferences,
                                        updateVM = models.update,
                                        seerrVm = models.seerr,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        composeTestRule.waitForIdle()
    }

    private fun key(
        key: Key,
        times: Int = 1,
    ) = repeat(times) {
        val focused = composeTestRule.onAllNodes(isFocused())
        val target =
            if (composeTestRule.onAllNodes(isDialog()).fetchSemanticsNodes().isEmpty()) {
                composeTestRule.onAllNodes(isRoot())[0]
            } else {
                focused[focused.fetchSemanticsNodes().size - 1]
            }
        target.performKeyInput { pressKey(key) }
        composeTestRule.waitForIdle()
    }

    private fun picture(
        name: String,
        dimmed: Boolean = true,
    ) {
        val folder = File(System.getenv("SETTINGS_SHOTS")!!).apply { mkdirs() }
        // A panel is a window of its own: draw it over the page, as on the television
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
            ?.let {
                val canvas = android.graphics.Canvas(page)
                // The system dims the page behind a window, which this drawing does not
                if (dimmed) canvas.drawColor(0x99000000.toInt())
                it.draw(canvas)
            }
        File(folder, "$name.png").outputStream().use { page.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun basic() {
        show(PreferenceScreenOption.BASIC)
        picture("impostazioni")
        key(Key.DirectionLeft)
        key(Key.DirectionDown)
        picture("impostazioni-sezione")
        key(Key.DirectionRight)
        key(Key.DirectionCenter)
        key(Key.DirectionUp, 2)
        picture("impostazioni-numero")
    }

    @Test
    fun wholeTexts() {
        show(PreferenceScreenOption.BASIC)
        key(Key.DirectionLeft)
        key(Key.DirectionDown, 2)
        key(Key.DirectionRight)
        repeat(4) { line ->
            val title = "impostazioni-testi-$line"
            key(Key.DirectionRight)
            if (composeTestRule.onAllNodes(isDialog()).fetchSemanticsNodes().isNotEmpty()) {
                picture(title)
                key(Key.Back)
            }
            key(Key.DirectionDown)
        }
    }

    @Test
    fun advanced() {
        show(PreferenceScreenOption.ADVANCED)
        key(Key.DirectionDown, 3)
        key(Key.DirectionCenter)
        picture("impostazioni-scelta")
        key(Key.Back)
        picture("impostazioni-avanzate")
        key(Key.DirectionUp, 6)
        picture("impostazioni-freccia")
    }

    @Test
    fun otherTheme() {
        show(PreferenceScreenOption.BASIC, AppThemeColors.OLED_BLACK)
        picture("impostazioni-oled")
    }

    @Test
    fun themes() {
        show(PreferenceScreenOption.BASIC)
        key(Key.DirectionDown, 5)
        key(Key.DirectionCenter)
        listOf("neutro", "nero", "viola", "blu", "verde", "rosso", "marrone").forEach {
            key(Key.DirectionCenter)
            picture("tema-$it", dimmed = false)
            key(Key.DirectionDown)
        }
        key(Key.Back)
        key(Key.DirectionDown)
        key(Key.DirectionCenter)
        key(Key.DirectionDown, 2)
        key(Key.DirectionCenter)
        picture("colore-secondario", dimmed = false)
    }

    /** One picture after each press, for the video */
    @Test
    fun walk() {
        show(PreferenceScreenOption.BASIC)
        var frame = 0

        fun shot() = picture("video-%03d".format(frame++))

        fun walk(
            key: Key,
            times: Int = 1,
        ) = repeat(times) {
            key(key)
            shot()
        }
        shot()
        walk(Key.DirectionDown, 5)
        walk(Key.DirectionCenter)
        walk(Key.DirectionDown, 2)
        walk(Key.Back)
        walk(Key.DirectionLeft)
        walk(Key.DirectionDown, 3)
        walk(Key.DirectionUp, 2)
        walk(Key.DirectionRight)
        walk(Key.DirectionDown, 2)
    }
}
