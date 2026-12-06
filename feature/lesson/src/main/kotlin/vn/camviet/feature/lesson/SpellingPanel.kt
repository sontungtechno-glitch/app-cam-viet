package vn.camviet.feature.lesson

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import vn.camviet.designsystem.CvButton
import vn.camviet.designsystem.CvButtonVariant
import vn.camviet.designsystem.CvCard
import vn.camviet.designsystem.CvIcons
import vn.camviet.designsystem.CvSpacing
import vn.camviet.designsystem.CvText
import vn.camviet.designsystem.CvTextRole
import vn.camviet.designsystem.CvTheme
import vn.camviet.domain.learning.SpelledStep
import vn.camviet.domain.learning.SpelledWord

object SpellingLabels {
    const val open = "ប្រកប · Đánh vần"
    const val close = "បិទការប្រកប · Đóng đánh vần"
    const val play = "ចាក់ការប្រកប · Phát đánh vần"
    const val stop = "ឈប់ · Dừng"
    /** Learner guidance: Khmer only (Vietnamese is the material being learned). */
    const val tip = "ចុច ▶ ដើម្បីស្ដាប់ការប្រកបម្ដងមួយជំហាន។ ចុចលើជំហានណាមួយ ដើម្បីស្ដាប់វាម្ដងទៀត។"
    const val whole = "ពាក្យទាំងមូល"
    const val tone = "សូរ"
}

/** Vietnamese tone names read as a spelling step. */
private val TONE_NAMES = setOf("huyền", "sắc", "hỏi", "ngã", "nặng")

/**
 * "Đánh vần" under a vocabulary card: a button that opens the steps of the word, syllable by syllable,
 * then the whole word. Nothing plays when it opens: the learner presses Play (steps play in order,
 * the step being read is highlighted) or taps one step to hear only that step. No illustrations.
 */
@Composable
internal fun SpellingSection(
    word: SpelledWord,
    open: Boolean,
    /** Index in [SpelledWord.sequence] being read now, or null. */
    playingStep: Int?,
    onToggle: () -> Unit,
    onPlay: () -> Unit,
    onPlayStep: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(CvSpacing.sm), horizontalAlignment = Alignment.CenterHorizontally) {
        CvButton(if (open) SpellingLabels.close else SpellingLabels.open, onClick = onToggle, variant = CvButtonVariant.Secondary,
            leadingIcon = CvIcons.Spark)
        if (open) SpellingPanel(word, playingStep, onPlay, onPlayStep)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SpellingPanel(word: SpelledWord, playingStep: Int?, onPlay: () -> Unit, onPlayStep: (Int) -> Unit) {
    val c = CvTheme.colors
    CvCard(radius = 20.dp) {
        Column(Modifier.padding(CvSpacing.lg), verticalArrangement = Arrangement.spacedBy(CvSpacing.md)) {
            CvText(SpellingLabels.tip, role = CvTextRole.Caption, color = c.onSurfaceVariant)
            var index = 0
            word.syllables.forEach { steps ->
                FlowRow(horizontalArrangement = Arrangement.spacedBy(CvSpacing.xs), verticalArrangement = Arrangement.spacedBy(CvSpacing.xs),
                    itemVerticalAlignment = Alignment.CenterVertically) {
                    steps.forEachIndexed { j, step ->
                        val i = index + j
                        if (j > 0) CvText("–", role = CvTextRole.Label, color = c.onSurfaceVariant)
                        StepChip(step, current = playingStep == i, last = j == steps.lastIndex) { onPlayStep(i) }
                    }
                }
                index += steps.size
            }
            word.whole?.let { w ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(CvSpacing.sm)) {
                    CvText(SpellingLabels.whole, role = CvTextRole.Caption, color = c.onSurfaceVariant)
                    StepChip(w, current = playingStep == index, last = true) { onPlayStep(index) }
                }
            }
            val playing = playingStep != null
            CvButton(if (playing) SpellingLabels.stop else SpellingLabels.play, onClick = onPlay,
                leadingIcon = if (playing) CvIcons.Pause else CvIcons.Play, modifier = Modifier.align(Alignment.CenterHorizontally))
        }
    }
}

@Composable
private fun StepChip(step: SpelledStep, current: Boolean, last: Boolean, onClick: () -> Unit) {
    val c = CvTheme.colors
    val shape = RoundedCornerShape(14.dp)
    val tone = step.show in TONE_NAMES
    val bg = when {
        current -> c.primary
        last -> c.primaryContainer
        tone -> c.accentContainer
        else -> c.surfaceVariant
    }
    val fg = when {
        current -> c.onPrimary
        last -> c.onPrimaryContainer
        tone -> c.onAccentContainer
        else -> c.onSurface
    }
    val m = Modifier.heightIn(min = 44.dp).clip(shape).background(bg)
        .then(if (step.audio != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
        .then(if (current) Modifier else Modifier.border(1.dp, c.outline.copy(alpha = 0.4f), shape))
        .semantics { contentDescription = if (tone) "${SpellingLabels.tone} ${step.show}" else step.show }
        .padding(horizontal = 12.dp, vertical = 8.dp)
    Row(m, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        CvText(step.show, role = if (last) CvTextRole.Title else CvTextRole.BodyStrong, color = fg)
        if (current) Icon(CvIcons.Speaker, null, tint = fg, modifier = Modifier.size(16.dp))
    }
}
