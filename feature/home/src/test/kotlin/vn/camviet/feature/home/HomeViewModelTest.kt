package vn.camviet.feature.home

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test
import vn.camviet.domain.learning.HomeStats
import vn.camviet.domain.learning.LearningRepository
import vn.camviet.domain.learning.LessonContent
import vn.camviet.domain.learning.LessonStatus
import vn.camviet.domain.learning.LessonSummary
import vn.camviet.domain.learning.LevelSection
import vn.camviet.domain.learning.SessionResult
import vn.camviet.domain.learning.UnitSection
import vn.camviet.domain.learning.VocabCard

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {
    @Before fun main() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @After fun reset() = Dispatchers.resetMain()

    private class Repo(var fail: Boolean = false) : LearningRepository {
        override suspend fun catalog(): List<LevelSection> {
            if (fail) error("db broken")
            return listOf(LevelSection("lvl_a0", "km", "vi", listOf(UnitSection("unit_a0_01", "km", "vi",
                listOf(LessonSummary("les_a0_001", "km", "vi", 5, LessonStatus.NOT_STARTED, 0))))))
        }
        override suspend fun lesson(lessonId: String): LessonContent? = null
        override suspend fun distractorPool(lessonId: String) = emptyList<VocabCard>()
        override suspend fun reviewPool(cards: List<VocabCard>) = emptyList<VocabCard>()
        override suspend fun nextLessonId() = "les_a0_001"
        override suspend fun homeStats(now: Long) = HomeStats(3, true, 2, 0, 1)
        override suspend fun dueCards(now: Long, limit: Int) = emptyList<VocabCard>()
        override suspend fun recordResult(result: SessionResult) = Unit
    }

    @Test fun `loads catalog and marks boot ok`() {
        var shown = 0
        val vm = HomeViewModel(Repo(), onContentShown = { shown++ })
        val ui = vm.ui.value
        assertFalse(ui.loading)
        assertEquals("les_a0_001", ui.nextLessonId)
        assertEquals(2, ui.stats!!.dueReviews)
        assertEquals(1, shown)
    }

    @Test fun `broken content shows an error and does not mark boot ok`() {
        var shown = 0
        val vm = HomeViewModel(Repo(fail = true), onContentShown = { shown++ })
        assertEquals("db broken", vm.ui.value.error)
        assertEquals(0, shown)
    }
}
