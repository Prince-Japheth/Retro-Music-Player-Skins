package com.retrodeck.app.ui.render

import android.graphics.BlurMaskFilter
import android.graphics.Typeface
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

// ------------------------------------------------------------------ color math

fun Color.lighten(f: Float) = Color(red + (1 - red) * f, green + (1 - green) * f, blue + (1 - blue) * f, alpha)
fun Color.darken(f: Float) = Color(red * (1 - f), green * (1 - f), blue * (1 - f), alpha)

// ------------------------------------------------------------------ paths

fun rrect(rect: Rect, r: Float) = Path().apply { addRoundRect(RoundRect(rect, CornerRadius(r))) }
fun rrect(rect: Rect, tl: Float, tr: Float, br: Float, bl: Float) = Path().apply {
    addRoundRect(RoundRect(rect, CornerRadius(tl), CornerRadius(tr), CornerRadius(br), CornerRadius(bl)))
}
fun circlePath(c: Offset, r: Float) = Path().apply { addOval(Rect(c, r)) }

// ------------------------------------------------------------------ shadows

private val shadowPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)

/** Soft drop shadow cast by [shape]. */
fun DrawScope.dropShadow(shape: Path, color: Color = Color.Black.copy(alpha = 0.45f), blur: Float, dx: Float = 0f, dy: Float = 0f) {
    drawIntoCanvas { c ->
        shadowPaint.reset()
        shadowPaint.isAntiAlias = true
        shadowPaint.color = color.toArgb()
        if (blur > 0.5f) shadowPaint.maskFilter = BlurMaskFilter(blur, BlurMaskFilter.Blur.NORMAL)
        c.nativeCanvas.save()
        c.nativeCanvas.translate(dx, dy)
        c.nativeCanvas.drawPath(shape.asAndroidPath(), shadowPaint)
        c.nativeCanvas.restore()
    }
}

/** Shadow cast *inside* [shape] — makes holes, wells and screens look recessed. */
fun DrawScope.innerShadow(shape: Path, color: Color = Color.Black.copy(alpha = 0.6f), blur: Float, dx: Float = 0f, dy: Float = 0f) {
    drawIntoCanvas { c ->
        val nc = c.nativeCanvas
        nc.save()
        nc.clipPath(shape.asAndroidPath())
        val ring = android.graphics.Path().apply {
            fillType = android.graphics.Path.FillType.EVEN_ODD
            addRect(-size.width, -size.height, size.width * 2, size.height * 2, android.graphics.Path.Direction.CW)
            addPath(shape.asAndroidPath(), dx, dy)
        }
        shadowPaint.reset()
        shadowPaint.isAntiAlias = true
        shadowPaint.color = color.toArgb()
        if (blur > 0.5f) shadowPaint.maskFilter = BlurMaskFilter(blur, BlurMaskFilter.Blur.NORMAL)
        nc.drawPath(ring, shadowPaint)
        nc.restore()
    }
}

/** Glow (light bloom) around lit things — LEDs, backlights. */
fun DrawScope.glow(c: Offset, r: Float, color: Color) {
    drawCircle(Brush.radialGradient(listOf(color.copy(alpha = color.alpha * 0.55f), Color.Transparent), c, r), r, c)
}

// ------------------------------------------------------------------ surfaces

/** Molded plastic: base color, soft top-light falloff, and fine grain. */
fun DrawScope.plastic(shape: Path, base: Color, light: Float = 0.10f, grain: Float = 0.35f, gloss: Float = 0f) {
    val b = shape.getBounds()
    drawPath(shape, base)
    drawPath(shape, Brush.verticalGradient(listOf(Color.White.copy(alpha = light), Color.Transparent, Color.Black.copy(alpha = light * 1.2f)), b.top, b.bottom))
    if (grain > 0f) drawPath(shape, Textures.grainBrush, alpha = grain, blendMode = BlendMode.Overlay)
    if (gloss > 0f) {
        clipPath(shape) {
            drawRect(
                Brush.linearGradient(
                    listOf(Color.White.copy(alpha = gloss), Color.White.copy(alpha = gloss * 0.25f), Color.Transparent),
                    Offset(b.left, b.top), Offset(b.left + b.width * 0.55f, b.top + b.height * 0.45f),
                ),
            )
        }
    }
}

