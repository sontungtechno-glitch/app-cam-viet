package vn.camviet.domain.practice

import vn.camviet.domain.learning.AudioRef
import vn.camviet.domain.learning.ImageRef
import vn.camviet.domain.learning.Answers
import kotlin.random.Random

/** A recorded word or sentence the learner can practise listening to. */
data class ListenItem(
    val id: String,
    val kind: Kind,
    val vi: String,
    val km: String,
    val audio: AudioRef,
    val image: ImageRef? = null,
    val lessonTitleVi: String = "",
) {
    enum class Kind { WORD, SENTENCE }
}

/** What the learner chose on the "Luyện nghe" page. */
enum class ListenMode { WORDS, SENTENCES, MIXED }

data class ListenOption(val id: String, val text: String, val image: ImageRef? = null)

/**
 * One listening question. The clip plays by itself; the text of [item] stays hidden until answered.
 * Choice questions have [correctId]; ORDER_WORDS has [tokens] and the expected [item].vi.
 */
data class ListenQuestion(
    val item: ListenItem,
    val type: Type,
    val options: List<ListenOption> = emptyList(),
    val correctId: String? = null,
    val tokens: List<String> = emptyList(),
) {
    enum class Type {
        /** Hear a word, pick it among words that sound alike. */
        PICK_WORD,
        /** Hear a word, pick its picture. */
        PICK_PICTURE,
        /** Hear a word or sentence, pick its Khmer meaning. */
        PICK_MEANING,
        /** Hear a sentence, put its words in order. */
        ORDER_WORDS,
    }

    fun isCorrect(response: String): Boolean = when (type) {
        Type.ORDER_WORDS -> sameSentence(response, item.vi)
        else -> response == correctId
    }

    companion object {
        /** Case, spacing and final punctuation do not matter; tone marks do. */
        fun sameSentence(a: String, b: String): Boolean = squash(a) == squash(b)
        private fun squash(s: String) = Answers.normalize(s).replace(Regex("[.!?,…]+"), " ").trim().replace(Regex("\\s+"), " ")
        /** Words of a sentence without the punctuation around them (it would give the order away). */
        fun tokensOf(sentence: String): List<String> =
            sentence.trim().split(Regex("\\s+")).map { it.trim('.', '!', '?', ',', '…', '"') }.filter { it.isNotEmpty() }
    }
}

/**
 * Builds a listening drill from the recorded items of the lessons. Distractors are chosen to
 * sound alike (same letters, other tones first), which is what Khmer speakers find hardest.
 */
class ListeningDrill(private val random: Random = Random.Default) {

    fun build(pool: List<ListenItem>, mode: ListenMode, size: Int = DEFAULT_SIZE): List<ListenQuestion> {
        val words = pool.filter { it.kind == ListenItem.Kind.WORD }.distinctBy { Answers.normalize(it.vi) }
        val sentences = pool.filter { it.kind == ListenItem.Kind.SENTENCE }.distinctBy { Answers.normalize(it.vi) }
        val wantSentences = when (mode) {
            ListenMode.WORDS -> 0
            ListenMode.SENTENCES -> size
            ListenMode.MIXED -> size * 2 / 5
        }
        val pickedSentences = sentences.shuffled(random).take(wantSentences)
        val pickedWords = words.shuffled(random).take(if (mode == ListenMode.SENTENCES) 0 else size - pickedSentences.size)
        val qs = pickedWords.mapNotNull { wordQuestion(it, words) } + pickedSentences.mapNotNull { sentenceQuestion(it, sentences) }
        return qs.shuffled(random)
    }

    private fun wordQuestion(target: ListenItem, words: List<ListenItem>): ListenQuestion? {
        val others = words.filter { it.id != target.id && Answers.normalize(it.vi) != Answers.normalize(target.vi) }
        if (others.size < 2) return null
        val withPictures = others.filter { it.image != null }.distinctBy { it.image!!.path }
        val roll = random.nextInt(10)
        return when {
            target.image != null && withPictures.size >= 3 && roll < 3 -> choice(target, ListenQuestion.Type.PICK_PICTURE,
                pickAlike(target, withPictures), text = { it.vi }, image = { it.image })
            roll < 8 -> choice(target, ListenQuestion.Type.PICK_WORD, pickAlike(target, others), text = { it.vi })
            else -> choice(target, ListenQuestion.Type.PICK_MEANING,
                others.filter { it.km != target.km }.shuffled(random).take(OPTIONS - 1), text = { it.km })
        }
    }

