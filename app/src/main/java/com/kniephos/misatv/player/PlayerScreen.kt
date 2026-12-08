package com.kniephos.misatv.player

import android.graphics.Color
import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.ui.PlayerView
import androidx.tv.material3.Button
import androidx.tv.material3.Text
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

import kotlinx.coroutines.launch

@Composable
fun PlayerScreen(url: String, title: String, onBack: () -> Unit) {
    val context = LocalContext.current
    val controller = remember { PlayerController(context) }
    val scope = rememberCoroutineScope()

    DisposableEffect(controller) {
        controller.play(url, title)
        onDispose { controller.release() }
    }

    LaunchedEffect(controller) {
        while (isActive) {
            controller.refreshPosition()
            delay(500)
        }
    }

    BackHandler { onBack() }

    Box(Modifier.fillMaxSize()) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT,
                    )
                    player = controller.player
                    useController = false
                    setBackgroundColor(Color.BLACK)
                }
            },
            modifier = Modifier.fillMaxSize(),
        )
        Row(
            modifier = Modifier.align(Alignment.BottomCenter).padding(32.dp),
        ) {
            Button(onClick = { controller.skip(-10_000) }) { Text("后退10秒") }
            Spacer(Modifier.width(16.dp))
            Button(onClick = { controller.toggle() }) { Text("播放/暂停") }
            Spacer(Modifier.width(16.dp))
            Button(onClick = { controller.skip(10_000) }) { Text("快进10秒") }
            Spacer(Modifier.width(16.dp))
            Button(onClick = onBack) { Text("返回") }
        }
    }
}
