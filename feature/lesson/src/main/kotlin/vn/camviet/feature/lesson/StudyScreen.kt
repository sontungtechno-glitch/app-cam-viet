package vn.camviet.feature.lesson

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import vn.camviet.designsystem.CvCard
import vn.camviet.designsystem.CvCloseButton
import vn.camviet.designsystem.CvLabels
import vn.camviet.designsystem.CvPalette
import vn.camviet.designsystem.CvStyleA
import vn.camviet.designsystem.CvTagChip
import vn.camviet.designsystem.CvTheme
import vn.camviet.designsystem.GuideLan
import vn.camviet.designsystem.cvSoftShadow
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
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
    const val exit = "Thoát bài · ចាកចេញ"
    const val examples = "Ví dụ · ឧទាហរណ៍"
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
            phase is StudySession.Phase.Learn -> Column(Modifier.fillMaxSize()) {
                StudyTopBar(phase.index + 1, phase.total, onExit)
                LearnView(phase, ui, audio, actions, viewModel::play, viewModel::nextStep, viewModel::previousStep, viewModel::startQuiz,
                    SpellingActions(toggle = viewModel::toggleSpelling, play = { viewModel.playSpelling(it) },
                        playStep = { id, i -> viewModel.playSpelling(id, i, only = true) }))
            }
            phase is StudySession.Phase.Quiz -> Column(Modifier.fillMaxSize()) {
                StudyTopBar(phase.answeredCount, phase.total, onExit, accent = true)
                QuizQuestionView(
                    ui = QuizUi(phase.question, phase.answeredCount, phase.total, phase.isRetry, phase.response, phase.correct,
                        audioAvailable = phase.question.audio?.audioId !in ui.unavailableAudio, mustListenFirst = ui.mustListenFirst),
                    audio = audio,
                    audioActions = actions,
                    onAnswer = viewModel::answer,
                    onNext = viewModel::next,
                    showProgress = false,
                )
            }
            phase is StudySession.Phase.Done -> SessionResultView(
                result = phase.result, saved = ui.saved,
                onAgain = if (phase.result.lessonId != null) ({ viewModel.start() }) else null,
                onDone = onExit,
            )
        }
    }
}

/** Đánh vần controls of a vocabulary card. */
internal class SpellingActions(
    val toggle: (String) -> Unit,
    val play: (String) -> Unit,
    val playStep: (String, Int) -> Unit,
)

/** Close button, step progress and "n / total" (style A). */
@Composable
private fun StudyTopBar(done: Int, total: Int, onExit: () -> Unit, accent: Boolean = false) {
    val c = CvTheme.colors
    Row(Modifier.fillMaxWidth().padding(start = CvSpacing.xs, end = CvSpacing.screen, top = CvSpacing.xs),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(CvSpacing.sm)) {
        CvCloseButton(LessonLabels.exit, onExit)
        CvProgressBar(progress = if (total == 0) 1f else done.toFloat() / total, modifier = Modifier.weight(1f),
            color = if (accent) c.accent else c.primary)
        CvText("$done/$total", role = CvTextRole.Label, color = c.onSurfaceVariant)
    }
}

@Composable
private fun Message(text: String, action: String, onAction: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(CvSpacing.xl), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        GuideLan(Modifier.size(160.dp).clip(CircleShape).background(CvStyleA.illustrationBg))
        CvText(text, Modifier.padding(top = CvSpacing.lg), textAlign = TextAlign.Center)
        CvButton(action, onClick = onAction, modifier = Modifier.padding(top = CvSpacing.lg))
    }
}

