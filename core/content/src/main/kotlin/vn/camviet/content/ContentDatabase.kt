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

const val CONTENT_SCHEMA_VERSION = 1
