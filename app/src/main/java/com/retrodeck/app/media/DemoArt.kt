package com.retrodeck.app.media

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.Typeface
import kotlin.random.Random

/** Procedurally painted album covers for demo mode, so every skin's art treatment can be seen. */
object DemoArt {
    private val cache = HashMap<Int, Bitmap>()

    fun cover(index: Int, title: String): Bitmap = cache.getOrPut(index) {
        val s = 512
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val rnd = Random(index * 31 + 7)
        val palettes = listOf(
            intArrayOf(0xFF1B1036.toInt(), 0xFFE94F8A.toInt(), 0xFFFFC857.toInt()), // synthwave sunset
            intArrayOf(0xFF0E3B43.toInt(), 0xFF3FB8AF.toInt(), 0xFFFFF1C1.toInt()), // teal pop
            intArrayOf(0xFF2B1D0E.toInt(), 0xFFF4A259.toInt(), 0xFFBC4B51.toInt()), // warm analog
            intArrayOf(0xFF101820.toInt(), 0xFF6C63FF.toInt(), 0xFF00D1B2.toInt()), // chip neon
            intArrayOf(0xFF3A0CA3.toInt(), 0xFFF72585.toInt(), 0xFF4CC9F0.toInt()), // magenta
        )
        val pal = palettes[index % palettes.size]
        p.shader = LinearGradient(0f, 0f, 0f, s.toFloat(), pal[0], pal[1], Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, s.toFloat(), s.toFloat(), p)
        when (index % 3) {
            0 -> { // sun with stripes over a horizon
                p.shader = LinearGradient(0f, 120f, 0f, 380f, pal[2], pal[1], Shader.TileMode.CLAMP)
                c.drawCircle(s / 2f, 270f, 150f, p)
                p.shader = null; p.color = pal[0]
                for (i in 0 until 6) c.drawRect(0f, 250f + i * 22f, s.toFloat(), 250f + i * 22f + 6f + i * 2f, p)
                p.color = 0x66FFFFFF
                for (i in 0..10) c.drawLine(s / 2f, 380f, i * s / 10f, s.toFloat(), p.apply { strokeWidth = 2f })
            }
            1 -> { // concentric record rings
                for (i in 8 downTo 1) {
                    p.shader = RadialGradient(s / 2f, s / 2f, i * 30f, if (i % 2 == 0) pal[2] else pal[0], pal[1], Shader.TileMode.CLAMP)
                    c.drawCircle(s / 2f, s / 2f, i * 30f, p)
                }
            }
            else -> { // bold geometric blocks
                p.shader = null
                repeat(9) {
                    p.color = pal[rnd.nextInt(3)] and 0xDDFFFFFF.toInt()
                    val x = rnd.nextFloat() * s; val y = rnd.nextFloat() * s; val r = 40 + rnd.nextFloat() * 140
                    if (it % 2 == 0) c.drawCircle(x, y, r, p) else c.drawRect(x - r, y - r / 2, x + r, y + r / 2, p)
                }
            }
        }
        // title type, like a real sleeve
        p.shader = null
        p.color = 0xFFFFFFFF.toInt()
        p.typeface = Typeface.create("sans-serif-black", Typeface.NORMAL)
        p.textSize = 44f
        p.letterSpacing = 0.08f
        c.drawText(title.uppercase(), 28f, 470f, p)
        bmp
    }
}
