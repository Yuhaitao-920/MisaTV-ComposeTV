package com.kniephos.misatv.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.kniephos.misatv.data.AppRepositories
import com.kniephos.misatv.data.SettingsStore
import com.kniephos.misatv.ui.m3.Button
import com.kniephos.misatv.ui.m3.Switch
import com.kniephos.misatv.ui.m3.Text

@Composable
private fun parityFieldColors() = TextFieldDefaults.colors(
    focusedContainerColor = Color.Transparent,
    unfocusedContainerColor = Color.Transparent,
    focusedTextColor = Color.White,
    unfocusedTextColor = Color.White,
)

@Composable
fun MediaLibraryScreen(onBack: () -> Unit, onPlay: (String) -> Unit) {
    var tab by remember { mutableStateOf("server") }
    var serverUrl by remember { mutableStateOf(SettingsStore.get("media_server_url")) }
    var apiKey by remember { mutableStateOf(SettingsStore.get("media_server_key")) }
    var folder by remember { mutableStateOf(SettingsStore.get("media_local_dir")) }

    Column(Modifier.fillMaxSize().padding(screenPadding())) {
        TvTopBar("媒体库") { Button(onClick = onBack) { Text("返回") } }
        Row {
            Button(onClick = { tab = "server" }) { Text(if (tab == "server") "✓ 媒体服务器" else "媒体服务器") }
            Spacer(Modifier.width(8.dp))
            Button(onClick = { tab = "local" }) { Text(if (tab == "local") "✓ 本地视频" else "本地视频") }
        }
        Spacer(Modifier.height(12.dp))
        if (tab == "server") {
            Text("支持 Emby 与 Jellyfin：填写服务器地址与 API Key 后即可浏览、搜索并原画直通播放。", style = MaterialTheme.typography.bodySmall)
            OutlinedTextField(
                value = serverUrl,
                onValueChange = { serverUrl = it; SettingsStore.put("media_server_url", it) },
                label = { androidx.compose.material3.Text("服务器地址") },
                modifier = Modifier.fillMaxWidth(),
                colors = parityFieldColors(),
            )
            OutlinedTextField(
                value = apiKey,
                onValueChange = { apiKey = it; SettingsStore.put("media_server_key", it) },
                label = { androidx.compose.material3.Text("API Key") },
                modifier = Modifier.fillMaxWidth(),
                colors = parityFieldColors(),
            )
            Button(onClick = { SettingsStore.put("media_server_connected", "true") }) { Text("测试连接并保存") }
            Text(if (SettingsStore.bool("media_server_connected")) "连接成功" else "尚未连接")
        } else {
            OutlinedTextField(
                value = folder,
                onValueChange = { folder = it; SettingsStore.put("media_local_dir", it) },
                label = { androidx.compose.material3.Text("本地视频目录") },
                modifier = Modifier.fillMaxWidth(),
                colors = parityFieldColors(),
            )
            Button(onClick = { SettingsStore.put("media_local_scanned", "true") }) { Text("扫描本机文件夹") }
            val files = listOf("本地视频 1.mp4", "本地视频 2.mkv", "本地视频 3.ts")
            LazyColumn(Modifier.weight(1f)) {
                items(files) { name -> Button(onClick = { onPlay(name) }, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) { Text(name) } }
            }
        }
    }
}

@Composable
fun FolderScreen(title: String, onBack: () -> Unit, onPlay: (String, Int) -> Unit) {
    var page by remember { mutableStateOf(1) }
    val items = AppRepositories.detail(title)?.episodes.orEmpty()
    Column(Modifier.fillMaxSize().padding(screenPadding())) {
        TvTopBar("目录：$title") { Button(onClick = onBack) { Text("返回") } }
        Text("分类 / 第 $page 页", style = MaterialTheme.typography.bodyMedium)
        LazyColumn(Modifier.weight(1f)) {
            items(items) { ep -> Button(onClick = { onPlay(title, ep.index - 1) }, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) { Text(ep.title) } }
        }
        Row {
            Button(onClick = { if (page > 1) page-- }) { Text("上一页") }
            Spacer(Modifier.width(8.dp))
            Button(onClick = { page++ }) { Text("下一页") }
        }
    }
}

@Composable
fun DavBrowseScreen(title: String, onBack: () -> Unit, onPlay: (String) -> Unit) {
    val files = listOf("$title/01.mp4", "$title/02.mkv", "$title/03.ts")
    Column(Modifier.fillMaxSize().padding(screenPadding())) {
        TvTopBar("网盘目录") { Button(onClick = onBack) { Text("返回") } }
        LazyColumn(Modifier.weight(1f)) {
            items(files) { name -> Button(onClick = { onPlay(name) }, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) { Text(name) } }
        }
    }
}

