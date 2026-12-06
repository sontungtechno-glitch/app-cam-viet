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
    /** female | male (two Vbee voices). */
    val voice: String = "female",
)

/** A recording copied into an asset pack. */
data class PackedAudio(val row: AudioRow, val pack: String, val file: vn.camviet.domain.manifest.ManifestFile)

val VOICES = setOf("female", "male")
/** Short code in pack file names: aud_vi_000123_v1_f.opus. */
val VOICE_CODES = mapOf("female" to "f", "male" to "m")

data class ImageRow(
    val imageId: String,
    val file: String,
    val altKm: String,
    val altVi: String,
    val reviewStatus: String,
)

// ---- units/extended/*.yaml (CONTENT_SCHEMA §8, Content DB schema_version 2) ----

@Serializable
data class ExtendedUnitFile(
    val unit: String,
    val review: ExtReview = ExtReview(),
    val lessons: List<ExtLessonSrc> = emptyList(),
)

@Serializable
data class ExtReview(
    val vi: String = "draft",
    val km: String = "draft",
    @SerialName("safety_checked") val safetyChecked: Boolean = false,
) {
    val approved get() = vi == "approved" && km == "approved" && safetyChecked
}

@Serializable
data class ExtLessonSrc(
    val lesson: String,
    @SerialName("objectives_vi") val objectivesVi: List<String> = emptyList(),
    @SerialName("objectives_km") val objectivesKm: List<String> = emptyList(),
    @SerialName("knowledge_points") val knowledgePoints: List<KnowledgePointSrc> = emptyList(),
    val dialogues: List<DialogueSrc> = emptyList(),
    val questions: List<QuestionSrc> = emptyList(),
)

@Serializable
data class KnowledgePointSrc(
    val id: String,
    val type: String,
    @SerialName("explanation_vi") val explanationVi: String,
    @SerialName("explanation_km") val explanationKm: String,
    val variants: List<KpVariantSrc> = emptyList(),
)

@Serializable
data class KpVariantSrc(
    @SerialName("context_track") val contextTrack: String = "all",
    @SerialName("example_vi") val exampleVi: String,
    @SerialName("example_km") val exampleKm: String,
    val audio: String? = null,
    val image: String? = null,
)

@Serializable
data class DialogueSrc(
    val id: String,
    val scenario: String,
    @SerialName("context_track") val contextTrack: String = "all",
    /** Scene illustration shown above the dialogue (image_registry.csv), optional. */
    val image: String? = null,
    val lines: List<DialogueLineSrc> = emptyList(),
)

@Serializable
data class DialogueLineSrc(
    val speaker: String,
    @SerialName("text_vi") val textVi: String,
    @SerialName("text_km") val textKm: String,
    val audio: String? = null,
)

@Serializable
data class QuestionSrc(
    val id: String,
    val type: String,
    @SerialName("prompt_km") val promptKm: String? = null,
    @SerialName("prompt_vi") val promptVi: String? = null,
    val audio: String? = null,
    val image: String? = null,
    val options: List<OptionSrc> = emptyList(),
    /** mcq/listen_choose: list of option ids; order_words/fill_blank: the answer string. */
    val answer: com.charleskorn.kaml.YamlNode? = null,
    val pairs: List<PairSrc> = emptyList(),
    val tokens: List<String> = emptyList(),
    @SerialName("explanation_km") val explanationKm: String? = null,
    @SerialName("explanation_vi") val explanationVi: String? = null,
    @SerialName("context_track") val contextTrack: String = "all",
    val difficulty: Int = 1,
)

@Serializable
data class OptionSrc(val id: String, val text: String, val image: String? = null)

@Serializable
data class PairSrc(val left: String, val right: String)
