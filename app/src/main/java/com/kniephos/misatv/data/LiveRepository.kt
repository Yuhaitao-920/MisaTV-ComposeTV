package com.kniephos.misatv.data

import android.util.Xml
import com.kniephos.misatv.model.EpgProgram
import com.kniephos.misatv.model.LiveChannel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import java.io.StringReader
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

/** 直播源（M3U）与节目单（XMLTV）解析、缓存与查询 */
object LiveRepository {
    private const val KEY_M3U = "live_m3u_url"
    private const val KEY_EPG = "live_epg_url"
    private const val KEY_EPG_CACHE = "cache_epg"

    var m3uUrl: String
        get() = SettingsStore.get(KEY_M3U)
        set(value) = SettingsStore.put(KEY_M3U, value)

    var epgUrl: String
        get() = SettingsStore.get(KEY_EPG)
        set(value) = SettingsStore.put(KEY_EPG, value)

    suspend fun fetchChannels(): List<LiveChannel> = withContext(Dispatchers.IO) {
        if (m3uUrl.isBlank()) return@withContext emptyList()
        runCatching { parseM3u(HttpClient.get(m3uUrl)) }.getOrDefault(emptyList())
    }

    fun parseM3u(text: String): List<LiveChannel> {
        val lines = text.lineSequence().map { it.trim() }.toList()
        val result = mutableListOf<LiveChannel>()
        var extinf: String? = null
        lines.forEachIndexed { index, line ->
            when {
                line.startsWith("#EXTINF:") -> extinf = line
                line.isBlank() || line.startsWith("#") -> Unit
                line.startsWith("http", true) || line.startsWith("rtsp", true) || line.endsWith(".m3u8") -> {
                    val info = extinf.orEmpty()
                    val attrs = attrs(info)
                    val name = info.substringAfterLast(',', "").trim()
                        .ifBlank { attrs["tvg-name"].orEmpty() }
                        .ifBlank { "频道 ${index + 1}" }
                    result += LiveChannel(
                        id = attrs["tvg-id"].ifNullOrBlank(name),
                        name = name,
                        group = attrs["group-title"].ifNullOrBlank("默认"),
                        url = line,
                        logo = attrs["tvg-logo"].orEmpty(),
                    )
                    extinf = null
                }
            }
        }
        return result
    }

    private fun String?.ifNullOrBlank(fallback: String): String = if (isNullOrBlank()) fallback else this!!

    /** 从 #EXTINF 行提取 key="value" 形式的属性 */
    fun attrs(line: String): Map<String, String> {
        val map = mutableMapOf<String, String>()
        val regex = Regex("""([\w-]+)="([^"]*)"""")
        regex.findAll(line).forEach { map[it.groupValues[1]] = it.groupValues[2] }
        return map
    }

    suspend fun fetchEpg(): List<EpgProgram> = withContext(Dispatchers.IO) {
        if (epgUrl.isBlank()) return@withContext cachedEpg()
        val programs = runCatching { parseXmltv(HttpClient.get(epgUrl)) }.getOrDefault(emptyList())
        if (programs.isNotEmpty()) {
            SettingsStore.put(KEY_EPG_CACHE, encode(programs).toString())
        }
        programs.ifEmpty { cachedEpg() }
    }

    fun cachedEpg(): List<EpgProgram> {
        val raw = SettingsStore.get(KEY_EPG_CACHE)
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                EpgProgram(
                    o.optString("channelId"), o.optString("title"),
                    o.optLong("start"), o.optLong("end"), o.optString("description"),
                )
            }
        }.getOrDefault(emptyList())
    }

    fun encode(programs: List<EpgProgram>): JSONArray = JSONArray().apply {
        programs.forEach { p ->
            put(JSONObject().apply {
                put("channelId", p.channelId); put("title", p.title)
                put("start", p.start); put("end", p.end); put("description", p.description)
            })
        }
    }

    private val xmltvFormat = SimpleDateFormat("yyyyMMddHHmmss Z", Locale.CHINA).apply {
        timeZone = TimeZone.getDefault()
        isLenient = true
    }

    fun parseXmltv(xml: String): List<EpgProgram> {
        val parser = Xml.newPullParser()
        parser.setInput(StringReader(xml))
        val result = mutableListOf<EpgProgram>()
        var channel = ""
        var start = 0L
        var stop = 0L
        var title = ""
        var desc = ""
        var currentTag = ""
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> when (parser.name) {
                    "programme" -> {
                        channel = parser.getAttributeValue(null, "channel").orEmpty()
                        start = runCatching { xmltvFormat.parse(parser.getAttributeValue(null, "start").orEmpty())?.time ?: 0L }.getOrDefault(0L)
                        stop = runCatching { xmltvFormat.parse(parser.getAttributeValue(null, "stop").orEmpty())?.time ?: 0L }.getOrDefault(0L)
                        title = ""; desc = ""
                    }
                    "title", "desc" -> currentTag = parser.name
                }
                XmlPullParser.TEXT -> {
                    val text = parser.text?.trim().orEmpty()
                    if (text.isNotEmpty()) {
                        if (currentTag == "title" && title.isEmpty()) title = text
                        if (currentTag == "desc" && desc.isEmpty()) desc = text
                    }
                }
                XmlPullParser.END_TAG -> {
                    if (parser.name == "title" || parser.name == "desc") currentTag = ""
                    if (parser.name == "programme" && start > 0 && stop > start) {
                        result += EpgProgram(channel, title.ifBlank { "未知节目" }, start, stop, desc)
                    }
                }
            }
            event = parser.next()
        }
        return result
    }

    fun currentProgram(channelId: String, programs: List<EpgProgram>, now: Long = System.currentTimeMillis()): EpgProgram? =
        programs.firstOrNull { it.channelId.equals(channelId, true) && now in it.start..it.end }

    fun upcoming(channelId: String, programs: List<EpgProgram>, limit: Int = 4): List<EpgProgram> {
        val now = System.currentTimeMillis()
        return programs.filter { it.channelId.equals(channelId, true) && it.end > now }
            .sortedBy { it.start }.take(limit)
    }
}
