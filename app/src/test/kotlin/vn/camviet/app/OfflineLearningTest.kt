package vn.camviet.app

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import vn.camviet.domain.learning.LearnStep
import vn.camviet.domain.learning.LessonStatus
import vn.camviet.domain.learning.QuizGenerator
import vn.camviet.domain.learning.SessionResult
import vn.camviet.domain.learning.SpacedRepetition
import vn.camviet.domain.learning.StudySession
import java.net.Proxy
import java.net.ProxySelector
import java.net.Socket
import java.net.SocketAddress
import java.net.URI
import java.util.concurrent.atomic.AtomicInteger
import kotlin.random.Random

/**
 * T4-02 (automated part): the whole learning loop with every network connection refused,
 * like airplane mode. Uses the real app container, the content.db built from /content
 * and a real progress.db. Any attempt to open a socket fails the test.
 *
 * The device check in airplane mode (TECH_DESIGN_PHASE1 §7) is still done by QA on a phone.
 */
@RunWith(RobolectricTestRunner::class)
class OfflineLearningTest {
    private val app get() = RuntimeEnvironment.getApplication() as CamVietApp

    @Before fun cutNetwork() = NetworkCut.install()

    @Test fun `learn a lesson, see progress, review it - all offline`() = runBlocking {
        val repo = app.learning
        val day = SpacedRepetition.DAY_MS
        val t0 = 1_780_000_000_000L

        // Home: course map from the bundled content.db.
        val catalog = repo.catalog()
        assertTrue(catalog.isNotEmpty())
        val first = catalog.first().units.first().lessons.first()
        assertEquals(LessonStatus.NOT_STARTED, first.status)
        assertEquals(first.lessonId, repo.nextLessonId())
        app.contentInstaller.markBootOk()

        // Lesson: learn steps, then the quiz, one miss.
        val content = requireNotNull(repo.lesson(first.lessonId))
        assertTrue(content.cards.isNotEmpty())
        val questions = QuizGenerator(Random(1)).forLesson(content, repo.distractorPool(first.lessonId))
        assertTrue("quiz generated offline", questions.isNotEmpty())
        val session = StudySession(content.lessonId, content.contentVersion, LearnStep.of(content), questions) { t0 }
        repeat(LearnStep.of(content).size) { session.nextStep() }
        var missed = false
        while (true) {
            val p = session.phase
            if (p is StudySession.Phase.Done) break
            p as StudySession.Phase.Quiz
            val q = p.question
            val answer = if (!missed && q.correctOptionId != null) {
                missed = true; q.options.first { it.id != q.correctOptionId }.id
            } else rightAnswer(q)
            session.answer(answer)
            session.next()
        }
        val result = (session.phase as StudySession.Phase.Done).result
        repo.recordResult(result)

        // Progress is saved locally and shown on Home.
        val after = repo.catalog().first().units.first().lessons.first()
        assertEquals(if (result.passed) LessonStatus.COMPLETED else LessonStatus.IN_PROGRESS, after.status)
        assertEquals(result.scorePercent, after.bestScore)
        val stats = repo.homeStats(t0 + 60_000)
        assertEquals(1, stats.streakDays)
        assertTrue(stats.studiedToday)

        // Spaced repetition: the missed word is due in 10 minutes, the rest tomorrow.
        val dueSoon = repo.dueCards(t0 + 11 * 60_000, 20)
        assertEquals(result.itemOutcomes.count { !it.value }, dueSoon.size)
        val dueTomorrow = repo.dueCards(t0 + day + 60_000, 20)
        assertEquals(result.itemOutcomes.size, dueTomorrow.size)

        // Review session the next day, also offline.
        val reviewQs = QuizGenerator(Random(2)).forReview(dueTomorrow, repo.reviewPool(dueTomorrow))
        assertTrue(reviewQs.isNotEmpty())
        val review = StudySession(null, 0, emptyList(), reviewQs) { t0 + day + 60_000 }
        while (review.phase is StudySession.Phase.Quiz) {
            review.answer(rightAnswer((review.phase as StudySession.Phase.Quiz).question)); review.next()
        }
        repo.recordResult((review.phase as StudySession.Phase.Done).result)
        assertEquals(0, repo.homeStats(t0 + day + 120_000).dueReviews)
        assertEquals(2, repo.homeStats(t0 + day + 120_000).streakDays)

        // Audio clips, when the content has them, resolve to files inside the app only.
        content.cards.mapNotNull { it.audio }.flatMap { it.files }.forEach { a ->
            val uri = app.packLocator.playableUri(a.pack, a.path)
            assertTrue("$uri must be local", uri == null || uri.startsWith("asset:///") || uri.startsWith("file:"))
        }

        assertEquals("network connections attempted", 0, NetworkCut.attempts.get())
    }

    private fun rightAnswer(q: vn.camviet.domain.learning.QuizQuestion): String = when {
        q.correctOptionId != null -> q.correctOptionId!!
        q.kind == vn.camviet.domain.learning.QuestionKind.MATCH -> vn.camviet.domain.learning.Answers.encodeMatch(q.pairs.toMap())
        else -> q.answerText!!
    }

    @Test fun `context preference from settings filters lesson content`() = runBlocking {
        val id = app.learning.catalog().first().units.first().lessons.first().lessonId
        val all = requireNotNull(app.learning.lesson(id))
        app.settings.setContextPreference(vn.camviet.domain.learning.ContextPreference.STUDENT)
        val student = requireNotNull(app.learning.lesson(id))
        assertTrue(student.cards.all { it.contextTrack != "worker" })
        assertTrue(student.dialogues.all { it.contextTrack != "worker" })
        assertTrue(student.cards.size <= all.cards.size)
        assertEquals(0, NetworkCut.attempts.get())
    }

    @Test fun `a lesson result survives reopening the database`() = runBlocking {
        app.learning.recordResult(SessionResult("les_a0_001", 1, 4, 4, mapOf("voc_000001" to true), 1000L))
        app.progressDb.close()
        val reopened = vn.camviet.progress.ProgressDbFactory.open(app)
        assertEquals(100, reopened.dao().lesson("les_a0_001")!!.bestScore)
        reopened.close()
        assertEquals(0, NetworkCut.attempts.get())
    }
}

/** Refuses every TCP connection in this test JVM (plain and TLS sockets, and HTTP proxies). */
object NetworkCut {
    val attempts = AtomicInteger()
    @Volatile private var installed = false

    @Synchronized fun install() {
        if (installed) return
        installed = true
        @Suppress("DEPRECATION")
        Socket.setSocketImplFactory {
            attempts.incrementAndGet()
            throw java.net.SocketException("offline (airplane mode test)")
        }
        ProxySelector.setDefault(object : ProxySelector() {
            override fun select(uri: URI?): List<Proxy> {
                attempts.incrementAndGet()
                throw IllegalStateException("offline: $uri")
            }
            override fun connectFailed(uri: URI?, sa: SocketAddress?, ioe: java.io.IOException?) = Unit
        })
    }

}
