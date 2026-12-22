package com.happypuppy.lumalink.data.audio

import com.happypuppy.lumalink.platform.SoundEngine
import com.happypuppy.lumalink.platform.logE
import com.happypuppy.lumalink.platform.logW
import kotlinx.cinterop.ExperimentalForeignApi
import platform.AVFAudio.AVAudioEngine
import platform.AVFAudio.AVAudioFile
import platform.AVFAudio.AVAudioFormat
import platform.AVFAudio.AVAudioPCMBuffer
import platform.AVFAudio.AVAudioPlayerNode
import platform.AVFAudio.AVAudioSession
import platform.AVFAudio.AVAudioSessionCategoryAmbient
import platform.AVFAudio.AVAudioUnitVarispeed
import platform.AVFAudio.setActive
import platform.Foundation.NSBundle
import platform.Foundation.NSURL
import platform.UIKit.UIImpactFeedbackGenerator
import platform.UIKit.UIImpactFeedbackStyle
import platform.UIKit.UINotificationFeedbackGenerator
import platform.UIKit.UINotificationFeedbackType

@OptIn(ExperimentalForeignApi::class)
class IosSoundEngine : SoundEngine {

    companion object {
        private const val TAG = "IosSoundEngine"
        private const val VOICE_COUNT = 6
        private const val SOUNDS_SUBDIR = "Sounds"
    }

    private data class Voice(
        val player: AVAudioPlayerNode,
        val varispeed: AVAudioUnitVarispeed,
    )

    private val engine = AVAudioEngine()
    private val monoFormat = AVAudioFormat(
        standardFormatWithSampleRate = 44_100.0,
        channels = 1u,
    )
    private val voices: List<Voice> = List(VOICE_COUNT) {
        val player = AVAudioPlayerNode()
        val varispeed = AVAudioUnitVarispeed()
        engine.attachNode(player)
        engine.attachNode(varispeed)
        engine.connect(player, to = varispeed, format = monoFormat)
        engine.connect(varispeed, to = engine.mainMixerNode, format = monoFormat)
        Voice(player = player, varispeed = varispeed)
    }

    private var nextVoiceIndex = 0
    private val bufferCache = mutableMapOf<String, AVAudioPCMBuffer>()

    private var soundEnabled = true
    private var hapticsEnabled = true
    private var isPaused = false
    private var isReleased = false

    private val lightImpact = UIImpactFeedbackGenerator(style = UIImpactFeedbackStyle.UIImpactFeedbackStyleLight)
    private val mediumImpact = UIImpactFeedbackGenerator(style = UIImpactFeedbackStyle.UIImpactFeedbackStyleMedium)
    private val notificationFeedback = UINotificationFeedbackGenerator()

    init {
        configureAmbientSession()
        preloadSfx()
        startEngineIfNeeded()
    }

    private fun configureAmbientSession() {
        try {
            val session = AVAudioSession.sharedInstance()
            session.setCategory(AVAudioSessionCategoryAmbient, error = null)
            session.setActive(true, error = null)
        } catch (e: Exception) {
            logW(TAG, "Failed to configure AVAudioSession", e)
        }
    }

    private fun startEngineIfNeeded(): Boolean {
        if (isReleased || isPaused) return false
        if (engine.running) return true
        return try {
            configureAmbientSession()
            engine.prepare()
            engine.startAndReturnError(null)
        } catch (e: Exception) {
            logE(TAG, "Failed to start AVAudioEngine", e)
            false
        }
    }

    private fun preloadSfx() {
        listOf(
            "sfx_step",
            "sfx_connect",
            "sfx_cut",
            "sfx_undo",
            "sfx_hint",
            "sfx_level_complete",
            "sfx_perfect_star",
        ).forEach { loadBundleBuffer(it) }
    }

