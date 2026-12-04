package vn.camviet.audio

import kotlinx.coroutines.flow.StateFlow
import vn.camviet.domain.learning.AudioRef

/** Replay, slow (0.75×) and repeat (3×) of a pre-generated clip. */
enum class PlayMode(val speed: Float, val times: Int) {
    NORMAL(1f, 1),
    SLOW(0.75f, 1),
    REPEAT(1f, 3),
}

sealed interface PlaybackState {
    data object Idle : PlaybackState
    data class Playing(val audioId: String, val mode: PlayMode) : PlaybackState
    /** File missing or corrupt: the screen shows text only (TECH_DESIGN_PHASE1 §3.5). */
    data class Unavailable(val audioId: String) : PlaybackState
}

interface AudioPlayer {
    val state: StateFlow<PlaybackState>

    /** Returns false (and state Unavailable) if the clip cannot be played offline. */
    fun play(ref: AudioRef, mode: PlayMode = PlayMode.NORMAL): Boolean
    fun stop()
    fun release()
}

/** Turns an [AudioRef] into a local URI after the per-file integrity check; null = do not play. */
fun interface AudioSourceResolver {
    fun localUri(ref: AudioRef): String?
}
