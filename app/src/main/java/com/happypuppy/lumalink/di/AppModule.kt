package com.happypuppy.lumalink.di

import com.happypuppy.lumalink.data.audio.AndroidSoundEngine
import com.happypuppy.lumalink.data.repository.DataStoreProgressRepository
import com.happypuppy.lumalink.data.repository.DataStoreSettingsRepository
import com.happypuppy.lumalink.data.repository.ProgressRepository
import com.happypuppy.lumalink.data.repository.SettingsRepository
import com.happypuppy.lumalink.data.repository.createAndroidDataStore
import com.happypuppy.lumalink.platform.PlatformAppInfo
import com.happypuppy.lumalink.platform.PlatformExternalActions
import com.happypuppy.lumalink.platform.SoundEngine
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.onClose
import org.koin.core.module.dsl.withOptions
import org.koin.dsl.module

val appModule = module {
    includes(sharedModule)

    single<SettingsRepository> {
        DataStoreSettingsRepository(createAndroidDataStore(androidContext(), "luma_settings"))
    }
    single<ProgressRepository> {
        DataStoreProgressRepository(createAndroidDataStore(androidContext(), "luma_progress"))
    }
    single<SoundEngine> {
        AndroidSoundEngine(androidContext())
    }.withOptions {
        onClose { it?.release() }
    }
    single<PlatformAppInfo> { AndroidAppInfo(androidContext()) }
    single<PlatformExternalActions> { AndroidExternalActions(androidContext()) }
}
