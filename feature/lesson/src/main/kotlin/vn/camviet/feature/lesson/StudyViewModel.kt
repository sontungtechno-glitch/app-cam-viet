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
    /** Clip playing now, for the play/pause state of the audio controls. */
    val playingAudioId: String? = null,
    /** Slow (0.75×) mode chosen by the learner, kept for the whole session. */
    val slow: Boolean = false,
    /** Quiz step whose clip the learner has played ([listenKey]); listening questions open only after that. */
    val listenedTo: String? = null,
) {
    /** True when the current question is a listening one the learner has not played yet. */
    val mustListenFirst: Boolean get() {
        val q = phase as? StudySession.Phase.Quiz ?: return false
        val a = q.question.audio ?: return false
        return q.question.kind.isListening && !q.answered && a.audioId !in unavailableAudio && listenedTo != listenKey(q)
    }
}

/** One key per showing of a question (a retried question must be played again). */
internal fun listenKey(q: StudySession.Phase.Quiz) = "${q.question.id}#${q.isRetry}"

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
                _ui.update {
                    it.copy(
                        unavailableAudio = if (s is PlaybackState.Unavailable) it.unavailableAudio + s.audioId else it.unavailableAudio,
                        playingAudioId = (s as? PlaybackState.Playing)?.audioId,
                    )
                }
            }
        }
    }

    fun start() {
        _ui.value = StudyUi(review = mode == StudyMode.Review, loading = true, unavailableAudio = _ui.value.unavailableAudio, slow = _ui.value.slow)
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
    /** Listening questions: no answer before the learner pressed Play (audio never starts by itself). */
    fun answer(response: String) {
        if (_ui.value.mustListenFirst) return
        act { it.answer(response) }
    }
    fun next() = act { it.next() }

    /** Plays [ref] at the session speed; [slow] forces 0.75× once; [repeat] plays it 3 times. */
    fun play(ref: AudioRef, slow: Boolean = false, repeat: Boolean = false) {
        player.play(ref, when { repeat -> PlayMode.REPEAT; slow || _ui.value.slow -> PlayMode.SLOW; else -> PlayMode.NORMAL })
        val q = _ui.value.phase as? StudySession.Phase.Quiz
        if (q != null && q.question.audio?.audioId == ref.audioId) _ui.update { it.copy(listenedTo = listenKey(q)) }
    }

    /** Play/pause button of the audio controls. */
    fun togglePlay(ref: AudioRef) {
        if (_ui.value.playingAudioId == ref.audioId) player.stop() else play(ref)
    }

    fun toggleSlow() = _ui.update { it.copy(slow = !it.slow) }

    fun stopAudio() = player.stop()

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
