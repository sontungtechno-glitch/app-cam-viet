package vn.camviet.designsystem

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Style A ("Bạn đồng hành", approved 2026-12-05): soft, borderless cards on the sand background,
 * tinted icon boxes, the guide character Lan. Shared by home, lesson, quiz and result screens.
 */
object CvStyleA {
    /** Cream behind every flat_vector_v1 illustration (matches the artwork's own background). */
    val illustrationBg = Color(0xFFFAF4E4)
    val cardRadius = 24.dp
}

/** Soft drop shadow used by style-A cards (no border). */
fun Modifier.cvSoftShadow(shape: Shape, elevation: Dp = 10.dp): Modifier =
    shadow(elevation, shape, ambientColor = CvPalette.Ink.copy(alpha = 0.05f), spotColor = CvPalette.Ink.copy(alpha = 0.10f))

/** Borderless surface card with a soft shadow. Clickable when [onClick] is set. */
@Composable
fun CvCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    color: Color = CvTheme.colors.surface,
    radius: Dp = CvStyleA.cardRadius,
    content: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(radius)
    val m = modifier.fillMaxWidth().cvSoftShadow(shape).clip(shape)
    Surface(if (onClick != null) m.clickable(role = Role.Button, onClick = onClick) else m, shape = shape, color = color) { content() }
}

/** Rounded square with a tinted background and an icon, e.g. shortcut tiles and stat rows. */
@Composable
fun CvIconBox(icon: ImageVector, bg: Color, fg: Color, size: Dp = 52.dp, iconSize: Dp = 26.dp, radius: Dp = 17.dp) {
    Box(Modifier.size(size).clip(RoundedCornerShape(radius)).background(bg), Alignment.Center) {
        Icon(icon, null, tint = fg, modifier = Modifier.size(iconSize))
    }
}

/** Small pill label with an icon (question type, knowledge type…). */
@Composable
fun CvTagChip(text: String, icon: ImageVector?, bg: Color, fg: Color, modifier: Modifier = Modifier) {
    Row(modifier.clip(CvShapes.pill).background(bg).padding(start = if (icon != null) 8.dp else 12.dp, end = 12.dp, top = 5.dp, bottom = 5.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        if (icon != null) Icon(icon, null, tint = fg, modifier = Modifier.size(16.dp))
        CvText(text, role = CvTextRole.Label, color = fg, maxLines = 2)
    }
}

/** Round close/back button for full-screen learning flows. */
@Composable
fun CvCloseButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector = CvIcons.Cross) {
    Box(modifier.size(CvSizes.minTouch).clip(CircleShape).clickable(role = Role.Button, onClick = onClick)
        .semantics { contentDescription = label }, Alignment.Center) {
        Icon(icon, null, tint = CvTheme.colors.onSurfaceVariant, modifier = Modifier.size(CvSizes.icon))
    }
}

/** Lan, the guide character (img_000027, flat_vector_v1). Decorative: no content description. */
@Composable
fun GuideLan(modifier: Modifier = Modifier) {
    Image(painterResource(R.drawable.cv_guide_lan), contentDescription = null, modifier = modifier, contentScale = ContentScale.Fit)
}

/**
 * Light confetti that falls once (about 2.5 s) when a lesson is finished.
 * Draws nothing when the learner turned animations off.
 */
@Composable
fun CvConfetti(modifier: Modifier = Modifier, seed: Int = 7) {
    if (CvTheme.motion.reduced) return
    val colors = listOf(CvPalette.Gold60, CvPalette.Teal40, CvPalette.Indigo40, Color(0xFFE8552F), CvPalette.Green40, CvPalette.Teal80)
    val pieces = remember(seed) {
        val r = Random(seed)
        List(70) { Piece(r.nextFloat(), -0.1f - r.nextFloat() * 0.5f, 0.6f + r.nextFloat() * 0.7f, r.nextFloat() * 360f,
            r.nextFloat() * 6.28f, colors[it % colors.size], 6f + r.nextFloat() * 6f) }
    }
    val t = remember { Animatable(0f) }
    LaunchedEffect(Unit) { t.animateTo(1f, tween(2600, easing = LinearEasing)) }
    Canvas(modifier) {
        val time = t.value
        if (time >= 1f) return@Canvas
        pieces.forEach { p ->
            val y = (p.y0 + time * p.speed * 1.4f) * size.height
            val x = (p.x + 0.04f * sin(p.phase + time * 12f)) * size.width
            val alpha = if (time > 0.8f) (1f - time) / 0.2f else 1f
            rotate(p.angle + time * 540f, Offset(x, y)) {
                drawRect(p.color.copy(alpha = alpha), Offset(x - p.size / 2, y - p.size), Size(p.size * 1.dp.toPx() / 1.5f, p.size * 2 * 1.dp.toPx() / 1.5f))
            }
        }
    }
}

private class Piece(val x: Float, val y0: Float, val speed: Float, val angle: Float, val phase: Float, val color: Color, val size: Float)
