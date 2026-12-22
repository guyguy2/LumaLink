package com.happypuppy.lumalink.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import kotlinx.datetime.LocalDate
import platform.Foundation.NSBundle
import platform.Foundation.NSDate
import platform.Foundation.NSLog
import platform.Foundation.NSTimeZone
import platform.Foundation.NSURL
import platform.Foundation.localTimeZone
import platform.Foundation.secondsFromGMT
import platform.Foundation.timeIntervalSince1970
import platform.StoreKit.SKStoreReviewController
import platform.UIKit.UIAccessibilityIsReduceMotionEnabled
import platform.UIKit.UIApplication
import platform.UIKit.UISceneActivationStateForegroundActive
import platform.UIKit.UIWindowScene
import kotlin.math.floor

actual fun currentLocalDate(): LocalDate {
    val utcSeconds = NSDate().timeIntervalSince1970
    val localOffsetSeconds = NSTimeZone.localTimeZone.secondsFromGMT.toDouble()
    val epochDays = floor((utcSeconds + localOffsetSeconds) / 86_400.0).toInt()
    return LocalDate.fromEpochDays(epochDays)
}

@Composable
actual fun rememberSystemReducedMotion(): Boolean =
    remember { UIAccessibilityIsReduceMotionEnabled() }

actual fun logD(tag: String, message: String) {
    NSLog("D/%s: %s", tag, message)
}

actual fun logW(tag: String, message: String, throwable: Throwable?) {
    if (throwable != null) {
        NSLog("W/%s: %s (%s)", tag, message, throwable.message ?: throwable.toString())
    } else {
        NSLog("W/%s: %s", tag, message)
    }
}

actual fun logE(tag: String, message: String, throwable: Throwable?) {
    if (throwable != null) {
        NSLog("E/%s: %s (%s)", tag, message, throwable.message ?: throwable.toString())
    } else {
        NSLog("E/%s: %s", tag, message)
    }
}

class IosAppInfo : PlatformAppInfo {
    override val versionName: String
        get() = (NSBundle.mainBundle.infoDictionary?.get("CFBundleShortVersionString") as? String)
            ?.takeIf { it.isNotBlank() } ?: "1.0.0"

    override val versionCode: Long
        get() = (NSBundle.mainBundle.infoDictionary?.get("CFBundleVersion") as? String)
            ?.toLongOrNull() ?: 1L

    override val fullVersionInfo: String
        get() = "$versionName ($versionCode)"
}

class IosExternalActions : PlatformExternalActions {
    override fun openStoreReview(): Boolean {
        val activeScene = UIApplication.sharedApplication.connectedScenes
            .filterIsInstance<UIWindowScene>()
            .firstOrNull { it.activationState == UISceneActivationStateForegroundActive }
            ?: return false
        SKStoreReviewController.requestReviewInScene(activeScene)
        return true
    }

    override fun openUrl(url: String): Boolean {
        val nsUrl = NSURL.URLWithString(url) ?: return false
        val app = UIApplication.sharedApplication
        if (!app.canOpenURL(nsUrl)) return false
        app.openURL(nsUrl, options = emptyMap<Any?, Any?>(), completionHandler = null)
        return true
    }
}
