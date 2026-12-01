package com.retrodeck.app.ui.skins

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.sqrt

private val TapeBlue = Color(0xFF2A4C8F)
private val TapeBlueDark = Color(0xFF16295A)
private val Silver = Color(0xFFD5D9DF)

val WalkTapeSkin = Skin(
    id = "walktape",
    name = "Walk-Tape 84",
    inspiredBy = "Portable cassette player",
    era = "80s",
    backdrop = Brush.verticalGradient(listOf(Color(0xFFFF9A3C), Color(0xFFB8432F))),
    portraitAspect = 0.66f,
    wideAspect = 1.7f,
    screenWeight = 0.62f,
    swatch = listOf(TapeBlue, Silver, Color(0xFFFF8A1F)),
    widget = WidgetStyle(
        body = TapeBlue, screen = Color(0xFFF1E6CF), screenInk = Color(0xFF2B2118),
        buttonFace = Silver, buttonInk = Color(0xFF263040), accent = Color(0xFFFF8A1F), font = WidgetFont.Sans,
    ),
    shell = { modifier, content ->
        Box(
            modifier
                .shadow(16.dp, RoundedCornerShape(16.dp))
                .clip(RoundedCornerShape(16.dp))
                .background(Brush.linearGradient(listOf(Color(0xFF3B63B0), TapeBlue, TapeBlueDark)))
                .drawBehind {
                    // brushed metal streaks
                    var y = 0f
                    while (y < size.height) {
                        drawLine(Color.White.copy(alpha = 0.035f), Offset(0f, y), Offset(size.width, y), 1f)
                        y += 3f
                    }
                }
                .border(2.dp, Color(0xFF8DA7DB).copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                .padding(14.dp),
            content = content,
        )
    },
    screen = { env, modifier -> CassetteWindow(env, modifier) },
    controls = { env, modifier -> TapeKeys(env, modifier) },
)

@Composable
private fun CassetteWindow(env: SkinEnv, modifier: Modifier) {
    val np = env.np
    val clock = rememberMusicClock(np.isPlaying, spinUpSeconds = 0.35f)
    val pos = rememberLivePosition(np)
    val progress = if (np.durationMs > 0) pos.toFloat() / np.durationMs else 0f
    Column(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
            Txt("WALK-TAPE", TextStyle(color = Silver, fontSize = 18.sp, fontWeight = FontWeight.Black, letterSpacing = 3.sp, fontStyle = FontStyle.Italic))
            Spacer(Modifier.weight(1f))
            Txt("AUTO REVERSE · METAL", TextStyle(color = Silver.copy(alpha = 0.7f), fontSize = 9.sp, letterSpacing = 1.sp))
        }
        // smoked window with the tape inside
        BoxWithConstraints(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF3A3D45), Color(0xFF15161A))))
                .border(3.dp, Silver, RoundedCornerShape(10.dp))
                .padding(10.dp),
            contentAlignment = Alignment.Center,
        ) {
            val tapeW = minOf(maxWidth, maxHeight * 1.58f)
            Box(Modifier.width(tapeW).aspectRatio(1.58f)) {
                Canvas(Modifier.fillMaxSize()) { drawCassette(clock, progress) }
                // label text
                Column(
                    Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(0.36f)
                        .padding(horizontal = tapeW * 0.1f)
                        .padding(top = tapeW * 0.06f),
                ) {
                    Txt(
                        if (np.hasTrack) np.title else "Mixtape Vol. 1",
                        TextStyle(color = Color(0xFF1B2A6B), fontFamily = FontFamily.Cursive, fontSize = 20.sp, fontWeight = FontWeight.Bold),
                    )
                    Txt(
                        if (np.hasTrack) np.artist else "Play something on Spotify",
                        TextStyle(color = Color(0xFF1B2A6B).copy(alpha = 0.8f), fontFamily = FontFamily.Cursive, fontSize = 15.sp),
                    )
                }
            }
            // glass glare
            Box(Modifier.matchParentSize().drawBehind {
                drawRect(
                    Brush.linearGradient(listOf(Color.White.copy(alpha = 0.10f), Color.Transparent), Offset.Zero, Offset(size.width * 0.6f, size.height)),
                )
            })
        }
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Txt("A", TextStyle(color = Color(0xFFFF8A1F), fontWeight = FontWeight.Black, fontSize = 13.sp))
            Txt("  " + formatTime(pos) + " / " + formatTime(np.durationMs), TextStyle(color = Silver, fontFamily = FontFamily.Monospace, fontSize = 12.sp))
            Spacer(Modifier.weight(1f))
            Box(Modifier.width(8.dp).height(8.dp).clip(RoundedCornerShape(50)).background(if (np.isPlaying) Color(0xFFFF4B3A) else Color(0xFF552222)))
            Txt(" PLAY", TextStyle(color = Silver.copy(alpha = .8f), fontSize = 10.sp))
        }
    }
}

