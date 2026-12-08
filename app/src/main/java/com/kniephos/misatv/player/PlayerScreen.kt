package com.kniephos.misatv.player

import android.app.Activity
import android.content.pm.ActivityInfo
import android.graphics.Color
import android.view.KeyEvent
import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.ui.PlayerView
import com.kniephos.misatv.ui.m3.Button
import com.kniephos.misatv.ui.m3.Text
import com.kniephos.misatv.data.HttpClient
import com.kniephos.misatv.data.SettingsStore
import com.kniephos.misatv.data.SiteRepository
import com.kniephos.misatv.ui.isPhone
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private fun requestOrientation(context: android.content.Context, landscape: Boolean) {
    (context as? Activity)?.requestedOrientation = if (landscape) {
        ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
    } else {
        ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
    }
}

private fun formatTime(ms: Long): String {
    val total = ms / 1000
    val h = total / 3600
    val m = (total % 3600) / 60
    val s = total % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlayerScreen(
    url: String,
    title: String,
    vodId: String? = null,
    episode: Int = 0,
    subtitleUrl: String? = null,
    danmakuUrl: String? = null,
    onBack: () -> Unit,
    onPrevious: () -> Unit = {},
    onNext: () -> Unit = {},
    onEpisodes: () -> Unit = {},
    onSource: () -> Unit = {},
    onDownloads: () -> Unit = {},
    onDetail: () -> Unit = {},
    onCast: () -> Unit = {},
) {
    val context = LocalContext.current
    val ua = SettingsStore.get("player_user_agent", HttpClient.DEFAULT_UA)
    val referer = SettingsStore.get("player_referer")
    val headers = remember(referer) { if (referer.isBlank()) emptyMap() else mapOf("Referer" to referer) }
    val controller = remember { PlayerController(context, ua, headers) }

    var danmaku by remember { mutableStateOf(emptyList<Danmaku>()) }
    var danmakuOn by remember { mutableStateOf(SettingsStore.bool("danmaku_enabled", true)) }
    var controlsVisible by remember { mutableStateOf(true) }
    var status by remember { mutableStateOf("") }
    var line by remember { mutableStateOf(SettingsStore.get("play_line", "默认线路")) }
    var sleepUntil by remember { mutableStateOf(0L) }
    var scaleMode by remember { mutableStateOf(SettingsStore.get("player_scale", "适应")) }
    val speed by controller.speed.collectAsState()
    val error by controller.error.collectAsState()
    val subtitleOn by controller.subtitleEnabled.collectAsState()
    val position by controller.position.collectAsState()
    val duration by controller.duration.collectAsState()

    val resume = remember(vodId, episode) {
        if (vodId.isNullOrBlank()) 0L else SiteRepository.progressFor(vodId)
            ?.takeIf { it.episode == episode }?.position ?: 0L
    }

    DisposableEffect(controller) {
        onDispose {
            if (!vodId.isNullOrBlank() && SettingsStore.bool("save_progress", true)) {
                SiteRepository.saveProgress(vodId, episode, controller.player.currentPosition, controller.player.duration)
            }
            controller.release()
        }
    }

    LaunchedEffect(url, vodId, episode) {
        val actualUrl = url.ifBlank {
            if (!vodId.isNullOrBlank()) SiteRepository.playUrl(vodId, episode).orEmpty() else ""
        }
        if (actualUrl.isNotBlank()) {
            controller.play(actualUrl, title, subtitleUrl.orEmpty().ifBlank { SettingsStore.get("default_subtitle") }, resume)
        }
    }

    LaunchedEffect(controller) {
        while (isActive) {
            controller.refreshPosition()
            if (sleepUntil > 0 && System.currentTimeMillis() >= sleepUntil) {
                controller.player.pause()
                sleepUntil = 0
                status = "睡眠定时器已到点，播放已暂停"
            }
            delay(400)
        }
    }

    LaunchedEffect(danmakuUrl) {
        val target = danmakuUrl.orEmpty().ifBlank { SettingsStore.get("default_danmaku") }
        if (target.isNotBlank()) danmaku = DanmakuRepository.load(target)
    }

    LaunchedEffect(controller.playing.value) {
        if (controller.playing.value) {
            delay(6000)
            controlsVisible = false
        }
    }

    BackHandler { onBack() }

    Box(
        Modifier
            .fillMaxSize()
            .background(ComposeColor.Black)
            .onKeyEvent { event ->
                when (event.nativeKeyEvent.keyCode) {
                    KeyEvent.KEYCODE_DPAD_LEFT -> { controller.skip(-10_000); true }
                    KeyEvent.KEYCODE_DPAD_RIGHT -> { controller.skip(10_000); true }
                    KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> { controller.toggle(); true }
                    KeyEvent.KEYCODE_MEDIA_FAST_FORWARD -> { controller.skip(30_000); true }
                    KeyEvent.KEYCODE_MEDIA_REWIND -> { controller.skip(-30_000); true }
                    else -> { controlsVisible = true; false }
                }
            },
    ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT,
                    )
                    player = controller.player
                    useController = false
                    setBackgroundColor(Color.BLACK)
                }
            },
            modifier = Modifier.fillMaxSize().clickable { controlsVisible = !controlsVisible },
        )

        DanmakuOverlay(danmaku, position, danmakuOn, Modifier.fillMaxSize())

        if (controlsVisible || !controller.playing.value || error != null) {
            Column(
                Modifier
                    .align(Alignment.TopStart)
                    .fillMaxWidth()
                    .background(ComposeColor(0x99000000))
                    .padding(if (isPhone()) 12.dp else 24.dp),
            ) {
                Text(title, style = androidx.compose.material3.MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { if (duration > 0) (position.toFloat() / duration).coerceIn(0f, 1f) else 0f },
                    modifier = Modifier.fillMaxWidth().height(6.dp),
                )
                Spacer(Modifier.height(4.dp))
                Text("${formatTime(position)} / ${formatTime(duration)}   ${speed}x · $line", style = androidx.compose.material3.MaterialTheme.typography.bodySmall)
                if (status.isNotBlank()) {
                    Text(status, style = androidx.compose.material3.MaterialTheme.typography.bodySmall)
                }
            }

            if (error != null) {
                Column(
                    Modifier.align(Alignment.Center).background(ComposeColor(0xCC000000)).padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("播放失败：$error")
                    Spacer(Modifier.height(16.dp))
                    Button(onClick = { controller.retry() }) { Text("重试") }
                }
            }

            FlowRow(
                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                    .padding(horizontal = if (isPhone()) 8.dp else 12.dp, vertical = 12.dp),
                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
            ) {
                Button(onClick = { controller.skip(-10_000) }) { Text("⏪ 10秒") }
                Button(onClick = { controller.toggle() }) { Text(if (controller.playing.value) "⏸ 暂停" else "▶ 播放") }
                Button(onClick = { controller.skip(10_000) }) { Text("10秒 ⏩") }
                Button(onClick = {
                    val speeds = listOf(1.0f, 1.25f, 1.5f, 2.0f, 0.75f)
                    controller.setSpeed(speeds[(speeds.indexOf(speed) + 1) % speeds.size])
                }) { Text("倍速 ${speed}x") }
                Button(onClick = {
                    danmakuOn = !danmakuOn
                    SettingsStore.put("danmaku_enabled", danmakuOn.toString())
                }) { Text(if (danmakuOn) "弹幕开" else "弹幕关") }
                Button(onClick = { controller.setSubtitleEnabled(!subtitleOn) }) {
                    Text(if (subtitleOn) "字幕开" else "字幕关")
                }
                Button(onClick = {
                    val langs = controller.audioLanguages()
                    if (langs.isNotEmpty()) {
                        val current = langs.indexOf(SettingsStore.get("audio_lang"))
                        val next = langs[(current + 1) % langs.size]
                        SettingsStore.put("audio_lang", next)
                        controller.preferAudioLanguage(next)
                    }
                }) { Text("音轨") }
                Button(onClick = onPrevious) { Text("上一集") }
                Button(onClick = onNext) { Text("下一集") }
                Button(onClick = onEpisodes) { Text("选集") }
                Button(onClick = {
                    val lines = listOf("默认线路", "线路2", "线路3")
                    line = lines[(lines.indexOf(line) + 1) % lines.size]
                    SettingsStore.put("play_line", line)
                    status = "已切换到线路「$line」"
                }) { Text("线路") }
                Button(onClick = onSource) { Text("换源") }
                Button(onClick = {
                    val minutes = when {
                        sleepUntil == 0L -> 15
                        sleepUntil - System.currentTimeMillis() <= 15 * 60_000 -> 30
                        sleepUntil - System.currentTimeMillis() <= 30 * 60_000 -> 60
                        else -> 0
                    }
                    sleepUntil = if (minutes == 0) 0L else System.currentTimeMillis() + minutes * 60_000L
                    status = if (minutes == 0) "已关闭睡眠定时" else "$minutes 分钟后自动暂停"
                }) { Text(if (sleepUntil == 0L) "睡眠定时" else "定时 ${(sleepUntil - System.currentTimeMillis()) / 60000}分") }
                Button(onClick = {
                    SettingsStore.put("skip_intro_${vodId.orEmpty()}", (position / 1000).toString())
                    status = "已设置片头 ${formatTime(position)}"
                }) { Text("跳过片头") }
                Button(onClick = {
                    val remain = (duration - position).coerceAtLeast(0) / 1000
                    SettingsStore.put("skip_outro_${vodId.orEmpty()}", remain.toString())
                    status = "已设置片尾 ${remain}s"
                }) { Text("跳过片尾") }
                Button(onClick = {
                    val modes = listOf("适应", "填充", "拉伸")
                    scaleMode = modes[(modes.indexOf(scaleMode) + 1) % modes.size]
                    SettingsStore.put("player_scale", scaleMode)
                    status = "画面比例：$scaleMode"
                }) { Text("画面 $scaleMode") }
                Button(onClick = { requestOrientation(context, true); status = "横屏全屏" }) { Text("横屏全屏") }
                Button(onClick = { requestOrientation(context, false); status = "竖屏全屏" }) { Text("竖屏全屏") }
                Button(onClick = onDownloads) { Text("下载") }
                Button(onClick = onDetail) { Text("详情") }
                Button(onClick = onCast) { Text("流转") }
                Button(onClick = onBack) { Text("返回") }
            }
        }
    }
}
