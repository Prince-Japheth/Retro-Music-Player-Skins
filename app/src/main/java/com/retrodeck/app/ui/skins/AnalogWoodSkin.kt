package com.retrodeck.app.ui.skins

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private val Walnut = Color(0xFF5A3420)
private val WalnutDark = Color(0xFF3A1F12)
private val Brass = Color(0xFFC9A35B)
private val Amber = Color(0xFFFFB547)
private val Cream = Color(0xFFF4E4C1)

val AnalogWoodSkin = Skin(
    id = "analogwood",
    name = "Analog Wood 74",
    inspiredBy = "70s wood & brass hi-fi receiver",
    era = "70s",
    backdrop = Brush.verticalGradient(listOf(Color(0xFF3B2A20), Color(0xFF14100D))),
    portraitAspect = 0.64f,
    wideAspect = 1.9f,
    screenWeight = 0.55f,
    swatch = listOf(Walnut, Brass, Amber),
    widget = WidgetStyle(
        body = Walnut, screen = Color(0xFF2A1606), screenInk = Amber,
        buttonFace = Brass, buttonInk = WalnutDark, accent = Color(0xFFFF6A2B), font = WidgetFont.Serif,
    ),
    shell = { modifier, content ->
        Box(
            modifier
                .shadow(18.dp, RoundedCornerShape(12.dp))
                .clip(RoundedCornerShape(12.dp))
                .drawWithCache {
                    val rnd = Random(42)
                    val grains = List(90) { Triple(rnd.nextFloat(), rnd.nextFloat() * 0.6f + 0.2f, rnd.nextFloat()) }
                    onDrawBehind {
                        drawRect(Brush.linearGradient(listOf(Color(0xFF6E4029), Walnut, WalnutDark, Walnut)))
                        grains.forEach { (y, a, phase) ->
                            val yy = y * size.height
                            val amp = size.height * 0.012f
                            var x = 0f
                            var prev = Offset(0f, yy)
                            while (x <= size.width) {
                                val p = Offset(x, yy + sin(x / size.width * 9f + phase * 6f) * amp)
                                drawLine(Color.Black.copy(alpha = 0.10f * a), prev, p, 1.5f)
                                prev = p; x += 12f
                            }
                        }
                    }
                }
                .padding(12.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFFE0C48A), Brass, Color(0xFFA88440))))
                .drawBehind {
                    var x = 0f
                    while (x < size.width) { drawLine(Color.White.copy(alpha = 0.06f), Offset(x, 0f), Offset(x, size.height), 1f); x += 2.5f }
                }
                .padding(12.dp),
            content = content,
        )
    },
    screen = { env, modifier -> TunerGlass(env, modifier) },
    controls = { env, modifier -> HiFiControls(env, modifier) },
)

@Composable
private fun TunerGlass(env: SkinEnv, modifier: Modifier) {
    val np = env.np
    val clock = rememberMusicClock(np.isPlaying, spinUpSeconds = 0.9f)
    val pos = rememberLivePosition(np)
    val progress = if (np.durationMs > 0) pos.toFloat() / np.durationMs else 0f
    Column(
        modifier
            .clip(RoundedCornerShape(6.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF1A0D04), Color(0xFF2E1706), Color(0xFF1A0D04))))
            .border(2.dp, Color(0xFF6B5020), RoundedCornerShape(6.dp))
            .padding(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Txt("ANALOG WOOD", TextStyle(color = Amber.copy(alpha = 0.9f), fontSize = 11.sp, letterSpacing = 3.sp, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold))
            Spacer(Modifier.weight(1f))
            Box(Modifier.size(8.dp).clip(CircleShape).background(if (np.isPlaying) Color(0xFF4CFF6A) else Color(0xFF1E3B22)))
            Txt(" STEREO", TextStyle(color = Amber.copy(alpha = 0.7f), fontSize = 10.sp))
        }
        // FM dial with moving needle = song progress
        Canvas(Modifier.fillMaxWidth().height(54.dp).padding(vertical = 4.dp)) { drawDial(progress) }
        Txt(
            if (np.hasTrack) np.title else "Tune to a station",
            TextStyle(color = Cream, fontSize = 22.sp, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic),
        )
        Txt(
            if (np.hasTrack) "${np.artist}  ·  ${formatTime(pos)} / ${formatTime(np.durationMs)}" else "Play something on Spotify",
            TextStyle(color = Amber, fontSize = 13.sp, fontFamily = FontFamily.Serif),
        )
        Row(Modifier.weight(1f).fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            VuMeter("L", clock, 0, Modifier.weight(1f).fillMaxSize())
            VuMeter("R", clock, 3, Modifier.weight(1f).fillMaxSize())
        }
    }
}

