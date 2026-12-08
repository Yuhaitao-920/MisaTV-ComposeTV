package com.kniephos.misatv.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kniephos.misatv.data.AppRepositories
import com.kniephos.misatv.ui.m3.Button
import com.kniephos.misatv.ui.m3.Text

/** 追片：上游把历史与收藏合并为一个底部 Tab，这里保持同样的分段结构。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChaseScreen(onDetail: (String) -> Unit) {
    var tab by remember { mutableStateOf("history") }
    val historyCount = AppRepositories.history().size
    val favoriteCount = AppRepositories.favorites().size

    Column(Modifier.fillMaxSize().padding(horizontal = screenPadding())) {
        Row(Modifier.padding(top = if (isPhone()) 12.dp else 24.dp)) {
            Text("追片", style = MaterialTheme.typography.titleLarge)
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(vertical = 8.dp),
        ) {
            Button(onClick = { tab = "history" }) {
                Text(if (tab == "history") "✓ 历史 $historyCount" else "历史 $historyCount")
            }
            Button(onClick = { tab = "favorites" }) {
                Text(if (tab == "favorites") "✓ 收藏 $favoriteCount" else "收藏 $favoriteCount")
            }
        }
        Spacer(Modifier.height(4.dp))
        LibraryScreen(type = tab, onDetail = onDetail)
    }
}
