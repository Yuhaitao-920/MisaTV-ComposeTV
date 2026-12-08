package com.kniephos.misatv.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.kniephos.misatv.data.liveChannels

@Composable
fun LiveScreen(onPlay: (String) -> Unit) {
    var group by remember { mutableStateOf("全部") }
    val groups = listOf("全部", "央视", "卫视", "地方", "影视")
    val channels = liveChannels.filter { group == "全部" || it.group == group }
    Column(Modifier.fillMaxSize().padding(48.dp)) {
        TvTopBar("直播") {
            androidx.tv.material3.Button(onClick = { group = groups[(groups.indexOf(group) + 1) % groups.size] }) {
                Text("分组：$group")
            }
        }
        Spacer(Modifier.height(16.dp))
        LazyColumn {
            items(channels) { ch ->
                androidx.tv.material3.Card(
                    onClick = { onPlay(ch.url) },
                    modifier = Modifier.padding(vertical = 4.dp),
                ) {
                    Text(text = "${ch.name}  ·  ${ch.group}", style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }
}
