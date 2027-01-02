package com.vyra.browser

import android.app.Application
import com.google.android.gms.ads.MobileAds

class VyraApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // Ads SDK — background init (app start slow na ho)
        Thread {
            runCatching { MobileAds.initialize(this) }
        }.start()
    }
}
