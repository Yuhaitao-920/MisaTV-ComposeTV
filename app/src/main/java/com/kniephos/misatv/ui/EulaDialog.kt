package com.kniephos.misatv.ui

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import com.kniephos.misatv.data.SettingsStore
import com.kniephos.misatv.ui.m3.Button
import com.kniephos.misatv.ui.m3.Text

private val eulaTerms = listOf(
    "本软件是本地播放器与信息聚合客户端，仅用于个人学习、研究与技术交流，不提供、不存储、不分发任何音视频内容。",
    "软件不内置任何影视源、解析接口或直播源。所有订阅源、直播源均由你自行提供，其内容与合法性由你自行负责。",
    "请遵守你所在地区的法律法规及内容服务条款，不得将本软件用于商业用途或任何违法用途。",
    "使用本软件产生的一切后果由你自行承担；开发者不对第三方内容的可用性、合法性或安全性负责。",
    "软件无账号、无遥测，数据只保存在本机。",
)

@Composable
fun EulaDialog(onAccept: () -> Unit) {
    AlertDialog(
        onDismissRequest = {},
        title = { Text("用户协议与免责声明") },
        text = {
            androidx.compose.foundation.layout.Column {
                Text("欢迎使用 MisaTV。开始使用前，请阅读并同意以下条款：", style = MaterialTheme.typography.bodyMedium)
                eulaTerms.forEachIndexed { index, term ->
                    Text("${index + 1}. $term", style = MaterialTheme.typography.bodySmall)
                }
                Text("点击「同意并继续」即表示你已阅读并同意以上条款。", style = MaterialTheme.typography.labelSmall)
            }
        },
        confirmButton = {
            Button(onClick = {
                SettingsStore.put("eula_accepted", "true")
                onAccept()
            }) { Text("同意并继续") }
        },
    )
}