/** Brushed metal (anodized when [tint] is colorful). */
fun DrawScope.brushedMetal(shape: Path, tint: Color, strength: Float = 0.55f) {
    val b = shape.getBounds()
    drawPath(shape, tint)
    drawPath(shape, Textures.brushedBrush, alpha = strength, blendMode = BlendMode.Overlay)
    drawPath(
        shape,
        Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.18f), Color.Transparent, Color.White.copy(alpha = 0.06f), Color.Black.copy(alpha = 0.18f)), b.top, b.bottom),
    )
}

/** Spun (concentric) metal disc, e.g. CD lids and knob caps. */
fun DrawScope.spunMetal(c: Offset, r: Float, tint: Color) {
    drawCircle(tint, r, c)
    drawImage(
        Textures.spun,
        dstOffset = androidx.compose.ui.unit.IntOffset((c.x - r).toInt(), (c.y - r).toInt()),
        dstSize = androidx.compose.ui.unit.IntSize((r * 2).toInt(), (r * 2).toInt()),
        alpha = 0.9f,
    )
    // anisotropic highlight streaks typical of spun metal
    drawCircle(
        Brush.sweepGradient(
            listOf(
                Color.White.copy(alpha = 0.0f), Color.White.copy(alpha = 0.45f), Color.White.copy(alpha = 0.0f), Color.Black.copy(alpha = 0.15f),
                Color.White.copy(alpha = 0.0f), Color.White.copy(alpha = 0.40f), Color.White.copy(alpha = 0.0f), Color.Black.copy(alpha = 0.15f), Color.White.copy(alpha = 0.0f),
            ),
            c,
        ),
        r, c,
    )
}

/** A molded edge highlight: light along the top-left, shade along the bottom-right. */
fun DrawScope.bevel(shape: Path, width: Float, light: Float = 0.5f, dark: Float = 0.35f) {
    val b = shape.getBounds()
    drawPath(
        shape,
        Brush.linearGradient(listOf(Color.White.copy(alpha = light), Color.Transparent, Color.Black.copy(alpha = dark)), Offset(b.left, b.top), Offset(b.right, b.bottom)),
        style = Stroke(width),
    )
}

/** Recessed opening in a shell (screen bezel cut-outs, button wells). */
fun DrawScope.recess(shape: Path, fill: Color, depth: Float) {
    drawPath(shape, fill)
    innerShadow(shape, Color.Black.copy(alpha = 0.65f), blur = depth * 1.4f, dy = depth * 0.8f)
    // lip catching light on the lower edge
    val b = shape.getBounds()
    drawPath(shape, Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent, Color.White.copy(alpha = 0.18f)), b.top, b.bottom), style = Stroke(depth * 0.35f))
}

/** Glass over a display: soft diagonal reflection + a crisp sheen band. */
fun DrawScope.glassGlare(shape: Path, strength: Float = 1f) {
    val b = shape.getBounds()
    clipPath(shape) {
        drawRect(
            Brush.linearGradient(
                listOf(Color.White.copy(alpha = 0.16f * strength), Color.White.copy(alpha = 0.04f * strength), Color.Transparent),
                Offset(b.left, b.top), Offset(b.left + b.width * 0.7f, b.top + b.height * 0.7f),
            ),
        )
        val band = Path().apply {
            moveTo(b.left + b.width * 0.55f, b.top); lineTo(b.left + b.width * 0.72f, b.top)
            lineTo(b.left + b.width * 0.30f, b.bottom); lineTo(b.left + b.width * 0.13f, b.bottom); close()
        }
        drawPath(band, Brush.horizontalGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.07f * strength), Color.Transparent), b.left + b.width * 0.13f, b.left + b.width * 0.72f))
    }
}

