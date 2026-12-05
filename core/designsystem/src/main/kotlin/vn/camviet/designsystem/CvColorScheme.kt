package vn.camviet.designsystem

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Raw palette "Mekong" (DESIGN_SYSTEM.md §3). Do not use these directly in screens:
 * read semantic tokens from [CvTheme.colors] so dark mode keeps working.
 */
object CvPalette {
    // Mekong teal: brand / main learning action.
    val Teal10 = Color(0xFF00363A)
    val Teal20 = Color(0xFF053A3D)
    val Teal30 = Color(0xFF0B4F52)
    val Teal40 = Color(0xFF0E6B6F)
    val Teal80 = Color(0xFF6FD3CC)
    val Teal90 = Color(0xFFCDEDEA)
    val Teal95 = Color(0xFFB6F0EA)

    // Ink indigo: secondary navigation.
    val Indigo20 = Color(0xFF1B2466)
    val Indigo40 = Color(0xFF3A4A9F)
    val Indigo80 = Color(0xFFB9C3FF)
    val Indigo90 = Color(0xFFE0E3FF)
    val Indigo30 = Color(0xFF2B387F)

    // Sunstone gold: highlights, streaks, rewards. Never the only signal.
    val Gold30 = Color(0xFF6B3F00)
    val Gold60 = Color(0xFFF2A93B)
    val Gold80 = Color(0xFFF6BE6A)
    val Gold90 = Color(0xFFFFE3B8)
    val Gold20 = Color(0xFF4A2C00)

    val Green20 = Color(0xFF0B3D22)
    val Green30 = Color(0xFF0F4A2B)
    val Green40 = Color(0xFF1D7A47)
    val Green80 = Color(0xFF7EDC9F)
    val Green90 = Color(0xFFD3F1DD)
    val Green95 = Color(0xFFC3F2D2)

    val Red20 = Color(0xFF5F120D)
    val Red30 = Color(0xFF6B1A13)
    val Red40 = Color(0xFFB3261E)
    val Red80 = Color(0xFFFFB4AB)
    val Red90 = Color(0xFFFBDDD9)
    val Red95 = Color(0xFFFFDAD5)

    // Slate neutrals (slightly green-tinted to sit with teal).
    val Ink = Color(0xFF14212B)
    val Slate60 = Color(0xFF4A5A63)
    val Slate50 = Color(0xFF7B8A92)
    val Slate90 = Color(0xFFDCE3E5)
    val Slate95 = Color(0xFFEDF1F2)
    val Mist = Color(0xFFF5F7F6)

    // Rice-paper sand (approved illustration style A "Mekong phẳng", Figma home mock-up).
    val Sand = Color(0xFFF7F1E3)
    val SandSurface = Color(0xFFFFFDF8)
    val SandVariant = Color(0xFFF0E9D8)
    val SandLine = Color(0xFFE6DCC8)
    val White = Color(0xFFFFFFFF)
    val Night = Color(0xFF0F171C)
    val NightSurface = Color(0xFF172228)
    val NightSurfaceHigh = Color(0xFF213037)
    val NightOutline = Color(0xFF7F9097)
    val NightOnSurface = Color(0xFFE3EAEC)
    val NightOnSurfaceVariant = Color(0xFFA9B8BF)

    // Ad container: lavender grey, deliberately unlike any learning colour (§4).
    val AdLight = Color(0xFFE9E6F0)
    val AdLightBorder = Color(0xFF8E8899)
    val AdLightOn = Color(0xFF3B4248)
    val AdDark = Color(0xFF2A2833)
    val AdDarkBorder = Color(0xFF8E8899)
    val AdDarkOn = Color(0xFFD4CFDC)
}

/**
 * Semantic colour tokens. Names map 1:1 to DESIGN_SYSTEM.md §3 (`color.primary` → [primary], …).
 * Every `onX` token reaches WCAG AA (≥ 4.5:1) on `X`; checked by CvColorContrastTest.
 */
