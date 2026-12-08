package com.kniephos.misatv.player

import android.content.Context
import android.net.Uri
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionParameters
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import com.kniephos.misatv.util.AppLog
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class PlayerController(
    context: Context,
    userAgent: String,
    requestHeaders: Map<String, String> = emptyMap(),
) {
    private val appContext = context.applicationContext

    val player: ExoPlayer = run {
        val dataSource = DefaultHttpDataSource.Factory()
            .setUserAgent(userAgent)
            .setDefaultRequestProperties(requestHeaders)
            .setConnectTimeoutMs(20_000)
            .setReadTimeoutMs(30_000)
        ExoPlayer.Builder(appContext)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSource))
            .setRenderersFactory(DefaultRenderersFactory(appContext))
            .setSeekBackIncrementMs(10_000)
            .setSeekForwardIncrementMs(10_000)
            .build()
    }

    private val _playing = MutableStateFlow(false)
    val playing: StateFlow<Boolean> = _playing
    private val _position = MutableStateFlow(0L)
    val position: StateFlow<Long> = _position
    private val _duration = MutableStateFlow(0L)
    val duration: StateFlow<Long> = _duration
    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error
    private val _speed = MutableStateFlow(1.0f)
    val speed: StateFlow<Float> = _speed
    private val _subtitleEnabled = MutableStateFlow(true)
    val subtitleEnabled: StateFlow<Boolean> = _subtitleEnabled

    var currentUrl: String = ""
        private set
    var currentTitle: String = ""
        private set

    init {
        player.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) { _playing.value = isPlaying }
            override fun onPlaybackStateChanged(playbackState: Int) {
                _duration.value = player.duration.coerceAtLeast(0L)
            }
            override fun onPlayerError(playbackError: androidx.media3.common.PlaybackException) {
                _error.value = playbackError.message ?: "播放失败"
                AppLog.e("PlayerController", "播放失败：${currentUrl.ifBlank { "(空地址)" }} · ${_error.value}", playbackError)
            }
        })
    }

    fun play(url: String, title: String = "播放", subtitleUrl: String? = null, resumeMs: Long = 0L) {
        currentUrl = url
        currentTitle = title
        _error.value = null
        val builder = MediaItem.Builder().setUri(url).setMediaMetadata(
            androidx.media3.common.MediaMetadata.Builder().setTitle(title).build()
        )
        if (!subtitleUrl.isNullOrBlank()) {
            builder.setSubtitleConfigurations(
                listOf(
                    MediaItem.SubtitleConfiguration.Builder(Uri.parse(subtitleUrl))
                        .setMimeType(MimeTypes.APPLICATION_SUBRIP)
                        .setLanguage("zh")
                        .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
                        .build(),
                )
            )
        }
        player.setMediaItem(builder.build())
        player.playWhenReady = true
        player.prepare()
        if (resumeMs > 30_000) player.seekTo(resumeMs)
    }

    fun retry() {
        if (currentUrl.isNotBlank()) play(currentUrl, currentTitle, resumeMs = 0L)
    }

    fun toggle() {
        if (player.isPlaying) player.pause() else player.play()
    }

    fun seek(ms: Long) {
        player.seekTo(ms.coerceAtLeast(0L))
    }

    fun skip(deltaMs: Long) = seek(player.currentPosition + deltaMs)

    fun setSpeed(value: Float) {
        val next = value.coerceIn(0.25f, 4f)
        _speed.value = next
        player.playbackParameters = PlaybackParameters(next)
    }

    fun setSubtitleEnabled(enabled: Boolean) {
        _subtitleEnabled.value = enabled
        player.trackSelectionParameters = TrackSelectionParameters.Builder(appContext)
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, !enabled)
            .build()
    }

    /** 优选指定语言的音轨（如 chi / zho / eng） */
    fun preferAudioLanguage(language: String) {
        player.trackSelectionParameters = TrackSelectionParameters.Builder(appContext)
            .setPreferredAudioLanguage(language)
            .build()
    }

    fun audioLanguages(): List<String> = player.currentTracks.groups
        .filter { it.type == C.TRACK_TYPE_AUDIO }
        .flatMap { group -> (0 until group.length).mapNotNull { group.getTrackFormat(it).language } }
        .distinct()

    fun subtitleLanguages(): List<String> = player.currentTracks.groups
        .filter { it.type == C.TRACK_TYPE_TEXT }
        .flatMap { group -> (0 until group.length).mapNotNull { group.getTrackFormat(it).language } }
        .distinct()

    fun refreshPosition() {
        _position.value = player.currentPosition
        _duration.value = player.duration.coerceAtLeast(0L)
    }

    fun release() {
        runCatching { player.stop() }
        player.release()
    }
}
