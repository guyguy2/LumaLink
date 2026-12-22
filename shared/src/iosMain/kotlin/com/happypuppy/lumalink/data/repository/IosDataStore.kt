package com.happypuppy.lumalink.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import kotlinx.cinterop.ExperimentalForeignApi
import okio.Path.Companion.toPath
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDomainMask

@OptIn(ExperimentalForeignApi::class)
private fun iosDocumentsDirectory(): String {
    val dir = NSFileManager.defaultManager.URLForDirectory(
        directory = NSDocumentDirectory,
        inDomain = NSUserDomainMask,
        appropriateForURL = null,
        create = true,
        error = null,
    )
    return requireNotNull(dir?.path) { "Unable to resolve iOS Documents directory" }
}

@OptIn(ExperimentalForeignApi::class)
fun createIosDataStore(name: String): DataStore<Preferences> {
    val filePath = "${iosDocumentsDirectory()}/$name.preferences_pb"
    return PreferenceDataStoreFactory.createWithPath(
        produceFile = { filePath.toPath() },
    )
}
