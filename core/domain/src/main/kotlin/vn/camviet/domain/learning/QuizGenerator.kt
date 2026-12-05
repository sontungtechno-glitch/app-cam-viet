package vn.camviet.domain.learning

import vn.camviet.domain.content.QuestionTypes
import java.text.Normalizer
import kotlin.random.Random

enum class QuestionKind {
    /** Generated: Vietnamese word shown, choose the Khmer meaning. */
    MEANING_OF_WORD,
    /** Generated: Khmer meaning shown, choose the Vietnamese word. */
    WORD_FOR_MEANING,
    /** Generated: audio played, choose the Vietnamese word heard. */
    LISTEN_PICK_WORD,
    /** Authored mcq. */
    CHOICE,
    /** Authored listen_choose. */
    LISTEN_CHOICE,
    /** Authored match: pair Vietnamese (left) with Khmer (right). */
    MATCH,
    /** Authored order_words: tap tokens in the right order. */
    ORDER_WORDS,
    /** Authored fill_blank: type the missing word. */
    FILL_BLANK;

    val isChoice get() = this in setOf(MEANING_OF_WORD, WORD_FOR_MEANING, LISTEN_PICK_WORD, CHOICE, LISTEN_CHOICE)
    val isListening get() = this == LISTEN_PICK_WORD || this == LISTEN_CHOICE
}

data class QuizOption(val id: String, val text: String, val isKhmer: Boolean)

data class QuizQuestion(
    val id: String,
    val kind: QuestionKind,
    /** Vocab id for generated questions (spaced repetition), question id for authored ones. */
    val itemId: String,
    /** Main prompt; for generated listening questions, shown only after answering. */
    val promptText: String,
    val promptIsKhmer: Boolean,
    val audio: AudioRef?,
    val options: List<QuizOption> = emptyList(),
    /** Choice kinds only. */
    val correctOptionId: String? = null,
    /** MATCH: Vietnamese → Khmer. */
    val pairs: List<Pair<String, String>> = emptyList(),
    /** ORDER_WORDS: tokens in display (shuffled) order. */
    val tokens: List<String> = emptyList(),
    /** ORDER_WORDS / FILL_BLANK: the expected text. */
    val answerText: String? = null,
    val hintKm: String? = null,
    val explanationKm: String? = null,
    val explanationVi: String? = null,
    /** True when the outcome feeds spaced repetition (generated vocabulary questions). */
    val srsItem: Boolean = false,
    /** Picture shown with the prompt (word-for-meaning questions on illustrated words). */
    val image: ImageRef? = null,
) {
    /** The answer to show after a miss. */
    val correctAnswerText: String
        get() = when {
            correctOptionId != null -> options.first { it.id == correctOptionId }.text
            kind == QuestionKind.MATCH -> pairs.joinToString(" · ") { "${it.first} = ${it.second}" }
            else -> answerText.orEmpty()
        }

    /**
     * [response]: option id (choice kinds), [Answers.encodeMatch] (MATCH),
     * tokens joined by spaces (ORDER_WORDS) or the typed text (FILL_BLANK).
     */
    fun isCorrect(response: String): Boolean = when {
        kind.isChoice -> response == correctOptionId
        kind == QuestionKind.MATCH -> Answers.decodeMatch(response) == pairs.toMap()
        kind == QuestionKind.ORDER_WORDS -> Answers.normalize(response) == Answers.normalize(answerText.orEmpty())
        else -> Answers.looseEquals(response, answerText.orEmpty())
    }
}

object Answers {
    private const val PAIR_SEP = '\u001E'
    private const val SIDE_SEP = '\u001F'

    fun encodeMatch(pairs: Map<String, String>): String = pairs.entries.joinToString(PAIR_SEP.toString()) { "${it.key}$SIDE_SEP${it.value}" }
    fun decodeMatch(s: String): Map<String, String> =
        s.split(PAIR_SEP).filter { SIDE_SEP in it }.associate { it.substringBefore(SIDE_SEP) to it.substringAfter(SIDE_SEP) }

    /** NFC, lower case, single spaces, no final punctuation. */
    fun normalize(s: String): String = Normalizer.normalize(s, Normalizer.Form.NFC).lowercase()
        .replace(Regex("\\s+"), " ").trim().trimEnd('.', '!', '?', '។', ',')

    /**
     * Typed answers: exact (after [normalize]) or the same letters without Vietnamese
     * tone marks, since many learners type on a Khmer keyboard. The screen always shows the exact spelling.
     */
    fun looseEquals(typed: String, expected: String): Boolean =
        normalize(typed) == normalize(expected) || stripMarks(normalize(typed)) == stripMarks(normalize(expected))

    fun stripMarks(s: String): String = Normalizer.normalize(s.replace('đ', 'd').replace('Đ', 'D'), Normalizer.Form.NFD)
        .filter { Character.getType(it) != Character.NON_SPACING_MARK.toInt() }
}

/** Khmer block U+1780–U+17FF (and Khmer symbols U+19E0–U+19FF). */
fun String.isKhmer(): Boolean = any { it in 'ក'..'៿' || it in '᧠'..'᧿' }

