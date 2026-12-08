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
}
