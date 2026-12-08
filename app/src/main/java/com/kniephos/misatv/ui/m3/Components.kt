package com.kniephos.misatv.ui.m3

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.Button as M3Button
import androidx.compose.material3.Card as M3Card
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Switch as M3Switch
import androidx.compose.material3.Text as M3Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow

/**
 * 与 androidx.tv.material3 同名同签名的轻量包装，内部转发到标准 Material3。
 * 目的是让既有页面在手机（触摸）与 TV（遥控器）上共用同一套代码：
 * 手机上按钮尺寸、文字排版、卡片点击都为触摸场景优化，TV 上仍保持焦点导航。
 */

@Composable
fun Button(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    M3Button(onClick = onClick, modifier = modifier, enabled = enabled, content = content)
}

@Composable
fun Text(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle? = null,
    color: Color = Color.Unspecified,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
) {
    // 显式解析默认前景色，避免某些页面 inherited LocalContentColor 异常变黑。
    val resolved = if (color == Color.Unspecified) LocalContentColor.current else color
    if (style != null) {
        M3Text(
            text = text,
            modifier = modifier,
            color = resolved,
            maxLines = maxLines,
            overflow = overflow,
            style = style,
        )
    } else {
        M3Text(
            text = text,
            modifier = modifier,
            color = resolved,
            maxLines = maxLines,
            overflow = overflow,
        )
    }
}

@Composable
fun Card(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    M3Card(modifier = modifier.clickable(onClick = onClick), content = content)
}

@Composable
fun Switch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    M3Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        enabled = enabled,
    )
}
