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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import com.kniephos.misatv.ui.m3.Button
import androidx.compose.material3.MaterialTheme
import com.kniephos.misatv.ui.m3.Text
import com.kniephos.misatv.data.ConfigRepository
import com.kniephos.misatv.model.SpiderConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import com.kniephos.misatv.spider.SpiderManager
import java.util.UUID

/** 蜘蛛引擎管理：Jar（dex 化）、JS（Rhino）、Python（远程服务）、newwex 加固壳 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SpiderManagerScreen(onBack: () -> Unit) {
    var name by remember { mutableStateOf("") }
    var kind by remember { mutableStateOf("js") }
    var url by remember { mutableStateOf("") }
    var className by remember { mutableStateOf("") }
    var revision by remember { mutableStateOf(0) }
    var testResult by remember { mutableStateOf("") }
    var shellJar by remember { mutableStateOf(ConfigRepository.shellJar) }

    val fieldColors = TextFieldDefaults.colors(
        focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent,
        focusedTextColor = Color.White, unfocusedTextColor = Color.White,
    )

    Column(Modifier.fillMaxSize().padding(screenPadding()).verticalScroll(rememberScrollState())) {
        TvTopBar("蜘蛛引擎")
        Text(
            "JAR：TVBox dex 化 jar（可填 http/content/本地路径）；JS：标准 TVBox 脚本；Python：远程 spider HTTP 服务地址。",
            style = MaterialTheme.typography.bodyMedium,
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = shellJar, onValueChange = { shellJar = it },
            label = { Text("newwex 加固壳 JAR 地址（csp_*Guard 需要）") },
            modifier = Modifier.fillMaxWidth(), singleLine = true, colors = fieldColors,
        )
        Spacer(Modifier.height(8.dp))
        FlowRow {
            Button(onClick = { ConfigRepository.applyShellJar(shellJar); revision++ }) { Text("保存壳 JAR") }
            Spacer(Modifier.width(8.dp))
            Button(onClick = {
                ConfigRepository.applyShellJar(shellJar)
                CoroutineScope(Dispatchers.IO + SupervisorJob()).launch {
                    runCatching { ConfigRepository.importConfig(ConfigRepository.NEWWEX_URL) }
                }
                testResult = "已应用壳 JAR，正在重新导入 newwex 配置…"
            }) { Text("应用并启用 newwex 站点") }
        }
        Text(
            "未配置加固壳 JAR 时，newwex 里的 csp_*Guard 站点会导入为停用状态，避免拖慢首页。",
            style = MaterialTheme.typography.bodySmall,
        )
        Spacer(Modifier.height(16.dp))

        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("名称") }, modifier = Modifier.fillMaxWidth(), singleLine = true, colors = fieldColors)
        Spacer(Modifier.height(8.dp))
        FlowRow {
            listOf("jar" to "JAR", "js" to "JS", "py" to "Python").forEach { (value, label) ->
                Button(onClick = { kind = value }, modifier = Modifier.padding(end = 8.dp)) {
                    Text(if (kind == value) "✓ $label" else label)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(value = url, onValueChange = { url = it }, label = { Text("脚本 / jar / 服务地址") }, modifier = Modifier.fillMaxWidth(), singleLine = true, colors = fieldColors)
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(value = className, onValueChange = { className = it }, label = { Text("类名 / 脚本名（可选）") }, modifier = Modifier.fillMaxWidth(), singleLine = true, colors = fieldColors)
        Spacer(Modifier.height(12.dp))
        FlowRow {
            Button(onClick = {
                if (url.isNotBlank()) {
                    SpiderManager.save(
                        SpiderConfig(
                            id = UUID.randomUUID().toString(),
                            name = name.ifBlank { kind.uppercase() + " 蜘蛛" },
                            type = kind, url = url.trim(), className = className.trim(),
                        ),
                    )
                    name = ""; url = ""; className = ""; revision++
                }
            }) { Text("添加引擎") }
            Spacer(Modifier.width(12.dp))
            Button(onClick = { testResult = "测试中…" ; revision++ }) { Text("刷新列表") }
        }

        Spacer(Modifier.height(24.dp))
        Text("已配置引擎", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        val configs = remember(revision) { SpiderManager.configs() }
        configs.forEach { config ->
            Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                Text(
                    "${if (config.enabled) "●" else "○"} ${config.name} [${config.type.uppercase()}]  ${config.url.ifBlank { "未配置 JAR" }}",
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 2,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { SpiderManager.toggle(config.id); revision++ }) { Text(if (config.enabled) "停用" else "启用") }
                    Button(onClick = { SpiderManager.delete(config.id); revision++ }) { Text("删除") }
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        FlowRow {
            Button(onClick = {
                testResult = "测试 ${SpiderManager.engines().size} 个引擎…"
                CoroutineScope(Dispatchers.IO + SupervisorJob()).launch {
                    val rows = SpiderManager.home()
                    val counts = rows.joinToString("；") { "${it.title}:${it.items.size}" }
                    testResult = if (counts.isBlank()) "未获取到数据，请检查脚本与网络" else counts
                }
            }) { Text("测试首页数据") }
            Spacer(Modifier.width(12.dp))
            Text(testResult)
        }
        Spacer(Modifier.height(24.dp))
        Button(onClick = onBack) { Text("返回") }
    }
}
