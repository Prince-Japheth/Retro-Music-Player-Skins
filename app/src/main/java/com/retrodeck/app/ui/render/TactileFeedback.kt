package com.retrodeck.app.ui.render

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.View
import com.retrodeck.app.SkinPrefs
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Random
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Provides crisp hardware haptics and synthesized mechanical click SFX for tactile controls
 * across all 10 RetroDeck skins.
 */
object TactileEngine {
    private const val SAMPLE_RATE = 44100
    private val initLock = Any()

    @Volatile private var initialized = false
    @Volatile private var vibrator: Vibrator? = null
    @Volatile private var soundPool: SoundPool? = null
    @Volatile private var idPress = 0
    @Volatile private var idRelease = 0
    @Volatile private var idHeavy = 0
    @Volatile private var idTick = 0
    @Volatile private var lastTickSoundAt = 0L

    private val loadedIds = ConcurrentHashMap.newKeySet<Int>()

    fun init(context: Context) {
        if (initialized) return
        synchronized(initLock) {
            if (initialized) return
            val appCtx = context.applicationContext

            vibrator = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    appCtx.getSystemService(VibratorManager::class.java)?.defaultVibrator
                } else {
                    @Suppress("DEPRECATION")
                    appCtx.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                }
            }.getOrNull()

            runCatching {
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                val pool = SoundPool.Builder()
                    .setMaxStreams(6)
                    .setAudioAttributes(attrs)
                    .build()
                pool.setOnLoadCompleteListener { _, sampleId, status ->
                    if (status == 0) loadedIds.add(sampleId)
                }

                val dir = File(appCtx.cacheDir, "tactile_sfx_v1").apply { mkdirs() }
                idPress = pool.load(ensureWav(File(dir, "press.wav"), ::synthPress).absolutePath, 1)
                idRelease = pool.load(ensureWav(File(dir, "release.wav"), ::synthRelease).absolutePath, 1)
                idHeavy = pool.load(ensureWav(File(dir, "heavy.wav"), ::synthHeavy).absolutePath, 1)
                idTick = pool.load(ensureWav(File(dir, "tick.wav"), ::synthTick).absolutePath, 1)
                soundPool = pool
            }

