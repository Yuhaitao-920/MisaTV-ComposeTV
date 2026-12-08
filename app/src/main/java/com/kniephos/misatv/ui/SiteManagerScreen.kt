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
import com.kniephos.misatv.data.ConfigImportResult
import com.kniephos.misatv.data.ConfigRepository
import com.kniephos.misatv.data.SiteRepository
import com.kniephos.misatv.model.SiteSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

/** 站点与订阅管理：TVBox CMS / 普通 JSON 订阅 / newwex 配置订阅均可添加，配置落盘持久化 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SiteManagerScreen(onBack: () -> Unit) {
    var name by remember { mutableStateOf("") }
    var api by remember { mutableStateOf("") }
    var kind by remember { mutableStateOf("cms") }
    var headers by remember { mutableStateOf("") }
    var editingId by remember { mutableStateOf<String?>(null) }
    var revision by remember { mutableStateOf(0) }
    var configUrl by remember { mutableStateOf(ConfigRepository.NEWWEX_URL) }
    var importStatus by remember { mutableStateOf(ConfigRepository.lastImportMessage()) }

    Column(Modifier.fillMaxSize().padding(screenPadding()).verticalScroll(rememberScrollState())) {
        TvTopBar("站点与订阅")
        Text(
            "支持 api.php（TVBox CMS）、普通 JSON 列表与 newwex 这类 TVBox 配置订阅；自定义请求头每行一条 Key: Value",
            style = MaterialTheme.typography.bodyMedium,
        )
        Spacer(Modifier.height(16.dp))

        OutlinedTextField(
            value = configUrl, onValueChange = { configUrl = it },
            label = { Text("TVBox 配置订阅地址（sites / lives / parses）") },
            modifier = Modifier.fillMaxWidth(), singleLine = true,
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent,
                focusedTextColor = Color.White, unfocusedTextColor = Color.White,
            ),
        )
        Spacer(Modifier.height(8.dp))
        FlowRow {
            Button(onClick = {
                importStatus = "正在导入配置…"
                CoroutineScope(Dispatchers.IO + SupervisorJob()).launch {
                    val result = runCatching { ConfigRepository.importConfig(configUrl.trim()) }
                        .getOrElse { ConfigImportResult(0, 0, 0, "导入失败：${it.message.orEmpty()}") }
                    withContext(Dispatchers.Main) {
                        importStatus = result.message
                        revision++
                    }
                }
            }) { Text("导入配置订阅") }
            Spacer(Modifier.width(8.dp))
            Button(onClick = { configUrl = ConfigRepository.NEWWEX_URL }) { Text("填入 newwex") }
            Spacer(Modifier.width(8.dp))
            Button(onClick = {
                importStatus = "正在测试 newwex 连通性…"
                CoroutineScope(Dispatchers.IO + SupervisorJob()).launch {
                    val result = ConfigRepository.probe()
                    withContext(Dispatchers.Main) { importStatus = result }
                }
            }) { Text("测试 newwex") }
        }
        val rawLen = ConfigRepository.rawConfig().length
        Text(
            if (importStatus.isNotBlank()) "$importStatus；本地配置 ${rawLen} 字节"
            else "尚未导入配置；本地配置 ${rawLen} 字节",
            style = MaterialTheme.typography.bodySmall,
        )
        Spacer(Modifier.height(16.dp))

        OutlinedTextField(
            value = name, onValueChange = { name = it }, label = { Text("站点名称") },
            modifier = Modifier.fillMaxWidth(), singleLine = true,
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent,
                focusedTextColor = Color.White, unfocusedTextColor = Color.White,
            ),
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = api, onValueChange = { api = it }, label = { Text("API 地址") },
            modifier = Modifier.fillMaxWidth(), singleLine = true,
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent,
                focusedTextColor = Color.White, unfocusedTextColor = Color.White,
            ),
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = headers, onValueChange = { headers = it }, label = { Text("请求头（可选）") },
            modifier = Modifier.fillMaxWidth().height(110.dp), maxLines = 4,
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent,
                focusedTextColor = Color.White, unfocusedTextColor = Color.White,
            ),
        )
        Spacer(Modifier.height(12.dp))

        FlowRow {
            listOf("cms" to "TVBox CMS", "json" to "JSON 订阅").forEach { (value, label) ->
                Button(onClick = { kind = value }, modifier = Modifier.padding(end = 8.dp)) {
                    Text(if (kind == value) "✓ $label" else label)
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        FlowRow {
            Button(onClick = {
                if (api.isNotBlank()) {
                    SiteRepository.saveSite(
                        SiteSource(
                            id = editingId ?: UUID.randomUUID().toString(),
                            name = name.ifBlank { "新站点" }, api = api.trim(),
                            type = kind, enabled = true, headers = headers,
                        ),
                    )
                    name = ""; api = ""; headers = ""; editingId = null; revision++
                }
            }) { Text(if (editingId == null) "添加站点" else "保存修改") }
            Spacer(Modifier.width(12.dp))
            Button(onClick = { name = ""; api = ""; headers = ""; editingId = null }) { Text("清空") }
        }

        Spacer(Modifier.height(24.dp))
        Text("已配置站点", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        val siteList = remember(revision) { SiteRepository.sites().filter { it.type != "demo" } }
        siteList.forEach { site ->
            Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                Text(
                    "${if (site.enabled) "●" else "○"} ${site.name}  ·  ${site.api}",
                    modifier = Modifier.fillMaxWidth(),
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 2,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { SiteRepository.toggleSite(site.id); revision++ }) { Text(if (site.enabled) "停用" else "启用") }
                    Button(onClick = {
                        editingId = site.id; name = site.name; api = site.api
                        kind = site.type; headers = site.headers
                    }) { Text("编辑") }
                    Button(onClick = { SiteRepository.deleteSite(site.id); revision++ }) { Text("删除") }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
        Button(onClick = onBack) { Text("返回") }
    }
}
