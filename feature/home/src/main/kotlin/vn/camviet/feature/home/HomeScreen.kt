package vn.camviet.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import vn.camviet.designsystem.CvType
import vn.camviet.domain.learning.LessonStatus
import vn.camviet.domain.learning.LessonSummary

object HomeLabels {
    const val appName = "Cam Viet"
    const val settings = "⚙ ការកំណត់ · Cài đặt"
    const val continueLesson = "បន្តរៀន · Học tiếp"
    const val allDone = "បានរៀនគ្រប់មេរៀន · Đã học hết bài"
    fun streak(days: Int) = "🔥 $days ថ្ងៃ · $days ngày liên tiếp"
    fun review(n: Int) = "រំលឹក $n ពាក្យ · Ôn $n từ"
    fun progress(done: Int, total: Int) = "$done / $total មេរៀន · bài"
    const val broken = "មាតិកាខូច សូមធ្វើបច្ចុប្បន្នភាព ឬដំឡើងឡើងវិញពី Google Play · Nội dung bị lỗi, hãy cập nhật hoặc cài lại từ Google Play."
}

/**
 * Home: streak, review, course map. Banner ads may be added around this screen by :app
 * (P-008), never inside lesson cards.
 */
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onOpenLesson: (String) -> Unit,
    onReview: () -> Unit,
    onSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    Box(modifier.fillMaxSize()) {
        when {
            ui.error != null -> Text("${HomeLabels.broken} (${ui.error})", style = CvType.bodyKm, modifier = Modifier.padding(16.dp))
            ui.loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
            else -> HomeContent(ui, onOpenLesson, onReview, onSettings)
        }
    }
}

@Composable
private fun HomeContent(ui: HomeUi, onOpenLesson: (String) -> Unit, onReview: () -> Unit, onSettings: () -> Unit) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(HomeLabels.appName, style = MaterialTheme.typography.headlineMedium)
                androidx.compose.material3.TextButton(onClick = onSettings) { Text(HomeLabels.settings) }
            }
            ui.stats?.let { s ->
                Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(HomeLabels.streak(s.streakDays), style = CvType.bodyKm)
                    Text(HomeLabels.progress(s.completedLessons, s.totalLessons), style = CvType.bodyKm)
                }
                val next = ui.nextLessonId
                if (next != null) {
                    Button(onClick = { onOpenLesson(next) }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(HomeLabels.continueLesson) }
                } else {
                    Text(HomeLabels.allDone, style = CvType.bodyKm)
                }
                if (s.dueReviews > 0) {
                    OutlinedButton(onClick = onReview, modifier = Modifier.fillMaxWidth().padding(top = 8.dp).heightIn(min = 48.dp)) {
                        Text(HomeLabels.review(s.dueReviews))
                    }
                }
            }
        }
        for (level in ui.levels) {
            item(key = level.levelId) {
                Text("${level.titleKm} · ${level.titleVi}", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 16.dp))
            }
            for (unit in level.units) {
                item(key = unit.unitId) {
                    Text("${unit.titleKm} · ${unit.titleVi}", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
                }
                items(unit.lessons, key = { it.lessonId }) { l -> LessonRow(l, l.lessonId == ui.nextLessonId) { onOpenLesson(l.lessonId) } }
            }
        }
    }
}

@Composable
private fun LessonRow(l: LessonSummary, isNext: Boolean, onClick: () -> Unit) {
    OutlinedCard(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                when (l.status) { LessonStatus.COMPLETED -> "✅"; LessonStatus.IN_PROGRESS -> "◐"; LessonStatus.NOT_STARTED -> if (isNext) "▶" else "○" },
                modifier = Modifier.padding(end = 12.dp),
            )
            Column(Modifier.weight(1f)) {
                Text(l.titleKm, style = CvType.bodyKm)
                Text(l.titleVi, style = CvType.bodyVi)
            }
            if (l.bestScore > 0) Text("${l.bestScore}%", style = MaterialTheme.typography.labelLarge)
        }
    }
}