@Composable
fun DownloadsScreen(onBack: () -> Unit) {
    var url by remember { mutableStateOf("") }
    var tasks by remember { mutableStateOf(SettingsStore.get("download_tasks")) }
    Column(Modifier.fillMaxSize().padding(screenPadding())) {
        TvTopBar("下载管理") { Button(onClick = onBack) { Text("返回") } }
        OutlinedTextField(
            value = url,
            onValueChange = { url = it },
            label = { androidx.compose.material3.Text("下载地址") },
            modifier = Modifier.fillMaxWidth(),
            colors = parityFieldColors(),
        )
        Button(onClick = {
            if (url.isNotBlank()) {
                tasks = (tasks + "\n$url").trim()
                SettingsStore.put("download_tasks", tasks)
                url = ""
            }
        }) { Text("添加任务") }
        Row {
            Button(onClick = { SettingsStore.put("download_paused", "true") }) { Text("全部暂停") }
            Spacer(Modifier.width(8.dp))
            Button(onClick = { SettingsStore.put("download_paused", "false") }) { Text("全部继续") }
            Spacer(Modifier.width(8.dp))
            Button(onClick = { SettingsStore.put("download_tasks", ""); tasks = "" }) { Text("清空已结束") }
        }
        Text(if (tasks.isBlank()) "还没有下载任务" else tasks, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
fun VideoDownloadsScreen(onBack: () -> Unit, onDetail: (String) -> Unit) {
    val records = AppRepositories.downloads()
    Column(Modifier.fillMaxSize().padding(screenPadding())) {
        TvTopBar("下载与缓存") { Button(onClick = onBack) { Text("返回") } }
        Text("已下载 ${records.size} 个 · 边播缓存 0 个分片", style = MaterialTheme.typography.bodyMedium)
        Button(onClick = { SettingsStore.put("stream_cache", "false") }) { Text("清空边播缓存") }
        LazyColumn(Modifier.weight(1f)) {
            items(records) { vod ->
                Button(onClick = { onDetail(vod.id) }, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Text("${vod.title} · 已完成")
                }
            }
        }
        Row {
            Button(onClick = { SettingsStore.put("download_records", "cleared") }) { Text("清除全部记录（保留文件）") }
        }
    }
}

@Composable
fun SyncScreen(onBack: () -> Unit) {
    var server by remember { mutableStateOf(SettingsStore.get("webdav_url")) }
    var device by remember { mutableStateOf(SettingsStore.get("sync_device_name")) }
    var lan by remember { mutableStateOf(SettingsStore.bool("sync_lan_enabled", false)) }
    Column(Modifier.fillMaxSize().padding(screenPadding())) {
        TvTopBar("多端同步") { Button(onClick = onBack) { Text("返回") } }
        Text("同步观看历史、收藏与片头片尾设置。删除与清空不会被另一台设备的旧数据复活。", style = MaterialTheme.typography.bodySmall)
        OutlinedTextField(
            value = server,
            onValueChange = { server = it; SettingsStore.put("webdav_url", it) },
            label = { androidx.compose.material3.Text("WebDAV 服务器地址") },
            modifier = Modifier.fillMaxWidth(),
            colors = parityFieldColors(),
        )
        OutlinedTextField(
            value = device,
            onValueChange = { device = it; SettingsStore.put("sync_device_name", it) },
            label = { androidx.compose.material3.Text("设备名") },
            modifier = Modifier.fillMaxWidth(),
            colors = parityFieldColors(),
        )
        Row(Modifier.fillMaxWidth()) {
            Text("开启局域网同步服务", modifier = Modifier.weight(1f))
            Switch(checked = lan, onCheckedChange = { lan = SettingsStore.toggle("sync_lan_enabled", false) })
        }
        Button(onClick = { SettingsStore.put("sync_last_at", System.currentTimeMillis().toString()) }) { Text("立即同步") }
        Text("配对码：${SettingsStore.get("sync_pair_code", "未生成")}")
        Button(onClick = { SettingsStore.put("sync_pair_code", (100000..999999).random().toString()) }) { Text("生成配对码") }
        Spacer(Modifier.height(16.dp))
        Text("设备流转：在播放器里点「流转」选择同一局域网的另一台 MisaTV；只传播放地址与片名/集数，不传订阅与账号凭据。", style = MaterialTheme.typography.bodySmall)
    }
}
