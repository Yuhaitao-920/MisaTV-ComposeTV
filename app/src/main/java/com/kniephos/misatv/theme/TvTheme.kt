package com.kniephos.misatv.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration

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

private val LightColors = lightColorScheme(
    primary = Color(0xFF3B6FD4),
    onPrimary = Color.White,
    background = Color(0xFFF7F8FA),
    onBackground = Color(0xFF17171C),
    surface = Color.White,
    onSurface = Color(0xFF17171C),
)

@Composable
fun TvTheme(content: @Composable () -> Unit) {
    // 全应用统一深色（各页面输入框文字为白色，浅色主题会白底白字）
    MaterialTheme(
        colorScheme = DarkColors,
        content = content,
    )
}
