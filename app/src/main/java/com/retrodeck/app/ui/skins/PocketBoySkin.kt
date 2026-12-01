package com.retrodeck.app.ui.skins

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Classic 4-shade green LCD palette (dark → light).
private val G0 = Color(0xFF0F380F)
private val G1 = Color(0xFF306230)
private val G2 = Color(0xFF8BAC0F)
private val G3 = Color(0xFF9BBC0F)
private val Shell = Color(0xFFC9C5BC)
private val Maroon = Color(0xFF9A2257)

private val BoyShape = RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp, bottomStart = 14.dp, bottomEnd = 64.dp)

val PocketBoySkin = Skin(
    id = "pocketboy",
    name = "Pocket Boy",
    inspiredBy = "Brick handheld game system",
    era = "89 / 90s",
    backdrop = Brush.verticalGradient(listOf(Color(0xFF8E7CC3), Color(0xFF4B3B8F))),
    portraitAspect = 0.6f,
    wideAspect = 1.8f,
    screenWeight = 0.52f,
    swatch = listOf(Shell, G2, Maroon),
    widget = WidgetStyle(
        body = Shell, screen = G3, screenInk = G0,
        buttonFace = Maroon, buttonInk = Color.White, accent = G1, font = WidgetFont.Mono,
    ),
    shell = { modifier, content ->
        Box(
            modifier
                .shadow(14.dp, BoyShape)
                .clip(BoyShape)
                .background(Brush.linearGradient(listOf(Color(0xFFDAD6CD), Shell, Color(0xFFB5B0A6))))
                .padding(16.dp),
            content = content,
        )
    },
    screen = { env, modifier -> BoyScreen(env, modifier) },
    controls = { env, modifier -> BoyControls(env, modifier) },
)

@Composable
private fun BoyScreen(env: SkinEnv, modifier: Modifier) {
    val np = env.np
    val pos = rememberLivePosition(np)
    val clock = rememberMusicClock(np.isPlaying)
    val poster = rememberPosterized(np.art, 32, intArrayOf(G0.toArgb(), G1.toArgb(), G2.toArgb(), G3.toArgb()))
    val mono = TextStyle(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, color = G0)
    Column(
        modifier
            .clip(RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp, bottomStart = 10.dp, bottomEnd = 36.dp))
            .background(Color(0xFF5E6070))
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.height(2.dp).weight(1f).background(Maroon))
            Txt("  DOT MATRIX · STEREO  ", TextStyle(color = Color(0xFFDCDCE6), fontSize = 9.sp, fontStyle = FontStyle.Italic, letterSpacing = 0.5.sp))
            Box(Modifier.height(2.dp).weight(0.3f).background(Color(0xFF2A3A8C)))
        }
        Row(Modifier.weight(1f).padding(top = 8.dp)) {
            Column(Modifier.padding(end = 8.dp).align(Alignment.CenterVertically), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(8.dp).clip(RoundedCornerShape(50)).background(if (np.isPlaying) Color(0xFFFF2B2B) else Color(0xFF4A1C1C)))
                Txt("POWER", TextStyle(color = Color(0xFFDCDCE6), fontSize = 6.sp), Modifier.padding(top = 2.dp))
            }
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxSize()
                    .background(G3)
                    .drawBehind { drawLcdGrid(G2.copy(alpha = 0.35f), 4f) }
                    .padding(8.dp),
            ) {
                Column(Modifier.fillMaxSize()) {
                    BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                        val art = minOf(maxHeight, maxWidth * 0.45f)
                        Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                            if (poster != null) AlbumArt(np, Modifier.size(art), RectangleShape, pixelated = poster)
                            else Canvas(Modifier.size(art)) { drawPixelHeadphones() }
                            Spacer(Modifier.width(8.dp))
                            // visualizer
                            Canvas(Modifier.weight(1f).fillMaxSize()) {
                                val n = 8
                                val bw = size.width / n
                                val blocks = 8
                                val bh = size.height / blocks
                                for (i in 0 until n) {
                                    val lvl = (clock.level(i, n) * blocks).toInt().coerceAtLeast(1)
                                    for (b in 0 until lvl) drawRect(if (b > 5) G0 else G1, Offset(i * bw + 1, size.height - (b + 1) * bh + 1), Size(bw - 3, bh - 2))
                                }
                            }
                        }
                    }
                    MarqueeText(if (np.hasTrack) np.title.uppercase() else "NO GAME PAK", mono.copy(fontSize = 15.sp), Modifier.padding(top = 4.dp))
                    Txt(np.artist.uppercase(), mono.copy(fontSize = 11.sp, color = G1))
                    Box(Modifier.fillMaxWidth().padding(top = 4.dp).height(6.dp).background(G2).drawBehind {
                        val p = if (np.durationMs > 0) pos.toFloat() / np.durationMs else 0f
                        drawRect(G0, size = Size(size.width * p, size.height))
                    })
                    Row(Modifier.fillMaxWidth()) {
                        Txt(formatTime(pos), mono.copy(fontSize = 10.sp))
                        Spacer(Modifier.weight(1f))
                        Txt(formatTime(np.durationMs), mono.copy(fontSize = 10.sp))
                    }
                }
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawPixelHeadphones() {
    val art = listOf(
        "..######..",
        ".#......#.",
        "#........#",
        "#........#",
        "##......##",
        "###....###",
        "###....###",
        "##......##",
    )
    val px = size.minDimension / 10f
    drawRect(G2, size = size)
    art.forEachIndexed { y, row -> row.forEachIndexed { x, c -> if (c == '#') drawRect(G0, Offset(x * px, (y + 1) * px), Size(px, px)) } }
}

