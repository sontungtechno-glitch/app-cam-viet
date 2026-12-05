package vn.camviet.feature.practice

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import vn.camviet.designsystem.CvIcons
import vn.camviet.designsystem.CvPalette
import vn.camviet.designsystem.CvProgressBar
import vn.camviet.designsystem.CvSpacing
import vn.camviet.designsystem.CvText
import vn.camviet.designsystem.CvTextRole
import vn.camviet.designsystem.CvTheme
import vn.camviet.domain.practice.Badge
import vn.camviet.domain.practice.BadgeState
import vn.camviet.domain.practice.PracticeRepository

data class BadgesUi(val loading: Boolean = true, val states: List<BadgeState> = emptyList(), val now: Long = 0) {
    val earnedCount: Int get() = states.count { it.earned }
}

/** Badge states for "Tôi"; saves badges reached since the last look. */
class BadgesViewModel(
    private val repo: PracticeRepository,
    private val clock: () -> Long = System::currentTimeMillis,
) : ViewModel() {
    private val _ui = MutableStateFlow(BadgesUi())
    val ui: StateFlow<BadgesUi> = _ui.asStateFlow()

    init { refresh() }

    fun refresh() {
        viewModelScope.launch {
            val now = clock()
            runCatching { repo.refreshBadges(now) }
                .onSuccess { _ui.value = BadgesUi(false, it.states, now) }
                .onFailure { _ui.value = _ui.value.copy(loading = false) }
        }
    }

    companion object {
        /** A badge shows "Mới" for three days after it was earned. */
        const val NEW_FOR_MS = 3L * 24 * 60 * 60 * 1000
    }
}

private fun badgeTone(b: Badge): String = when (b.icon) {
    "flame" -> "gold"
    "headphones", "ear" -> "teal"
    "notebook" -> "indigo"
    "chat" -> "green"
    "review" -> "gold"
    "trophy" -> "plum"
    else -> "red"
}

/** Round medal: colour and icon when earned, grey with a lock otherwise. */
@Composable
internal fun BadgeMedal(b: Badge, earned: Boolean, size: Dp = 64.dp) {
    val c = CvTheme.colors
    val t = tone(badgeTone(b))
    Box(Modifier.size(size)) {
        Box(Modifier.size(size).clip(CircleShape)
            .background(if (earned) Brush.linearGradient(listOf(t.bg, t.bg.copy(alpha = 0.6f))) else Brush.linearGradient(listOf(c.surfaceVariant, c.surfaceVariant)))
            .border(3.dp, if (earned) t.fg.copy(alpha = 0.35f) else c.outlineVariant, CircleShape), Alignment.Center) {
            Icon(PracticeIcons.byKey(b.icon), null, tint = if (earned) t.fg else c.onSurfaceVariant.copy(alpha = 0.55f), modifier = Modifier.size(size * 0.46f))
        }
        if (!earned) {
            Box(Modifier.align(Alignment.BottomEnd).offset(x = 2.dp, y = 2.dp).size(size * 0.36f).clip(CircleShape).background(c.surface).padding(2.dp)
                .clip(CircleShape).background(c.outline), Alignment.Center) {
                Icon(CvIcons.Lock, null, tint = c.surface, modifier = Modifier.size(size * 0.2f))
            }
        }
    }
}

/** Badges grid for the "Tôi" tab (3 per row), with the count earned. */
@Composable
fun BadgesSection(vm: BadgesViewModel, modifier: Modifier = Modifier) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    if (ui.loading) return
    val c = CvTheme.colors
    Column(modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(start = CvSpacing.screen, end = CvSpacing.screen, top = 26.dp, bottom = CvSpacing.md),
            verticalAlignment = Alignment.CenterVertically) {
            CvText("Huy hiệu", role = CvTextRole.Title)
            CvText("មេដាយ", Modifier.padding(start = CvSpacing.sm).weight(1f), role = CvTextRole.Caption, color = c.onSurfaceVariant)
            CvText("${ui.earnedCount}/${ui.states.size}", Modifier.clip(RoundedCornerShape(12.dp)).background(c.accentContainer)
                .padding(horizontal = 10.dp, vertical = 3.dp), role = CvTextRole.Label, color = c.onAccentContainer)
        }
        PracticeCard(Modifier.padding(horizontal = CvSpacing.screen)) {
            Column(Modifier.padding(vertical = CvSpacing.md, horizontal = 6.dp), verticalArrangement = Arrangement.spacedBy(CvSpacing.md)) {
                ui.states.chunked(3).forEach { row ->
                    Row(Modifier.fillMaxWidth()) {
                        row.forEach { s -> BadgeCell(s, ui.now, Modifier.weight(1f)) }
                        repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun BadgeCell(s: BadgeState, now: Long, modifier: Modifier) {
    val c = CvTheme.colors
    val b = s.badge
    val isNew = s.earnedAt != null && now - s.earnedAt!! < BadgesViewModel.NEW_FOR_MS
    val status = if (s.earned) "Đã đạt · បានទទួល" else "${s.progress}/${b.goal}"
    Column(modifier.padding(horizontal = 4.dp).semantics { contentDescription = "${b.vi}, ${b.ruleVi}, $status" },
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Box {
            BadgeMedal(b, s.earned)
            if (isNew) {
                CvText("Mới", Modifier.align(Alignment.TopEnd).offset(x = 8.dp, y = (-4).dp).clip(RoundedCornerShape(8.dp))
                    .background(c.error).padding(horizontal = 6.dp, vertical = 1.dp), role = CvTextRole.Caption, color = c.onError)
            }
        }
        CvText(b.vi, role = CvTextRole.Label, textAlign = TextAlign.Center, maxLines = 2, color = if (s.earned) c.onSurface else c.onSurfaceVariant)
        CvText(b.ruleVi, role = CvTextRole.Caption, textAlign = TextAlign.Center, maxLines = 2, color = c.onSurfaceVariant)
        if (!s.earned && b.goal > 1) {
            CvProgressBar(s.progress.toFloat() / b.goal, Modifier.fillMaxWidth(0.7f).padding(top = 2.dp), color = CvPalette.Gold60)
        }
    }
}
