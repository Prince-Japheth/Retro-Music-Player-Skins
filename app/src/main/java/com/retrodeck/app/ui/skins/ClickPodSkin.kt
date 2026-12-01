package com.retrodeck.app.ui.skins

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
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.atan2
import kotlin.math.hypot

private val PodInk = Color(0xFF1C2630)
private val PodLcdTop = Color(0xFFE4ECF1)
private val PodLcdBottom = Color(0xFFBCCAD5)

val ClickPodSkin = Skin(
    id = "clickpod",
    name = "ClickPod",
    inspiredBy = "Click-wheel MP3 player",
    era = "2000s",
    backdrop = Brush.verticalGradient(listOf(Color(0xFF2E3440), Color(0xFF151820))),
    portraitAspect = 0.6f,
    wideAspect = 1.55f,
    screenWeight = 0.47f,
    swatch = listOf(Color(0xFFF4F4F5), Color(0xFFBCCAD5), Color(0xFF9EA3A8)),
    widget = WidgetStyle(
        body = Color(0xFFF2F2F3), screen = Color(0xFFCAD6DF), screenInk = PodInk,
        buttonFace = Color(0xFFE2E3E5), buttonInk = Color(0xFF8A9096), accent = Color(0xFF3B82C4), font = WidgetFont.Sans,
    ),
    shell = { modifier, content ->
        Box(
            modifier
                .shadow(18.dp, RoundedCornerShape(34.dp))
                .clip(RoundedCornerShape(34.dp))
                .background(Brush.linearGradient(listOf(Color(0xFFFFFFFF), Color(0xFFE6E7E9), Color(0xFFF7F7F8))))
                .border(1.5.dp, Brush.verticalGradient(listOf(Color.White, Color(0xFFB9BCC0))), RoundedCornerShape(34.dp))
                .padding(18.dp),
            content = content,
        )
    },
    screen = { env, modifier -> PodScreen(env, modifier) },
    controls = { env, modifier ->
        BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
            val d = minOf(maxWidth, maxHeight) * 0.92f
            ClickWheel(env, Modifier.size(d))
        }
    },
)

@Composable
private fun PodScreen(env: SkinEnv, modifier: Modifier) {
    val np = env.np
    val pos = rememberLivePosition(np)
    Box(
        modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF4B4F55))
            .padding(5.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(Brush.verticalGradient(listOf(PodLcdTop, PodLcdBottom))),
    ) {
        Column(Modifier.fillMaxSize()) {
            // Title bar
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Color(0xFFF7FAFC), Color(0xFFC3CFD9))))
                    .padding(horizontal = 8.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Txt(if (np.isPlaying) "▶" else "❚❚", TextStyle(color = PodInk, fontSize = 10.sp), Modifier.width(18.dp))
                Txt("Now Playing", TextStyle(color = PodInk, fontSize = 13.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center), Modifier.weight(1f))
                Box(Modifier.size(22.dp, 10.dp).drawBehind { drawBattery(PodInk, Offset.Zero, size.width, size.height, 0.75f) })
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(PodInk.copy(alpha = 0.4f)))
            if (!np.hasTrack) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Txt("Play something on Spotify", TextStyle(color = PodInk.copy(alpha = .7f), fontSize = 13.sp))
                }
                return@Column
            }
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().padding(10.dp)) {
                val artSize = minOf(maxHeight, maxWidth * 0.42f)
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxSize()) {
                    AlbumArt(np, Modifier.size(artSize).shadow(4.dp, RoundedCornerShape(3.dp)), RoundedCornerShape(3.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        MarqueeText(np.title, TextStyle(color = PodInk, fontSize = 17.sp, fontWeight = FontWeight.Bold))
                        Txt(np.artist, TextStyle(color = PodInk, fontSize = 14.sp))
                        Txt(np.album, TextStyle(color = PodInk.copy(alpha = 0.7f), fontSize = 12.sp))
                    }
                }
            }
            Column(Modifier.padding(horizontal = 12.dp).padding(bottom = 10.dp)) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(9.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color(0x55FFFFFF))
                        .border(1.dp, PodInk.copy(alpha = .6f), RoundedCornerShape(2.dp))
                        .drawBehind {
                            val p = if (np.durationMs > 0) pos.toFloat() / np.durationMs else 0f
                            drawRect(
                                Brush.verticalGradient(listOf(Color(0xFF7FB3E0), Color(0xFF2D6FA8))),
                                size = Size(size.width * p, size.height),
                            )
                        },
                )
                Row(Modifier.fillMaxWidth().padding(top = 3.dp)) {
                    Txt(formatTime(pos), TextStyle(color = PodInk, fontSize = 11.sp, fontFamily = FontFamily.SansSerif))
                    Spacer(Modifier.weight(1f))
                    Txt("-" + formatTime(np.durationMs - pos), TextStyle(color = PodInk, fontSize = 11.sp))
                }
            }
        }
    }
}

/**
 * Rotary click wheel: drag around the ring to scrub (5 s per click with a haptic tick),
 * tap MENU / ⏮ / ⏭ / ▶❚❚ zones, or the center button.
 */
