package vn.camviet.designsystem

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp

/** 4dp grid (DESIGN_SYSTEM.md §3.2). */
object CvSpacing {
    val xxs = 2.dp
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 24.dp
    val xxl = 32.dp
    val xxxl = 48.dp

    /** Horizontal screen padding. */
    val screen = 20.dp
}

object CvSizes {
    /** Minimum touch target (§4). */
    val minTouch = 48.dp
    /** Minimum gap between two tappable learning controls (§4). */
    val minGapBetweenButtons = 8.dp
    /** Minimum distance between an ad and any learning button (§4). */
    val adGapFromLearning = 24.dp
    val icon = 24.dp
    val iconLarge = 32.dp
    val progressTrack = 8.dp
    val borderThin = 1.dp
    val borderFocus = 2.dp
}

/**
 * Corner radii. Learning surfaces use soft but not bubbly corners; the ad container uses
 * [ad] (square-ish) so it never looks like a lesson card or a learning button.
 */
object CvShapes {
    val xs = RoundedCornerShape(6.dp)
    val sm = RoundedCornerShape(10.dp)
    val md = RoundedCornerShape(14.dp)
    val lg = RoundedCornerShape(20.dp)
    val pill = RoundedCornerShape(percent = 50)
    val ad = RoundedCornerShape(2.dp)
    val button = md
    val card = lg
    val chip = sm
}

/** Durations in ms; collapse to 0 when [CvMotion.reduced] is true. */
@Immutable
data class CvMotion(val reduced: Boolean) {
    val short: Int get() = if (reduced) 0 else 120
    val medium: Int get() = if (reduced) 0 else 220
    val long: Int get() = if (reduced) 0 else 360
}

val LocalCvMotion = staticCompositionLocalOf { CvMotion(reduced = false) }