/** Pixel / sub-pixel grid seen on LCDs up close. */
fun DrawScope.lcdGrid(rect: Rect, pitch: Float, color: Color) {
    var x = rect.left
    while (x < rect.right) { drawLine(color, Offset(x, rect.top), Offset(x, rect.bottom), 1f); x += pitch }
    var y = rect.top
    while (y < rect.bottom) { drawLine(color, Offset(rect.left, y), Offset(rect.right, y), 1f); y += pitch }
}

fun DrawScope.screw(c: Offset, r: Float, angle: Float = 30f) {
    drawCircle(Color.Black.copy(alpha = 0.35f), r * 1.15f, c + Offset(0f, r * 0.15f))
    drawCircle(Brush.radialGradient(listOf(Color(0xFFEDEDED), Color(0xFF8E9096), Color(0xFF5A5C61)), c + Offset(-r * 0.3f, -r * 0.3f), r * 1.6f), r, c)
    rotate(angle, c) {
        drawLine(Color(0xFF3A3B3F), c - Offset(r * 0.7f, 0f), c + Offset(r * 0.7f, 0f), r * 0.25f, StrokeCap.Round)
        drawLine(Color.White.copy(alpha = 0.5f), c - Offset(r * 0.7f, -r * 0.14f), c + Offset(r * 0.7f, r * 0.14f), r * 0.07f)
    }
}

/** Grid of drilled speaker holes inside [rect], optionally clipped to a circle. */
fun DrawScope.speakerHoles(rect: Rect, pitch: Float, holeR: Float, base: Color, circular: Boolean = false, diagonal: Boolean = false) {
    val c = rect.center
    val rr = min(rect.width, rect.height) / 2
    var row = 0
    var y = rect.top + pitch / 2
    while (y < rect.bottom) {
        var x = rect.left + pitch / 2 + if (diagonal && row % 2 == 1) pitch / 2 else 0f
        while (x < rect.right) {
            val inside = !circular || (x - c.x) * (x - c.x) + (y - c.y) * (y - c.y) < (rr - holeR) * (rr - holeR)
            if (inside) {
                drawCircle(Color.White.copy(alpha = 0.22f), holeR, Offset(x, y + holeR * 0.35f))
                drawCircle(base.darken(0.75f), holeR, Offset(x, y))
                drawCircle(Color.Black.copy(alpha = 0.6f), holeR * 0.7f, Offset(x, y - holeR * 0.15f))
            }
            x += pitch
        }
        y += pitch; row++
    }
}

// ------------------------------------------------------------------ controls

/** Convex round button sitting in a molded well. */
fun DrawScope.domeButton(c: Offset, r: Float, color: Color, pressed: Boolean, well: Boolean = true, gloss: Float = 0.55f) {
    if (well) {
        val wp = circlePath(c, r * 1.14f)
        drawPath(wp, Color.Black.copy(alpha = 0.28f))
        innerShadow(wp, Color.Black.copy(alpha = 0.7f), blur = r * 0.14f, dy = r * 0.08f)
    }
    val cc = if (pressed) c + Offset(0f, r * 0.04f) else c
    if (!pressed) dropShadow(circlePath(cc, r), Color.Black.copy(alpha = 0.55f), blur = r * 0.2f, dy = r * 0.14f)
    drawCircle(
        Brush.radialGradient(listOf(color.lighten(0.28f), color, color.darken(0.42f)), cc + Offset(-r * 0.32f, -r * 0.38f), r * 1.55f),
        r, cc,
    )
    // side wall: darker ring toward the bottom
    drawCircle(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.30f), Color.Transparent, Color.Black.copy(alpha = 0.35f)), cc.y - r, cc.y + r), r - r * 0.035f, cc, style = Stroke(r * 0.07f))
    // specular
    if (gloss > 0f) {
        drawOval(
            Brush.radialGradient(listOf(Color.White.copy(alpha = gloss), Color.Transparent), cc + Offset(-r * 0.22f, -r * 0.5f), r * 0.55f),
            topLeft = cc + Offset(-r * 0.72f, -r * 0.86f), size = Size(r * 1.0f, r * 0.62f),
        )
    }
    if (pressed) drawCircle(Color.Black.copy(alpha = 0.12f), r, cc)
}

