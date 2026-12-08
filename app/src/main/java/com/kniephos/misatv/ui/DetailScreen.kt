package com.kniephos.misatv.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.kniephos.misatv.ui.m3.Button
import androidx.compose.material3.MaterialTheme
import com.kniephos.misatv.ui.m3.Text
import coil.compose.rememberAsyncImagePainter
import com.kniephos.misatv.data.AppRepositories
import com.kniephos.misatv.data.SettingsStore

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DetailScreen(id: String, onPlay: (String, Int) -> Unit, onBack: () -> Unit) {
    var vod by remember(id) { mutableStateOf(AppRepositories.detail(id)) }
    var favorite by remember(id) { mutableStateOf(id in AppRepositories.favoriteIds()) }
    var downloaded by remember(id) { mutableStateOf(id in AppRepositories.downloadIds()) }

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
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(8.dp))
                Text(text = item.subtitle)
                Text(text = "${item.category} · ${item.year} · ${item.rating}")
            }
        }
        FlowRow(
            modifier = Modifier.padding(horizontal = screenPadding(), vertical = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(onClick = { onPlay(item.id, 0) }) { Text("播放") }
            Button(onClick = { favorite = AppRepositories.toggleFavorite(item.id) }) {
                Text(if (favorite) "★ 已收藏" else "☆ 收藏")
            }
            Button(onClick = { downloaded = AppRepositories.toggleDownload(item.id) }) {
                Text(if (downloaded) "✓ 已标记" else "标记下载")
            }
            Button(onClick = onBack) { Text("返回") }
        }
        Text(text = item.description, modifier = Modifier.padding(horizontal = screenPadding()))
        Spacer(Modifier.height(16.dp))
        Text(text = "选集", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(horizontal = screenPadding()))
        LazyVerticalGrid(
            columns = GridCells.Adaptive(if (isPhone()) 92.dp else 120.dp),
            modifier = Modifier.fillMaxWidth().height(if (isPhone()) 360.dp else heroHeight()).padding(horizontal = screenPadding()),
        ) {
            items(item.episodes) { ep ->
                Button(onClick = { onPlay(item.id, ep.index - 1) }, modifier = Modifier.padding(4.dp)) {
                    Text(ep.title)
                }
            }
        }
    }
}
