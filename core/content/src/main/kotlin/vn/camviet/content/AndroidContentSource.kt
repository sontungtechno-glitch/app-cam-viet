package vn.camviet.content

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import vn.camviet.domain.install.ContentDbSource
import vn.camviet.domain.install.DbValidator
import vn.camviet.domain.manifest.PackManifest
import java.io.InputStream
import java.nio.file.Path

/** content.db bundled in the APK at assets/content/ (built by tools/content-builder). */
class BundledContentDbSource(private val context: Context) : ContentDbSource {
    private val manifest: PackManifest by lazy {
        context.assets.open("content/content_manifest.json").use { PackManifest.parse(it.reader().readText()) }
    }
    override val packVersion get() = manifest.packVersion
    override val schemaVersion get() = manifest.schemaVersion
    override val minAppVersion get() = manifest.minAppVersion
    override val sha256 get() = manifest.files.single { it.path == "content.db" }.sha256
    override fun open(): InputStream = context.assets.open("content/content.db")
}

/** PRAGMA integrity_check + user_version (TECH_DESIGN_PHASE1 §3.4 step 3). */
object SqliteDbValidator : DbValidator {
    override fun validate(dbFile: Path, expectedSchemaVersion: Int): String? = runCatching {
        SQLiteDatabase.openDatabase(dbFile.toString(), null, SQLiteDatabase.OPEN_READONLY).use { db ->
            db.rawQuery("PRAGMA integrity_check", null).use { c ->
                c.moveToFirst()
                val r = c.getString(0)
                if (r != "ok") return@runCatching "integrity_check: $r"
            }
            if (db.version != expectedSchemaVersion) return@runCatching "user_version ${db.version} != $expectedSchemaVersion"
            null
        }
    }.getOrElse { "cannot open: ${it.message}" }
}
