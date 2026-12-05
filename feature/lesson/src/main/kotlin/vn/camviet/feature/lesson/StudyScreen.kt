package vn.camviet.feature.lesson

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedCard
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import vn.camviet.designsystem.AssetImage
import vn.camviet.designsystem.BilingualText
import vn.camviet.designsystem.CvButton
import vn.camviet.designsystem.CvButtonVariant
import vn.camviet.designsystem.CvIconButton
import vn.camviet.designsystem.CvIcons
import vn.camviet.designsystem.CvProgressBar
import vn.camviet.designsystem.CvSpacing
import vn.camviet.designsystem.CvText
import vn.camviet.designsystem.CvTextRole
import vn.camviet.designsystem.DialogueBubble
import vn.camviet.designsystem.VocabCard
import vn.camviet.domain.learning.AudioRef
import vn.camviet.domain.learning.LearnStep
import vn.camviet.domain.learning.StudySession
import vn.camviet.feature.quiz.AudioActions
import vn.camviet.feature.quiz.AudioUi
import vn.camviet.feature.quiz.ClipControls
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
    val audio = AudioUi(ui.playingAudioId, ui.slow)
    val actions = AudioActions(play = { viewModel.play(it) }, togglePlay = viewModel::togglePlay, toggleSlow = viewModel::toggleSlow)
    BackHandler(enabled = phase is StudySession.Phase.Learn && phase.index > 0) { viewModel.previousStep() }
    Box(modifier.fillMaxSize()) {
        when {
            ui.error != null -> Message("${LessonLabels.error}: ${ui.error}", LessonLabels.retry) { viewModel.start() }
            ui.loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
            ui.empty -> Message(if (ui.review) LessonLabels.nothingToReview else LessonLabels.lessonMissing, QuizLabels.done, onExit)
            phase is StudySession.Phase.Learn -> LearnView(phase, ui, audio, actions, viewModel::play, viewModel::nextStep,
                viewModel::previousStep, viewModel::startQuiz)
            phase is StudySession.Phase.Quiz -> QuizQuestionView(
                ui = QuizUi(phase.question, phase.answeredCount, phase.total, phase.isRetry, phase.response, phase.correct,
                    audioAvailable = phase.question.audio?.audioId !in ui.unavailableAudio),
                audio = audio,
                audioActions = actions,
                onAnswer = viewModel::answer,
                onNext = viewModel::next,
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
    Column(Modifier.fillMaxSize().padding(CvSpacing.xl), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        CvText(text, textAlign = TextAlign.Center)
        CvButton(action, onClick = onAction, modifier = Modifier.padding(top = CvSpacing.lg))
    }
}

@Composable
private fun LearnView(
    phase: StudySession.Phase.Learn,
    ui: StudyUi,
    audio: AudioUi,
    actions: AudioActions,
    onPlay: (AudioRef, Boolean, Boolean) -> Unit,
    onNext: () -> Unit,
    onBack: () -> Unit,
    onQuiz: () -> Unit,
) {
    fun available(a: AudioRef?) = a != null && a.audioId !in ui.unavailableAudio
    fun playOrNull(a: AudioRef?): (() -> Unit)? = if (available(a)) ({ actions.play(a!!) }) else null
    Column(Modifier.fillMaxSize().padding(CvSpacing.lg)) {
        CvProgressBar(progress = (phase.index + 1f) / phase.total, modifier = Modifier.fillMaxWidth())
        BilingualText(vi = ui.titleVi, km = ui.titleKm, modifier = Modifier.padding(top = CvSpacing.sm), viRole = CvTextRole.Label)
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(vertical = CvSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(CvSpacing.md),
        ) {
            when (val step = phase.step) {
                is LearnStep.Intro -> {
                    CvText(LessonLabels.objectives, role = CvTextRole.Title)
                    step.objectives.forEach { o -> BilingualText(vi = "• " + o.vi, km = o.km, viRole = CvTextRole.Body) }
                }
                is LearnStep.Card -> {
                    val c = step.card
                    VocabCard(vi = c.wordVi, km = c.meaningKm, pronunciationHint = c.note, onPlayAudio = playOrNull(c.audio),
                        modifier = Modifier.fillMaxWidth(),
                        illustration = c.image?.let { img ->
                            { AssetImage(img.path, img.altVi.ifEmpty { c.wordVi }, Modifier.fillMaxWidth().height(220.dp)) }
                        })
                    ClipControls(c.audio, available(c.audio), audio, actions)
                    c.audio?.takeIf { available(it) }?.let { a ->
                        CvButton(LessonLabels.repeat, onClick = { onPlay(a, false, true) }, variant = CvButtonVariant.Tertiary,
                            leadingIcon = CvIcons.Replay, modifier = Modifier.align(Alignment.CenterHorizontally))
                    }
                }
                is LearnStep.Knowledge -> {
                    val kp = step.point
                    CvText("${LessonLabels.knowledge} · ${LessonLabels.kpType(kp.type)}", role = CvTextRole.Label)
                    CvText(kp.explanationKm)
                    CvText(kp.explanationVi)
                    kp.examples.forEach { e ->
                        OutlinedCard(Modifier.fillMaxWidth()) {
                            Row(Modifier.padding(CvSpacing.md), verticalAlignment = Alignment.CenterVertically) {
                                BilingualText(vi = e.vi, km = e.km, modifier = Modifier.weight(1f))
                                if (available(e.audio)) CvIconButton(CvIcons.Speaker, vn.camviet.designsystem.CvLabels.PLAY_AUDIO,
                                    onClick = { actions.play(e.audio!!) })
                            }
                        }
                    }
                }
                is LearnStep.Conversation -> {
                    CvText(LessonLabels.dialogue, role = CvTextRole.Label)
                    step.dialogue.lines.forEachIndexed { i, ln ->
                        DialogueBubble(speaker = ln.speaker, textVi = ln.vi, textKm = ln.km, fromLearner = i % 2 == 1,
                            onPlayAudio = playOrNull(ln.audio), modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        }
        // "Quay lại" is the longer label: give it more room so it stays on one line on phone widths.
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(CvSpacing.sm)) {
            CvButton(LessonLabels.back, onClick = onBack, enabled = phase.index > 0, variant = CvButtonVariant.Secondary, modifier = Modifier.weight(1.4f))
            CvButton(if (phase.index + 1 == phase.total) LessonLabels.toQuiz else LessonLabels.next, onClick = onNext, modifier = Modifier.weight(1f))
        }
        if (phase.index + 1 < phase.total) {
            CvButton(LessonLabels.toQuiz, onClick = onQuiz, variant = CvButtonVariant.Tertiary, modifier = Modifier.align(Alignment.CenterHorizontally))
        }
    }
}
