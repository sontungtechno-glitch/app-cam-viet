package vn.camviet.domain.learning

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import kotlin.random.Random

class LearningEngineTest {
    private val audio = AudioRef("aud_vi_000002_v1", "pack_core", "audio/02/aud_vi_000002_v1.opus", "ab", 9000, 800)
    private val cards = listOf(
        VocabCard("voc_000001", "xin chào", "សួស្តី", null, "phrase", null),
        VocabCard("voc_000002", "cảm ơn", "អរគុណ", null, "phrase", audio),
        VocabCard("voc_000003", "tạm biệt", "លាហើយ", null, "phrase", null),
        VocabCard("voc_000004", "vâng", "បាទ / ចាស", "Lễ phép", "particle", null),
        VocabCard("voc_000005", "không", "ទេ", null, "adverb", null),
    )
    private val gen = QuizGenerator(Random(7))

    @Test fun `lesson quiz has two questions per card with four distinct options and one right answer`() {
        val qs = gen.forLesson(cards, emptyList())
        assertEquals(10, qs.size)
        assertEquals(qs.size, qs.map { it.id }.toSet().size)
        for (q in qs) {
            assertEquals(4, q.options.size)
            assertEquals(4, q.options.map { it.text }.toSet().size)
            val right = q.options.single { it.id == q.correctOptionId }
            val card = cards.single { it.id == q.itemId }
            assertEquals(if (q.kind == QuestionKind.MEANING_OF_WORD) card.meaningKm else card.wordVi, right.text)
        }
        // Listening only for the card that has audio.
        assertTrue(qs.filter { it.kind == QuestionKind.LISTEN_PICK_WORD }.all { it.audio != null })
        assertTrue(qs.any { it.kind == QuestionKind.LISTEN_PICK_WORD })
        // No two questions about the same word in a row.
        qs.zipWithNext().forEach { (a, b) -> assertNotEquals(a.itemId, b.itemId) }
    }

    @Test fun `no question when there is no possible wrong option`() {
        assertNull(gen.question(cards[0], QuestionKind.MEANING_OF_WORD, listOf(cards[0]), emptyList()))
        assertTrue(gen.forLesson(listOf(cards[0]), emptyList()).isEmpty())
        // The level pool fills in options for a one-word lesson.
        assertEquals(2, gen.forLesson(listOf(cards[0]), cards).size)
    }

    @Test fun `session goes learn then quiz, retries a miss once, scores first tries`() {
        val qs = gen.forLesson(cards, emptyList())
        var t = 1000L
        val s = StudySession("les_a0_001", 1, cards, qs) { t }
        repeat(cards.size) {
            val p = s.phase as StudySession.Phase.Learn
            assertEquals(it, p.index)
            s.nextCard()
        }
        var missed: String? = null
        var answered = 0
        while (true) {
            val p = s.phase
            if (p is StudySession.Phase.Done) break
            p as StudySession.Phase.Quiz
            val pick = if (missed == null && !p.isRetry) p.question.options.first { it.id != p.question.correctOptionId }.id
                .also { missed = p.question.id } else p.question.correctOptionId
            s.select(pick)
            s.select(p.question.correctOptionId) // second tap is ignored
            assertEquals(pick, (s.phase as StudySession.Phase.Quiz).selectedOptionId)
            answered++
            s.next()
        }
        t = 5000L
        assertEquals(11, answered) // 10 + one retry
        val r = (s.phase as StudySession.Phase.Done).result
        assertEquals(10, r.totalQuestions)
        assertEquals(9, r.correctFirstTry)
        assertEquals(90, r.scorePercent)
        assertTrue(r.passed)
        val missedItem = qs.single { it.id == missed }.itemId
        assertEquals(false, r.itemOutcomes[missedItem])
        assertEquals(4, r.itemOutcomes.values.count { it })
    }

