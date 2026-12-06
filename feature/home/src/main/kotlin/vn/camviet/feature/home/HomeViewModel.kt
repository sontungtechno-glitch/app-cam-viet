package vn.camviet.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import vn.camviet.domain.learning.HomeStats
import vn.camviet.domain.learning.LearningRepository
import vn.camviet.domain.learning.LessonStatus
import vn.camviet.domain.learning.LessonSummary
import vn.camviet.domain.learning.LevelSection
import vn.camviet.domain.learning.UnitSection
import vn.camviet.domain.learning.VocabCard

/** A word picked for today, with the lesson it comes from. */
data class WordOfDay(val card: VocabCard, val lessonTitleVi: String)

data class HomeUi(
    val loading: Boolean = true,
    val levels: List<LevelSection> = emptyList(),
    val stats: HomeStats? = null,
    val nextLessonId: String? = null,
    val error: String? = null,
    /** Day number since the epoch (local clock), picks the word and culture note of the day. */
    val day: Long = 0,
    val wordOfDay: WordOfDay? = null,
) {
    val lessons: List<LessonSummary> get() = levels.flatMap { l -> l.units.flatMap { it.lessons } }
    val nextLesson: LessonSummary? get() = nextLessonId?.let { id -> lessons.firstOrNull { it.lessonId == id } }
    /** 1-based position of the next lesson in course order. */
    val nextLessonNumber: Int get() = nextLessonId?.let { id -> lessons.indexOfFirst { it.lessonId == id } + 1 } ?: 0
    /** Words of completed lessons. */
    val learnedWords: Int get() = lessons.filter { it.status == LessonStatus.COMPLETED }.sumOf { it.itemCount }
    val completedLessons: List<LessonSummary> get() = lessons.filter { it.status == LessonStatus.COMPLETED }
    /** Unit 0 (letters and single sounds), shown as a small entry on the hub. */
    val letterUnit: UnitSection? get() = levels.flatMap { it.units }.firstOrNull { it.unitId == LETTER_UNIT_ID && it.lessons.isNotEmpty() }

    companion object {
        const val LETTER_UNIT_ID = "unit_a0_00"
    }
}

/** Home hub: course map, streak, due reviews and the word of the day, from local databases only. */
class HomeViewModel(
    internal val repo: LearningRepository,
    private val clock: () -> Long = System::currentTimeMillis,
    /** Called once the content was shown (ContentInstaller boot_ok, TECH_DESIGN_PHASE1 §3.4 step 6). */
    private val onContentShown: () -> Unit = {},
) : ViewModel() {
    private val _ui = MutableStateFlow(HomeUi())
    val ui: StateFlow<HomeUi> = _ui.asStateFlow()

    init { refresh() }

    /** Call when returning from a lesson. */
    fun refresh() {
        viewModelScope.launch {
            val now = clock()
            val day = localDay(now)
            runCatching { HomeUi(false, repo.catalog(), repo.homeStats(now), repo.nextLessonId(), day = day) }
                .onSuccess { ui ->
                    _ui.value = ui.copy(wordOfDay = _ui.value.wordOfDay)
                    onContentShown()
                    // The word of the day is a bonus: a failure here never hides the home screen.
                    val word = runCatching { pickWord(ui.lessons, day) }.getOrNull()
                    _ui.value = _ui.value.copy(wordOfDay = word)
                }
                .onFailure { e -> _ui.value = HomeUi(loading = false, error = e.message ?: e::class.simpleName) }
        }
    }

    /** Same word all day; prefers illustrated words. Walks the lessons so every day shows another one. */
    private suspend fun pickWord(lessons: List<LessonSummary>, day: Long): WordOfDay? {
        if (lessons.isEmpty()) return null
        val n = lessons.size
        for (offset in 0 until n) {
            val summary = lessons[((day + offset) % n).toInt()]
            val cards = repo.lesson(summary.lessonId)?.cards.orEmpty()
            val pool = cards.filter { it.image != null }.ifEmpty { cards }
            if (pool.isNotEmpty()) return WordOfDay(pool[((day / n) % pool.size).toInt()], summary.titleVi)
        }
        return null
    }

    companion object {
        private const val DAY_MS = 24L * 60 * 60 * 1000
        fun localDay(now: Long): Long = (now + java.util.TimeZone.getDefault().getOffset(now)) / DAY_MS
    }
}
