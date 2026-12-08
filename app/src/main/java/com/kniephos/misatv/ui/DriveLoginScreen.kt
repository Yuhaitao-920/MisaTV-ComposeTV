package com.kniephos.misatv.ui

import android.webkit.CookieManager
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.kniephos.misatv.ui.m3.Button
import androidx.compose.material3.MaterialTheme
import com.kniephos.misatv.ui.m3.Text
import com.kniephos.misatv.data.DriveRepository
import com.kniephos.misatv.data.HttpClient

/** 网盘扫码登录：内嵌网页扫码，成功后持久化 Cookie；也可手动粘贴 Cookie */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DriveLoginScreen(id: String, onBack: () -> Unit) {
    val account = DriveRepository.account(id)
    var cookie by remember { mutableStateOf(DriveRepository.cookie(id)) }
    var manual by remember { mutableStateOf("") }
    var notice by remember { mutableStateOf("请使用手机扫码登录；若网页无法扫码，可在下方粘贴 Cookie") }
    var revision by remember { mutableStateOf(0) }

    if (account == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("未找到网盘配置") }
        return
    }

    Column(Modifier.fillMaxSize().padding(screenPadding())) {
        TvTopBar("${account.name} · 扫码登录") {
            Button(onClick = onBack) { Text("返回") }
        }
        Text(notice, style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(12.dp))

        AndroidView(
            factory = { ctx ->
                WebView(ctx).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.databaseEnabled = true
                    settings.userAgentString = HttpClient.DEFAULT_UA
                    CookieManager.getInstance().setAcceptCookie(true)
                    webViewClient = object : WebViewClient() {
                        override fun onPageFinished(view: WebView?, url: String?) {
                            if (!url.isNullOrBlank() && DriveRepository.captureFromUrl(id, url)) {
                                notice = "登录成功，会话已保存"
                                cookie = DriveRepository.cookie(id)
                                revision++
                            }
                        }
                    }
                    loadUrl(account.loginUrl)
                }
            },
            modifier = Modifier.fillMaxWidth().weight(1f),
        )

        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = manual, onValueChange = { manual = it },
            label = { Text("手动粘贴 Cookie（可选）") },
            modifier = Modifier.fillMaxWidth().height(90.dp), maxLines = 3,
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent,
                focusedTextColor = Color.White, unfocusedTextColor = Color.White,
            ),
        )
        Spacer(Modifier.height(8.dp))
        FlowRow {
            Button(onClick = {
                if (manual.isNotBlank()) {
                    DriveRepository.saveCookie(id, manual)
                    cookie = DriveRepository.cookie(id)
                    manual = ""
                    notice = "Cookie 已保存"
                    revision++
                }
            }) { Text("保存 Cookie") }
            Spacer(Modifier.width(12.dp))
            Button(onClick = {
                DriveRepository.logout(id)
                cookie = ""; notice = "已退出登录"; revision++
            }) { Text("退出登录") }
            Spacer(Modifier.width(12.dp))
            Text(if (DriveRepository.isLoggedIn(id)) "状态：已连接" else "状态：未登录")
        }
        Spacer(Modifier.height(4.dp))
        Text(if (cookie.isBlank()) "" else "会话长度：${cookie.length} 字符", style = MaterialTheme.typography.bodySmall)
    }
}
