package com.kniephos.misatv.data

import com.kniephos.misatv.model.SiteSource
import com.kniephos.misatv.model.SpiderConfig
import com.kniephos.misatv.spider.SpiderManager
import com.kniephos.misatv.util.AppLog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.URL
import java.util.Locale
import java.util.UUID

data class ConfigImportResult(
    val siteCount: Int,
    val spiderCount: Int,
    val liveCount: Int,
    val message: String,
)

/**
 * TVBox 配置订阅导入。
 * 支持 newwex.json 这类顶层包含 sites / lives / parses / rules / headers / ads 的配置文件。
 */
object ConfigRepository {
    const val NEWWEX_URL = "https://9280.kstore.vip/newwex.json"

    private const val KEY_AUTO_IMPORTED = "cfg_box_config_auto_imported"
    private const val KEY_RAW_CONFIG = "cfg_box_config_raw"
    private const val KEY_LAST_IMPORT = "cfg_box_config_last_import"
    private const val KEY_SHELL_JAR = "spider_shell_jar"
    private const val TAG = "ConfigRepository"

    var shellJar: String
        get() = SettingsStore.get(KEY_SHELL_JAR)
        set(value) = SettingsStore.put(KEY_SHELL_JAR, value.trim())

    suspend fun ensureDefaultImported(): ConfigImportResult? {
        if (SettingsStore.get(KEY_AUTO_IMPORTED) == NEWWEX_URL) return null
        val result = runCatching { importConfig(NEWWEX_URL) }.getOrElse {
            AppLog.e(TAG, "默认配置导入失败：${it.message}", it)
            ConfigImportResult(0, 0, 0, "默认配置导入失败：${it.message.orEmpty()}")
        }
        return result
    }

    suspend fun importConfig(url: String): ConfigImportResult = withContext(Dispatchers.IO) {
        AppLog.i(TAG, "开始导入 TVBox 配置：$url")
        val text = HttpClient.get(url)
        if (text.isBlank()) error("配置内容为空：$url")

        val root = JSONObject(text)
        SettingsStore.put(KEY_RAW_CONFIG, text)

        val headerRules = root.optJSONArray("headers")
        var siteCount = 0
        var spiderCount = 0

        val sites = root.optJSONArray("sites") ?: JSONArray()
        for (i in 0 until sites.length()) {
            val site = sites.optJSONObject(i) ?: continue
            val api = site.optString("api").trim()
            if (api.isEmpty()) continue
            val key = site.optString("key").ifBlank { api }
            val name = site.optString("name").ifBlank { key }
            val id = "box_" + UUID.nameUUIDFromBytes(key.toByteArray(Charsets.UTF_8)).toString()
            val headers = headersFor(api, headerRules)
            SettingsStore.put("cfg_box_ext_$id", site.opt("ext")?.toString().orEmpty())

            if (api.startsWith("csp_", true) || api.contains("Guard", true)) {
                // csp_*Guard 由加固壳 jar 提供，类名即配置里的 api 字段。
                // 未配置壳 jar 时先导入为停用，避免首页反复尝试导致耗时。
                val jar = shellJar
                SpiderManager.save(
                    SpiderConfig(
                        id = id,
                        name = name,
                        type = "jar",
                        url = jar,
                        className = api,
                        enabled = jar.isNotBlank(),
                    ),
                )
                spiderCount++
            } else if (api.startsWith("http", true)) {
                SiteRepository.saveSite(
                    SiteSource(
                        id = id,
                        name = name,
                        api = api,
                        type = if (site.optInt("type") == 3) "json" else "cms",
                        enabled = true,
                        headers = headers,
                    ),
                )
                siteCount++
            } else {
                SpiderManager.save(
                    SpiderConfig(
                        id = id,
                        name = name,
                        type = "jar",
                        url = shellJar,
                        className = api,
                        enabled = shellJar.isNotBlank(),
                    ),
                )
                spiderCount++
            }
        }

        val lives = root.optJSONArray("lives") ?: JSONArray()
        var liveCount = 0
        for (i in 0 until lives.length()) {
            val live = lives.optJSONObject(i) ?: continue
            val liveUrl = live.optString("url").trim()
            if (liveUrl.isBlank()) continue
            liveCount++
            if (LiveRepository.m3uUrl.isBlank() &&
                (liveUrl.contains("m3u", true) || liveUrl.contains("iptv", true))
            ) {
                LiveRepository.m3uUrl = liveUrl
                AppLog.i(TAG, "已启用直播源：${live.optString("name").ifBlank { "未命名直播" }}")
            }
        }

        SettingsStore.put(KEY_RAW_CONFIG, root.toString())
        SettingsStore.put(KEY_AUTO_IMPORTED, url)
        val message = "配置导入完成：站点 $siteCount 个，蜘蛛 $spiderCount 个，直播源 $liveCount 个"
        SettingsStore.put(KEY_LAST_IMPORT, message)
        AppLog.i(TAG, message)
        ConfigImportResult(siteCount, spiderCount, liveCount, message)
    }

    fun rawConfig(): String = SettingsStore.get(KEY_RAW_CONFIG)

    fun lastImportMessage(): String = SettingsStore.get(KEY_LAST_IMPORT)

    /** 直接探测配置地址是否可访问、结构是否正确，结果会写入运行日志。 */
    suspend fun probe(): String = withContext(Dispatchers.IO) {
        runCatching {
            val text = HttpClient.get(NEWWEX_URL)
            val root = JSONObject(text)
            val sites = root.optJSONArray("sites")?.length() ?: 0
            val lives = root.optJSONArray("lives")?.length() ?: 0
            val parses = root.optJSONArray("parses")?.length() ?: 0
            val message = "newwex 连通：HTTP 200，sites=$sites，lives=$lives，parses=$parses，字节=${text.length}"
            AppLog.i(TAG, message)
            message
        }.getOrElse {
            val message = "newwex 连通失败：${it.message.orEmpty()}"
            AppLog.e(TAG, message, it)
            message
        }
    }

    fun applyShellJar(value: String) {
        shellJar = value
        AppLog.i(TAG, "加固壳 JAR 已更新：${shellJar.ifBlank { "空" }}")
    }

    /** 当前是否还有未启用、需要加固壳 jar 的 csp_*Guard 站点 */
    fun pendingCspCount(): Int = SpiderManager.configs().count {
        (it.className.startsWith("csp_", true) || it.className.contains("Guard", true)) && it.url.isBlank()
    }

    private fun headersFor(api: String, rules: JSONArray?): String {
        if (rules == null || rules.length() == 0) return ""
        val host = runCatching { URL(api).host.lowercase(Locale.ROOT) }.getOrDefault("")
        if (host.isBlank()) return ""
        val lines = mutableListOf<String>()
        for (i in 0 until rules.length()) {
            val rule = rules.optJSONObject(i) ?: continue
            val ruleHost = rule.optString("host").lowercase(Locale.ROOT)
            if (ruleHost.isNotBlank() && ruleHost != host && !host.endsWith(ruleHost)) continue
            val header = rule.optJSONObject("header") ?: continue
            val keys = header.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val v = header.optString(k)
                if (k.isNotBlank() && v.isNotBlank()) lines += "$k: $v"
            }
        }
        return lines.distinct().joinToString("\n")
    }
}