@Composable
private fun ColumnScope.LearnView(
    phase: StudySession.Phase.Learn,
    ui: StudyUi,
    audio: AudioUi,
    actions: AudioActions,
    onPlay: (AudioRef, Boolean, Boolean) -> Unit,
    onNext: () -> Unit,
    onBack: () -> Unit,
    onQuiz: () -> Unit,
    spelling: SpellingActions,
) {
    val c = CvTheme.colors
    fun available(a: AudioRef?) = a != null && a.audioId !in ui.unavailableAudio
    fun playOrNull(a: AudioRef?): (() -> Unit)? = if (available(a)) ({ actions.play(a!!) }) else null
    Column(
        Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = CvSpacing.screen, vertical = CvSpacing.md),
        verticalArrangement = Arrangement.spacedBy(CvSpacing.md),
    ) {
        BilingualText(vi = ui.titleVi, km = ui.titleKm, viRole = CvTextRole.Label, kmRole = CvTextRole.Caption)
        when (val step = phase.step) {
            is LearnStep.Intro -> {
                IntroCard(ui.titleVi, ui.titleKm)
                CvText(LessonLabels.objectives, Modifier.padding(top = CvSpacing.sm), role = CvTextRole.Title)
                step.objectives.forEachIndexed { i, o ->
                    CvCard(radius = 20.dp) {
                        Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(CvSpacing.md)) {
                            Box(Modifier.size(32.dp).clip(CircleShape).background(c.primaryContainer), Alignment.Center) {
                                CvText("${i + 1}", role = CvTextRole.Label, color = c.onPrimaryContainer)
                            }
                            BilingualText(vi = o.vi, km = o.km, modifier = Modifier.weight(1f), viRole = CvTextRole.BodyStrong, kmRole = CvTextRole.Caption)
                        }
                    }
                }
            }
            is LearnStep.Card -> {
                val card = step.card
                VocabCard(vi = card.wordVi, km = card.meaningKm, pronunciationHint = card.note, onPlayAudio = playOrNull(card.audio),
                    modifier = Modifier.fillMaxWidth(),
                    illustration = card.image?.let { img ->
                        { AssetImage(img.path, img.altVi.ifEmpty { card.wordVi }, Modifier.fillMaxWidth().height(220.dp)) }
                    })
                ClipControls(card.audio, available(card.audio), audio, actions)
                card.audio?.takeIf { available(it) }?.let { a ->
                    CvButton(LessonLabels.repeat, onClick = { onPlay(a, false, true) }, variant = CvButtonVariant.Tertiary,
                        leadingIcon = CvIcons.Replay, modifier = Modifier.align(Alignment.CenterHorizontally))
                }
                ui.spelling[card.id]?.let { word ->
                    val open = ui.spellingOpen == card.id
                    SpellingSection(word, open, playingStep = if (open) ui.spellingStep else null,
                        onToggle = { spelling.toggle(card.id) }, onPlay = { spelling.play(card.id) },
                        onPlayStep = { i -> spelling.playStep(card.id, i) })
                }
            }
            is LearnStep.Knowledge -> {
                val kp = step.point
                CvTagChip(LessonLabels.kpType(kp.type), kpIcon(kp.type), c.accentContainer, c.onAccentContainer)
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(c.primaryContainer).padding(CvSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(CvSpacing.sm)) {
                    CvText(kp.explanationKm, color = c.onPrimaryContainer)
                    CvText(kp.explanationVi, role = CvTextRole.BodyStrong, color = c.onPrimaryContainer)
                }
                if (kp.examples.isNotEmpty()) CvText(LessonLabels.examples, Modifier.padding(top = CvSpacing.xs), role = CvTextRole.Label, color = c.onSurfaceVariant)
                kp.examples.forEach { e ->
                    CvCard(radius = 20.dp) {
                        Row(Modifier.padding(start = CvSpacing.lg, end = CvSpacing.sm, top = CvSpacing.md, bottom = CvSpacing.md), verticalAlignment = Alignment.CenterVertically) {
                            BilingualText(vi = e.vi, km = e.km, modifier = Modifier.weight(1f), viRole = CvTextRole.BodyStrong, kmRole = CvTextRole.Caption)
                            if (available(e.audio)) CvIconButton(CvIcons.Speaker, CvLabels.PLAY_AUDIO, onClick = { actions.play(e.audio!!) })
                        }
                    }
                }
            }
            is LearnStep.Conversation -> {
                CvTagChip(LessonLabels.dialogue, CvIcons.Chat, c.successContainer, c.onSuccessContainer)
                step.dialogue.image?.let { img ->
                    // Scene illustration (640×478) above the bubbles; alt text in Khmer for TalkBack.
                    AssetImage(img.path, img.altKm.ifEmpty { img.altVi },
                        Modifier.fillMaxWidth().aspectRatio(640f / 478f).clip(RoundedCornerShape(24.dp)), ContentScale.Crop)
                }
                step.dialogue.lines.forEachIndexed { i, ln ->
                    DialogueBubble(speaker = ln.speaker, textVi = ln.vi, textKm = ln.km, fromLearner = i % 2 == 1,
                        onPlayAudio = playOrNull(ln.audio), modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }
    // Bottom action bar. "Quay lại" is the longer label: give it more room so it stays on one line on phone widths.
    Surface(Modifier.fillMaxWidth().cvSoftShadow(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp), 12.dp),
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp), color = c.surface) {
        Column(Modifier.padding(start = CvSpacing.lg, end = CvSpacing.lg, top = CvSpacing.md, bottom = CvSpacing.sm)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(CvSpacing.sm)) {
                CvButton(LessonLabels.back, onClick = onBack, enabled = phase.index > 0, variant = CvButtonVariant.Secondary, modifier = Modifier.weight(1.4f))
                CvButton(if (phase.index + 1 == phase.total) LessonLabels.toQuiz else LessonLabels.next, onClick = onNext, modifier = Modifier.weight(1f))
            }
            if (phase.index + 1 < phase.total) {
                CvButton(LessonLabels.toQuiz, onClick = onQuiz, variant = CvButtonVariant.Tertiary, modifier = Modifier.align(Alignment.CenterHorizontally))
            }
        }
    }
}

private fun kpIcon(type: String) = when (type) {
    "pronunciation" -> CvIcons.Speaker
    "culture" -> CvIcons.Lotus
    "grammar" -> CvIcons.Book
    else -> CvIcons.Notebook
}

/** Lan opens the lesson (style A guide card). */
@Composable
private fun IntroCard(titleVi: String, titleKm: String) {
    Box(Modifier.fillMaxWidth().height(196.dp).clip(RoundedCornerShape(28.dp))
        .background(Brush.horizontalGradient(0f to Color(0xFFD2EEEA), 0.22f to Color(0xFFE6F3EE), 0.46f to CvStyleA.illustrationBg, 1f to CvStyleA.illustrationBg))) {
        GuideLan(Modifier.align(Alignment.BottomEnd).offset(x = 22.dp, y = 30.dp).size(210.dp))
        Column(Modifier.padding(start = 18.dp, top = 18.dp).widthIn(max = 196.dp)
            .background(Color.White, RoundedCornerShape(20.dp, 20.dp, 20.dp, 6.dp)).padding(horizontal = 14.dp, vertical = 10.dp)) {
            CvText("LAN", role = CvTextRole.Caption, color = CvPalette.Teal40)
            CvText("Hôm nay mình học: $titleVi", role = CvTextRole.BodyStrong, color = CvPalette.Ink)
            CvText("ថ្ងៃនេះយើងរៀន៖ $titleKm", role = CvTextRole.Caption, color = CvPalette.Slate60)
        }
    }
}