/** Rubber pill button (SELECT / START). */
fun DrawScope.rubberPill(rect: Rect, color: Color, pressed: Boolean) {
    val r = rect.height / 2
    val well = rrect(Rect(rect.left - r * 0.35f, rect.top - r * 0.35f, rect.right + r * 0.35f, rect.bottom + r * 0.35f), r * 1.35f)
    drawPath(well, Color.Black.copy(alpha = 0.22f))
    innerShadow(well, Color.Black.copy(alpha = 0.6f), blur = r * 0.35f, dy = r * 0.2f)
    val body = rrect(if (pressed) rect.translate(0f, r * 0.1f) else rect, r)
    if (!pressed) dropShadow(body, Color.Black.copy(alpha = 0.5f), blur = r * 0.4f, dy = r * 0.3f)
    drawPath(body, Brush.verticalGradient(listOf(color.lighten(0.18f), color, color.darken(0.3f)), rect.top, rect.bottom))
    drawPath(body, Textures.grainBrush, alpha = 0.5f, blendMode = BlendMode.Overlay)
    drawPath(body, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.25f), Color.Transparent), rect.top, rect.center.y), style = Stroke(r * 0.12f))
}

/** Arms of a D-pad: 0 up, 1 right, 2 down, 3 left. */
fun dpadArmAt(local: Offset, size: Size): Int {
    val dx = local.x - size.width / 2
    val dy = local.y - size.height / 2
    return if (kotlin.math.abs(dx) > kotlin.math.abs(dy)) (if (dx > 0) 1 else 3) else (if (dy > 0) 2 else 0)
}

/** Cross-shaped D-pad with molded well, bevels, pivot dimple and embossed arrows. */
fun DrawScope.dpad(rect: Rect, color: Color, pressedArm: Int) {
    val s = min(rect.width, rect.height)
    val o = Offset(rect.center.x - s / 2, rect.center.y - s / 2)
    val arm = s / 3f
    val cr = arm * 0.16f
    fun cross(inflate: Float, shift: Offset = Offset.Zero): Path {
        val v = rrect(Rect(o.x + arm - inflate, o.y - inflate, o.x + arm * 2 + inflate, o.y + s + inflate).translate(shift), cr + inflate)
        val h = rrect(Rect(o.x - inflate, o.y + arm - inflate, o.x + s + inflate, o.y + arm * 2 + inflate).translate(shift), cr + inflate)
        return Path().apply { op(v, h, PathOperation.Union) }
    }
    val well = cross(s * 0.045f)
    drawPath(well, Color.Black.copy(alpha = 0.3f))
    innerShadow(well, Color.Black.copy(alpha = 0.75f), blur = s * 0.03f, dy = s * 0.02f)
    // tilt: pressed arm sinks, the opposite rises slightly
    val tilt = when (pressedArm) { 0 -> Offset(0f, 1f); 1 -> Offset(-1f, 0f); 2 -> Offset(0f, -1f); 3 -> Offset(1f, 0f); else -> Offset.Zero } * (s * 0.012f)
    val body = cross(0f)
    dropShadow(body, Color.Black.copy(alpha = if (pressedArm >= 0) 0.35f else 0.55f), blur = s * 0.04f, dx = -tilt.x, dy = s * 0.035f - tilt.y)
    drawPath(body, Brush.linearGradient(listOf(color.lighten(0.18f), color, color.darken(0.35f)), Offset(o.x, o.y), Offset(o.x + s, o.y + s)))
    drawPath(body, Textures.grainBrush, alpha = 0.35f, blendMode = BlendMode.Overlay)
    bevel(body, s * 0.018f, light = 0.35f, dark = 0.5f)
    // pressed arm shading
    if (pressedArm >= 0) {
        val armRect = when (pressedArm) {
            0 -> Rect(o.x + arm, o.y, o.x + arm * 2, o.y + arm)
            1 -> Rect(o.x + arm * 2, o.y + arm, o.x + s, o.y + arm * 2)
            2 -> Rect(o.x + arm, o.y + arm * 2, o.x + arm * 2, o.y + s)
            else -> Rect(o.x, o.y + arm, o.x + arm, o.y + arm * 2)
        }
        clipPath(body) { drawRect(Color.Black.copy(alpha = 0.22f), armRect.topLeft, armRect.size) }
    }
    // pivot dimple
    val c = Offset(o.x + s / 2, o.y + s / 2)
    drawCircle(Brush.radialGradient(listOf(Color.Black.copy(alpha = 0.35f), Color.Transparent), c, arm * 0.42f), arm * 0.42f, c)
    drawCircle(Color.White.copy(alpha = 0.08f), arm * 0.38f, c + Offset(0f, arm * 0.05f), style = Stroke(1.5f))
    // embossed arrows
    fun tri(cx: Float, cy: Float, dir: Int): Path = Path().apply {
        val k = arm * 0.17f
        when (dir) {
            0 -> { moveTo(cx, cy - k); lineTo(cx + k, cy + k * 0.6f); lineTo(cx - k, cy + k * 0.6f) }
            1 -> { moveTo(cx + k, cy); lineTo(cx - k * 0.6f, cy + k); lineTo(cx - k * 0.6f, cy - k) }
            2 -> { moveTo(cx, cy + k); lineTo(cx + k, cy - k * 0.6f); lineTo(cx - k, cy - k * 0.6f) }
            else -> { moveTo(cx - k, cy); lineTo(cx + k * 0.6f, cy + k); lineTo(cx + k * 0.6f, cy - k) }
        }
        close()
    }
    listOf(
        tri(c.x, o.y + arm * 0.5f, 0), tri(o.x + s - arm * 0.5f, c.y, 1),
        tri(c.x, o.y + s - arm * 0.5f, 2), tri(o.x + arm * 0.5f, c.y, 3),
    ).forEach { t ->
        drawPath(t.also { it.translate(Offset(0f, 1.2f)) }, Color.White.copy(alpha = 0.10f))
        drawPath(t.also { it.translate(Offset(0f, -1.2f)) }, Color.Black.copy(alpha = 0.35f))
    }
}

