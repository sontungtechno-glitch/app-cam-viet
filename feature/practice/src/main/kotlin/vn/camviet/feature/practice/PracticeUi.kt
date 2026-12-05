package vn.camviet.feature.practice

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import vn.camviet.designsystem.BilingualText
import vn.camviet.designsystem.CvIcons
import vn.camviet.designsystem.CvLabels
import vn.camviet.designsystem.CvPalette
import vn.camviet.designsystem.CvSizes
import vn.camviet.designsystem.CvSpacing
import vn.camviet.designsystem.CvTextRole
import vn.camviet.designsystem.CvTheme

/**
 * Icons of the practice screens, drawn like [CvIcons] (24dp grid, 2dp rounded strokes).
 * Kept here so the design-system file stays untouched while it is being restyled.
 */
object PracticeIcons {
    private fun icon(name: String, strokes: List<String>, fills: List<String> = emptyList()): ImageVector {
        val b = ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f)
        fills.forEach { b.addPath(pathData = addPathNodes(it), fill = SolidColor(Color.Black)) }
        strokes.forEach {
            b.addPath(addPathNodes(it), stroke = SolidColor(Color.Black), strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
        }
        return b.build()
    }

    val Headphones get() = CvIcons.Headphones
    val Ear by lazy { icon("cv.ear", listOf("M7 9.5a5 5 0 0 1 10 0c0 3-2.6 4-3.6 5.6-.8 1.3-1.2 4.4-3.9 4.4A2.6 2.6 0 0 1 7 17", "M10 10a2 2 0 0 1 4 0c0 1.2-1 1.7-1.5 2.4")) }
    val Smile by lazy { icon("cv.smile", listOf("M12 3.5a8.5 8.5 0 1 1 0 17a8.5 8.5 0 1 1 0-17z", "M8.5 14c1.8 2 5.2 2 7 0", "M9 9.5v.6", "M15 9.5v.6")) }
    val Heart by lazy { icon("cv.heart", listOf("M12 19.5s-7-4.3-7-9.6A4 4 0 0 1 12 7.3a4 4 0 0 1 7 2.6c0 5.3-7 9.6-7 9.6z")) }
    val Basket by lazy { icon("cv.basket", listOf("M4 10h16l-1.6 9.5H5.6z", "M8 10l3-6", "M16 10l-3-6", "M9.5 13.5v3", "M14.5 13.5v3")) }
    val School by lazy { icon("cv.school", listOf("M2.5 9.5L12 5l9.5 4.5L12 14z", "M6.5 11.6v4.4c3 2.6 8 2.6 11 0v-4.4", "M21.5 9.5v5")) }
    val Briefcase by lazy { icon("cv.briefcase", listOf("M4 8h16v11H4z", "M9 8V5.5h6V8", "M4 13h16")) }
    val Signpost by lazy { icon("cv.signpost", listOf("M12 3v18", "M6 5.5h10l2.5 2.5L16 10.5H6z", "M18 13H8l-2.5 2.5L8 18h10z")) }
    val Medical by lazy { icon("cv.medical", listOf("M9.5 4h5v5.5H20v5h-5.5V20h-5v-5.5H4v-5h5.5z")) }
    val Sprout by lazy { icon("cv.sprout", listOf("M12 20v-8", "M12 12c0-4 3-6.5 7-6.5 0 4-3 6.5-7 6.5z", "M12 14.5c0-3-2.5-5-6-5 0 3 2.5 5 6 5z")) }
    val Eye by lazy { icon("cv.eye", listOf("M2.5 12s3.5-6.5 9.5-6.5S21.5 12 21.5 12s-3.5 6.5-9.5 6.5S2.5 12 2.5 12z", "M12 9.5a2.5 2.5 0 1 1 0 5a2.5 2.5 0 1 1 0-5z")) }
    val EyeOff by lazy { icon("cv.eye_off", listOf("M2.5 12s3.5-6.5 9.5-6.5S21.5 12 21.5 12s-3.5 6.5-9.5 6.5S2.5 12 2.5 12z", "M12 9.5a2.5 2.5 0 1 1 0 5a2.5 2.5 0 1 1 0-5z", "M4 4l16 16")) }
    val Turtle by lazy { icon("cv.turtle", listOf("M5 15a7 6 0 0 1 14 0z", "M19 14.5h1.5a1.5 1.5 0 0 0 0-3H19", "M7 15v3", "M17 15v3", "M9 10.5l3 4.5 3-4.5")) }

