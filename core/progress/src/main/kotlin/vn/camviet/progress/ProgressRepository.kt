package vn.camviet.progress

import androidx.room.withTransaction
import vn.camviet.domain.learning.LessonProgress
import vn.camviet.domain.learning.LessonStatus
import vn.camviet.domain.learning.MemoryState
import vn.camviet.domain.learning.ProgressRules
import vn.camviet.domain.learning.SessionResult
import vn.camviet.domain.learning.SpacedRepetition

/** Local learning progress (progress.db only, never the network). */
class ProgressRepository(private val db: ProgressDatabase) {
    private val dao get() = db.dao()

    /** Visible (not tombstoned) lesson progress by lesson id. */
    suspend fun lessons(): Map<String, LessonProgress> =
        dao.lessons().filterNot { it.hidden }.associate { it.lessonId to it.toDomain() }

    suspend fun dueItemIds(now: Long, limit: Int): List<String> = dao.dueItems(now, limit).map { it.itemId }
    suspend fun countDue(now: Long): Int = dao.countDue(now)
    suspend fun studyTimesSince(since: Long): List<Long> = dao.eventTimesSince(since)

    /**
     * Saves a finished session in one transaction: lesson progress (lessons only),
     * spaced-repetition state of every item, and a study event; prunes events older than 90 days.
     */
    suspend fun record(result: SessionResult) = db.withTransaction {
        val now = result.finishedAt
        result.lessonId?.let { id ->
            val next = ProgressRules.afterAttempt(dao.lesson(id)?.takeUnless { it.hidden }?.toDomain(), result)
            dao.upsertLesson(next.toEntity())
        }
        val current = result.itemOutcomes.keys.toList().chunked(500).flatMap { dao.itemsByIds(it) }.associateBy { it.itemId }
        for ((itemId, correct) in result.itemOutcomes) {
            val prev = current[itemId]
            val state = prev?.takeUnless { it.hidden }?.let { MemoryState(it.ease, it.intervalDays, it.dueAt, it.reps, it.lapses) }
            // A lesson repeated before an item is due must not push its interval up.
            if (result.lessonId != null && correct && state != null && state.dueAt > now) continue
            val m = SpacedRepetition.review(state, correct, now)
            dao.upsertItem(ItemMemory(itemId, m.ease, m.intervalDays, m.dueAt, m.reps, m.lapses))
        }
        dao.insertEvent(
            StudyEvent(ts = now, lessonId = result.lessonId ?: REVIEW_EVENT_ID, kind = if (result.lessonId != null) "lesson" else "review",
                score = result.scorePercent),
        )
        dao.pruneEvents(now - EVENT_RETENTION_MS)
    }

    /**
     * A practice session outside lessons (e.g. listening): one study event, so it counts for the
     * streak and for badges. Spaced-repetition state is left alone.
     */
    suspend fun recordPractice(kind: String, scorePercent: Int, at: Long) = db.withTransaction {
        dao.insertEvent(StudyEvent(ts = at, lessonId = kind, kind = kind, score = scorePercent))
        dao.pruneEvents(at - EVENT_RETENTION_MS)
    }

    /** Sessions of [kind] ("lesson", "review", "listening") in the kept events (last 90 days). */
    suspend fun countSessions(kind: String, minScore: Int? = null): Int =
        if (minScore == null) dao.countEvents(kind) else dao.countEventsScored(kind, minScore)

    companion object {
        const val REVIEW_EVENT_ID = "review"
        const val LISTENING_KIND = "listening"
        const val EVENT_RETENTION_MS = 90L * SpacedRepetition.DAY_MS
    }
}

private fun ProgressLesson.toDomain() = LessonProgress(lessonId, LessonStatus.fromDb(status), bestScore, attempts, lastStudiedAt, contentVersionSeen)
private fun LessonProgress.toEntity() = ProgressLesson(lessonId, status.dbValue, bestScore, attempts, lastStudiedAt, contentVersionSeen)
