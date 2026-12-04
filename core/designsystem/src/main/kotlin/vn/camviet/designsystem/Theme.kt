package vn.camviet.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable

/**
 * Cam Viet theme (DESIGN_SYSTEM.md). Wrap every screen in it.
 *
 * @param dark dark colour scheme; defaults to the system setting.
 * @param reducedMotion collapse animation durations to 0; defaults to the system "remove animations".
 */
@Composable
fun CamVietTheme(
    dark: Boolean = isSystemInDarkTheme(),
    reducedMotion: Boolean = rememberSystemReducedMotion(),
    content: @Composable () -> Unit,
) {
    val colors = if (dark) CvDarkColors else CvLightColors
    val typography = CvDefaultTypography
    CompositionLocalProvider(
        LocalCvColors provides colors,
        LocalCvTypography provides typography,
        LocalCvMotion provides CvMotion(reducedMotion),
    ) {
        MaterialTheme(
            colorScheme = colors.toMaterial(),
            typography = typography.toMaterial(),
            shapes = Shapes(
                extraSmall = CvShapes.xs, small = CvShapes.sm, medium = CvShapes.md,
                large = CvShapes.lg, extraLarge = CvShapes.lg,
            ),
            content = content,
        )
    }
}

/** Accessors for Cam Viet tokens inside composables. */
object CvTheme {
    val colors: CvColorScheme
        @Composable @ReadOnlyComposable get() = LocalCvColors.current
    val typography: CvTypography
        @Composable @ReadOnlyComposable get() = LocalCvTypography.current
    val motion: CvMotion
        @Composable @ReadOnlyComposable get() = LocalCvMotion.current
}

/**
 * Material 3 typography is used by stock M3 widgets (dialogs, snackbars) whose text is
 * UI chrome in the user's language. The UI language is Khmer, so M3 slots get the Khmer scale.
 */
private fun CvTypography.toMaterial() = Typography(
    displaySmall = km.display,
    headlineSmall = km.headline,
    titleLarge = km.title,
    titleMedium = km.bodyStrong,
    bodyLarge = km.body,
    bodyMedium = km.label.copy(fontWeight = km.body.fontWeight),
    labelLarge = km.label,
    labelMedium = km.caption.copy(fontWeight = km.label.fontWeight),
    labelSmall = km.caption,
    bodySmall = km.caption,
)

private fun CvColorScheme.toMaterial(): ColorScheme {
    val base = if (isDark) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = primary, onPrimary = onPrimary,
        primaryContainer = primaryContainer, onPrimaryContainer = onPrimaryContainer,
        secondary = secondary, onSecondary = onSecondary,
        secondaryContainer = secondaryContainer, onSecondaryContainer = onSecondaryContainer,
        tertiary = accent, onTertiary = onAccent,
        tertiaryContainer = accentContainer, onTertiaryContainer = onAccentContainer,
        error = error, onError = onError, errorContainer = errorContainer, onErrorContainer = onErrorContainer,
        background = background, onBackground = onBackground,
        surface = surface, onSurface = onSurface,
        surfaceVariant = surfaceVariant, onSurfaceVariant = onSurfaceVariant,
        outline = outline, outlineVariant = outlineVariant,
    )
}

/** Light-scheme values under the Phase-1 names. Use [CvTheme.colors] instead (dark mode). */
@Deprecated("Use CvTheme.colors so dark mode works", ReplaceWith("CvTheme.colors"))
object CvColors {
    val primary get() = CvLightColors.primary
    val secondary get() = CvLightColors.secondary
    val success get() = CvLightColors.success
    val error get() = CvLightColors.error
    val surface get() = CvLightColors.surface
    val background get() = CvLightColors.background
    val adContainer get() = CvLightColors.adContainer
}
