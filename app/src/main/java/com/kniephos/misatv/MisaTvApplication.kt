package com.kniephos.misatv

import android.app.Application
import com.kniephos.misatv.data.SettingsStore
import com.kniephos.misatv.spider.SpiderManager

class MisaTvApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        SettingsStore.init(this)
        SpiderManager.init(this)
    }
}
