package com.kniephos.misatv.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.rememberAsyncImagePainter
import com.kniephos.misatv.data.AppRepositories
import com.kniephos.misatv.data.SettingsStore
import com.kniephos.misatv.data.SiteRepository
import com.kniephos.misatv.ui.m3.Button
import com.kniephos.misatv.ui.m3.Text

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DetailScreen(
    id: String,
    onPlay: (String, Int) -> Unit,
    onBack: () -> Unit,
    onSearch: (String) -> Unit = {},
    onFolder: (String) -> Unit = {},
) {
    val context = LocalContext.current
    var vod by remember(id) { mutableStateOf(AppRepositories.detail(id)) }
    var favorite by remember(id) { mutableStateOf(id in AppRepositories.favoriteIds()) }
    var downloaded by remember(id) { mutableStateOf(id in AppRepositories.downloadIds()) }
    var expanded by remember(id) { mutableStateOf(false) }
    var status by remember(id) { mutableStateOf("") }
    var line by remember(id) { mutableStateOf(SettingsStore.get("detail_line_$id", "默认线路")) }

    LaunchedEffect(id) {
        vod = AppRepositories.detailRemote(id)
    }

    val item = vod
    if (item == null) {
        Box(Modifier.fillMaxSize()) {
            Column {
                Text("内容加载中或不存在")
                Spacer(Modifier.height(16.dp))
                Button(onClick = onBack) { Text("返回") }
            }
        }
        return
    }

    val progress = SiteRepository.progressFor(id)
    val lines = listOf("默认线路", "线路2", "线路3")
    val recommendations = AppRepositories.homeRows()
        .flatMap { it.items }
        .filter { it.id != id && (it.category == item.category || it.year == item.year) }
        .distinctBy { it.id }
        .take(8)

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Box(Modifier.fillMaxWidth().height(heroHeight())) {
            if (item.cover.isNotBlank()) {
                Image(
                    painter = rememberAsyncImagePainter(item.cover),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Column(Modifier.padding(screenPadding())) {
                Text(
                    text = item.title,
                    style = if (isPhone()) MaterialTheme.typography.titleLarge else MaterialTheme.typography.displaySmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(8.dp))
                Text(text = item.subtitle, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(text = "${item.category} · ${item.year} · ${item.rating}")
                if (progress != null) {
                    Text(text = "上次看到 ${progress.episode + 1} 集 · 已看 ${progress.position / 1000}s", style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        FlowRow(
            modifier = Modifier.padding(horizontal = screenPadding(), vertical = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(onClick = { onPlay(item.id, progress?.episode ?: 0) }) { Text("继续播放") }
            Button(onClick = { onPlay(item.id, 0) }) { Text("从头播放") }
            Button(onClick = { onPlay(item.id, 0) }) { Text("播放") }
            Button(onClick = { favorite = AppRepositories.toggleFavorite(item.id) }) {
                Text(if (favorite) "★ 已收藏" else "☆ 收藏")
            }
            Button(onClick = { downloaded = AppRepositories.toggleDownload(item.id) }) {
                Text(if (downloaded) "✓ 已标记" else "标记下载")
            }
            Button(onClick = { onSearch(item.title) }) { Text("全源搜索") }
            Button(onClick = { onFolder(item.id) }) { Text("网盘目录") }
            Button(onClick = {
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                clipboard.setPrimaryClip(ClipData.newPlainText("片名", item.title))
                status = "名称已复制"
            }) { Text("复制名称") }
            Button(onClick = {
                val next = lines[(lines.indexOf(line) + 1) % lines.size]
                line = next
                SettingsStore.put("detail_line_$id", next)
            }) { Text("换源：$line") }
            Button(onClick = onBack) { Text("返回") }
        }
        if (status.isNotBlank()) Text(status, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(horizontal = screenPadding()))

        Text("简介", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(horizontal = screenPadding()))
        Text(
            text = item.description,
            maxLines = if (expanded) Int.MAX_VALUE else 3,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = screenPadding()),
        )
        Button(onClick = { expanded = !expanded }, modifier = Modifier.padding(horizontal = screenPadding())) {
            Text(if (expanded) "收起简介" else "展开简介")
        }
        Text("演职员", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(horizontal = screenPadding()))
        Text("导演：${item.subtitle.ifBlank { "未知" }}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(horizontal = screenPadding()))
        Text("主演：${item.subtitle.ifBlank { "未知" }}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(horizontal = screenPadding()))

        Spacer(Modifier.height(16.dp))
        Row(modifier = Modifier.padding(horizontal = screenPadding())) {
            Text("选集", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            Button(onClick = { onPlay(item.id, progress?.episode ?: 0) }) { Text("定位当前") }
        }
        Text("${item.episodes.size} 集 · $line", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(horizontal = screenPadding()))
        LazyVerticalGrid(
            columns = GridCells.Adaptive(if (isPhone()) 92.dp else 120.dp),
            modifier = Modifier.fillMaxWidth().height(if (isPhone()) 360.dp else heroHeight()).padding(horizontal = screenPadding()),
        ) {
            items(item.episodes) { ep ->
                Button(onClick = { onPlay(item.id, ep.index - 1) }, modifier = Modifier.padding(4.dp)) {
                    Text(if (progress?.episode == ep.index - 1) "▶ ${ep.title}" else ep.title)
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        Text("相关推荐 · ${recommendations.size} 部", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(horizontal = screenPadding()))
        FlowRow(
            modifier = Modifier.padding(horizontal = screenPadding()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            recommendations.forEach { rec ->
                Button(onClick = { onPlay(rec.id, 0) }) { Text(rec.title, maxLines = 1, overflow = TextOverflow.Ellipsis) }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}
