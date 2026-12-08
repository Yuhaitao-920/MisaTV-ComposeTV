package com.kniephos.misatv.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kniephos.misatv.ui.m3.Button
import com.kniephos.misatv.ui.m3.Text
import com.kniephos.misatv.data.AppRepositories

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CategoryScreen(category: String, onDetail: (String) -> Unit, onFilter: (String) -> Unit) {
    val cats = listOf("全部", "电影", "剧集", "综艺", "动漫")
    Column(Modifier.fillMaxSize().padding(screenPadding())) {
        TvTopBar("分类 / $category")
        FlowRow {
            cats.forEach {
                Button(onClick = { onFilter(it) }, modifier = Modifier.padding(end = 8.dp)) { Text(it) }
            }
        }
        Spacer(Modifier.height(24.dp))
        LazyVerticalGrid(columns = GridCells.Adaptive(gridMinWidth()), modifier = Modifier.weight(1f)) {
            items(AppRepositories.byCategory(category)) { vod ->
                VodCard(vod = vod, onClick = { onDetail(vod.id) })
            }
        }
    }
}
