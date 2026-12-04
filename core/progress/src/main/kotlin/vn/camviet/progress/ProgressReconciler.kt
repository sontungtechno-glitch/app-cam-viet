package vn.camviet.progress

import androidx.room.withTransaction
import vn.camviet.domain.ids.IdRemapper

/**
 * Runs after a new content.db is activated: follows id_redirect and hides
 * progress of removed content (id_tombstone). Never deletes learning history.
 */
class ProgressReconciler(private val db: ProgressDatabase) {
    suspend fun reconcile(remapper: IdRemapper) = db.withTransaction {
        val dao = db.dao()
        for (p in dao.lessons()) {
            when (val r = remapper.resolve(p.lessonId)) {
                is IdRemapper.Result.Same -> Unit
                is IdRemapper.Result.Removed -> if (!p.hidden) dao.upsertLesson(p.copy(hidden = true))
                is IdRemapper.Result.Moved -> {
                    val existing = dao.lesson(r.to)
                    val merged = if (existing == null) p.copy(lessonId = r.to) else existing.copy(
                        bestScore = maxOf(existing.bestScore, p.bestScore),
                        attempts = existing.attempts + p.attempts,
                        lastStudiedAt = maxOf(existing.lastStudiedAt, p.lastStudiedAt),
                        status = if (existing.status == "completed" || p.status == "completed") "completed" else existing.status,
                    )
                    dao.upsertLesson(merged)
                    dao.deleteLesson(p.lessonId)
                }
            }
        }
        for (m in dao.items()) {
            when (val r = remapper.resolve(m.itemId)) {
                is IdRemapper.Result.Same -> Unit
                is IdRemapper.Result.Removed -> if (!m.hidden) dao.upsertItem(m.copy(hidden = true))
                is IdRemapper.Result.Moved -> { dao.upsertItem(m.copy(itemId = r.to)); dao.deleteItem(m.itemId) }
            }
        }
    }
}