/**
 * Chunky mechanical key seen slightly from above (cassette decks, boomboxes):
 * a lit top face and a darker front face that shortens when pressed.
 */
fun DrawScope.pianoKey(rect: Rect, face: Color, pressed: Boolean, depth: Float = rect.height * 0.16f, latched: Boolean = false) {
    val d = when { pressed -> depth * 0.25f; latched -> depth * 0.45f; else -> depth }
    val top = Rect(rect.left, rect.top + (depth - d), rect.right, rect.bottom - d)
    val front = Rect(rect.left, top.bottom - 2f, rect.right, top.bottom + d)
    val r = min(rect.width, rect.height) * 0.08f
    // slot the key travels in
    val slot = rrect(Rect(rect.left - 3f, rect.top - 3f, rect.right + 3f, rect.bottom + 3f), r + 2f)
    drawPath(slot, Color.Black.copy(alpha = 0.55f))
    innerShadow(slot, Color.Black.copy(alpha = 0.8f), blur = 6f, dy = 3f)
    // front face
    drawPath(rrect(front, 0f, 0f, r, r), Brush.verticalGradient(listOf(face.darken(0.35f), face.darken(0.55f)), front.top, front.bottom))
    // top face
    val tp = rrect(top, r)
    drawPath(tp, Brush.verticalGradient(listOf(face.lighten(0.25f), face, face.darken(0.12f)), top.top, top.bottom))
    drawPath(tp, Textures.brushedBrush, alpha = 0.3f, blendMode = BlendMode.Overlay)
    drawLine(Color.White.copy(alpha = 0.55f), Offset(top.left + r, top.top + 1.5f), Offset(top.right - r, top.top + 1.5f), 2f)
    if (pressed) drawPath(tp, Color.Black.copy(alpha = 0.08f))
}

