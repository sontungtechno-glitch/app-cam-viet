package vn.camviet.feature.lesson

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import vn.camviet.designsystem.CvType
import vn.camviet.domain.learning.AudioRef
import vn.camviet.domain.learning.LearnStep
import vn.camviet.domain.learning.StudySession
import vn.camviet.feature.quiz.QuizLabels
import vn.camviet.feature.quiz.QuizQuestionView
import vn.camviet.feature.quiz.QuizUi
import vn.camviet.feature.quiz.SessionResultView

object LessonLabels {
    const val objectives = "គោលបំណង · Mục tiêu bài học"
    const val knowledge = "ចំណេះដឹង · Kiến thức"
    const val dialogue = "សន្ទនា · Hội thoại"
    const val next = "បន្ទាប់ · Tiếp"
    const val back = "ថយក្រោយ · Quay lại"
    const val toQuiz = "ទៅលំហាត់ · Làm bài tập"
    const val repeat = "៣ដង · Lặp 3 lần"
    const val nothingToReview = "គ្មានអ្វីត្រូវរំលឹកទេ · Chưa có từ cần ôn"
    const val lessonMissing = "រកមិនឃើញមេរៀន · Không tìm thấy bài học"
    const val error = "មានបញ្ហា · Có lỗi"
    const val retry = "ព្យាយាមម្តងទៀត · Thử lại"
    fun kpType(type: String) = when (type) {
        "grammar" -> "វេយ្យាករណ៍ · Ngữ pháp"
        "pronunciation" -> "ការបញ្ចេញសំឡេង · Phát âm"
        "culture" -> "វប្បធម៌ · Văn hóa"
        else -> "ពាក្យ · Từ vựng"
    }
}

/** Lesson (learn steps → quiz → result) or review session. Learning screen: no ads, offline only. */
@Composable
fun StudyScreen(viewModel: StudyViewModel, onExit: () -> Unit, modifier: Modifier = Modifier) {
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    val phase = ui.phase
    BackHandler(enabled = phase is StudySession.Phase.Learn && phase.index > 0) { viewModel.previousStep() }
    Box(modifier.fillMaxSize()) {
        when {
            ui.error != null -> Message("${LessonLabels.error}: ${ui.error}", LessonLabels.retry) { viewModel.start() }
            ui.loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
            ui.empty -> Message(if (ui.review) LessonLabels.nothingToReview else LessonLabels.lessonMissing,
                QuizLabels.done, onExit)
            phase is StudySession.Phase.Learn -> LearnView(phase, ui, viewModel::play, viewModel::nextStep, viewModel::previousStep, viewModel::startQuiz)
            phase is StudySession.Phase.Quiz -> QuizQuestionView(
                ui = QuizUi(phase.question, phase.answeredCount, phase.total, phase.isRetry, phase.response, phase.correct,
                    audioAvailable = phase.question.audio?.audioId !in ui.unavailableAudio),
                onAnswer = viewModel::answer,
                onNext = viewModel::next,
                onPlay = { a, slow -> viewModel.play(a, slow) },
            )
            phase is StudySession.Phase.Done -> SessionResultView(
                result = phase.result, saved = ui.saved,
                onAgain = if (phase.result.lessonId != null) ({ viewModel.start() }) else null,
                onDone = onExit,
            )
        }
    }
}

@Composable
private fun Message(text: String, action: String, onAction: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text, style = CvType.bodyKm, textAlign = TextAlign.Center)
        Button(onClick = onAction, modifier = Modifier.padding(top = 16.dp)) { Text(action) }
    }
}

@Composable
private fun LearnView(
    phase: StudySession.Phase.Learn,
    ui: StudyUi,
    onPlay: (AudioRef, Boolean, Boolean) -> Unit,
    onNext: () -> Unit,
    onBack: () -> Unit,
    onQuiz: () -> Unit,
) {
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        LinearProgressIndicator(progress = { (phase.index + 1f) / phase.total }, modifier = Modifier.fillMaxWidth())
        Text(ui.titleKm, style = CvType.bodyKm, modifier = Modifier.padding(top = 8.dp))
        Text(ui.titleVi, style = MaterialTheme.typography.labelLarge)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            when (val step = phase.step) {
                is LearnStep.Intro -> {
                    Text(LessonLabels.objectives, style = MaterialTheme.typography.titleMedium)
                    step.objectives.forEach { o ->
                        Text("• " + o.km, style = CvType.bodyKm)
                        Text("  " + o.vi, style = CvType.bodyVi)
                    }
                }
                is LearnStep.Card -> {
                    val c = step.card
                    OutlinedCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(c.wordVi, style = CvType.titleVi, textAlign = TextAlign.Center)
                            Text(c.meaningKm, style = CvType.titleKm, textAlign = TextAlign.Center)
                            c.note?.let { Text(it, style = CvType.bodyVi, textAlign = TextAlign.Center) }
                            AudioRow(c.audio, ui.unavailableAudio, onPlay)
                        }
                    }
                }
                is LearnStep.Knowledge -> {
                    val kp = step.point
                    Text("${LessonLabels.knowledge} · ${LessonLabels.kpType(kp.type)}", style = MaterialTheme.typography.labelLarge)
                    Text(kp.explanationKm, style = CvType.bodyKm)
                    Text(kp.explanationVi, style = CvType.bodyVi)
                    kp.examples.forEach { e ->
                        OutlinedCard(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(12.dp)) {
                                Text(e.vi, style = CvType.titleVi)
                                Text(e.km, style = CvType.bodyKm)
                                AudioRow(e.audio, ui.unavailableAudio, onPlay)
                            }
                        }
                    }
                }
                is LearnStep.Conversation -> {
                    Text(LessonLabels.dialogue, style = MaterialTheme.typography.labelLarge)
                    step.dialogue.lines.forEachIndexed { i, ln ->
                        val mine = i % 2 == 1
                        Row(Modifier.fillMaxWidth()) {
                            if (mine) Spacer(Modifier.weight(0.15f))
                            OutlinedCard(Modifier.weight(0.85f)) {
                                Column(Modifier.padding(12.dp)) {
                                    Text(ln.speaker, style = MaterialTheme.typography.labelMedium)
                                    Text(ln.vi, style = CvType.bodyVi)
                                    Text(ln.km, style = CvType.bodyKm)
                                    AudioRow(ln.audio, ui.unavailableAudio, onPlay)
                                }
                            }
                            if (!mine) Spacer(Modifier.weight(0.15f))
                        }
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onBack, enabled = phase.index > 0, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text(LessonLabels.back) }
            Button(onClick = onNext, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                Text(if (phase.index + 1 == phase.total) LessonLabels.toQuiz else LessonLabels.next)
            }
        }
        if (phase.index + 1 < phase.total) {
            TextButton(onClick = onQuiz, modifier = Modifier.align(Alignment.CenterHorizontally)) { Text(LessonLabels.toQuiz) }
        }
    }
}

@Composable
private fun AudioRow(audio: AudioRef?, unavailable: Set<String>, onPlay: (AudioRef, Boolean, Boolean) -> Unit) {
    if (audio == null || audio.audioId in unavailable) {
        Text(QuizLabels.noAudio, style = MaterialTheme.typography.labelSmall)
        return
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = { onPlay(audio, false, false) }) { Text("🔊") }
        OutlinedButton(onClick = { onPlay(audio, true, false) }) { Text("🐢 " + QuizLabels.slow) }
        OutlinedButton(onClick = { onPlay(audio, false, true) }) { Text("🔁 " + LessonLabels.repeat) }
    }
}
