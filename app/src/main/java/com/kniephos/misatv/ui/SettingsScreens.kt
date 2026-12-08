package com.kniephos.misatv.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.kniephos.misatv.ui.m3.Button
import androidx.compose.material3.MaterialTheme
import com.kniephos.misatv.ui.m3.Switch
import com.kniephos.misatv.ui.m3.Text
import com.kniephos.misatv.data.AppRepositories
import com.kniephos.misatv.data.ConfigRepository
import com.kniephos.misatv.data.DriveRepository
import com.kniephos.misatv.data.HttpClient
import com.kniephos.misatv.data.SettingsStore
import com.kniephos.misatv.data.SiteRepository
import com.kniephos.misatv.spider.SpiderManager
import com.kniephos.misatv.util.AppLog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val groups = listOf(
    "profile" to "订阅配置", "site" to "站点订阅", "kazumi" to "Kazumi 规则", "live" to "直播源",
    "appearance" to "外观", "playback" to "播放行为", "buffer" to "缓冲与缓存", "picture" to "画面与播放器",
    "download" to "下载与网盘", "syncmedia" to "协同与媒体", "network" to "网络",
    "subtitle" to "字幕与弹幕", "runtime" to "运行时组件", "data" to "数据",
    "health" to "源健康", "audit" to "源审计", "drive" to "网盘账户", "spider" to "蜘蛛",
    "features" to "功能", "content" to "内容过滤", "logs" to "运行日志", "about" to "关于",
)

@Composable
private fun fieldColors() = TextFieldDefaults.colors(
    focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent,
    focusedTextColor = Color.White, unfocusedTextColor = Color.White,
)

private fun copyText(context: Context, label: String, text: String): String = runCatching {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
    "已复制$label：${text.length} 字符"
}.getOrElse { "复制失败：${it.message ?: "未知错误"}" }

@Composable
private fun SettingSwitch(label: String, key: String, default: Boolean = false) {
    var checked by remember(key) { mutableStateOf(SettingsStore.bool(key, default)) }
    Row(Modifier.padding(vertical = 8.dp)) {
        Text(label, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(24.dp))
        Switch(checked = checked, onCheckedChange = { checked = SettingsStore.toggle(key, default) })
    }
}