private fun DrawScope.drawDial(progress: Float) {
    val glow = Brush.verticalGradient(listOf(Amber.copy(alpha = 0.0f), Amber.copy(alpha = 0.18f), Amber.copy(alpha = 0.0f)))
    drawRect(glow)
    val freqs = listOf(88, 92, 96, 100, 104, 108)
    val left = size.width * 0.04f
    val right = size.width * 0.96f
    for (i in 0..40) {
        val x = left + (right - left) * i / 40f
        val major = i % 8 == 0
        drawLine(Amber.copy(alpha = if (major) 0.95f else 0.5f), Offset(x, size.height * 0.15f), Offset(x, size.height * if (major) 0.55f else 0.38f), if (major) 2f else 1.2f)
    }
    val paint = android.graphics.Paint().apply {
        color = android.graphics.Color.argb(230, 255, 181, 71)
        textSize = size.height * 0.28f
        textAlign = android.graphics.Paint.Align.CENTER
        isAntiAlias = true
        typeface = android.graphics.Typeface.SERIF
    }
    freqs.forEachIndexed { i, f ->
        val x = left + (right - left) * i / (freqs.size - 1)
        drawContext.canvas.nativeCanvas.drawText("$f", x, size.height * 0.92f, paint)
    }
    val nx = left + (right - left) * progress
    drawLine(Color(0xFFFF4A1F), Offset(nx, 0f), Offset(nx, size.height), 3f)
    drawLine(Color(0x55FF4A1F), Offset(nx, 0f), Offset(nx, size.height), 9f)
}

@Composable
private fun VuMeter(label: String, clock: MusicClock, band: Int, modifier: Modifier) {
    Box(
        modifier
            .clip(RoundedCornerShape(4.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFFFFF1CF), Color(0xFFF1D79A))))
            .border(2.dp, Color(0xFF6B5020), RoundedCornerShape(4.dp)),
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val pivot = Offset(size.width / 2, size.height * 1.05f)
            val r = minOf(size.height * 0.85f, size.width * 0.6f)
            // scale arc
            val sweep = 90f
            val start = 270f - sweep / 2
            drawArc(Color(0xFF3B2A1A), start, sweep * 0.72f, false, Offset(pivot.x - r, pivot.y - r), Size(r * 2, r * 2), style = Stroke(2f))
            drawArc(Color(0xFFD7261E), start + sweep * 0.72f, sweep * 0.28f, false, Offset(pivot.x - r, pivot.y - r), Size(r * 2, r * 2), style = Stroke(4f))
            for (i in 0..10) {
                val a = Math.toRadians((start + sweep * i / 10f).toDouble()).toFloat()
                val o = Offset(pivot.x + cos(a) * r, pivot.y + sin(a) * r)
                val inner = Offset(pivot.x + cos(a) * r * 0.9f, pivot.y + sin(a) * r * 0.9f)
                drawLine(if (i >= 8) Color(0xFFD7261E) else Color(0xFF3B2A1A), inner, o, 1.5f)
            }
            // needle
            val level = (clock.level(band, 6) * 0.85f + clock.beat() * 0.15f).coerceIn(0f, 1f)
            val a = Math.toRadians((start + sweep * level).toDouble()).toFloat()
            drawLine(Color(0xFF1B120A), pivot, Offset(pivot.x + cos(a) * r * 1.02f, pivot.y + sin(a) * r * 1.02f), 2.5f, StrokeCap.Round)
        }
        Txt("VU  $label", TextStyle(color = Color(0xFF3B2A1A), fontSize = 9.sp, fontWeight = FontWeight.Bold), Modifier.align(Alignment.TopStart).padding(4.dp))
    }
}

