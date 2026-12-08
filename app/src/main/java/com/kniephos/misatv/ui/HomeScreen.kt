package com.kniephos.misatv.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Button
import androidx.tv.material3.Text
import com.kniephos.misatv.data.AppRepositories
import com.kniephos.misatv.model.HomeRow
import com.kniephos.misatv.spider.SpiderManager

@Composable
fun HomeScreen(onDetail: (String) -> Unit, onNavigate: (String) -> Unit) {
    var rows by remember { mutableStateOf(AppRepositories.homeRows()) }
    var status by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        val siteRows = runCatching { AppRepositories.refreshHome() }.getOrDefault(emptyList())
        val spiderRows = runCatching { SpiderManager.home() }.getOrDefault(emptyList())
        val combined = siteRows + spiderRows
        if (combined.isNotEmpty()) rows = combined
        status = if (combined.isEmpty()) "使用内置示例内容 · 请在设置中添加站点" else "已加载 ${combined.sumOf { it.items.size }} 条内容"
    }

    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        TvTopBar("MisaTV") {
            Row {
                Button(onClick = { onNavigate("search") }) { Text("搜索") }
                Spacer(Modifier.padding(8.dp))
                Button(onClick = { onNavigate("live") }) { Text("直播") }
                Spacer(Modifier.padding(8.dp))
                Button(onClick = { onNavigate("library/history") }) { Text("历史") }
                Spacer(Modifier.padding(8.dp))
                Button(onClick = { onNavigate("library/favorites") }) { Text("收藏") }
                Spacer(Modifier.padding(8.dp))
                Button(onClick = { onNavigate("site") }) { Text("站点") }
                Spacer(Modifier.padding(8.dp))
                Button(onClick = { onNavigate("settings") }) { Text("设置") }
            }
        }
        if (status.isNotBlank()) {
            Text(status, modifier = Modifier.padding(horizontal = 48.dp))
        }
        Spacer(Modifier.height(8.dp))
        rows.forEach { row ->
            VodSection(row.title, row.items) { vod -> onDetail(vod.id) }
        }
        Spacer(Modifier.height(48.dp))
    }
}
