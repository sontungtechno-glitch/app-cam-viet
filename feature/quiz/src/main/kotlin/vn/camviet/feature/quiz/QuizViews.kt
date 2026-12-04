package vn.camviet.feature.quiz

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import vn.camviet.designsystem.CvType
import vn.camviet.domain.learning.Answers
import vn.camviet.domain.learning.AudioRef
import vn.camviet.domain.learning.QuestionKind
import vn.camviet.domain.learning.QuizOption
import vn.camviet.domain.learning.QuizQuestion
import vn.camviet.domain.learning.SessionResult

/** Bilingual labels (Khmer first: learners are Khmer speakers). Final copy comes with the design system labels. */
object QuizLabels {
    const val chooseMeaning = "ជ្រើសរើសអត្ថន័យ · Chọn nghĩa đúng"
    const val chooseWord = "ជ្រើសរើសពាក្យវៀតណាម · Chọn từ tiếng Việt"
    const val listen = "ស្តាប់ ហើយជ្រើសរើស · Nghe và chọn"
    const val match = "ផ្គូផ្គងពាក្យ · Nối từ với nghĩa"
    const val order = "រៀបពាក្យ · Sắp xếp thành câu"
    const val fill = "បំពេញពាក្យ · Điền từ còn thiếu"
    const val check = "ពិនិត្យ · Kiểm tra"
    const val playAgain = "ស្តាប់ម្តងទៀត · Nghe lại"
    const val slow = "យឺត · Chậm"
    const val right = "ត្រឹមត្រូវ! · Đúng rồi!"
    const val wrong = "មិនទាន់ត្រូវ · Chưa đúng"
    const val answerIs = "ចម្លើយ · Đáp án:"
    const val next = "បន្ទាប់ · Tiếp"
    const val retry = "សំណួរនេះត្រឡប់មកវិញ · Câu này được hỏi lại"
    const val passed = "បញ្ចប់មេរៀន! · Hoàn thành bài!"
    const val notPassed = "ព្យាយាមម្តងទៀត · Cố thêm chút nữa"
    const val reviewDone = "រំលឹកបានចប់ · Ôn tập xong"
    const val again = "រៀនម្តងទៀត · Học lại"
    const val done = "ត្រឡប់ទៅទំព័រដើម · Về trang chủ"
    const val noAudio = "មិនមានសំឡេង · Chưa có âm thanh, xem chữ"
    const val typeHere = "វាយនៅទីនេះ · Gõ ở đây"
}

data class QuizUi(
    val question: QuizQuestion,
    val answeredCount: Int,
    val total: Int,
    val isRetry: Boolean,
    val response: String?,
    val correct: Boolean?,
    /** False when the clip is missing or failed the integrity check. */
    val audioAvailable: Boolean,
)

private val CorrectGreen = Color(0xFF2E7D32)

/** Khmer needs the taller line height of the Khmer styles (DESIGN_SYSTEM §2). */
private fun isKmStyle(khmer: Boolean) = if (khmer) CvType.titleKm else CvType.titleVi

/** One question with feedback. Learning screen: no ads, no network. */
@Composable
fun QuizQuestionView(
    ui: QuizUi,
    onAnswer: (String) -> Unit,
    onNext: () -> Unit,
    onPlay: (AudioRef, slow: Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val q = ui.question
    val answered = ui.response != null
    // Listening questions start the clip by themselves.
    LaunchedEffect(q.id, ui.isRetry) {
        val a = q.audio
        if (q.kind.isListening && a != null && ui.audioAvailable) onPlay(a, false)
    }
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        LinearProgressIndicator(progress = { if (ui.total == 0) 1f else ui.answeredCount.toFloat() / ui.total }, modifier = Modifier.fillMaxWidth())
        Text(instruction(q.kind), style = MaterialTheme.typography.labelLarge)
        if (ui.isRetry) Text(QuizLabels.retry, style = MaterialTheme.typography.labelMedium)
        // Generated listening: the word is hidden until answered (unless there is no clip).
        val hidePrompt = q.kind == QuestionKind.LISTEN_PICK_WORD && !answered && ui.audioAvailable
        if (!hidePrompt) {
            Text(q.promptText, style = isKmStyle(q.promptIsKhmer), modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        }
        q.hintKm?.let { Text(it, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center) }
        q.audio?.let { a ->
            if (ui.audioAvailable) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
                    OutlinedButton(onClick = { onPlay(a, false) }) { Text("🔊 " + QuizLabels.playAgain) }
                    OutlinedButton(onClick = { onPlay(a, true) }) { Text("🐢 " + QuizLabels.slow) }
                }
            } else if (q.kind.isListening) {
                Text(QuizLabels.noAudio, style = MaterialTheme.typography.labelMedium)
            }
        }
        when (q.kind) {
            QuestionKind.MATCH -> MatchInput(q, answered, onAnswer)
            QuestionKind.ORDER_WORDS -> OrderInput(q, answered, onAnswer)
            QuestionKind.FILL_BLANK -> FillInput(q, answered, onAnswer)
            else -> q.options.forEachIndexed { i, o -> OptionButton(i, o, ui.response, q.correctOptionId, onAnswer) }
        }
        if (answered) Feedback(q, ui.correct == true, onNext)
    }
}

private fun instruction(kind: QuestionKind) = when (kind) {
    QuestionKind.MEANING_OF_WORD -> QuizLabels.chooseMeaning
    QuestionKind.WORD_FOR_MEANING -> QuizLabels.chooseWord
    QuestionKind.LISTEN_PICK_WORD, QuestionKind.LISTEN_CHOICE -> QuizLabels.listen
    QuestionKind.CHOICE -> ""
    QuestionKind.MATCH -> QuizLabels.match
    QuestionKind.ORDER_WORDS -> QuizLabels.order
    QuestionKind.FILL_BLANK -> QuizLabels.fill
}

