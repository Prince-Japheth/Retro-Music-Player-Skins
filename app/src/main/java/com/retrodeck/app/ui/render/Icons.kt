package com.retrodeck.app.ui.render

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.retrodeck.app.media.Battery

/** Shuffle glyph (two crossing arrows) drawn as paths so it renders on every phone. */
fun DrawScope.shuffleIcon(c: Offset, s: Float, color: Color) {
    val w = s * 0.11f
    val st = Stroke(w, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val l = c.x - s / 2
    val r = c.x + s / 2
    val t = c.y - s * 0.28f
    val b = c.y + s * 0.28f
    drawPath(Path().apply { moveTo(l, b); lineTo(l + s * 0.25f, b); cubicTo(c.x, b, c.x, t, r - s * 0.2f, t) }, color, style = st)
    drawPath(Path().apply { moveTo(l, t); lineTo(l + s * 0.25f, t); cubicTo(c.x, t, c.x, b, r - s * 0.2f, b) }, color, style = st)
    listOf(t, b).forEach { y ->
        drawPath(Path().apply { moveTo(r, y); lineTo(r - s * 0.24f, y - s * 0.16f); lineTo(r - s * 0.24f, y + s * 0.16f); close() }, color)
    }
}

/** Repeat glyph (looping arrows); [one] adds the little "1". */
fun DrawScope.repeatIcon(c: Offset, s: Float, color: Color, one: Boolean = false) {
    val w = s * 0.11f
    val st = Stroke(w, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val l = c.x - s * 0.42f
    val r = c.x + s * 0.42f
    val t = c.y - s * 0.26f
    val b = c.y + s * 0.26f
    drawPath(Path().apply { moveTo(l, c.y + s * 0.05f); lineTo(l, t); lineTo(r - s * 0.18f, t) }, color, style = st)
    drawPath(Path().apply { moveTo(r, c.y - s * 0.05f); lineTo(r, b); lineTo(l + s * 0.18f, b) }, color, style = st)
    drawPath(Path().apply { moveTo(r, t); lineTo(r - s * 0.22f, t - s * 0.15f); lineTo(r - s * 0.22f, t + s * 0.15f); close() }, color)
    drawPath(Path().apply { moveTo(l, b); lineTo(l + s * 0.22f, b - s * 0.15f); lineTo(l + s * 0.22f, b + s * 0.15f); close() }, color)
    if (one) text("1", c.x, c.y + s * 0.13f, s * 0.36f, color, Faces.sansBlack, Align.Center)
}

/** Battery gauge with the phone's real level, optional percentage and charging bolt. */
fun DrawScope.batteryGauge(r: Rect, b: Battery, outline: Color, fill: Color = if (b.percent <= 20) Color(0xFFE5402F) else Color(0xFF4CC33A), showPercent: Boolean = true) {
    val body = Rect(r.left, r.top, r.right - r.width * 0.08f, r.bottom)
    drawRect(outline, body.topLeft, body.size, style = Stroke(r.height * 0.1f))
    drawRect(outline, Offset(body.right, r.top + r.height * 0.3f), Size(r.width * 0.08f, r.height * 0.4f))
    val pad = r.height * 0.18f
    val inner = Rect(body.left + pad, body.top + pad, body.right - pad, body.bottom - pad)
    drawRect(Brush.verticalGradient(listOf(fill.lighten(0.35f), fill, fill.darken(0.2f)), inner.top, inner.bottom), inner.topLeft, Size(inner.width * b.percent / 100f, inner.height))
    if (b.charging) {
        val c = body.center
        val h = r.height * 0.42f
        drawPath(Path().apply {
            moveTo(c.x + h * 0.15f, c.y - h); lineTo(c.x - h * 0.45f, c.y + h * 0.1f); lineTo(c.x, c.y + h * 0.1f)
            lineTo(c.x - h * 0.15f, c.y + h); lineTo(c.x + h * 0.45f, c.y - h * 0.1f); lineTo(c.x, c.y - h * 0.1f); close()
        }, outline)
    }
    if (showPercent) text("${b.percent}%", r.left - r.height * 0.3f, r.bottom - r.height * 0.12f, r.height * 0.95f, outline, Faces.sansBold, Align.Right)
}

/**
 * Small rubber key with an indicator LED and a printed caption — the "extra function" buttons
 * real players had (SHUFFLE, REPEAT, MODE...).
 */
@Composable
fun RubberKey(
    onClick: () -> Unit,
    modifier: Modifier,
    face: Color,
    caption: String,
    captionColor: Color,
    lit: Boolean? = null,
    led: Color = Color(0xFF4CFF6A),
    icon: (DrawScope.(Offset, Float, Color) -> Unit)? = null,
) = Pressable(onClick, modifier) { pressed ->
    val keyH = size.height * 0.62f
    val rect = Rect(size.width * 0.06f, 0f, size.width * 0.94f, keyH)
    rubberPill(Rect(rect.left, rect.top + keyH * 0.15f, rect.right, rect.bottom - keyH * 0.15f), face, pressed)
    val c = Offset(rect.center.x, rect.center.y + if (pressed) keyH * 0.04f else 0f)
    val ink = if (face.red + face.green + face.blue < 1.2f) Color.White.copy(alpha = 0.85f) else Color(0xFF22252B)
    icon?.invoke(this, c, keyH * 0.42f, ink)
    if (lit != null) {
        val lc = Offset(rect.right - keyH * 0.35f, rect.center.y)
        drawCircle(Color.Black.copy(alpha = 0.5f), keyH * 0.11f, lc)
        drawCircle(if (lit) led else led.darken(0.75f), keyH * 0.08f, lc)
        if (lit) glow(lc, keyH * 0.35f, led)
    }
    text(caption, size.width / 2, size.height * 0.95f, size.height * 0.24f, captionColor, Faces.sansBold, Align.Center, spacing = 0.1f)
}

/** Multi-position slide switch; tapping advances one position (wraps). */
@Composable
fun SlideSelector(
    index: Int,
    labels: List<String>,
    onClick: () -> Unit,
    modifier: Modifier,
    track: Color,
    knob: Color,
    labelColor: Color,
) = Pressable(onClick, modifier) { _ ->
    val th = size.height * 0.42f
    val tr = Rect(0f, 0f, size.width, th)
    val tp = rrect(tr, th / 2)
    drawPath(tp, track)
    innerShadow(tp, blur = th * 0.35f, dy = th * 0.2f)
    val n = labels.size
    val slot = size.width / n
    val kc = Offset(slot * (index + 0.5f), th / 2)
    val kr = Rect(kc.x - slot * 0.42f, 2f, kc.x + slot * 0.42f, th - 2f)
    dropShadow(rrect(kr, th / 2), blur = th * 0.3f, dy = th * 0.15f)
    drawPath(rrect(kr, th / 2), Brush.verticalGradient(listOf(knob.lighten(0.4f), knob, knob.darken(0.25f)), kr.top, kr.bottom))
    for (i in -1..1) drawLine(Color.Black.copy(alpha = 0.25f), Offset(kc.x + i * th * 0.18f, th * 0.25f), Offset(kc.x + i * th * 0.18f, th * 0.75f), 1.5f)
    labels.forEachIndexed { i, l ->
        text(l, slot * (i + 0.5f), size.height * 0.95f, size.height * 0.3f, if (i == index) labelColor else labelColor.copy(alpha = 0.55f), Faces.sansBold, Align.Center)
    }
}
