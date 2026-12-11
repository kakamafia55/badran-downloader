package com.badran.downloader.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.badran.downloader.R

/** Colours for one mode. The rest of the app reads them through the composable getters below. */
data class Palette(
    val ink: Color,
    val surface: Color,
    val textMain: Color,
    val textMuted: Color,
    val hairline: Color
)

val DarkPalette = Palette(
    ink = Color(0xFF06070D),
    surface = Color(0xFF11131C),
    textMain = Color(0xFFF6F7FB),
    textMuted = Color(0xFF9BA1B8),
    hairline = Color(0x14FFFFFF)
)

val LightPalette = Palette(
    ink = Color(0xFFF6F7FC),
    surface = Color(0xFFFFFFFF),
    textMain = Color(0xFF0E1220),
    textMuted = Color(0xFF5F6678),
    hairline = Color(0x14000000)
)

val LocalPalette = staticCompositionLocalOf { DarkPalette }

val Violet = Color(0xFF8C6BFF)
val Blue = Color(0xFF3FA9FF)
val Green = Color(0xFF2BD98A)

val Ink: Color @Composable get() = LocalPalette.current.ink
val Surface1: Color @Composable get() = LocalPalette.current.surface
val TextMain: Color @Composable get() = LocalPalette.current.textMain
val TextMuted: Color @Composable get() = LocalPalette.current.textMuted
val Hairline: Color @Composable get() = LocalPalette.current.hairline

val BrandBrush: Brush @Composable get() = Brush.linearGradient(listOf(Violet, Blue))

val Cairo = FontFamily(
    Font(R.font.cairo, FontWeight.Normal),
    Font(R.font.cairo, FontWeight.Medium),
    Font(R.font.cairo, FontWeight.SemiBold),
    Font(R.font.cairo, FontWeight.Bold),
    Font(R.font.cairo, FontWeight.ExtraBold)
)

@Composable
fun BadranTheme(dark: Boolean = true, content: @Composable () -> Unit) {
    val palette = if (dark) DarkPalette else LightPalette
    CompositionLocalProvider(LocalPalette provides palette) {
        MaterialTheme(
            colorScheme = if (dark) {
                darkColorScheme(
                    primary = Violet,
                    secondary = Blue,
                    background = palette.ink,
                    surface = palette.surface,
                    onPrimary = Color.White,
                    onBackground = palette.textMain,
                    onSurface = palette.textMain
                )
            } else {
                lightColorScheme(
                    primary = Violet,
                    secondary = Blue,
                    background = palette.ink,
                    surface = palette.surface,
                    onPrimary = Color.White,
                    onBackground = palette.textMain,
                    onSurface = palette.textMain
                )
            },
            typography = cairoTypography(),
            content = content
        )
    }
}

private fun cairoTypography(): Typography {
    val base = Typography()
    return base.copy(
        displayLarge = base.displayLarge.copy(fontFamily = Cairo),
        displayMedium = base.displayMedium.copy(fontFamily = Cairo),
        displaySmall = base.displaySmall.copy(fontFamily = Cairo),
        headlineLarge = base.headlineLarge.copy(fontFamily = Cairo),
        headlineMedium = base.headlineMedium.copy(fontFamily = Cairo),
        headlineSmall = base.headlineSmall.copy(fontFamily = Cairo),
        titleLarge = base.titleLarge.copy(fontFamily = Cairo),
        titleMedium = base.titleMedium.copy(fontFamily = Cairo),
        titleSmall = base.titleSmall.copy(fontFamily = Cairo),
        bodyLarge = base.bodyLarge.copy(fontFamily = Cairo),
        bodyMedium = base.bodyMedium.copy(fontFamily = Cairo),
        bodySmall = base.bodySmall.copy(fontFamily = Cairo),
        labelLarge = base.labelLarge.copy(fontFamily = Cairo),
        labelMedium = base.labelMedium.copy(fontFamily = Cairo),
        labelSmall = base.labelSmall.copy(fontFamily = Cairo)
    )
}
