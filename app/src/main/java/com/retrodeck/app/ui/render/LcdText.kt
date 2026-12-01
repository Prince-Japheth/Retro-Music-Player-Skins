package com.retrodeck.app.ui.render

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import java.text.Normalizer

/**
 * Classic 5x7 dot-matrix font (ASCII 32..126), column-major, bit 0 = top row.
 * Used for every LCD so screens look like real segment/dot-matrix panels, not phone text.
 */
object PixelFont {
    private val data = intArrayOf(
        0x00, 0x00, 0x00, 0x00, 0x00, // space
        0x00, 0x00, 0x5F, 0x00, 0x00, // !
        0x00, 0x07, 0x00, 0x07, 0x00, // "
        0x14, 0x7F, 0x14, 0x7F, 0x14, // #
        0x24, 0x2A, 0x7F, 0x2A, 0x12, // $
        0x23, 0x13, 0x08, 0x64, 0x62, // %
        0x36, 0x49, 0x56, 0x20, 0x50, // &
        0x00, 0x05, 0x03, 0x00, 0x00, // '
        0x00, 0x1C, 0x22, 0x41, 0x00, // (
        0x00, 0x41, 0x22, 0x1C, 0x00, // )
        0x2A, 0x1C, 0x7F, 0x1C, 0x2A, // *
        0x08, 0x08, 0x3E, 0x08, 0x08, // +
        0x00, 0x50, 0x30, 0x00, 0x00, // ,
        0x08, 0x08, 0x08, 0x08, 0x08, // -
        0x00, 0x60, 0x60, 0x00, 0x00, // .
        0x20, 0x10, 0x08, 0x04, 0x02, // /
        0x3E, 0x51, 0x49, 0x45, 0x3E, // 0
        0x00, 0x42, 0x7F, 0x40, 0x00, // 1
        0x42, 0x61, 0x51, 0x49, 0x46, // 2
        0x21, 0x41, 0x45, 0x4B, 0x31, // 3
        0x18, 0x14, 0x12, 0x7F, 0x10, // 4
        0x27, 0x45, 0x45, 0x45, 0x39, // 5
        0x3C, 0x4A, 0x49, 0x49, 0x30, // 6
        0x01, 0x71, 0x09, 0x05, 0x03, // 7
        0x36, 0x49, 0x49, 0x49, 0x36, // 8
        0x06, 0x49, 0x49, 0x29, 0x1E, // 9
        0x00, 0x36, 0x36, 0x00, 0x00, // :
        0x00, 0x56, 0x36, 0x00, 0x00, // ;
        0x08, 0x14, 0x22, 0x41, 0x00, // <
        0x14, 0x14, 0x14, 0x14, 0x14, // =
        0x00, 0x41, 0x22, 0x14, 0x08, // >
        0x02, 0x01, 0x51, 0x09, 0x06, // ?
        0x32, 0x49, 0x79, 0x41, 0x3E, // @
        0x7E, 0x11, 0x11, 0x11, 0x7E, // A
        0x7F, 0x49, 0x49, 0x49, 0x36, // B
        0x3E, 0x41, 0x41, 0x41, 0x22, // C
        0x7F, 0x41, 0x41, 0x22, 0x1C, // D
        0x7F, 0x49, 0x49, 0x49, 0x41, // E
        0x7F, 0x09, 0x09, 0x09, 0x01, // F
        0x3E, 0x41, 0x49, 0x49, 0x7A, // G
        0x7F, 0x08, 0x08, 0x08, 0x7F, // H
        0x00, 0x41, 0x7F, 0x41, 0x00, // I
        0x20, 0x40, 0x41, 0x3F, 0x01, // J
        0x7F, 0x08, 0x14, 0x22, 0x41, // K
        0x7F, 0x40, 0x40, 0x40, 0x40, // L
        0x7F, 0x02, 0x0C, 0x02, 0x7F, // M
        0x7F, 0x04, 0x08, 0x10, 0x7F, // N
        0x3E, 0x41, 0x41, 0x41, 0x3E, // O
        0x7F, 0x09, 0x09, 0x09, 0x06, // P
        0x3E, 0x41, 0x51, 0x21, 0x5E, // Q
        0x7F, 0x09, 0x19, 0x29, 0x46, // R
        0x46, 0x49, 0x49, 0x49, 0x31, // S
        0x01, 0x01, 0x7F, 0x01, 0x01, // T
        0x3F, 0x40, 0x40, 0x40, 0x3F, // U
        0x1F, 0x20, 0x40, 0x20, 0x1F, // V
        0x3F, 0x40, 0x38, 0x40, 0x3F, // W
        0x63, 0x14, 0x08, 0x14, 0x63, // X
        0x07, 0x08, 0x70, 0x08, 0x07, // Y
        0x61, 0x51, 0x49, 0x45, 0x43, // Z
        0x00, 0x7F, 0x41, 0x41, 0x00, // [
        0x02, 0x04, 0x08, 0x10, 0x20, // \
        0x00, 0x41, 0x41, 0x7F, 0x00, // ]
        0x04, 0x02, 0x01, 0x02, 0x04, // ^
        0x40, 0x40, 0x40, 0x40, 0x40, // _
        0x00, 0x01, 0x02, 0x04, 0x00, // `
        0x20, 0x54, 0x54, 0x54, 0x78, // a
        0x7F, 0x48, 0x44, 0x44, 0x38, // b
        0x38, 0x44, 0x44, 0x44, 0x20, // c
        0x38, 0x44, 0x44, 0x48, 0x7F, // d
        0x38, 0x54, 0x54, 0x54, 0x18, // e
        0x08, 0x7E, 0x09, 0x01, 0x02, // f
        0x0C, 0x52, 0x52, 0x52, 0x3E, // g
        0x7F, 0x08, 0x04, 0x04, 0x78, // h
        0x00, 0x44, 0x7D, 0x40, 0x00, // i
        0x20, 0x40, 0x44, 0x3D, 0x00, // j
        0x7F, 0x10, 0x28, 0x44, 0x00, // k
        0x00, 0x41, 0x7F, 0x40, 0x00, // l
        0x7C, 0x04, 0x18, 0x04, 0x78, // m
        0x7C, 0x08, 0x04, 0x04, 0x78, // n
        0x38, 0x44, 0x44, 0x44, 0x38, // o
        0x7C, 0x14, 0x14, 0x14, 0x08, // p
        0x08, 0x14, 0x14, 0x18, 0x7C, // q
        0x7C, 0x08, 0x04, 0x04, 0x08, // r
        0x48, 0x54, 0x54, 0x54, 0x20, // s
        0x04, 0x3F, 0x44, 0x40, 0x20, // t
        0x3C, 0x40, 0x40, 0x20, 0x7C, // u
        0x1C, 0x20, 0x40, 0x20, 0x1C, // v
        0x3C, 0x40, 0x30, 0x40, 0x3C, // w
        0x44, 0x28, 0x10, 0x28, 0x44, // x
        0x0C, 0x50, 0x50, 0x50, 0x3C, // y
        0x44, 0x64, 0x54, 0x4C, 0x44, // z
        0x00, 0x08, 0x36, 0x41, 0x00, // {
        0x00, 0x00, 0x7F, 0x00, 0x00, // |
        0x00, 0x41, 0x36, 0x08, 0x00, // }
        0x08, 0x04, 0x08, 0x10, 0x08, // ~
    )

