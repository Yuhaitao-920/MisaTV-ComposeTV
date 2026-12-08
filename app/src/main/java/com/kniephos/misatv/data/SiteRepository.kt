package com.kniephos.misatv.data

import com.kniephos.misatv.model.Episode
import com.kniephos.misatv.model.HomeRow
import com.kniephos.misatv.model.PlayProgress
import com.kniephos.misatv.model.SiteSource
import com.kniephos.misatv.model.Vod
import com.kniephos.misatv.util.AppLog
import org.json.JSONArray
import org.json.JSONObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * 资源站点与订阅数据源。
 * 支持 TVBox CMS（api.php）、普通 JSON 订阅、M3U 点播列表；
 * 站点配置与抓取结果都会落盘缓存，离线时仍可浏览上次内容。
 */
object SiteRepository {
    private const val PREFIX_SITE = "cfg_site_"
    private const val KEY_HOME_CACHE = "cache_home_rows"
    private const val KEY_SEARCH_CACHE = "cache_search_"
    private const val KEY_PROGRESS = "progress_"
    private const val SEPARATOR = "::"

    private val defaultSites = listOf(
        SiteSource("demo", "示例数据（内置）", "", "demo", true),
    )

    fun sites(): List<SiteSource> {
        val user = SettingsStore.list(PREFIX_SITE).mapNotNull { runCatching { decodeSite(it) }.getOrNull() }
        return defaultSites + user
    }

    fun saveSite(site: SiteSource) = SettingsStore.putAt(PREFIX_SITE, site.id, encodeSite(site).toString())

    fun deleteSite(id: String) = SettingsStore.removeAt(PREFIX_SITE, id)

    fun toggleSite(id: String): Boolean {
        val site = sites().firstOrNull { it.id == id } ?: return false
        val next = !site.enabled
        saveSite(site.copy(enabled = next))
        return next
    }

    fun encodeSite(s: SiteSource) = JSONObject().apply {
        put("id", s.id); put("name", s.name); put("api", s.api)
        put("type", s.type); put("enabled", s.enabled); put("headers", s.headers)
    }

    fun decodeSite(o: JSONObject) = SiteSource(
        id = o.optString("id"),
        name = o.optString("name", "未命名站点"),
        api = o.optString("api"),
        type = o.optString("type", "cms"),
        enabled = o.optBoolean("enabled", true),
        headers = o.optString("headers"),
    )

    fun decodeSite(raw: String) = decodeSite(JSONObject(raw))

    fun enabledSites(): List<SiteSource> = sites().filter { it.enabled && it.api.isNotBlank() }