    @Test fun `review session has no learn phase`() {
        val s = StudySession(null, 0, cards, gen.forReview(cards, emptyList()))
        assertTrue(s.phase is StudySession.Phase.Quiz)
        s.startQuiz(); s.nextCard() // no-ops
        assertTrue(s.phase is StudySession.Phase.Quiz)
    }

    @Test fun `skip to quiz and go back on cards`() {
        val s = StudySession("les", 1, cards, gen.forLesson(cards, emptyList()))
        s.nextCard(); s.nextCard(); s.previousCard()
        assertEquals(1, (s.phase as StudySession.Phase.Learn).index)
        s.startQuiz()
        assertTrue(s.phase is StudySession.Phase.Quiz)
    }

    @Test fun `spaced repetition intervals grow and reset on a miss`() {
        val d = SpacedRepetition.DAY_MS
        var m = SpacedRepetition.review(null, true, 0)
        assertEquals(1, m.intervalDays); assertEquals(d, m.dueAt)
        m = SpacedRepetition.review(m, true, d)
        assertEquals(3, m.intervalDays)
        m = SpacedRepetition.review(m, true, 4 * d)
        assertEquals(8, m.intervalDays) // 3 × 2.6 ≈ 8
        val miss = SpacedRepetition.review(m, false, 12 * d)
        assertEquals(0, miss.reps); assertEquals(1, miss.lapses)
        assertEquals(12 * d + SpacedRepetition.RELEARN_MS, miss.dueAt)
        assertTrue(miss.ease < m.ease)
        var low = miss
        repeat(20) { low = SpacedRepetition.review(low, false, 0) }
        assertEquals(SpacedRepetition.MIN_EASE, low.ease, 1e-9)
    }

    @Test fun `lesson progress keeps best score and completed status`() {
        fun res(score: Int, at: Long) = SessionResult("les_a0_001", 1, 10, score / 10, emptyMap(), at)
        val p1 = ProgressRules.afterAttempt(null, res(50, 10))
        assertEquals(LessonStatus.IN_PROGRESS, p1.status); assertEquals(1, p1.attempts)
        val p2 = ProgressRules.afterAttempt(p1, res(80, 20))
        assertEquals(LessonStatus.COMPLETED, p2.status); assertEquals(80, p2.bestScore)
        val p3 = ProgressRules.afterAttempt(p2, res(40, 30))
        assertEquals(LessonStatus.COMPLETED, p3.status); assertEquals(80, p3.bestScore); assertEquals(3, p3.attempts)
        assertEquals(30, p3.lastStudiedAt)
    }

    @Test fun `streak counts consecutive local days`() {
        val zone = ZoneId.of("Asia/Phnom_Penh")
        val d = SpacedRepetition.DAY_MS
        // 2026-12-04 10:00 in Phnom Penh (UTC+7) = 03:00 UTC.
        val now = java.time.ZonedDateTime.of(2026, 12, 4, 10, 0, 0, 0, zone).toInstant().toEpochMilli()
        assertEquals(0, Streak.days(emptyList(), now, zone))
        assertEquals(3, Streak.days(listOf(now, now - d, now - 2 * d, now - 4 * d), now, zone))
        // Nothing yet today: yesterday's streak still counts.
        assertEquals(2, Streak.days(listOf(now - d, now - 2 * d), now, zone))
        assertFalse(Streak.studiedToday(listOf(now - d), now, zone))
        // 23:30 local on the 3rd is still "yesterday" even though it is the 3rd 16:30 UTC.
        val lateYesterday = java.time.ZonedDateTime.of(2026, 12, 3, 23, 30, 0, 0, zone).toInstant().toEpochMilli()
        assertEquals(2, Streak.days(listOf(now, lateYesterday), now, zone))
    }

    @Test fun `lesson status maps to db values`() {
        assertEquals("completed", LessonStatus.COMPLETED.dbValue)
        assertEquals(LessonStatus.IN_PROGRESS, LessonStatus.fromDb("in_progress"))
        assertEquals(LessonStatus.NOT_STARTED, LessonStatus.fromDb(null))
    }
}
