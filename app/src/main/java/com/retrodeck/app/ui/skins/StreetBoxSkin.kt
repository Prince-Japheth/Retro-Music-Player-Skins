package com.retrodeck.app.ui.skins

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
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
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.sin

private val Matte = Color(0xFF1B1C1F)
private val ChromeHi = Color(0xFFE9ECEF)
private val Led = Color(0xFF3CF2FF)

val StreetBoxSkin = Skin(
    id = "streetbox",
    name = "StreetBox 88",
    inspiredBy = "80s boombox stereo",
    era = "80s",
    backdrop = Brush.verticalGradient(listOf(Color(0xFFFF3CAC), Color(0xFF784BA0), Color(0xFF2B86C5))),
    portraitAspect = 0.62f,
    wideAspect = 2.0f,
    screenWeight = 0.45f,
    swatch = listOf(Matte, ChromeHi, Led),
    widget = WidgetStyle(
        body = Matte, screen = Color(0xFF05080A), screenInk = Led,
        buttonFace = Color(0xFFB9BEC5), buttonInk = Matte, accent = Color(0xFFFF3B6B), font = WidgetFont.Mono,
    ),
    shell = { modifier, content -> BoxShell(modifier, content) },
    screen = { env, modifier -> BoxDisplay(env, modifier) },
    controls = { env, modifier ->
        Column(modifier) {
            BoxKeys(env, Modifier.fillMaxWidth().height(64.dp))
            Row(Modifier.weight(1f).fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Speaker(env, Modifier.weight(1f).fillMaxHeight())
                Speaker(env, Modifier.weight(1f).fillMaxHeight())
            }
        }
    },
    body = { env, wide, modifier ->
        Column(modifier) {
            Handle(Modifier.fillMaxWidth().height(if (wide) 40.dp else 46.dp))
            BoxShell(Modifier.weight(1f).fillMaxWidth()) {
                if (wide) {
                    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Speaker(env, Modifier.weight(1f).fillMaxHeight())
                        Column(Modifier.weight(1.25f).fillMaxHeight()) {
                            BoxDisplay(env, Modifier.weight(1f).fillMaxWidth())
                            BoxKeys(env, Modifier.fillMaxWidth().height(60.dp).padding(top = 8.dp))
                        }
                        Speaker(env, Modifier.weight(1f).fillMaxHeight())
                    }
                } else {
                    Column(Modifier.fillMaxSize()) {
                        BoxDisplay(env, Modifier.weight(0.9f).fillMaxWidth())
                        BoxKeys(env, Modifier.fillMaxWidth().height(64.dp).padding(top = 10.dp))
                        Speaker(env, Modifier.weight(1f).fillMaxWidth().padding(top = 12.dp))
                    }
                }
            }
        }
    },
)

@Composable
private fun BoxShell(modifier: Modifier, content: @Composable BoxScope.() -> Unit) {
    Box(
        modifier
            .shadow(18.dp, RoundedCornerShape(18.dp))
            .clip(RoundedCornerShape(18.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF2A2B30), Matte, Color(0xFF101114))))
            .border(3.dp, Brush.verticalGradient(listOf(ChromeHi, Color(0xFF7D838C), ChromeHi)), RoundedCornerShape(18.dp))
            .padding(14.dp),
        content = content,
    )
}

@Composable
private fun Handle(modifier: Modifier) {
    Canvas(modifier) {
        val stroke = size.height * 0.32f
        val inset = size.width * 0.18f
        drawRoundRect(
            Brush.verticalGradient(listOf(ChromeHi, Color(0xFF8D939C))),
            Offset(inset, stroke / 2), Size(size.width - inset * 2, size.height * 1.4f),
            CornerRadius(size.height), style = Stroke(stroke),
        )
    }
}

