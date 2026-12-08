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
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Button
import androidx.tv.material3.Text
import com.kniephos.misatv.data.AppRepositories

@Composable
fun HomeScreen(onDetail: (String) -> Unit, onNavigate: (String) -> Unit) {
    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        TvTopBar("MisaTV") {
            Row {
                Button(onClick = { onNavigate("search") }) { Text("搜索") }
                Spacer(Modifier.padding(8.dp))
                Button(onClick = { onNavigate("live") }) { Text("直播") }
                Spacer(Modifier.padding(8.dp))
                Button(onClick = { onNavigate("library/history") }) { Text("历史") }
                Spacer(Modifier.padding(8.dp))
                Button(onClick = { onNavigate("settings") }) { Text("设置") }
            }
        }
        Spacer(Modifier.height(8.dp))
        AppRepositories.homeRows().forEach { row ->
            VodSection(row.title, row.items) { vod -> onDetail(vod.id) }
        }
        Spacer(Modifier.height(48.dp))
    }
}
