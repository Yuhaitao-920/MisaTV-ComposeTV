package com.kniephos.misatv.theme

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color

private val DarkColors = darkColorScheme(
    primary = Color(0xFF8AB4F8),
    onPrimary = Color(0xFF081C3A),
    secondary = Color(0xFFB0C4DE),
    background = Color(0xFF0B0B0F),
    onBackground = Color(0xFFF2F2F5),
    surface = Color(0xFF16161C),
    onSurface = Color(0xFFF2F2F5),
    surfaceVariant = Color(0xFF24242C),
    onSurfaceVariant = Color(0xFFC4C4CC),
)

@Composable
fun TvTheme(content: @Composable () -> Unit) {
    // 全应用统一深色（各页面输入框文字为白色，浅色主题会白底白字）
    MaterialTheme(colorScheme = DarkColors) {
        // 显式固定默认前景色，避免部分页面（尤其 Switch/设置页）在深色背景上
        // 继承到黑色 LocalContentColor，导致只剩按钮和开关可见。
        CompositionLocalProvider(LocalContentColor provides DarkColors.onBackground) {
            content()
        }
    }
}
