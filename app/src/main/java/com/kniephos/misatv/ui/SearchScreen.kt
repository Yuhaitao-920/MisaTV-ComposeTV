package com.kniephos.misatv.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kniephos.misatv.data.AppRepositories

@Composable
fun SearchScreen(onDetail: (String) -> Unit) {
    var query by remember { mutableStateOf("") }
    val results = AppRepositories.search(query)
    Column(Modifier.fillMaxSize().padding(48.dp)) {
        TextField(value = query, onValueChange = { query = it }, label = { androidx.compose.material3.Text("搜索影片 / 分类") })
        Spacer(Modifier.height(24.dp))
        LazyVerticalGrid(columns = GridCells.Adaptive(190.dp)) {
            items(results) { vod -> VodCard(vod = vod, onClick = { onDetail(vod.id) }) }
        }
    }
}
