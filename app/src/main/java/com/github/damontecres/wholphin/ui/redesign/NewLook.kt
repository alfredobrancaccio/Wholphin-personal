package com.github.damontecres.wholphin.ui.redesign

/*
 * Wholphin-Personal redesign: letters & background of the new interface and of the player. The values
 * and the reasons are in personal/docs/DESIGN_SYSTEM.md
 */

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.tv.material3.ColorScheme
import androidx.tv.material3.LocalTextStyle
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Typography
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.preferences.PageTheme

/**
 * Instrument Sans, one file for each weight: Android 7 cannot choose the weight of a variable font.
 * What it does not have, such as Greek or Japanese, is written with the system's letters
 */
val AppFont =
    FontFamily(
        Font(R.font.instrument_sans_regular, FontWeight.Normal),
        Font(R.font.instrument_sans_medium, FontWeight.Medium),
        Font(R.font.instrument_sans_semibold, FontWeight.SemiBold),
        Font(R.font.instrument_sans_semibold, FontWeight.Bold),
    )

/** The same letters, a little narrower: only for the large titles */
val TitleFont = FontFamily(Font(R.font.instrument_sans_title, FontWeight.SemiBold))

/** The five sizes of the text. Nothing is smaller than [Note] */
object AppText {
    val Title = 54.sp
    val TitleSmall = 36.sp
    val Heading = 20.sp
    val Body = 16.sp
    val Note = 14.sp

    val BodyLine = 23.sp
    val NoteLine = 18.sp

    fun title(size: androidx.compose.ui.unit.TextUnit) =
        TextStyle(
            fontFamily = TitleFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = size,
            lineHeight = size * 1.02f,
            letterSpacing = (-0.015).em,
        )
}

/** The page behind everything, neutral */
val PageBackground = Color(0xFF0B0C0E)

/** What images & text are darkened with */
val Veil = Color(0xFF08090B)

private class Look(
    val colors: ColorScheme,
    val typography: Typography,
    val text: TextStyle,
)

/** The app's own look, for the pages which are not redesigned */
private val LocalOriginalLook = staticCompositionLocalOf<Look?> { null }

/** Whether this is drawn inside [NewLook]: what is shared with the current pages can tell */
@Composable
@ReadOnlyComposable
fun isNewLook(): Boolean = LocalOriginalLook.current != null

private fun TextStyle.inAppFont() = copy(fontFamily = AppFont, letterSpacing = 0.sp)

private fun Typography.inAppFont() =
    Typography(
        displayLarge = displayLarge.inAppFont(),
        displayMedium = displayMedium.inAppFont(),
        displaySmall = displaySmall.inAppFont(),
        headlineLarge = headlineLarge.inAppFont(),
        headlineMedium = headlineMedium.inAppFont(),
        headlineSmall = headlineSmall.inAppFont(),
        titleLarge = titleLarge.inAppFont(),
        titleMedium = titleMedium.inAppFont(),
        titleSmall = titleSmall.inAppFont(),
        bodyLarge = bodyLarge.inAppFont(),
        bodyMedium = bodyMedium.inAppFont(),
        bodySmall = bodySmall.inAppFont(),
        labelLarge = labelLarge.inAppFont(),
        labelMedium = labelMedium.inAppFont(),
        labelSmall = labelSmall.inAppFont(),
    )

/**
 * Letters & background of the new interface
 *
 * @param plain for the player: nothing is colored by the theme, only a black one stays black
 */
@Composable
fun NewLook(
    plain: Boolean = false,
    content: @Composable () -> Unit,
) {
    if (LocalOriginalLook.current != null) {
        content()
        return
    }
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    val text = LocalTextStyle.current
    val newTypography = remember(typography) { typography.inAppFont() }
    val theme = LocalPageTheme.current
    val page =
        when {
            theme == null -> if (colors.background == Color.Black) PageColors.Black else PageColors.Neutral
            plain -> if (theme == PageTheme.PAGE_BLACK) PageColors.Black else PageColors.Neutral
            else -> PageColors.of(theme)
        }
    // Not remembered: the theme keeps one scheme & changes the colors in it, so it is always equal
    val newColors =
        colors.copy(
            background = page.background,
            // What the pages still to be redesigned are drawn on
            surface = if (page.neutral) colors.surface else page.panel,
            surfaceVariant = page.emptyImage,
        )
    CompositionLocalProvider(
        LocalOriginalLook provides Look(colors, typography, text),
        LocalPageColors provides page,
    ) {
        MaterialTheme(colorScheme = newColors, typography = newTypography) {
            CompositionLocalProvider(LocalTextStyle provides text.inAppFont(), content = content)
        }
    }
}

/** Inside [NewLook], a page which stays as it is: music, live TV & photos */
@Composable
fun OriginalLook(content: @Composable () -> Unit) {
    val original = LocalOriginalLook.current
    if (original == null) {
        content()
        return
    }
    CompositionLocalProvider(LocalOriginalLook provides null) {
        MaterialTheme(colorScheme = original.colors, typography = original.typography) {
            CompositionLocalProvider(LocalTextStyle provides original.text, content = content)
        }
    }
}
