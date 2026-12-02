package com.retrodeck.app.ui.render

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import kotlin.math.atan2
import kotlin.math.min

fun View.clickDown() = performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
fun View.clickUp() {
    if (Build.VERSION.SDK_INT >= 27) performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY_RELEASE)
}
fun View.tick() = performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)

/**
 * A pressable surface: reports press state for drawing, gives a physical haptic click on
 * press and release, and fires [onClick] on release inside.
 */
@Composable
fun Pressable(
    onClick: () -> Unit,
    modifier: Modifier,
    enabled: Boolean = true,
    onLongPress: (() -> Unit)? = null,
    draw: DrawScope.(pressed: Boolean) -> Unit,
) {
    val view = LocalView.current
    var pressed by remember { mutableStateOf(false) }
    val click by rememberUpdatedState(onClick)
    val long by rememberUpdatedState(onLongPress)
    Box(
        modifier
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectTapGestures(
                    onPress = {
                        pressed = true
                        view.clickDown()
                        tryAwaitRelease()
                        pressed = false
                        view.clickUp()
                    },
                    onTap = { click() },
                    onLongPress = if (long != null) { _ -> long?.invoke() } else null,
                )
            }
            .drawBehind { draw(pressed) },
    )
}

/** Convex round button in a well, with an optional molded label printed on its face. */
@Composable
fun DomeButton(
    onClick: () -> Unit,
    modifier: Modifier,
    color: Color,
    label: String? = null,
    labelColor: Color = Color.Black.copy(alpha = 0.35f),
    gloss: Float = 0.5f,
    well: Boolean = true,
    enabled: Boolean = true,
) = Pressable(onClick, modifier, enabled) { pressed ->
    val r = size.minDimension / 2 / (if (well) 1.16f else 1.05f)
    domeButton(center, r, color, pressed, well, gloss)
    if (label != null) {
        val dy = if (pressed) r * 0.04f else 0f
        text(label, center.x, center.y + r * 0.22f + dy, r * 0.62f, labelColor, Faces.sansBold, Align.Center, emboss = 1.2f)
    }
}

/** Rubber pill (SELECT/START/MENU). Draw area should be ~3.4:1. */
@Composable
fun PillButton(onClick: () -> Unit, modifier: Modifier, color: Color) = Pressable(onClick, modifier) { pressed ->
    val h = size.height * 0.62f
    val rect = Rect(size.width * 0.12f, (size.height - h) / 2, size.width * 0.88f, (size.height + h) / 2)
    rubberPill(rect, color, pressed)
}

/** D-pad. Calls [onArm] with 0 up, 1 right, 2 down, 3 left on release. Long-press repeats are not needed for music. */
@Composable
fun DPadControl(modifier: Modifier, color: Color, painter: (DrawScope.(Rect, Int) -> Unit)? = null, onArm: (Int) -> Unit) {
    val view = LocalView.current
    var pressed by remember { mutableIntStateOf(-1) }
    val handler by rememberUpdatedState(onArm)
    Box(
        modifier
            .pointerInput(Unit) {
                detectTapGestures(onPress = { p ->
                    val arm = dpadArmAt(p, androidx.compose.ui.geometry.Size(size.width.toFloat(), size.height.toFloat()))
                    pressed = arm
                    view.clickDown()
                    val ok = tryAwaitRelease()
                    pressed = -1
                    view.clickUp()
                    if (ok) handler(arm)
                })
            }
            .drawBehind { if (painter != null) painter(Rect(Offset.Zero, size), pressed) else dpad(Rect(Offset.Zero, size), color, pressed) },
    )
}

/** Mechanical piano key with a glyph printed on the top face. */
@Composable
fun KeyControl(
    onClick: () -> Unit,
    modifier: Modifier,
    face: Color,
    glyph: String,
    glyphColor: Color = Color(0xFF1C2230),
    latched: Boolean = false,
    caption: String? = null,
) = Pressable(onClick, modifier) { pressed ->
    val depth = size.height * 0.16f
    pianoKey(Rect(Offset.Zero, size), face, pressed, depth, latched)
    val d = when { pressed -> depth * 0.75f; latched -> depth * 0.55f; else -> 0f }
    val cy = (size.height - depth) / 2 + d
    val gs = min(size.width * 0.32f, size.height * 0.3f)
    text(glyph, size.width / 2, cy + gs * 0.36f - if (caption != null) gs * 0.25f else 0f, gs, glyphColor, Faces.sansBlack, Align.Center)
    if (caption != null) text(caption, size.width / 2, cy + gs * 0.95f, gs * 0.42f, glyphColor.copy(alpha = 0.8f), Faces.condensed, Align.Center, spacing = 0.08f)
}

