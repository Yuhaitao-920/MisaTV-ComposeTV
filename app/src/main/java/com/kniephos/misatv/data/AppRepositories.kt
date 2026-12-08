package com.kniephos.misatv.data

import com.kniephos.misatv.model.HomeRow
import com.kniephos.misatv.model.SiteConfig
import com.kniephos.misatv.model.Vod

/**
 * UI 统一读取入口：本地缓存优先、示例数据兜底，
 * 远程数据由 [refreshHome] / [searchRemote] 在后台刷新。
 */
object AppRepositories {
    private const val KEY_FAV = "fav_"
    private const val KEY_DOWNLOAD = "dl_"
    private val runtime = mutableMapOf<String, Vod>()
    private val injectedRows = mutableListOf<HomeRow>()

    fun homeRows(): List<HomeRow> {
        val cached = SiteRepository.cachedHome()
        val source = if (cached.isNotEmpty()) cached else injectedRows.ifEmpty { homeRows }
        return source.also { rows -> rows.forEach { row -> row.items.forEach { runtime[it.id] = it } } }
    }

    suspend fun refreshHome(): List<HomeRow> {
        val rows = SiteRepository.refreshHome()
        if (rows.isNotEmpty()) {
            injectedRows.clear()
            injectedRows.addAll(rows)
            rows.forEach { row -> row.items.forEach { runtime[it.id] = it } }
        }
        return rows
    }

    fun detail(id: String): Vod? = runtime[id] ?: sampleVods.find { it.id == id }

    suspend fun detailRemote(id: String): Vod? {
        SiteRepository.detail(id)?.let { runtime[id] = it; return it }
        return detail(id)
    }

    fun search(query: String): List<Vod> {
        if (query.isBlank()) return emptyList()
        val remote = SiteRepository.cachedSearch(query)
        val base = if (remote.isNotEmpty()) remote else sampleVods
        return base.filter { it.title.contains(query, true) || it.category.contains(query, true) || remote.isNotEmpty() }
            .also { it.forEach { vod -> runtime[vod.id] = vod } }
    }

    suspend fun searchRemote(query: String): List<Vod> {
        val result = SiteRepository.search(query)
        if (result.isEmpty()) return search(query)
        result.forEach { runtime[it.id] = it }
        return result
    }

    fun byCategory(category: String): List<Vod> {
        val all = homeRows().flatMap { it.items }.distinctBy { it.id }
        return if (category == "全部") all else all.filter { it.category == category }.ifEmpty { all }
    }

    fun categories(): List<String> =
        listOf("全部") + homeRows().flatMap { it.items }.map { it.category }.distinct().take(12)

    fun sites(): List<SiteConfig> = sampleSites

    fun history(): List<Vod> {
        val ids = SiteRepository.historyIds()
        return ids.mapNotNull { runtime[it] ?: detail(it) }.ifEmpty { sampleVods.take(10) }
    }

    fun favoriteIds(): List<String> = SettingsStore.all()
        .filter { (k, v) -> k.startsWith(KEY_FAV) && v == true }
        .keys.map { it.removePrefix(KEY_FAV) }

    fun favorites(): List<Vod> = favoriteIds().mapNotNull { runtime[it] ?: detail(it) }

    fun toggleFavorite(id: String): Boolean {
        val key = KEY_FAV + id
        val next = !SettingsStore.bool(key)
        SettingsStore.put(key, next.toString())
        return next
    }

    fun downloadIds(): List<String> = SettingsStore.all()
        .filter { (k, v) -> k.startsWith(KEY_DOWNLOAD) && v == true }
        .keys.map { it.removePrefix(KEY_DOWNLOAD) }

    fun downloads(): List<Vod> = downloadIds().mapNotNull { runtime[it] ?: detail(it) }

    fun toggleDownload(id: String): Boolean {
        val key = KEY_DOWNLOAD + id
        val next = !SettingsStore.bool(key)
        SettingsStore.put(key, next.toString())
        return next
    }
}
