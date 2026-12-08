package com.kniephos.misatv.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import com.kniephos.misatv.ui.m3.Button
import com.kniephos.misatv.ui.m3.Card
import androidx.compose.material3.MaterialTheme
import com.kniephos.misatv.ui.m3.Text
import com.kniephos.misatv.data.LiveRepository
import com.kniephos.misatv.data.liveChannels
import com.kniephos.misatv.model.EpgProgram
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val epgTimeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())

/** 直播：M3U 频道分组 + XMLTV 节目单（当前节目与接下来节目） */
@Composable
fun LiveScreen(onPlay: (String) -> Unit, onConfig: () -> Unit) {
    var channels by remember { mutableStateOf(liveChannels) }
    var programs by remember { mutableStateOf(emptyList<EpgProgram>()) }
    var group by remember { mutableStateOf("全部") }
    var selected by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        channels = LiveRepository.fetchChannels().ifEmpty { liveChannels }
        programs = LiveRepository.fetchEpg()
    }

    val groups = listOf("全部") + channels.map { it.group }.distinct()
    val visible = channels.filter { group == "全部" || it.group == group }

    Column(Modifier.fillMaxSize().padding(screenPadding())) {
        TvTopBar("直播") {
            Button(onClick = { group = groups[(groups.indexOf(group) + 1) % groups.size] }) {
                Text("分组：$group")
            }
            Spacer(Modifier.width(12.dp))
            Button(onClick = onConfig) { Text("直播源设置") }
        }

        if (selected != null) {
            val current = LiveRepository.currentProgram(selected!!, programs)
            val upcoming = LiveRepository.upcoming(selected!!, programs)
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                Column(Modifier.weight(1f)) {
                    Text("当前：${current?.title ?: "暂无节目单"}", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    if (current != null) {
                        Text("${epgTimeFormat.format(Date(current.start))} - ${epgTimeFormat.format(Date(current.end))}  ${current.description}")
                    }
                    upcoming.take(3).forEach { p ->
                        Text("${epgTimeFormat.format(Date(p.start))}  ${p.title}", style = MaterialTheme.typography.bodySmall)
                    }
                }
                Spacer(Modifier.width(12.dp))
                Button(onClick = { selected = null }) { Text("关闭节目单") }
            }
        }

        Spacer(Modifier.height(16.dp))
        LazyColumn(modifier = Modifier.weight(1f)) {
            items(visible) { ch ->
                val now = LiveRepository.currentProgram(ch.id, programs)
                Card(
                    onClick = { selected = ch.id; onPlay(ch.url) },
                    modifier = Modifier.padding(vertical = 4.dp),
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text("${ch.name}  ·  ${ch.group}", style = MaterialTheme.typography.titleMedium)
                        if (now != null) {
                            Text("正在播出：${now.title}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}

/** 直播源 / EPG 地址配置 */
@Composable
fun LiveSourceConfigScreen(onBack: () -> Unit) {
    var m3u by remember { mutableStateOf(LiveRepository.m3uUrl) }
    var epg by remember { mutableStateOf(LiveRepository.epgUrl) }
    Column(Modifier.fillMaxSize().padding(screenPadding()).verticalScroll(rememberScrollState())) {
        TvTopBar("直播源设置") { Button(onClick = onBack) { Text("返回") } }
        Spacer(Modifier.height(16.dp))
        androidx.compose.material3.OutlinedTextField(
            value = m3u, onValueChange = { m3u = it }, label = { Text("M3U 播放列表地址") },
            modifier = Modifier.fillMaxWidth(),
            colors = androidx.compose.material3.TextFieldDefaults.colors(
                focusedContainerColor = androidx.compose.ui.graphics.Color.Transparent,
                unfocusedContainerColor = androidx.compose.ui.graphics.Color.Transparent,
                focusedTextColor = androidx.compose.ui.graphics.Color.White,
                unfocusedTextColor = androidx.compose.ui.graphics.Color.White,
            ),
        )
        Spacer(Modifier.height(12.dp))
        androidx.compose.material3.OutlinedTextField(
            value = epg, onValueChange = { epg = it }, label = { Text("XMLTV 节目单地址（可选）") },
            modifier = Modifier.fillMaxWidth(),
            colors = androidx.compose.material3.TextFieldDefaults.colors(
                focusedContainerColor = androidx.compose.ui.graphics.Color.Transparent,
                unfocusedContainerColor = androidx.compose.ui.graphics.Color.Transparent,
                focusedTextColor = androidx.compose.ui.graphics.Color.White,
                unfocusedTextColor = androidx.compose.ui.graphics.Color.White,
            ),
        )
        Spacer(Modifier.height(20.dp))
        Button(onClick = {
            LiveRepository.m3uUrl = m3u.trim()
            LiveRepository.epgUrl = epg.trim()
            onBack()
        }) { Text("保存并返回") }
    }
}
