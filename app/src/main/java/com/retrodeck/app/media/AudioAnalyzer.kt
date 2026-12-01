package com.retrodeck.app.media

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.audiofx.Visualizer
import android.os.SystemClock
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * Real-time spectrum of whatever the phone is playing (Spotify included), via the system
 * Visualizer on the output mix. Nothing is recorded or stored; we only read band levels.
 *
 * Every visualizer in the app (EQ bars, VU needles, woofers, the pet's dance) reads from here,
 * so nothing moves unless the music does.
 */
object AudioAnalyzer {
    const val BANDS = 16
    private const val HISTORY = 16

    private val levels = FloatArray(BANDS)
    private val mags = FloatArray(BANDS)
    @Volatile private var lastUpdate = 0L
    private var viz: Visualizer? = null
    private var peak = 8f

    // Short history (~110 ms apart) so home-screen widget frames can replay real levels.
    private val history = Array(HISTORY) { FloatArray(BANDS) }
    private var historyPos = 0
    private var lastHistory = 0L

    fun hasPermission(context: Context) =
        context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

    /** True while fresh audio data is arriving. */
    val isLive: Boolean get() = viz != null && SystemClock.elapsedRealtime() - lastUpdate < 800

    @Synchronized
    fun start(context: Context): Boolean {
        if (viz != null) return true
        if (!hasPermission(context)) return false
        return try {
            val v = Visualizer(0)
            v.enabled = false
            v.captureSize = Visualizer.getCaptureSizeRange()[1].coerceAtMost(1024)
            v.setDataCaptureListener(object : Visualizer.OnDataCaptureListener {
                override fun onWaveFormDataCapture(v: Visualizer, waveform: ByteArray, samplingRate: Int) = Unit
                override fun onFftDataCapture(v: Visualizer, fft: ByteArray, samplingRate: Int) = process(fft, samplingRate)
            }, Visualizer.getMaxCaptureRate(), false, true)
            v.enabled = true
            viz = v
            true
        } catch (e: Exception) {
            viz = null
            false
        }
    }

    @Synchronized
    fun stop() {
        runCatching { viz?.enabled = false; viz?.release() }
        viz = null
        synchronized(levels) { levels.fill(0f) }
    }

    private fun process(fft: ByteArray, samplingRateMilliHz: Int) {
        val n = fft.size / 2
        if (n < 8) return
        val binHz = samplingRateMilliHz / 1000f / fft.size
        // log-spaced bands from 40 Hz to 14 kHz
        for (b in 0 until BANDS) {
            val f0 = 40f * (14000f / 40f).pow(b.toFloat() / BANDS)
            val f1 = 40f * (14000f / 40f).pow((b + 1f) / BANDS)
            val k0 = max(1, (f0 / binHz).toInt())
            val k1 = min(n - 1, max(k0 + 1, (f1 / binHz).toInt()))
            var sum = 0f
            for (k in k0 until k1) sum += hypot(fft[2 * k].toFloat(), fft[2 * k + 1].toFloat())
            mags[b] = sum / (k1 - k0)
        }
        val frameMax = mags.max()
        // adaptive gain: follows loud passages quickly, relaxes slowly; floor keeps silence silent
        peak = max(max(peak * 0.996f, frameMax), 8f)
        synchronized(levels) {
            for (b in 0 until BANDS) {
                val v = (mags[b] / peak).coerceIn(0f, 1f)
                levels[b] = (ln(1f + 9f * v) / ln(10f)).coerceIn(0f, 1f) // perceptual (log) scale
            }
        }
        val now = SystemClock.elapsedRealtime()
        lastUpdate = now
        if (now - lastHistory >= 105) {
            lastHistory = now
            synchronized(levels) { levels.copyInto(history[historyPos]) }
            historyPos = (historyPos + 1) % HISTORY
        }
    }

    /** Copies the current band levels (0..1) into [out]; zeros when there's no live audio. */
    fun read(out: FloatArray) {
        if (!isLive) { out.fill(0f); return }
        synchronized(levels) { levels.copyInto(out) }
    }

    /** The last [count] snapshots, oldest first — real levels for widget animation frames. */
    fun recent(count: Int): List<FloatArray>? {
        if (!isLive) return null
        return List(count) { i -> history[(historyPos - count + i).mod(HISTORY)].copyOf() }
    }

    fun bass(levels: FloatArray) = (levels[0] * 0.4f + levels[1] * 0.35f + levels[2] * 0.25f)
}