private fun DrawScope.drawCassette(clock: MusicClock, progress: Float) {
    val w = size.width
    val h = size.height
    val r = CornerRadius(w * 0.03f)
    // shell
    drawRoundRect(Color(0xFF2A2A2E), size = size, cornerRadius = r)
    // label
    val labelTop = h * 0.05f
    drawRoundRect(Color(0xFFF4EBD6), Offset(w * 0.06f, labelTop), Size(w * 0.88f, h * 0.62f), CornerRadius(w * 0.015f))
    drawRect(Color(0xFFFF8A1F), Offset(w * 0.06f, labelTop + h * 0.40f), Size(w * 0.88f, h * 0.05f))
    drawRect(Color(0xFFE84A3A), Offset(w * 0.06f, labelTop + h * 0.45f), Size(w * 0.88f, h * 0.03f))
    // label writing lines
    for (i in 0..1) drawLine(Color(0xFF9DB4D9), Offset(w * 0.1f, labelTop + h * (0.18f + i * 0.13f)), Offset(w * 0.9f, labelTop + h * (0.18f + i * 0.13f)), 1.2f)
    // tape window
    val winTop = h * 0.50f
    val winH = h * 0.2f
    drawRoundRect(Color(0xFF111114), Offset(w * 0.22f, winTop), Size(w * 0.56f, winH), CornerRadius(winH / 2))
    // reels
    val leftC = Offset(w * 0.31f, winTop + winH / 2)
    val rightC = Offset(w * 0.69f, winTop + winH / 2)
    val hub = h * 0.085f
    val maxPack = h * 0.25f
    // tape pack radius by area conservation
    fun pack(f: Float) = sqrt(hub * hub + (maxPack * maxPack - hub * hub) * f)
    val leftR = pack(1f - progress)
    val rightR = pack(progress)
    clipRectInWindow(w, winTop, winH) {
        drawCircle(Color(0xFF4A2E1E), leftR, leftC)
        drawCircle(Color(0xFF4A2E1E), rightR, rightC)
    }
    // tape across the bottom
    drawLine(Color(0xFF3B2416), Offset(leftC.x - leftR * 0.2f, winTop + winH), Offset(rightC.x + rightR * 0.2f, winTop + winH), 2f)
    // hubs spin; the take-up reel (right) spins faster when small
    val baseDeg = clock.t * 300f
    drawHub(leftC, hub, baseDeg * (hub / leftR) * 2.2f)
    drawHub(rightC, hub, baseDeg * (hub / rightR) * 2.2f)
    // screws & bottom trapezoid
    listOf(Offset(w * 0.04f, h * 0.06f), Offset(w * 0.96f, h * 0.06f), Offset(w * 0.04f, h * 0.94f), Offset(w * 0.96f, h * 0.94f), Offset(w * 0.5f, h * 0.9f)).forEach {
        drawCircle(Color(0xFF8E8E96), w * 0.012f, it)
    }
    drawRect(Color(0xFF38383E), Offset(w * 0.2f, h * 0.8f), Size(w * 0.6f, h * 0.2f))
}

private inline fun DrawScope.clipRectInWindow(w: Float, top: Float, h: Float, block: DrawScope.() -> Unit) {
    drawContext.canvas.save()
    drawContext.canvas.clipRect(w * 0.22f, top, w * 0.78f, top + h)
    block()
    drawContext.canvas.restore()
}

private fun DrawScope.drawHub(c: Offset, r: Float, deg: Float) {
    drawCircle(Color(0xFFF2F2F2), r, c)
    rotate(deg, c) {
        for (i in 0 until 6) {
            rotate(i * 60f, c) {
                drawRect(Color(0xFF2A2A2E), Offset(c.x - r * 0.12f, c.y - r * 0.95f), Size(r * 0.24f, r * 0.32f))
            }
        }
    }
    drawCircle(Color(0xFFBDBDBD), r * 0.45f, c, style = Stroke(r * 0.1f))
}

@Composable
private fun TapeKeys(env: SkinEnv, modifier: Modifier) {
    val np = env.np
    Column(modifier, verticalArrangement = Arrangement.Center) {
        Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TapeKey("◀◀", "REW", Silver, Modifier.weight(1f)) { env.actions.previous() }
            TapeKey(if (np.isPlaying) "❚❚" else "▶", "PLAY", Color(0xFFFF8A1F), Modifier.weight(1.3f)) { env.actions.playPause() }
            TapeKey("▶▶", "FF", Silver, Modifier.weight(1f)) { env.actions.next() }
            TapeKey("■", "STOP", Silver, Modifier.weight(1f)) { env.actions.stop() }
        }
        Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Txt("VOL", TextStyle(color = Silver, fontSize = 11.sp, fontWeight = FontWeight.Bold))
            Spacer(Modifier.width(8.dp))
            TapeKey("–", null, Silver, Modifier.width(54.dp).height(30.dp)) { env.actions.volumeDown() }
            Spacer(Modifier.width(6.dp))
            TapeKey("+", null, Silver, Modifier.width(54.dp).height(30.dp)) { env.actions.volumeUp() }
            Spacer(Modifier.weight(1f))
            Txt("Φ PHONES", TextStyle(color = Silver.copy(alpha = 0.7f), fontSize = 10.sp, letterSpacing = 1.sp))
        }
    }
}

@Composable
private fun TapeKey(glyph: String, label: String?, face: Color, modifier: Modifier, onClick: () -> Unit) {
    PressButton(onClick, modifier.fillMaxHeight(), RoundedCornerShape(6.dp), depth = 6.dp) { pressed ->
        Column(
            Modifier
                .matchParentSize()
                .background(Brush.verticalGradient(listOf(face.lighten(0.35f), face, face.darken(if (pressed) 0.35f else 0.2f)))),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Txt(glyph, TextStyle(color = Color(0xFF1E2533), fontSize = 18.sp, fontWeight = FontWeight.Black))
            if (label != null) Txt(label, TextStyle(color = Color(0xFF1E2533).copy(alpha = .75f), fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp))
        }
    }
}
