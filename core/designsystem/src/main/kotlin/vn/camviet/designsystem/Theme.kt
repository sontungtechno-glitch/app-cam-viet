package vn.camviet.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

/**
 * Premium EdTech theme (DESIGN_SYSTEM.md). Colour VALUES are placeholders until
 * Phase 3 (T3-01); token NAMES are final. Fonts: Noto Sans Khmer + Be Vietnam Pro
 * to be added as res/font in T3-01 (OFL), system fonts until then.
 */
object CvColors {
    val primary = Color(0xFF1F5EFF)
    val secondary = Color(0xFF00897B)
    val success = Color(0xFF2E7D32)
    val error = Color(0xFFC62828)
    val surface = Color(0xFFFFFFFF)
    val background = Color(0xFFF6F7FB)
    /** Ad container background: must differ clearly from lesson cards (DESIGN_SYSTEM §4). */
    val adContainer = Color(0xFFECEFF1)
}

private val Light = lightColorScheme(
    primary = CvColors.primary, secondary = CvColors.secondary, error = CvColors.error,
    surface = CvColors.surface, background = CvColors.background,
)
private val Dark = darkColorScheme(primary = Color(0xFF8FB0FF), secondary = Color(0xFF4DB6AC), error = Color(0xFFEF9A9A))

/** Line height: Khmer ≥ 1.6, Vietnamese ≥ 1.4 (DESIGN_SYSTEM §2). Body min 16sp. */
object CvType {
    val bodyVi = TextStyle(fontSize = 16.sp, lineHeight = 1.5.em)
    val bodyKm = TextStyle(fontSize = 16.sp, lineHeight = 1.7.em)
    val titleVi = TextStyle(fontSize = 24.sp, lineHeight = 1.4.em, fontWeight = FontWeight.SemiBold)
    val titleKm = TextStyle(fontSize = 24.sp, lineHeight = 1.7.em, fontWeight = FontWeight.SemiBold)
}

@Composable
fun CamVietTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (dark) Dark else Light,
        typography = Typography(bodyLarge = CvType.bodyVi, titleLarge = CvType.titleVi),
        content = content,
    )
}