    private fun loadBundleBuffer(resourceName: String): AVAudioPCMBuffer? {
        bufferCache[resourceName]?.let { return it }
        val url = NSBundle.mainBundle.URLForResource(
            name = resourceName,
            withExtension = "wav",
            subdirectory = SOUNDS_SUBDIR,
        ) ?: NSBundle.mainBundle.URLForResource(
            name = resourceName,
            withExtension = "wav",
        ) ?: run {
            logW(TAG, "Missing bundled sound: $resourceName.wav")
            return null
        }
        return loadUrlBuffer(url)?.also { bufferCache[resourceName] = it }
    }

    private fun loadUrlBuffer(url: NSURL): AVAudioPCMBuffer? {
        return try {
            val file = AVAudioFile(forReading = url, error = null)
            val frameCount = file.length.toUInt()
            if (frameCount == 0u) return null
            val buffer = AVAudioPCMBuffer(
                pCMFormat = file.processingFormat,
                frameCapacity = frameCount,
            )
            if (file.readIntoBuffer(buffer, error = null)) buffer else null
        } catch (e: Exception) {
            logW(TAG, "Failed to decode sound: ${url.path}", e)
            null
        }
    }

    private fun playBuffer(name: String, rate: Float = 1.0f) {
        if (!soundEnabled || isPaused || isReleased) return
        val buffer = loadBundleBuffer(name) ?: return
        if (buffer.format.channelCount != monoFormat.channelCount ||
            buffer.format.sampleRate != monoFormat.sampleRate
        ) {
            return
        }
        if (!startEngineIfNeeded()) return
        val voice = voices[nextVoiceIndex]
        nextVoiceIndex = (nextVoiceIndex + 1) % voices.size
        try {
            voice.player.stop()
            voice.varispeed.rate = rate.coerceIn(0.75f, 1.75f)
            voice.player.scheduleBuffer(buffer, completionHandler = null)
            voice.player.play()
        } catch (e: Exception) {
            logW(TAG, "Failed to play sound $name", e)
        }
    }

    private fun hapticImpact(heavy: Boolean = false) {
        if (!hapticsEnabled || isPaused) return
        val gen = if (heavy) mediumImpact else lightImpact
        gen.prepare()
        gen.impactOccurred()
    }

    private fun hapticNotification(type: UINotificationFeedbackType) {
        if (!hapticsEnabled || isPaused) return
        notificationFeedback.prepare()
        notificationFeedback.notificationOccurred(type)
    }

    override fun setSoundEnabled(enabled: Boolean) {
        soundEnabled = enabled
        if (!enabled) voices.forEach { it.player.stop() }
    }

    override fun setHapticsEnabled(enabled: Boolean) {
        hapticsEnabled = enabled
    }

    override fun playStep(stepIndex: Int) {
        val rate = (0.92f + (stepIndex.coerceIn(0, 12) * 0.055f)).coerceAtMost(1.60f)
        hapticImpact(heavy = false)
        playBuffer("sfx_step", rate = rate)
    }

    override fun playConnect() {
        hapticImpact(heavy = true)
        playBuffer("sfx_connect", rate = 1.0f)
    }

    override fun playCut() {
        hapticImpact(heavy = true)
        playBuffer("sfx_cut", rate = 1.0f)
    }

    override fun playUndo() {
        hapticImpact(heavy = false)
        playBuffer("sfx_undo", rate = 1.0f)
    }

    override fun playHint() {
        hapticImpact(heavy = false)
        playBuffer("sfx_hint", rate = 1.0f)
    }

    override fun playLevelComplete(isPerfect: Boolean) {
        hapticNotification(UINotificationFeedbackType.UINotificationFeedbackTypeSuccess)
        playBuffer(if (isPerfect) "sfx_perfect_star" else "sfx_level_complete", rate = 1.0f)
    }

    override fun pause() {
        isPaused = true
        voices.forEach { it.player.stop() }
        if (engine.running) engine.pause()
    }

    override fun resume() {
        isPaused = false
        startEngineIfNeeded()
    }

    override fun release() {
        isReleased = true
        voices.forEach { it.player.stop() }
        if (engine.running) engine.stop()
        bufferCache.clear()
    }
}
