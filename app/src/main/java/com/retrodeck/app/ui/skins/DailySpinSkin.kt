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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.retrodeck.app.media.ArtCache
import com.retrodeck.app.media.NowPlaying
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.sqrt
import kotlin.random.Random

private val Paper = Color(0xFFF3EBDA)
private val Ink = Color(0xFF1A1714)
private val StampRed = Color(0xFFB3261E)

val DailySpinSkin = Skin(
    id = "dailyspin",
    name = "The Daily Spin",
    inspiredBy = "Vintage broadsheet newspaper",
    era = "1920s–50s print",
    backdrop = Brush.verticalGradient(listOf(Color(0xFF4A4A48), Color(0xFF262624))),
    portraitAspect = 0.66f,
    wideAspect = 1.5f,
    screenWeight = 0.8f,
    swatch = listOf(Paper, Ink, StampRed),
    widget = WidgetStyle(
        body = Paper, screen = Paper, screenInk = Ink,
        buttonFace = Paper, buttonInk = Ink, accent = StampRed, font = WidgetFont.Serif,
    ),
    shell = { modifier, content ->
        Box(
            modifier
                .shadow(14.dp, RectangleShape)
                .background(Paper)
                .drawWithCache {
                    val rnd = Random(3)
                    val specks = List(260) { Offset(rnd.nextFloat(), rnd.nextFloat()) to rnd.nextFloat() }
                    onDrawBehind {
                        specks.forEach { (o, a) -> drawCircle(Color(0xFF6B5B3E).copy(alpha = 0.08f * a), 1.2f + a, Offset(o.x * size.width, o.y * size.height)) }
                        // yellowed edges + center fold
                        drawRect(Brush.radialGradient(listOf(Color.Transparent, Color(0x33A07A3A)), radius = size.maxDimension * 0.75f))
                        drawRect(
                            Brush.horizontalGradient(
                                listOf(Color.Transparent, Color(0x14000000), Color(0x22FFFFFF), Color.Transparent),
                                startX = size.width * 0.47f, endX = size.width * 0.53f,
                            ),
                        )
                    }
                }
                .padding(14.dp),
            content = content,
        )
    },
    screen = { env, modifier -> FrontPage(env, modifier) },
    controls = { env, modifier -> PressControls(env, modifier) },
)

private val serif = TextStyle(color = Ink, fontFamily = FontFamily.Serif)

