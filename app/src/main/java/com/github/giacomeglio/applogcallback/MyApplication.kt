package com.github.giacomeglio.applogcallback

import android.app.Application
import android.os.Build
import com.github.giacomeglio.liblogcallback.LogSingleton

class MyApplication : Application() {

    override fun onCreate() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val singleton = LogSingleton.getInstance()
            singleton.initialize(applicationContext, true, 3)
            singleton.setMinimumPriority('I')
            singleton.startLogger()
        }
        super.onCreate()
    }
}