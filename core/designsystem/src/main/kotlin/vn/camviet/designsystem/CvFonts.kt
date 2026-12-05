package vn.camviet.designsystem

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight

/**
 * Bundled fonts (SIL OFL 1.1, no Reserved Font Name; licences in res/raw/ofl_*.txt).
 * Static instances (not variable) so weights render identically on API 24–25.
 *
 * - Noto Sans Khmer v2.004 (notofonts/khmer): full Khmer block incl. coeng and stacked vowels.
 *   It has NO Vietnamese glyphs, so never use it for Vietnamese text.
 * - Be Vietnam Pro v1.002: full Vietnamese incl. stacked tone marks (ẫ, ỡ, Ằ).
 */
object CvFonts {
    val Khmer: FontFamily = FontFamily(
        Font(R.font.noto_sans_khmer_regular, FontWeight.Normal),
        Font(R.font.noto_sans_khmer_medium, FontWeight.Medium),
        Font(R.font.noto_sans_khmer_semibold, FontWeight.SemiBold),
        Font(R.font.noto_sans_khmer_bold, FontWeight.Bold),
    )

    val Vietnamese: FontFamily = FontFamily(
        Font(R.font.be_vietnam_pro_regular, FontWeight.Normal),
        Font(R.font.be_vietnam_pro_medium, FontWeight.Medium),
        Font(R.font.be_vietnam_pro_semibold, FontWeight.SemiBold),
        Font(R.font.be_vietnam_pro_bold, FontWeight.Bold),
    )

    fun forScript(script: CvScript): FontFamily = when (script) {
        CvScript.Khmer -> Khmer
        CvScript.Latin -> Vietnamese
    }

    /** Raw resource ids of the OFL licence texts, for an "Open-source licences" screen. */
    val licenceRawResIds: Map<String, Int> = mapOf(
        "Noto Sans Khmer" to R.raw.ofl_noto_sans_khmer,
        "Be Vietnam Pro" to R.raw.ofl_be_vietnam_pro,
    )
}
