package vn.camviet.contentbuilder

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class LevelsFile(val levels: List<LevelSrc>)

@Serializable
data class LevelSrc(
    val id: String,
    @SerialName("title_km") val titleKm: String,
    @SerialName("title_vi") val titleVi: String,
    val order: Int,
)

@Serializable
data class UnitFile(
    val unit: UnitSrc,
    val lessons: List<LessonSrc> = emptyList(),
    val vocab: List<VocabSrc> = emptyList(),
)

@Serializable
data class UnitSrc(
    val id: String,
    val level: String,
    @SerialName("title_km") val titleKm: String,
    @SerialName("title_vi") val titleVi: String,
    val order: Int,
    val topics: List<String> = emptyList(),
)

@Serializable
data class LessonSrc(
    val id: String,
    val order: Int,
    @SerialName("title_km") val titleKm: String,
    @SerialName("title_vi") val titleVi: String,
    @SerialName("context_track") val contextTrack: String = "all",
    @SerialName("review_status") val reviewStatus: String = "draft",
    @SerialName("safety_checked") val safetyChecked: Boolean = false,
    @SerialName("content_version") val contentVersion: Int = 1,
    val vocab: List<String> = emptyList(),
)

@Serializable
data class VocabSrc(
    val id: String,
    @SerialName("word_vi") val wordVi: String,
    @SerialName("meaning_km") val meaningKm: String,
    val pos: String,
    val note: String? = null,
    val audio: String? = null,
    val image: String? = null,
    @SerialName("context_track") val contextTrack: String = "all",
    @SerialName("review_status") val reviewStatus: String = "draft",
)

@Serializable
data class IdHistoryFile(
    val redirects: List<Redirect> = emptyList(),
    val tombstones: List<Tombstone> = emptyList(),
) {
    @Serializable data class Redirect(val old: String, val new: String)
    @Serializable data class Tombstone(val id: String, @SerialName("removed_in") val removedIn: String)
}

data class AudioRow(
    val audioId: String,
    val textVi: String,
    val sourceRef: String,
    val voiceId: String,
    val version: Int,
    val durationMs: Int,
    val file: String,
    val reviewStatus: String,
)

data class ImageRow(
    val imageId: String,
    val file: String,
    val altKm: String,
    val altVi: String,
    val reviewStatus: String,
)
