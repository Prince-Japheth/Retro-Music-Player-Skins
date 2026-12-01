package com.retrodeck.app.ui.render

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import kotlin.math.sin
import kotlin.random.Random

/** Procedural surface textures, generated once and tiled. No image assets needed. */
object Textures {

    /** Fine plastic / paper grain, gray around 50% for Overlay blending. */
    val grain: ImageBitmap by lazy {
        val w = 256
        val rnd = Random(11)
        val px = IntArray(w * w) {
            val v = (128 + (rnd.nextFloat() - 0.5f) * 90).toInt().coerceIn(0, 255)
            (0xFF shl 24) or (v shl 16) or (v shl 8) or v
        }
        Bitmap.createBitmap(px, w, w, Bitmap.Config.ARGB_8888).asImageBitmap()
    }

    /** Horizontal brushed-metal streaks. */
    val brushed: ImageBitmap by lazy {
        val w = 512
        val h = 256
        val rnd = Random(5)
        val px = IntArray(w * h)
        for (y in 0 until h) {
            val base = (rnd.nextFloat() - 0.5f) * 70
            val freq = rnd.nextFloat() * 0.03f
            val phase = rnd.nextFloat() * 6f
            for (x in 0 until w) {
                val v = (128 + base + sin(x * freq + phase) * 12 + (rnd.nextFloat() - 0.5f) * 14).toInt().coerceIn(0, 255)
                px[y * w + x] = (0xFF shl 24) or (v shl 16) or (v shl 8) or v
            }
        }
        Bitmap.createBitmap(px, w, h, Bitmap.Config.ARGB_8888).asImageBitmap()
    }

    /** Concentric "spun metal" rings (CD player lids, knobs). Transparent with light/dark rings. */
    val spun: ImageBitmap by lazy {
        val s = 900
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 1.4f }
        val rnd = Random(9)
        var r = 2f
        while (r < s / 2f) {
            val light = rnd.nextBoolean()
            p.color = if (light) android.graphics.Color.argb((rnd.nextFloat() * 70).toInt(), 255, 255, 255)
            else android.graphics.Color.argb((rnd.nextFloat() * 60).toInt(), 0, 0, 0)
            c.drawCircle(s / 2f, s / 2f, r, p)
            r += 1.3f + rnd.nextFloat()
        }
        bmp.asImageBitmap()
    }

    /** Paper fibres for newsprint. */
    val fibres: ImageBitmap by lazy {
        val s = 512
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(android.graphics.Color.rgb(128, 128, 128))
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 0.8f }
        val rnd = Random(21)
        repeat(1400) {
            val x = rnd.nextFloat() * s
            val y = rnd.nextFloat() * s
            val len = 4 + rnd.nextFloat() * 14
            val a = rnd.nextFloat() * 6.28f
            val v = if (rnd.nextBoolean()) 150 + rnd.nextInt(60) else 70 + rnd.nextInt(40)
            p.color = android.graphics.Color.argb(120, v, v, v)
            c.drawLine(x, y, x + kotlin.math.cos(a) * len, y + sin(a) * len, p)
        }
        repeat(3000) {
            val v = rnd.nextInt(256)
            p.color = android.graphics.Color.argb(90, v, v, v)
            c.drawPoint(rnd.nextFloat() * s, rnd.nextFloat() * s, p)
        }
        bmp.asImageBitmap()
    }

    fun tiled(img: ImageBitmap) = ShaderBrush(ImageShader(img, TileMode.Repeated, TileMode.Repeated))

    val grainBrush by lazy { tiled(grain) }
    val brushedBrush by lazy { tiled(brushed) }
    val fibreBrush by lazy { tiled(fibres) }
}