            initialized = true
        }
    }

    fun playPress(view: View, heavy: Boolean = false) {
        if (!initialized) init(view.context)
        if (!SkinPrefs.flag("sfx_off")) {
            playSfx(if (heavy) idHeavy else idPress, volume = if (heavy) 0.55f else 0.42f)
        }
        if (!SkinPrefs.flag("haptics_off")) {
            vibrateEffect(
                view = view,
                predefinedId = if (heavy) VibrationEffect.EFFECT_HEAVY_CLICK else VibrationEffect.EFFECT_CLICK,
                oneShotMs = if (heavy) 30L else 18L,
                amplitude = if (heavy) 250 else 195,
                fallbackConstant = HapticFeedbackConstants.VIRTUAL_KEY,
            )
        }
    }

    fun playRelease(view: View, heavy: Boolean = false) {
        if (!initialized) init(view.context)
        if (!SkinPrefs.flag("sfx_off")) {
            playSfx(idRelease, volume = if (heavy) 0.34f else 0.25f)
        }
        if (!SkinPrefs.flag("haptics_off")) {
            val fallback = if (Build.VERSION.SDK_INT >= 27) {
                HapticFeedbackConstants.VIRTUAL_KEY_RELEASE
            } else {
                HapticFeedbackConstants.CLOCK_TICK
            }
            vibrateEffect(
                view = view,
                predefinedId = if (heavy) VibrationEffect.EFFECT_CLICK else VibrationEffect.EFFECT_TICK,
                oneShotMs = if (heavy) 14L else 10L,
                amplitude = if (heavy) 145 else 110,
                fallbackConstant = fallback,
            )
        }
    }

    fun playTick(view: View) {
        if (!initialized) init(view.context)
        if (!SkinPrefs.flag("sfx_off")) {
            val now = SystemClock.elapsedRealtime()
            if (now - lastTickSoundAt >= 26L) {
                lastTickSoundAt = now
                playSfx(idTick, volume = 0.28f)
            }
        }
        if (!SkinPrefs.flag("haptics_off")) {
            vibrateEffect(
                view = view,
                predefinedId = VibrationEffect.EFFECT_TICK,
                oneShotMs = 10L,
                amplitude = 145,
                fallbackConstant = HapticFeedbackConstants.CLOCK_TICK,
            )
        }
    }

    private fun playSfx(soundId: Int, volume: Float) {
        val pool = soundPool ?: return
        if (soundId != 0 && loadedIds.contains(soundId)) {
            runCatching { pool.play(soundId, volume, volume, 1, 0, 1.0f) }
        }
    }

    private fun vibrateEffect(
        view: View,
        predefinedId: Int,
        oneShotMs: Long,
        amplitude: Int,
        fallbackConstant: Int,
    ) {
        val vib = vibrator
        if (vib == null || !vib.hasVibrator()) {
            view.performHapticFeedback(fallbackConstant)
            return
        }
        val didHardware = runCatching {
            val effect = if (
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
                vib.areAllEffectsSupported(predefinedId) == Vibrator.VIBRATION_EFFECT_SUPPORT_YES
            ) {
                VibrationEffect.createPredefined(predefinedId)
            } else {
                VibrationEffect.createOneShot(oneShotMs, amplitude)
            }
            vib.vibrate(effect)
        }.isSuccess
        if (!didHardware) {
            view.performHapticFeedback(fallbackConstant)
        }
    }

    private fun ensureWav(file: File, synth: () -> ShortArray): File {
        if (!file.exists() || file.length() <= 44L) {
            val samples = synth()
            writeMono16Wav(file, samples)
        }
        return file
    }

    private fun synthPress(): ShortArray {
        val n = (SAMPLE_RATE * 0.016).toInt()
        val rng = Random(42L)
        return ShortArray(n) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val click = sin(2.0 * PI * 1650.0 * t) * exp(-t * 380.0) * 0.65
            val body = sin(2.0 * PI * 320.0 * t) * exp(-t * 240.0) * 0.45
            val transient = if (t < 0.003) (rng.nextDouble() * 2.0 - 1.0) * (1.0 - t / 0.003) * 0.35 else 0.0
            ((click + body + transient).coerceIn(-0.98, 0.98) * Short.MAX_VALUE).roundToInt().toShort()
        }
    }

    private fun synthRelease(): ShortArray {
        val n = (SAMPLE_RATE * 0.011).toInt()
        return ShortArray(n) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val spring = sin(2.0 * PI * 2550.0 * t) * exp(-t * 480.0) * 0.55
            (spring.coerceIn(-0.98, 0.98) * Short.MAX_VALUE).roundToInt().toShort()
        }
    }

    private fun synthHeavy(): ShortArray {
        val n = (SAMPLE_RATE * 0.028).toInt()
        val rng = Random(42L)
        return ShortArray(n) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val strike = sin(2.0 * PI * 1350.0 * t) * exp(-t * 310.0) * 0.60
            val snap = if (t < 0.003) (rng.nextDouble() * 2.0 - 1.0) * (1.0 - t / 0.003) * 0.40 else 0.0
            val latch = if (t >= 0.009) {
                val lt = t - 0.009
                sin(2.0 * PI * 215.0 * lt) * exp(-lt * 190.0) * 0.72
            } else 0.0
            ((strike + snap + latch).coerceIn(-0.98, 0.98) * Short.MAX_VALUE).roundToInt().toShort()
        }
    }

    private fun synthTick(): ShortArray {
        val n = (SAMPLE_RATE * 0.009).toInt()
        return ShortArray(n) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val tick = sin(2.0 * PI * 3400.0 * t) * exp(-t * 620.0) * 0.62
            (tick.coerceIn(-0.98, 0.98) * Short.MAX_VALUE).roundToInt().toShort()
        }
    }

    private fun writeMono16Wav(file: File, samples: ShortArray) {
        val dataSize = samples.size * 2
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(36 + dataSize)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16)
            putShort(1) // PCM
            putShort(1) // Mono
            putInt(SAMPLE_RATE)
            putInt(SAMPLE_RATE * 2)
            putShort(2) // Block align
            putShort(16) // Bits per sample
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(dataSize)
        }
        val pcm = ByteBuffer.allocate(dataSize).order(ByteOrder.LITTLE_ENDIAN)
        for (s in samples) pcm.putShort(s)
        FileOutputStream(file).use { out ->
            out.write(header.array())
            out.write(pcm.array())
        }
    }
}