@Composable
private fun FrontPage(env: SkinEnv, modifier: Modifier) {
    val np = env.np
    val date = remember { SimpleDateFormat("EEEE, MMMM d, yyyy", Locale.US).format(Date()).uppercase() }
    BoxWithConstraints(modifier) {
        val wide = maxWidth > maxHeight * 1.1f
        Column(Modifier.fillMaxSize()) {
            Txt(
                "The Daily Spin",
                serif.copy(fontSize = if (wide) 40.sp else 34.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center, fontStyle = FontStyle.Normal),
                Modifier.fillMaxWidth(),
            )
            DoubleRule()
            Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                Txt("VOL. XXVI · NO. ${np.trackSerial}", serif.copy(fontSize = 9.sp))
                Txt(date, serif.copy(fontSize = 9.sp, textAlign = TextAlign.Center), Modifier.weight(1f))
                Txt("FIVE CENTS", serif.copy(fontSize = 9.sp))
            }
            DoubleRule()
            if (!np.hasTrack) {
                Txt("PRESSES IDLE: NO MUSIC REPORTED", serif.copy(fontSize = 26.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center), Modifier.fillMaxWidth().padding(top = 18.dp), maxLines = 3)
                Txt("Readers urged to play a song on Spotify. Correspondents standing by.", serif.copy(fontSize = 14.sp, fontStyle = FontStyle.Italic, textAlign = TextAlign.Center), Modifier.fillMaxWidth().padding(top = 8.dp), maxLines = 3)
                return@Column
            }
            val headSize = when {
                np.title.length < 14 -> 38.sp
                np.title.length < 26 -> 30.sp
                else -> 24.sp
            }
            Txt(
                np.title.uppercase(),
                serif.copy(fontSize = headSize, fontWeight = FontWeight.Black, textAlign = TextAlign.Center, lineHeight = headSize * 1.02f),
                Modifier.fillMaxWidth().padding(top = 8.dp),
                maxLines = 3,
            )
            Txt(
                deck(np),
                serif.copy(fontSize = 14.sp, fontStyle = FontStyle.Italic, textAlign = TextAlign.Center),
                Modifier.fillMaxWidth().padding(vertical = 4.dp),
                maxLines = 2,
            )
            Box(Modifier.fillMaxWidth().height(1.dp).background(Ink))
            Row(Modifier.weight(1f).fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(Modifier.weight(1.1f).fillMaxHeight()) {
                    Halftone(np, Modifier.fillMaxWidth().weight(1f))
                    Txt("PICTURED: “${np.album.ifBlank { np.title }}” as it appeared this morning.", serif.copy(fontSize = 9.sp, fontStyle = FontStyle.Italic), Modifier.padding(top = 3.dp), maxLines = 2)
                }
                Column(Modifier.weight(1f).fillMaxHeight()) {
                    Txt("By ${np.artist.uppercase()}", serif.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold))
                    Txt("Staff Musician", serif.copy(fontSize = 9.sp, fontStyle = FontStyle.Italic))
                    androidx.compose.foundation.text.BasicText(
                        article(np),
                        Modifier.weight(1f).padding(top = 4.dp),
                        serif.copy(fontSize = 11.sp, lineHeight = 14.sp, textAlign = TextAlign.Justify),
                        overflow = TextOverflow.Clip,
                    )
                }
                if (wide) {
                    Column(Modifier.weight(0.8f).fillMaxHeight()) {
                        Txt("ALSO INSIDE", serif.copy(fontSize = 11.sp, fontWeight = FontWeight.Black))
                        Box(Modifier.fillMaxWidth().height(1.dp).background(Ink))
                        listOf("Cassette sales up 400%", "Local man rewinds tape with pencil", "Click wheels: a love story", "Weather: sunny, 120 BPM").forEach {
                            Txt("■ $it", serif.copy(fontSize = 11.sp), Modifier.padding(top = 4.dp), maxLines = 2)
                        }
                    }
                }
            }
        }
        // "EXTRA!" stamp
        if (np.hasTrack) {
            Box(
                Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 10.dp, bottom = 44.dp)
                    .rotate(-12f)
                    .border(3.dp, StampRed.copy(alpha = 0.85f), RoundedCornerShape(4.dp))
                    .padding(horizontal = 8.dp, vertical = 2.dp),
            ) {
                Txt(if (np.isPlaying) "EXTRA!" else "ON HOLD", serif.copy(color = StampRed.copy(alpha = 0.85f), fontSize = 16.sp, fontWeight = FontWeight.Black))
            }
        }
    }
}

@Composable
private fun DoubleRule() {
    Column(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        Box(Modifier.fillMaxWidth().height(2.dp).background(Ink))
        Spacer(Modifier.height(2.dp))
        Box(Modifier.fillMaxWidth().height(0.7.dp).background(Ink))
    }
}

private fun deck(np: NowPlaying): String {
    val verbs = listOf("SWEEPS THE NATION", "STUNS CRITICS", "TOPS THE CHARTS", "SEIZES THE AIRWAVES", "CAUSES SPONTANEOUS DANCING")
    val v = verbs[abs(np.title.hashCode()) % verbs.size]
    return "${np.artist.ifBlank { "Mystery Artist" }} Release $v; Listeners Report Heads Nodding"
}

private fun article(np: NowPlaying): String {
    val artist = np.artist.ifBlank { "the artist" }
    val mins = np.durationMs / 60000
    val secs = (np.durationMs / 1000) % 60
    val p1 = "Witnesses across the city confirmed this morning that “${np.title}” by $artist is, at this very moment, playing. " +
        "Feet were observed tapping in near-perfect unison. "
    val p2 = if (np.album.isNotBlank()) "The track, drawn from the record “${np.album},” " else "The track "
    val p3 = "runs $mins minutes and $secs seconds and shows no sign of slowing down. " +
        "Asked for comment, one listener simply turned the volume up. " +
        "Experts at the Institute of Grooves call it “the most significant development since the invention of the B-side.” " +
        "Officials advise residents to keep their headphones handy. More on page 7. "
    return p1 + p2 + p3 + p3
}

