package vn.camviet.feature.quiz

import androidx.compose.material3.Icon
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import vn.camviet.designsystem.CvCard
import vn.camviet.designsystem.CvConfetti
import vn.camviet.designsystem.CvIconBox
import vn.camviet.designsystem.CvIcons
import vn.camviet.designsystem.CvStyleA
import vn.camviet.designsystem.CvTagChip
import vn.camviet.designsystem.GuideLan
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import vn.camviet.designsystem.AnswerOption
import vn.camviet.designsystem.AssetImage
import vn.camviet.designsystem.CvShapes
import vn.camviet.designsystem.CvTheme
import vn.camviet.designsystem.AnswerState
import vn.camviet.designsystem.AudioPlayerControls
import vn.camviet.designsystem.CvButton
import vn.camviet.designsystem.CvButtonVariant
import vn.camviet.designsystem.CvProgressBar
import vn.camviet.designsystem.CvSpacing
import vn.camviet.designsystem.CvText
import vn.camviet.designsystem.CvTextRole
import vn.camviet.designsystem.FeedbackBanner
import vn.camviet.designsystem.WordChip
import vn.camviet.designsystem.WordChipState
import vn.camviet.domain.learning.Answers
import vn.camviet.domain.learning.AudioRef
import vn.camviet.domain.learning.QuestionKind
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
    const val retryShort = "Hỏi lại · សួរម្តងទៀត"
    const val cheer = "Giỏi lắm! Lan rất vui vì bạn. · ពូកែណាស់!"
    const val encourage = "Không sao, làm lại một lần là nhớ hơn! · មិនអីទេ សាកម្តងទៀត!"
    const val firstTry = "đúng ngay lần đầu"
    const val wordsPractised = "từ đã luyện"
    const val passed = "បញ្ចប់មេរៀន! · Hoàn thành bài!"
    const val notPassed = "ព្យាយាមម្តងទៀត · Cố thêm chút nữa"
    const val reviewDone = "រំលឹកបានចប់ · Ôn tập xong"
    const val again = "រៀនម្តងទៀត · Học lại"
    const val done = "ត្រឡប់ទៅទំព័រដើម · Về trang chủ"
    const val noAudio = "មិនមានសំឡេង · Chưa có âm thanh, xem chữ"
    const val typeHere = "វាយនៅទីនេះ · Gõ ở đây"
    const val tapToListen = "ចុចដើម្បីស្តាប់ · Bấm để nghe"
    const val listenFirst = "ស្តាប់មុនសិន រួចជ្រើសចម្លើយ · Nghe trước, rồi chọn đáp án"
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
    /** Listening question not played yet: answers stay locked until the learner presses Play. */
    val mustListenFirst: Boolean = false,
)

/** State of the shared audio controls (pre-generated clips only). */
data class AudioUi(val playingAudioId: String? = null, val slow: Boolean = false)

class AudioActions(
    val play: (AudioRef) -> Unit,
    val togglePlay: (AudioRef) -> Unit,
    val toggleSlow: () -> Unit,
)

/** Replay / play-pause / slow, from the design system. Text only when the clip is missing. */
@Composable
fun ClipControls(ref: AudioRef?, available: Boolean, audio: AudioUi, actions: AudioActions, modifier: Modifier = Modifier) {
    if (ref == null || !available) {
        CvText(QuizLabels.noAudio, modifier, role = CvTextRole.Caption)
        return
    }
    AudioPlayerControls(
        isPlaying = audio.playingAudioId == ref.audioId,
        slow = audio.slow,
        onPlayPause = { actions.togglePlay(ref) },
        onToggleSlow = actions.toggleSlow,
        onReplay = { actions.play(ref) },
        modifier = modifier.fillMaxWidth(),
    )
}

