package com.kniephos.misatv.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.rememberAsyncImagePainter
import com.kniephos.misatv.model.Vod
import com.kniephos.misatv.ui.m3.Card
import com.kniephos.misatv.ui.m3.Text

@Composable
fun TvTopBar(title: String, actions: @Composable () -> Unit = {}) {
    val topPadding = if (isPhone()) 12.dp else 24.dp
    val titleStyle = if (isPhone()) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineMedium
    if (isPhone()) {
        // 手机窄屏：标题与操作区纵向排列，避免标题 + 多个按钮横向溢出。
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = screenPadding(), vertical = topPadding),
        ) {
            Text(
                text = title,
                style = titleStyle,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(8.dp))
            actions()
        }
    } else {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = screenPadding(), vertical = topPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(text = title, style = titleStyle)
            actions()
        }
    }
}

@Composable
fun VodCard(vod: Vod, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Card(onClick = onClick, modifier = modifier.width(cardWidth())) {
        Image(
            painter = rememberAsyncImagePainter(vod.cover),
            contentDescription = vod.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.height(cardHeight()).fillMaxWidth(),
        )
        Column(modifier = Modifier.padding(if (isPhone()) 8.dp else 12.dp)) {
            Text(text = vod.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(4.dp))
            Text(
                text = vod.subtitle,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun VodSection(title: String, items: List<Vod>, onClick: (Vod) -> Unit) {
    Column(modifier = Modifier.padding(vertical = if (isPhone()) 8.dp else 12.dp)) {
        Text(
            text = title,
            style = if (isPhone()) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(horizontal = screenPadding()),
        )
        Spacer(Modifier.height(8.dp))
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(if (isPhone()) 10.dp else 16.dp),
            contentPadding = PaddingValues(horizontal = screenPadding()),
        ) {
            items(items) { vod -> VodCard(vod = vod, onClick = { onClick(vod) }) }
        }
    }
}
