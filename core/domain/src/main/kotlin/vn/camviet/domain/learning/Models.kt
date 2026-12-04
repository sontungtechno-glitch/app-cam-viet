package vn.camviet.domain.learning

/** A pre-generated audio clip inside an asset pack (never streamed, never TTS at runtime). */
data class AudioRef(
    val audioId: String,
    val pack: String,
    val path: String,
    val sha256: String,
    val bytes: Long,
    val durationMs: Int,
)

/** One vocabulary item as shown on a learning card. */
data class VocabCard(
    val id: String,
    val wordVi: String,
    val meaningKm: String,
    val note: String?,
    val pos: String,
    val audio: AudioRef?,
)

enum class LessonStatus { NOT_STARTED, IN_PROGRESS, COMPLETED;
    val dbValue: String get() = name.lowercase()

    companion object {
        fun fromDb(value: String?): LessonStatus = entries.firstOrNull { it.dbValue == value } ?: NOT_STARTED
    }
}

data class LessonSummary(
    val lessonId: String,
    val titleKm: String,
    val titleVi: String,
    val itemCount: Int,
    val status: LessonStatus,
    val bestScore: Int,
)

data class UnitSection(val unitId: String, val titleKm: String, val titleVi: String, val lessons: List<LessonSummary>)

data class LevelSection(val levelId: String, val titleKm: String, val titleVi: String, val units: List<UnitSection>)

data class LessonContent(
    val lessonId: String,
    val titleKm: String,
    val titleVi: String,
    val contentVersion: Int,
    val cards: List<VocabCard>,
)

data class HomeStats(
    val streakDays: Int,
    val studiedToday: Boolean,
    val dueReviews: Int,
    val completedLessons: Int,
    val totalLessons: Int,
)

/** Result of one finished study session (lesson or review). */
data class SessionResult(
    /** Null for a review session. */
    val lessonId: String?,
    val contentVersion: Int,
    val totalQuestions: Int,
    val correctFirstTry: Int,
    /** Item id -> every question about the item was right on the first try. */
    val itemOutcomes: Map<String, Boolean>,
    val finishedAt: Long,
) {
    val scorePercent: Int get() = if (totalQuestions == 0) 100 else (correctFirstTry * 100 + totalQuestions / 2) / totalQuestions
    val passed: Boolean get() = scorePercent >= PASS_SCORE

    companion object {
        /** A lesson counts as completed at 70 % or more on first tries. */
        const val PASS_SCORE = 70
    }
}

/**
 * Everything the learning screens need. Implemented in :app on top of the read-only
 * content DB and the local progress DB. No method may use the network.
 */
interface LearningRepository {
    suspend fun catalog(): List<LevelSection>
    suspend fun lesson(lessonId: String): LessonContent?
    /** Cards of the same level, used as wrong options in quizzes. */
    suspend fun distractorPool(lessonId: String): List<VocabCard>
    /** First not-completed lesson in course order, or null if all are done. */
    suspend fun nextLessonId(): String?
    suspend fun homeStats(now: Long): HomeStats
    /** Cards whose spaced-repetition review is due at [now], most overdue first. */
    suspend fun dueCards(now: Long, limit: Int): List<VocabCard>
    suspend fun recordResult(result: SessionResult)
}
