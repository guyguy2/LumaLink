package com.happypuppy.lumalink.platform

import androidx.compose.runtime.Composable
import kotlinx.datetime.LocalDate

/**
 * Platform audio + haptics contract implemented by Android (SoundPool + VibratorManager)
 * and iOS (AVAudioEngine + UIImpactFeedbackGenerator).
 */
interface SoundEngine {
    fun setSoundEnabled(enabled: Boolean)
    fun setHapticsEnabled(enabled: Boolean)
    fun playStep(stepIndex: Int)
    fun playConnect()
    fun playCut()
    fun playUndo()
    fun playHint()
    fun playLevelComplete(isPerfect: Boolean)
    fun pause()
    fun resume()
    fun release()
}

interface PlatformAppInfo {
    val versionName: String
    val versionCode: Long
    val fullVersionInfo: String
}

interface PlatformExternalActions {
    fun openStoreReview(): Boolean
    fun openUrl(url: String): Boolean
}

expect fun currentLocalDate(): LocalDate

@Composable
expect fun rememberSystemReducedMotion(): Boolean

expect fun logD(tag: String, message: String)
expect fun logW(tag: String, message: String, throwable: Throwable? = null)
expect fun logE(tag: String, message: String, throwable: Throwable? = null)
