package vn.camviet.progress

import androidx.room.withTransaction
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import vn.camviet.domain.integrity.Sha256
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

/**
 * Manual export/import (.cvprogress = gzip JSON) via Storage Access Framework
 * (TECH_DESIGN_PHASE1 §6.3). No personal data.
 */
@Serializable
data class ProgressExport(
    @SerialName("export_version") val exportVersion: Int = 1,
    @SerialName("app_version") val appVersion: Int,
    @SerialName("exported_at") val exportedAt: Long,
    val lessons: List<Lesson>,
    val items: List<Item>,
) {
    @Serializable data class Lesson(val id: String, val status: String, val best: Int, val attempts: Int, val last: Long, val cv: Int)
    @Serializable data class Item(val id: String, val ease: Double, val interval: Int, val due: Long, val reps: Int, val lapses: Int)
}

@Serializable
private data class Envelope(val sha256: String, val payload: String)

class ProgressExporter(private val db: ProgressDatabase, private val appVersion: Int) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun export(out: OutputStream, now: Long = System.currentTimeMillis()) {
        val dao = db.dao()
        val data = ProgressExport(
            appVersion = appVersion, exportedAt = now,
            lessons = dao.lessons().filterNot { it.hidden }.map {
                ProgressExport.Lesson(it.lessonId, it.status, it.bestScore, it.attempts, it.lastStudiedAt, it.contentVersionSeen)
            },
            items = dao.items().filterNot { it.hidden }.map {
                ProgressExport.Item(it.itemId, it.ease, it.intervalDays, it.dueAt, it.reps, it.lapses)
            },
        )
        val payload = json.encodeToString(ProgressExport.serializer(), data)
        val envelope = Envelope(Sha256.of(payload.toByteArray()), payload)
        GZIPOutputStream(out).use { it.write(json.encodeToString(Envelope.serializer(), envelope).toByteArray()) }
    }

    /** Merge: keep the better score and the newer study time. Throws if the file is corrupt. */
    suspend fun import(input: InputStream) {
        val envelope = json.decodeFromString(Envelope.serializer(), GZIPInputStream(input).use { it.readBytes().decodeToString() })
        require(Sha256.of(envelope.payload.toByteArray()) == envelope.sha256) { "checksum mismatch" }
        val data = json.decodeFromString(ProgressExport.serializer(), envelope.payload)
        require(data.exportVersion <= 1) { "export_version ${data.exportVersion} is newer than this app" }
        db.withTransaction {
            val dao = db.dao()
            for (l in data.lessons) {
                val cur = dao.lesson(l.id)
                dao.upsertLesson(
                    ProgressLesson(
                        lessonId = l.id,
                        status = if (cur?.status == "completed" || l.status == "completed") "completed" else l.status,
                        bestScore = maxOf(cur?.bestScore ?: 0, l.best),
                        attempts = maxOf(cur?.attempts ?: 0, l.attempts),
                        lastStudiedAt = maxOf(cur?.lastStudiedAt ?: 0, l.last),
                        contentVersionSeen = maxOf(cur?.contentVersionSeen ?: 0, l.cv),
                    ),
                )
            }
            val items = dao.items().associateBy { it.itemId }
            for (i in data.items) {
                val cur = items[i.id]
                if (cur == null || cur.reps < i.reps) dao.upsertItem(ItemMemory(i.id, i.ease, i.interval, i.due, i.reps, i.lapses))
            }
        }
    }
}
