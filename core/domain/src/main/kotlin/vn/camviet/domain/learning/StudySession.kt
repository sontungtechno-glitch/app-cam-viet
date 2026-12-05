package vn.camviet.domain.learning

/** What a lesson shows before its quiz. */
sealed interface LearnStep {
    data class Intro(val titleKm: String, val titleVi: String, val objectives: List<Objective>) : LearnStep
    data class Card(val card: VocabCard) : LearnStep
    data class Knowledge(val point: KnowledgePoint) : LearnStep
    data class Conversation(val dialogue: Dialogue) : LearnStep

    companion object {
        /** Intro (if objectives) → words → knowledge points → dialogues. */
        fun of(content: LessonContent): List<LearnStep> = buildList {
            if (content.objectives.isNotEmpty()) add(Intro(content.titleKm, content.titleVi, content.objectives))
            content.cards.forEach { add(Card(it)) }
            content.knowledgePoints.forEach { add(Knowledge(it)) }
            content.dialogues.forEach { add(Conversation(it)) }
        }
    }
}

/**
 * One lesson or review session, as a pure state machine (no Android, no I/O):
 * learn steps (lessons only) → quiz → done. A wrongly answered question comes back
 * once at the end of the quiz; the score counts first tries only.
 */
class StudySession(
    val lessonId: String?,
    val contentVersion: Int,
    val steps: List<LearnStep>,
    questions: List<QuizQuestion>,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    sealed interface Phase {
        data class Learn(val index: Int, val step: LearnStep, val total: Int) : Phase
        data class Quiz(
            val question: QuizQuestion,
            /** First-try questions already answered, for the progress bar. */
            val answeredCount: Int,
            val total: Int,
            val isRetry: Boolean,
            /** Null until answered; see [QuizQuestion.isCorrect] for the format. */
            val response: String?,
            val correct: Boolean?,
        ) : Phase {
            val answered get() = response != null
        }
        data class Done(val result: SessionResult) : Phase
    }

    private val firstTry = questions.toList()
    private val queue = ArrayDeque(firstTry)
    private val retried = mutableSetOf<String>()
    private val firstOutcome = linkedMapOf<String, Boolean>()

    var phase: Phase = if (lessonId != null && steps.isNotEmpty()) Phase.Learn(0, steps[0], steps.size) else nextQuestionOrDone()
        private set

    fun nextStep() {
        val p = phase as? Phase.Learn ?: return
        phase = if (p.index + 1 < steps.size) Phase.Learn(p.index + 1, steps[p.index + 1], steps.size) else nextQuestionOrDone()
    }

    fun previousStep() {
        val p = phase as? Phase.Learn ?: return
        if (p.index > 0) phase = Phase.Learn(p.index - 1, steps[p.index - 1], steps.size)
    }

    /** Skip the remaining steps and go to the quiz. */
    fun startQuiz() {
        if (phase is Phase.Learn) phase = nextQuestionOrDone()
    }

    /** Answering is final for this question; the UI then shows feedback and calls [next]. */
    fun answer(response: String) {
        val p = phase as? Phase.Quiz ?: return
        if (p.answered) return
        val q = p.question
        if (q.kind.isChoice && q.options.none { it.id == response }) return
        val ok = q.isCorrect(response)
        if (!p.isRetry) firstOutcome[q.id] = ok
        if (!ok && q.id !in retried) { retried += q.id; queue.addLast(q) }
        phase = p.copy(response = response, correct = ok)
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
            response = null,
            correct = null,
        )
    }

    private fun result(): SessionResult {
        val bySrsItem = firstTry.filter { it.srsItem }.groupBy { it.itemId }
            .mapValues { (_, qs) -> qs.all { firstOutcome[it.id] == true } }
        // Words studied in a lesson without any question still count as seen (outcome true).
        val seen = if (lessonId != null) steps.filterIsInstance<LearnStep.Card>().associate { it.card.id to true } else emptyMap()
        return SessionResult(
            lessonId = lessonId,
            contentVersion = contentVersion,
            totalQuestions = firstTry.size,
            correctFirstTry = firstOutcome.values.count { it },
            itemOutcomes = seen + bySrsItem,
            finishedAt = clock(),
        )
    }
}