@Immutable
data class CvColorScheme(
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val secondary: Color,
    val onSecondary: Color,
    val secondaryContainer: Color,
    val onSecondaryContainer: Color,
    val accent: Color,
    val onAccent: Color,
    val accentContainer: Color,
    val onAccentContainer: Color,
    val success: Color,
    val onSuccess: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    val error: Color,
    val onError: Color,
    val errorContainer: Color,
    val onErrorContainer: Color,
    val background: Color,
    val onBackground: Color,
    val surface: Color,
    val onSurface: Color,
    val surfaceVariant: Color,
    val onSurfaceVariant: Color,
    val outline: Color,
    val outlineVariant: Color,
    val adContainer: Color,
    val onAdContainer: Color,
    val adBorder: Color,
    val isDark: Boolean,
)

val CvLightColors = CvColorScheme(
    primary = CvPalette.Teal40,
    onPrimary = CvPalette.White,
    primaryContainer = CvPalette.Teal90,
    onPrimaryContainer = CvPalette.Teal20,
    secondary = CvPalette.Indigo40,
    onSecondary = CvPalette.White,
    secondaryContainer = CvPalette.Indigo90,
    onSecondaryContainer = CvPalette.Indigo20,
    accent = CvPalette.Gold60,
    onAccent = CvPalette.Ink,
    accentContainer = CvPalette.Gold90,
    onAccentContainer = CvPalette.Gold30,
    success = CvPalette.Green40,
    onSuccess = CvPalette.White,
    successContainer = CvPalette.Green90,
    onSuccessContainer = CvPalette.Green20,
    error = CvPalette.Red40,
    onError = CvPalette.White,
    errorContainer = CvPalette.Red90,
    onErrorContainer = CvPalette.Red20,
    background = CvPalette.Sand,
    onBackground = CvPalette.Ink,
    surface = CvPalette.SandSurface,
    onSurface = CvPalette.Ink,
    surfaceVariant = CvPalette.SandVariant,
    onSurfaceVariant = CvPalette.Slate60,
    outline = CvPalette.Slate50,
    outlineVariant = CvPalette.SandLine,
    adContainer = CvPalette.AdLight,
    onAdContainer = CvPalette.AdLightOn,
    adBorder = CvPalette.AdLightBorder,
    isDark = false,
)

val CvDarkColors = CvColorScheme(
    primary = CvPalette.Teal80,
    onPrimary = CvPalette.Teal10,
    primaryContainer = CvPalette.Teal30,
    onPrimaryContainer = CvPalette.Teal95,
    secondary = CvPalette.Indigo80,
    onSecondary = CvPalette.Indigo20,
    secondaryContainer = CvPalette.Indigo30,
    onSecondaryContainer = CvPalette.Indigo90,
    accent = CvPalette.Gold80,
    onAccent = CvPalette.Gold20,
    accentContainer = CvPalette.Gold30,
    onAccentContainer = CvPalette.Gold90,
    success = CvPalette.Green80,
    onSuccess = CvPalette.Green20,
    successContainer = CvPalette.Green30,
    onSuccessContainer = CvPalette.Green95,
    error = CvPalette.Red80,
    onError = CvPalette.Red20,
    errorContainer = CvPalette.Red30,
    onErrorContainer = CvPalette.Red95,
    background = CvPalette.Night,
    onBackground = CvPalette.NightOnSurface,
    surface = CvPalette.NightSurface,
    onSurface = CvPalette.NightOnSurface,
    surfaceVariant = CvPalette.NightSurfaceHigh,
    onSurfaceVariant = CvPalette.NightOnSurfaceVariant,
    outline = CvPalette.NightOutline,
    outlineVariant = CvPalette.NightSurfaceHigh,
    adContainer = CvPalette.AdDark,
    onAdContainer = CvPalette.AdDarkOn,
    adBorder = CvPalette.AdDarkBorder,
    isDark = true,
)

val LocalCvColors = staticCompositionLocalOf { CvLightColors }

/** WCAG 2.x relative luminance contrast ratio (1.0–21.0). */
fun contrastRatio(a: Color, b: Color): Double {
    fun lin(c: Float): Double = if (c <= 0.03928f) c / 12.92 else Math.pow((c + 0.055) / 1.055, 2.4)
    fun lum(c: Color) = 0.2126 * lin(c.red) + 0.7152 * lin(c.green) + 0.0722 * lin(c.blue)
    val la = lum(a)
    val lb = lum(b)
    return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
}
