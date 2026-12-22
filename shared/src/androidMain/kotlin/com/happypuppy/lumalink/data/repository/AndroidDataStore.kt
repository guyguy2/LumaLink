package com.happypuppy.lumalink.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile

fun createAndroidDataStore(context: Context, name: String): DataStore<Preferences> {
    return PreferenceDataStoreFactory.create(
        produceFile = { context.applicationContext.preferencesDataStoreFile(name) },
    )
}