/** One question with feedback. Learning screen: no ads, no network. */
@Composable
fun QuizQuestionView(
    ui: QuizUi,
    audio: AudioUi,
    audioActions: AudioActions,
    onAnswer: (String) -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
    /** False when the host screen already shows a progress bar (StudyScreen top bar). */
    showProgress: Boolean = true,
) {
    val q = ui.question
    val c = CvTheme.colors
    val answered = ui.response != null
    // Audio never starts by itself: the learner presses Play when ready to listen.
    val locked = ui.mustListenFirst && !answered
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = CvSpacing.screen, vertical = CvSpacing.md),
        verticalArrangement = Arrangement.spacedBy(CvSpacing.md),
    ) {
        if (showProgress) CvProgressBar(progress = if (ui.total == 0) 1f else ui.answeredCount.toFloat() / ui.total, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(CvSpacing.sm)) {
            instruction(q.kind).takeIf { it.isNotEmpty() }?.let { CvTagChip(it, kindIcon(q.kind), c.primaryContainer, c.onPrimaryContainer) }
            if (ui.isRetry) CvTagChip(QuizLabels.retryShort, CvIcons.Replay, c.accentContainer, c.onAccentContainer)
        }
        // Generated listening: the word is hidden until answered (unless there is no clip).
        val hidePrompt = q.kind == QuestionKind.LISTEN_PICK_WORD && !answered && ui.audioAvailable
        CvCard(radius = 28.dp) {
            Column(Modifier.padding(CvSpacing.lg), verticalArrangement = Arrangement.spacedBy(CvSpacing.sm), horizontalAlignment = Alignment.CenterHorizontally) {
                q.image?.let { img ->
                    AssetImage(img.path, img.altVi.ifEmpty { null },
                        Modifier.fillMaxWidth().height(170.dp).clip(RoundedCornerShape(20.dp)).background(CvStyleA.illustrationBg))
                }
                val clip = q.audio
                if (q.kind.isListening && clip != null && ui.audioAvailable) {
                    BigPlayButton(playing = audio.playingAudioId == clip.audioId, onClick = { audioActions.togglePlay(clip) })
                    CvText(if (locked) QuizLabels.listenFirst else QuizLabels.tapToListen, role = CvTextRole.Caption,
                        color = c.onSurfaceVariant, textAlign = TextAlign.Center)
                }
                if (!hidePrompt) CvText(q.promptText, Modifier.fillMaxWidth(), role = CvTextRole.Headline, textAlign = TextAlign.Center)
                q.hintKm?.let { CvText(it, Modifier.fillMaxWidth(), color = c.onSurfaceVariant, textAlign = TextAlign.Center) }
                // Listening: replay and slow once played; other questions: the usual controls.
                if (q.audio != null && !locked) ClipControls(q.audio, ui.audioAvailable, audio, audioActions)
            }
        }
        when (q.kind) {
            QuestionKind.MATCH -> MatchInput(q, answered, onAnswer)
            QuestionKind.ORDER_WORDS -> OrderInput(q, answered, onAnswer)
            QuestionKind.FILL_BLANK -> FillInput(q, answered, onAnswer)
            else -> q.options.forEachIndexed { i, o ->
                val state = when {
                    locked -> AnswerState.Disabled
                    !answered -> AnswerState.Idle
                    o.id == q.correctOptionId -> AnswerState.Correct
                    o.id == ui.response -> AnswerState.Incorrect
                    else -> AnswerState.Disabled
                }
                AnswerOption(
                    leading = { OptionLetter(i, state) },
                    text = o.text,
                    state = state,
                    onClick = { if (!locked) onAnswer(o.id) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        if (answered) Feedback(q, ui.correct == true, onNext)
    }
}

/** The main Play button of a listening question (nothing plays until it is pressed). */
@Composable
private fun BigPlayButton(playing: Boolean, onClick: () -> Unit) {
    val c = CvTheme.colors
    Box(Modifier.size(96.dp).clip(CircleShape).background(c.primaryContainer).padding(10.dp).clip(CircleShape).background(c.primary)
        .clickable(role = Role.Button, onClick = onClick)
        .semantics { contentDescription = QuizLabels.tapToListen }, Alignment.Center) {
        Icon(if (playing) CvIcons.Pause else CvIcons.Play, null, tint = c.onPrimary, modifier = Modifier.size(40.dp))
    }
}

/** A, B, C, D badge in front of a multiple-choice answer. */
@Composable
private fun OptionLetter(i: Int, state: AnswerState) {
    val c = CvTheme.colors
    val (bg, fg) = when (state) {
        AnswerState.Correct -> c.success to c.onSuccess
        AnswerState.Incorrect -> c.error to c.onError
        else -> c.surfaceVariant to c.onSurfaceVariant
    }
    Box(Modifier.size(32.dp).clip(RoundedCornerShape(10.dp)).background(bg).clearAndSetSemantics { }, Alignment.Center) {
        CvText(('A' + i).toString(), role = CvTextRole.Label, color = fg)
    }
}

private fun kindIcon(kind: QuestionKind) = when (kind) {
    QuestionKind.LISTEN_PICK_WORD, QuestionKind.LISTEN_CHOICE -> CvIcons.Speaker
    QuestionKind.MATCH -> CvIcons.Chat
    QuestionKind.ORDER_WORDS, QuestionKind.FILL_BLANK -> CvIcons.Book
    else -> CvIcons.Spark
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
    // Typed answers accepted without tone marks still show the exact spelling.
    val answer = if (!correct || q.kind == QuestionKind.FILL_BLANK) "${QuizLabels.answerIs} ${q.correctAnswerText}" else null
    val detail = listOfNotNull(answer, q.explanationKm, q.explanationVi).joinToString("\n").ifEmpty { null }
    FeedbackBanner(
        correct = correct,
        title = if (correct) QuizLabels.right else QuizLabels.wrong,
        detail = detail,
        actionText = QuizLabels.next,
        onAction = onNext,
        modifier = Modifier.fillMaxWidth(),
    )
}

/** Tap a Vietnamese word, then its Khmer meaning. Submits when every word is paired. */
@Composable
private fun MatchInput(q: QuizQuestion, answered: Boolean, onAnswer: (String) -> Unit) {
    val rights = remember(q.id) { q.pairs.map { it.second }.shuffled() }
    val chosen = remember(q.id) { mutableStateMapOf<String, String>() }
    var left by remember(q.id) { mutableStateOf<String?>(q.pairs.firstOrNull()?.first) }
    val correct = q.pairs.toMap()
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(CvSpacing.sm)) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(CvSpacing.sm)) {
            q.pairs.forEach { (l, _) ->
                val paired = chosen[l]
                WordChip(
                    text = if (paired != null) "$l = $paired" else l,
                    state = when {
                        answered && paired != null -> if (paired == correct[l]) WordChipState.Correct else WordChipState.Incorrect
                        left == l -> WordChipState.Selected
                        else -> WordChipState.Idle
                    },
                    onClick = { if (!answered) { left = l; chosen.remove(l) } },
                )
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(CvSpacing.sm)) {
            rights.forEach { r ->
                val used = r in chosen.values
                WordChip(
                    text = r,
                    state = if (used) WordChipState.Placed else WordChipState.Idle,
                    onClick = {
                        val l = left
                        if (!answered && !used && l != null) {
                            chosen[l] = r
                            left = q.pairs.map { it.first }.firstOrNull { it !in chosen }
                        }
                    },
                )
            }
        }
    }
    if (!answered) {
        CvButton(QuizLabels.check, onClick = { onAnswer(Answers.encodeMatch(chosen.toMap())) },
            enabled = chosen.size == q.pairs.size, modifier = Modifier.fillMaxWidth())
    }
}

/** Tap tokens to build the sentence; tap a placed token to take it back. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OrderInput(q: QuizQuestion, answered: Boolean, onAnswer: (String) -> Unit) {
    val placed = remember(q.id) { mutableStateListOf<Int>() }
    CvCard(radius = 20.dp) {
        FlowRow(Modifier.heightIn(min = 64.dp).padding(CvSpacing.sm), horizontalArrangement = Arrangement.spacedBy(CvSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(CvSpacing.sm)) {
            placed.toList().forEach { i ->
                WordChip(q.tokens[i], state = WordChipState.Selected, onClick = { if (!answered) placed.remove(i) })
            }
        }
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(CvSpacing.sm), verticalArrangement = Arrangement.spacedBy(CvSpacing.sm)) {
        q.tokens.forEachIndexed { i, t ->
            WordChip(t, state = if (i in placed) WordChipState.Placed else WordChipState.Idle,
                onClick = { if (!answered && i !in placed) placed.add(i) })
        }
    }
    if (!answered) {
        CvButton(QuizLabels.check, onClick = { onAnswer(placed.joinToString(" ") { q.tokens[it] }) },
            enabled = placed.size == q.tokens.size, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun FillInput(q: QuizQuestion, answered: Boolean, onAnswer: (String) -> Unit) {
    var text by rememberSaveable(q.id) { mutableStateOf("") }
    OutlinedTextField(
        value = text, onValueChange = { text = it }, enabled = !answered, singleLine = true,
        label = { CvText(QuizLabels.typeHere, role = CvTextRole.Label) },
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.None, imeAction = ImeAction.Done, autoCorrectEnabled = false),
        keyboardActions = KeyboardActions(onDone = { if (text.isNotBlank()) onAnswer(text) }),
        modifier = Modifier.fillMaxWidth(),
    )
    if (!answered) CvButton(QuizLabels.check, onClick = { onAnswer(text) }, enabled = text.isNotBlank(), modifier = Modifier.fillMaxWidth())
}

/**
 * End of a session. This is the LESSON_RESULT screen: :app may place an ad around it
 * (P-008); this module itself never shows ads. Style A: Lan, score ring, light confetti on a pass.
 */
@Composable
fun SessionResultView(
    result: SessionResult,
    saved: Boolean,
    onAgain: (() -> Unit)?,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = CvTheme.colors
    val review = result.lessonId == null
    val happy = review || result.passed
    Box(modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = CvSpacing.xl, vertical = CvSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(CvSpacing.md),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.padding(top = CvSpacing.lg).size(200.dp), Alignment.Center) {
                Box(Modifier.size(200.dp).clip(CircleShape).background(Brush.radialGradient(listOf(c.accentContainer, c.background))))
                GuideLan(Modifier.size(176.dp).clip(CircleShape).background(CvStyleA.illustrationBg))
            }
            CvText(
                when { review -> QuizLabels.reviewDone; result.passed -> QuizLabels.passed; else -> QuizLabels.notPassed },
                role = CvTextRole.Headline, textAlign = TextAlign.Center,
            )
            CvText(if (happy) QuizLabels.cheer else QuizLabels.encourage, role = CvTextRole.Body, color = c.onSurfaceVariant, textAlign = TextAlign.Center)
            ScoreRing(result.scorePercent, if (happy) c.success else c.accent)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(CvSpacing.md)) {
                ResultStat(CvIcons.Check, c.successContainer, c.onSuccessContainer, "${result.correctFirstTry}/${result.totalQuestions}", QuizLabels.firstTry, Modifier.weight(1f))
                ResultStat(CvIcons.Notebook, c.primaryContainer, c.onPrimaryContainer, "${result.itemOutcomes.size}", QuizLabels.wordsPractised, Modifier.weight(1f))
            }
            Spacer(Modifier.height(CvSpacing.sm))
            CvButton(QuizLabels.done, onClick = onDone, enabled = saved, modifier = Modifier.fillMaxWidth())
            if (onAgain != null) {
                CvButton(QuizLabels.again, onClick = onAgain, enabled = saved, variant = CvButtonVariant.Secondary, modifier = Modifier.fillMaxWidth())
            }
        }
        if (happy) CvConfetti(Modifier.fillMaxSize())
    }
}