    /** Strip accents and map unsupported characters so any song title renders. */
    fun clean(s: String): String {
        val n = Normalizer.normalize(s, Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "")
        return buildString {
            n.forEach { ch ->
                when {
                    ch.code in 32..126 -> append(ch)
                    ch == '’' || ch == '‘' -> append('\'')
                    ch == '“' || ch == '”' -> append('"')
                    ch == '–' || ch == '—' -> append('-')
                    ch == '…' -> append("...")
                    ch == '·' || ch == '•' -> append('-')
                    ch == '▶' || ch == '►' -> append('>')
                    ch == '◀' || ch == '◄' -> append('<')
                    else -> append('?')
                }
            }
        }
    }

    /** The 5 column bitmasks (bit 0 = top row) of [ch]'s glyph. */
    fun glyph(ch: Char): IntArray {
        val idx = (if (ch.code in 32..126) ch.code else '?'.code) - 32
        return IntArray(5) { data[idx * 5 + it] }
    }

    /** Width in pixels (cells) of [s]: 5 columns per glyph + 1 gap. */
    fun cells(s: String) = if (s.isEmpty()) 0 else s.length * 6 - 1

    fun width(s: String, px: Float) = cells(s) * px

    /**
     * Draw [s] with its top-left at [origin]. Each font pixel is a [px]-sized square with a
     * small gap, like a real dot-matrix panel. [ghost] paints the unlit dots faintly.
     */
    fun DrawScope.drawPixelText(s: String, origin: Offset, px: Float, color: Color, ghost: Color? = null, dot: Float = 0.86f) {
        val d = px * dot
        val shadow = color.copy(alpha = color.alpha * 0.18f)
        var x = origin.x
        for (ch in s) {
            val idx = (if (ch.code in 32..126) ch.code else '?'.code) - 32
            for (col in 0 until 5) {
                val bits = data[idx * 5 + col]
                for (row in 0 until 7) {
                    val on = (bits shr row) and 1 == 1
                    val tl = Offset(x + col * px, origin.y + row * px)
                    if (on) {
                        // faint LCD drop-shadow onto the back reflector — very characteristic
                        drawRect(shadow, tl + Offset(px * 0.35f, px * 0.45f), Size(d, d))
                        drawRect(color, tl, Size(d, d))
                    } else if (ghost != null) {
                        drawRect(ghost, tl, Size(d, d))
                    }
                }
            }
            x += px * 6
        }
    }
}

