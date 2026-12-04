package vn.camviet.feature.quiz

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import vn.camviet.designsystem.CvColors
import vn.camviet.designsystem.CvType
import vn.camviet.domain.learning.AudioRef
import vn.camviet.domain.learning.QuestionKind
import vn.camviet.domain.learning.QuizOption
import vn.camviet.domain.learning.QuizQuestion
import vn.camviet.domain.learning.SessionResult

/** Bilingual labels (Khmer first: learners are Khmer speakers). Final copy comes with T3-01. */
object QuizLabels {
    const val chooseMeaning = "ជ្រើសរើសអត្ថន័យ · Chọn nghĩa đúng"
    const val chooseWord = "ជ្រើសរើសពាក្យវៀតណាម · Chọn từ tiếng Việt"
    const val listen = "ស្តាប់ ហើយជ្រើសរើស · Nghe và chọn"
    const val playAgain = "ស្តាប់ម្តងទៀត · Nghe lại"
    const val slow = "យឺត · Chậm"
    const val right = "ត្រឹមត្រូវ! · Đúng rồi!"
    const val wrong = "មិនទាន់ត្រូវ · Chưa đúng"
    const val answerIs = "ចម្លើយ · Đáp án:"
    const val next = "បន្ទាប់ · Tiếp"
    const val retryLater = "សំណួរនេះនឹងត្រឡប់មកវិញ · Câu này sẽ được hỏi lại"
    const val passed = "បញ្ចប់មេរៀន! · Hoàn thành bài!"
    const val notPassed = "ព្យាយាមម្តងទៀត · Cố thêm chút nữa"
    const val reviewDone = "រំលឹកបានចប់ · Ôn tập xong"
    const val again = "រៀនម្តងទៀត · Học lại"
    const val done = "ត្រឡប់ទៅទំព័រដើម · Về trang chủ"
    const val noAudio = "មិនមានសំឡេង · Âm thanh chưa có, xem chữ"
}

data class QuizUi(
    val question: QuizQuestion,
    val answeredCount: Int,
    val total: Int,
    val isRetry: Boolean,
    val selectedOptionId: String?,
    /** False when the clip is missing or failed the integrity check. */
    val audioAvailable: Boolean,
)

/** One multiple-choice question with feedback. No ads, no network (learning screen). */
@Composable
fun QuizQuestionView(
    ui: QuizUi,
    onSelect: (String) -> Unit,
    onNext: () -> Unit,
    onPlay: (AudioRef, slow: Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val q = ui.question
    val answered = ui.selectedOptionId != null
    val correct = ui.selectedOptionId == q.correctOptionId
    // Listening questions start the clip by themselves.
    LaunchedEffect(q.id, ui.isRetry) {
        if (q.kind == QuestionKind.LISTEN_PICK_WORD && q.audio != null && ui.audioAvailable) onPlay(q.audio!!, false)
    }
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        LinearProgressIndicator(progress = { if (ui.total == 0) 1f else ui.answeredCount.toFloat() / ui.total }, modifier = Modifier.fillMaxWidth())
        Text(
            when (q.kind) {
                QuestionKind.MEANING_OF_WORD -> QuizLabels.chooseMeaning
                QuestionKind.WORD_FOR_MEANING -> QuizLabels.chooseWord
                QuestionKind.LISTEN_PICK_WORD -> QuizLabels.listen
            },
            style = CvType.bodyKm,
        )
        if (ui.isRetry) Text(QuizLabels.retryLater, style = MaterialTheme.typography.labelMedium)
        val showPromptText = q.kind != QuestionKind.LISTEN_PICK_WORD || answered || !ui.audioAvailable
        if (showPromptText) {
            Text(
                q.promptText,
                style = if (q.promptIsKhmer) CvType.titleKm else CvType.titleVi,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
        }
        q.audio?.let { a ->
            if (ui.audioAvailable) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
                    OutlinedButton(onClick = { onPlay(a, false) }) { Text("🔊 " + QuizLabels.playAgain) }
                    OutlinedButton(onClick = { onPlay(a, true) }) { Text("🐢 " + QuizLabels.slow) }
                }
            } else if (q.kind == QuestionKind.LISTEN_PICK_WORD) {
                Text(QuizLabels.noAudio, style = MaterialTheme.typography.labelMedium)
            }
        }
        q.options.forEachIndexed { i, o -> OptionButton(i, o, ui.selectedOptionId, q.correctOptionId, onSelect) }
        if (answered) {
            Text(
                if (correct) QuizLabels.right else QuizLabels.wrong,
                color = if (correct) CvColors.success else CvColors.error,
                style = CvType.titleKm,
            )
            if (!correct) Text("${QuizLabels.answerIs} ${q.options.first { it.id == q.correctOptionId }.text}", style = CvType.bodyKm)
            Button(onClick = onNext, modifier = Modifier.fillMaxWidth()) { Text(QuizLabels.next) }
        }
    }
}

@Composable
private fun OptionButton(index: Int, o: QuizOption, selected: String?, correctId: String, onSelect: (String) -> Unit) {
    val answered = selected != null
    val border = when {
        answered && o.id == correctId -> BorderStroke(2.dp, CvColors.success)
        answered && o.id == selected -> BorderStroke(2.dp, CvColors.error)
        else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    }
    OutlinedCard(
        onClick = { onSelect(o.id) },
        enabled = !answered,
        border = border,
        modifier = Modifier.fillMaxWidth().semantics { contentDescription = "option ${index + 1}: ${o.text}" },
    ) {
        Text(o.text, style = if (o.isKhmer) CvType.bodyKm else CvType.bodyVi, modifier = Modifier.padding(16.dp))
    }
}

/**
 * End of a session. This is the LESSON_RESULT screen: :app may place an ad around it
 * (P-008); this module itself never shows ads.
 */
@Composable
fun SessionResultView(
    result: SessionResult,
    saved: Boolean,
    onAgain: (() -> Unit)?,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(32.dp))
        Text(
            when { result.lessonId == null -> QuizLabels.reviewDone; result.passed -> QuizLabels.passed; else -> QuizLabels.notPassed },
            style = CvType.titleKm, textAlign = TextAlign.Center,
        )
        Text("${result.scorePercent}%", style = MaterialTheme.typography.displayMedium)
        Text("${result.correctFirstTry} / ${result.totalQuestions}", style = CvType.bodyVi)
        Spacer(Modifier.height(16.dp))
        Button(onClick = onDone, enabled = saved, modifier = Modifier.fillMaxWidth()) { Text(QuizLabels.done) }
        if (onAgain != null) OutlinedButton(onClick = onAgain, enabled = saved, modifier = Modifier.fillMaxWidth()) { Text(QuizLabels.again) }
    }
}