    /** 首屏数据：优先读取磁盘缓存，随后由 refreshHome 后台刷新 */
    fun cachedHome(): List<HomeRow> {
        val raw = SettingsStore.get(KEY_HOME_CACHE)
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                HomeRow(o.optString("title"), decodeVods(o.optJSONArray("items")))
            }
        }.getOrDefault(emptyList())
    }

    suspend fun refreshHome(): List<HomeRow> = withContext(Dispatchers.IO) {
        val rows = mutableListOf<HomeRow>()
        for (site in enabledSites()) {
            runCatching {
                val text = HttpClient.get(site.api, HttpClient.parseHeaders(site.headers))
                val vods = parseList(text, site)
                if (vods.isNotEmpty()) {
                    rows += HomeRow(site.name + " · 推荐", vods.take(24))
                    val kinds = vods.map { it.category }.distinct().take(4)
                    kinds.forEach { kind ->
                        val filtered = vods.filter { it.category == kind }.take(24)
                        if (filtered.isNotEmpty()) rows += HomeRow("${site.name} · $kind", filtered)
                    }
                }
            }.onFailure { AppLog.e("SiteRepository", "刷新站点失败：${site.name} (${site.api})", it) }
        }
        if (rows.isNotEmpty()) {
            SettingsStore.put(KEY_HOME_CACHE, encodeRows(rows).toString())
        }
        rows
    }

    suspend fun search(query: String): List<Vod> = withContext(Dispatchers.IO) {
        if (query.isBlank()) return@withContext emptyList()
        val result = mutableListOf<Vod>()
        for (site in enabledSites()) {
            runCatching {
                val sep = if (site.api.contains('?')) '&' else '?'
                val url = "${site.api}${sep}wd=${java.net.URLEncoder.encode(query, "UTF-8")}"
                result += parseList(HttpClient.get(url, HttpClient.parseHeaders(site.headers)), site)
            }.onFailure { AppLog.e("SiteRepository", "搜索失败：${site.name} 关键词=$query", it) }
        }
        if (result.isNotEmpty()) {
            SettingsStore.put(KEY_SEARCH_CACHE + query, encodeVods(result).toString())
        }
        result
    }

    fun cachedSearch(query: String): List<Vod> {
        val raw = SettingsStore.get(KEY_SEARCH_CACHE + query)
        if (raw.isBlank()) return emptyList()
        return runCatching { decodeVods(JSONArray(raw)) }.getOrDefault(emptyList())
    }

    suspend fun detail(id: String): Vod? = withContext(Dispatchers.IO) {
        val (siteId, rawId) = splitId(id)
        val site = enabledSites().firstOrNull { it.id == siteId } ?: return@withContext null
        runCatching {
            val sep = if (site.api.contains('?')) '&' else '?'
            val url = "${site.api}${sep}id=${java.net.URLEncoder.encode(rawId, "UTF-8")}"
            parseList(HttpClient.get(url, HttpClient.parseHeaders(site.headers)), site).firstOrNull()
        }.onFailure { AppLog.e("SiteRepository", "详情读取失败：$id", it) }.getOrNull()
    }

    suspend fun playUrl(id: String, episode: Int): String? = withContext(Dispatchers.IO) {
        val (siteId, rawId) = splitId(id)
        val site = enabledSites().firstOrNull { it.id == siteId } ?: return@withContext null
        runCatching {
            val sep = if (site.api.contains('?')) '&' else '?'
            val url = "${site.api}${sep}id=${java.net.URLEncoder.encode(rawId, "UTF-8")}&play=$episode"
            val text = HttpClient.get(url, HttpClient.parseHeaders(site.headers))
            parsePlayUrl(text).firstOrNull()?.url
        }.onFailure { AppLog.e("SiteRepository", "播放地址解析失败：$id 第 $episode 集", it) }.getOrNull()
    }

    fun splitId(id: String): Pair<String, String> {
        val idx = id.indexOf(SEPARATOR)
        return if (idx > 0) id.substring(0, idx) to id.substring(idx + 2) else "demo" to id
    }

    fun parseList(text: String, site: SiteSource): List<Vod> {
        if (text.isBlank()) return emptyList()
        return try {
            val trimmed = text.trim()
            val arr = when {
                trimmed.startsWith("[") -> JSONArray(trimmed)
                trimmed.startsWith("{") -> {
                    val obj = JSONObject(trimmed)
                    obj.optJSONArray("list")
                        ?: obj.optJSONArray("vods")
                        ?: obj.optJSONArray("data")
                        ?: return emptyList()
                }
                else -> return emptyList()
            }
            (0 until arr.length()).mapNotNull { i ->
                runCatching {
                    val o = arr.optJSONObject(i) ?: return@runCatching null
                    val rawId = o.optString("vod_id").ifBlank { o.optString("id").ifBlank { o.optString("title") } }
                    if (rawId.isBlank()) return@runCatching null
                    val title = o.optString("vod_name").ifBlank { o.optString("title").ifBlank { o.optString("name") } }
                    val playRaw = o.optString("vod_play_url").ifBlank { o.optString("play_url").ifBlank { o.optString("url") } }
                    val episodes = if (playRaw.startsWith("[")) {
                        val ea = JSONArray(playRaw)
                        (0 until ea.length()).mapNotNull { j ->
                            val e = ea.optJSONObject(j) ?: return@mapNotNull null
                            Episode(j + 1, e.optString("title", "第${j + 1}集"), e.optString("url"))
                        }
                    } else parsePlayUrl(playRaw)
                    Vod(
                        id = site.id + SEPARATOR + rawId,
                        title = title,
                        subtitle = o.optString("vod_remarks").ifBlank { o.optString("subtitle", o.optString("year", "")) },
                        cover = o.optString("vod_pic").ifBlank { o.optString("cover", o.optString("pic", "")) },
                        category = o.optString("type_name").ifBlank { o.optString("category", "影视") },
                        year = o.optString("vod_year").ifBlank { o.optString("year", "") },
                        rating = o.optString("vod_score").ifBlank { o.optString("rating", "") },
                        description = o.optString("vod_content").ifBlank { o.optString("description", "") },
                        episodes = episodes,
                    )
                }.getOrNull()
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun parsePlayUrl(raw: String): List<Episode> {
        if (raw.isBlank()) return emptyList()
        return raw.split('#')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .mapIndexed { i, part ->
                val pieces = part.split('$', limit = 2)
                if (pieces.size == 2) {
                    Episode(i + 1, pieces[0].trim().ifBlank { "第${i + 1}集" }, pieces[1].trim())
                } else {
                    Episode(i + 1, "第${i + 1}集", part)
                }
            }
    }

    fun encodeVods(vods: List<Vod>): JSONArray = JSONArray().apply {
        vods.forEach { v ->
            put(JSONObject().apply {
                put("id", v.id); put("title", v.title); put("subtitle", v.subtitle)
                put("cover", v.cover); put("category", v.category); put("year", v.year)
                put("rating", v.rating); put("description", v.description)
                put("episodes", JSONArray().apply {
                    v.episodes.forEach { e ->
                        put(JSONObject().apply {
                            put("index", e.index); put("title", e.title); put("url", e.url)
                        })
                    }
                })
            })
        }
    }

    fun decodeVods(arr: JSONArray?): List<Vod> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            runCatching {
                val o = arr.getJSONObject(i)
                val eps = o.optJSONArray("episodes")
                Vod(
                    id = o.optString("id"),
                    title = o.optString("title"),
                    subtitle = o.optString("subtitle"),
                    cover = o.optString("cover"),
                    category = o.optString("category"),
                    year = o.optString("year"),
                    rating = o.optString("rating"),
                    description = o.optString("description"),
                    episodes = if (eps == null) emptyList() else (0 until eps.length()).mapNotNull { j ->
                        val e = eps.optJSONObject(j) ?: return@mapNotNull null
                        Episode(e.optInt("index", j + 1), e.optString("title"), e.optString("url"))
                    },
                )
            }.getOrNull()
        }
    }

    private fun encodeRows(rows: List<HomeRow>): JSONArray = JSONArray().apply {
        rows.forEach { put(JSONObject().apply { put("title", it.title); put("items", encodeVods(it.items)) }) }
    }

    fun saveProgress(vodId: String, episode: Int, position: Long, duration: Long) {
        val p = PlayProgress(vodId, episode, position, duration, System.currentTimeMillis())
        SettingsStore.put(
            KEY_PROGRESS + vodId,
            JSONObject().apply {
                put("vodId", p.vodId); put("episode", p.episode); put("position", p.position)
                put("duration", p.duration); put("updatedAt", p.updatedAt)
            }.toString(),
        )
    }

    fun progressFor(vodId: String): PlayProgress? {
        val raw = SettingsStore.get(KEY_PROGRESS + vodId)
        if (raw.isBlank()) return null
        return runCatching {
            val o = JSONObject(raw)
            PlayProgress(
                o.optString("vodId"), o.optInt("episode"), o.optLong("position"),
                o.optLong("duration"), o.optLong("updatedAt"),
            )
        }.getOrNull()
    }

    fun historyIds(): List<String> = SettingsStore.all()
        .filterKeys { it.startsWith(KEY_PROGRESS) }
        .values.filterIsInstance<String>()
        .mapNotNull { runCatching { JSONObject(it).optString("vodId") }.getOrNull() }
        .sortedByDescending { runCatching { JSONObject(SettingsStore.get(KEY_PROGRESS + it)).optLong("updatedAt") }.getOrDefault(0L) }

    fun clearHistory() {
        SettingsStore.all().keys.filter { it.startsWith(KEY_PROGRESS) }.forEach(SettingsStore::remove)
    }
}
