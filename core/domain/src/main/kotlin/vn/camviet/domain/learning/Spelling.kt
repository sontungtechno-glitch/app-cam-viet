package vn.camviet.domain.learning

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Đánh vần (spelling-out) of the vocabulary, the way Vietnamese first grade teaches it:
 * "anh trai" → "a - nhờ - anh", "trờ - ai - trai", "anh trai". Source file content/spelling/spelling.json,
 * made by tools/audio-factory (`python -m audio_factory.spelling`), bundled as an app asset.
 * Every step is one pre-generated clip; nothing plays until the learner presses Play.
 */
@Serializable
data class SpellingBook(
    val version: Int,
    val review: Review,
    val labels: Labels,
    val words: List<Word>,
) {
    @Serializable
    data class Review(val vi: String, val km: String, val audio: String = "")

    @Serializable
    data class Labels(
        @SerialName("button_km") val buttonKm: String,
        @SerialName("button_vi") val buttonVi: String,
        @SerialName("tip_km") val tipKm: String,
        @SerialName("tip_vi") val tipVi: String,
    )

    @Serializable
    data class Word(
        val vocab: String,
        @SerialName("word_vi") val wordVi: String,
        val syllables: List<Syllable>,
        /** Whole word after its syllables; null for a one-syllable word (its last step is the word). */
        val whole: Step? = null,
    )

    @Serializable
    data class Syllable(val text: String, val steps: List<Step>)

    /** [show] is the text on screen (a letter group, the tone name or the syllable), [say] what the voice reads. */
    @Serializable
    data class Step(val show: String, val say: String, val audio: String)

    val byVocab: Map<String, Word> by lazy { words.associateBy { it.vocab } }

    /** Every clip id used by the book. */
    val audioIds: Set<String> get() = words.flatMap { w -> w.syllables.flatMap { s -> s.steps.map { it.audio } } + listOfNotNull(w.whole?.audio) }.toSet()

    companion object {
        private val json = Json { ignoreUnknownKeys = true }
        fun parse(text: String): SpellingBook = json.decodeFromString(serializer(), text)
    }
}

/** A word's spelling with clips resolved for playback. A step whose clip is missing has [audio] null (shown, not played). */
data class SpelledWord(val vocabId: String, val syllables: List<List<SpelledStep>>, val whole: SpelledStep?) {
    /** Steps in playing order: each syllable's steps, then the whole word. */
    val sequence: List<SpelledStep> get() = syllables.flatten() + listOfNotNull(whole)
    val playable: Boolean get() = sequence.any { it.audio != null }
}

data class SpelledStep(val show: String, val say: String, val audio: AudioRef?)

/** Spelling of the given words, for the vocabulary cards; words without spelling are left out. */
fun interface SpellingSource {
    suspend fun forVocab(ids: Set<String>): Map<String, SpelledWord>
}

/** Resolves a [SpellingBook] with [audio] (clip id → recording). */
fun SpellingBook.resolve(ids: Set<String>, audio: Map<String, AudioRef>): Map<String, SpelledWord> =
    ids.mapNotNull { byVocab[it] }.associate { w ->
        fun step(s: SpellingBook.Step) = SpelledStep(s.show, s.say, audio[s.audio])
        w.vocab to SpelledWord(w.vocab, w.syllables.map { syl -> syl.steps.map(::step) }, w.whole?.let(::step))
    }
