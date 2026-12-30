package com.wateera.app

import android.app.Application
import com.wateera.app.data.work.WateeraBroadcastWorker
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class WateeraApp : Application() {
    override fun onCreate() {
        super.onCreate()
        WateeraBroadcastWorker.schedulePeriodic(this)
        WateeraBroadcastWorker.checkNow(this)
    }
}
