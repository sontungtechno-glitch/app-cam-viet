package vn.camviet.domain.learning

/** Reading voice (two Vbee voices, Hà Nội accent). The learner picks one in Settings. */
enum class Voice(val key: String, val code: String) {
    FEMALE("female", "f"),
    MALE("male", "m");

    val other: Voice get() = if (this == FEMALE) MALE else FEMALE

    companion object {
        val DEFAULT = FEMALE
        fun of(key: String?): Voice? = entries.firstOrNull { it.key == key }
    }
}

/** One recorded file of a clip, in one voice, inside an asset pack. */
data class AudioFile(
    val voice: Voice,
    val pack: String,
    val path: String,
    val sha256: String,
    val bytes: Long,
    val durationMs: Int,
)

/** A pre-generated clip (never streamed, never TTS at runtime), recorded in one or both voices. */
data class AudioRef(val audioId: String, val files: List<AudioFile>) {
    init { require(files.isNotEmpty()) { "$audioId has no file" } }

    /** Files to try in order: the learner's voice first, then the other one as a fallback. */
    fun inOrder(preferred: Voice): List<AudioFile> =
        files.sortedBy { if (it.voice == preferred) 0 else 1 }

    companion object {
        /** Single-voice clip, mainly for tests. */
        fun single(audioId: String, pack: String, path: String, sha256: String, bytes: Long, durationMs: Int, voice: Voice = Voice.DEFAULT) =
            AudioRef(audioId, listOf(AudioFile(voice, pack, path, sha256, bytes, durationMs)))
    }
}

/** An illustration (flat_vector_v1) inside an asset pack, e.g. `img/00/img_000001.webp` in pack_core. */
data class ImageRef(val pack: String, val path: String, val altVi: String = "", val altKm: String = "")

/** One vocabulary item as shown on a learning card. */
data class VocabCard(
    val id: String,
    val wordVi: String,
    val meaningKm: String,
    val note: String?,
    val pos: String,
    val audio: AudioRef?,
    val contextTrack: String = "all",
    val image: ImageRef? = null,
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
    /** Illustration of the lesson's first illustrated word, used as the lesson thumbnail. */
    val image: ImageRef? = null,
)

data class UnitSection(val unitId: String, val titleKm: String, val titleVi: String, val lessons: List<LessonSummary>)

data class LevelSection(val levelId: String, val titleKm: String, val titleVi: String, val units: List<UnitSection>)

/** Learner's preferred examples (Settings.context_preference). Content tagged `all` is always shown. */
enum class ContextPreference(val track: String) {
    ALL("all"), STUDENT("student"), WORKER("worker");

    /** `all` shows every variant; student/worker shows `all` plus its own track. */
    fun shows(contentTrack: String): Boolean = this == ALL || contentTrack == "all" || contentTrack == track
}

data class Objective(val vi: String, val km: String)

data class Example(val vi: String, val km: String, val contextTrack: String, val audio: AudioRef?)

data class KnowledgePoint(
    val id: String,
    /** vocab | grammar | pronunciation | culture */
    val type: String,
    val explanationVi: String,
    val explanationKm: String,
    val examples: List<Example>,
)

data class DialogueLine(val speaker: String, val vi: String, val km: String, val audio: AudioRef?)

data class Dialogue(
    val id: String,
    val scenario: String,
    val contextTrack: String,
    val lines: List<DialogueLine>,
    /** Scene illustration, null when the dialogue has none (or it was not packed). */
    val image: ImageRef? = null,
)

/** Question written by the learning designer (units/extended), see [vn.camviet.domain.content.QuestionTypes]. */
data class AuthoredQuestion(
    val id: String,
    val type: String,
    val promptKm: String?,
    val promptVi: String?,
    val audio: AudioRef?,
    val payload: vn.camviet.domain.content.QuestionPayload,
    val explanationKm: String?,
    val explanationVi: String?,
    val contextTrack: String,
    val difficulty: Int,
)

data class LessonContent(
    val lessonId: String,
    val titleKm: String,
    val titleVi: String,
    val contentVersion: Int,
    val cards: List<VocabCard>,
    val objectives: List<Objective> = emptyList(),
    val knowledgePoints: List<KnowledgePoint> = emptyList(),
    val dialogues: List<Dialogue> = emptyList(),
    val questions: List<AuthoredQuestion> = emptyList(),
) {
    /** Keeps only examples, dialogues and questions for the learner's context (CONTENT_SCHEMA §4). */
    fun forContext(pref: ContextPreference): LessonContent = copy(
        cards = cards.filter { pref.shows(it.contextTrack) },
        knowledgePoints = knowledgePoints.map { kp -> kp.copy(examples = kp.examples.filter { pref.shows(it.contextTrack) }) },
        dialogues = dialogues.filter { pref.shows(it.contextTrack) },
        questions = questions.filter { pref.shows(it.contextTrack) },
    )
}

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
    /** Wrong options for a review session: words of the levels the [cards] belong to. */
    suspend fun reviewPool(cards: List<VocabCard>): List<VocabCard>
    /** First not-completed lesson in course order, or null if all are done. */
    suspend fun nextLessonId(): String?
    suspend fun homeStats(now: Long): HomeStats
    /** Cards whose spaced-repetition review is due at [now], most overdue first. */
    suspend fun dueCards(now: Long, limit: Int): List<VocabCard>
    suspend fun recordResult(result: SessionResult)
}
