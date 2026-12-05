package vn.camviet.designsystem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow

/** Type roles of the scale (DESIGN_SYSTEM.md §2.1). */
enum class CvTextRole { Display, Headline, Title, Body, BodyStrong, Label, Caption }

fun CvTypeScale.style(role: CvTextRole): TextStyle = when (role) {
    CvTextRole.Display -> display
    CvTextRole.Headline -> headline
    CvTextRole.Title -> title
    CvTextRole.Body -> body
    CvTextRole.BodyStrong -> bodyStrong
    CvTextRole.Label -> label
    CvTextRole.Caption -> caption
}

/**
 * Text that picks the font and line height from its own content: Khmer → Noto Sans Khmer
 * at 1.7 line height, otherwise Be Vietnam Pro at 1.5. Mixed strings get one font per run.
 * Use this for ALL learning content; never give Khmer text a fixed height.
 */
@Composable
fun CvText(
    text: String,
    modifier: Modifier = Modifier,
    role: CvTextRole = CvTextRole.Body,
    color: Color = Color.Unspecified,
    textAlign: TextAlign? = null,
    maxLines: Int = Int.MAX_VALUE,
) {
    val typography = CvTheme.typography
    val hasKhmer = remember(text) { CvScripts.containsKhmer(text) }
    val mixed = remember(text) { CvScripts.runs(text).map { it.script }.distinct().size > 1 }
    val base = typography.forScript(if (hasKhmer) CvScript.Khmer else CvScript.Latin).style(role)
    val style = if (textAlign != null) base.copy(textAlign = textAlign) else base
    val resolvedColor = if (color != Color.Unspecified) color else LocalContentColor.current
    val overflow = if (maxLines == Int.MAX_VALUE) TextOverflow.Clip else TextOverflow.Ellipsis
    if (mixed) {
        val annotated = remember(text, style.fontWeight) { cvScriptAware(text, style.fontWeight) }
        Text(annotated, modifier, color = resolvedColor, style = style, maxLines = maxLines, overflow = overflow)
    } else {
        Text(text, modifier, color = resolvedColor, style = style, maxLines = maxLines, overflow = overflow)
    }
}

/**
 * Vietnamese (learning target, emphasised) above its Khmer meaning.
 * [km] may be null when the Khmer meaning is hidden (e.g. during a quiz).
 */
@Composable
fun BilingualText(
    vi: String,
    km: String?,
    modifier: Modifier = Modifier,
    viRole: CvTextRole = CvTextRole.Title,
    kmRole: CvTextRole = CvTextRole.Body,
    textAlign: TextAlign? = null,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(CvSpacing.xxs)) {
        CvText(vi, role = viRole, textAlign = textAlign)
        if (km != null) CvText(km, role = kmRole, color = CvTheme.colors.onSurfaceVariant, textAlign = textAlign)
    }
}
