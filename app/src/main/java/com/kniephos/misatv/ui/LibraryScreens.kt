package com.kniephos.misatv.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kniephos.misatv.data.AppRepositories

@Composable
fun LibraryScreen(type: String, onDetail: (String) -> Unit) {
    val title = when (type) {
        "history" -> "观看历史"
        "favorites" -> "我的收藏"
        else -> "下载管理"
    }
    val items = when (type) {
        "history" -> AppRepositories.history()
        "favorites" -> AppRepositories.favorites()
        else -> AppRepositories.downloads()
    }
    Column(Modifier.fillMaxSize().padding(screenPadding())) {
        TvTopBar(title)
        LazyVerticalGrid(columns = GridCells.Adaptive(gridMinWidth()), modifier = Modifier.weight(1f)) {
            items(items) { vod -> VodCard(vod = vod, onClick = { onDetail(vod.id) }) }
        }
    }
}
