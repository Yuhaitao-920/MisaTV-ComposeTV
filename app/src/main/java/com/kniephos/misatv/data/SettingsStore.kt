package com.kniephos.misatv.data

import android.content.Context
import android.content.SharedPreferences

object SettingsStore {
    private lateinit var prefs: SharedPreferences

    fun init(context: Context) {
        prefs = context.applicationContext.getSharedPreferences("misatv_native", Context.MODE_PRIVATE)
    }

    fun get(key: String, default: String = ""): String = prefs.getString(key, default) ?: default

    fun put(key: String, value: String) {
        prefs.edit().putString(key, value).apply()
    }

    fun toggle(key: String, default: Boolean = false): Boolean {
        val next = !get(key, default.toString()).toBoolean()
        put(key, next.toString())
        return next
    }

    fun bool(key: String, default: Boolean = false): Boolean = get(key, default.toString()).toBoolean()

    fun remove(key: String) {
        prefs.edit().remove(key).apply()
    }

    fun all(): Map<String, *> = prefs.all

    /** 读取同一前缀下保存的 JSON 对象字符串，用于站点 / 蜘蛛 / 网盘配置列表 */
    fun list(prefix: String): List<String> =
        prefs.all.filterKeys { it.startsWith(prefix) }.values.filterIsInstance<String>()

    /** 用前缀 + id 的形式保存一个配置对象，避免整表覆盖 */
    fun putAt(prefix: String, id: String, value: String) = put(prefix + id, value)

    fun removeAt(prefix: String, id: String) = remove(prefix + id)
}
