package vn.camviet.domain.practice

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * "Góc văn hóa": one scene per unit, from the JSON files in content/culture (one per level).
 * [Note.imageKey] names the illustration cv_culture_<key>; a scene without a drawn picture yet
 * is shown with a plain cover. Khmer is a draft for the native-speaker review.
 */
@Serializable
data class CultureCorner(
    val version: Int,
    val level: String,
    val review: Phrasebook.Review,
    val notes: List<Note>,
) {
    @Serializable
    data class Note(
        val unit: String,
        @SerialName("image_key") val imageKey: String,
        @SerialName("title_vi") val titleVi: String,
        @SerialName("title_km") val titleKm: String = "",
        @SerialName("text_vi") val textVi: String,
        @SerialName("text_km") val textKm: String = "",
    )

    companion object {
        private val json = Json { ignoreUnknownKeys = true }
        fun parse(text: String): CultureCorner = json.decodeFromString(serializer(), text)
    }
}
