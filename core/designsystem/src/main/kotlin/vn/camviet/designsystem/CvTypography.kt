package vn.camviet.designsystem

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

/** Minimum line height multipliers (DESIGN_SYSTEM.md §2.2). */
object CvLineHeight {
    const val KHMER = 1.7f
    const val VIETNAMESE = 1.5f
}

/**
 * One script's type scale: 32 / 24 / 20 / 16 (body) / 14 / 12 sp.
 * All sizes are sp, so they follow the system font scale (up to 200%).
 */
@Immutable
data class CvTypeScale(
    val display: TextStyle,
    val headline: TextStyle,
    val title: TextStyle,
    val body: TextStyle,
    val bodyStrong: TextStyle,
    val label: TextStyle,
    val caption: TextStyle,
)

/** Khmer and Vietnamese scales. Pick by the script of the string, not by the UI locale. */
@Immutable
data class CvTypography(val km: CvTypeScale, val vi: CvTypeScale) {
    fun forScript(script: CvScript): CvTypeScale = if (script == CvScript.Khmer) km else vi

    /** Scale for [text]: Khmer if it contains any Khmer character (tallest line height wins). */
    fun forText(text: CharSequence): CvTypeScale = if (CvScripts.containsKhmer(text)) km else vi
}

// Line height is never trimmed: extra leading stays above the first line and below the last,
// which is where stacked Khmer vowels and Vietnamese tone marks need room.
private val NoTrim = LineHeightStyle(
    alignment = LineHeightStyle.Alignment.Center,
    trim = LineHeightStyle.Trim.None,
)

private fun scale(script: CvScript, lineHeight: Float): CvTypeScale {
    val family = CvFonts.forScript(script)
    val platform = if (script == CvScript.Khmer) KhmerPlatformStyle else VietnamesePlatformStyle
    fun style(size: TextUnit, weight: FontWeight, tracking: TextUnit = 0.sp) = TextStyle(
        fontFamily = family,
        fontWeight = weight,
        fontSize = size,
        lineHeight = lineHeight.em,
        // Khmer has no letter-case and tracking breaks cluster shaping: keep 0.
        letterSpacing = if (script == CvScript.Khmer) 0.sp else tracking,
        lineHeightStyle = NoTrim,
        platformStyle = platform,
    )
    return CvTypeScale(
        display = style(32.sp, FontWeight.Bold, (-0.25).sp),
        headline = style(24.sp, FontWeight.SemiBold),
        title = style(20.sp, FontWeight.SemiBold),
        body = style(16.sp, FontWeight.Normal),
        bodyStrong = style(16.sp, FontWeight.Medium),
        label = style(14.sp, FontWeight.Medium, 0.1.sp),
        caption = style(12.sp, FontWeight.Normal, 0.2.sp),
    )
}

val CvDefaultTypography: CvTypography by lazy {
    CvTypography(
        km = scale(CvScript.Khmer, CvLineHeight.KHMER),
        vi = scale(CvScript.Latin, CvLineHeight.VIETNAMESE),
    )
}

val LocalCvTypography = staticCompositionLocalOf { CvDefaultTypography }

/**
 * Static shortcuts kept from the Phase-1 scaffold (`CvType.bodyKm` etc.).
 * Prefer `CvTheme.typography.km.body` inside composables.
 */
object CvType {
    val bodyVi: TextStyle get() = CvDefaultTypography.vi.body
    val bodyKm: TextStyle get() = CvDefaultTypography.km.body
    val titleVi: TextStyle get() = CvDefaultTypography.vi.headline
    val titleKm: TextStyle get() = CvDefaultTypography.km.headline
}

/**
 * Mixed-script string → AnnotatedString with the right font per run
 * (e.g. a Khmer sentence that quotes a Vietnamese word). Use with a style from
 * [CvTypography.forText] so the line height fits Khmer.
 */
fun cvScriptAware(text: String, weight: FontWeight? = null): AnnotatedString = buildAnnotatedString {
    append(text)
    for (run in CvScripts.runs(text)) {
        addStyle(SpanStyle(fontFamily = CvFonts.forScript(run.script), fontWeight = weight), run.start, run.end)
    }
}
