package com.github.damontecres.wholphin.ui.redesign

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.github.damontecres.wholphin.ui.playback.personal.CoverCurve
import com.github.damontecres.wholphin.ui.playback.personal.PlayerTheme
import com.github.damontecres.wholphin.ui.playback.personal.path
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Windows & panels have the curve of the covers, and what is inside them stays inside it */
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@RunWith(RobolectricTestRunner::class)
class PanelShapeTest {
    @Test
    fun theSameCurveAsTheCovers() {
        assertSame(CoverCurve, PlayerTheme.PanelShape)
        assertSame(PlayerTheme.ImageShape, PlayerTheme.PanelShape)
    }

    /**
     * The smallest paddings of what is drawn with no clip are those of the rows of a panel & of the
     * text of the plot with the focus: 4 dp down, 8 dp across
     */
    @Test
    fun theCornerIsCurvedAndThePaddingsStayInside() {
        // Pixels as dp
        listOf(Size(380f, 300f), Size(680f, 440f), Size(180f, 60f), Size(616f, 100f)).forEach { size ->
            val path = PlayerTheme.PanelShape.createOutline(size, LayoutDirection.Ltr, Density(1f)).path()
            val region = android.graphics.Region()
            region.setPath(
                path.asAndroidPath(),
                android.graphics.Region(0, 0, size.width.toInt(), size.height.toInt()),
            )

            fun inside(at: Offset) = region.contains(at.x.toInt(), at.y.toInt())
            assertFalse(inside(Offset(0f, 0f)))
            assertFalse(inside(Offset(size.width - 1, size.height - 1)))
            assertTrue(inside(Offset(8f, 4f)))
            assertTrue(inside(Offset(size.width - 9, size.height - 5)))
        }
    }
}
