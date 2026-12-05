package vn.camviet.designsystem

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertTrue
import org.junit.Test

/** WCAG AA: text pairs ≥ 4.5:1, non-text UI (outline, ad border) ≥ 3:1 (DESIGN_SYSTEM.md §3). */
class CvColorContrastTest {
    private fun textPairs(s: CvColorScheme): Map<String, Pair<Color, Color>> = mapOf(
        "onPrimary/primary" to (s.onPrimary to s.primary),
        "onPrimaryContainer/primaryContainer" to (s.onPrimaryContainer to s.primaryContainer),
        "onSecondary/secondary" to (s.onSecondary to s.secondary),
        "onSecondaryContainer/secondaryContainer" to (s.onSecondaryContainer to s.secondaryContainer),
        "onAccent/accent" to (s.onAccent to s.accent),
        "onAccentContainer/accentContainer" to (s.onAccentContainer to s.accentContainer),
        "onSuccess/success" to (s.onSuccess to s.success),
        "onSuccessContainer/successContainer" to (s.onSuccessContainer to s.successContainer),
        "onError/error" to (s.onError to s.error),
        "onErrorContainer/errorContainer" to (s.onErrorContainer to s.errorContainer),
        "onBackground/background" to (s.onBackground to s.background),
        "onSurface/surface" to (s.onSurface to s.surface),
        "onSurfaceVariant/surface" to (s.onSurfaceVariant to s.surface),
        "onSurfaceVariant/surfaceVariant" to (s.onSurfaceVariant to s.surfaceVariant),
        "onSurfaceVariant/background" to (s.onSurfaceVariant to s.background),
        "primary/surface (text buttons)" to (s.primary to s.surface),
        "primary/background" to (s.primary to s.background),
        "secondary/surface (speaker name)" to (s.secondary to s.surface),
        "onAdContainer/adContainer" to (s.onAdContainer to s.adContainer),
    )

    private fun uiPairs(s: CvColorScheme): Map<String, Pair<Color, Color>> = mapOf(
        "outline/surface" to (s.outline to s.surface),
        "adBorder/background" to (s.adBorder to s.background),
        "success/surface" to (s.success to s.surface),
        "error/surface" to (s.error to s.surface),
        "success/successContainer (icon)" to (s.success to s.successContainer),
        "error/errorContainer (icon)" to (s.error to s.errorContainer),
    )

    private fun check(name: String, s: CvColorScheme) {
        val failures = textPairs(s).mapNotNull { (k, v) -> contrastRatio(v.first, v.second).takeIf { it < 4.5 }?.let { "$k=%.2f".format(it) } } +
            uiPairs(s).mapNotNull { (k, v) -> contrastRatio(v.first, v.second).takeIf { it < 3.0 }?.let { "$k=%.2f".format(it) } }
        assertTrue("$name contrast failures: $failures", failures.isEmpty())
    }

    @Test fun lightSchemeMeetsAA() = check("light", CvLightColors)
    @Test fun darkSchemeMeetsAA() = check("dark", CvDarkColors)

    @Test fun adContainerIsDistinctFromLearningSurfaces() {
        for (s in listOf(CvLightColors, CvDarkColors)) {
            for (other in listOf(s.surface, s.primary, s.primaryContainer, s.background)) {
                assertTrue(s.adContainer != other)
            }
        }
    }

    @Test fun contrastRatioReference() {
        val r = contrastRatio(Color.Black, Color.White)
        assertTrue(r > 20.9 && r < 21.1)
    }
}
