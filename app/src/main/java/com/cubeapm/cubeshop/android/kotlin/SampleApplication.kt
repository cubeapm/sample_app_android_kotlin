package com.cubeapm.cubeshop.android.kotlin

import android.app.Application
import android.util.Log
import com.newrelic.agent.android.NewRelic

class SampleApplication : Application() {
    override fun onCreate() {
        super.onCreate()

        if (BuildConfig.NEW_RELIC_APP_TOKEN.isEmpty() || BuildConfig.NEW_RELIC_COLLECTOR.isEmpty()) {
            Log.w(TAG, "New Relic is not configured: set newrelic.appToken and newrelic.collectorAddress in local.properties")
            return
        }
        // Send everything (data and crash reports) to CubeAPM.
        NewRelic.withApplicationToken(BuildConfig.NEW_RELIC_APP_TOKEN)
            .usingCollectorAddress(BuildConfig.NEW_RELIC_COLLECTOR)
            .usingCrashCollectorAddress(BuildConfig.NEW_RELIC_COLLECTOR)
            .start(this)
    }
}
