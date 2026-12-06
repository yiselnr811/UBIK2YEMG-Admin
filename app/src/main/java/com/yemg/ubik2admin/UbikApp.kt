package com.yemg.ubik2admin

import android.app.Application
import com.yemg.ubik2admin.core.AppContainer

class UbikApp : Application() {
    lateinit var container: AppContainer
    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.sync.schedulePeriodic()
    }
}
