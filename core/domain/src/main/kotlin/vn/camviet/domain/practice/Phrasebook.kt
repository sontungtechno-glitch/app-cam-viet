package vn.camviet.domain.practice

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Situational phrasebook ("Câu giao tiếp"), source file content/phrasebook/phrasebook_a0.json.
 * Phrases reuse the clips of the lessons where the same sentence is taught; new phrases have no
 * clip until their Vietnamese text is approved and recorded (tools/audio-factory). Khmer is a draft
 * for the native-speaker review until [Review.km] says otherwise.
 */
@Serializable
data class Phrasebook(
    val version: Int,
    val level: String,
    val review: Review,
    val situations: List<Situation>,
) {
    @Serializable
    data class Review(val vi: String, val km: String)

    @Serializable
    data class Situation(
        val id: String,
        @SerialName("title_vi") val titleVi: String,
        @SerialName("title_km") val titleKm: String,
        /** Key of a practice icon (see PracticeIcons in :feature:practice). */
        val icon: String,
        /** Key of a tile colour: teal, gold, indigo, green, red, plum. */
        val tone: String,
        val phrases: List<Phrase>,
    )

    @Serializable
    data class Phrase(
        val id: String,
        val vi: String,
        val km: String,
        /** Clip id from content/audio_registry.csv, or null when not recorded yet. */
        val audio: String? = null,
        @SerialName("context_track") val contextTrack: String = "all",
        @SerialName("note_vi") val noteVi: String? = null,
        @SerialName("note_km") val noteKm: String? = null,
        /** Lesson that teaches the sentence, or null for a phrase written for the phrasebook. */
        val lesson: String? = null,
    )

    val phrases: List<Phrase> get() = situations.flatMap { it.phrases }

    companion object {
        private val json = Json { ignoreUnknownKeys = true }
        fun parse(text: String): Phrasebook = json.decodeFromString(serializer(), text)
    }
}
