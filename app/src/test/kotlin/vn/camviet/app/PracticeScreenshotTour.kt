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
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performScrollToNode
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
import vn.camviet.domain.learning.AudioRef
import vn.camviet.domain.practice.ListenMode
import vn.camviet.domain.practice.ListenQuestion
import vn.camviet.feature.home.HomeScreen
import vn.camviet.feature.home.HomeTab
import vn.camviet.feature.home.HomeViewModel
import vn.camviet.feature.practice.BadgesSection
import vn.camviet.feature.practice.BadgesViewModel
import vn.camviet.feature.practice.ListenScreen
import vn.camviet.feature.practice.ListeningScreen
import vn.camviet.feature.practice.ListeningViewModel
import vn.camviet.feature.practice.PhrasebookScreen
import vn.camviet.feature.practice.PhrasebookViewModel
import kotlin.random.Random

/**
 * Screenshots of "Luyện nghe", "Câu giao tiếp" and the badges with the content built from /content.
 * Runs only with `-Pscreenshots` (CI workflow "Screenshots"); writes PNGs to app/build/screenshots/practice/.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w393dp-h852dp-xxhdpi")
class PracticeScreenshotTour {
    @get:Rule val compose = createComposeRule()
    private val app get() = RuntimeEnvironment.getApplication() as CamVietApp
    private var screen by mutableStateOf<@Composable () -> Unit>({})

    @Test fun practice() {
        assumeTrue("run with -Pscreenshots", System.getProperty("camviet.screenshots") == "true")
        runBlocking { app.contentRepository(); app.progressRepository() }
        compose.setContent {
            CamVietTheme(dark = false) {
                Surface(Modifier.fillMaxSize().safeDrawingPadding(), color = CvTheme.colors.background) { screen() }
            }
        }

        // 1. Home hub with the "Luyện nghe" tile.
        val home = HomeViewModel(app.learning)
        show { HomeScreen(home, onOpenLesson = {}, onReview = {}, onSettings = {}) }
        waitFor { !home.ui.value.loading }
        Thread.sleep(1000); idle()
        shot("p01_home")

        // 2. Listening hub, then a mixed drill: one of each question kind, one wrong answer.
        val listen = ListeningViewModel(app.practice, SilentPlayer, random = Random(SEED))
        show { ListeningScreen(listen, onBack = {}) }
        waitFor { !listen.ui.value.loading }
        shot("p02_listening_hub")
        listen.start(ListenMode.MIXED); idle()
        val seen = mutableSetOf<ListenQuestion.Type>()
        var wrongShown = false
        while (true) {
            val d = listen.ui.value.screen as? ListenScreen.Drill ?: break
            val q = d.question
            val first = seen.add(q.type)
            if (first) { Thread.sleep(800); shot("p03_q_${q.type.name.lowercase()}") }
            val wrong = !wrongShown && q.correctId != null && q.type != ListenQuestion.Type.PICK_PICTURE
            if (wrong) wrongShown = true
            // Answers open only after the learner pressed Play (no auto-play).
            listen.play(q.item.audio); idle()
            listen.answer(if (q.type == ListenQuestion.Type.ORDER_WORDS) q.item.vi
                else if (wrong) q.options.first { it.id != q.correctId }.id else q.correctId!!)
            idle()
            if (first || wrong) { Thread.sleep(500); shot("p03_q_${q.type.name.lowercase()}_${if (wrong) "wrong" else "right"}") }
            listen.next(); idle()
        }
        waitFor { (listen.ui.value.screen as? ListenScreen.Result)?.saved == true }
        shot("p04_listening_result")

        // A perfect drill earns "Tai thính".
        listen.start(ListenMode.WORDS); idle()
        while (true) {
            val d = listen.ui.value.screen as? ListenScreen.Drill ?: break
            listen.play(d.question.item.audio)
            listen.answer(d.question.correctId ?: d.question.item.vi); listen.next(); idle()
        }
        waitFor { (listen.ui.value.screen as? ListenScreen.Result)?.saved == true }
        Thread.sleep(500); idle()
        shot("p05_listening_result_badge")

        // 3. A whole dialogue, with text and with text hidden.
        listen.backToHub(); idle()
        listen.ui.value.pool?.dialogues?.maxByOrNull { it.lines.size }?.let { d ->
            listen.openDialogue(d); idle()
            shot("p06_dialogue")
            listen.toggleText(); idle()
            shot("p07_dialogue_hidden_text")
        }

        // 4. Phrasebook: situations, then "Đi chợ" and "Hỏi đường".
        val phrases = PhrasebookViewModel(app.practice, SilentPlayer, load = { app.phrasebooks() })
        show { PhrasebookScreen(phrases, onBack = {}) }
        waitFor { !phrases.ui.value.loading }
        shot("p08_phrasebook")
        for ((i, id) in listOf("market", "directions", "work", "greet", "help").withIndex()) {
            phrases.openSituation(id); idle()
            if (i < 2) shot("p09_phrases_$id")
            phrases.close(); idle()
        }

        // 5. "Tôi" with the badges.
        val me = HomeViewModel(app.learning)
        val badges = BadgesViewModel(app.practice)
        show { HomeScreen(me, onOpenLesson = {}, onReview = {}, onSettings = {}, initialTab = HomeTab.Me, badges = { m -> BadgesSection(badges, m) }) }
        waitFor { !me.ui.value.loading && !badges.ui.value.loading }
        Thread.sleep(800); idle()
        shot("p10_me_badges")
    }

    /** Tab "Học" scrolled to the A1 level, with its culture card. */
    @Test fun learnA1() {
        assumeTrue("run with -Pscreenshots", System.getProperty("camviet.screenshots") == "true")
        runBlocking { app.contentRepository(); app.progressRepository() }
        compose.setContent {
            CamVietTheme(dark = false) {
                Surface(Modifier.fillMaxSize().safeDrawingPadding(), color = CvTheme.colors.background) { screen() }
            }
        }
        val vm = HomeViewModel(app.learning)
        show { HomeScreen(vm, onOpenLesson = {}, onReview = {}, onSettings = {}, initialTab = HomeTab.Learn) }
        waitFor { !vm.ui.value.loading }
        Thread.sleep(800); idle()
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Sơ cấp A1"))
        idle(); shot("p11_learn_a1")
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Buổi sáng sớm quanh hồ"))
        idle(); shot("p12_learn_a1_culture")
    }

    /** "Tôi" in one tall picture, to see the whole badges grid. */
    @Test @Config(qualifiers = "w393dp-h1600dp-xxhdpi")
    fun meTall() {
        assumeTrue("run with -Pscreenshots", System.getProperty("camviet.screenshots") == "true")
        runBlocking { app.contentRepository(); app.progressRepository(); app.practice.markSituationOpened("market") }
        compose.setContent {
            CamVietTheme(dark = false) {
                Surface(Modifier.fillMaxSize().safeDrawingPadding(), color = CvTheme.colors.background) { screen() }
            }
        }
        val me = HomeViewModel(app.learning)
        val badges = BadgesViewModel(app.practice)
        show { HomeScreen(me, onOpenLesson = {}, onReview = {}, onSettings = {}, initialTab = HomeTab.Me, badges = { m -> BadgesSection(badges, m) }) }
        waitFor { !me.ui.value.loading && !badges.ui.value.loading }
        Thread.sleep(800); idle()
        shot("p00_me_tall")
    }

    private fun show(content: @Composable () -> Unit) { screen = content; idle() }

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
        compose.onRoot().captureRoboImage("build/screenshots/practice/$name.png")
    }

    private object SilentPlayer : AudioPlayer {
        override val state: StateFlow<PlaybackState> = MutableStateFlow(PlaybackState.Idle)
        override fun play(ref: AudioRef, mode: PlayMode) = true
        override fun stop() {}
        override fun release() {}
    }

    private companion object { const val SEED = 11 }
}
