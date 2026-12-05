package vn.camviet.designsystem

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class CvButtonVariant {
    /** Main learning action: "Bắt đầu", "Kiểm tra", "Tiếp tục". One per screen. */
    Primary,
    /** Secondary action next to a primary one. */
    Secondary,
    /** Low emphasis: "Bỏ qua", links. */
    Tertiary,
}

/**
 * Learning button. Height grows with text (font scale 200%), never below 48dp.
 * Ads must never reuse this component or its colours (§4).
 */
@Composable
fun CvButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: CvButtonVariant = CvButtonVariant.Primary,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
) {
    val c = CvTheme.colors
    val (container, content, border) = when (variant) {
        CvButtonVariant.Primary -> Triple(c.primary, c.onPrimary, null)
        CvButtonVariant.Secondary -> Triple(c.surface, c.primary, BorderStroke(CvSizes.borderThin, c.outline))
        CvButtonVariant.Tertiary -> Triple(Color.Transparent, c.primary, null)
    }
    val alpha = if (enabled) 1f else 0.38f
    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = CvSizes.minTouch),
        enabled = enabled,
        shape = CvShapes.button,
        color = if (enabled || variant != CvButtonVariant.Primary) container else c.outlineVariant,
        contentColor = content.copy(alpha = alpha),
        border = border,
    ) {
        Row(
            Modifier.padding(horizontal = CvSpacing.xl, vertical = CvSpacing.md),
            horizontalArrangement = Arrangement.spacedBy(CvSpacing.sm, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (leadingIcon != null) Icon(leadingIcon, contentDescription = null, Modifier.size(20.dp))
            CvText(text, role = CvTextRole.BodyStrong, textAlign = TextAlign.Center)
            if (trailingIcon != null) Icon(trailingIcon, contentDescription = null, Modifier.size(20.dp))
        }
    }
}

/**
 * Round icon-only button with a bilingual [label] for TalkBack. 48dp minimum.
 * [filled] = primary colour background (e.g. the main Play button).
 */
@Composable
fun CvIconButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    filled: Boolean = false,
    selected: Boolean = false,
    enabled: Boolean = true,
    size: Dp = CvSizes.minTouch,
    content: (@Composable () -> Unit)? = null,
) {
    val c = CvTheme.colors
    val container = when {
        filled -> c.primary
        selected -> c.primaryContainer
        else -> c.surface
    }
    val contentColor = when {
        filled -> c.onPrimary
        selected -> c.onPrimaryContainer
        else -> c.primary
    }
    Surface(
        onClick = onClick,
        modifier = modifier
            .sizeIn(minWidth = maxOf(size, CvSizes.minTouch), minHeight = maxOf(size, CvSizes.minTouch))
            .semantics {
                contentDescription = label
                role = Role.Button
            },
        enabled = enabled,
        shape = CvShapes.pill,
        color = container,
        contentColor = contentColor.copy(alpha = if (enabled) 1f else 0.38f),
        border = if (filled || selected) null else BorderStroke(CvSizes.borderThin, c.outlineVariant),
    ) {
        Box(Modifier.padding(CvSpacing.sm), contentAlignment = Alignment.Center) {
            if (content != null) content() else Icon(icon, contentDescription = null, Modifier.size(CvSizes.icon))
        }
    }
}
