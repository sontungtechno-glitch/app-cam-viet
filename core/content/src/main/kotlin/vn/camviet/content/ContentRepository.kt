package vn.camviet.content

import vn.camviet.domain.ids.IdRemapper

class ContentRepository(private val db: ContentDatabase) {
    private val dao get() = db.dao()

    suspend fun levels() = dao.levels()
    suspend fun units(levelId: String) = dao.units(levelId)
    suspend fun lessons(unitId: String) = dao.lessons(unitId)
    suspend fun allLessons() = dao.allLessons()
    suspend fun lessonVocab(lessonId: String) = dao.lessonVocab(lessonId)
    suspend fun audio(audioId: String) = dao.audio(audioId)
    suspend fun assetFiles(pack: String) = dao.assetFiles(pack)
    suspend fun lesson(lessonId: String) = dao.lesson(lessonId)
    suspend fun allUnits() = dao.allUnits()
    suspend fun lessonItemCounts(): Map<String, Int> = dao.lessonItemCounts().associate { it.lessonId to it.items }
    suspend fun vocabByIds(ids: Collection<String>) = ids.chunked(500).flatMap { dao.vocabByIds(it) }
    suspend fun vocabInLevel(levelId: String) = dao.vocabInLevel(levelId)
    /** audio_id → its recordings (one per voice). */
    suspend fun audioFiles(ids: Collection<String>): Map<String, List<AudioFileEntity>> =
        ids.toList().chunked(500).flatMap { dao.audioFiles(it) }.groupBy { it.audioId }
    /** image_id → illustration (only images that were packed). */
    suspend fun images(ids: Collection<String>): Map<String, ImageAssetEntity> =
        ids.toList().chunked(500).flatMap { dao.images(it) }.associateBy { it.imageId }
    suspend fun objectives(lessonId: String) = dao.objectives(lessonId)
    suspend fun knowledgePoints(lessonId: String) = dao.knowledgePoints(lessonId)
    suspend fun kpExamples(lessonId: String) = dao.kpExamples(lessonId)
    suspend fun dialogues(lessonId: String) = dao.dialogues(lessonId)
    suspend fun dialogueLines(lessonId: String) = dao.dialogueLines(lessonId)
    suspend fun questions(lessonId: String) = dao.questions(lessonId)
    suspend fun packVersion() = dao.meta("pack_version")

    suspend fun idRemapper(): IdRemapper =
        IdRemapper(dao.redirects().associate { it.oldId to it.newId }, dao.tombstones().map { it.id }.toSet())
}
