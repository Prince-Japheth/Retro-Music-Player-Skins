package com.retrodeck.app.media

import android.graphics.Bitmap
import android.graphics.Color

/** Keeps album art small (memory + widget IPC limits) and caches derived "retro" versions. */
object ArtCache {
    private const val MAX = 512

    private var lastSource: Bitmap? = null
    private var lastShrunk: Bitmap? = null

    fun shrink(src: Bitmap): Bitmap {
        if (src === lastSource) return lastShrunk ?: src
        val out = if (src.width <= MAX && src.height <= MAX) src else {
            val scale = MAX.toFloat() / maxOf(src.width, src.height)
            Bitmap.createScaledBitmap(src, (src.width * scale).toInt().coerceAtLeast(1), (src.height * scale).toInt().coerceAtLeast(1), true)
        }
        lastSource = src
        lastShrunk = out
        return out
    }

    /** Downscale to a [size]x[size] grid and map luminance onto the given palette (dark → light). */
    fun posterize(src: Bitmap, size: Int, palette: IntArray): Bitmap {
        val small = Bitmap.createScaledBitmap(src, size, size, true)
        val px = IntArray(size * size)
        small.getPixels(px, 0, size, 0, 0, size, size)
        for (i in px.indices) {
            val c = px[i]
            val l = (0.299 * Color.red(c) + 0.587 * Color.green(c) + 0.114 * Color.blue(c)) / 255.0
            val idx = (l * palette.size).toInt().coerceIn(0, palette.size - 1)
            px[i] = palette[idx]
        }
        return Bitmap.createBitmap(px, size, size, Bitmap.Config.ARGB_8888)
    }

    private var paletteSrc: Bitmap? = null
    private var paletteOut: Int = 0

    /**
     * A body color taken from the album art (Material "Palette"): the most vivid usable swatch,
     * clamped so it still reads as real plastic/metal rather than neon or mud. Cached per bitmap.
     */
    fun dynamicColor(src: Bitmap): Int {
        if (src === paletteSrc) return paletteOut
        val p = androidx.palette.graphics.Palette.from(src).maximumColorCount(16).generate()
        val sw = p.vibrantSwatch ?: p.darkVibrantSwatch ?: p.lightVibrantSwatch ?: p.dominantSwatch ?: p.mutedSwatch
        val base = sw?.rgb ?: Color.rgb(90, 60, 180)
        val hsv = FloatArray(3)
        Color.colorToHSV(base, hsv)
        hsv[1] = hsv[1].coerceIn(0.25f, 0.8f)
        hsv[2] = hsv[2].coerceIn(0.35f, 0.88f)
        paletteSrc = src
        paletteOut = Color.HSVToColor(hsv)
        return paletteOut
    }

    private var ditherSrc: Bitmap? = null
    private var ditherN = 0
    private var ditherOut: BooleanArray? = null

    /** 1-bit ordered (Bayer) dither of the art into an [n]x[n] dot grid; true = dark dot. Cached per bitmap. */
    fun dither(src: Bitmap, n: Int): BooleanArray {
        if (src === ditherSrc && n == ditherN) ditherOut?.let { return it }
        val lum = luminanceGrid(src, n, n)
        // stretch contrast so small LCDs still read the image
        val lo = lum.minOrNull() ?: 0f
        val hi = lum.maxOrNull() ?: 1f
        val bayer = floatArrayOf(0f, 8f, 2f, 10f, 12f, 4f, 14f, 6f, 3f, 11f, 1f, 9f, 15f, 7f, 13f, 5f)
        val out = BooleanArray(n * n) { i ->
            val v = if (hi > lo) (lum[i] - lo) / (hi - lo) else lum[i]
            val t = (bayer[(i / n % 4) * 4 + (i % n % 4)] + 0.5f) / 16f
            v < t
        }
        ditherSrc = src; ditherN = n; ditherOut = out
        return out
    }

    /** Luminance grid (0 = black, 1 = white) used for the newspaper halftone. */
    fun luminanceGrid(src: Bitmap, cols: Int, rows: Int): FloatArray {
        val small = Bitmap.createScaledBitmap(src, cols, rows, true)
        val px = IntArray(cols * rows)
        small.getPixels(px, 0, cols, 0, 0, cols, rows)
        return FloatArray(px.size) { i ->
            val c = px[i]
            ((0.299 * Color.red(c) + 0.587 * Color.green(c) + 0.114 * Color.blue(c)) / 255.0).toFloat()
        }
    }

    /** Pixelate while keeping colors (8-bit console look). */
    fun pixelate(src: Bitmap, size: Int, levels: Int = 4): Bitmap {
        val small = Bitmap.createScaledBitmap(src, size, size, true)
        val px = IntArray(size * size)
        small.getPixels(px, 0, size, 0, 0, size, size)
        val step = 255 / (levels - 1)
        fun q(v: Int) = ((v + step / 2) / step * step).coerceIn(0, 255)
        for (i in px.indices) {
            val c = px[i]
            px[i] = Color.rgb(q(Color.red(c)), q(Color.green(c)), q(Color.blue(c)))
        }
        return Bitmap.createBitmap(px, size, size, Bitmap.Config.ARGB_8888)
    }
}
