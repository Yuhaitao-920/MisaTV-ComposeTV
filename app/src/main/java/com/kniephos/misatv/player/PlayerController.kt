package com.kniephos.misatv.player

import android.content.Context
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class PlayerController(context: Context) {
    val player: ExoPlayer = ExoPlayer.Builder(context.applicationContext).build()
    private val _playing = MutableStateFlow(false)
    val playing: StateFlow<Boolean> = _playing
    private val _position = MutableStateFlow(0L)
    val position: StateFlow<Long> = _position
    private val _duration = MutableStateFlow(0L)
    val duration: StateFlow<Long> = _duration

    init {
        player.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _playing.value = isPlaying
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                _duration.value = player.duration.coerceAtLeast(0L)
            }
        })
    }

    fun play(url: String, title: String = "播放") {
        player.setMediaItem(MediaItem.fromUri(url))
        player.playWhenReady = true
        player.prepare()
    }

    fun toggle() {
        if (player.isPlaying) player.pause() else player.play()
    }

    fun seek(ms: Long) {
        player.seekTo(ms.coerceIn(0L, _duration.value))
    }

    fun skip(deltaMs: Long) {
        seek(player.currentPosition + deltaMs)
    }

    fun refreshPosition() {
        _position.value = player.currentPosition
        _duration.value = player.duration.coerceAtLeast(0L)
    }

    fun release() {
        player.release()
    }
}