@Composable
private fun HiFiControls(env: SkinEnv, modifier: Modifier) {
    val np = env.np
    BoxWithConstraints(modifier.padding(top = 12.dp)) {
        val knob = minOf(maxWidth / 3.4f, maxHeight * 0.62f)
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceEvenly) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                RotaryKnob("VOLUME", knob, stepDegrees = 28f) { dir -> if (dir > 0) env.actions.volumeUp() else env.actions.volumeDown() }
                RotaryKnob("TUNING", knob, stepDegrees = 14f) { dir -> env.actions.seekBy(dir * 5_000L) }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                Toggle("◀◀", up = false) { env.actions.previous() }
                Toggle(if (np.isPlaying) "PLAY" else "PAUSE", up = np.isPlaying) { env.actions.playPause() }
                Toggle("▶▶", up = false) { env.actions.next() }
                Toggle("SKIN", up = false) { env.actions.openMenu() }
            }
        }
    }
}

/** A knurled metal knob you turn by dragging around it. Calls [onStep] with ±1 per [stepDegrees]. */
@Composable
fun RotaryKnob(label: String, size: Dp, stepDegrees: Float, onStep: (Int) -> Unit) {
    val haptics = LocalHapticFeedback.current
    var rotation by remember { mutableFloatStateOf(0f) }
    val step by rememberUpdatedState(onStep)
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .size(size)
                .shadow(8.dp, CircleShape)
                .clip(CircleShape)
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        val c = Offset(this.size.width / 2f, this.size.height / 2f)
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
                            last = a
                            rotation += d
                            acc += d
                            while (acc >= stepDegrees) { acc -= stepDegrees; step(1); haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
                            while (acc <= -stepDegrees) { acc += stepDegrees; step(-1); haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
                            ch.consume()
                        }
                    }
                }
                .drawBehind {
                    val r = this.size.minDimension / 2
                    drawCircle(Brush.sweepGradient(listOf(Color(0xFFEDEDED), Color(0xFF8A8A8A), Color(0xFFF7F7F7), Color(0xFF6E6E6E), Color(0xFFEDEDED))), r)
                    rotate(rotation) {
                        for (i in 0 until 48) {
                            val a = i * (360f / 48)
                            val rad = Math.toRadians(a.toDouble()).toFloat()
                            drawLine(Color.Black.copy(alpha = 0.25f), Offset(center.x + cos(rad) * r * 0.86f, center.y + sin(rad) * r * 0.86f), Offset(center.x + cos(rad) * r, center.y + sin(rad) * r), 2f)
                        }
                        drawCircle(Brush.radialGradient(listOf(Color(0xFFFAFAFA), Color(0xFFB5B5B5))), r * 0.78f)
                        drawLine(Color(0xFF2B1A10), Offset(center.x, center.y - r * 0.72f), Offset(center.x, center.y - r * 0.35f), r * 0.08f, StrokeCap.Round)
                    }
                },
        )
        Txt(label, TextStyle(color = WalnutDark, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp), Modifier.padding(top = 6.dp))
    }
}

@Composable
private fun Toggle(label: String, up: Boolean, onClick: () -> Unit) {
    val lever by animateFloatAsState(if (up) 1f else 0f, label = "lever")
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        PressButton(onClick, Modifier.size(34.dp, 44.dp), RoundedCornerShape(6.dp), depth = 2.dp) { pressed ->
            Canvas(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(Color(0xFF3A2A18), Color(0xFF1C130B))))) {
                val c = center
                drawCircle(Brush.radialGradient(listOf(Color(0xFFF2F2F2), Color(0xFF8C8C8C))), size.width * 0.28f, c)
                val dir = if (pressed) (if (up) 0.2f else 0.8f) else lever
                val tipY = c.y + (0.5f - dir) * size.height * 0.8f
                drawLine(Color(0xFFDCDCDC), c, Offset(c.x, tipY), size.width * 0.16f, StrokeCap.Round)
                drawCircle(Color.White, size.width * 0.12f, Offset(c.x, tipY))
            }
        }
        Txt(label, TextStyle(color = WalnutDark, fontSize = 9.sp, fontWeight = FontWeight.Bold), Modifier.padding(top = 4.dp))
    }
}
