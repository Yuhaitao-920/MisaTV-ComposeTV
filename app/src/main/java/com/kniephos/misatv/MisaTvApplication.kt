package com.kniephos.misatv

import android.app.Application
import com.kniephos.misatv.data.SettingsStore

class MisaTvApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        SettingsStore.init(this)
    }
}