@Composable
private fun ScoreRing(percent: Int, color: androidx.compose.ui.graphics.Color) {
    val track = CvTheme.colors.surfaceVariant
    val motion = CvTheme.motion
    val sweep by animateFloatAsState(percent / 100f, tween(if (motion.reduced) 0 else 900), label = "score")
    Box(Modifier.size(120.dp).semantics { contentDescription = "$percent%" }, Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = Stroke(12.dp.toPx(), cap = StrokeCap.Round)
            drawArc(track, -90f, 360f, false, style = stroke)
            drawArc(color, -90f, 360f * sweep, false, style = stroke)
        }
        CvText("$percent%", role = CvTextRole.Headline)
    }
}

@Composable
private fun ResultStat(icon: androidx.compose.ui.graphics.vector.ImageVector, bg: androidx.compose.ui.graphics.Color, fg: androidx.compose.ui.graphics.Color,
                       value: String, label: String, modifier: Modifier) {
    CvCard(modifier, radius = 20.dp) {
        Row(Modifier.padding(CvSpacing.md), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(CvSpacing.sm)) {
            CvIconBox(icon, bg, fg, size = 40.dp, iconSize = 22.dp, radius = 13.dp)
            Column {
                CvText(value, role = CvTextRole.Title)
                CvText(label, role = CvTextRole.Caption, color = CvTheme.colors.onSurfaceVariant)
            }
        }
    }
}
