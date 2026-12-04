package vn.camviet.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import vn.camviet.domain.learning.HomeStats
import vn.camviet.domain.learning.LearningRepository
import vn.camviet.domain.learning.LevelSection

data class HomeUi(
    val loading: Boolean = true,
    val levels: List<LevelSection> = emptyList(),
    val stats: HomeStats? = null,
    val nextLessonId: String? = null,
    val error: String? = null,
)

/** Course map + streak + due reviews, from local databases only. */
class HomeViewModel(
    private val repo: LearningRepository,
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
            runCatching { HomeUi(false, repo.catalog(), repo.homeStats(clock()), repo.nextLessonId()) }
                .onSuccess { _ui.value = it; onContentShown() }
                .onFailure { e -> _ui.value = HomeUi(loading = false, error = e.message ?: e::class.simpleName) }
        }
    }
}
