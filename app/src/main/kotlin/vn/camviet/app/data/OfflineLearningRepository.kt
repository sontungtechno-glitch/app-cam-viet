package vn.camviet.app.data

import vn.camviet.content.AudioFileEntity
import vn.camviet.content.ContentRepository
import vn.camviet.content.ImageAssetEntity
import vn.camviet.content.VocabEntity
import vn.camviet.domain.content.QuestionPayload
import vn.camviet.domain.learning.AudioFile
import vn.camviet.domain.learning.AudioRef
import vn.camviet.domain.learning.AuthoredQuestion
import vn.camviet.domain.learning.ContextPreference
import vn.camviet.domain.learning.Dialogue
import vn.camviet.domain.learning.DialogueLine
import vn.camviet.domain.learning.Example
import vn.camviet.domain.learning.HomeStats
import vn.camviet.domain.learning.ImageRef
import vn.camviet.domain.learning.KnowledgePoint
import vn.camviet.domain.learning.LearningRepository
import vn.camviet.domain.learning.LessonContent
import vn.camviet.domain.learning.LessonStatus
import vn.camviet.domain.learning.LessonSummary
import vn.camviet.domain.learning.LevelSection
import vn.camviet.domain.learning.Objective
import vn.camviet.domain.learning.SessionResult
import vn.camviet.domain.learning.Streak
import vn.camviet.domain.learning.UnitSection
import vn.camviet.domain.learning.VocabCard
import vn.camviet.domain.learning.Voice
import vn.camviet.progress.ProgressRepository
import java.time.ZoneId

/**
 * [LearningRepository] on the two local databases: read-only content.db and progress.db.
 * Nothing here can reach the network (TECH_DESIGN_PHASE1 §2.2).
 */
