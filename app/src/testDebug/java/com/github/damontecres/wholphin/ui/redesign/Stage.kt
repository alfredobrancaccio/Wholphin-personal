package com.github.damontecres.wholphin.ui.redesign

/*
 * What the app puts around a page of the new interface: its look & the full screen backdrop
 */

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.MaterialTheme
import com.github.damontecres.wholphin.services.BackdropWanted
import kotlinx.coroutines.flow.map
import kotlin.math.sin
import kotlin.random.Random

/** @param backdrop the title behind the page, null for none */
@Composable
fun Stage(
    backdrop: String?,
    image: (String) -> Bitmap = { scene(it, 960, 540) },
    content: @Composable () -> Unit,
) {
    val state = remember { PageBackdropState() }
    val scope = rememberCoroutineScope()
    val wanted by rememberUpdatedState(backdrop)
    LaunchedEffect(state) {
        val titles = snapshotFlow { wanted }.map { title -> title?.let { BackdropWanted(it) { _, _ -> it } } }
        state.follow(titles, scope) {
            val picture = image(it.itemId)
            BackdropImage(it.itemId, picture.asImageBitmap(), veilColor(picture), imageColors(picture).asImageBitmap())
        }
    }
    NewLook {
        val colors = MaterialTheme.colorScheme
        CompositionLocalProvider(
            LocalContentColor provides colors.onSurface,
            androidx.compose.material3.LocalContentColor provides colors.onSurface,
            LocalPageBackdrop provides state,
        ) {
            Box(Modifier.fillMaxSize().background(colors.background)) {
                PageBackdropImages(state)
                content()
            }
        }
    }
}

private val skies =
    listOf(
        Triple("#22384f", "#d98d5f", "#12202c"),
        Triple("#16302f", "#9fc2a5", "#0c1c1b"),
        Triple("#2a2440", "#c9788e", "#17132a"),
        Triple("#28323d", "#e2c48a", "#1b1a1c"),
        Triple("#0f2a44", "#7fb3cf", "#0a1a2b"),
    )

/** A made up landscape, always the same for a name: a sky, a low sun & three ranges of hills */
fun scene(
    name: String,
    width: Int,
    height: Int,
): Bitmap {
    val seed = name.hashCode()
    val (top, glow, ground) = skies[seed.mod(skies.size)]
    val random = Random(seed)
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val w = width.toFloat()
    val h = height.toFloat()
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    paint.shader = LinearGradient(0f, 0f, 0f, h * .72f, Color.parseColor(top), Color.parseColor(glow), Shader.TileMode.CLAMP)
    canvas.drawPaint(paint)
    val sun = w * (.55f + random.nextFloat() * .3f)
    paint.shader = RadialGradient(sun, h * .5f, h * .5f, 0xAAFFF1D6.toInt(), 0x00FFF1D6, Shader.TileMode.CLAMP)
    canvas.drawPaint(paint)
    paint.shader = null
    repeat(3) { range ->
        val base = h * (.56f + range * .13f)
        val phase = random.nextFloat() * 6f
        val hills =
            Path().apply {
                moveTo(0f, h)
                for (step in 0..60) {
                    val x = w * step / 60
                    val wave = sin(step * .11f * (range + 1) + phase) + .5f * sin(step * .31f + phase * 2)
                    lineTo(x, base + wave * h * .045f)
                }
                lineTo(w, h)
                close()
            }
        paint.color =
            androidx.core.graphics.ColorUtils
                .blendARGB(Color.parseColor(glow), Color.parseColor(ground), .45f + range * .27f)
        canvas.drawPath(hills, paint)
    }
    return bitmap
}

/** Where the element is at each frame while [key] is pressed for [heldMs] and then as long again to settle */
@OptIn(ExperimentalTestApi::class)
internal fun ComposeContentTestRule.topsWhile(
    tag: String,
    key: Key,
    heldMs: Long,
): List<Float> {
    val tops = mutableListOf<Float>()

    fun frames(ms: Long) =
        repeat((ms / 16).toInt()) {
            mainClock.advanceTimeByFrame()
            tops += onNodeWithTag(tag).fetchSemanticsNode().positionInRoot.y
        }
    mainClock.autoAdvance = false
    onRoot().performKeyInput { keyDown(key) }
    frames(heldMs)
    onRoot().performKeyInput { keyUp(key) }
    frames(900)
    mainClock.autoAdvance = true
    waitForIdle()
    return tops
}
