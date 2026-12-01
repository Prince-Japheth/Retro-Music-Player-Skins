package com.retrodeck.app.ui.skins

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import com.retrodeck.app.ui.render.Align
import com.retrodeck.app.ui.render.Faces
import com.retrodeck.app.ui.render.darken
import com.retrodeck.app.ui.render.domeButton
import com.retrodeck.app.ui.render.dpad
import com.retrodeck.app.ui.render.glassGlare
import com.retrodeck.app.ui.render.glow
import com.retrodeck.app.ui.render.lighten
import com.retrodeck.app.ui.render.plastic
import com.retrodeck.app.ui.render.recess
import com.retrodeck.app.ui.render.rrect
import com.retrodeck.app.ui.render.rubberPill
import com.retrodeck.app.ui.render.text
import kotlin.math.min

/** Mini landscape handheld: LCD in the middle, D-pad left (left/right arms = prev/next), A right = play. */
internal fun handheldWidgetGeo(w: Float, h: Float): WidgetGeometry {
    val lcdH = min(h * 0.72f, w * 0.44f * 0.9f)
    val lcdW = lcdH / 0.9f
    val lcd = Rect(w / 2 - lcdW / 2, h * 0.08f, w / 2 + lcdW / 2, h * 0.08f + lcdH)
    val sideW = lcd.left - lcdW * 0.1f
    val ds = min(sideW * 0.74f, h * 0.5f)
    val dpad = Rect(Offset(sideW / 2, h * 0.56f), ds / 2)
    val prev = Rect(dpad.left, dpad.top, dpad.center.x, dpad.bottom)
    val next = Rect(dpad.center.x, dpad.top, dpad.right, dpad.bottom)
    val r = min(sideW * 0.25f, h * 0.16f)
    val a = Rect(Offset(w - sideW / 2, h * 0.54f), r)
    return WidgetGeometry(lcd, listOf(prev, a, next))
}

internal fun DrawScope.drawHandheldWidget(
    f: WidgetFrame,
    body: Color,
    bezel: Color,
    buttonColor: Color,
    dpadColor: Color,
    ink: Color,
    lcd: DrawScope.() -> Unit,
) {
    val shell = rrect(Rect(Offset.Zero, size), size.height * 0.16f)
    plastic(shell, body, light = 0.16f, grain = 0.45f, gloss = 0.14f)
    val l = f.geo.screen
    val bz = Rect(l.left - l.width * 0.1f, 0f, l.right + l.width * 0.1f, l.bottom + size.height * 0.08f)
    val bzShape = rrect(bz, 0f, 0f, size.height * 0.1f, size.height * 0.1f)
    drawPath(bzShape, Brush.verticalGradient(listOf(bezel.lighten(0.1f), bezel.darken(0.2f)), bz.top, bz.bottom))
    recess(rrect(l.inflate(2f), 3f), Color.Black, 4f)
    translate(l.left, l.top) {
        clipRect(0f, 0f, l.width, l.height) { drawIntoLcd(l.size) { lcd() } }
    }
    glassGlare(bzShape, 0.6f)
    val ledC = Offset((bz.left + l.left) / 2, l.top + l.height * 0.3f)
    drawCircle(if (f.np.isPlaying) Color(0xFFFF3B30) else Color(0xFF4A1512), size.height * 0.018f, ledC)
    if (f.np.isPlaying) glow(ledC, size.height * 0.06f, Color(0xFFFF3B30))
    val prev = f.geo.buttons[0]
    dpad(Rect(prev.left, prev.top, prev.right + prev.width, prev.bottom), dpadColor, -1)
    val a = f.geo.buttons[1]
    domeButton(a.center, a.width / 2 / 1.16f, buttonColor, false, gloss = 0.4f)
    text("PLAY", a.center.x, a.bottom + size.height * 0.07f, size.height * 0.055f, ink, Faces.sansBold, Align.Center, spacing = 0.1f)
    val pillW = l.width * 0.2f
    rubberPill(Rect(size.width / 2 - pillW / 2, bz.bottom + size.height * 0.035f, size.width / 2 + pillW / 2, bz.bottom + size.height * 0.035f + pillW * 0.3f), Color(0xFF6E6B66), false)
}

/** Runs [block] with the DrawScope's size temporarily set to [s], so full-screen LCD painters can be reused. */
internal inline fun DrawScope.drawIntoLcd(s: Size, crossinline block: DrawScope.() -> Unit) {
    val old = drawContext.size
    drawContext.size = s
    block()
    drawContext.size = old
}
