package vn.camviet.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import vn.camviet.designsystem.BilingualText
import vn.camviet.designsystem.CvButton
import vn.camviet.designsystem.CvButtonVariant
import vn.camviet.designsystem.CvSpacing
import vn.camviet.designsystem.CvText
import vn.camviet.designsystem.CvTextRole
import vn.camviet.designsystem.LessonCard
import vn.camviet.domain.learning.LessonStatus
import vn.camviet.domain.learning.LessonSummary
import vn.camviet.designsystem.LessonStatus as CardStatus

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
            ui.error != null -> CvText("${HomeLabels.broken} (${ui.error})", Modifier.padding(CvSpacing.lg))
            ui.loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
            else -> HomeContent(ui, onOpenLesson, onReview, onSettings)
        }
    }
}

@Composable
private fun HomeContent(ui: HomeUi, onOpenLesson: (String) -> Unit, onReview: () -> Unit, onSettings: () -> Unit) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(CvSpacing.lg), verticalArrangement = Arrangement.spacedBy(CvSpacing.sm)) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                CvText(HomeLabels.appName, role = CvTextRole.Headline)
                CvButton(HomeLabels.settings, onClick = onSettings, variant = CvButtonVariant.Tertiary)
            }
            ui.stats?.let { s ->
                Row(Modifier.fillMaxWidth().padding(vertical = CvSpacing.sm), horizontalArrangement = Arrangement.SpaceBetween) {
                    CvText(HomeLabels.streak(s.streakDays))
                    CvText(HomeLabels.progress(s.completedLessons, s.totalLessons))
                }
                val next = ui.nextLessonId
                if (next != null) CvButton(HomeLabels.continueLesson, onClick = { onOpenLesson(next) }, modifier = Modifier.fillMaxWidth())
                else CvText(HomeLabels.allDone)
                if (s.dueReviews > 0) {
                    CvButton(HomeLabels.review(s.dueReviews), onClick = onReview, variant = CvButtonVariant.Secondary,
                        modifier = Modifier.fillMaxWidth().padding(top = CvSpacing.sm))
                }
            }
        }
        for (level in ui.levels) {
            item(key = level.levelId) {
                BilingualText(vi = level.titleVi, km = level.titleKm, modifier = Modifier.padding(top = CvSpacing.lg), viRole = CvTextRole.Headline)
            }
            for (unit in level.units) {
                item(key = unit.unitId) {
                    BilingualText(vi = unit.titleVi, km = unit.titleKm, modifier = Modifier.padding(top = CvSpacing.sm))
                }
                items(unit.lessons, key = { it.lessonId }) { l -> LessonRow(l) { onOpenLesson(l.lessonId) } }
            }
        }
    }
}

/** No lesson is locked: learners may open any lesson; "Học tiếp" points to the next one. */
@Composable
private fun LessonRow(l: LessonSummary, onClick: () -> Unit) {
    LessonCard(
        titleKm = l.titleKm,
        titleVi = l.titleVi,
        status = when (l.status) {
            LessonStatus.COMPLETED -> CardStatus.Completed
            LessonStatus.IN_PROGRESS -> CardStatus.InProgress
            LessonStatus.NOT_STARTED -> CardStatus.Available
        },
        onClick = onClick,
        progress = if (l.status == LessonStatus.IN_PROGRESS) l.bestScore / 100f else null,
        meta = buildString {
            append("${l.itemCount} từ · ពាក្យ")
            if (l.bestScore > 0) append(" · ${l.bestScore}%")
        },
        modifier = Modifier.fillMaxWidth(),
    )
}
