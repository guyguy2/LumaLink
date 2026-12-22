package com.happypuppy.lumalink

import android.app.Application
import com.happypuppy.lumalink.di.appModule
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

class LumaLinkApp : Application() {
    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidContext(this@LumaLinkApp)
            modules(appModule)
        }
    }
}