/** Seven-segment digits (0-9, '-', ':', ' ') with unlit "ghost" segments and a glow. */
object SevenSeg {
    // bits: a b c d e f g
    private val map = mapOf(
        '0' to 0b1111110, '1' to 0b0110000, '2' to 0b1101101, '3' to 0b1111001, '4' to 0b0110011,
        '5' to 0b1011011, '6' to 0b1011111, '7' to 0b1110000, '8' to 0b1111111, '9' to 0b1111011,
        '-' to 0b0000001, ' ' to 0, 'P' to 0b1100111, 'E' to 0b1001111, 'L' to 0b0001110, 'H' to 0b0110111,
        'A' to 0b1110111, 'r' to 0b0000101, 'n' to 0b0010101, 'o' to 0b0011101, 'd' to 0b0111101,
    )

    fun DrawScope.drawSevenSeg(s: String, origin: Offset, h: Float, on: Color, off: Color, slant: Float = 0.12f) {
        val w = h * 0.55f
        val t = h * 0.12f
        var x = origin.x
        for (ch in s) {
            if (ch == ':' || ch == '.') {
                val r = t * 0.55f
                if (ch == ':') {
                    drawCircle(on, r, Offset(x + t, origin.y + h * 0.3f))
                    drawCircle(on, r, Offset(x + t - slant * h * 0.4f, origin.y + h * 0.72f))
                } else drawCircle(on, r, Offset(x + t - slant * h, origin.y + h - r))
                x += t * 2.4f
                continue
            }
            val bits = map[ch] ?: 0
            for (seg in 0 until 7) {
                val lit = (bits shr (6 - seg)) and 1 == 1
                drawPath(segment(seg, x, origin.y, w, h, t, slant), if (lit) on else off)
            }
            x += w + t * 1.8f
        }
    }

    fun width(s: String, h: Float): Float {
        val w = h * 0.55f; val t = h * 0.12f
        return s.sumOf { (if (it == ':' || it == '.') t * 2.4f else w + t * 1.8f).toDouble() }.toFloat()
    }

    private fun segment(i: Int, x: Float, y: Float, w: Float, h: Float, t: Float, slant: Float): Path {
        val half = h / 2
        fun sk(px: Float, py: Float) = Offset(px + (h - (py - y)) * slant, py)
        fun horiz(cy: Float) = Path().apply {
            val a = sk(x + t * 0.5f, cy); moveTo(a.x, a.y)
            sk(x + t, cy - t / 2).let { lineTo(it.x, it.y) }
            sk(x + w - t, cy - t / 2).let { lineTo(it.x, it.y) }
            sk(x + w - t * 0.5f, cy).let { lineTo(it.x, it.y) }
            sk(x + w - t, cy + t / 2).let { lineTo(it.x, it.y) }
            sk(x + t, cy + t / 2).let { lineTo(it.x, it.y) }
            close()
        }
        fun vert(cx: Float, y0: Float, y1: Float) = Path().apply {
            val a = sk(cx, y0 + t * 0.5f); moveTo(a.x, a.y)
            sk(cx + t / 2, y0 + t).let { lineTo(it.x, it.y) }
            sk(cx + t / 2, y1 - t).let { lineTo(it.x, it.y) }
            sk(cx, y1 - t * 0.5f).let { lineTo(it.x, it.y) }
            sk(cx - t / 2, y1 - t).let { lineTo(it.x, it.y) }
            sk(cx - t / 2, y0 + t).let { lineTo(it.x, it.y) }
            close()
        }
        return when (i) {
            0 -> horiz(y + t / 2)
            1 -> vert(x + w - t / 2, y + t / 2, y + half)
            2 -> vert(x + w - t / 2, y + half, y + h - t / 2)
            3 -> horiz(y + h - t / 2)
            4 -> vert(x + t / 2, y + half, y + h - t / 2)
            5 -> vert(x + t / 2, y + t / 2, y + half)
            else -> horiz(y + half)
        }
    }
}