@Composable
private fun BoxDisplay(env: SkinEnv, modifier: Modifier) {
    val np = env.np
    val clock = rememberMusicClock(np.isPlaying)
    val pos = rememberLivePosition(np)
    val mono = TextStyle(color = Led, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
    Column(
        modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF05080A))
            .border(2.dp, Color(0xFF3A3D44), RoundedCornerShape(8.dp))
            .padding(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Txt("STREETBOX", mono.copy(color = Color(0xFFFF3B6B), fontSize = 12.sp, letterSpacing = 3.sp))
            Spacer(Modifier.weight(1f))
            Txt("STEREO  ${formatTime(pos)}", mono.copy(fontSize = 12.sp))
        }
        MarqueeText(
            if (np.hasTrack) "${np.title.uppercase()} ★ ${np.artist.uppercase()} ★ " else "TUNE IN ★ PLAY SOMETHING ★ ",
            mono.copy(fontSize = 20.sp),
            Modifier.padding(vertical = 6.dp),
        )
        // LED EQ: segmented green → yellow → red
        Canvas(Modifier.weight(1f).fillMaxWidth()) {
            val bands = 14
            val segs = 10
            val bw = size.width / bands
            val sh = size.height / segs
            for (i in 0 until bands) {
                val lit = (clock.level(i, bands) * segs).toInt()
                for (s in 0 until segs) {
                    val c = when { s >= 8 -> Color(0xFFFF3B3B); s >= 6 -> Color(0xFFFFD23F); else -> Color(0xFF3BFF7A) }
                    drawRoundRect(
                        if (s < lit) c else c.copy(alpha = 0.08f),
                        Offset(i * bw + bw * 0.12f, size.height - (s + 1) * sh + sh * 0.15f),
                        Size(bw * 0.76f, sh * 0.7f), CornerRadius(2f),
                    )
                }
            }
        }
    }
}

@Composable
private fun BoxKeys(env: SkinEnv, modifier: Modifier) {
    val np = env.np
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf(
            "◀◀" to { env.actions.previous() },
            (if (np.isPlaying) "❚❚" else "▶") to { env.actions.playPause() },
            "▶▶" to { env.actions.next() },
            "■" to { env.actions.stop() },
            "VOL–" to { env.actions.volumeDown() },
            "VOL+" to { env.actions.volumeUp() },
        ).forEachIndexed { i, (glyph, act) ->
            PressButton(act, Modifier.weight(if (i < 4) 1f else 0.9f).fillMaxHeight(), RoundedCornerShape(4.dp), depth = 5.dp) { pressed ->
                Box(
                    Modifier.matchParentSize().background(
                        Brush.verticalGradient(
                            if (i == 1) listOf(Color(0xFFFF6B8B), Color(0xFFC8174A))
                            else listOf(ChromeHi, Color(0xFF9DA3AC).darken(if (pressed) 0.2f else 0f)),
                        ),
                    ),
                    contentAlignment = Alignment.Center,
                ) {
                    Txt(glyph, TextStyle(color = if (i == 1) Color.White else Matte, fontSize = if (glyph.length > 2) 11.sp else 17.sp, fontWeight = FontWeight.Black))
                }
            }
        }
    }
}

@Composable
private fun Speaker(env: SkinEnv, modifier: Modifier) {
    val clock = rememberMusicClock(env.np.isPlaying, spinUpSeconds = 0.25f)
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val d = minOf(maxWidth, maxHeight)
        Canvas(Modifier.size(d).aspectRatio(1f)) { drawSpeaker(clock.beat()) }
    }
}

private fun DrawScope.drawSpeaker(beat: Float) {
    val r = size.minDimension / 2
    val c = center
    // chrome ring
    drawCircle(Brush.sweepGradient(listOf(ChromeHi, Color(0xFF7D838C), ChromeHi, Color(0xFF7D838C), ChromeHi), c), r, c)
    // grille
    drawCircle(Color(0xFF0C0D0F), r * 0.9f, c)
    val step = r * 0.07f
    var y = c.y - r * 0.9f
    while (y < c.y + r * 0.9f) {
        var x = c.x - r * 0.9f
        while (x < c.x + r * 0.9f) {
            val dx = x - c.x; val dy = y - c.y
            if (dx * dx + dy * dy < (r * 0.86f) * (r * 0.86f)) drawCircle(Color(0xFF2A2C31), step * 0.22f, Offset(x, y))
            x += step
        }
        y += step
    }
    // cone pumping with the beat
    val k = 1f + beat * 0.07f
    drawCircle(Brush.radialGradient(listOf(Color(0xFF3B3E45), Color(0xFF16171A)), c, r * 0.62f * k), r * 0.62f * k, c)
    for (i in 1..3) drawCircle(Color.White.copy(alpha = 0.05f), r * (0.18f + i * 0.13f) * k, c, style = Stroke(2f))
    drawCircle(Brush.radialGradient(listOf(ChromeHi, Color(0xFF5E636B)), c, r * 0.2f * k), r * 0.18f * k, c)
    // screws
    for (i in 0 until 4) {
        val a = i * (Math.PI / 2).toFloat() + 0.785f
        drawCircle(Color(0xFF9AA0A8), r * 0.035f, Offset(c.x + cos(a) * r * 0.95f, c.y + sin(a) * r * 0.95f))
    }
}
