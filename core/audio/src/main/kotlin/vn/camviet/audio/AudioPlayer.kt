package vn.camviet.audio

import kotlinx.coroutines.flow.StateFlow
import vn.camviet.domain.learning.AudioFile
import vn.camviet.domain.learning.AudioRef
import vn.camviet.domain.learning.Voice

/** Replay, slow (0.75×) and repeat (3×) of a pre-generated clip. */
enum class PlayMode(val speed: Float, val times: Int) {
    NORMAL(1f, 1),
    SLOW(0.75f, 1),
    REPEAT(1f, 3),
}

sealed interface PlaybackState {
    data object Idle : PlaybackState
    /** [voice] is the voice actually played (the other one when the chosen voice's file is missing). */
    data class Playing(val audioId: String, val mode: PlayMode, val voice: Voice = Voice.DEFAULT) : PlaybackState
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

/** Turns one recording into a local URI after the per-file integrity check; null = cannot play it. */
fun interface AudioSourceResolver {
    fun localUri(file: AudioFile): String?
}

/** The learner's voice if its file is playable, otherwise the other voice; null if neither is. */
fun AudioSourceResolver.pick(ref: AudioRef, preferred: Voice): Pair<AudioFile, String>? =
    ref.inOrder(preferred).firstNotNullOfOrNull { f -> localUri(f)?.let { f to it } }
