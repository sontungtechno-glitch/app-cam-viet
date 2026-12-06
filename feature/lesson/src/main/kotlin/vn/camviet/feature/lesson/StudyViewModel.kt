package vn.camviet.feature.lesson

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import vn.camviet.audio.AudioPlayer
import vn.camviet.audio.PlayMode
import vn.camviet.audio.PlaybackState
import vn.camviet.domain.learning.AudioRef
import vn.camviet.domain.learning.LearnStep
import vn.camviet.domain.learning.LearningRepository
import vn.camviet.domain.learning.QuizGenerator
import vn.camviet.domain.learning.SpelledWord
import vn.camviet.domain.learning.SpellingSource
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
    /** Đánh vần of the lesson's words (vocab id → steps); words without it show no button. */
    val spelling: Map<String, SpelledWord> = emptyMap(),
    /** Word whose đánh vần panel is open. */
    val spellingOpen: String? = null,
    /** Step of [SpelledWord.sequence] being read now; null when the spelling is not playing. */
    val spellingStep: Int? = null,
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
    /** Đánh vần of the vocabulary cards; null = no spelling button. */
    private val spelling: SpellingSource? = null,
) : ViewModel() {
    private val _ui = MutableStateFlow(StudyUi(review = mode == StudyMode.Review))
    val ui: StateFlow<StudyUi> = _ui.asStateFlow()
    private var session: StudySession? = null
    private var savedFor: StudySession? = null
    private var spellJob: Job? = null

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
        cancelSpelling()
        _ui.value = StudyUi(review = mode == StudyMode.Review, loading = true, unavailableAudio = _ui.value.unavailableAudio, slow = _ui.value.slow,
            spelling = _ui.value.spelling)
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
                spelling?.let { src ->
                    // A missing or broken spelling file never blocks the lesson: the cards just show no button.
                    val words = runCatching { src.forVocab(content.cards.map { it.id }.toSet()) }.getOrDefault(emptyMap())
                    _ui.update { it.copy(spelling = words.filterValues { w -> w.playable }) }
                }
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
        cancelSpelling()
        player.play(ref, when { repeat -> PlayMode.REPEAT; slow || _ui.value.slow -> PlayMode.SLOW; else -> PlayMode.NORMAL })
        val q = _ui.value.phase as? StudySession.Phase.Quiz
        if (q != null && q.question.audio?.audioId == ref.audioId) _ui.update { it.copy(listenedTo = listenKey(q)) }
    }

    /** Play/pause button of the audio controls. */
    fun togglePlay(ref: AudioRef) {
        if (_ui.value.playingAudioId == ref.audioId) player.stop() else play(ref)
    }

    fun toggleSlow() = _ui.update { it.copy(slow = !it.slow) }

    fun stopAudio() {
        cancelSpelling()
        player.stop()
    }

    /** Opens or closes the đánh vần panel of a word. Opening plays nothing: the learner presses Play. */
    fun toggleSpelling(vocabId: String) {
        val open = _ui.value.spellingOpen
        stopSpelling()
        _ui.update { it.copy(spellingOpen = if (open == vocabId) null else vocabId) }
    }

    /**
     * Reads the word's steps in order ("a - nhờ - anh", "trờ - ai - trai", "anh trai") with a short pause,
     * from [from]; [only] reads that one step (the learner tapped it). Pressing Play again while it reads stops it.
     */
    fun playSpelling(vocabId: String, from: Int = 0, only: Boolean = false) {
        val word = _ui.value.spelling[vocabId] ?: return
        val seq = word.sequence
        if (from !in seq.indices) return
        if (!only && _ui.value.spellingStep != null) { stopSpelling(); return }
        stopSpelling()
        val steps = if (only) from..from else from until seq.size
        spellJob = viewModelScope.launch {
            for (i in steps) {
                _ui.update { it.copy(spellingOpen = vocabId, spellingStep = i) }
                val ref = seq[i].audio
                if (ref != null && ref.audioId !in _ui.value.unavailableAudio &&
                    player.play(ref, if (_ui.value.slow) PlayMode.SLOW else PlayMode.NORMAL)) {
                    withTimeoutOrNull(STEP_TIMEOUT_MS) {
                        player.state.first { s -> !(s is PlaybackState.Playing && s.audioId == ref.audioId) }
                    }
                }
                if (i != steps.last) delay(STEP_PAUSE_MS)
            }
            _ui.update { it.copy(spellingStep = null) }
        }
    }

    fun stopSpelling() {
        val reading = spellJob?.isActive == true || _ui.value.spellingStep != null
        cancelSpelling()
        if (reading) player.stop()
    }

    private fun cancelSpelling() {
        spellJob?.cancel()
        spellJob = null
        if (_ui.value.spellingStep != null) _ui.update { it.copy(spellingStep = null) }
    }

    private inline fun act(block: (StudySession) -> Unit) {
        val s = session ?: return
        cancelSpelling()
        player.stop()
        _ui.update { it.copy(spellingOpen = null) }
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
        cancelSpelling()
        player.stop()
    }

    companion object {
        const val REVIEW_BATCH = 20
        /** Pause between two đánh vần steps, like a teacher reading slowly. */
        const val STEP_PAUSE_MS = 600L
        /** Longest wait for one step's clip to end (a stuck player never blocks the sequence). */
        const val STEP_TIMEOUT_MS = 6_000L
    }
}
