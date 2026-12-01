package com.retrodeck.app.ui.skins

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Chrome = Color(0xFFD9DCE1)
private val Backlight = Color(0xFFFFB347)
private val BacklightInk = Color(0xFF3B2200)

val SpinDiscSkin = Skin(
    id = "spindisc",
    name = "SpinDisc 99",
    inspiredBy = "Portable CD player",
    era = "late 90s",
    backdrop = Brush.verticalGradient(listOf(Color(0xFF18C5C5), Color(0xFF0B5E7A))),
    portraitAspect = 0.74f,
    wideAspect = 1.65f,
    screenWeight = 0.72f,
    swatch = listOf(Chrome, Color(0xFF9BA3AE), Backlight),
    widget = WidgetStyle(
        body = Color(0xFFC9CDD3), screen = Backlight, screenInk = BacklightInk,
        buttonFace = Color(0xFF9BA3AE), buttonInk = Color(0xFF1F242B), accent = Color(0xFF00A6C8), font = WidgetFont.Mono,
    ),
    shell = { modifier, content ->
        Box(
            modifier
                .shadow(18.dp, RoundedCornerShape(48.dp))
                .clip(RoundedCornerShape(48.dp))
                .background(Brush.linearGradient(listOf(Color(0xFFF2F4F7), Chrome, Color(0xFFA9AFB8), Chrome)))
                .padding(18.dp),
            content = content,
        )
    },
    screen = { env, modifier ->
        BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
            DiscLid(env, Modifier.size(minOf(maxWidth, maxHeight)))
        }
    },
    controls = { env, modifier -> DiscControls(env, modifier) },
)

@Composable
private fun DiscLid(env: SkinEnv, modifier: Modifier) {
    val np = env.np
    val clock = rememberMusicClock(np.isPlaying, spinUpSeconds = 1.6f) // discs coast down slowly
    Box(
        modifier
            .shadow(10.dp, CircleShape)
            .clip(CircleShape)
            .background(Brush.sweepGradient(listOf(Chrome, Color(0xFFF7F8FA), Color(0xFF9DA4AE), Chrome, Color(0xFFFFFFFF), Chrome)))
            .drawBehind {
                // concentric machining rings on the lid
                var r = size.minDimension / 2
                while (r > size.minDimension * 0.38f) {
                    drawCircle(Color.Black.copy(alpha = 0.035f), r, style = Stroke(1f)); r -= 3f
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        // tinted window
        Box(
            Modifier
                .fillMaxSize(0.76f)
                .clip(CircleShape)
                .background(Color(0xFF1C2630))
                .border(4.dp, Color(0xFF8B929C), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            // the disc
            Box(
                Modifier
                    .fillMaxSize(0.94f)
                    .graphicsLayer { rotationZ = clock.t * 290f }
                    .clip(CircleShape)
                    .background(
                        Brush.sweepGradient(
                            listOf(
                                Color(0xFFE6E9EE), Color(0xFFB4F0FF), Color(0xFFEDE0FF), Color(0xFFFFF2B8),
                                Color(0xFFE6E9EE), Color(0xFFC8FFD9), Color(0xFFFFC9E8), Color(0xFFE6E9EE),
                            ),
                        ),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                AlbumArt(np, Modifier.fillMaxSize(0.62f), CircleShape)
                // spindle hole
                Box(Modifier.fillMaxSize(0.12f).clip(CircleShape).background(Color(0xFFDADDE2)).border(2.dp, Color(0xFF9AA0A8), CircleShape))
            }
            // static glass glare (doesn't spin)
            Box(Modifier.fillMaxSize().drawBehind {
                drawArc(Color.White.copy(alpha = 0.18f), 200f, 70f, false, style = Stroke(size.minDimension * 0.08f),
                    topLeft = Offset(size.width * 0.1f, size.height * 0.1f), size = androidx.compose.ui.geometry.Size(size.width * 0.8f, size.height * 0.8f))
            })
        }
        Txt(
            "ANTI-SKIP",
            TextStyle(color = Color(0xFF5B636E), fontSize = 8.sp, letterSpacing = 1.5.sp, fontWeight = FontWeight.Bold),
            Modifier.align(Alignment.BottomCenter).padding(bottom = 9.dp),
        )
    }
}

@Composable
private fun DiscControls(env: SkinEnv, modifier: Modifier) {
    val np = env.np
    val pos = rememberLivePosition(np)
    var hold by remember { mutableStateOf(false) }
    val mono = TextStyle(color = BacklightInk, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
    Column(modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // backlit LCD strip
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF3C4048))
                .padding(4.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(Brush.verticalGradient(listOf(Backlight.lighten(0.25f), Backlight)))
                .padding(horizontal = 10.dp, vertical = 5.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Txt(if (hold) "HOLD" else "TRK %02d".format(np.trackSerial % 100), mono.copy(fontSize = 15.sp))
                Spacer(Modifier.weight(1f))
                Txt(if (np.isPlaying) "▶" else "❚❚", mono.copy(fontSize = 13.sp))
                Spacer(Modifier.width(10.dp))
                Txt(formatTime(pos), mono.copy(fontSize = 22.sp))
            }
            MarqueeText(if (np.hasTrack) "${np.title} — ${np.artist}" else "NO DISC", mono.copy(fontSize = 12.sp))
        }
        Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            DiscKey("⏮", !hold) { env.actions.previous() }
            DiscKey("■", !hold) { env.actions.stop() }
            DiscKey(if (np.isPlaying) "❚❚" else "▶", !hold, big = true) { env.actions.playPause() }
            DiscKey("⏭", !hold) { env.actions.next() }
            HoldSwitch(hold) { hold = !hold }
        }
    }
}

@Composable
private fun DiscKey(glyph: String, enabled: Boolean, big: Boolean = false, onClick: () -> Unit) {
    val s = if (big) 64.dp else 48.dp
    PressButton(onClick, Modifier.size(s), CircleShape, depth = 4.dp, enabled = enabled) { pressed ->
        Box(
            Modifier
                .matchParentSize()
                .background(Brush.radialGradient(listOf(Color.White, if (big) Color(0xFF00A6C8) else Color(0xFFB9BFC8), Color(0xFF7C838E))))
                .graphicsLayer { alpha = if (enabled) 1f else 0.5f },
            contentAlignment = Alignment.Center,
        ) {
            Txt(glyph, TextStyle(color = Color(0xFF1F242B), fontSize = if (big) 20.sp else 15.sp, fontWeight = FontWeight.Black))
        }
    }
}

@Composable
private fun HoldSwitch(on: Boolean, onToggle: () -> Unit) {
    val knob by animateFloatAsState(if (on) 1f else 0f, label = "hold")
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        PressButton(onToggle, Modifier.size(width = 40.dp, height = 20.dp), RoundedCornerShape(10.dp), depth = 1.dp) { _ ->
            Box(Modifier.matchParentSize().background(if (on) Color(0xFFFF6A3D) else Color(0xFF59606B))) {
                Box(
                    Modifier
                        .offset(x = 20.dp * knob + 2.dp, y = 2.dp)
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(Chrome),
                )
            }
        }
        Txt("HOLD", TextStyle(color = Color(0xFF4A515B), fontSize = 9.sp, fontWeight = FontWeight.Bold), Modifier.padding(top = 3.dp))
    }
}
