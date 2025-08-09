package com.baztech.mi_parada_android

import android.app.Application
import com.baztech.mi_parada_android.utils.Logger

class MiParadaApplication : Application() {
    
    override fun onCreate() {
        super.onCreate()
        
        // Initialize logging system
        Logger.init(this, debugMode = BuildConfig.DEBUG)
        
        // Log app startup
        Logger.info("MiParada app started", Logger.CATEGORY_NAVIGATION)
        Logger.userAction("APP_LAUNCH", mapOf(
            "version" to BuildConfig.VERSION_NAME,
            "buildType" to if (BuildConfig.DEBUG) "debug" else "release"
        ))
    }
}
