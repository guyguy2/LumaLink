package com.happypuppy.lumalink.di

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.core.net.toUri
import com.happypuppy.lumalink.platform.PlatformAppInfo
import com.happypuppy.lumalink.platform.PlatformExternalActions
import com.happypuppy.lumalink.util.AppVersionInfo

class AndroidAppInfo(
    private val context: Context,
) : PlatformAppInfo {
    override val versionName: String
        get() = AppVersionInfo.getVersionName(context)

    override val versionCode: Long
        get() = AppVersionInfo.getVersionCode(context)

    override val fullVersionInfo: String
        get() = AppVersionInfo.getFullVersionInfo(context)
}

class AndroidExternalActions(
    private val context: Context,
) : PlatformExternalActions {
    override fun openStoreReview(): Boolean {
        val pkg = context.packageName
        return launchUri("market://details?id=$pkg") ||
            launchUri("https://play.google.com/store/apps/details?id=$pkg")
    }

    override fun openUrl(url: String): Boolean = launchUri(url)

    private fun launchUri(uri: String): Boolean {
        return try {
            val intent = Intent(Intent.ACTION_VIEW, uri.toUri()).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
    }
}
