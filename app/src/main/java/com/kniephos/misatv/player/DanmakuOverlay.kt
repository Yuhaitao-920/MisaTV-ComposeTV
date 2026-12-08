package com.kniephos.misatv.player

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/** 轻量滚动弹幕层：按播放时间投影到屏幕，不依赖第三方弹幕库 */
@Composable
fun DanmakuOverlay(
    items: List<Danmaku>,
    currentMs: Long,
    enabled: Boolean,
    modifier: Modifier = Modifier,
) {
    if (!enabled || items.isEmpty()) return
    var tick by remember { mutableStateOf(0L) }
    LaunchedEffect(Unit) {
        while (true) {
            tick = System.currentTimeMillis()
            delay(50)
        }
    }

    val density = LocalDensity.current
    val now = currentMs / 1000f
    val visible = remember(items, now, tick / 100L) {
        items.filter { it.time <= now && it.time > now - 12f }.take(48)
    }

    Box(modifier.fillMaxSize()) {
        visible.forEachIndexed { index, danmaku ->
            val age = now - danmaku.time
            val lane = kotlin.math.abs(danmaku.text.hashCode()) % 9
            val speed = 170f + (kotlin.math.abs(danmaku.text.hashCode()) % 5) * 22f
            val xPx = 1920f - (age * speed + lane * 70f) % 2320f
            val yDp = (72 + lane * 62).dp
            with(density) {
                Text(
                    text = danmaku.text,
                    color = Color(danmaku.color),
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.offset(x = xPx.toDp(), y = yDp),
                )
            }
        }
    }
}