    /** Icon keys used by the phrasebook file and the badges. */
    fun byKey(key: String): ImageVector = when (key) {
        "headphones" -> Headphones
        "ear" -> Ear
        "wave", "smile" -> Smile
        "heart" -> Heart
        "basket" -> Basket
        "school" -> School
        "briefcase" -> Briefcase
        "signpost" -> Signpost
        "cross", "medical" -> Medical
        "sprout" -> Sprout
        "book" -> CvIcons.Book
        "notebook" -> CvIcons.Notebook
        "flame" -> CvIcons.Flame
        "trophy" -> CvIcons.Trophy
        "review" -> CvIcons.Review
        "chat" -> CvIcons.Chat
        else -> CvIcons.Spark
    }
}

/** Tile colours of the home hub (design A), light and dark. */
internal data class Tone(val bg: Color, val fg: Color)

@Composable
internal fun tone(key: String): Tone {
    val dark = CvTheme.colors.isDark
    return when (key) {
        "teal" -> if (dark) Tone(CvPalette.Teal30, CvPalette.Teal95) else Tone(CvPalette.Teal90, CvPalette.Teal40)
        "gold" -> if (dark) Tone(CvPalette.Gold30, CvPalette.Gold90) else Tone(CvPalette.Gold90, Color(0xFF9A5A00))
        "indigo" -> if (dark) Tone(CvPalette.Indigo30, CvPalette.Indigo90) else Tone(CvPalette.Indigo90, CvPalette.Indigo40)
        "green" -> if (dark) Tone(CvPalette.Green30, CvPalette.Green95) else Tone(CvPalette.Green90, CvPalette.Green40)
        "red" -> if (dark) Tone(CvPalette.Red30, CvPalette.Red95) else Tone(Color(0xFFFCE1DA), Color(0xFFB5462A))
        else -> if (dark) Tone(Color(0xFF4A2A5C), Color(0xFFF1E4F7)) else Tone(Color(0xFFF1E4F7), Color(0xFF7A3F94))
    }
}

/** White card with the soft shadow of the home hub. */
@Composable
internal fun PracticeCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    color: Color = CvTheme.colors.surface,
    radius: Dp = 24.dp,
    content: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(radius)
    val m = modifier.fillMaxWidth()
        .shadow(10.dp, shape, ambientColor = CvPalette.Ink.copy(alpha = 0.05f), spotColor = CvPalette.Ink.copy(alpha = 0.10f))
        .clip(shape)
    Surface(if (onClick != null) m.clickable(role = Role.Button, onClick = onClick) else m, shape = shape, color = color) { content() }
}

@Composable
internal fun IconTile(icon: ImageVector, bg: Color, fg: Color, size: Dp = 52.dp, iconSize: Dp = 26.dp, radius: Dp = 17.dp) {
    Box(Modifier.size(size).clip(RoundedCornerShape(radius)).background(bg), Alignment.Center) {
        Icon(icon, null, tint = fg, modifier = Modifier.size(iconSize))
    }
}

/** Page title with a back arrow, like the tabs of the home hub. */
@Composable
internal fun PageHeader(vi: String, km: String, onBack: () -> Unit, trailing: @Composable () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(start = CvSpacing.sm, end = CvSpacing.screen, top = CvSpacing.lg, bottom = CvSpacing.sm),
        verticalAlignment = Alignment.CenterVertically) {
        RoundButton(CvIcons.ArrowBack, "Quay lại · ត្រឡប់ក្រោយ", onBack, filled = false)
        BilingualText(vi = vi, km = km, viRole = CvTextRole.Headline, kmRole = CvTextRole.Caption, modifier = Modifier.weight(1f))
        trailing()
    }
}

/** Round icon button, 48dp touch target. [filled] = primary background (main play button). */
@Composable
internal fun RoundButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    filled: Boolean = true,
    size: Dp = CvSizes.minTouch,
    bg: Color? = null,
    fg: Color? = null,
) {
    val c = CvTheme.colors
    val back = bg ?: if (filled) c.primaryContainer else Color.Transparent
    val tint = fg ?: if (filled) c.onPrimaryContainer else c.onSurface
    Box(Modifier.size(maxOf(size, CvSizes.minTouch)).clip(CircleShape).background(back)
        .clickable(role = Role.Button, onClick = onClick).semantics { contentDescription = label }, Alignment.Center) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(if (size > 56.dp) 34.dp else 22.dp))
    }
}

internal val SpeakerLabel = CvLabels.PLAY_AUDIO
