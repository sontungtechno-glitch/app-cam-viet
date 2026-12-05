package vn.camviet.domain.content

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Authored question types (CONTENT_SCHEMA §8). */
object QuestionTypes {
    const val MCQ = "mcq"
    const val LISTEN_CHOOSE = "listen_choose"
    const val MATCH = "match"
    const val ORDER_WORDS = "order_words"
    const val FILL_BLANK = "fill_blank"
    val ALL = setOf(MCQ, LISTEN_CHOOSE, MATCH, ORDER_WORDS, FILL_BLANK)
}

/**
 * Type-specific part of an authored question, stored as JSON in content.db `question.payload`.
 * Written by tools/content-builder and read by the app: one definition for both.
 */
@Serializable
data class QuestionPayload(
    val options: List<Option> = emptyList(),
    @SerialName("answer_ids") val answerIds: List<String> = emptyList(),
    @SerialName("answer_text") val answerText: String? = null,
    val pairs: List<MatchPair> = emptyList(),
    val tokens: List<String> = emptyList(),
) {
    @Serializable data class Option(val id: String, val text: String, val image: String? = null)
    @Serializable data class MatchPair(val left: String, val right: String)

    fun encode(): String = json.encodeToString(serializer(), this)

    companion object {
        private val json = Json { ignoreUnknownKeys = true; encodeDefaults = false }
        fun parse(text: String): QuestionPayload = json.decodeFromString(serializer(), text)
    }
}
