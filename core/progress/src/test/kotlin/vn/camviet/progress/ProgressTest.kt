package vn.camviet.progress

import androidx.room.Room
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import vn.camviet.domain.ids.IdRemapper
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream

@RunWith(RobolectricTestRunner::class)
class ProgressTest {
    private val db = Room.inMemoryDatabaseBuilder(RuntimeEnvironment.getApplication(), ProgressDatabase::class.java)
        .allowMainThreadQueries().build()

    @After fun close() = db.close()

    private fun lesson(id: String, best: Int = 50) = ProgressLesson(id, "completed", best, 1, 1000, 1)

    @Test fun `reconcile follows redirects and hides removed lessons`() = runBlocking {
        db.dao().upsertLesson(lesson("les_a0_001"))
        db.dao().upsertLesson(lesson("les_a0_002"))
        ProgressReconciler(db).reconcile(IdRemapper(mapOf("les_a0_001" to "les_a0_010"), setOf("les_a0_002")))
        val all = db.dao().lessons().associateBy { it.lessonId }
        assertEquals(setOf("les_a0_010", "les_a0_002"), all.keys)
        assertTrue(all.getValue("les_a0_002").hidden)
    }

    @Test fun `export then import round trip keeps best score`() = runBlocking {
        db.dao().upsertLesson(lesson("les_a0_001", best = 80))
        val out = ByteArrayOutputStream()
        ProgressExporter(db, appVersion = 1).export(out)

        val other = Room.inMemoryDatabaseBuilder(RuntimeEnvironment.getApplication(), ProgressDatabase::class.java)
            .allowMainThreadQueries().build()
        other.dao().upsertLesson(lesson("les_a0_001", best = 90))
        ProgressExporter(other, appVersion = 1).import(ByteArrayInputStream(out.toByteArray()))
        assertEquals(90, other.dao().lesson("les_a0_001")!!.bestScore)
        other.close()
    }
}

@RunWith(RobolectricTestRunner::class)
class ProgressRepositoryTest {
    private val db = Room.inMemoryDatabaseBuilder(RuntimeEnvironment.getApplication(), ProgressDatabase::class.java)
        .allowMainThreadQueries().build()
    private val repo = ProgressRepository(db)
    private val day = vn.camviet.domain.learning.SpacedRepetition.DAY_MS

    @After fun close() = db.close()

    private fun result(lesson: String?, outcomes: Map<String, Boolean>, correct: Int, total: Int, at: Long) =
        vn.camviet.domain.learning.SessionResult(lesson, 1, total, correct, outcomes, at)

    @Test fun `lesson result saves progress, item memory and a study event`() = runBlocking {
        repo.record(result("les_a0_001", mapOf("voc_1" to true, "voc_2" to false), 8, 10, 10 * day))
        val p = repo.lessons().getValue("les_a0_001")
        assertEquals(vn.camviet.domain.learning.LessonStatus.COMPLETED, p.status)
        assertEquals(80, p.bestScore)
        // voc_2 was missed: due again in 10 minutes; voc_1 tomorrow.
        assertEquals(listOf("voc_2"), repo.dueItemIds(10 * day + 11 * 60_000, 10))
        assertEquals(2, repo.countDue(11 * day))
        assertEquals(listOf(10 * day), repo.studyTimesSince(0))
    }

    @Test fun `review moves items forward and failed attempt keeps lesson in progress`() = runBlocking {
        repo.record(result("les_a0_002", mapOf("voc_3" to true), 3, 10, 0))
        assertEquals(vn.camviet.domain.learning.LessonStatus.IN_PROGRESS, repo.lessons().getValue("les_a0_002").status)
        repo.record(result(null, mapOf("voc_3" to true), 1, 1, day))
        assertEquals(0, repo.countDue(3 * day)) // second success: next due in 3 days
        assertEquals(1, repo.countDue(4 * day))
        assertEquals(1, repo.lessons().size) // review creates no lesson row
    }

    @Test fun `old study events are pruned after 90 days`() = runBlocking {
        repo.record(result("les_a0_001", emptyMap(), 1, 1, 0))
        repo.record(result("les_a0_001", emptyMap(), 1, 1, 100 * day))
        assertEquals(listOf(100 * day), repo.studyTimesSince(0))
    }
}

@RunWith(RobolectricTestRunner::class)
class SettingsStoreTest {
    @Test fun `context preference defaults to all and is saved`() = runBlocking {
        val app = RuntimeEnvironment.getApplication()
        val store = SettingsStore.of(app)
        assertEquals(vn.camviet.domain.learning.ContextPreference.ALL, store.contextPreference())
        store.setContextPreference(vn.camviet.domain.learning.ContextPreference.WORKER)
        assertEquals(vn.camviet.domain.learning.ContextPreference.WORKER, store.contextPreference())
        // The file name the backup rules expect.
        assertTrue(java.io.File(app.filesDir, "datastore/settings.preferences_pb").exists())
        assertEquals(vn.camviet.domain.learning.Voice.FEMALE, store.voice.first())
        store.setVoice(vn.camviet.domain.learning.Voice.MALE)
        assertEquals(vn.camviet.domain.learning.Voice.MALE, store.voice.first())
    }
}