@Composable
private fun Feedback(q: QuizQuestion, correct: Boolean, onNext: () -> Unit) {
    Text(
        if (correct) QuizLabels.right else QuizLabels.wrong,
        color = if (correct) CorrectGreen else MaterialTheme.colorScheme.error,
        style = MaterialTheme.typography.titleMedium,
    )
    // Typed answers accepted without tone marks still show the exact spelling.
    if (!correct || q.kind == QuestionKind.FILL_BLANK) Text("${QuizLabels.answerIs} ${q.correctAnswerText}", style = MaterialTheme.typography.bodyLarge)
    q.explanationKm?.let { Text(it, style = MaterialTheme.typography.bodyLarge) }
    q.explanationVi?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
    Button(onClick = onNext, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(QuizLabels.next) }
}

@Composable
private fun OptionButton(index: Int, o: QuizOption, selected: String?, correctId: String?, onSelect: (String) -> Unit) {
    val answered = selected != null
    val border = when {
        answered && o.id == correctId -> BorderStroke(2.dp, CorrectGreen)
        answered && o.id == selected -> BorderStroke(2.dp, MaterialTheme.colorScheme.error)
        else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    }
    OutlinedCard(
        onClick = { onSelect(o.id) },
        enabled = !answered,
        border = border,
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).semantics { contentDescription = "${index + 1}: ${o.text}" },
    ) {
        Text(o.text, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(16.dp))
    }
}

/** Tap a Vietnamese word, then its Khmer meaning. Submits when every word is paired. */
@Composable
private fun MatchInput(q: QuizQuestion, answered: Boolean, onAnswer: (String) -> Unit) {
    val rights = remember(q.id) { q.pairs.map { it.second }.shuffled() }
    val chosen = remember(q.id) { mutableStateMapOf<String, String>() }
    var left by remember(q.id) { mutableStateOf<String?>(null) }
    val correct = q.pairs.toMap()
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            q.pairs.forEach { (l, _) ->
                val paired = chosen[l]
                Chip(
                    text = if (paired != null) "$l = $paired" else l,
                    selected = left == l,
                    state = if (answered && paired != null) paired == correct[l] else null,
                    enabled = !answered,
                ) { left = l; chosen.remove(l) }
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            rights.forEach { r ->
                val used = r in chosen.values
                Chip(text = r, selected = false, state = null, enabled = !answered && !used && left != null) {
                    val l = left ?: return@Chip
                    chosen[l] = r
                    left = q.pairs.map { it.first }.firstOrNull { it !in chosen }
                }
            }
        }
    }
    if (!answered) {
        Button(onClick = { onAnswer(Answers.encodeMatch(chosen.toMap())) }, enabled = chosen.size == q.pairs.size,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(QuizLabels.check) }
    }
}

/** Tap tokens to build the sentence; tap a placed token to take it back. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OrderInput(q: QuizQuestion, answered: Boolean, onAnswer: (String) -> Unit) {
    val placed = remember(q.id) { mutableStateListOf<Int>() }
    OutlinedCard(Modifier.fillMaxWidth().heightIn(min = 64.dp)) {
        FlowRow(Modifier.padding(8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            placed.toList().forEach { i -> Chip(q.tokens[i], selected = true, state = null, enabled = !answered) { placed.remove(i) } }
        }
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        q.tokens.forEachIndexed { i, t -> if (i !in placed) Chip(t, selected = false, state = null, enabled = !answered) { placed.add(i) } }
    }
    if (!answered) {
        Button(onClick = { onAnswer(placed.joinToString(" ") { q.tokens[it] }) }, enabled = placed.size == q.tokens.size,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(QuizLabels.check) }
    }
}

@Composable
private fun FillInput(q: QuizQuestion, answered: Boolean, onAnswer: (String) -> Unit) {
    var text by rememberSaveable(q.id) { mutableStateOf("") }
    OutlinedTextField(
        value = text, onValueChange = { text = it }, enabled = !answered, singleLine = true,
        label = { Text(QuizLabels.typeHere) },
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.None, imeAction = ImeAction.Done, autoCorrectEnabled = false),
        keyboardActions = KeyboardActions(onDone = { if (text.isNotBlank()) onAnswer(text) }),
        modifier = Modifier.fillMaxWidth(),
    )
    if (!answered) {
        Button(onClick = { onAnswer(text) }, enabled = text.isNotBlank(), modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            Text(QuizLabels.check)
        }
    }
}

@Composable
private fun Chip(text: String, selected: Boolean, state: Boolean?, enabled: Boolean, onClick: () -> Unit) {
    val border = when (state) {
        true -> BorderStroke(2.dp, CorrectGreen)
        false -> BorderStroke(2.dp, MaterialTheme.colorScheme.error)
        null -> BorderStroke(if (selected) 2.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline)
    }
    OutlinedCard(onClick = onClick, enabled = enabled, border = border, modifier = Modifier.heightIn(min = 48.dp)) {
        Text(text, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp))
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
    Column(
        modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(32.dp))
        Text(
            when { result.lessonId == null -> QuizLabels.reviewDone; result.passed -> QuizLabels.passed; else -> QuizLabels.notPassed },
            style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center,
        )
        Text("${result.scorePercent}%", style = MaterialTheme.typography.displayMedium)
        Text("${result.correctFirstTry} / ${result.totalQuestions}", style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.height(16.dp))
        Button(onClick = onDone, enabled = saved, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(QuizLabels.done) }
        if (onAgain != null) {
            OutlinedButton(onClick = onAgain, enabled = saved, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(QuizLabels.again) }
        }
    }
}
