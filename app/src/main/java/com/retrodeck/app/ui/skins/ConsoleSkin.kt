package com.retrodeck.app.ui.skins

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

private val NesGray = Color(0xFFC6C6C6)
private val NesDark = Color(0xFF2C2C2E)
private val NesRed = Color(0xFFC8102E)
private val CrtBlue = Color(0xFF0E1440)

val ConsoleSkin = Skin(
    id = "console",
    name = "RetroPad 85",
    inspiredBy = "8-bit home console & controller",
    era = "80s",
    backdrop = Brush.verticalGradient(listOf(Color(0xFF5C94FC), Color(0xFF2038EC))),
    portraitAspect = 0.62f,
    wideAspect = 1.9f,
    screenWeight = 0.55f,
    swatch = listOf(NesGray, NesDark, NesRed),
    widget = WidgetStyle(
        body = NesGray, screen = CrtBlue, screenInk = Color.White,
        buttonFace = NesRed, buttonInk = Color.White, accent = Color(0xFFF8B800), font = WidgetFont.Mono,
    ),
    shell = { modifier, content ->
        Box(
            modifier
                .shadow(14.dp, RoundedCornerShape(10.dp))
                .clip(RoundedCornerShape(10.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFFDADADA), NesGray, Color(0xFFADADAD))))
                .border(2.dp, Color(0xFF9A9A9A), RoundedCornerShape(10.dp))
                .padding(14.dp),
            content = content,
        )
    },
    screen = { env, modifier -> CrtScreen(env, modifier) },
    controls = { env, modifier -> ControllerPanel(env, modifier) },
)

@Composable
private fun CrtScreen(env: SkinEnv, modifier: Modifier) {
    val np = env.np
    val pos = rememberLivePosition(np)
    val pix = rememberPixelated(np.art, 28)
    var blink by remember { mutableStateOf(true) }
    LaunchedEffect(np.isPlaying) { while (!np.isPlaying) { delay(550); blink = !blink } ; blink = true }
    val pixel = TextStyle(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, color = Color.White)
    Box(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF1A1A1C))
            .padding(10.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(Brush.radialGradient(listOf(Color(0xFF1E2A78), CrtBlue)))
            .drawBehind {
                // scanlines + vignette
                var y = 0f
                while (y < size.height) { drawRect(Color.Black.copy(alpha = 0.18f), Offset(0f, y), Size(size.width, 1.5f)); y += 4f }
                drawRect(Brush.radialGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.45f)), radius = size.maxDimension * 0.75f))
            }
            .padding(14.dp),
    ) {
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxWidth()) {
                Txt("1UP", pixel.copy(color = NesRed, fontSize = 12.sp))
                Spacer(Modifier.width(8.dp))
                Txt("%06d".format((pos / 1000) * 10), pixel.copy(fontSize = 12.sp))
                Spacer(Modifier.weight(1f))
                Txt("TRK-%02d".format(np.trackSerial % 100), pixel.copy(fontSize = 12.sp))
            }
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                val art = minOf(maxWidth * 0.62f, maxHeight * 0.92f)
                AlbumArt(np, Modifier.size(art).border(3.dp, Color.White), androidx.compose.ui.graphics.RectangleShape, pixelated = pix)
            }
            MarqueeText(if (np.hasTrack) np.title.uppercase() else "INSERT CARTRIDGE", pixel.copy(fontSize = 17.sp))
            Txt(np.artist.uppercase(), pixel.copy(color = Color(0xFFF8B800), fontSize = 13.sp), Modifier.padding(top = 2.dp))
            // block progress bar
            Row(Modifier.fillMaxWidth().padding(top = 8.dp).height(10.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                val n = 20
                val lit = if (np.durationMs > 0) (pos.toFloat() / np.durationMs * n).toInt() else 0
                repeat(n) { i -> Box(Modifier.weight(1f).fillMaxSize().background(if (i < lit) Color(0xFF00A800) else Color.White.copy(alpha = 0.12f))) }
            }
            Row(Modifier.fillMaxWidth().padding(top = 6.dp)) {
                Txt(formatTime(pos), pixel.copy(fontSize = 11.sp))
                Spacer(Modifier.weight(1f))
                Txt(if (!np.isPlaying && blink) "PRESS START" else if (np.isPlaying) "▶ PLAYING" else "", pixel.copy(fontSize = 11.sp, color = Color(0xFFF8B800)))
                Spacer(Modifier.weight(1f))
                Txt(formatTime(np.durationMs), pixel.copy(fontSize = 11.sp))
            }
        }
    }
}

@Composable
private fun ControllerPanel(env: SkinEnv, modifier: Modifier) {
    BoxWithConstraints(
        modifier
            .padding(top = 12.dp)
            .shadow(4.dp, RoundedCornerShape(8.dp))
            .clip(RoundedCornerShape(8.dp))
            .background(NesDark)
            .padding(10.dp),
    ) {
        val unit = minOf((maxWidth - 52.dp) / 5.8f, maxHeight / 2.4f)
        Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            // D-pad on a gray plate
            Box(Modifier.size(unit * 2f).clip(RoundedCornerShape(6.dp)).background(NesGray.copy(alpha = 0.15f)), contentAlignment = Alignment.Center) {
                DPad(Modifier.size(unit * 1.75f), Color(0xFF111113)) { arm ->
                    when (arm) {
                        0 -> env.actions.volumeUp()
                        1 -> env.actions.next()
                        2 -> env.actions.volumeDown()
                        3 -> env.actions.previous()
                    }
                }
            }
            // SELECT / START on light gray recess
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Txt("SKINS   PLAY", TextStyle(color = NesRed, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp))
                Row(
                    Modifier
                        .padding(top = 4.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFFB0B0B0))
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    PillButton("SELECT", { env.actions.openMenu() }, Color(0xFF1C1C1E), labelColor = NesRed, width = unit * 0.75f)
                    PillButton("START", { env.actions.playPause() }, Color(0xFF1C1C1E), labelColor = NesRed, width = unit * 0.75f)
                }
            }
            // B / A
            Row(horizontalArrangement = Arrangement.spacedBy(unit * 0.2f), verticalAlignment = Alignment.Bottom) {
                FaceSquare("B", unit) { env.actions.seekBy(-10_000) }
                FaceSquare("A", unit) { env.actions.playPause() }
            }
        }
    }
}

@Composable
private fun FaceSquare(label: String, unit: androidx.compose.ui.unit.Dp, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(unit * 0.95f).clip(RoundedCornerShape(6.dp)).background(NesGray.copy(alpha = 0.9f)), contentAlignment = Alignment.Center) {
            RoundButton("", onClick, unit * 0.75f, NesRed, labelBelow = false)
        }
        Txt(label, TextStyle(color = NesRed, fontSize = 13.sp, fontWeight = FontWeight.Black), Modifier.padding(top = 3.dp))
    }
}