/** Knurled metal knob with a pointer line; [rotation] in degrees. */
fun DrawScope.knob(c: Offset, r: Float, rotation: Float, cap: Color = Color(0xFFD9D9DC), pointer: Color = Color(0xFF2B1A10)) {
    dropShadow(circlePath(c, r), Color.Black.copy(alpha = 0.6f), blur = r * 0.25f, dy = r * 0.18f)
    // knurled skirt
    drawCircle(Brush.verticalGradient(listOf(cap.darken(0.1f), cap.darken(0.55f)), c.y - r, c.y + r), r, c)
    rotate(rotation, c) {
        for (i in 0 until 60) {
            val a = Math.toRadians((i * 6).toDouble()).toFloat()
            drawLine(
                if (i % 2 == 0) Color.Black.copy(alpha = 0.35f) else Color.White.copy(alpha = 0.18f),
                Offset(c.x + cos(a) * r * 0.86f, c.y + sin(a) * r * 0.86f), Offset(c.x + cos(a) * r, c.y + sin(a) * r), 2f,
            )
        }
    }
    // spun cap
    spunMetal(c, r * 0.8f, cap)
    drawCircle(Color.Black.copy(alpha = 0.25f), r * 0.8f, c, style = Stroke(1.5f))
    rotate(rotation, c) {
        drawLine(pointer, Offset(c.x, c.y - r * 0.72f), Offset(c.x, c.y - r * 0.38f), r * 0.07f, StrokeCap.Round)
    }
}

// ------------------------------------------------------------------ text

private val textPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)

enum class Align { Left, Center, Right }

/** Draw text with the platform renderer (works in-app and in widget bitmaps). [y] is the baseline. */
fun DrawScope.text(
    s: String,
    x: Float,
    y: Float,
    sizePx: Float,
    color: Color,
    typeface: Typeface = Typeface.DEFAULT_BOLD,
    align: Align = Align.Left,
    spacing: Float = 0f,
    italic: Boolean = false,
    maxWidth: Float = Float.MAX_VALUE,
    emboss: Float = 0f,
) {
    drawIntoCanvas { c ->
        val p = textPaint
        p.reset()
        p.isAntiAlias = true
        p.typeface = typeface
        p.textSize = sizePx
        p.letterSpacing = spacing
        p.textSkewX = if (italic) -0.2f else 0f
        p.textAlign = when (align) { Align.Left -> android.graphics.Paint.Align.LEFT; Align.Center -> android.graphics.Paint.Align.CENTER; Align.Right -> android.graphics.Paint.Align.RIGHT }
        var str = s
        if (p.measureText(str) > maxWidth) {
            while (str.isNotEmpty() && p.measureText("$str…") > maxWidth) str = str.dropLast(1)
            str = "$str…"
        }
        if (emboss > 0f) {
            p.color = Color.White.copy(alpha = 0.35f).toArgb()
            c.nativeCanvas.drawText(str, x, y + emboss, p)
            p.color = Color.Black.copy(alpha = 0.35f).toArgb()
            c.nativeCanvas.drawText(str, x, y - emboss * 0.6f, p)
        }
        p.color = color.toArgb()
        c.nativeCanvas.drawText(str, x, y, p)
    }
}

fun measureText(s: String, sizePx: Float, typeface: Typeface = Typeface.DEFAULT_BOLD, spacing: Float = 0f): Float {
    val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
    p.typeface = typeface; p.textSize = sizePx; p.letterSpacing = spacing
    return p.measureText(s)
}

object Faces {
    val sans: Typeface = Typeface.create("sans-serif", Typeface.NORMAL)
    val sansBold: Typeface = Typeface.create("sans-serif", Typeface.BOLD)
    val sansBlackItalic: Typeface = Typeface.create("sans-serif-black", Typeface.ITALIC)
    val sansBlack: Typeface = Typeface.create("sans-serif-black", Typeface.NORMAL)
    val condensed: Typeface = Typeface.create("sans-serif-condensed", Typeface.BOLD)
    val serif: Typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
    val serifBold: Typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
    val serifItalic: Typeface = Typeface.create(Typeface.SERIF, Typeface.ITALIC)
    val serifBoldItalic: Typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD_ITALIC)
    val mono: Typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
    val cursive: Typeface = Typeface.create("cursive", Typeface.BOLD)
}
