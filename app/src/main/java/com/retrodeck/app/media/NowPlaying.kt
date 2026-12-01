package com.retrodeck.app.media

import android.graphics.Bitmap
import android.os.SystemClock

/** Snapshot of whatever is playing on the phone right now (Spotify or any other player). */
data class NowPlaying(
    val title: String = "",
    val artist: String = "",
    val album: String = "",
    val art: Bitmap? = null,
    val isPlaying: Boolean = false,
    val durationMs: Long = 0L,
    val positionMs: Long = 0L,
    /** elapsedRealtime() at which [positionMs] was sampled, used to extrapolate the live position. */
    val positionSampledAt: Long = SystemClock.elapsedRealtime(),
    val speed: Float = 1f,
    val sourcePackage: String? = null,
    val sourceLabel: String? = null,
    val isDemo: Boolean = false,
    /** Increments whenever the track changes, handy for animations and "issue numbers". */
    val trackSerial: Int = 0,
    val shuffle: Boolean = false,
    val repeat: Repeat = Repeat.Off,
) {
    val hasTrack: Boolean get() = title.isNotBlank()

    fun livePosition(now: Long = SystemClock.elapsedRealtime()): Long {
        val pos = if (isPlaying) positionMs + ((now - positionSampledAt) * speed).toLong() else positionMs
        return if (durationMs > 0) pos.coerceIn(0L, durationMs) else pos.coerceAtLeast(0L)
    }

    fun progress(now: Long = SystemClock.elapsedRealtime()): Float =
        if (durationMs <= 0) 0f else (livePosition(now).toFloat() / durationMs).coerceIn(0f, 1f)

    companion object {
        val Empty = NowPlaying()
    }
}

enum class Repeat { Off, All, One }
