package vn.camviet.content

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import java.io.File

@Dao
interface ContentDao {
    @Query("SELECT value FROM meta WHERE `key` = :key")
    suspend fun meta(key: String): String?

    @Query("SELECT * FROM level ORDER BY ord")
    suspend fun levels(): List<LevelEntity>

    @Query("SELECT * FROM unit WHERE level_id = :levelId ORDER BY ord")
    suspend fun units(levelId: String): List<UnitEntity>

    @Query("SELECT * FROM lesson WHERE unit_id = :unitId ORDER BY ord")
    suspend fun lessons(unitId: String): List<LessonEntity>

    @Query("SELECT * FROM lesson ORDER BY unit_id, ord")
    suspend fun allLessons(): List<LessonEntity>

    @Query(
        "SELECT v.* FROM lesson_item i JOIN vocab v ON v.vocab_id = i.item_id " +
            "WHERE i.lesson_id = :lessonId AND i.item_type = 'vocab' ORDER BY i.ord",
    )
    suspend fun lessonVocab(lessonId: String): List<VocabEntity>

    @Query("SELECT * FROM lesson WHERE lesson_id = :lessonId")
    suspend fun lesson(lessonId: String): LessonEntity?

    @Query("SELECT * FROM unit ORDER BY ord")
    suspend fun allUnits(): List<UnitEntity>

    @Query("SELECT lesson_id AS lessonId, COUNT(*) AS items FROM lesson_item GROUP BY lesson_id")
    suspend fun lessonItemCounts(): List<LessonItemCount>

    @Query("SELECT * FROM vocab WHERE vocab_id IN (:ids)")
    suspend fun vocabByIds(ids: List<String>): List<VocabEntity>

    @Query(
        "SELECT DISTINCT v.* FROM vocab v JOIN lesson_item i ON i.item_id = v.vocab_id AND i.item_type = 'vocab' " +
            "JOIN lesson l ON l.lesson_id = i.lesson_id JOIN unit u ON u.unit_id = l.unit_id WHERE u.level_id = :levelId",
    )
    suspend fun vocabInLevel(levelId: String): List<VocabEntity>

    /** Audio clips with their pack file entry (size needed for the integrity check). */
    @Query(
        "SELECT a.audio_id AS audioId, a.pack AS pack, a.path AS path, a.sha256 AS sha256, f.bytes AS bytes, " +
            "a.duration_ms AS durationMs FROM audio_asset a JOIN asset_file f ON f.path = a.path WHERE a.audio_id IN (:ids)",
    )
    suspend fun audioFiles(ids: List<String>): List<AudioFileRow>

    @Query("SELECT * FROM lesson_objective WHERE lesson_id = :lessonId ORDER BY ord")
    suspend fun objectives(lessonId: String): List<LessonObjectiveEntity>

    @Query("SELECT * FROM knowledge_point WHERE lesson_id = :lessonId ORDER BY ord")
    suspend fun knowledgePoints(lessonId: String): List<KnowledgePointEntity>

    @Query("SELECT e.* FROM kp_example e JOIN knowledge_point k ON k.kp_id = e.kp_id WHERE k.lesson_id = :lessonId ORDER BY e.kp_id, e.ord")
    suspend fun kpExamples(lessonId: String): List<KpExampleEntity>

    @Query("SELECT * FROM dialogue WHERE lesson_id = :lessonId ORDER BY ord")
    suspend fun dialogues(lessonId: String): List<DialogueEntity>

    @Query("SELECT l.* FROM dialogue_line l JOIN dialogue d ON d.dialogue_id = l.dialogue_id WHERE d.lesson_id = :lessonId ORDER BY l.dialogue_id, l.ord")
    suspend fun dialogueLines(lessonId: String): List<DialogueLineEntity>

    @Query("SELECT * FROM question WHERE lesson_id = :lessonId ORDER BY ord")
    suspend fun questions(lessonId: String): List<QuestionEntity>

    @Query("SELECT * FROM audio_asset WHERE audio_id = :audioId")
    suspend fun audio(audioId: String): AudioAssetEntity?

    @Query("SELECT * FROM asset_file WHERE pack = :pack")
    suspend fun assetFiles(pack: String): List<AssetFileEntity>

    @Query("SELECT * FROM id_redirect")
    suspend fun redirects(): List<IdRedirectEntity>

    @Query("SELECT * FROM id_tombstone")
    suspend fun tombstones(): List<IdTombstoneEntity>
}

/** Read-only content DB (TECH_DESIGN_PHASE1 §4.2). Replaced as a whole on update, never migrated. */
@Database(
    version = CONTENT_SCHEMA_VERSION,
    exportSchema = false,
    entities = [
        MetaEntity::class, LevelEntity::class, UnitEntity::class, LessonEntity::class, LessonItemEntity::class,
        VocabEntity::class, AudioAssetEntity::class, ImageAssetEntity::class, AssetFileEntity::class,
        IdRedirectEntity::class, IdTombstoneEntity::class,
        // v2
        LessonObjectiveEntity::class, KnowledgePointEntity::class, KpExampleEntity::class,
        DialogueEntity::class, DialogueLineEntity::class, QuestionEntity::class,
    ],
)
abstract class ContentDatabase : RoomDatabase() {
    abstract fun dao(): ContentDao

    companion object {
        /** Opens an installed content.db (path from ContentInstaller). */
        fun open(context: Context, dbFile: File): ContentDatabase =
            Room.databaseBuilder(context, ContentDatabase::class.java, dbFile.absolutePath).build()
    }
}

/** Must equal tools/content-builder ContentSchema.VERSION. */
const val CONTENT_SCHEMA_VERSION = 2
