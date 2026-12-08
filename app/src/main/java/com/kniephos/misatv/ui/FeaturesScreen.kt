package com.kniephos.misatv.ui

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import com.kniephos.misatv.data.SettingsStore
import com.kniephos.misatv.ui.m3.Button
import com.kniephos.misatv.ui.m3.Switch
import com.kniephos.misatv.ui.m3.Text

@Composable
private fun featureFieldColors() = TextFieldDefaults.colors(
    focusedContainerColor = Color.Transparent,
    unfocusedContainerColor = Color.Transparent,
    focusedTextColor = Color.White,
    unfocusedTextColor = Color.White,
)

@Composable
private fun FeatureToggle(label: String, key: String, default: Boolean, detail: String? = null) {
    var checked by remember(key) { mutableStateOf(SettingsStore.bool(key, default)) }
    Column(Modifier.padding(vertical = 6.dp)) {
        Row(Modifier.fillMaxWidth()) {
            Text(label, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            Switch(checked = checked, onCheckedChange = { checked = SettingsStore.toggle(key, default) })
        }
        if (!detail.isNullOrBlank()) {
            Text(detail, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FeaturesScreen(onBack: () -> Unit, onSync: () -> Unit) {
    var shareLink by remember { mutableStateOf(SettingsStore.get("feature_share_link")) }
    var deviceName by remember { mutableStateOf(SettingsStore.get("feature_device_name")) }
    var partyRole by remember { mutableStateOf(SettingsStore.get("feature_party_role", "未组队")) }
    var jarMode by remember { mutableStateOf(SettingsStore.get("feature_jar_mode", "默认")) }
    var jvmLimit by remember { mutableStateOf(SettingsStore.get("feature_jvm_limit", "2")) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(screenPadding()),
    ) {
        TvTopBar("功能") { Button(onClick = onBack) { Text("返回") } }
        Text("这里的功能一次设置、长期生效，状态一眼可见。", style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(16.dp))

        Text("一起看", style = MaterialTheme.typography.titleLarge)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf("未组队", "房主", "观众").forEach { role ->
                Button(onClick = {
                    partyRole = role
                    SettingsStore.put("feature_party_role", role)
                }) { Text(if (partyRole == role) "✓ $role" else role) }
            }
        }
        Spacer(Modifier.height(12.dp))

        Text("推送网盘分享链接", style = MaterialTheme.typography.titleLarge)
        OutlinedTextField(
            value = shareLink,
            onValueChange = { shareLink = it; SettingsStore.put("feature_share_link", it) },
            label = { androidx.compose.material3.Text("粘贴夸克 / UC / 百度网盘分享链接") },
            modifier = Modifier.fillMaxWidth(),
            colors = featureFieldColors(),
        )
        Text("只读分享，不转存、不写入网盘。", style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.height(6.dp))
        Button(onClick = { SettingsStore.put("feature_last_push", shareLink) }) { Text("推送到本机解析") }
        Spacer(Modifier.height(16.dp))

        Text("设备流转", style = MaterialTheme.typography.titleLarge)
        OutlinedTextField(
            value = deviceName,
            onValueChange = { deviceName = it; SettingsStore.put("feature_device_name", it) },
            label = { androidx.compose.material3.Text("设备名（局域网里显示的名字）") },
            modifier = Modifier.fillMaxWidth(),
            colors = featureFieldColors(),
        )
        FeatureToggle("接收设备流转", "feature_receive_stream", false, "开启后本机会在局域网里可见，对方在播放器里点「流转」即可把当前这一集推过来。")
        FeatureToggle("允许其他设备推送到本机", "feature_allow_push", false, "推送过来会直接开始播放；正在播放时会先询问。设备发现走 UDP 9981，只在本网段可达。")
        Button(onClick = onSync) { Text("多端同步 / 设备地址") }
        Spacer(Modifier.height(16.dp))

        Text("内容与隐私", style = MaterialTheme.typography.titleLarge)
        FeatureToggle("内容过滤", "feature_content_filter", true, "命中屏蔽词的内容会从首页、搜索与分类中隐藏。")
        FeatureToggle("无痕模式", "feature_incognito", false, "所有播放都不写入观看历史、不保存断点进度；播放器内仍可对单次播放临时关闭。")
        FeatureToggle("老板键", "feature_boss_key", false, "暂停视频并收进托盘；沉浸观影模式下不生效。当前热键：${SettingsStore.get("feature_boss_key_combo", "未设置")}")
        Button(onClick = { SettingsStore.put("feature_boss_key_combo", "Ctrl + Alt + Q") }) { Text("设置默认老板键 Ctrl + Alt + Q") }
        Spacer(Modifier.height(16.dp))

        Text("性能", style = MaterialTheme.typography.titleLarge)
        FeatureToggle("JS 蜘蛛并行（实验）", "feature_js_parallel", false, "多个 JS 源同时搜索/浏览时最多使用 3 个执行器；更占内存，默认关闭。")
        FeatureToggle("常驻 JVM 保温（实验）", "feature_jvm_keepalive", false, "搜索/浏览结束后保留 JVM 取数进程 2 分钟，减少再次冷启动；更占内存。")
        Text("JAR 源并行档位：$jarMode", style = MaterialTheme.typography.bodyMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("最省内存", "默认", "并行更好", "最大并行").forEach { mode ->
                Button(onClick = {
                    jarMode = mode
                    SettingsStore.put("feature_jar_mode", mode)
                }) { Text(if (jarMode == mode) "✓ $mode" else mode) }
            }
        }
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = jvmLimit,
            onValueChange = { jvmLimit = it; SettingsStore.put("feature_jvm_limit", it) },
            label = { androidx.compose.material3.Text("每个 JAR 源的常驻 JVM 上限") },
            modifier = Modifier.fillMaxWidth(),
            colors = featureFieldColors(),
        )
        Text("每个 JAR 源的常驻 JVM 上限；调大能减少排队，但每只进程约占 16–128 MB 内存。", style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.height(24.dp))
        Button(onClick = onBack) { Text("返回") }
    }
}
