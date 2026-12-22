package com.happypuppy.lumalink.di

import com.happypuppy.lumalink.data.audio.IosSoundEngine
import com.happypuppy.lumalink.data.repository.DataStoreProgressRepository
import com.happypuppy.lumalink.data.repository.DataStoreSettingsRepository
import com.happypuppy.lumalink.data.repository.ProgressRepository
import com.happypuppy.lumalink.data.repository.SettingsRepository
import com.happypuppy.lumalink.data.repository.createIosDataStore
import com.happypuppy.lumalink.platform.IosAppInfo
import com.happypuppy.lumalink.platform.IosExternalActions
import com.happypuppy.lumalink.platform.PlatformAppInfo
import com.happypuppy.lumalink.platform.PlatformExternalActions
import com.happypuppy.lumalink.platform.SoundEngine
import org.koin.core.context.startKoin
import org.koin.dsl.module

private var iosKoinInitialized = false

val iosModule = module {
    includes(sharedModule)

    single<SettingsRepository> {
        DataStoreSettingsRepository(createIosDataStore("luma_settings"))
    }
    single<ProgressRepository> {
        DataStoreProgressRepository(createIosDataStore("luma_progress"))
    }
    single<SoundEngine> { IosSoundEngine() }
    single<PlatformAppInfo> { IosAppInfo() }
    single<PlatformExternalActions> { IosExternalActions() }
}

fun initIosKoin() {
    if (iosKoinInitialized) return
    startKoin {
        modules(iosModule)
    }
    iosKoinInitialized = true
}
