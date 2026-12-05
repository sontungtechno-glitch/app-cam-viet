package vn.camviet.designsystem

import androidx.compose.foundation.shape.RoundedCornerShape

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp

// ---------------------------------------------------------------- Progress

/** Determinate progress, 0f..1f. [label] is read by TalkBack together with the percentage. */
@Composable
fun CvProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    label: String = CvLabels.PROGRESS,
    color: Color = CvTheme.colors.primary,
) {
    val p = progress.coerceIn(0f, 1f)
    val motion = CvTheme.motion
    val animated by animateFloatAsState(p, tween(motion.medium), label = "cvProgress")
    Box(
        modifier
            .fillMaxWidth()
            .height(CvSizes.progressTrack)
            .clip(CvShapes.pill)
            .background(CvTheme.colors.surfaceVariant)
            .semantics {
                contentDescription = label
                progressBarRangeInfo = ProgressBarRangeInfo(p, 0f..1f)
            },
    ) {
        Box(Modifier.fillMaxWidth(animated).fillMaxHeight().clip(CvShapes.pill).background(color))
    }
}

// ---------------------------------------------------------------- Lesson card

enum class LessonStatus { Locked, Available, InProgress, Completed }

/**
 * Lesson entry on Home / unit list. Khmer title first (UI language), Vietnamese below.
 * [illustration] is an optional 2D flat vector slot (flat_vector_v1), max 56dp.
 */