@Composable
private fun Halftone(np: NowPlaying, modifier: Modifier) {
    val cols = 34
    val grid = remember(np.art, np.title) {
        np.art?.let { ArtCache.luminanceGrid(it, cols, cols) } ?: syntheticPortrait(cols, np.title)
    }
    Canvas(modifier.clip(RectangleShape).background(Paper)) { drawHalftone(grid, cols) }
}

private fun DrawScope.drawHalftone(grid: FloatArray, cols: Int) {
    val side = size.minDimension
    val cell = side / cols
    val ox = (size.width - side) / 2
    val oy = (size.height - side) / 2
    for (y in 0 until cols) for (x in 0 until cols) {
        val dark = 1f - grid[y * cols + x]
        val r = cell * 0.62f * sqrt(dark)
        if (r > 0.3f) drawCircle(Ink, r, Offset(ox + x * cell + cell / 2, oy + y * cell + cell / 2))
    }
    drawRect(Ink, Offset(ox, oy), androidx.compose.ui.geometry.Size(side, side), style = androidx.compose.ui.graphics.drawscope.Stroke(1.5f))
}

/** A soft vinyl-record silhouette when there is no album art. */
private fun syntheticPortrait(n: Int, seed: String): FloatArray {
    val off = (abs(seed.hashCode()) % 7) / 20f
    return FloatArray(n * n) { i ->
        val x = (i % n) / n.toFloat() - 0.5f
        val y = (i / n) / n.toFloat() - 0.5f
        val d = sqrt(x * x + y * y)
        when {
            d < 0.08f -> 0.95f
            d < 0.17f -> 0.6f
            d < 0.42f -> 0.12f + 0.08f * ((d * 40).toInt() % 2) + off * 0.2f
            else -> 0.92f - (y + 0.5f) * 0.2f
        }
    }
}

@Composable
private fun PressControls(env: SkinEnv, modifier: Modifier) {
    val np = env.np
    val pos = rememberLivePosition(np)
    BoxWithConstraints(modifier.padding(top = 8.dp)) {
        val narrow = maxWidth < 260.dp
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxWidth().height(2.dp).background(Ink))
            // "reading time" progress
            Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                Txt(formatTime(pos), serif.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold))
                Canvas(Modifier.weight(1f).height(8.dp).padding(horizontal = 8.dp)) {
                    val p = if (np.durationMs > 0) pos.toFloat() / np.durationMs else 0f
                    var x = 0f
                    while (x < size.width) {
                        drawCircle(Ink.copy(alpha = if (x / size.width <= p) 1f else 0.25f), if (x / size.width <= p) 2.6f else 1.4f, Offset(x, size.height / 2))
                        x += 7f
                    }
                }
                Txt(formatTime(np.durationMs), serif.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold))
            }
            val play = if (np.isPlaying) "STOP THE PRESSES" else "START THE PRESSES"
            if (narrow) {
                Column(Modifier.fillMaxWidth().weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Stamp(play, Modifier.weight(1.3f).fillMaxWidth(), red = true) { env.actions.playPause() }
                    Stamp("◀ PREVIOUS EDITION", Modifier.weight(1f).fillMaxWidth()) { env.actions.previous() }
                    Stamp("NEXT EDITION ▶", Modifier.weight(1f).fillMaxWidth()) { env.actions.next() }
                }
            } else {
                Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Stamp("◀ PREVIOUS EDITION", Modifier.weight(1f).fillMaxHeight()) { env.actions.previous() }
                    Stamp(play, Modifier.weight(1.2f).fillMaxHeight(), red = true) { env.actions.playPause() }
                    Stamp("NEXT EDITION ▶", Modifier.weight(1f).fillMaxHeight()) { env.actions.next() }
                }
            }
        }
    }
}

@Composable
private fun Stamp(text: String, modifier: Modifier, red: Boolean = false, onClick: () -> Unit) {
    PressButton(onClick, modifier, RectangleShape, depth = 2.dp) { pressed ->
        Box(
            Modifier
                .matchParentSize()
                .background(if (pressed) Ink.copy(alpha = 0.1f) else Paper)
                .border(if (red) 2.5.dp else 1.5.dp, if (red) StampRed else Ink),
            contentAlignment = Alignment.Center,
        ) {
            Txt(text, serif.copy(color = if (red) StampRed else Ink, fontSize = 11.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center), Modifier.padding(4.dp), maxLines = 2)
        }
    }
}