@Composable
private fun SettingTextField(label: String, key: String, default: String = "") {
    var value by remember(key) { mutableStateOf(SettingsStore.get(key, default)) }
    OutlinedTextField(
        value = value, onValueChange = { value = it.also { v -> SettingsStore.put(key, v) } },
        label = { Text(label) }, modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        colors = fieldColors(),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(onGroup: (String) -> Unit, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(screenPadding()).verticalScroll(rememberScrollState())) {
        TvTopBar("设置")
        FlowRow(modifier = Modifier.padding(vertical = 8.dp)) {
            groups.forEach { (key, label) ->
                Button(onClick = {
                    onGroup(if (key in listOf("site", "live", "drive", "spider", "logs", "about")) key else "group/$key")
                }, modifier = Modifier.width(if (isPhone()) 140.dp else 220.dp).padding(end = 8.dp)) { Text(label) }
            }
        }
        Spacer(Modifier.height(24.dp))
        Button(onClick = onBack) { Text("返回") }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsGroupScreen(group: String, onBack: () -> Unit, onNavigate: (String) -> Unit = {}) {
    val key = group.removePrefix("group/")
    val label = groups.firstOrNull { it.first == key }?.second ?: "设置"
    Column(Modifier.fillMaxSize().padding(screenPadding()).verticalScroll(rememberScrollState())) {
        TvTopBar("$label 设置") { Button(onClick = onBack) { Text("返回") } }
        Spacer(Modifier.height(12.dp))

        when (key) {
            "playback" -> {
                SettingTextField("播放内核 User-Agent", "player_user_agent", HttpClient.DEFAULT_UA)
                SettingTextField("Referer（留空则不发送）", "player_referer")
                SettingSwitch("进入详情页预取播放地址", "prefetch_play", true)
                SettingSwitch("退出时保存播放进度", "save_progress", true)
            }
            "network" -> {
                SettingTextField("蜘蛛脚本请求头（Key: Value 多行）", "js_headers")
                SettingSwitch("允许 HTTP 明文流量", "allow_cleartext", true)
            }
            "subtitle" -> {
                SettingTextField("默认外挂字幕地址（SRT）", "default_subtitle")
                SettingTextField("弹幕 XML / JSON 地址", "default_danmaku")
                SettingSwitch("默认开启弹幕", "danmaku_enabled", true)
            }
            "content" -> {
                SettingSwitch("首页显示示例内容兜底", "sample_fallback", true)
                SettingSwitch("自动刷新首页订阅", "auto_refresh", true)
                Button(onClick = { onBack() }) { Text("前往站点订阅管理（设置主页 → 站点订阅）") }
            }
            "appearance" -> {
                SettingSwitch("影院模式（隐藏状态栏）", "immersive_mode", true)
                SettingSwitch("卡片焦点缩放动画", "focus_scale", true)
                SettingSwitch("深色主题", "dark_theme", true)
            }
            "picture" -> {
                FlowRow {
                    listOf("自动", "高清", "流畅").forEach { q ->
                        val selected = SettingsStore.get("quality", "自动") == q
                        Button(onClick = { SettingsStore.put("quality", q) }, modifier = Modifier.padding(end = 8.dp)) {
                            Text(if (selected) "✓ $q" else q)
                        }
                    }
                }
                SettingSwitch("硬解码优先", "hw_decode", true)
            }
            "data" -> {
                SettingSwitch("缓存首页数据", "cache_home", true)
                Button(onClick = { SiteRepository.clearHistory() }) { Text("清除观看历史") }
                Button(onClick = { SettingsStore.all().keys.filter { it.startsWith("cache_") }.forEach(SettingsStore::remove) }) {
                    Text("清除数据源缓存")
                }
                Text("已安装站点 ${SiteRepository.sites().size} 个，蜘蛛 ${SpiderManager.configs().size} 个")
            }
            "features" -> {
                SettingSwitch("网盘取流", "drive_stream", true)
                SettingSwitch("直播 EPG", "epg_enabled", true)
                SettingSwitch("DLNA 投屏", "dlna_enabled", false)
            }
            "profile" -> {
                Button(onClick = { onNavigate("site") }) { Text("导入订阅 / 本地配置") }
                Text("订阅配置、站点、直播源均保存在本机；刷新或重新导入时会自动保存上一版本。", style = MaterialTheme.typography.bodySmall)
                Text("${ConfigRepository.lastImportMessage()}")
            }
            "kazumi" -> {
                Button(onClick = { SettingsStore.put("kazumi_official_rules", "imported") }) { Text("导入官方规则") }
                Text("从官方仓库导入动漫源规则；首页显示每日新番，点开可按片名搜索。", style = MaterialTheme.typography.bodySmall)
            }
            "buffer" -> {
                SettingSwitch("边播边缓存", "stream_cache", false)
                SettingSwitch("起播预缓冲", "buffer_prebuffer", true)
                SettingTextField("缓冲下限（秒）", "buffer_min_sec", "5")
                SettingTextField("缓冲上限（秒）", "buffer_max_sec", "60")
                Button(onClick = { SettingsStore.put("clear_stream_cache", System.currentTimeMillis().toString()) }) { Text("清空播放缓存") }
            }
            "playerui" -> {
                FlowRow {
                    listOf("适应", "填充", "拉伸").forEach { mode ->
                        Button(onClick = { SettingsStore.put("player_scale", mode) }) {
                            Text(if (SettingsStore.get("player_scale", "适应") == mode) "✓ $mode" else mode)
                        }
                    }
                }
                SettingTextField("自定义第三方播放器路径", "external_player")
                SettingSwitch("播放时自动横屏", "auto_landscape", true)
                SettingSwitch("鼠标移动唤出控制栏", "controls_on_move", true)
                SettingSwitch("m3u8 去广告", "m3u8_no_ads", false)
            }
            "download" -> {
                Button(onClick = { onNavigate("downloads") }) { Text("aria2 下载管理") }
                Button(onClick = { onNavigate("videodownloads") }) { Text("视频下载与边播缓存") }
                SettingSwitch("磁力优先使用迅雷云盘", "xunlei_magnet", false)
                SettingTextField("磁力下载位置", "magnet_dir")
            }
            "syncmedia" -> {
                Button(onClick = { onNavigate("sync") }) { Text("多端同步 / 设备流转") }
                Button(onClick = { onNavigate("media") }) { Text("媒体库：Emby / Jellyfin / 本地视频") }
                SettingSwitch("开启 WebDAV 服务", "webdav_enabled", false)
            }
            "runtime" -> {
                SettingSwitch("Python 3.12 运行时", "runtime_python", true)
                SettingSwitch("JVM 取数进程", "runtime_jvm", true)
                SettingSwitch("加固壳支持", "runtime_shell", true)
                Button(onClick = { SettingsStore.put("font_pack_check", "done") }) { Text("检查沉浸标题字体包") }
                Text("Python / JVM / 加固壳随包内置；字体包可按需下载。", style = MaterialTheme.typography.bodySmall)
            }
            "health" -> {
                Button(onClick = { onNavigate("audit") }) { Text("开始源健康审计") }
                Text("连续失败的源按 15 分钟 / 2 小时 / 24 小时依次冷却。", style = MaterialTheme.typography.bodySmall)
                Button(onClick = { SettingsStore.all().keys.filter { it.startsWith("cool_") }.forEach(SettingsStore::remove) }) { Text("全部恢复") }
            }
            "audit" -> {
                Button(onClick = { SettingsStore.put("audit_report", "已生成") }) { Text("开始审计") }
                Text("${SettingsStore.get("audit_report", "尚未审计")}", style = MaterialTheme.typography.bodySmall)
                Button(onClick = { SettingsStore.put("audit_recent_only", "true") }) { Text("只看异常") }
            }
            else -> SettingSwitch("启用该功能", "settings_$key", true)
        }

        Spacer(Modifier.height(24.dp))
        Button(onClick = onBack) { Text("返回") }
    }
}

@Composable
fun DriveScreen(onBack: () -> Unit, onLogin: (String) -> Unit) {
    Column(Modifier.fillMaxSize().padding(screenPadding()).verticalScroll(rememberScrollState())) {
        TvTopBar("网盘账户") { Button(onClick = onBack) { Text("返回") } }
        DriveRepository.accounts().forEach { account ->
            Button(
                onClick = { onLogin(account.id) },
                modifier = Modifier.padding(vertical = 6.dp).fillMaxWidth(),
            ) {
                Text(if (DriveRepository.isLoggedIn(account.id)) "已连接：${account.name}" else "扫码登录：${account.name}")
            }
        }
        Spacer(Modifier.height(16.dp))
        Text("登录状态保存在本机，播放网盘链时会自动携带 Cookie。", style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
fun SpiderScreen(onBack: () -> Unit, onManage: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(screenPadding()).verticalScroll(rememberScrollState())) {
        TvTopBar("蜘蛛引擎") { Button(onClick = onBack) { Text("返回") } }
        Button(onClick = onManage, modifier = Modifier.padding(vertical = 6.dp)) { Text("配置 Jar / JS / Python 引擎") }
        Spacer(Modifier.height(12.dp))
        SpiderManager.configs().forEach { config ->
            Text("${if (config.enabled) "●" else "○"} ${config.name} [${config.type.uppercase()}]", style = MaterialTheme.typography.titleMedium)
        }
        if (SpiderManager.configs().isEmpty()) Text("尚未配置蜘蛛引擎，点击上方按钮添加。")
        Text(
            "newwex：已导入 ${SpiderManager.configs().count { it.className.startsWith("csp_", true) || it.className.contains("Guard", true) }} 个 csp_*Guard 站点；" +
                "待配置加固壳 JAR：${ConfigRepository.pendingCspCount()} 个",
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

@Composable
fun AboutScreen(onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(screenPadding()).verticalScroll(rememberScrollState())) {
        TvTopBar("关于") { Button(onClick = onBack) { Text("返回") } }
        Text("MisaTV Compose TV 原生重写版", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        Text("架构：Kotlin + Jetpack Compose TV + Media3 ExoPlayer")
        Text("数据源：TVBox CMS / JSON 订阅 / Jar / JS / Python 蜘蛛")
        Text("直播：M3U + XMLTV EPG；网盘：WebView 扫码登录")
        Spacer(Modifier.height(16.dp))
        Text("历史记录 ${AppRepositories.history().size} 条")
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LogScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var content by remember { mutableStateOf("读取中…") }
    var revision by remember { mutableStateOf(0) }
    var status by remember { mutableStateOf("") }

    LaunchedEffect(revision) {
        content = withContext(Dispatchers.IO) { AppLog.readToday() }
    }

    Column(Modifier.fillMaxSize().padding(screenPadding()).verticalScroll(rememberScrollState())) {
        TvTopBar("运行日志 · 按天保留 7 天") { Button(onClick = onBack) { Text("返回") } }
        FlowRow {
            Button(onClick = { revision++ }) { Text("刷新") }
            Spacer(Modifier.width(8.dp))
            Button(onClick = { status = copyText(context, "运行日志", content) }) { Text("复制全部") }
            Spacer(Modifier.width(8.dp))
            Button(onClick = {
                status = runCatching { AppLog.shareToday(context) }
                    .getOrElse { "导出失败：${it.message ?: "未知错误"}" }
            }) { Text("分享/导出文件") }
            Spacer(Modifier.width(8.dp))
            Button(onClick = {
                status = copyText(context, "日志路径", AppLog.todayFile()?.absolutePath.orEmpty())
            }) { Text("复制路径") }
            Spacer(Modifier.width(8.dp))
            Button(onClick = {
                AppLog.clearToday()
                revision++
                status = "今日日志已清空"
            }) { Text("清空今日") }
        }
        if (status.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(status, style = MaterialTheme.typography.bodySmall)
        }
        Spacer(Modifier.height(12.dp))
        SelectionContainer {
            Text(
                text = content,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}