@Composable
fun LessonCard(
    titleKm: String,
    titleVi: String,
    status: LessonStatus,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    progress: Float? = null,
    meta: String? = null,
    illustration: (@Composable () -> Unit)? = null,
) {
    val c = CvTheme.colors
    val locked = status == LessonStatus.Locked
    val stateText = when (status) {
        LessonStatus.Locked -> CvLabels.LOCKED
        LessonStatus.Completed -> CvLabels.COMPLETED
        else -> null
    }
    Surface(
        onClick = onClick,
        enabled = !locked,
        modifier = modifier
            .fillMaxWidth()
            .semantics { if (stateText != null) stateDescription = stateText },
        shape = CvShapes.card,
        color = c.surface,
        contentColor = c.onSurface,
        border = BorderStroke(CvSizes.borderThin, c.outlineVariant),
    ) {
        Row(
            Modifier.padding(CvSpacing.lg).heightIn(min = CvSizes.minTouch),
            horizontalArrangement = Arrangement.spacedBy(CvSpacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (illustration != null) {
                Box(Modifier.size(56.dp).clip(CvShapes.md).background(c.primaryContainer), Alignment.Center) {
                    illustration()
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(CvSpacing.xxs)) {
                CvText(titleKm, role = CvTextRole.Title, color = if (locked) c.onSurfaceVariant else c.onSurface)
                CvText(titleVi, role = CvTextRole.Body, color = c.onSurfaceVariant)
                if (meta != null) CvText(meta, role = CvTextRole.Caption, color = c.onSurfaceVariant)
                if (progress != null && status == LessonStatus.InProgress) {
                    CvProgressBar(progress, Modifier.padding(top = CvSpacing.sm))
                }
            }
            StatusBadge(status)
        }
    }
}

@Composable
private fun StatusBadge(status: LessonStatus) {
    val c = CvTheme.colors
    when (status) {
        LessonStatus.Locked -> Icon(CvIcons.Lock, null, Modifier.size(CvSizes.icon), tint = c.onSurfaceVariant)
        LessonStatus.Completed -> Box(
            Modifier.size(32.dp).clip(CvShapes.pill).background(c.successContainer),
            Alignment.Center,
        ) { Icon(CvIcons.Check, null, Modifier.size(20.dp), tint = c.onSuccessContainer) }
        else -> Icon(CvIcons.ArrowForward, null, Modifier.size(CvSizes.icon), tint = c.primary)
    }
}

// ---------------------------------------------------------------- Vocabulary card

/**
 * Vocabulary card: Vietnamese word (target), optional pronunciation hint, Khmer meaning,
 * optional example. Audio button plays the pre-generated Vbee clip (offline).
 */
@Composable
fun VocabCard(
    vi: String,
    km: String,
    modifier: Modifier = Modifier,
    pronunciationHint: String? = null,
    exampleVi: String? = null,
    exampleKm: String? = null,
    onPlayAudio: (() -> Unit)? = null,
    illustration: (@Composable () -> Unit)? = null,
) {
    val c = CvTheme.colors
    val shape = RoundedCornerShape(28.dp)
    Surface(
        modifier = modifier.fillMaxWidth().cvSoftShadow(shape),
        shape = shape,
        color = c.surface,
        contentColor = c.onSurface,
    ) {
        Column(Modifier.padding(CvSpacing.lg), verticalArrangement = Arrangement.spacedBy(CvSpacing.md)) {
            if (illustration != null) {
                Box(
                    Modifier.fillMaxWidth().heightIn(min = 160.dp).clip(RoundedCornerShape(20.dp)).background(CvStyleA.illustrationBg),
                    Alignment.Center,
                ) { illustration() }
            }
            Row(Modifier.padding(horizontal = CvSpacing.xs), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(CvSpacing.md)) {
                Column(Modifier.weight(1f)) {
                    CvText(vi, role = CvTextRole.Display, color = c.onSurface)
                    if (pronunciationHint != null) CvText(pronunciationHint, role = CvTextRole.Label, color = c.secondary)
                }
                if (onPlayAudio != null) CvIconButton(CvIcons.Speaker, CvLabels.PLAY_AUDIO, onPlayAudio, filled = true, size = 56.dp)
            }
            CvText(km, Modifier.padding(horizontal = CvSpacing.xs), role = CvTextRole.Title, color = c.secondary)
            if (exampleVi != null) {
                Column(
                    Modifier.fillMaxWidth().clip(CvShapes.md).background(c.surfaceVariant).padding(CvSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(CvSpacing.xxs),
                ) {
                    CvText(exampleVi, role = CvTextRole.BodyStrong)
                    if (exampleKm != null) CvText(exampleKm, role = CvTextRole.Body, color = c.onSurfaceVariant)
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Audio player

/**
 * Stateless audio controls: play/pause, slow 0.75×, replay (DESIGN_SYSTEM.md §4).
 * The learning engine owns the player; this only renders state and forwards taps.
 */
@Composable
fun AudioPlayerControls(
    isPlaying: Boolean,
    slow: Boolean,
    onPlayPause: () -> Unit,
    onToggleSlow: () -> Unit,
    onReplay: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Row(
        modifier,
        horizontalArrangement = Arrangement.spacedBy(CvSpacing.lg, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CvIconButton(CvIcons.Replay, CvLabels.REPLAY, onReplay, enabled = enabled)
        CvIconButton(
            icon = if (isPlaying) CvIcons.Pause else CvIcons.Play,
            label = if (isPlaying) CvLabels.PAUSE else CvLabels.PLAY,
            onClick = onPlayPause,
            filled = true,
            enabled = enabled,
            size = 64.dp,
        )
        CvIconButton(
            icon = CvIcons.Play,
            label = CvLabels.SLOW,
            onClick = onToggleSlow,
            selected = slow,
            enabled = enabled,
            modifier = Modifier.semantics { stateDescription = if (slow) "0.75×" else "1×" },
        ) { CvText("0.75×", role = CvTextRole.Label) }
    }
}

// ---------------------------------------------------------------- Quiz

enum class AnswerState { Idle, Selected, Correct, Incorrect, Disabled }

/**
 * One answer of a multiple-choice question. Correct/incorrect always show an icon
 * and a TalkBack state, never colour alone (§5).
 */
@Composable
fun AnswerOption(
    text: String,
    state: AnswerState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leading: (@Composable RowScope.() -> Unit)? = null,
) {
    val c = CvTheme.colors
    val motion = CvTheme.motion
    val (bg, fg, stroke) = when (state) {
        AnswerState.Idle -> Triple(c.surface, c.onSurface, c.surface)
        AnswerState.Selected -> Triple(c.primaryContainer, c.onPrimaryContainer, c.primary)
        AnswerState.Correct -> Triple(c.successContainer, c.onSuccessContainer, c.success)
        AnswerState.Incorrect -> Triple(c.errorContainer, c.onErrorContainer, c.error)
        AnswerState.Disabled -> Triple(c.surface.copy(alpha = 0.6f), c.onSurfaceVariant, c.outlineVariant)
    }
    val shape = RoundedCornerShape(18.dp)
    val bgA by animateColorAsState(bg, tween(motion.short), label = "answerBg")
    val strokeA by animateColorAsState(stroke, tween(motion.short), label = "answerStroke")
    val width = if (state == AnswerState.Idle || state == AnswerState.Disabled) CvSizes.borderThin else CvSizes.borderFocus
    val stateLabel = when (state) {
        AnswerState.Correct -> CvLabels.CORRECT
        AnswerState.Incorrect -> CvLabels.INCORRECT
        else -> null
    }
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .then(if (state == AnswerState.Idle) Modifier.cvSoftShadow(shape, 6.dp) else Modifier)
            .clip(shape)
            .background(bgA)
            .border(width, strokeA, shape)
            .selectable(
                selected = state == AnswerState.Selected,
                enabled = state == AnswerState.Idle || state == AnswerState.Selected,
                role = Role.RadioButton,
                onClick = onClick,
            )
            .semantics { if (stateLabel != null) stateDescription = stateLabel }
            .padding(horizontal = CvSpacing.lg, vertical = CvSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CvSpacing.md),
    ) {
        leading?.invoke(this)
        Box(Modifier.weight(1f)) { CvText(text, role = CvTextRole.BodyStrong, color = fg) }
        when (state) {
            AnswerState.Correct -> Box(Modifier.size(28.dp).clip(CvShapes.pill).background(c.success), Alignment.Center) {
                Icon(CvIcons.Check, null, Modifier.size(18.dp), tint = c.onSuccess)
            }
            AnswerState.Incorrect -> Box(Modifier.size(28.dp).clip(CvShapes.pill).background(c.error), Alignment.Center) {
                Icon(CvIcons.Cross, null, Modifier.size(18.dp), tint = c.onError)
            }
            else -> Unit
        }
    }
}

/**
 * Result banner after checking an answer. Wording is encouraging on a miss
 * ("Gần đúng rồi", show the right answer), never scolding (§5).
 */
@Composable
fun FeedbackBanner(
    correct: Boolean,
    title: String,
    modifier: Modifier = Modifier,
    detail: String? = null,
    actionText: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val c = CvTheme.colors
    val bg = if (correct) c.successContainer else c.accentContainer
    val fg = if (correct) c.onSuccessContainer else c.onAccentContainer
    Surface(modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), color = bg, contentColor = fg) {
        Column(Modifier.padding(CvSpacing.lg), verticalArrangement = Arrangement.spacedBy(CvSpacing.md)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(CvSpacing.md)) {
                Box(Modifier.size(44.dp).clip(CvShapes.pill).background(if (correct) c.success else c.accent), Alignment.Center) {
                    Icon(
                        if (correct) CvIcons.Check else CvIcons.Hint,
                        contentDescription = if (correct) CvLabels.CORRECT else CvLabels.INCORRECT,
                        modifier = Modifier.size(26.dp),
                        tint = if (correct) c.onSuccess else c.onAccent,
                    )
                }
                Column(Modifier.weight(1f)) {
                    CvText(title, role = CvTextRole.Title, color = fg)
                    if (detail != null) CvText(detail, role = CvTextRole.Body, color = fg)
                }
            }
            if (actionText != null && onAction != null) {
                CvButton(actionText, onAction, Modifier.fillMaxWidth(), trailingIcon = CvIcons.ArrowForward)
            }
        }
    }
}

// ---------------------------------------------------------------- Word chip (arrange / drag)

enum class WordChipState { Idle, Selected, Placed, Correct, Incorrect }

/**
 * A word tile for "arrange the sentence" and drag-and-drop exercises. Purely visual:
 * the learning engine adds drag gestures via [modifier]. [Placed] = slot left behind.
 */
@Composable
fun WordChip(
    text: String,
    state: WordChipState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = CvTheme.colors
    val (bg, fg, stroke) = when (state) {
        WordChipState.Idle -> Triple(c.surface, c.onSurface, c.outline)
        WordChipState.Selected -> Triple(c.primaryContainer, c.onPrimaryContainer, c.primary)
        WordChipState.Placed -> Triple(c.surfaceVariant, Color.Transparent, c.outlineVariant)
        WordChipState.Correct -> Triple(c.successContainer, c.onSuccessContainer, c.success)
        WordChipState.Incorrect -> Triple(c.errorContainer, c.onErrorContainer, c.error)
    }
    val stateLabel = when (state) {
        WordChipState.Correct -> CvLabels.CORRECT
        WordChipState.Incorrect -> CvLabels.INCORRECT
        else -> null
    }
    Surface(
        onClick = onClick,
        enabled = state != WordChipState.Placed,
        modifier = modifier
            .heightIn(min = CvSizes.minTouch)
            .widthIn(min = CvSizes.minTouch)
            .then(if (state == WordChipState.Placed) Modifier.clearAndSetSemantics { } else Modifier)
            .semantics { if (stateLabel != null) stateDescription = stateLabel },
        shape = RoundedCornerShape(14.dp),
        color = bg,
        contentColor = fg,
        shadowElevation = if (state == WordChipState.Idle) 2.dp else 0.dp,
        border = if (state == WordChipState.Idle) null else BorderStroke(CvSizes.borderFocus, stroke),
    ) {
        Box(Modifier.padding(horizontal = CvSpacing.lg, vertical = CvSpacing.sm), Alignment.Center) {
            CvText(text, role = CvTextRole.BodyStrong, color = fg)
        }
    }
}

// ---------------------------------------------------------------- Dialogue

/** One line of a dialogue. [fromLearner] lines sit on the right in the primary container. */
@Composable
fun DialogueBubble(
    speaker: String,
    textVi: String,
    modifier: Modifier = Modifier,
    textKm: String? = null,
    fromLearner: Boolean = false,
    onPlayAudio: (() -> Unit)? = null,
) {
    val c = CvTheme.colors
    val bg = if (fromLearner) c.primaryContainer else c.surface
    val fg = if (fromLearner) c.onPrimaryContainer else c.onSurface
    val shape = if (fromLearner) RoundedCornerShape(20.dp, 6.dp, 20.dp, 20.dp) else RoundedCornerShape(6.dp, 20.dp, 20.dp, 20.dp)
    val avatar = @Composable {
        Box(Modifier.size(36.dp).clip(CvShapes.pill).background(if (fromLearner) c.primary else c.accent), Alignment.Center) {
            CvText(speaker.take(1).uppercase(), role = CvTextRole.Label, color = if (fromLearner) c.onPrimary else c.onAccent)
        }
    }
    Row(
        modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(CvSpacing.sm, if (fromLearner) Alignment.End else Alignment.Start),
    ) {
        if (!fromLearner) avatar()
        Surface(
            modifier = Modifier.fillMaxWidth(0.84f).then(if (fromLearner) Modifier else Modifier.cvSoftShadow(shape, 6.dp)),
            shape = shape,
            color = bg,
            contentColor = fg,
        ) {
            Row(Modifier.padding(CvSpacing.md), horizontalArrangement = Arrangement.spacedBy(CvSpacing.sm)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(CvSpacing.xxs)) {
                    CvText(speaker, role = CvTextRole.Caption, color = c.secondary.takeUnless { fromLearner } ?: fg)
                    CvText(textVi, role = CvTextRole.BodyStrong, color = fg)
                    if (textKm != null) CvText(textKm, role = CvTextRole.Body, color = if (fromLearner) fg else c.onSurfaceVariant)
                }
                if (onPlayAudio != null) CvIconButton(CvIcons.Speaker, CvLabels.PLAY_AUDIO, onPlayAudio)
            }
        }
        if (fromLearner) avatar()
    }
}

/** Convenience for icons in [AnswerOption.leading] etc. */
@Composable
fun CvIcon(icon: ImageVector, modifier: Modifier = Modifier, tint: Color = CvTheme.colors.primary) {
    Icon(icon, contentDescription = null, modifier = modifier.size(CvSizes.icon), tint = tint)
}
