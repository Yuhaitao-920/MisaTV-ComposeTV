package com.kniephos.misatv

import android.app.Application
import com.kniephos.misatv.data.SettingsStore
import com.kniephos.misatv.spider.SpiderManager
import com.kniephos.misatv.util.AppLog

class MisaTvApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        AppLog.init(this)
        SettingsStore.init(this)
        SpiderManager.init(this)
        AppLog.i("MisaTvApplication", "应用启动，完成设置 / 蜘蛛 / 日志初始化")
    }
}
