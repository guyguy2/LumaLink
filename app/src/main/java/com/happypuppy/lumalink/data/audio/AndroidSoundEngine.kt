package com.happypuppy.lumalink.data.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import com.happypuppy.lumalink.R
import com.happypuppy.lumalink.platform.SoundEngine

class AndroidSoundEngine(
    context: Context,
) : SoundEngine {

    companion object {
        private const val TAG = "AndroidSoundEngine"
    }

    private val appContext = context.applicationContext
    private val vibrator: Vibrator? = runCatching {
        val manager = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        manager?.defaultVibrator
    }.getOrNull()

    private val soundPool: SoundPool? = runCatching {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        SoundPool.Builder()
            .setMaxStreams(6)
            .setAudioAttributes(attrs)
            .build()
    }.onFailure { Log.w(TAG, "SoundPool init failed", it) }.getOrNull()

    private val loadedIds = mutableSetOf<Int>()
    private val stepId: Int
    private val connectId: Int
    private val cutId: Int
    private val undoId: Int
    private val hintId: Int
    private val completeId: Int
    private val perfectId: Int

    @Volatile
    private var soundEnabled = true

    @Volatile
    private var hapticsEnabled = true

    @Volatile
    private var isPaused = false

    @Volatile
    private var isReleased = false

    init {
        soundPool?.setOnLoadCompleteListener { _, sampleId, status ->
            if (status == 0) {
                synchronized(loadedIds) { loadedIds.add(sampleId) }
            }
        }
        stepId = loadRaw(R.raw.sfx_step)
        connectId = loadRaw(R.raw.sfx_connect)
        cutId = loadRaw(R.raw.sfx_cut)
        undoId = loadRaw(R.raw.sfx_undo)
        hintId = loadRaw(R.raw.sfx_hint)
        completeId = loadRaw(R.raw.sfx_level_complete)
        perfectId = loadRaw(R.raw.sfx_perfect_star)
    }

    private fun loadRaw(resId: Int): Int {
        return runCatching { soundPool?.load(appContext, resId, 1) ?: 0 }
            .onFailure { Log.w(TAG, "Failed to load raw sound $resId", it) }
            .getOrDefault(0)
    }

    private fun play(sampleId: Int, volume: Float = 0.85f, rate: Float = 1.0f) {
        if (!soundEnabled || isPaused || isReleased || sampleId == 0) return
        val ready = synchronized(loadedIds) { sampleId in loadedIds }
        if (!ready) return
        runCatching {
            soundPool?.play(sampleId, volume, volume, 1, 0, rate.coerceIn(0.75f, 1.75f))
        }
    }

    private fun vibrate(effect: VibrationEffect) {
        if (!hapticsEnabled || isPaused) return
        runCatching {
            val v = vibrator ?: return
            if (v.hasVibrator()) {
                v.vibrate(effect)
            }
        }
    }

    override fun setSoundEnabled(enabled: Boolean) {
        soundEnabled = enabled
    }

    override fun setHapticsEnabled(enabled: Boolean) {
        hapticsEnabled = enabled
    }

    override fun playStep(stepIndex: Int) {
        val rate = (0.92f + (stepIndex.coerceIn(0, 12) * 0.055f)).coerceAtMost(1.60f)
        play(stepId, volume = 0.65f, rate = rate)
        vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK))
    }

    override fun playConnect() {
        play(connectId, volume = 0.9f, rate = 1.0f)
        vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK))
    }

    override fun playCut() {
        play(cutId, volume = 0.8f, rate = 1.0f)
        vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_HEAVY_CLICK))
    }

    override fun playUndo() {
        play(undoId, volume = 0.7f, rate = 1.0f)
        vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK))
    }

    override fun playHint() {
        play(hintId, volume = 0.85f, rate = 1.0f)
        vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_DOUBLE_CLICK))
    }

    override fun playLevelComplete(isPerfect: Boolean) {
        play(if (isPerfect) perfectId else completeId, volume = 0.95f, rate = 1.0f)
        vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_DOUBLE_CLICK))
    }

    override fun pause() {
        isPaused = true
        runCatching { soundPool?.autoPause() }
    }

    override fun resume() {
        isPaused = false
        runCatching { soundPool?.autoResume() }
    }

    override fun release() {
        isReleased = true
        runCatching { soundPool?.release() }
    }
}
