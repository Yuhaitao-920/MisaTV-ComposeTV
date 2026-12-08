package com.kniephos.misatv.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kniephos.misatv.data.AppRepositories
import com.kniephos.misatv.data.SettingsStore
import com.kniephos.misatv.model.Vod
import com.kniephos.misatv.spider.SpiderManager
import com.kniephos.misatv.ui.m3.Button
import com.kniephos.misatv.ui.m3.Text
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(onDetail: (String) -> Unit, initialQuery: String = "") {
    var query by remember(initialQuery) { mutableStateOf(initialQuery) }
    var results by remember { mutableStateOf(emptyList<Vod>()) }
    var status by remember { mutableStateOf("输入关键词搜索站点与蜘蛛引擎") }
    var revision by remember { mutableStateOf(0) }

    LaunchedEffect(query) {
        if (query.isBlank()) {
            results = emptyList()
            status = "输入关键词搜索站点与蜘蛛引擎"
            return@LaunchedEffect
        }
        delay(350)
        val fromSites = runCatching { AppRepositories.searchRemote(query) }.getOrDefault(emptyList())
        val fromSpiders = runCatching { SpiderManager.search(query) }.getOrDefault(emptyList())
        results = (fromSites + fromSpiders).distinctBy { it.id }
        status = if (results.isEmpty()) "未找到结果" else "找到 ${results.size} 条结果"
        val old = SettingsStore.get("search_history").lines().filter { it.isNotBlank() && it != query }
        SettingsStore.put("search_history", (listOf(query) + old).take(20).joinToString("\n"))
        revision++
    }

    val history = remember(revision) {
        SettingsStore.get("search_history").lines().filter { it.isNotBlank() }.take(8)
    }

    Column(Modifier.fillMaxSize().padding(screenPadding())) {
        TextField(
            value = query,
            onValueChange = { query = it },
            label = { androidx.compose.material3.Text("搜索影片 / 演员 / 分类；@ 指定站点，year:/type:/area: 过滤，-词 排除") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )
        Spacer(Modifier.height(12.dp))
        if (history.isNotEmpty()) {
            Text("搜索记录", style = androidx.compose.material3.MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                history.forEach { keyword ->
                    Button(onClick = { query = keyword }) { Text(keyword) }
                }
                Button(onClick = { SettingsStore.put("search_history", ""); revision++ }) { Text("清空") }
            }
            Spacer(Modifier.height(8.dp))
        }
        Text(status)
        Spacer(Modifier.height(12.dp))
        LazyVerticalGrid(columns = GridCells.Adaptive(gridMinWidth()), modifier = Modifier.weight(1f)) {
            items(results) { vod -> VodCard(vod = vod, onClick = { onDetail(vod.id) }) }
        }
    }
}
