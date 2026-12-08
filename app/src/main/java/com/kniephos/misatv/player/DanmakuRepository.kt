package com.kniephos.misatv.player

import com.kniephos.misatv.data.HttpClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray

data class Danmaku(
    val time: Float,
    val text: String,
    val color: Int = 0xFFFFFF,
    val mode: Int = 1,
)

/** 弹幕加载：兼容 bilibili XML 与简易 JSON 两种格式 */
object DanmakuRepository {
    suspend fun load(url: String): List<Danmaku> = withContext(Dispatchers.IO) {
        if (url.isBlank()) return@withContext emptyList()
        val text = runCatching { HttpClient.get(url) }.getOrDefault("")
        when {
            text.trimStart().startsWith("<") -> parseXml(text)
            text.trimStart().startsWith("[") -> parseJson(text)
            else -> emptyList()
        }
    }

    fun parseXml(xml: String): List<Danmaku> {
        val result = mutableListOf<Danmaku>()
        Regex("""<d\s+p="([^"]*)"\s*>(.*?)</d>""").findAll(xml).forEach { match ->
            val parts = match.groupValues[1].split(',')
            val time = parts.firstOrNull()?.toFloatOrNull() ?: return@forEach
            val rawColor = parts.getOrNull(3)?.toIntOrNull() ?: 0xFFFFFF
            val text = match.groupValues[2]
                .replace("&amp;", "&").replace("&lt;", "<").replace("&gt;", ">")
                .replace("&quot;", "\"").replace("&apos;", "'")
            result += Danmaku(time, text, rawColor or 0xFF000000.toInt(), parts.getOrNull(1)?.toIntOrNull() ?: 1)
        }
        return result.sortedBy { it.time }
    }

    fun parseJson(json: String): List<Danmaku> = runCatching {
        val arr = JSONArray(json)
        (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            Danmaku(
                time = o.optDouble("time", 0.0).toFloat(),
                text = o.optString("text", o.optString("content")),
                color = runCatching { o.optString("color", "ffffff").toInt(16) }.getOrDefault(0xFFFFFF) or 0xFF000000.toInt(),
                mode = o.optInt("mode", 1),
            )
        }.sortedBy { it.time }
    }.getOrDefault(emptyList())
}
