package com.kniephos.misatv.data

import android.webkit.CookieManager
import com.kniephos.misatv.model.DriveAccount

/** 网盘账户与 Cookie 会话管理。扫码通过后由 WebView 写入 Cookie，这里负责持久化与回放。 */
object DriveRepository {
    private const val PREFIX = "drive_cookie_"
    private const val PREFIX_CUSTOM = "cfg_drive_"

    val defaults = listOf(
        DriveAccount("quark", "夸克网盘", "https://pan.quark.cn/"),
        DriveAccount("baidu", "百度网盘", "https://pan.baidu.com/"),
        DriveAccount("aliyun", "阿里云盘", "https://www.aliyundrive.com/"),
        DriveAccount("189", "天翼云盘", "https://cloud.189.cn/"),
    )

    fun accounts(): List<DriveAccount> = defaults + SettingsStore.list(PREFIX_CUSTOM).mapNotNull {
        runCatching {
            val o = org.json.JSONObject(it)
            DriveAccount(
                o.optString("id"), o.optString("name", "自定义网盘"),
                o.optString("loginUrl"), o.optString("cookie"),
            )
        }.getOrNull()
    }

    fun save(account: DriveAccount) = SettingsStore.putAt(
        PREFIX_CUSTOM, account.id, org.json.JSONObject().apply {
            put("id", account.id); put("name", account.name)
            put("loginUrl", account.loginUrl); put("cookie", account.cookie)
        }.toString(),
    )

    fun account(id: String): DriveAccount? = accounts().firstOrNull { it.id == id }

    fun cookie(id: String): String = SettingsStore.get(PREFIX + id)

    fun isLoggedIn(id: String): Boolean = cookie(id).isNotBlank()

    fun saveCookie(id: String, raw: String) {
        val normalized = raw.trim().removePrefix("Cookie:").removePrefix("cookie:").trim()
        SettingsStore.put(PREFIX + id, normalized)
    }

    fun logout(id: String) {
        SettingsStore.remove(PREFIX + id)
        runCatching { CookieManager.getInstance().removeAllCookies(null) }
    }

    /** 将已保存的 Cookie 转换为播放器可用的请求头 */
    fun cookieHeaders(id: String): Map<String, String> {
        val raw = cookie(id)
        if (raw.isBlank()) return emptyMap()
        val pairs = raw.split(';').map { it.trim() }.filter { it.contains('=') }
        return mapOf("Cookie" to pairs.joinToString("; "))
    }

    /** WebView 完成一次导航后尝试提取 Cookie；只在出现会话特征时保存 */
    fun captureFromUrl(id: String, url: String): Boolean {
        val all = runCatching { CookieManager.getInstance().getCookie(url).orEmpty() }.getOrDefault("")
        if (all.length < 40) return false
        val sessionLike = listOf("token", "cookie", "uid", "stoken", "login", "session")
            .any { all.contains(it, true) }
        if (!sessionLike) return false
        saveCookie(id, all)
        return true
    }
}
