package vn.camviet.feature.practice

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import vn.camviet.audio.AudioPlayer
import vn.camviet.audio.PlayMode
import vn.camviet.audio.PlaybackState
import vn.camviet.domain.learning.AudioRef
import vn.camviet.domain.practice.Badge
import vn.camviet.domain.practice.ListenDialogue
import vn.camviet.domain.practice.ListenMode
import vn.camviet.domain.practice.ListenQuestion
import vn.camviet.domain.practice.ListeningDrill
import vn.camviet.domain.practice.ListeningPool
import vn.camviet.domain.practice.ListeningSession
import vn.camviet.domain.practice.PracticeRepository
import kotlin.random.Random

/** Where the learner is inside "Luyện nghe". */
sealed interface ListenScreen {
    data object Hub : ListenScreen
    data class Drill(
        val mode: ListenMode,
        val question: ListenQuestion,
        val index: Int,
        val total: Int,
        /** Null until answered. */
        val response: String? = null,
        val correct: Boolean? = null,
        /** The learner pressed Play on this question; answers open only after that (no auto-play). */
        val listened: Boolean = false,
    ) : ListenScreen
    data class Result(val mode: ListenMode, val correct: Int, val total: Int, val newBadges: List<Badge> = emptyList(), val saved: Boolean = false) : ListenScreen
    data class Dialogue(val dialogue: ListenDialogue, val showText: Boolean = true, val autoPlaying: Boolean = false) : ListenScreen
}

data class ListeningUi(
    val loading: Boolean = true,
    val pool: ListeningPool? = null,
    val screen: ListenScreen = ListenScreen.Hub,
    val playingAudioId: String? = null,
    val unavailableAudio: Set<String> = emptySet(),
    val error: String? = null,
) {
    val wordCount: Int get() = pool?.items?.count { it.kind == vn.camviet.domain.practice.ListenItem.Kind.WORD } ?: 0
    val sentenceCount: Int get() = pool?.items?.count { it.kind == vn.camviet.domain.practice.ListenItem.Kind.SENTENCE } ?: 0
}

/**
 * Listening practice on pre-recorded clips only (no network, no ads). A drill is 10 questions;
 * the finished drill is saved as a study event so it counts for the streak and the badges.
 */
