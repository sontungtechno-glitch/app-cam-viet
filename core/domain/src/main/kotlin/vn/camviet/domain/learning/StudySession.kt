package vn.camviet.domain.learning

/**
 * One lesson or review session, as a pure state machine (no Android, no I/O):
 * learn cards (lessons only) → quiz → done. A wrongly answered question comes back
 * once at the end of the quiz; the score counts first tries only.
 */
class StudySession(
    val lessonId: String?,
    val contentVersion: Int,
    val cards: List<VocabCard>,
    questions: List<QuizQuestion>,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    sealed interface Phase {
        data class Learn(val index: Int, val card: VocabCard, val total: Int) : Phase
        data class Quiz(
            val question: QuizQuestion,
            /** 1-based position among first-try questions, for the progress bar. */
            val answeredCount: Int,
            val total: Int,
            val isRetry: Boolean,
            val selectedOptionId: String?,
        ) : Phase {
            val answered get() = selectedOptionId != null
            val correct get() = selectedOptionId == question.correctOptionId
        }
        data class Done(val result: SessionResult) : Phase
    }

    private val firstTry = questions.toList()
    private val queue = ArrayDeque(firstTry)
    private val retried = mutableSetOf<String>()
    private val firstOutcome = linkedMapOf<String, Boolean>()

    var phase: Phase = if (lessonId != null && cards.isNotEmpty()) Phase.Learn(0, cards[0], cards.size) else nextQuestionOrDone()
        private set

    fun nextCard() {
        val p = phase as? Phase.Learn ?: return
        phase = if (p.index + 1 < cards.size) Phase.Learn(p.index + 1, cards[p.index + 1], cards.size) else nextQuestionOrDone()
    }

    fun previousCard() {
        val p = phase as? Phase.Learn ?: return
        if (p.index > 0) phase = Phase.Learn(p.index - 1, cards[p.index - 1], cards.size)
    }

    /** Skip the remaining cards and go to the quiz. */
    fun startQuiz() {
        if (phase is Phase.Learn) phase = nextQuestionOrDone()
    }

    /** Selecting is final for this question; the UI then shows feedback and calls [next]. */
    fun select(optionId: String) {
        val p = phase as? Phase.Quiz ?: return
        if (p.answered || p.question.options.none { it.id == optionId }) return
        val q = p.question
        val ok = optionId == q.correctOptionId
        if (!p.isRetry) firstOutcome[q.id] = ok
        if (!ok && q.id !in retried) { retried += q.id; queue.addLast(q) }
        phase = p.copy(selectedOptionId = optionId)
    }

    fun next() {
        val p = phase as? Phase.Quiz ?: return
        if (p.answered) phase = nextQuestionOrDone()
    }

    private fun nextQuestionOrDone(): Phase {
        val q = queue.removeFirstOrNull()
        return if (q == null) Phase.Done(result()) else Phase.Quiz(
            question = q,
            answeredCount = firstOutcome.size,
            total = firstTry.size,
            isRetry = q.id in firstOutcome,
            selectedOptionId = null,
        )
    }

    private fun result(): SessionResult {
        val byItem = firstTry.groupBy { it.itemId }.mapValues { (_, qs) -> qs.all { firstOutcome[it.id] == true } }
        // Cards studied in a lesson without any question still count as seen (outcome true).
        val seen = if (lessonId != null) cards.associate { it.id to true } else emptyMap()
        val outcomes = seen + byItem
        return SessionResult(
            lessonId = lessonId,
            contentVersion = contentVersion,
            totalQuestions = firstTry.size,
            correctFirstTry = firstOutcome.values.count { it },
            itemOutcomes = outcomes,
            finishedAt = clock(),
        )
    }
}