    private fun sentenceQuestion(target: ListenItem, sentences: List<ListenItem>): ListenQuestion? {
        // Capitals at the start of a sentence would give the order away; names keep theirs.
        val raw = target.vi.trim().split(Regex("\\s+"))
        val tokens = ListenQuestion.tokensOf(target.vi).mapIndexed { i, t ->
            val startsSentence = i == 0 || raw.getOrNull(i - 1)?.lastOrNull() in setOf('.', '!', '?')
            if (startsSentence && t.lowercase() !in PROPER_NAMES) t.replaceFirstChar { it.lowercase() } else t
        }
        val orderable = tokens.size in 3..8 && '–' !in target.vi
        if (orderable && (random.nextBoolean() || sentences.size < 3)) {
            var shuffled = tokens.shuffled(random)
            repeat(5) { if (shuffled == tokens) shuffled = tokens.shuffled(random) }
            if (shuffled != tokens) return ListenQuestion(target, ListenQuestion.Type.ORDER_WORDS, tokens = shuffled)
        }
        val others = sentences.filter { it.id != target.id && it.km != target.km }.shuffled(random).take(SENTENCE_OPTIONS - 1)
        if (others.size < 2) return null
        return choice(target, ListenQuestion.Type.PICK_MEANING, others, text = { it.km })
    }

    private fun choice(
        target: ListenItem, type: ListenQuestion.Type, wrong: List<ListenItem>,
        text: (ListenItem) -> String, image: (ListenItem) -> ImageRef? = { null },
    ): ListenQuestion? {
        val distinct = wrong.distinctBy { Answers.normalize(text(it)) }.filter { Answers.normalize(text(it)) != Answers.normalize(text(target)) }
        if (distinct.size < 2) return null
        val options = (distinct + target).shuffled(random).map { ListenOption(it.id, text(it), image(it)) }
        return ListenQuestion(target, type, options, correctId = target.id)
    }

    /** Three words closest to [target] by sound: same base letters first, then fewest letter changes; ties at random. */
    private fun pickAlike(target: ListenItem, others: List<ListenItem>): List<ListenItem> {
        val t = base(target.vi)
        val (sameLetters, rest) = others.shuffled(random).partition { base(it.vi) == t }
        val same = sameLetters.take(OPTIONS - 1)
        val near = rest.sortedBy { distance(t, base(it.vi)) }.take(OPTIONS + 1).shuffled(random)
        return same + near.take(OPTIONS - 1 - same.size)
    }

    companion object {
        const val DEFAULT_SIZE = 10
        const val OPTIONS = 4
        const val SENTENCE_OPTIONS = 3
        private val PROPER_NAMES = setOf("sokha", "dara", "vanna", "lan", "minh", "hoa", "nam", "campuchia", "việt", "hà", "phnôm")

        fun base(s: String): String = Answers.stripMarks(Answers.normalize(s))

        fun distance(a: String, b: String): Int {
            val d = IntArray(b.length + 1) { it }
            for (i in 1..a.length) {
                var prev = d[0]; d[0] = i
                for (j in 1..b.length) {
                    val tmp = d[j]
                    d[j] = minOf(d[j] + 1, d[j - 1] + 1, prev + if (a[i - 1] == b[j - 1]) 0 else 1)
                    prev = tmp
                }
            }
            return d[b.length]
        }
    }
}

/** A finished or running drill. One try per question; the score is the share right on that try. */
class ListeningSession(val questions: List<ListenQuestion>) {
    private val responses = arrayOfNulls<String>(questions.size)
    var index: Int = 0
        private set

    val current: ListenQuestion? get() = questions.getOrNull(index)
    val response: String? get() = responses.getOrNull(index)
    val done: Boolean get() = index >= questions.size
    val correct: Int get() = questions.indices.count { i -> responses[i]?.let(questions[i]::isCorrect) == true }
    val scorePercent: Int get() = if (questions.isEmpty()) 0 else (correct * 100 + questions.size / 2) / questions.size
    val perfect: Boolean get() = questions.isNotEmpty() && correct == questions.size

    /** Returns whether [response] is right; a second answer to the same question is ignored. */
    fun answer(response: String): Boolean? {
        val q = current ?: return null
        if (responses[index] != null) return q.isCorrect(responses[index]!!)
        responses[index] = response
        return q.isCorrect(response)
    }

    fun next() { if (!done && responses[index] != null) index++ }
}