class ListeningViewModel(
    private val repo: PracticeRepository,
    private val player: AudioPlayer,
    private val clock: () -> Long = System::currentTimeMillis,
    private val random: Random = Random.Default,
) : ViewModel() {
    private val _ui = MutableStateFlow(ListeningUi())
    val ui: StateFlow<ListeningUi> = _ui.asStateFlow()
    private var session: ListeningSession? = null
    private var dialogueJob: Job? = null

    init {
        viewModelScope.launch {
            runCatching { repo.listeningPool() }
                .onSuccess { p -> _ui.update { it.copy(loading = false, pool = p) } }
                .onFailure { e -> _ui.update { it.copy(loading = false, error = e.message ?: e::class.simpleName) } }
        }
        viewModelScope.launch {
            player.state.collect { s ->
                _ui.update {
                    it.copy(
                        playingAudioId = (s as? PlaybackState.Playing)?.audioId,
                        unavailableAudio = if (s is PlaybackState.Unavailable) it.unavailableAudio + s.audioId else it.unavailableAudio,
                    )
                }
            }
        }
    }

    fun canStart(mode: ListenMode): Boolean = when (mode) {
        ListenMode.WORDS -> _ui.value.wordCount >= 4
        ListenMode.SENTENCES -> _ui.value.sentenceCount >= 3
        ListenMode.MIXED -> _ui.value.wordCount >= 4 && _ui.value.sentenceCount >= 3
    }

    fun start(mode: ListenMode) {
        val pool = _ui.value.pool ?: return
        val qs = ListeningDrill(random).build(pool.items, mode)
        if (qs.isEmpty()) return
        stopAudio()
        session = ListeningSession(qs)
        publish(mode)
    }

    fun answer(response: String) {
        val s = session ?: return
        val d = _ui.value.screen as? ListenScreen.Drill ?: return
        if (d.response != null) return
        if (!d.listened && d.question.item.audio.audioId !in _ui.value.unavailableAudio) return
        val ok = s.answer(response) ?: return
        _ui.update { it.copy(screen = d.copy(response = response, correct = ok)) }
        // Hearing the clip again right after the answer ties the sound to the text.
        play(d.question.item.audio)
    }

    fun next() {
        val s = session ?: return
        val d = _ui.value.screen as? ListenScreen.Drill ?: return
        stopAudio()
        s.next()
        publish(d.mode)
    }

    private fun publish(mode: ListenMode) {
        val s = session ?: return
        val q = s.current
        if (q != null) {
            _ui.update { it.copy(screen = ListenScreen.Drill(mode, q, s.index, s.questions.size)) }
            return
        }
        val result = ListenScreen.Result(mode, s.correct, s.questions.size)
        _ui.update { it.copy(screen = result) }
        viewModelScope.launch {
            val now = clock()
            val badges = runCatching {
                repo.recordListening(s.questions.size, s.correct, now)
                repo.refreshBadges(now).newlyEarned
            }.getOrDefault(emptyList())
            _ui.update { ui -> if (ui.screen == result) ui.copy(screen = result.copy(newBadges = badges, saved = true)) else ui }
        }
        session = null
    }

    fun backToHub() {
        stopAudio()
        session = null
        _ui.update { it.copy(screen = ListenScreen.Hub) }
    }

    // ------------------------------------------------------------ dialogues

    fun openDialogue(d: ListenDialogue) {
        stopAudio()
        _ui.update { it.copy(screen = ListenScreen.Dialogue(d)) }
    }

    fun toggleText() = _ui.update { ui ->
        val d = ui.screen as? ListenScreen.Dialogue ?: return@update ui
        ui.copy(screen = d.copy(showText = !d.showText))
    }

    /** Plays every line in turn, with a short pause between speakers; tapping again stops. */
    fun playWholeDialogue() {
        val d = _ui.value.screen as? ListenScreen.Dialogue ?: return
        if (d.autoPlaying) { stopAudio(); return }
        stopAudio()
        setAutoPlaying(true)
        dialogueJob = viewModelScope.launch {
            for (line in d.dialogue.lines) {
                val ref = line.audio ?: continue
                if (!player.play(ref, PlayMode.NORMAL)) continue
                val maxMs = (ref.files.maxOf { it.durationMs } + 4_000).toLong()
                withTimeoutOrNull(maxMs) { player.state.first { it !is PlaybackState.Playing || it.audioId != ref.audioId } }
                delay(LINE_PAUSE_MS)
            }
            setAutoPlaying(false)
        }
    }

    private fun setAutoPlaying(on: Boolean) = _ui.update { ui ->
        val d = ui.screen as? ListenScreen.Dialogue ?: return@update ui
        ui.copy(screen = d.copy(autoPlaying = on))
    }

    // ------------------------------------------------------------ audio

    fun play(ref: AudioRef, slow: Boolean = false) {
        dialogueJob?.cancel(); dialogueJob = null
        setAutoPlaying(false)
        player.play(ref, if (slow) PlayMode.SLOW else PlayMode.NORMAL)
        _ui.update { ui ->
            val d = ui.screen as? ListenScreen.Drill
            if (d != null && !d.listened && d.question.item.audio.audioId == ref.audioId) ui.copy(screen = d.copy(listened = true)) else ui
        }
    }

    fun stopAudio() {
        dialogueJob?.cancel(); dialogueJob = null
        setAutoPlaying(false)
        player.stop()
    }

    override fun onCleared() {
        dialogueJob?.cancel()
        player.stop()
    }

    companion object {
        const val LINE_PAUSE_MS = 600L
    }
}
