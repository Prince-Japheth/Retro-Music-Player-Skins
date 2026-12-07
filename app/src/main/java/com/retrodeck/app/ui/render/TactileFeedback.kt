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
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Provides crisp hardware haptics paired with subtle, low-pass damped mechanical click transients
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
    private val jitterRng = Random()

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
                File(appCtx.cacheDir, "tactile_sfx_v1").deleteRecursively()
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                val pool = SoundPool.Builder()
                    .setMaxStreams(4)
                    .setAudioAttributes(attrs)
                    .build()
                pool.setOnLoadCompleteListener { _, sampleId, status ->
                    if (status == 0) loadedIds.add(sampleId)
                }

                val dir = File(appCtx.cacheDir, "tactile_sfx_v2").apply { mkdirs() }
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
            val rate = 0.97f + jitterRng.nextFloat() * 0.06f
            playSfx(if (heavy) idHeavy else idPress, volume = if (heavy) 0.18f else 0.14f, rate = rate)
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
        if (heavy && !SkinPrefs.flag("sfx_off")) {
            playSfx(idRelease, volume = 0.07f, rate = 0.98f + jitterRng.nextFloat() * 0.04f)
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
            if (now - lastTickSoundAt >= 32L) {
                lastTickSoundAt = now
                val rate = 0.98f + jitterRng.nextFloat() * 0.04f
                playSfx(idTick, volume = 0.09f, rate = rate)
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

    private fun playSfx(soundId: Int, volume: Float, rate: Float = 1.0f) {
        val pool = soundPool ?: return
        if (soundId != 0 && loadedIds.contains(soundId)) {
            runCatching { pool.play(soundId, volume, volume, 1, 0, rate) }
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
            writeMono16Wav(file, synth())
        }
        return file
    }

    private fun biquadLowpass(input: DoubleArray, cutoffHz: Double, q: Double = 0.75): DoubleArray {
        val w0 = 2.0 * PI * cutoffHz / SAMPLE_RATE
        val alpha = sin(w0) / (2.0 * q)
        val cosw = cos(w0)
        val b0 = (1.0 - cosw) / 2.0
        val b1 = 1.0 - cosw
        val b2 = (1.0 - cosw) / 2.0
        val a0 = 1.0 + alpha
        val a1 = -2.0 * cosw
        val a2 = 1.0 - alpha

        val out = DoubleArray(input.size)
        var x1 = 0.0
        var x2 = 0.0
        var y1 = 0.0
        var y2 = 0.0
        for (i in input.indices) {
            val x = input[i]
            val y = (b0 * x + b1 * x1 + b2 * x2 - a1 * y1 - a2 * y2) / a0
            x2 = x1; x1 = x
            y2 = y1; y1 = y
            out[i] = y
        }
        return out
    }

    private fun toNormalizedPcm(sig: DoubleArray, peakScale: Double): ShortArray {
        var peak = 1e-9
        for (v in sig) peak = max(peak, abs(v))
        val gain = peakScale / peak
        return ShortArray(sig.size) { i ->
            (sig[i] * gain).coerceIn(-0.98, 0.98).times(Short.MAX_VALUE).roundToInt().toShort()
        }
    }

    private fun synthPress(): ShortArray {
        val duration = 0.0065
        val n = (SAMPLE_RATE * duration).toInt()
        val rng = Random(17L)
        val noise = biquadLowpass(DoubleArray(n) { rng.nextDouble() * 2.0 - 1.0 }, 1150.0, 0.75)
        val sig = DoubleArray(n) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val attack = 1.0 - exp(-t / 0.00025)
            val transient = noise[i] * attack * exp(-t / 0.00095) * 0.55
            val thud = sin(2.0 * PI * 185.0 * t) * attack * exp(-t / 0.0015) * 0.75
            val fadeOut = ((duration - t) / 0.0012).coerceIn(0.0, 1.0)
            (transient + thud) * fadeOut
        }
        return toNormalizedPcm(sig, 0.65)
    }

    private fun synthHeavy(): ShortArray {
        val duration = 0.010
        val n = (SAMPLE_RATE * duration).toInt()
        val rng = Random(29L)
        val noise = biquadLowpass(DoubleArray(n) { rng.nextDouble() * 2.0 - 1.0 }, 920.0, 0.75)
        val sig = DoubleArray(n) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val attack = 1.0 - exp(-t / 0.0003)
            val contact = noise[i] * attack * exp(-t / 0.0012) * 0.50
            val body = sin(2.0 * PI * 145.0 * t) * attack * exp(-t / 0.0022) * 0.80
            val latch = if (t >= 0.0032) {
                val lt = t - 0.0032
                sin(2.0 * PI * 240.0 * lt) * (1.0 - exp(-lt / 0.00025)) * exp(-lt / 0.0012) * 0.38
            } else 0.0
            val fadeOut = ((duration - t) / 0.0015).coerceIn(0.0, 1.0)
            (contact + body + latch) * fadeOut
        }
        return toNormalizedPcm(sig, 0.72)
    }

    private fun synthRelease(): ShortArray {
        val duration = 0.0045
        val n = (SAMPLE_RATE * duration).toInt()
        val rng = Random(43L)
        val noise = biquadLowpass(DoubleArray(n) { rng.nextDouble() * 2.0 - 1.0 }, 880.0, 0.707)
        val sig = DoubleArray(n) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val attack = 1.0 - exp(-t / 0.00025)
            val raw = (noise[i] * 0.45 + sin(2.0 * PI * 210.0 * t) * 0.55) * attack * exp(-t / 0.0009)
            val fadeOut = ((duration - t) / 0.001).coerceIn(0.0, 1.0)
            raw * fadeOut
        }
        return toNormalizedPcm(sig, 0.50)
    }

    private fun synthTick(): ShortArray {
        val duration = 0.0028
        val n = (SAMPLE_RATE * duration).toInt()
        val rng = Random(61L)
        val noise = biquadLowpass(DoubleArray(n) { rng.nextDouble() * 2.0 - 1.0 }, 1250.0, 0.8)
        val sig = DoubleArray(n) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val attack = 1.0 - exp(-t / 0.00018)
            val impulse = (noise[i] * 0.50 + sin(2.0 * PI * 420.0 * t) * 0.60) * attack * exp(-t / 0.00055)
            val fadeOut = ((duration - t) / 0.0007).coerceIn(0.0, 1.0)
            impulse * fadeOut
        }
        return toNormalizedPcm(sig, 0.55)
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
