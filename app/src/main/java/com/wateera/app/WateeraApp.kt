package com.wateera.app

import android.app.Application
import com.wateera.app.core.permissions.WateeraPermissionManager
import com.wateera.app.data.work.WateeraBroadcastWorker
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class WateeraApp : Application() {
    override fun onCreate() {
        super.onCreate()
        WateeraPermissionManager.ensureAllNotificationChannels(this)
        WateeraBroadcastWorker.schedulePeriodic(this)
        WateeraBroadcastWorker.checkNow(this)
    }
}
