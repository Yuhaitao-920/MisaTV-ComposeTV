package com.kniephos.misatv.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Button
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Switch
import androidx.tv.material3.Text
import com.kniephos.misatv.data.AppRepositories
import com.kniephos.misatv.data.SettingsStore
import com.kniephos.misatv.spider.SpiderManager

private val groups = listOf(
    "appearance" to "外观", "playback" to "播放", "content" to "内容", "data" to "数据",
    "features" to "功能", "subtitle" to "字幕", "picture" to "画面", "network" to "网络",
    "drive" to "网盘", "spider" to "蜘蛛", "about" to "关于",
)

@Composable
fun SettingsScreen(onGroup: (String) -> Unit, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(48.dp).verticalScroll(rememberScrollState())) {
        TvTopBar("设置")
        groups.chunked(3).forEach { row ->
            Row(modifier = Modifier.padding(vertical = 8.dp)) {
                row.forEach { (key, label) ->
                    Button(onClick = {
                        if (key == "drive" || key == "spider" || key == "about") onGroup(key)
                        else onGroup("group/$key")
                    }, modifier = Modifier.width(220.dp).padding(end = 8.dp)) { Text(label) }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
        Button(onClick = onBack) { Text("返回") }
    }
}

@Composable
fun SettingsGroupScreen(group: String, onBack: () -> Unit) {
    val label = groups.firstOrNull { it.first == group.removePrefix("group/") }?.second ?: "设置"
    var enabled by remember { mutableStateOf(SettingsStore.bool("settings_$group", true)) }
    var quality by remember { mutableStateOf(SettingsStore.get("quality_$group", "自动")) }
    Column(Modifier.fillMaxSize().padding(48.dp).verticalScroll(rememberScrollState())) {
        TvTopBar("$label 设置")
        Row {
            Text("启用该功能", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.width(24.dp))
            Switch(checked = enabled, onCheckedChange = {
                enabled = SettingsStore.toggle("settings_$group", true)
            })
        }
        Spacer(Modifier.height(16.dp))
        Row {
            listOf("自动", "高清", "流畅").forEach { q ->
                Button(onClick = { quality = q; SettingsStore.put("quality_$group", q) }, modifier = Modifier.padding(end = 8.dp)) {
                    Text(if (quality == q) "✓ $q" else q)
                }
            }
        }
        Spacer(Modifier.height(24.dp))
        Button(onClick = onBack) { Text("返回") }
    }
}

@Composable
fun DriveScreen(onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(48.dp)) {
        TvTopBar("网盘账户")
        listOf("夸克网盘", "百度网盘", "阿里云盘", "天翼云盘").forEach { name ->
            Button(onClick = { SettingsStore.put("drive_$name", "connected") }, modifier = Modifier.padding(vertical = 6.dp)) {
                Text(if (SettingsStore.get("drive_$name").isEmpty()) "扫码登录：$name" else "已连接：$name")
            }
        }
        Spacer(Modifier.height(16.dp))
        Button(onClick = onBack) { Text("返回") }
    }
}

@Composable
fun SpiderScreen(onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(48.dp)) {
        TvTopBar("蜘蛛引擎")
        SpiderManager.engines.forEach { engine ->
            Button(onClick = { SettingsStore.put("spider_${engine.name}", "enabled") }, modifier = Modifier.padding(vertical = 6.dp)) {
                Text(engine.name)
            }
        }
        Spacer(Modifier.height(16.dp))
        Button(onClick = onBack) { Text("返回") }
    }
}

@Composable
fun AboutScreen(onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(48.dp)) {
        TvTopBar("关于")
        Text(text = "MisaTV Compose TV 原生重写版", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        Text(text = "架构：Kotlin + Jetpack Compose TV + Media3 ExoPlayer")
        Spacer(Modifier.height(16.dp))
        Button(onClick = onBack) { Text("返回") }
    }
}
