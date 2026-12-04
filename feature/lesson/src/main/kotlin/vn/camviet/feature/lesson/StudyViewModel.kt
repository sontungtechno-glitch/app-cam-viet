package vn.camviet.feature.lesson

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import vn.camviet.audio.AudioPlayer
import vn.camviet.audio.PlayMode
import vn.camviet.audio.PlaybackState
import vn.camviet.domain.learning.AudioRef
import vn.camviet.domain.learning.LearnStep
import vn.camviet.domain.learning.LearningRepository
import vn.camviet.domain.learning.QuizGenerator
import vn.camviet.domain.learning.StudySession
import kotlin.random.Random

sealed interface StudyMode {
    data class Lesson(val lessonId: String) : StudyMode
    data object Review : StudyMode
}

data class StudyUi(
    val review: Boolean = false,
    val loading: Boolean = true,
    val titleKm: String = "",
    val titleVi: String = "",
    val phase: StudySession.Phase? = null,
    /** Nothing to study (lesson missing, or no review due). */
    val empty: Boolean = false,
    /** Result written to progress.db. */
    val saved: Boolean = false,
    val error: String? = null,
    /** Audio ids that could not be played (missing/corrupt): show text only. */
    val unavailableAudio: Set<String> = emptySet(),
)

/**
 * Runs one lesson or review session on local data only. The quiz never waits for the
 * network and has no ad code path (TECH_DESIGN_PHASE1 §2.1).
 */
class StudyViewModel(
    private val repo: LearningRepository,
    private val player: AudioPlayer,
    private val mode: StudyMode,
    private val clock: () -> Long = System::currentTimeMillis,
    private val random: Random = Random.Default,
) : ViewModel() {
    private val _ui = MutableStateFlow(StudyUi(review = mode == StudyMode.Review))
    val ui: StateFlow<StudyUi> = _ui.asStateFlow()
    private var session: StudySession? = null
    private var savedFor: StudySession? = null

    init {
        start()
        viewModelScope.launch {
            player.state.collect { s ->
                if (s is PlaybackState.Unavailable) _ui.update { it.copy(unavailableAudio = it.unavailableAudio + s.audioId) }
            }
        }
    }

    fun start() {
        _ui.value = StudyUi(review = mode == StudyMode.Review, loading = true, unavailableAudio = _ui.value.unavailableAudio)
        viewModelScope.launch {
            runCatching { load() }
                .onSuccess { s ->
                    session = s
                    if (s == null) _ui.update { it.copy(loading = false, empty = true) } else publish()
                }
                .onFailure { e -> _ui.update { it.copy(loading = false, error = e.message ?: e::class.simpleName) } }
        }
    }

    private suspend fun load(): StudySession? {
        val gen = QuizGenerator(random)
        return when (mode) {
            is StudyMode.Lesson -> {
                val content = repo.lesson(mode.lessonId) ?: return null
                val pool = repo.distractorPool(mode.lessonId)
                _ui.update { it.copy(titleKm = content.titleKm, titleVi = content.titleVi) }
                StudySession(content.lessonId, content.contentVersion, LearnStep.of(content), gen.forLesson(content, pool), clock)
            }
            StudyMode.Review -> {
                val cards = repo.dueCards(clock(), REVIEW_BATCH)
                if (cards.isEmpty()) return null
                // Wrong options: other due words first, then words of the same levels.
                val qs = gen.forReview(cards, repo.reviewPool(cards))
                if (qs.isEmpty()) return null
                _ui.update { it.copy(titleKm = "រំលឹក", titleVi = "Ôn tập") }
                StudySession(null, 0, emptyList(), qs, clock)
            }
        }
    }

    fun nextStep() = act { it.nextStep() }
    fun previousStep() = act { it.previousStep() }
    fun startQuiz() = act { it.startQuiz() }
    fun answer(response: String) = act { it.answer(response) }
    fun next() = act { it.next() }

    fun play(ref: AudioRef, slow: Boolean = false, repeat: Boolean = false) {
        player.play(ref, when { repeat -> PlayMode.REPEAT; slow -> PlayMode.SLOW; else -> PlayMode.NORMAL })
    }

    private inline fun act(block: (StudySession) -> Unit) {
        val s = session ?: return
        player.stop()
        block(s)
        publish()
    }

    private fun publish() {
        val s = session ?: return
        val phase = s.phase
        _ui.update { it.copy(loading = false, phase = phase, saved = phase is StudySession.Phase.Done && savedFor === s) }
        if (phase is StudySession.Phase.Done && savedFor !== s) {
            savedFor = s
            viewModelScope.launch {
                runCatching { repo.recordResult(phase.result) }
                    .onSuccess { _ui.update { it.copy(saved = true) } }
                    .onFailure { e -> savedFor = null; _ui.update { it.copy(error = e.message) } }
            }
        }
    }

    override fun onCleared() {
        player.stop()
    }

    companion object {
        const val REVIEW_BATCH = 20
    }
}
