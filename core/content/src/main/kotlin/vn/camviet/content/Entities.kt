package vn.camviet.content

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

// Must match tools/content-builder ContentSchemaV1 exactly (ContentDatabaseOpenTest).

@Entity(tableName = "meta")
data class MetaEntity(@PrimaryKey val key: String, val value: String)

@Entity(tableName = "level")
data class LevelEntity(
    @PrimaryKey @ColumnInfo(name = "level_id") val levelId: String,
    @ColumnInfo(name = "title_km") val titleKm: String,
    @ColumnInfo(name = "title_vi") val titleVi: String,
    val ord: Int,
)

@Entity(tableName = "unit")
data class UnitEntity(
    @PrimaryKey @ColumnInfo(name = "unit_id") val unitId: String,
    @ColumnInfo(name = "level_id") val levelId: String,
    @ColumnInfo(name = "title_km") val titleKm: String,
    @ColumnInfo(name = "title_vi") val titleVi: String,
    val ord: Int,
    @ColumnInfo(name = "topic_tags") val topicTags: String,
)

@Entity(tableName = "lesson")
data class LessonEntity(
    @PrimaryKey @ColumnInfo(name = "lesson_id") val lessonId: String,
    @ColumnInfo(name = "unit_id") val unitId: String,
    val ord: Int,
    @ColumnInfo(name = "title_km") val titleKm: String,
    @ColumnInfo(name = "title_vi") val titleVi: String,
    @ColumnInfo(name = "context_track") val contextTrack: String,
    @ColumnInfo(name = "content_version") val contentVersion: Int,
)

@Entity(tableName = "lesson_item", primaryKeys = ["lesson_id", "ord"])
data class LessonItemEntity(
    @ColumnInfo(name = "lesson_id") val lessonId: String,
    val ord: Int,
    @ColumnInfo(name = "item_type") val itemType: String,
    @ColumnInfo(name = "item_id") val itemId: String,
)

@Entity(tableName = "vocab")
data class VocabEntity(
    @PrimaryKey @ColumnInfo(name = "vocab_id") val vocabId: String,
    @ColumnInfo(name = "word_vi") val wordVi: String,
    @ColumnInfo(name = "meaning_km") val meaningKm: String,
    val note: String?,
    val pos: String,
    @ColumnInfo(name = "audio_id") val audioId: String?,
    @ColumnInfo(name = "image_id") val imageId: String?,
    @ColumnInfo(name = "context_track") val contextTrack: String,
)

@Entity(tableName = "audio_asset")
data class AudioAssetEntity(
    @PrimaryKey @ColumnInfo(name = "audio_id") val audioId: String,
    @ColumnInfo(name = "text_vi") val textVi: String,
    @ColumnInfo(name = "source_ref") val sourceRef: String,
    @ColumnInfo(name = "voice_id") val voiceId: String,
    val version: Int,
    @ColumnInfo(name = "duration_ms") val durationMs: Int,
    val path: String,
    val sha256: String,
    val pack: String,
)

@Entity(tableName = "image_asset")
data class ImageAssetEntity(
    @PrimaryKey @ColumnInfo(name = "image_id") val imageId: String,
    val path: String,
    val sha256: String,
    @ColumnInfo(name = "alt_km") val altKm: String,
    @ColumnInfo(name = "alt_vi") val altVi: String,
    val pack: String,
)

@Entity(tableName = "asset_file")
data class AssetFileEntity(
    @PrimaryKey val path: String,
    val pack: String,
    val sha256: String,
    val bytes: Long,
)

@Entity(tableName = "id_redirect")
data class IdRedirectEntity(
    @PrimaryKey @ColumnInfo(name = "old_id") val oldId: String,
    @ColumnInfo(name = "new_id") val newId: String,
)

@Entity(tableName = "id_tombstone")
data class IdTombstoneEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "removed_in") val removedIn: String,
)
