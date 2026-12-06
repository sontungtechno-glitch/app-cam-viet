package vn.camviet.app.data

import vn.camviet.content.ContentRepository
import vn.camviet.domain.learning.AudioRef
import vn.camviet.domain.learning.LearningRepository
import vn.camviet.domain.learning.LessonStatus
import vn.camviet.domain.learning.LessonSummary
import vn.camviet.domain.practice.AchievementFacts
import vn.camviet.domain.practice.BadgeRules
import vn.camviet.domain.practice.ListenDialogue
import vn.camviet.domain.practice.ListenItem
import vn.camviet.domain.practice.ListeningPool
import vn.camviet.domain.practice.PracticeRepository
import vn.camviet.progress.ProgressRepository
import vn.camviet.progress.SettingsStore

/**
 * [PracticeRepository] on the local databases and the settings file (listening, phrasebook, badges).
 * Nothing here can reach the network.
 */
class OfflinePracticeRepository(
    private val learning: LearningRepository,
    private val content: suspend () -> ContentRepository,
    private val progress: suspend () -> ProgressRepository,
    private val settings: SettingsStore,
) : PracticeRepository {

    override suspend fun listeningPool(): ListeningPool {
        val lessons = learning.catalog().flatMap { l -> l.units.flatMap { it.lessons } }
        val studied = lessons.filter { it.status != LessonStatus.NOT_STARTED }
        if (studied.isNotEmpty()) {
            val pool = collect(studied, fromStudied = true)
            if (pool.items.count { it.kind == ListenItem.Kind.WORD } >= MIN_STUDIED_WORDS) return pool
        }
        return collect(lessons, fromStudied = false)
    }

    /** Words, example sentences and dialogue lines that have a clip (pronunciation drills such as "ba – bà" are left out). */
    private suspend fun collect(lessons: List<LessonSummary>, fromStudied: Boolean): ListeningPool {
        val items = mutableListOf<ListenItem>()
        val dialogues = mutableListOf<ListenDialogue>()
        for (summary in lessons) {
            val lesson = learning.lesson(summary.lessonId) ?: continue
            lesson.cards.forEach { card ->
                card.audio?.let { items += ListenItem(card.id, ListenItem.Kind.WORD, card.wordVi, card.meaningKm, it, card.image, lesson.titleVi) }
            }
            lesson.knowledgePoints.filter { it.type != "pronunciation" }.flatMap { it.examples }.forEach { ex ->
                ex.audio?.let { items += ListenItem(it.audioId, ListenItem.Kind.SENTENCE, ex.vi, ex.km, it, null, lesson.titleVi) }
            }
            lesson.dialogues.forEach { d ->
                d.lines.forEach { line ->
                    line.audio?.let { items += ListenItem(it.audioId, ListenItem.Kind.SENTENCE, line.vi, line.km, it, null, lesson.titleVi) }
                }
                if (d.lines.count { it.audio != null } >= 2) {
                    dialogues += ListenDialogue(d.id, lesson.titleVi, lesson.titleKm, d.scenario,
                        d.lines.map { ListenDialogue.Line(it.speaker, it.vi, it.km, it.audio) }, d.image)
                }
            }
        }
        return ListeningPool(items.distinctBy { it.id }, dialogues, fromStudied)
    }

    override suspend fun audio(ids: Set<String>): Map<String, AudioRef> =
        if (ids.isEmpty()) emptyMap() else content().audioFiles(ids).mapNotNull { (id, files) -> files.toRef()?.let { id to it } }.toMap()

    override suspend fun contextTrack(): String = settings.contextPreference().track

    override suspend fun recordListening(total: Int, correct: Int, at: Long) {
        val score = if (total == 0) 0 else (correct * 100 + total / 2) / total
        progress().recordPractice(ProgressRepository.LISTENING_KIND, score, at)
    }

    override suspend fun markSituationOpened(situationId: String) = settings.markSituationOpened(situationId)

    override suspend fun achievementFacts(now: Long): AchievementFacts {
        val stats = learning.homeStats(now)
        val catalog = learning.catalog()
        val lessons = catalog.flatMap { l -> l.units.flatMap { it.lessons } }
        val levelsDone = catalog.filter { l ->
            val ls = l.units.flatMap { it.lessons }
            ls.isNotEmpty() && ls.all { it.status == LessonStatus.COMPLETED }
        }.map { it.levelId }.toSet()
        val p = progress()
        return AchievementFacts(
            completedLessons = stats.completedLessons,
            totalLessons = stats.totalLessons,
            learnedWords = lessons.filter { it.status == LessonStatus.COMPLETED }.sumOf { it.itemCount },
            streakDays = stats.streakDays,
            listeningSessions = p.countSessions(ProgressRepository.LISTENING_KIND),
            perfectListening = p.countSessions(ProgressRepository.LISTENING_KIND, minScore = 100),
            reviewSessions = p.countSessions("review"),
            situationsOpened = settings.situationsOpened().size,
            levelsDone = levelsDone,
        )
    }

    override suspend fun earnedBadges(): Map<String, Long> = BadgeRules.decode(settings.badges())

    override suspend fun saveBadges(earned: Map<String, Long>) = settings.addBadges(BadgeRules.encode(earned))

    companion object {
        /** Below this many recorded words in the lessons started, drills use the whole course. */
        const val MIN_STUDIED_WORDS = 12
    }
}
