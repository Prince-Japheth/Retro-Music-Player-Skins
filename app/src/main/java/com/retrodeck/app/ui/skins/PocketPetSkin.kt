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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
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
import kotlin.math.sin
import kotlin.random.Random

private val LcdBg = Color(0xFFB4C1A2)
private val LcdInk = Color(0xFF1F2618)

/** Egg-shaped keychain body. */
private val EggShape = GenericShape { size, _ ->
    val w = size.width
    val h = size.height
    moveTo(w / 2, 0f)
    cubicTo(w * 0.95f, 0f, w, h * 0.55f, w, h * 0.66f)
    cubicTo(w, h * 0.9f, w * 0.78f, h, w / 2, h)
    cubicTo(w * 0.22f, h, 0f, h * 0.9f, 0f, h * 0.66f)
    cubicTo(0f, h * 0.55f, w * 0.05f, 0f, w / 2, 0f)
    close()
}

val PocketPetSkin = Skin(
    id = "pocketpet",
    name = "Pocket Pet",
    inspiredBy = "90s keychain LCD toy",
    era = "90s",
    backdrop = Brush.verticalGradient(listOf(Color(0xFFFFD6E8), Color(0xFFB8E4F0))),
    portraitAspect = 0.78f,
    wideAspect = 0.82f,
    screenWeight = 0.56f,
    swatch = listOf(Color(0xFFE85D9E), Color(0xFFB4C1A2), Color(0xFFFFD447)),
    widget = WidgetStyle(
        body = Color(0xFFE85D9E), screen = LcdBg, screenInk = LcdInk,
        buttonFace = Color(0xFFFFD447), buttonInk = Color(0xFF6B4B00), accent = Color(0xFF6C3CE0), font = WidgetFont.Mono,
    ),
    shell = { modifier, content -> EggShell(modifier, content) },
    screen = { env, modifier -> PetScreen(env, modifier) },
    controls = { env, modifier -> PetButtons(env, modifier) },
    body = { env, _, modifier ->
        EggShell(modifier) {
            Column(Modifier.fillMaxSize()) {
                PetScreen(env, Modifier.weight(0.58f).fillMaxWidth())
                PetButtons(env, Modifier.weight(0.42f).fillMaxWidth())
            }
        }
    },
)

@Composable
private fun EggShell(modifier: Modifier, content: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit) {
    BoxWithConstraints(modifier) {
        val egg = Modifier.fillMaxSize().padding(top = 26.dp)
        // keychain loop
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .size(44.dp, 40.dp)
                .drawBehind {
                    drawCircle(Color(0xFFCFCFD6), size.minDimension / 2.4f, Offset(size.width / 2, size.height / 2.4f), style = Stroke(6.dp.toPx()))
                    drawCircle(Color.White.copy(alpha = .6f), size.minDimension / 2.4f, Offset(size.width / 2, size.height / 2.4f - 1.5f), style = Stroke(1.5.dp.toPx()))
                },
        )
        Box(
            egg
                .shadow(16.dp, EggShape)
                .clip(EggShape)
                .background(Brush.linearGradient(listOf(Color(0xFFFF8CC0), Color(0xFFE0458F), Color(0xFF8B5CF6))))
                .drawBehind { drawSpeckles() }
                .padding(start = maxWidth * 0.13f, end = maxWidth * 0.13f, top = maxHeight * 0.17f, bottom = maxHeight * 0.08f),
            content = content,
        )
    }
}

private fun DrawScope.drawSpeckles() {
    val rnd = Random(7)
    repeat(70) {
        drawCircle(Color.White.copy(alpha = 0.18f), rnd.nextFloat() * 4f + 1.5f, Offset(rnd.nextFloat() * size.width, rnd.nextFloat() * size.height))
    }
    // glossy highlight
    drawOval(Color.White.copy(alpha = 0.18f), Offset(size.width * 0.15f, size.height * 0.04f), Size(size.width * 0.45f, size.height * 0.16f))
}

@Composable
private fun PetScreen(env: SkinEnv, modifier: Modifier) {
    val np = env.np
    val clock = rememberMusicClock(np.isPlaying)
    val pos = rememberLivePosition(np)
    val mono = TextStyle(color = LcdInk, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
    Box(
        modifier
            .shadow(3.dp, RoundedCornerShape(18.dp))
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xFFF4E9F0))
            .padding(10.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(LcdBg)
            .border(2.dp, Color(0xFF7D8A6C), RoundedCornerShape(6.dp)),
    ) {
        Column(Modifier.fillMaxSize().padding(8.dp)) {
            // status icons, lit when relevant
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                listOf("♪" to np.isPlaying, "♥" to np.hasTrack, "★" to (clock.beat() > 0.5f), "Zz" to !np.isPlaying).forEach { (g, on) ->
                    Txt(g, mono.copy(fontSize = 13.sp, color = if (on) LcdInk else LcdInk.copy(alpha = 0.1f)))
                }
            }
            MarqueeText(
                if (np.hasTrack) "${np.title.uppercase()} - ${np.artist.uppercase()}   " else "FEED ME MUSIC   ",
                mono.copy(fontSize = 14.sp),
                Modifier.fillMaxWidth().padding(vertical = 4.dp),
            )
            Box(Modifier.weight(1f).fillMaxWidth()) {
                Canvas(Modifier.fillMaxSize()) { drawPet(clock, np.isPlaying) }
            }
            // progress as LCD segments
            Row(Modifier.fillMaxWidth().height(10.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                val segs = 12
                val lit = (np.progress() * segs).toInt().let { if (np.durationMs > 0) (pos.toFloat() / np.durationMs * segs).toInt() else it }
                repeat(segs) { i ->
                    Box(Modifier.weight(1f).height(10.dp).background(if (i < lit) LcdInk else LcdInk.copy(alpha = 0.08f)))
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 2.dp)) {
                Txt(formatTime(pos), mono.copy(fontSize = 11.sp))
                Spacer(Modifier.weight(1f))
                Txt(if (np.isPlaying) "DANCE" else "SLEEP", mono.copy(fontSize = 11.sp))
            }
        }
    }
}

