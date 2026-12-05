package vn.camviet.feature.practice

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import vn.camviet.designsystem.CvIcons
import vn.camviet.designsystem.CvLabels
import vn.camviet.designsystem.CvSpacing
import vn.camviet.designsystem.CvText
import vn.camviet.designsystem.CvTextRole
import vn.camviet.designsystem.CvTheme
import vn.camviet.domain.practice.Phrasebook

/** "Câu giao tiếp": phrases by situation (đi chợ, đi làm, hỏi đường…), with the lesson clips. */
@Composable
fun PhrasebookScreen(vm: PhrasebookViewModel, onBack: () -> Unit) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    BackHandler(enabled = ui.openId != null) { vm.close() }
    Box(Modifier.fillMaxSize().background(CvTheme.colors.background)) {
        val open = ui.open
        when {
            ui.loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
            ui.error != null -> CvText("Chưa mở được · មិនអាចបើកបាន (${ui.error})", Modifier.padding(CvSpacing.lg))
            open != null -> SituationView(open, ui, vm)
            else -> SituationList(ui, vm, onBack)
        }
    }
}

@Composable
private fun SituationList(ui: PhrasebookUi, vm: PhrasebookViewModel, onBack: () -> Unit) {
    val c = CvTheme.colors
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = CvSpacing.xl)) {
        item(key = "header") { PageHeader("Câu giao tiếp", "ឃ្លាសន្ទនា", onBack) }
        item(key = "intro") {
            CvText("Câu nói dùng ngay theo tình huống. Chạm để nghe. · ឃ្លាប្រើភ្លាមៗតាមស្ថានភាព។ ចុចដើម្បីស្ដាប់។",
                Modifier.padding(horizontal = CvSpacing.screen, vertical = CvSpacing.xs), role = CvTextRole.Caption, color = c.onSurfaceVariant)
        }
        for (level in ui.levels) {
            if (ui.levels.size > 1) item(key = "lv_" + level.levelId) {
                Row(Modifier.fillMaxWidth().padding(start = CvSpacing.screen, end = CvSpacing.screen, top = CvSpacing.lg, bottom = CvSpacing.xs),
                    verticalAlignment = Alignment.CenterVertically) {
                    CvText(level.titleVi, role = CvTextRole.Title)
                    CvText(level.titleKm, Modifier.padding(start = CvSpacing.sm), role = CvTextRole.Caption, color = c.onSurfaceVariant, maxLines = 1)
                }
            }
            level.situations.chunked(2).forEachIndexed { i, row ->
                item(key = "${level.levelId}#$i") {
                    Row(Modifier.padding(horizontal = CvSpacing.screen, vertical = 5.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        row.forEach { s -> SituationTile(s, ui, Modifier.weight(1f)) { vm.openSituation(s.id) } }
                        if (row.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
        if (ui.khmerDraft) item(key = "draft") { DraftNote() }
    }
}

@Composable
private fun SituationTile(s: Phrasebook.Situation, ui: PhrasebookUi, modifier: Modifier, onClick: () -> Unit) {
    val c = CvTheme.colors
    val t = tone(s.tone)
    val withAudio = s.phrases.count { p -> p.audio != null && p.audio in ui.audio }
    PracticeCard(modifier, onClick = onClick, radius = 22.dp) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            IconTile(PracticeIcons.byKey(s.icon), t.bg, t.fg, size = 48.dp, iconSize = 24.dp, radius = 16.dp)
            CvText(s.titleVi, Modifier.padding(top = CvSpacing.sm), role = CvTextRole.BodyStrong, maxLines = 2)
            CvText(s.titleKm, role = CvTextRole.Caption, color = c.onSurfaceVariant, maxLines = 2)
            Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                CvText("${s.phrases.size} câu", role = CvTextRole.Label, color = t.fg)
                if (withAudio > 0) {
                    Icon(CvIcons.Speaker, null, tint = c.onSurfaceVariant, modifier = Modifier.size(14.dp))
                    CvText("$withAudio", role = CvTextRole.Caption, color = c.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun DraftNote() {
    val c = CvTheme.colors
    Row(Modifier.padding(horizontal = CvSpacing.screen, vertical = CvSpacing.md).fillMaxWidth().clip(RoundedCornerShape(16.dp))
        .background(c.surfaceVariant).padding(CvSpacing.md), horizontalArrangement = Arrangement.spacedBy(CvSpacing.sm)) {
        Icon(CvIcons.Hint, null, tint = c.onSurfaceVariant, modifier = Modifier.size(20.dp))
        CvText("Bản dịch tiếng Khmer đang chờ người bản ngữ duyệt. · ការបកប្រែភាសាខ្មែរ កំពុងរង់ចាំការត្រួតពិនិត្យ។",
            role = CvTextRole.Caption, color = c.onSurfaceVariant)
    }
}

@Composable
private fun SituationView(s: Phrasebook.Situation, ui: PhrasebookUi, vm: PhrasebookViewModel) {
    val c = CvTheme.colors
    val t = tone(s.tone)
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = CvSpacing.xl)) {
        item(key = "header") {
            PageHeader(s.titleVi, s.titleKm, onBack = vm::close) {
                IconTile(PracticeIcons.byKey(s.icon), t.bg, t.fg, size = 44.dp, iconSize = 22.dp, radius = 14.dp)
            }
        }
        items(s.phrases, key = { it.id }) { p ->
            val ref = p.audio?.let(ui.audio::get)
            val playing = ref != null && ui.playingAudioId == ref.audioId
            PracticeCard(Modifier.padding(horizontal = CvSpacing.screen, vertical = 5.dp), onClick = ref?.let { r -> { vm.play(r) } }, radius = 20.dp) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(CvSpacing.md)) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        CvText(p.vi, role = CvTextRole.BodyStrong, color = if (playing) c.primary else c.onSurface)
                        CvText(p.km, role = CvTextRole.Body, color = c.secondary)
                        p.noteVi?.let { CvText(it + (p.noteKm?.let { k -> " · $k" } ?: ""), Modifier.padding(top = 4.dp), role = CvTextRole.Caption, color = c.onSurfaceVariant) }
                        if (ref == null) {
                            CvText("Chưa có âm thanh · មិនទាន់មានសំឡេង", Modifier.padding(top = 4.dp).clip(RoundedCornerShape(8.dp))
                                .background(c.surfaceVariant).padding(horizontal = 8.dp, vertical = 2.dp), role = CvTextRole.Caption, color = c.onSurfaceVariant)
                        }
                    }
                    if (ref != null) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            RoundButton(if (playing) PracticeIcons.Headphones else CvIcons.Speaker, CvLabels.PLAY_AUDIO, { vm.play(ref) })
                            RoundButton(PracticeIcons.Turtle, CvLabels.SLOW, { vm.play(ref, slow = true) }, bg = c.accentContainer, fg = c.onAccentContainer)
                        }
                    }
                }
            }
        }
        if (ui.khmerDraft) item(key = "draft") { DraftNote() }
    }
}
