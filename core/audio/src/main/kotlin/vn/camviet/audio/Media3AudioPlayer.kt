package vn.camviet.audio

import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import vn.camviet.domain.learning.AudioRef
import vn.camviet.domain.learning.Voice

/**
 * Media3 ExoPlayer for Ogg/Opus clips from asset packs. Must be used on the main thread.
 * Slow mode keeps the pitch (Media3 time stretching). Repeat queues the clip N times.
 */
class Media3AudioPlayer(
    context: Context,
    private val resolver: AudioSourceResolver,
    /** Voice chosen in Settings, read at every play. */
    private val voice: () -> Voice = { Voice.DEFAULT },
) : AudioPlayer {
    private val appContext = context.applicationContext
    private val _state = MutableStateFlow<PlaybackState>(PlaybackState.Idle)
    override val state: StateFlow<PlaybackState> = _state
    private var player: ExoPlayer? = null

    private fun player(): ExoPlayer = player ?: ExoPlayer.Builder(appContext)
        .setLooper(Looper.getMainLooper())
        .setAudioAttributes(
            AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_SPEECH).build(),
            /* handleAudioFocus = */ true,
        )
        .setHandleAudioBecomingNoisy(true)
        .build()
        .also { p ->
            p.addListener(object : Player.Listener {
                override fun onPlaybackStateChanged(playbackState: Int) {
                    if (playbackState == Player.STATE_ENDED) _state.value = PlaybackState.Idle
                }

                override fun onPlayerError(error: PlaybackException) {
                    val cur = _state.value
                    _state.value = if (cur is PlaybackState.Playing) PlaybackState.Unavailable(cur.audioId) else PlaybackState.Idle
                }
            })
            player = p
        }

    override fun play(ref: AudioRef, mode: PlayMode): Boolean {
        check(Looper.myLooper() == Looper.getMainLooper()) { "play() on main thread" }
        val picked = resolver.pick(ref, voice())
        if (picked == null) {
            stop()
            _state.value = PlaybackState.Unavailable(ref.audioId)
            return false
        }
        val p = player()
        val (file, uri) = picked
        val item = MediaItem.Builder().setUri(uri).setMediaId(ref.audioId).build()
        p.stop()
        p.setMediaItems(List(mode.times) { item })
        p.playbackParameters = PlaybackParameters(mode.speed)
        p.prepare()
        p.play()
        _state.value = PlaybackState.Playing(ref.audioId, mode, file.voice)
        return true
    }

    override fun stop() {
        player?.stop()
        _state.value = PlaybackState.Idle
    }

    override fun release() {
        val p = player ?: return
        player = null
        if (Looper.myLooper() == Looper.getMainLooper()) p.release() else Handler(Looper.getMainLooper()).post { p.release() }
        _state.value = PlaybackState.Idle
    }
}
