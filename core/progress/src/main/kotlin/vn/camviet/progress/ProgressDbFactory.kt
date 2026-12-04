package vn.camviet.progress

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import java.io.File

/**
 * Opens progress.db. Before Room runs a migration, the file is checkpointed and
 * copied to progress/backup/ (max 2 copies) so a failed migration can be restored.
 */
object ProgressDbFactory {
    const val CURRENT_VERSION = 1
    private const val KEEP_BACKUPS = 2

    fun dbFile(context: Context): File = File(context.filesDir, "progress/${ProgressDatabase.NAME}")

    fun open(context: Context, clock: () -> Long = System::currentTimeMillis): ProgressDatabase {
        val file = dbFile(context).also { it.parentFile?.mkdirs() }
        backupIfMigrationPending(file, clock())
        return Room.databaseBuilder(context, ProgressDatabase::class.java, file.absolutePath)
            .addMigrations(*ProgressDatabase.MIGRATIONS)
            .build()
    }

    internal fun backupIfMigrationPending(file: File, now: Long): File? {
        if (!file.exists()) return null
        val version = SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READWRITE).use { db ->
            db.rawQuery("PRAGMA wal_checkpoint(TRUNCATE)", null).use { it.moveToFirst() }
            db.version
        }
        if (version >= CURRENT_VERSION) return null
        val dir = File(file.parentFile, "backup").also { it.mkdirs() }
        val backup = File(dir, "progress-v$version-$now.db")
        file.copyTo(backup, overwrite = true)
        dir.listFiles { f -> f.name.startsWith("progress-v") }
            ?.sortedByDescending { it.lastModified() }
            ?.drop(KEEP_BACKUPS)
            ?.forEach { it.delete() }
        return backup
    }

    /** Restore the newest backup after a failed migration. */
    fun restoreLatestBackup(context: Context): Boolean {
        val file = dbFile(context)
        val latest = File(file.parentFile, "backup").listFiles()?.maxByOrNull { it.lastModified() } ?: return false
        listOf("", "-wal", "-shm").forEach { File(file.path + it).delete() }
        latest.copyTo(file, overwrite = true)
        return true
    }
}