class OfflineLearningRepository(
    private val content: suspend () -> ContentRepository,
    private val progress: suspend () -> ProgressRepository,
    private val contextPreference: suspend () -> ContextPreference = { ContextPreference.ALL },
    private val zone: () -> ZoneId = ZoneId::systemDefault,
) : LearningRepository {

    override suspend fun catalog(): List<LevelSection> {
        val c = content()
        val done = progress().lessons()
        val counts = c.lessonItemCounts()
        val lessonsByUnit = c.allLessons().groupBy { it.unitId }
        val unitsByLevel = c.allUnits().groupBy { it.levelId }
        // Thumbnail: the first illustrated word of each lesson.
        val firstImage = lessonsByUnit.values.flatten().associate { l ->
            l.lessonId to c.lessonVocab(l.lessonId).firstNotNullOfOrNull { it.imageId }
        }
        val images = c.images(firstImage.values.filterNotNull().toSet())
        return c.levels().map { lvl ->
            LevelSection(lvl.levelId, lvl.titleKm, lvl.titleVi, unitsByLevel[lvl.levelId].orEmpty().map { u ->
                UnitSection(u.unitId, u.titleKm, u.titleVi, lessonsByUnit[u.unitId].orEmpty().sortedBy { it.ord }.map { l ->
                    val p = done[l.lessonId]
                    LessonSummary(l.lessonId, l.titleKm, l.titleVi, counts[l.lessonId] ?: 0,
                        p?.status ?: LessonStatus.NOT_STARTED, p?.bestScore ?: 0,
                        firstImage[l.lessonId]?.let(images::get)?.toRef())
                })
            }.filter { it.lessons.isNotEmpty() })
        }.filter { it.units.isNotEmpty() }
    }

    override suspend fun lesson(lessonId: String): LessonContent? {
        val c = content()
        val l = c.lesson(lessonId) ?: return null
        val vocab = c.lessonVocab(lessonId)
        val examples = c.kpExamples(lessonId).groupBy { it.kpId }
        val lines = c.dialogueLines(lessonId).groupBy { it.dialogueId }
        val questions = c.questions(lessonId)
        val audioIds = vocab.mapNotNull { it.audioId } + examples.values.flatten().mapNotNull { it.audioId } +
            lines.values.flatten().mapNotNull { it.audioId } + questions.mapNotNull { it.audioId }
        val audio = c.audioFiles(audioIds.toSet())
        val dialogues = c.dialogues(lessonId)
        val images = c.images((vocab.mapNotNull { it.imageId } + dialogues.mapNotNull { it.imageId }).toSet())
        fun a(id: String?) = id?.let(audio::get)?.toRef()
        val objectives = c.objectives(lessonId).map { Objective(it.textVi, it.textKm) }
        return LessonContent(
            lessonId = l.lessonId, titleKm = l.titleKm, titleVi = l.titleVi, contentVersion = l.contentVersion,
            cards = vocab.map { it.toCard(audio, images) },
            objectives = objectives,
            knowledgePoints = c.knowledgePoints(lessonId).map { kp ->
                KnowledgePoint(kp.kpId, kp.type, kp.explanationVi, kp.explanationKm,
                    examples[kp.kpId].orEmpty().map { Example(it.exampleVi, it.exampleKm, it.contextTrack, a(it.audioId)) })
            },
            dialogues = dialogues.map { d ->
                Dialogue(d.dialogueId, d.scenario, d.contextTrack,
                    lines[d.dialogueId].orEmpty().map { DialogueLine(it.speaker, it.textVi, it.textKm, a(it.audioId)) },
                    d.imageId?.let(images::get)?.toRef())
            },
            questions = questions.mapNotNull { q ->
                // A payload this app version cannot read is skipped, never a crash.
                val payload = runCatching { QuestionPayload.parse(q.payload) }.getOrNull() ?: return@mapNotNull null
                AuthoredQuestion(q.questionId, q.type, q.promptKm, q.promptVi, a(q.audioId), payload,
                    q.explanationKm, q.explanationVi, q.contextTrack, q.difficulty)
            },
        ).forContext(contextPreference())
    }

    override suspend fun distractorPool(lessonId: String): List<VocabCard> {
        val c = content()
        val unit = c.lesson(lessonId)?.unitId ?: return emptyList()
        val level = c.allUnits().firstOrNull { it.unitId == unit }?.levelId ?: return emptyList()
        // Audio and pictures are not needed for wrong options.
        return c.vocabInLevel(level).map { it.toCard(emptyMap()) }
    }

    override suspend fun reviewPool(cards: List<VocabCard>): List<VocabCard> {
        val c = content()
        val ids = cards.map { it.id }.toSet()
        return c.levels().flatMap { lvl -> c.vocabInLevel(lvl.levelId) }.distinctBy { it.vocabId }
            .filter { it.vocabId !in ids }.map { it.toCard(emptyMap()) }
    }

    override suspend fun nextLessonId(): String? {
        val done = progress().lessons()
        return catalog().asSequence().flatMap { it.units }.flatMap { it.lessons }
            .firstOrNull { done[it.lessonId]?.status != LessonStatus.COMPLETED }?.lessonId
    }

    override suspend fun homeStats(now: Long): HomeStats {
        val times = progress().studyTimesSince(now - ProgressRepository.EVENT_RETENTION_MS)
        val lessons = content().allLessons().map { it.lessonId }.toSet()
        val completed = progress().lessons().count { (id, p) -> id in lessons && p.status == LessonStatus.COMPLETED }
        return HomeStats(
            streakDays = Streak.days(times, now, zone()),
            studiedToday = Streak.studiedToday(times, now, zone()),
            dueReviews = progress().countDue(now),
            completedLessons = completed,
            totalLessons = lessons.size,
        )
    }

    override suspend fun dueCards(now: Long, limit: Int): List<VocabCard> {
        val ids = progress().dueItemIds(now, limit)
        if (ids.isEmpty()) return emptyList()
        val c = content()
        val vocab = c.vocabByIds(ids).associateBy { it.vocabId }
        val audio = c.audioFiles(vocab.values.mapNotNull { it.audioId }.toSet())
        val images = c.images(vocab.values.mapNotNull { it.imageId }.toSet())
        // Keep the most-overdue-first order; ids no longer in content are skipped.
        val pref = contextPreference()
        return ids.mapNotNull { vocab[it]?.toCard(audio, images) }.filter { pref.shows(it.contextTrack) }
    }

    override suspend fun recordResult(result: SessionResult) = progress().record(result)

}

/** Null when no recording in a voice this app knows exists (text only). */
internal fun List<AudioFileEntity>.toRef(): AudioRef? {
    val files = mapNotNull { f -> Voice.of(f.voice)?.let { AudioFile(it, f.pack, f.path, f.sha256, f.bytes, f.durationMs) } }
    return if (files.isEmpty()) null else AudioRef(first().audioId, files)
}

private fun ImageAssetEntity.toRef() = ImageRef(pack, path, altVi, altKm)

private fun VocabEntity.toCard(audio: Map<String, List<AudioFileEntity>>, images: Map<String, ImageAssetEntity> = emptyMap()) =
    VocabCard(vocabId, wordVi, meaningKm, note, pos, audioId?.let(audio::get)?.toRef(), contextTrack,
        imageId?.let(images::get)?.toRef())
