package vn.camviet.progress

import androidx.room.Room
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