@Composable
fun ClickWheel(
    env: SkinEnv,
    modifier: Modifier,
    wheel: Color = Color(0xFFF1F1F2),
    ring: Color = Color(0xFFD2D4D7),
    label: Color = Color(0xFF9CA1A7),
) {
    val haptics = LocalHapticFeedback.current
    var pressedZone by remember { mutableStateOf(-1) }
    Box(
        modifier
            .aspectRatio(1f)
            .shadow(6.dp, CircleShape)
            .clip(CircleShape)
            .background(Brush.radialGradient(listOf(wheel, wheel, ring)))
            .pointerInput(env.actions) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    val c = Offset(size.width / 2f, size.height / 2f)
                    val r = size.width / 2f
                    fun angleOf(p: Offset) = Math.toDegrees(atan2((p.y - c.y).toDouble(), (p.x - c.x).toDouble())).toFloat()
                    fun zoneOf(p: Offset): Int {
                        if (hypot(p.x - c.x, p.y - c.y) < r * 0.36f) return 4
                        val a = (angleOf(p) + 360f) % 360f
                        return when {
                            a >= 225 && a < 315 -> 0 // top (MENU)
                            a >= 315 || a < 45 -> 1  // right (next)
                            a >= 45 && a < 135 -> 2  // bottom (play/pause)
                            else -> 3                // left (previous)
                        }
                    }
                    val startZone = zoneOf(down.position)
                    pressedZone = startZone
                    var lastAngle = angleOf(down.position)
                    var accumulated = 0f
                    var scrolled = false
                    while (true) {
                        val event = awaitPointerEvent()
                        val ch = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!ch.pressed) break
                        val onRing = hypot(ch.position.x - c.x, ch.position.y - c.y) > r * 0.36f
                        if (onRing) {
                            val a = angleOf(ch.position)
                            var delta = a - lastAngle
                            if (delta > 180) delta -= 360
                            if (delta < -180) delta += 360
                            lastAngle = a
                            accumulated += delta
                            if (kotlin.math.abs(accumulated) > 6f) scrolled = true
                            while (accumulated >= 24f) {
                                accumulated -= 24f; env.actions.seekBy(5_000)
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            while (accumulated <= -24f) {
                                accumulated += 24f; env.actions.seekBy(-5_000)
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            if (scrolled) { pressedZone = -1; ch.consume() }
                        }
                    }
                    if (!scrolled) {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        when (startZone) {
                            0 -> env.actions.openMenu()
                            1 -> env.actions.next()
                            2, 4 -> env.actions.playPause()
                            3 -> env.actions.previous()
                        }
                    }
                    pressedZone = -1
                }
            }
            .drawBehind {
                // subtle pressed highlight
                if (pressedZone in 0..3) {
                    val start = when (pressedZone) { 0 -> 225f; 1 -> -45f; 2 -> 45f; else -> 135f }
                    drawArc(Color.Black.copy(alpha = 0.06f), start, 90f, true)
                }
                drawCircle(Color.White.copy(alpha = 0.5f), size.minDimension / 2 - 2f, style = Stroke(2f))
                // labels drawn as simple glyph paths for crispness
                val c = center
                val r = size.minDimension / 2
                val g = r * 0.075f
                // ⏭ right
                drawSkipGlyph(Offset(c.x + r * 0.76f, c.y), g, label, forward = true)
                drawSkipGlyph(Offset(c.x - r * 0.76f, c.y), g, label, forward = false)
                // ▶❚❚ bottom
                val by = c.y + r * 0.76f
                val tri = Path().apply {
                    moveTo(c.x - g * 1.9f, by - g); lineTo(c.x - g * 0.4f, by); lineTo(c.x - g * 1.9f, by + g); close()
                }
                drawPath(tri, label)
                drawRect(label, Offset(c.x + g * 0.1f, by - g), Size(g * 0.45f, g * 2))
                drawRect(label, Offset(c.x + g * 0.95f, by - g), Size(g * 0.45f, g * 2))
            },
        contentAlignment = Alignment.Center,
    ) {
        Txt(
            "MENU",
            TextStyle(color = label, fontSize = 14.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp),
            Modifier.align(Alignment.TopCenter).padding(top = 18.dp),
        )
        // center button
        Box(
            Modifier
                .fillMaxSize(0.36f)
                .shadow(if (pressedZone == 4) 0.dp else 3.dp, CircleShape)
                .clip(CircleShape)
                .background(Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFE9EAEC))))
                .border(1.dp, Color(0xFFCDD0D3), CircleShape),
        )
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawSkipGlyph(at: Offset, g: Float, color: Color, forward: Boolean) {
    val dir = if (forward) 1f else -1f
    fun tri(x0: Float) = Path().apply {
        moveTo(at.x + dir * x0, at.y - g)
        lineTo(at.x + dir * (x0 + g * 1.3f), at.y)
        lineTo(at.x + dir * x0, at.y + g)
        close()
    }
    drawPath(tri(-g * 1.6f), color)
    drawPath(tri(-g * 0.3f), color)
    drawRect(color, Offset(if (forward) at.x + g * 1.0f else at.x - g * 1.0f - g * 0.35f, at.y - g), Size(g * 0.35f, g * 2))
}
