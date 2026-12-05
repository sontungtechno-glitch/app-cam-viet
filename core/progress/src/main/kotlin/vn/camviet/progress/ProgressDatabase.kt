package vn.camviet.progress

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Upsert
import androidx.room.migration.Migration

// Progress DB schema v1 (TECH_DESIGN_PHASE1 §6.1). No user-identifying columns.

@Entity(tableName = "progress_lesson")
data class ProgressLesson(
    @PrimaryKey @ColumnInfo(name = "lesson_id") val lessonId: String,
    val status: String, // not_started | in_progress | completed
    @ColumnInfo(name = "best_score") val bestScore: Int,
    val attempts: Int,
    @ColumnInfo(name = "last_studied_at") val lastStudiedAt: Long,
    @ColumnInfo(name = "content_version_seen") val contentVersionSeen: Int,
    /** Set when the lesson was removed from content (id_tombstone): hidden, never deleted. */
    val hidden: Boolean = false,
)

@Entity(tableName = "item_memory")
data class ItemMemory(
    @PrimaryKey @ColumnInfo(name = "item_id") val itemId: String,
    val ease: Double,
    @ColumnInfo(name = "interval_days") val intervalDays: Int,
    @ColumnInfo(name = "due_at") val dueAt: Long,
    val reps: Int,
    val lapses: Int,
    val hidden: Boolean = false,
)

@Entity(tableName = "study_event")
data class StudyEvent(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ts: Long,
    @ColumnInfo(name = "lesson_id") val lessonId: String,
    val kind: String,
    val score: Int?,
)

@Dao
interface ProgressDao {
    @Query("SELECT * FROM progress_lesson") suspend fun lessons(): List<ProgressLesson>
    @Query("SELECT * FROM progress_lesson WHERE lesson_id = :id") suspend fun lesson(id: String): ProgressLesson?
    @Upsert suspend fun upsertLesson(p: ProgressLesson)
    @Query("DELETE FROM progress_lesson WHERE lesson_id = :id") suspend fun deleteLesson(id: String)

    @Query("SELECT * FROM item_memory") suspend fun items(): List<ItemMemory>
    @Upsert suspend fun upsertItem(m: ItemMemory)
    @Query("DELETE FROM item_memory WHERE item_id = :id") suspend fun deleteItem(id: String)

    @Query("SELECT * FROM item_memory WHERE item_id IN (:ids)") suspend fun itemsByIds(ids: List<String>): List<ItemMemory>
    @Query("SELECT * FROM item_memory WHERE hidden = 0 AND due_at <= :now ORDER BY due_at LIMIT :limit")
    suspend fun dueItems(now: Long, limit: Int): List<ItemMemory>
    @Query("SELECT COUNT(*) FROM item_memory WHERE hidden = 0 AND due_at <= :now") suspend fun countDue(now: Long): Int
    @Query("SELECT ts FROM study_event WHERE ts >= :since") suspend fun eventTimesSince(since: Long): List<Long>

    @Query("SELECT COUNT(*) FROM study_event WHERE kind = :kind") suspend fun countEvents(kind: String): Int
    @Query("SELECT COUNT(*) FROM study_event WHERE kind = :kind AND score >= :minScore") suspend fun countEventsScored(kind: String, minScore: Int): Int

    @Insert(onConflict = OnConflictStrategy.ABORT) suspend fun insertEvent(e: StudyEvent)
    @Query("DELETE FROM study_event WHERE ts < :before") suspend fun pruneEvents(before: Long)
}

@Database(version = 1, exportSchema = true, entities = [ProgressLesson::class, ItemMemory::class, StudyEvent::class])
abstract class ProgressDatabase : RoomDatabase() {
    abstract fun dao(): ProgressDao

    companion object {
        const val NAME = "progress.db"

        /**
         * Every schema change adds a Migration here AND a MigrationTestHelper test.
         * fallbackToDestructiveMigration is forbidden (ARCHITECTURE §4).
         */
        val MIGRATIONS: Array<Migration> = arrayOf()
    }
}
