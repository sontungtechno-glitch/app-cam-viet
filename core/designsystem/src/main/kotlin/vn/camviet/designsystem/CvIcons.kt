package vn.camviet.designsystem

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/**
 * Cam Viet's own flat icon set (24dp grid, 2dp rounded strokes). Drawn for this app,
 * not taken from another icon library, so the visual identity stays ours (D-004).
 * Tint with Icon(tint = …); the black here is only a mask.
 */
object CvIcons {
    private fun icon(name: String, fills: List<String> = emptyList(), strokes: List<String> = emptyList()): ImageVector {
        val b = ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f)
        fills.forEach { b.addPath(pathData = addPathNodes(it), fill = SolidColor(Color.Black)) }
        strokes.forEach {
            b.addPath(
                pathData = addPathNodes(it),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            )
        }
        return b.build()
    }

    val Play: ImageVector by lazy {
        icon("cv.play", fills = listOf("M8 5.5v13a1 1 0 0 0 1.5 0.86l10.2-6.5a1 1 0 0 0 0-1.72L9.5 4.64A1 1 0 0 0 8 5.5z"))
    }
    val Pause: ImageVector by lazy {
        icon("cv.pause", fills = listOf("M7 5h3.5v14H7z", "M13.5 5H17v14h-3.5z"))
    }
    val Replay: ImageVector by lazy {
        icon("cv.replay", strokes = listOf("M4 12a8 8 0 0 1 13.66-5.66", "M18 3v4h-4", "M20 12a8 8 0 0 1-13.66 5.66", "M6 21v-4h4"))
    }
    val Speaker: ImageVector by lazy {
        icon("cv.speaker", fills = listOf("M4 9h4l5-4v14l-5-4H4z"), strokes = listOf("M16 9a4 4 0 0 1 0 6", "M18.5 6.5a7.5 7.5 0 0 1 0 11"))
    }
    val Check: ImageVector by lazy { icon("cv.check", strokes = listOf("M5 12.5l4.5 4.5L19 7.5")) }
    val Cross: ImageVector by lazy { icon("cv.cross", strokes = listOf("M6 6l12 12", "M18 6L6 18")) }
    val Lock: ImageVector by lazy {
        icon("cv.lock", fills = listOf("M6 11h12v9H6z"), strokes = listOf("M8.5 11V8a3.5 3.5 0 0 1 7 0v3"))
    }
    val Hint: ImageVector by lazy {
        icon("cv.hint", strokes = listOf("M12 3a9 9 0 1 1 0 18a9 9 0 1 1 0-18z", "M12 11v5", "M12 8h0.01"))
    }
    val ArrowForward: ImageVector by lazy { icon("cv.arrow_forward", strokes = listOf("M5 12h14", "M13 6l6 6-6 6")) }
}
