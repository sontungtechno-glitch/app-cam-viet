package vn.camviet.app

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper
import vn.camviet.audio.AudioPlayer
import vn.camviet.audio.PlayMode
import vn.camviet.audio.PlaybackState
import vn.camviet.designsystem.CamVietTheme
import vn.camviet.designsystem.CvTheme
import vn.camviet.domain.learning.Answers
import vn.camviet.domain.learning.AudioRef
import vn.camviet.domain.learning.LearnStep
import vn.camviet.domain.learning.QuestionKind
import vn.camviet.domain.learning.QuizGenerator
import vn.camviet.domain.learning.QuizQuestion
import vn.camviet.domain.learning.SpacedRepetition
import vn.camviet.domain.learning.StudySession
import vn.camviet.domain.learning.Voice
import vn.camviet.feature.home.HomeScreen
import vn.camviet.feature.home.HomeTab
import vn.camviet.feature.home.HomeViewModel
import vn.camviet.feature.lesson.StudyMode
import vn.camviet.feature.lesson.StudyScreen
import vn.camviet.feature.lesson.StudyViewModel
import vn.camviet.feature.settings.SettingsScreen
import vn.camviet.feature.settings.SettingsViewModel
import kotlin.random.Random

/**
 * Screenshots of the real screens with the content built from /content, for review by the owner.
 * Runs only with `-Pscreenshots` (CI workflow "Screenshots"); writes PNGs to app/build/screenshots/.
 * Every frame is also numbered in app/build/screenshots/tour/ to make a short walkthrough video.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w393dp-h852dp-xxhdpi")
class ScreenshotTour {
    @get:Rule val compose = createComposeRule()
    private val app get() = RuntimeEnvironment.getApplication() as CamVietApp
    private var frame = 0
    private var screen by mutableStateOf<@Composable () -> Unit>({})

    @Test fun tour() {
        assumeTrue("run with -Pscreenshots", System.getProperty("camviet.screenshots") == "true")
        // Open both databases and pick the lesson before any screen runs (no lock waits on the main thread).
        val lessonId = runBlocking { app.contentRepository(); app.progressRepository(); pickLesson() }
        compose.setContent {
            CamVietTheme(dark = false) {
                Surface(Modifier.fillMaxSize().safeDrawingPadding(), color = CvTheme.colors.background) { screen() }
            }
        }
        val now = System.currentTimeMillis()

        // 1. Home, first launch.
        val home = HomeViewModel(app.learning)
        show { HomeScreen(home, onOpenLesson = {}, onReview = {}, onSettings = {}) }
        waitFor { !home.ui.value.loading }
        shot("01_home_first_launch")

        // 2. Lesson with the most question kinds.
        val vm = StudyViewModel(app.learning, SilentPlayer, StudyMode.Lesson(lessonId), random = Random(SEED), spelling = app.spelling)
        show { StudyScreen(vm, onExit = {}) }
        waitLoaded(vm)
        val seen = mutableSetOf<String>()
        var step = 0
        while (vm.ui.value.phase is StudySession.Phase.Learn) {
            val p = vm.ui.value.phase as StudySession.Phase.Learn
            val kind = when (p.step) { is LearnStep.Intro -> "intro"; is LearnStep.Card -> "word"; is LearnStep.Knowledge -> "grammar"; is LearnStep.Conversation -> "dialogue" }
            // Two words, every other kind once (the video gets every step).
            val key = if (kind == "word" && "word" in seen) "word2" else kind
            if (seen.add(key)) shot("02_lesson_${"%02d".format(++step)}_$kind") else tourFrame()
            // Đánh vần panel of the first word that has one (opens without playing; then the learner presses Play).
            (p.step as? LearnStep.Card)?.card?.id?.takeIf { it in vm.ui.value.spelling && seen.add("spelling") }?.let { id ->
                vm.toggleSpelling(id); idle()
                shot("02_lesson_${"%02d".format(++step)}_word_spelling")
                vm.toggleSpelling(id); idle()
            }
            if (p.index == p.total - 1) vm.startQuiz() else vm.nextStep()
            idle()
        }
        var missedOnce = false
        val kinds = mutableSetOf<QuestionKind>()
        var q = 0
        while (vm.ui.value.phase is StudySession.Phase.Quiz) {
            val p = vm.ui.value.phase as StudySession.Phase.Quiz
            val first = !p.isRetry && kinds.add(p.question.kind)
            val name = "03_quiz_${"%02d".format(++q)}_${p.question.kind.name.lowercase()}"
            if (first) shot(name) else tourFrame()
            // Listening questions open only after Play (nothing plays by itself).
            p.question.audio?.let { vm.play(it); idle() }
            if (first && p.question.kind.isListening) shot(name + "_played")
            val wrong = !missedOnce && p.question.correctOptionId != null
            if (wrong) missedOnce = true
            vm.answer(if (wrong) p.question.options.first { it.id != p.question.correctOptionId }.id else rightAnswer(p.question))
            idle()
            if (first || wrong) shot(name + if (wrong) "_wrong" else "_right") else tourFrame()
            vm.next()
            idle()
        }
        waitFor { vm.ui.value.saved }
        idle()
        shot("04_lesson_result")

        // 3. Home after the lesson: progress, streak.
        val homeAfter = HomeViewModel(app.learning, clock = { now })
        show { HomeScreen(homeAfter, onOpenLesson = {}, onReview = {}, onSettings = {}) }
        waitFor { !homeAfter.ui.value.loading && homeAfter.ui.value.stats?.studiedToday == true }
        shot("05_home_after_lesson")
        // Bottom-bar tabs (home hub redesign "A · Bạn đồng hành").
        for ((i, tab) in listOf(HomeTab.Learn, HomeTab.Review, HomeTab.Dictionary, HomeTab.Me).withIndex()) {
            val vmTab = HomeViewModel(app.learning, clock = { now })
            show { HomeScreen(vmTab, onOpenLesson = {}, onReview = {}, onSettings = {}, initialTab = tab) }
            waitFor { !vmTab.ui.value.loading }
            Thread.sleep(1500); idle()
            shot("05_tab_${i + 2}_${tab.name.lowercase()}")
        }

        // 4. Review two days later (spaced repetition).
        val review = StudyViewModel(app.learning, SilentPlayer, StudyMode.Review, clock = { now + 2 * SpacedRepetition.DAY_MS }, random = Random(SEED))
        show { StudyScreen(review, onExit = {}) }
        waitLoaded(review)
        shot("06_review_question")
        (review.ui.value.phase as? StudySession.Phase.Quiz)?.let { it.question.audio?.let(review::play); review.answer(rightAnswer(it.question)); idle(); shot("06_review_answered") }

        // 5. Settings: learner context + reading voice.
        runBlocking { app.settings.setVoice(Voice.FEMALE) }
        show {
            SettingsScreen(SettingsViewModel(app.settings.contextPreference, app.settings::setContextPreference, app.settings.voice, app.settings::setVoice), onBack = {})
        }
        shot("07_settings")
    }

    /** The whole home hub in one picture (tall screen), first launch and after the tour's lesson. */
    @Test @Config(qualifiers = "w393dp-h1800dp-xxhdpi")
    fun homeHubTall() {
        assumeTrue("run with -Pscreenshots", System.getProperty("camviet.screenshots") == "true")
        runBlocking { app.contentRepository(); app.progressRepository() }
        compose.setContent {
            CamVietTheme(dark = false) {
                Surface(Modifier.fillMaxSize().safeDrawingPadding(), color = CvTheme.colors.background) { screen() }
            }
        }
        val home = HomeViewModel(app.learning)
        show { HomeScreen(home, onOpenLesson = {}, onReview = {}, onSettings = {}) }
        waitFor { !home.ui.value.loading }
        Thread.sleep(1500); idle()
        shot("00_home_hub_full")
    }

    private suspend fun pickLesson(): String {
        val ids = app.learning.catalog().flatMap { l -> l.units.flatMap { u -> u.lessons.map { it.lessonId } } }
        return ids.maxBy { id ->
            val content = app.learning.lesson(id) ?: return@maxBy -1
            QuizGenerator(Random(SEED)).forLesson(content, app.learning.distractorPool(id)).map { it.kind }.toSet().size * 100 +
                LearnStep.of(content).map { it::class }.toSet().size
        }
    }

    private fun rightAnswer(q: QuizQuestion): String = when {
        q.correctOptionId != null -> q.correctOptionId!!
        q.kind == QuestionKind.MATCH -> Answers.encodeMatch(q.pairs.toMap())
        else -> q.answerText!!
    }

    private fun show(content: @Composable () -> Unit) { screen = content; idle() }

    private fun waitLoaded(vm: StudyViewModel) = waitFor { !vm.ui.value.loading }

    /** Lets IO work finish and its results reach the main thread. */
    private fun waitFor(condition: () -> Boolean) {
        val end = System.currentTimeMillis() + 30_000
        while (!condition()) {
            check(System.currentTimeMillis() < end) { "timed out" }
            ShadowLooper.idleMainLooper(); Thread.sleep(20)
        }
        idle()
    }

    private fun idle() {
        repeat(3) { ShadowLooper.idleMainLooper(); compose.waitForIdle(); Thread.sleep(50) }
    }

    private fun shot(name: String) {
        idle()
        compose.onRoot().captureRoboImage("build/screenshots/$name.png")
        tourFrame()
    }

    private fun tourFrame() {
        compose.onRoot().captureRoboImage("build/screenshots/tour/frame_${"%03d".format(++frame)}.png")
    }

    private object SilentPlayer : AudioPlayer {
        override val state: StateFlow<PlaybackState> = MutableStateFlow(PlaybackState.Idle)
        override fun play(ref: AudioRef, mode: PlayMode) = true
        override fun stop() {}
        override fun release() {}
    }

    private companion object { const val SEED = 7 }
}
