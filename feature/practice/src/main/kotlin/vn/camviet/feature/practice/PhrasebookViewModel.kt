package vn.camviet.feature.practice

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
import vn.camviet.domain.practice.Phrasebook
import vn.camviet.domain.practice.PracticeRepository

data class PhrasebookUi(
    val loading: Boolean = true,
    val situations: List<Phrasebook.Situation> = emptyList(),
    /** audio_id → clip; phrases whose clip is missing show text only. */
    val audio: Map<String, AudioRef> = emptyMap(),
    val openId: String? = null,
    val playingAudioId: String? = null,
    val khmerDraft: Boolean = true,
    val error: String? = null,
) {
    val open: Phrasebook.Situation? get() = situations.firstOrNull { it.id == openId }
}

/** Situational phrasebook ("Câu giao tiếp"), read from the bundled file; clips from pack_core. */
class PhrasebookViewModel(
    private val repo: PracticeRepository,
    private val player: AudioPlayer,
    private val load: suspend () -> Phrasebook,
) : ViewModel() {
    private val _ui = MutableStateFlow(PhrasebookUi())
    val ui: StateFlow<PhrasebookUi> = _ui.asStateFlow()

    init {
        viewModelScope.launch {
            runCatching {
                val book = load()
                val track = repo.contextTrack()
                // Student / worker learners see the phrases of their track plus the common ones.
                val situations = book.situations.map { s ->
                    s.copy(phrases = s.phrases.filter { track == "all" || it.contextTrack == "all" || it.contextTrack == track })
                }.filter { it.phrases.isNotEmpty() }
                val audio = repo.audio(situations.flatMap { s -> s.phrases.mapNotNull { it.audio } }.toSet())
                PhrasebookUi(false, situations, audio, khmerDraft = book.review.km != "approved")
            }.onSuccess { u -> _ui.value = u }
                .onFailure { e -> _ui.update { it.copy(loading = false, error = e.message ?: e::class.simpleName) } }
        }
        viewModelScope.launch {
            player.state.collect { s -> _ui.update { it.copy(playingAudioId = (s as? PlaybackState.Playing)?.audioId) } }
        }
    }

    fun openSituation(id: String) {
        player.stop()
        _ui.update { it.copy(openId = id) }
        viewModelScope.launch { runCatching { repo.markSituationOpened(id) } }
    }

    fun close() {
        player.stop()
        _ui.update { it.copy(openId = null) }
    }

    fun play(ref: AudioRef, slow: Boolean = false) {
        player.play(ref, if (slow) PlayMode.SLOW else PlayMode.NORMAL)
    }

    override fun onCleared() = player.stop()
}
