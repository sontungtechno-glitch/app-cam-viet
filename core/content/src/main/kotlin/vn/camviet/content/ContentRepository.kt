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
    suspend fun packVersion() = dao.meta("pack_version")

    suspend fun idRemapper(): IdRemapper =
        IdRemapper(dao.redirects().associate { it.oldId to it.newId }, dao.tombstones().map { it.id }.toSet())
}
