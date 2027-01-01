package com.github.damontecres.wholphin.ui.playback.personal

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Design tokens of the Wholphin-Personal player, see personal/docs/DESIGN_SYSTEM.md
 *
 * The accent color is not here: it is `MaterialTheme.colorScheme.border`, so it follows the theme (violet by default).
 */
object PlayerTheme {
    val ScreenPadding = 48.dp
    val TopPadding = 24.dp
    val BottomPadding = 28.dp

    /** Space kept free above the panels, so they never cover the top controls & title */
    val PanelTopPadding = 92.dp
    val PanelGap = 8.dp

    val CapsuleHeight = 46.dp
    val IconButtonSize = 38.dp

    /** The room Play/Pause takes beside the timeline, & how large it is */
    val PlayButtonSize = 46.dp
    val PlayButtonDiameter = 52.dp
    val Surface = Color(0xF20F1012)

    val SurfaceSoft = Color(0x990F1012)
    val Hairline = Color(0x1FFFFFFF)

    /** Keys without focus, in the whole app. Approved value: #555555 at 42%, do not apply alpha again */
    val ControlSurface = Color(0xFF555555).copy(alpha = 0.42f)

    /** Corners of the video & of the next item on the Up Next screen */
    val StageRadius = 4.dp
    val StageShape = RoundedCornerShape(StageRadius)

    /** Progressive fill of the Up Next countdown. Independent from [ControlSurface] */
    val CountdownFill = Color.White.copy(alpha = 0.35f)

    /** Background behind the video on the Up Next screen */
    val Stage = Color(0xFF08090B)
    val Content = Color.White
    val ContentMuted = Color(0xB3FFFFFF)
    val FocusContainer = Color.White
    val FocusContent = Color(0xFF111214)

    val RowShape: Shape = ContinuousShape
    val ImageShape: Shape = CoverCurve

    /** Windows, panels & the other large rectangles: the curve of the covers, never another one */
    val PanelShape: Shape = ImageShape

    /** The signs over a cover & the letters of the index */
    val SmallShape = RoundedCornerShape(4.dp)

    /** Of the pages still to be redesigned: the others use [AppText][com.github.damontecres.wholphin.ui.redesign.AppText] */
    val TitleSize = 18.sp
    val BodySize = 14.sp
    val CaptionSize = 12.sp

    /** Animation durations, see personal/docs/DESIGN_SYSTEM.md. Compose applies the system animation scale to them */
    const val FOCUS_MS = 180
    const val LABEL_MS = 120
    const val PANEL_MS = 200
    const val OVERLAY_IN_MS = 180
    const val OVERLAY_OUT_MS = 220
    const val UP_NEXT_MS = 400
    const val EXPAND_MS = 650
    const val CROSSFADE_MS = 400

    /** How long a pause must last, with the controls visible, before the pause screen fades in */
    const val PAUSE_DELAY_MS = 2_000L
    const val PAUSE_IN_MS = 600
}
