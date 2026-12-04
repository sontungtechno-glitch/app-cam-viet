package vn.camviet.domain.learning

import kotlin.random.Random

enum class QuestionKind {
    /** Vietnamese word shown, choose the Khmer meaning. */
    MEANING_OF_WORD,
    /** Khmer meaning shown, choose the Vietnamese word. */
    WORD_FOR_MEANING,
    /** Audio played, choose the Vietnamese word heard. */
    LISTEN_PICK_WORD,
}

data class QuizOption(val id: String, val text: String, val isKhmer: Boolean)

data class QuizQuestion(
    val id: String,
    val kind: QuestionKind,
    val itemId: String,
    /** Text prompt (Vietnamese or Khmer depending on [kind]); for listening, shown only after answering. */
    val promptText: String,
    val promptIsKhmer: Boolean,
    val audio: AudioRef?,
    val options: List<QuizOption>,
    val correctOptionId: String,
)

/**
 * Builds multiple-choice questions from vocabulary cards, entirely offline.
 * Wrong options come from the same lesson first, then the [pool] (same level).
 */
class QuizGenerator(private val random: Random = Random.Default, private val optionsPerQuestion: Int = 4) {

    /** Lesson quiz: one recognition and one recall question per card, in mixed order. */
    fun forLesson(cards: List<VocabCard>, pool: List<VocabCard>): List<QuizQuestion> {
        val questions = cards.flatMapIndexed { i, card ->
            // Alternate reading and listening for recognition when the clip exists.
            val recognition = if (card.audio != null && i % 2 == 1) QuestionKind.LISTEN_PICK_WORD else QuestionKind.MEANING_OF_WORD
            listOfNotNull(question(card, recognition, cards, pool), question(card, QuestionKind.WORD_FOR_MEANING, cards, pool))
        }
        return spreadOut(questions.shuffled(random))
    }

    /** Review quiz: one question per due card. */
    fun forReview(cards: List<VocabCard>, pool: List<VocabCard>): List<QuizQuestion> = cards.mapIndexedNotNull { i, card ->
        val kind = when {
            card.audio != null && i % 3 == 0 -> QuestionKind.LISTEN_PICK_WORD
            i % 2 == 0 -> QuestionKind.WORD_FOR_MEANING
            else -> QuestionKind.MEANING_OF_WORD
        }
        question(card, kind, cards, pool)
    }.shuffled(random)

    fun question(card: VocabCard, kind: QuestionKind, siblings: List<VocabCard>, pool: List<VocabCard>): QuizQuestion? {
        val answerIsKhmer = kind == QuestionKind.MEANING_OF_WORD
        fun text(c: VocabCard) = if (answerIsKhmer) c.meaningKm else c.wordVi
        val correct = text(card)
        val distractors = (siblings.shuffled(random) + pool.shuffled(random))
            .asSequence()
            .filter { it.id != card.id }
            .map(::text)
            .filter { it.isNotBlank() && !it.equals(correct, ignoreCase = true) }
            .distinct()
            .take(optionsPerQuestion - 1)
            .toList()
        if (distractors.isEmpty()) return null
        if (kind == QuestionKind.LISTEN_PICK_WORD && card.audio == null) return null
        val qid = "${card.id}:${kind.name.lowercase()}"
        val options = (distractors + correct).shuffled(random).mapIndexed { i, t -> QuizOption("$qid:$i", t, answerIsKhmer) }
        return QuizQuestion(
            id = qid,
            kind = kind,
            itemId = card.id,
            promptText = if (kind == QuestionKind.WORD_FOR_MEANING) card.meaningKm else card.wordVi,
            promptIsKhmer = kind == QuestionKind.WORD_FOR_MEANING,
            audio = card.audio,
            options = options,
            correctOptionId = options.first { it.text == correct }.id,
        )
    }

    /** Avoid two questions about the same item back to back when possible. */
    private fun spreadOut(qs: List<QuizQuestion>): List<QuizQuestion> {
        val left = qs.toMutableList()
        val out = mutableListOf<QuizQuestion>()
        while (left.isNotEmpty()) {
            val idx = left.indexOfFirst { it.itemId != out.lastOrNull()?.itemId }.takeIf { it >= 0 } ?: 0
            out += left.removeAt(idx)
        }
        return out
    }
}
