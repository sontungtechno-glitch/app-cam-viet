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
    val ArrowBack: ImageVector by lazy { icon("cv.arrow_back", strokes = listOf("M19 12H5", "M11 6l-6 6 6 6")) }

    // Navigation and home hub (same 24dp grid, 2dp rounded strokes).
    val Home: ImageVector by lazy {
        icon("cv.home", strokes = listOf("M3.5 10.5L12 3.8l8.5 6.7", "M5.5 9v10.2c0 .45.35.8.8.8H10v-5.5h4V20h3.7c.45 0 .8-.35.8-.8V9"))
    }
    val Book: ImageVector by lazy {
        icon("cv.book", strokes = listOf("M12 6.5C10 5 7.2 4.5 3.5 4.8v13.4c3.7-.3 6.5.2 8.5 1.8 2-1.6 4.8-2.1 8.5-1.8V4.8C16.8 4.5 14 5 12 6.5z", "M12 6.5V20"))
    }
    val Review: ImageVector by lazy {
        icon("cv.review", strokes = listOf(
            "M6.5 6.5h7a2.5 2.5 0 0 1 2.5 2.5v9a2.5 2.5 0 0 1-2.5 2.5h-7A2.5 2.5 0 0 1 4 18V9a2.5 2.5 0 0 1 2.5-2.5z",
            "M8 3.5h9.5A2.5 2.5 0 0 1 20 6v11", "M7.5 13.6l2 2 3.5-3.8",
        ))
    }
    val Dictionary: ImageVector by lazy {
        icon("cv.dictionary", strokes = listOf(
            "M5 19.5v-15A1.5 1.5 0 0 1 6.5 3H19v15H6.5A1.5 1.5 0 0 0 5 19.5z", "M5 19.5A1.5 1.5 0 0 0 6.5 21H19",
            "M9.3 13.5l2.7-6.5 2.7 6.5", "M10.2 11.4h3.6",
        ))
    }
    val Person: ImageVector by lazy {
        icon("cv.person", strokes = listOf("M12 4.5a4 4 0 1 1 0 8a4 4 0 1 1 0-8z", "M4.5 20.5c1-3.8 4-5.8 7.5-5.8s6.5 2 7.5 5.8"))
    }
    val Notebook: ImageVector by lazy {
        icon("cv.notebook", strokes = listOf(
            "M7.5 3h9a2.5 2.5 0 0 1 2.5 2.5v13a2.5 2.5 0 0 1-2.5 2.5h-9A2.5 2.5 0 0 1 5 18.5v-13A2.5 2.5 0 0 1 7.5 3z",
            "M9.5 3v7l2-1.5 2 1.5V3", "M9 14.5h6", "M9 17.5h4",
        ))
    }
    val Chat: ImageVector by lazy {
        icon("cv.chat", strokes = listOf(
            "M4 5.5A2.5 2.5 0 0 1 6.5 3h8A2.5 2.5 0 0 1 17 5.5v5a2.5 2.5 0 0 1-2.5 2.5H9.5L6 16v-3.2a2.5 2.5 0 0 1-2-2.3v-5z",
            "M19.8 9v6a2 2 0 0 1-2 2h-0.3v3l-3.2-3h-3",
        ))
    }
    val Lotus: ImageVector by lazy {
        icon("cv.lotus", strokes = listOf(
            "M12 19c-3.5 0-6.6-2.5-7.6-6 2.6-.3 5.1.6 7.6 3 2.5-2.4 5-3.3 7.6-3-1 3.5-4.1 6-7.6 6z",
            "M12 16c-1.8-2-2.5-4.5-2-7.5.4-1.5 1.1-2.7 2-3.5.9.8 1.6 2 2 3.5.5 3-.2 5.5-2 7.5z", "M4 21.2h16",
        ))
    }
    val Trophy: ImageVector by lazy {
        icon("cv.trophy", strokes = listOf(
            "M8 4h8v5a4 4 0 0 1-8 0V4z", "M8 6H5.5a2.5 2.5 0 0 0 2.6 3.5", "M16 6h2.5a2.5 2.5 0 0 1-2.6 3.5",
            "M12 13v3.5", "M8.5 20.5h7l-0.8-4H9.3l-0.8 4z",
        ))
    }
    val Flame: ImageVector by lazy {
        icon("cv.flame", strokes = listOf(
            "M12 21c-3.9 0-6.5-2.6-6.5-6.2 0-3.4 2.4-5.2 3.6-8.3.3-.8 1.3-1 1.8-.3 1.2 1.7 1.6 3.3 1.5 4.8 1-.6 1.6-1.6 1.9-2.6.2-.7 1.1-.9 1.6-.3 1.5 1.8 2.6 4 2.6 6.7 0 3.6-2.6 6.2-6.5 6.2z",
            "M12 21c-1.7 0-2.8-1.1-2.8-2.7 0-1.8 1.6-2.7 2.8-4.3 1.2 1.6 2.8 2.5 2.8 4.3 0 1.6-1.1 2.7-2.8 2.7z",
        ))
    }
    val Target: ImageVector by lazy {
        icon("cv.target", fills = listOf("M12 11a1 1 0 1 1 0 2a1 1 0 1 1 0-2z"),
            strokes = listOf("M12 3.5a8.5 8.5 0 1 1 0 17a8.5 8.5 0 1 1 0-17z", "M12 7.5a4.5 4.5 0 1 1 0 9a4.5 4.5 0 1 1 0-9z"))
    }
    val Medal: ImageVector by lazy {
        icon("cv.medal", strokes = listOf("M12 8.5a6 6 0 1 1 0 12a6 6 0 1 1 0-12z", "M8.6 9.6L6 3.5h4l2 4 2-4h4l-2.6 6.1", "M12 12.5v4"))
    }
    val Spark: ImageVector by lazy {
        icon("cv.spark", strokes = listOf("M12 3.5c.6 4.2 2.3 5.9 6.5 6.5-4.2.6-5.9 2.3-6.5 6.5-.6-4.2-2.3-5.9-6.5-6.5 4.2-.6 5.9-2.3 6.5-6.5z"))
    }
    val Search: ImageVector by lazy { icon("cv.search", strokes = listOf("M11 4.5a6.5 6.5 0 1 1 0 13a6.5 6.5 0 1 1 0-13z", "M16 16l4 4")) }
    val Settings: ImageVector by lazy {
        icon("cv.settings", strokes = listOf("M12 9a3 3 0 1 1 0 6a3 3 0 1 1 0-6z", "M4 7h3", "M11 7h9", "M4 17h9", "M17 17h3", "M9 5v4", "M15 15v4"))
    }
    /** "Luyện nghe" (listening practice). */
    val Headphones: ImageVector by lazy {
        icon("cv.headphones", strokes = listOf(
            "M4.5 15.5v-3.5a7.5 7.5 0 0 1 15 0v3.5", "M4.5 15a2 2 0 0 1 2-2h1.5v7H6.5a2 2 0 0 1-2-2z", "M19.5 15a2 2 0 0 0-2-2H16v7h1.5a2 2 0 0 0 2-2z",
        ))
    }
}
