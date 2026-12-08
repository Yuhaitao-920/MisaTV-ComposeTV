package com.kniephos.misatv.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.weight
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
import com.kniephos.misatv.model.Vod
import com.kniephos.misatv.spider.SpiderManager
import com.kniephos.misatv.ui.m3.Text
import kotlinx.coroutines.delay

@Composable
fun SearchScreen(onDetail: (String) -> Unit) {
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf(emptyList<Vod>()) }
    var status by remember { mutableStateOf("输入关键词搜索站点与蜘蛛引擎") }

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
    }

    Column(Modifier.fillMaxSize().padding(screenPadding())) {
        TextField(
            value = query,
            onValueChange = { query = it },
            label = { androidx.compose.material3.Text("搜索影片 / 演员 / 分类") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )
        Spacer(Modifier.height(12.dp))
        Text(status)
        Spacer(Modifier.height(12.dp))
        LazyVerticalGrid(columns = GridCells.Adaptive(gridMinWidth()), modifier = Modifier.weight(1f)) {
            items(results) { vod -> VodCard(vod = vod, onClick = { onDetail(vod.id) }) }
        }
    }
}
