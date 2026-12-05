package vn.camviet.domain.learning

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Lesson progress after a finished attempt (mirrors progress DB table progress_lesson). */
data class LessonProgress(
    val lessonId: String,
    val status: LessonStatus,
    val bestScore: Int,
    val attempts: Int,
    val lastStudiedAt: Long,
    val contentVersionSeen: Int,
)

object ProgressRules {
    fun afterAttempt(previous: LessonProgress?, result: SessionResult): LessonProgress {
        val id = requireNotNull(result.lessonId) { "review sessions have no lesson progress" }
        val completed = previous?.status == LessonStatus.COMPLETED || result.passed
        return LessonProgress(
            lessonId = id,
            status = if (completed) LessonStatus.COMPLETED else LessonStatus.IN_PROGRESS,
            bestScore = maxOf(previous?.bestScore ?: 0, result.scorePercent),
            attempts = (previous?.attempts ?: 0) + 1,
            lastStudiedAt = maxOf(previous?.lastStudiedAt ?: 0, result.finishedAt),
            contentVersionSeen = maxOf(previous?.contentVersionSeen ?: 0, result.contentVersion),
        )
    }
}

/** Consecutive study days, counted in the learner's local time zone. */
object Streak {
    /**
     * Days in a row with at least one study event, ending today, or yesterday
     * if nothing was studied yet today (the streak is still alive).
     */
    fun days(eventTimes: Collection<Long>, now: Long, zone: ZoneId): Int {
        val days = eventTimes.map { Instant.ofEpochMilli(it).atZone(zone).toLocalDate() }.toSet()
        val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        var day: LocalDate = if (today in days) today else today.minusDays(1)
        var n = 0
        while (day in days) { n++; day = day.minusDays(1) }
        return n
    }

    fun studiedToday(eventTimes: Collection<Long>, now: Long, zone: ZoneId): Boolean {
        val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        return eventTimes.any { Instant.ofEpochMilli(it).atZone(zone).toLocalDate() == today }
    }
}