/**
 * Builds quiz questions entirely offline: multiple choice generated from vocabulary
 * (wrong options from the same lesson first, then the [pool] of the level) plus the
 * authored questions of the lesson.
 */
class QuizGenerator(private val random: Random = Random.Default, private val optionsPerQuestion: Int = 4) {

    /**
     * Lesson quiz. Without authored questions: recognition + recall per word. With authored
     * questions: one generated question per word, then the authored ones (they are harder).
     */
    fun forLesson(content: LessonContent, pool: List<VocabCard>): List<QuizQuestion> {
        val authored = content.questions.mapNotNull(::fromAuthored)
        val generated = if (authored.isEmpty()) forCards(content.cards, pool) else forReview(content.cards, pool)
        return generated + authored
    }

    fun forLesson(cards: List<VocabCard>, pool: List<VocabCard>): List<QuizQuestion> = forCards(cards, pool)

    private fun forCards(cards: List<VocabCard>, pool: List<VocabCard>): List<QuizQuestion> {
        val questions = cards.flatMapIndexed { i, card ->
            // Alternate reading and listening for recognition when the clip exists.
            val recognition = if (card.audio != null && i % 2 == 1) QuestionKind.LISTEN_PICK_WORD else QuestionKind.MEANING_OF_WORD
            listOfNotNull(question(card, recognition, cards, pool), question(card, QuestionKind.WORD_FOR_MEANING, cards, pool))
        }
        return spreadOut(questions.shuffled(random))
    }

    /** One question per card (review sessions, and lessons that also have authored questions). */
    fun forReview(cards: List<VocabCard>, pool: List<VocabCard>): List<QuizQuestion> = cards.mapIndexedNotNull { i, card ->
        val kind = when {
            card.audio != null && i % 3 == 0 -> QuestionKind.LISTEN_PICK_WORD
            i % 2 == 0 -> QuestionKind.WORD_FOR_MEANING
            else -> QuestionKind.MEANING_OF_WORD
        }
        question(card, kind, cards, pool) ?: question(card, QuestionKind.WORD_FOR_MEANING, cards, pool)
    }.shuffled(random)

    fun question(card: VocabCard, kind: QuestionKind, siblings: List<VocabCard>, pool: List<VocabCard>): QuizQuestion? {
        require(kind in setOf(QuestionKind.MEANING_OF_WORD, QuestionKind.WORD_FOR_MEANING, QuestionKind.LISTEN_PICK_WORD))
        if (kind == QuestionKind.LISTEN_PICK_WORD && card.audio == null) return null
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
            srsItem = true,
            // The picture shows the meaning, so it only helps where the meaning is the prompt.
            image = if (kind == QuestionKind.WORD_FOR_MEANING) card.image else null,
        )
    }

    /** Null when the question cannot be asked offline right now (e.g. its clip is not produced yet). */
    fun fromAuthored(q: AuthoredQuestion): QuizQuestion? {
        val p = q.payload
        val prompt = q.promptKm ?: q.promptVi ?: return null
        val base = QuizQuestion(
            id = q.id, kind = QuestionKind.CHOICE, itemId = q.id, promptText = prompt, promptIsKhmer = prompt.isKhmer(),
            audio = q.audio, explanationKm = q.explanationKm, explanationVi = q.explanationVi,
        )
        return when (q.type) {
            QuestionTypes.MCQ, QuestionTypes.LISTEN_CHOOSE -> {
                if (q.type == QuestionTypes.LISTEN_CHOOSE && q.audio == null) return null
                val answer = p.answerIds.firstOrNull() ?: return null
                if (p.options.size < 2 || p.options.none { it.id == answer }) return null
                val options = p.options.shuffled(random).map { QuizOption("${q.id}:${it.id}", it.text, it.text.isKhmer()) }
                base.copy(
                    kind = if (q.type == QuestionTypes.LISTEN_CHOOSE) QuestionKind.LISTEN_CHOICE else QuestionKind.CHOICE,
                    options = options, correctOptionId = "${q.id}:$answer",
                )
            }
            QuestionTypes.MATCH -> if (p.pairs.size < 2) null else base.copy(kind = QuestionKind.MATCH, pairs = p.pairs.map { it.left to it.right })
            QuestionTypes.ORDER_WORDS -> {
                val answer = p.answerText ?: return null
                if (p.tokens.size < 2) return null
                var shuffled = p.tokens.shuffled(random)
                repeat(5) { if (shuffled.joinToString(" ") == answer) shuffled = p.tokens.shuffled(random) }
                base.copy(kind = QuestionKind.ORDER_WORDS, tokens = shuffled, answerText = answer)
            }
            QuestionTypes.FILL_BLANK -> {
                val answer = p.answerText ?: return null
                val vi = q.promptVi ?: return null
                base.copy(kind = QuestionKind.FILL_BLANK, promptText = vi, promptIsKhmer = false, answerText = answer,
                    hintKm = q.promptKm)
            }
            else -> null // unknown type from a newer content pack: skip, never crash
        }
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