// 14 x 14 pixel sprites: '#' lit pixel.
private val PetDanceA = listOf(
    "....######....",
    "..##......##..",
    ".#..........#.",
    "##..........##",
    "##..#....#..##",
    "##..........##",
    ".#...#..#...#.",
    ".#....##....#.",
    "..##......##..",
    "#...######...#",
    ".#..#....#..#.",
    "..##......##..",
    "...#......#...",
    "..##......##..",
)
private val PetDanceB = listOf(
    "....######....",
    "..##......##..",
    ".#..........#.",
    "##..........##",
    "##.#.#..#.#.##",
    "##..........##",
    ".#..........#.",
    ".#...####...#.",
    "..##......##..",
    "....######....",
    "..#.#....#.#..",
    ".#..........#.",
    "....#....#....",
    "...##....##...",
)
private val PetSleep = listOf(
    "..............",
    "..............",
    "....######....",
    "..##......##..",
    ".#..........#.",
    "#............#",
    "#..###..###..#",
    "#............#",
    "#.....##.....#",
    ".#..........#.",
    "..##########..",
    "..............",
    "..............",
    "..............",
)
private val Note = listOf("..##", "..#.", "..#.", "###.", "##..")
private val Zee = listOf("####", "..#.", ".#..", "####")

private fun DrawScope.drawSprite(sprite: List<String>, origin: Offset, px: Float, on: Color, off: Color?) {
    sprite.forEachIndexed { y, row ->
        row.forEachIndexed { x, ch ->
            val lit = ch == '#'
            val color = if (lit) on else off ?: return@forEachIndexed
            drawRect(color, Offset(origin.x + x * px + px * 0.06f, origin.y + y * px + px * 0.06f), Size(px * 0.88f, px * 0.88f))
        }
    }
}

private fun DrawScope.drawPet(clock: MusicClock, playing: Boolean) {
    val px = (size.minDimension / 18f).coerceAtLeast(2f)
    val spriteW = 14 * px
    val ghost = LcdInk.copy(alpha = 0.06f)
    val bob = if (playing) -clock.beat() * px * 1.2f else 0f
    val sway = if (playing) sin(clock.t * 3.1f) * px * 1.5f else 0f
    val origin = Offset((size.width - spriteW) / 2 + sway, (size.height - spriteW) / 2 + bob)
    val sprite = when {
        clock.energy < 0.2f -> PetSleep
        ((clock.t * 118f / 60f).toInt() % 2 == 0) -> PetDanceA
        else -> PetDanceB
    }
    drawSprite(sprite, origin, px, LcdInk, ghost)
    if (clock.energy < 0.2f) {
        val zx = origin.x + spriteW + px
        val zy = origin.y - px * 2 + sin(clock.t + System.currentTimeMillis() / 600f) * px
        drawSprite(Zee, Offset(zx, zy), px * 0.7f, LcdInk, null)
    } else {
        val phase = (clock.t * 0.8f) % 1f
        drawSprite(Note, Offset(origin.x - px * 5, origin.y + spriteW * (0.6f - phase * 0.6f)), px * 0.8f, LcdInk.copy(alpha = 1f - phase), null)
        val phase2 = (clock.t * 0.8f + 0.5f) % 1f
        drawSprite(Note, Offset(origin.x + spriteW + px * 1.5f, origin.y + spriteW * (0.6f - phase2 * 0.6f)), px * 0.8f, LcdInk.copy(alpha = 1f - phase2), null)
    }
    // ground line
    drawRect(LcdInk, Offset(px, size.height - px * 1.2f), Size(size.width - px * 2, px * 0.6f))
}

@Composable
private fun PetButtons(env: SkinEnv, modifier: Modifier) {
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val d = minOf(maxWidth / 4.2f, maxHeight * 0.5f)
        Row(horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.Top, modifier = Modifier.fillMaxWidth()) {
            listOf(
                Triple("◀◀", 0.dp, env.actions::previous),
                Triple("▶❚❚", d * 0.35f, env.actions::playPause),
                Triple("▶▶", 0.dp, env.actions::next),
            ).forEach { (label, drop, act) ->
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.offset(y = drop)) {
                    RoundButton("", { act() }, d, Color(0xFFFFD447), labelBelow = false)
                    Txt(label, TextStyle(color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold), Modifier.padding(top = 6.dp))
                }
            }
        }
    }
}
