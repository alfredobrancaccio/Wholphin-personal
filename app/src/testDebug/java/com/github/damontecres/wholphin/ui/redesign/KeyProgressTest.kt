package com.github.damontecres.wholphin.ui.redesign

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.github.damontecres.wholphin.ui.theme.WholphinTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import kotlin.math.abs

/** The line of how far a title has been watched, inside the shape of its key */
@Config(sdk = [34], qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@RunWith(RobolectricTestRunner::class)
class KeyProgressTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private val parts = listOf(.01f, .05f, .5f, 1f)

    private fun show(direction: LayoutDirection) {
        composeTestRule.setContent {
            WholphinTheme {
                CompositionLocalProvider(LocalLayoutDirection provides direction) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.testTag("keys").background(PageBackground).padding(8.dp),
                    ) {
                        parts.forEachIndexed { index, part ->
                            Box(Modifier.testTag("key$index")) {
                                MainKey(label = "Riprendi", onClick = {}, progress = part, modifier = Modifier.width(220.dp))
                            }
                        }
                    }
                }
            }
        }
        composeTestRule.waitForIdle()
    }

    private fun image(tag: String): Bitmap = composeTestRule.onNodeWithTag(tag).captureToImage().asAndroidBitmap()

    private fun shot(name: String) {
        val dir = System.getenv("REDESIGN_SHOTS") ?: return
        File(dir, "$name.png").outputStream().use { image("keys").compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun brightness(color: Int) = android.graphics.Color.red(color)

    /** On the lines of the bar, what is just inside the edge of the key is the bar */
    private fun checkStart(
        tag: String,
        rtl: Boolean,
        /** With the focus the line is as dark as the page: the edge is the one of the key at rest */
        atRest: Bitmap? = null,
    ) {
        val key = image(tag)
        val edges = atRest ?: key
        val page = 11
        // xhdpi: the bar is the last 6 px
        for (y in key.height - 5 until key.height - 1) {
            val columns = if (rtl) (key.width - 1 downTo 0) else (0 until key.width)
            val edge = columns.firstOrNull { abs(brightness(edges.getPixel(it, y)) - page) > 8 } ?: continue
            val inside = if (rtl) edge - 3 else edge + 3
            // White on the key at rest, dark on the white key with the focus
            val found = brightness(key.getPixel(inside, y))
            assertTrue("$tag row $y edge $edge: $found", if (atRest != null) found < 90 else found > 180)
        }
    }

    private fun check(
        direction: LayoutDirection,
        name: String,
    ) {
        show(direction)
        shot(name)
        // The lines of the bar which even the shortest one fills
        parts.indices.forEach { checkStart("key$it", direction == LayoutDirection.Rtl) }
    }

    @Test
    fun theBarStartsFromTheEdgeOfTheKey() = check(LayoutDirection.Ltr, "barra")

    @Test
    fun withTheFocusToo() {
        show(LayoutDirection.Ltr)
        parts.indices.forEach {
            val atRest = image("key$it")
            composeTestRule.onAllNodesWithTag("resume_button")[it].performSemanticsAction(SemanticsActions.RequestFocus)
            composeTestRule.waitForIdle()
            shot("barra_focus$it")
            checkStart("key$it", rtl = false, atRest = atRest)
        }
    }

    @Test
    fun alsoRightToLeft() = check(LayoutDirection.Rtl, "barra_rtl")
}
