package com.happypuppy.lumalink.util

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build

object AppVersionInfo {
    fun getVersionName(context: Context): String {
        return getPackageInfo(context)?.versionName?.takeIf { it.isNotBlank() } ?: "1.0.0"
    }

    fun getVersionCode(context: Context): Long {
        return getPackageInfo(context)?.longVersionCode ?: 1L
    }

    fun getFullVersionInfo(context: Context): String {
        return "${getVersionName(context)} (${getVersionCode(context)})"
    }

    private fun getPackageInfo(context: Context) = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.getPackageInfo(
                context.packageName,
                PackageManager.PackageInfoFlags.of(0L),
            )
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(context.packageName, 0)
        }
    }.getOrNull()
}