/** Rotary knob you turn by dragging around it; [onStep] gets ±1 per [stepDegrees]. */
@Composable
fun KnobControl(modifier: Modifier, stepDegrees: Float, cap: Color = Color(0xFFD9D9DC), onStep: (Int) -> Unit) {
    val view = LocalView.current
    var rotation by remember { mutableFloatStateOf(0f) }
    val step by rememberUpdatedState(onStep)
    Box(
        modifier
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    val c = Offset(size.width / 2f, size.height / 2f)
                    fun ang(p: Offset) = Math.toDegrees(atan2((p.y - c.y).toDouble(), (p.x - c.x).toDouble())).toFloat()
                    var last = ang(down.position)
                    var acc = 0f
                    while (true) {
                        val ev = awaitPointerEvent()
                        val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                        if (!ch.pressed) break
                        val a = ang(ch.position)
                        var d = a - last
                        if (d > 180) d -= 360
                        if (d < -180) d += 360
                        last = a; rotation += d; acc += d
                        while (acc >= stepDegrees) { acc -= stepDegrees; step(1); view.tick() }
                        while (acc <= -stepDegrees) { acc += stepDegrees; step(-1); view.tick() }
                        ch.consume()
                    }
                }
            }
            .drawBehind { knob(center, size.minDimension / 2 * 0.9f, rotation, cap) },
    )
}

/** Bat-handle toggle switch (hi-fi). */
@Composable
fun ToggleControl(onClick: () -> Unit, modifier: Modifier, up: Boolean, plate: Color = Color(0xFF1C130B)) =
    Pressable(onClick, modifier) { pressed ->
        val c = center
        val w = size.width
        // escutcheon nut
        dropShadow(circlePath(c, w * 0.34f), blur = w * 0.08f, dy = w * 0.05f)
        drawCircle(Brush.radialGradient(listOf(Color(0xFFF4F4F4), Color(0xFF8C8C90), Color(0xFF55565B)), c + Offset(-w * 0.1f, -w * 0.1f), w * 0.45f), w * 0.34f, c)
        drawCircle(plate, w * 0.16f, c)
        val dir = if (pressed) 0f else if (up) -1f else 1f
        val tip = c + Offset(0f, dir * size.height * 0.36f)
        drawLine(Color.Black.copy(alpha = 0.35f), c + Offset(w * 0.06f, w * 0.08f), tip + Offset(w * 0.06f, w * 0.1f), w * 0.14f, StrokeCap.Round)
        drawLine(Brush.horizontalGradient(listOf(Color(0xFF9A9A9E), Color.White, Color(0xFF8A8A8E)), c.x - w * 0.07f, c.x + w * 0.07f), c, tip, w * 0.14f, StrokeCap.Round)
        drawCircle(Brush.radialGradient(listOf(Color.White, Color(0xFFA0A0A4)), tip + Offset(-w * 0.04f, -w * 0.04f), w * 0.14f), w * 0.11f, tip)
    }

/** Small sliding switch (HOLD). */
@Composable
fun SlideSwitch(on: Boolean, onToggle: () -> Unit, modifier: Modifier, track: Color, knobColor: Color, onColor: Color) =
    Pressable(onToggle, modifier) { _ ->
        val r = size.height / 2
        val trackPath = rrect(Rect(Offset.Zero, size), r)
        drawPath(trackPath, if (on) onColor else track)
        innerShadow(trackPath, blur = r * 0.5f, dy = r * 0.3f)
        val kx = if (on) size.width - r else r
        val kc = Offset(kx, r)
        dropShadow(circlePath(kc, r * 0.82f), blur = r * 0.3f, dy = r * 0.2f)
        drawCircle(Brush.radialGradient(listOf(knobColor.lighten(0.4f), knobColor, knobColor.darken(0.3f)), kc + Offset(-r * 0.3f, -r * 0.3f), r * 1.3f), r * 0.82f, kc)
        for (i in -1..1) drawLine(Color.Black.copy(alpha = 0.25f), kc + Offset(i * r * 0.22f, -r * 0.35f), kc + Offset(i * r * 0.22f, r * 0.35f), 1.5f)
    }
