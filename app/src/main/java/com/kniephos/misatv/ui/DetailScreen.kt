package com.kniephos.misatv.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Button
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import coil.compose.rememberAsyncImagePainter
import com.kniephos.misatv.data.AppRepositories

@Composable
fun DetailScreen(id: String, onPlay: (String, Int) -> Unit, onBack: () -> Unit) {
    val vod = AppRepositories.detail(id)
    if (vod == null) {
        Box(Modifier.fillMaxSize()) { Text("内容不存在") }
        return
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Box(Modifier.fillMaxWidth().height(320.dp)) {
            Image(
                painter = rememberAsyncImagePainter(vod.cover),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Column(Modifier.padding(48.dp)) {
                Text(text = vod.title, style = MaterialTheme.typography.displaySmall)
                Spacer(Modifier.height(8.dp))
                Text(text = vod.subtitle)
            }
        }
        Row(Modifier.padding(horizontal = 48.dp, vertical = 16.dp)) {
            Button(onClick = { onPlay(vod.id, 0) }) { Text("播放") }
            Spacer(Modifier.width(16.dp))
            Button(onClick = onBack) { Text("返回") }
        }
        Text(text = vod.description, modifier = Modifier.padding(horizontal = 48.dp))
        Spacer(Modifier.height(16.dp))
        Text(text = "选集", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(horizontal = 48.dp))
        LazyVerticalGrid(
            columns = GridCells.Adaptive(120.dp),
            modifier = Modifier.fillMaxWidth().height(320.dp).padding(horizontal = 48.dp),
        ) {
            items(vod.episodes) { ep ->
                Button(onClick = { onPlay(vod.id, ep.index - 1) }, modifier = Modifier.padding(4.dp)) {
                    Text(ep.title)
                }
            }
        }
    }
}
