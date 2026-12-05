package vn.camviet.designsystem

import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.PlatformTextStyle

/**
 * Khmer keeps font padding: stacked coeng + vowel signs reach below the font's hhea descent
 * (Noto Sans Khmer winDescent 707 vs hhea 293), so trimming padding would clip them on the
 * first/last line (DESIGN_SYSTEM.md §2.2).
 */
internal val KhmerPlatformStyle: PlatformTextStyle = PlatformTextStyle(includeFontPadding = true)

/** Vietnamese: no font padding; space for stacked tone marks comes from line height ≥ 1.4. */
internal val VietnamesePlatformStyle: PlatformTextStyle = PlatformTextStyle(includeFontPadding = false)

/** True when the user turned animations off (Developer options / Accessibility "Remove animations"). */
@Composable
fun rememberSystemReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
}
