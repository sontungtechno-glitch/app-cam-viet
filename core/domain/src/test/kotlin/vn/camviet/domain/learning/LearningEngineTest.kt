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
    private val audio = AudioRef.single("aud_vi_000002_v1", "pack_core", "audio/02/aud_vi_000002_v1.opus", "ab", 9000, 800)
    private val cards = listOf(
        VocabCard("voc_000001", "xin chào", "សួស្តី", null, "phrase", null),
        VocabCard("voc_000002", "cảm ơn", "អរគុណ", null, "phrase", audio),
        VocabCard("voc_000003", "tạm biệt", "លាហើយ", null, "phrase", null),
        VocabCard("voc_000004", "vâng", "បាទ / ចាស", "Lễ phép", "particle", null),
        VocabCard("voc_000005", "không", "ទេ", null, "adverb", null),
    )
    private val steps = cards.map { LearnStep.Card(it) }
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
        val s = StudySession("les_a0_001", 1, steps, qs) { t }
        repeat(cards.size) {
            val p = s.phase as StudySession.Phase.Learn
            assertEquals(it, p.index)
            s.nextStep()
        }
        var missed: String? = null
        var answered = 0
        while (true) {
            val p = s.phase
            if (p is StudySession.Phase.Done) break
            p as StudySession.Phase.Quiz
            val pick = if (missed == null && !p.isRetry) p.question.options.first { it.id != p.question.correctOptionId }.id
                .also { missed = p.question.id } else p.question.correctOptionId!!
            s.answer(pick)
            s.answer(p.question.correctOptionId!!) // second tap is ignored
            assertEquals(pick, (s.phase as StudySession.Phase.Quiz).response)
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
        val s = StudySession(null, 0, emptyList(), gen.forReview(cards, emptyList()))
        assertTrue(s.phase is StudySession.Phase.Quiz)
        s.startQuiz(); s.nextStep() // no-ops
        assertTrue(s.phase is StudySession.Phase.Quiz)
    }

    @Test fun `skip to quiz and go back on cards`() {
        val s = StudySession("les", 1, steps, gen.forLesson(cards, emptyList()))
        s.nextStep(); s.nextStep(); s.previousStep()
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

    // ---- extended content (schema v2) ----

    private fun authored(id: String, type: String, payload: vn.camviet.domain.content.QuestionPayload,
                         promptKm: String? = "សំណួរ", promptVi: String? = null, audio: AudioRef? = null, track: String = "all") =
        AuthoredQuestion(id, type, promptKm, promptVi, audio, payload, "km", "vi", track, 1)


    @Test fun `authored questions are converted and checked`() {
        val mcq = gen.fromAuthored(authored("q_a0_001_02", "mcq",
            vn.camviet.domain.content.QuestionPayload(options = listOf(vn.camviet.domain.content.QuestionPayload.Option("a", "Chào em!"),
                vn.camviet.domain.content.QuestionPayload.Option("b", "Chào anh!")), answerIds = listOf("b"))))!!
        assertEquals(QuestionKind.CHOICE, mcq.kind)
        assertTrue(mcq.promptIsKhmer)
        assertTrue(mcq.isCorrect("q_a0_001_02:b")); assertFalse(mcq.isCorrect("q_a0_001_02:a"))
        assertEquals("Chào anh!", mcq.correctAnswerText)
        assertFalse(mcq.srsItem)

        val match = gen.fromAuthored(authored("q_a0_001_03", "match", vn.camviet.domain.content.QuestionPayload(pairs = listOf(
            vn.camviet.domain.content.QuestionPayload.MatchPair("vâng", "បាទ"), vn.camviet.domain.content.QuestionPayload.MatchPair("không", "ទេ")))))!!
        assertTrue(match.isCorrect(Answers.encodeMatch(mapOf("không" to "ទេ", "vâng" to "បាទ"))))
        assertFalse(match.isCorrect(Answers.encodeMatch(mapOf("không" to "បាទ", "vâng" to "ទេ"))))

        val order = gen.fromAuthored(authored("q_a0_002_01", "order_words",
            vn.camviet.domain.content.QuestionPayload(tokens = listOf("tên", "Tôi", "Sokha", "là"), answerText = "Tôi tên là Sokha")))!!
        assertNotEquals("Tôi tên là Sokha", order.tokens.joinToString(" "))
        assertTrue(order.isCorrect("Tôi tên là Sokha")); assertFalse(order.isCorrect("Tôi là tên Sokha"))

        val fill = gen.fromAuthored(authored("q_a0_002_03", "fill_blank", vn.camviet.domain.content.QuestionPayload(answerText = "Campuchia"),
            promptKm = "កម្ពុជា", promptVi = "Tôi là người ____."))!!
        assertEquals("Tôi là người ____.", fill.promptText); assertEquals("កម្ពុជា", fill.hintKm)
        assertTrue(fill.isCorrect(" campuchia. "))
        val tones = gen.fromAuthored(authored("q_a0_008_01", "fill_blank", vn.camviet.domain.content.QuestionPayload(answerText = "Mấy"), promptVi = "____ giờ?"))!!
        assertTrue(tones.isCorrect("mấy")); assertTrue(tones.isCorrect("may")) // no tone marks on a Khmer keyboard
        assertFalse(tones.isCorrect("mai"))
        assertTrue(Answers.looseEquals("Duong", "Đường"))

        // Listening question whose clip is not produced yet is skipped; unknown types too.
        assertNull(gen.fromAuthored(authored("q_a0_001_01", "listen_choose", mcqPayload())))
        assertNull(gen.fromAuthored(authored("q_a0_001_09", "essay", mcqPayload())))
        assertEquals(QuestionKind.LISTEN_CHOICE, gen.fromAuthored(authored("q_a0_001_01", "listen_choose", mcqPayload(), audio = audio))!!.kind)
    }

    private fun mcqPayload() = vn.camviet.domain.content.QuestionPayload(
        options = listOf(vn.camviet.domain.content.QuestionPayload.Option("a", "cảm ơn"), vn.camviet.domain.content.QuestionPayload.Option("b", "tạm biệt")),
        answerIds = listOf("a"))

    @Test fun `lesson with extended content - steps, context filter, quiz mix`() {
        val content = LessonContent(
            "les_a0_001", "សួស្តី", "Xin chào", 1, cards + VocabCard("voc_000090", "đồng nghiệp", "សហការី", null, "noun", null, "worker"),
            objectives = listOf(Objective("Chào hỏi.", "ជម្រាបសួរ។")),
            knowledgePoints = listOf(KnowledgePoint("kp_a0_001_01", "culture", "vi", "km", listOf(
                Example("Xin chào!", "សួស្តី!", "all", null), Example("Chào bạn!", "សួស្តីមិត្ត!", "student", null),
                Example("Chào anh!", "ជម្រាបសួរបង!", "worker", null)))),
            dialogues = listOf(Dialogue("dlg_a0_001_01", "school", "student", listOf(DialogueLine("Lan", "Chào bạn!", "សួស្តី!", null))),
                Dialogue("dlg_a0_001_02", "work", "worker", listOf(DialogueLine("Hoa", "Chào em!", "សួស្តី!", null)))),
            questions = listOf(authored("q_a0_001_02", "mcq", mcqPayload()), authored("q_a0_001_05", "mcq", mcqPayload(), track = "worker")),
        )
        val student = content.forContext(ContextPreference.STUDENT)
        assertEquals(5, student.cards.size)
        assertEquals(listOf("all", "student"), student.knowledgePoints.single().examples.map { it.contextTrack })
        assertEquals(listOf("dlg_a0_001_01"), student.dialogues.map { it.id })
        assertEquals(listOf("q_a0_001_02"), student.questions.map { it.id })
        assertEquals(content, content.forContext(ContextPreference.ALL))

        val steps = LearnStep.of(student)
        assertTrue(steps.first() is LearnStep.Intro)
        assertEquals(listOf(1, 5, 1, 1), listOf(
            steps.count { it is LearnStep.Intro }, steps.count { it is LearnStep.Card },
            steps.count { it is LearnStep.Knowledge }, steps.count { it is LearnStep.Conversation }))

        val quiz = gen.forLesson(student, emptyList())
        assertEquals(5 + 1, quiz.size) // one per word + the authored question
        assertEquals("q_a0_001_02", quiz.last().id)

        // Authored outcomes do not enter spaced repetition.
        val s = StudySession("les_a0_001", 1, steps, quiz)
        s.startQuiz()
        while (s.phase is StudySession.Phase.Quiz) {
            val q = (s.phase as StudySession.Phase.Quiz).question
            s.answer(q.correctOptionId!!); s.next()
        }
        val r = (s.phase as StudySession.Phase.Done).result
        assertEquals(100, r.scorePercent)
        assertEquals(cards.map { it.id }.toSet(), r.itemOutcomes.keys)
    }

    @Test fun `audio prefers the chosen voice and falls back to the other`() {
        val f = AudioFile(Voice.FEMALE, "pack_core", "audio/01/a_f.opus", "1", 1, 1)
        val m = AudioFile(Voice.MALE, "pack_core", "audio/01/a_m.opus", "2", 1, 1)
        val both = AudioRef("aud_vi_000001_v1", listOf(f, m))
        assertEquals(listOf(m, f), both.inOrder(Voice.MALE))
        assertEquals(listOf(f, m), both.inOrder(Voice.FEMALE))
        assertEquals(listOf(f), AudioRef("aud_vi_000001_v1", listOf(f)).inOrder(Voice.MALE))
        assertEquals(Voice.MALE, Voice.of("male")); assertNull(Voice.of("robot")); assertEquals(Voice.FEMALE, Voice.MALE.other)
    }
}