@Composable
private fun BoyControls(env: SkinEnv, modifier: Modifier) {
    BoxWithConstraints(modifier.padding(top = 10.dp)) {
        val unit = minOf(maxWidth / 5f, maxHeight / 3.2f)
        Column(Modifier.fillMaxSize()) {
            Txt("Pocket Boy", TextStyle(color = Color(0xFF2A3A8C), fontSize = 18.sp, fontWeight = FontWeight.Black, fontStyle = FontStyle.Italic))
            Row(Modifier.weight(1f).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                DPad(Modifier.size(unit * 1.7f), Color(0xFF2A2A2E)) { arm ->
                    when (arm) {
                        0 -> env.actions.volumeUp(); 1 -> env.actions.next()
                        2 -> env.actions.volumeDown(); 3 -> env.actions.previous()
                    }
                }
                Spacer(Modifier.weight(1f))
                Row(Modifier.rotate(-25f), horizontalArrangement = Arrangement.spacedBy(unit * 0.25f), verticalAlignment = Alignment.CenterVertically) {
                    RoundButton("B", { env.actions.stop() }, unit * 0.85f, Maroon, Modifier.offset(y = unit * 0.25f), labelColor = Color(0xFF2A3A8C))
                    RoundButton("A", { env.actions.playPause() }, unit * 0.85f, Maroon, Modifier.offset(y = -unit * 0.1f), labelColor = Color(0xFF2A3A8C))
                }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                Spacer(Modifier.weight(0.6f))
                PillButton("SELECT", { env.actions.openMenu() }, Color(0xFF8D8A85), labelColor = Color(0xFF2A3A8C), width = unit * 0.7f, angle = -25f)
                Spacer(Modifier.width(unit * 0.3f))
                PillButton("START", { env.actions.playPause() }, Color(0xFF8D8A85), labelColor = Color(0xFF2A3A8C), width = unit * 0.7f, angle = -25f)
                Spacer(Modifier.weight(1f))
                // speaker slots
                Canvas(Modifier.size(unit * 1.1f).rotate(-25f)) {
                    for (i in 0 until 6) {
                        val x = size.width * (0.1f + i * 0.16f)
                        drawLine(Color(0xFF8D8A85), Offset(x, size.height * 0.1f), Offset(x, size.height * 0.9f), size.width * 0.06f, androidx.compose.ui.graphics.StrokeCap.Round)
                    }
                }
            }
        }
    }
}
