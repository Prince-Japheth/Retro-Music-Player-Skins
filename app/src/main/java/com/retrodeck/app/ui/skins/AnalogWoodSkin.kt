package com.retrodeck.app.ui.skins

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import com.retrodeck.app.media.NowPlaying
import com.retrodeck.app.ui.render.Align
import com.retrodeck.app.ui.render.Faces
import com.retrodeck.app.ui.render.KnobControl
import com.retrodeck.app.ui.render.Pressable
import com.retrodeck.app.ui.render.ToggleControl
import com.retrodeck.app.ui.render.brushedMetal
import com.retrodeck.app.ui.render.darken
import com.retrodeck.app.ui.render.dropShadow
import com.retrodeck.app.ui.render.glassGlare
import com.retrodeck.app.ui.render.glow
import com.retrodeck.app.ui.render.innerShadow
import com.retrodeck.app.ui.render.knob
import com.retrodeck.app.ui.render.lighten
import com.retrodeck.app.ui.render.recess
import com.retrodeck.app.ui.render.rrect
import com.retrodeck.app.ui.render.screw
import com.retrodeck.app.ui.render.text
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

private class AwFinish(val plate: Color, val ink: Color, val dial: Color)
private val AwVariants = listOf(Variant("Silver", Color(0xFFCDD0D4)), Variant("Champagne", Color(0xFFD9C7A0)), Variant("Black", Color(0xFF2A2B2E)))
private val AwFinishes = listOf(
    AwFinish(Color(0xFFC9CCD1), Color(0xFF26282C), Color(0xFF7FE3FF)),
    AwFinish(Color(0xFFD6C39A), Color(0xFF3A2C14), Color(0xFFFFC35A)),
    AwFinish(Color(0xFF2A2B2E), Color(0xFFD7D9DD), Color(0xFF7FFFB0)),
)
private val Walnut = Color(0xFF5B3520)

private fun awFinish(variant: Int, custom: Color?): AwFinish =
    if (custom == null) AwFinishes[variant.mod(AwFinishes.size)]
    else AwFinish(custom, if (custom.brightness() < 0.45f) Color(0xFFD7D9DD) else Color(0xFF26282C), AwFinishes[0].dial)

private class AwLayout(
    val woods: List<Rect>, val plate: Rect, val dial: Rect, val meters: List<Rect>, val volume: Rect, val tuning: Rect,
    val small: List<Rect>, val toggles: List<Rect>, val power: Rect, val lamp: Offset, val jack: Offset, val u: Float,
)

private fun awLayout(s: DeviceScope, form: Form): AwLayout {
    val w = s.w
    val h = s.h
    if (form is Form.Landscape) {
        val cheek = max(s.safeLeft, w * 0.05f)
        val woods = listOf(Rect(0f, 0f, cheek, h), Rect(w - max(s.safeRight, w * 0.05f), 0f, w, h))
        val plate = Rect(cheek, 0f, w - max(s.safeRight, w * 0.05f), h)
        val pw = plate.width
        val top = h * 0.08f
        val bottom = h * 0.46f
        val mW = (bottom - top) * 1.1f
        val m0 = Rect(plate.left + pw * 0.04f, top, plate.left + pw * 0.04f + mW, bottom)
        val meters = listOf(m0, m0.translate(mW + pw * 0.015f, 0f))
        val dial = Rect(meters[1].right + pw * 0.025f, top, plate.right - pw * 0.04f, bottom)
        val kr = h * 0.2f
        val volume = Rect(Offset(plate.left + pw * 0.14f, h * 0.73f), kr)
        val tuning = Rect(Offset(plate.right - pw * 0.14f, h * 0.73f), kr * 1.1f)
        val small = listOf(Rect(Offset(plate.left + pw * 0.3f, h * 0.68f), kr * 0.45f), Rect(Offset(plate.left + pw * 0.4f, h * 0.68f), kr * 0.45f))
        val tw = h * 0.07f
        val toggles = List(6) { i -> Rect(Offset(plate.left + pw * (0.46f + i * 0.054f), h * 0.66f), tw) }
        return AwLayout(woods, plate, dial, meters, volume, tuning, small, toggles,
            Rect(plate.left + pw * 0.29f, h * 0.85f, plate.left + pw * 0.37f, h * 0.92f), Offset(dial.right - dial.width * 0.05f, dial.top + dial.height * 0.15f),
            Offset(plate.left + pw * 0.45f, h * 0.88f), h)
    }
    val tabletop = form as? Form.Tabletop
    val capT = max(s.safeTop, w * 0.07f)
    val capB = max(s.safeBottom, w * 0.07f)
    val woods = listOf(Rect(0f, 0f, w, capT), Rect(0f, h - capB, w, h))
    val plate = Rect(0f, capT, w, h - capB)
    val dial = Rect(w * 0.06f, capT + w * 0.07f, w * 0.94f, capT + w * 0.07f + w * 0.42f)
    val mTop = dial.bottom + w * 0.05f
    var mh = w * 0.34f
    if (tabletop != null) mh = min(mh, tabletop.hingeTop - mTop - w * 0.03f)
    val meters = listOf(Rect(w * 0.06f, mTop, w * 0.485f, mTop + mh), Rect(w * 0.515f, mTop, w * 0.94f, mTop + mh))
    val ctl = (tabletop?.hingeBottom ?: meters[0].bottom) + w * 0.04f
    val avail = h - capB - ctl
    // big knobs pushed out to the sides so BASS / TREBLE sit clear between them
    val kr = min(w * 0.14f, avail * 0.22f)
    val ky = ctl + kr * 1.15f
    val volume = Rect(Offset(w * 0.19f, ky), kr)
    val tuning = Rect(Offset(w * 0.81f, ky), kr * 1.08f)
    val small = listOf(Rect(Offset(w * 0.43f, ky - kr * 0.45f), kr * 0.34f), Rect(Offset(w * 0.57f, ky - kr * 0.45f), kr * 0.34f))
    val ty = ctl + avail * 0.72f
    val tw = min(w * 0.055f, avail * 0.11f)
    val toggles = List(6) { i -> Rect(Offset(w * (0.1f + i * 0.16f), ty), tw) }
    return AwLayout(woods, plate, dial, meters, volume, tuning, small, toggles,
        Rect(w * 0.44f, ky + kr * 0.2f, w * 0.56f, ky + kr * 0.55f), Offset(dial.right - dial.width * 0.06f, dial.top + dial.height * 0.13f),
        Offset(w * 0.5f, h - capB - avail * 0.07f), w)
}

val AnalogWoodSkin = Skin(
    id = "analogwood",
    name = "Analog Wood 74",
    inspiredBy = "70s stereo receiver",
    era = "1974",
    variants = AwVariants,
    device = { env -> AnalogWoodDevice(env) },
    widgetLayout = { w, h -> awWidgetGeo(w, h) },
    widget = { f -> drawAwWidget(f) },
    tipLook = TipLooks.AnalogWood,
    tips = listOf(
        "Tap the tuning dial to pick songs from your phone.",
        "Toggles: ◀◀ PLAY ▶▶ skip and play; SHUFFLE and REPEAT light lamps in the dial; SKINS opens themes.",
        "Turn VOLUME for volume. Turn TUNING to scrub through the song; the dial needle shows where you are.",
        "The VU meters swing with the actual music.",
        "Tap the dial glass to see the cover in full color.",
    ),
)

@Composable
private fun AnalogWoodDevice(env: SkinEnv) {
    val np = env.np
    val fin = awFinish(env.variant, env.custom)
    val clock = rememberMusicClock(np.isPlaying, spinUpSeconds = 0.9f)
    val pos by rememberLivePositionState(np)
    val time = rememberFrameTime()
    DeviceBox {
        val L = remember(w, h, env.form, safeTop, safeBottom) { awLayout(this, env.form) }
        Canvas(Modifier.at(Rect(0f, 0f, w, h))) { drawAwBody(L, fin, np) }
        Canvas(Modifier.at(L.dial)) { drawDial(np, pos, fin, time.value, env.rawArt, musicLegend = true) }
        ArtTapZone(env, SpotShape.Oval, hitRect = { L.dial }) {
            val side = L.dial.height * 0.9f
            Rect(Offset(L.dial.left + L.dial.width * 0.6f, L.dial.center.y), side / 2f)
        }
        // the tuning scale picks your music; the cover at its right end still flips the art
        LibraryTapZone(env, L.dial, art = { val side = L.dial.height * 0.9f; Rect(Offset(L.dial.left + L.dial.width * 0.6f, L.dial.center.y), side / 2f) })
        L.meters.forEachIndexed { i, r -> Canvas(Modifier.at(r)) { drawVu(if (i == 0) "LEFT" else "RIGHT", clock, i * 3) } }
        KnobControl(Modifier.at(L.volume), 28f, fin.plate.lighten(0.3f)) { d -> if (d > 0) env.actions.volumeUp() else env.actions.volumeDown() }
        KnobControl(Modifier.at(L.tuning), 14f, fin.plate.lighten(0.3f)) { d -> env.actions.seekBy(d * 5_000L) }
        val acts = listOf<() -> Unit>(
            { env.actions.previous() }, { env.actions.playPause() }, { env.actions.next() },
            { env.actions.toggleShuffle() }, { env.actions.cycleRepeat() }, { env.actions.openMenu() },
        )
        val ups = listOf(false, np.isPlaying, false, np.shuffle, np.repeat != com.retrodeck.app.media.Repeat.Off, false)
        L.toggles.forEachIndexed { i, r -> ToggleControl(acts[i], Modifier.at(r), up = ups[i]) }
        MenuAnchor(env, L.toggles[5], SpotShape.RoundRect(0.45f))
        Pressable({ env.actions.playPause() }, Modifier.at(L.power)) { pressed ->
            val rr = rrect(Rect(Offset.Zero, size), size.height * 0.2f)
            if (!pressed) dropShadow(rr, blur = 6f, dy = 4f)
            drawPath(rr, Brush.verticalGradient(listOf(fin.plate.lighten(0.4f), fin.plate.darken(if (pressed) 0.3f else 0.15f))))
            text("POWER", size.width / 2, size.height * 0.62f, size.height * 0.32f, fin.ink, Faces.sansBold, Align.Center, spacing = 0.1f)
        }
    }
}

private fun DrawScope.drawAwBody(L: AwLayout, fin: AwFinish, np: NowPlaying) {
    val u = L.u
    // walnut veneer
    L.woods.forEach { r -> drawWood(r) }
    // faceplate
    val plate = rrect(L.plate, 0f)
    brushedMetal(plate, fin.plate, 0.5f)
    drawRect(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.35f), Color.Transparent), L.plate.top, L.plate.top + u * 0.02f), L.plate.topLeft, Size(L.plate.width, u * 0.02f))
    // dial window (black glass)
    recess(rrect(L.dial.inflate(u * 0.012f), u * 0.012f), Color.Black, u * 0.012f)
    L.meters.forEach { recess(rrect(it.inflate(u * 0.01f), u * 0.01f), Color.Black, u * 0.01f) }
    // engraved captions
    text("VOLUME", L.volume.center.x, L.volume.bottom + u * 0.04f, u * 0.026f, fin.ink, Faces.sansBold, Align.Center, spacing = 0.2f)
    text("TUNING", L.tuning.center.x, L.tuning.bottom + u * 0.04f, u * 0.026f, fin.ink, Faces.sansBold, Align.Center, spacing = 0.2f)
    listOf("BASS", "TREBLE").forEachIndexed { i, s ->
        knob(L.small[i].center, L.small[i].width / 2 * 0.9f, -40f + i * 70f, fin.plate.lighten(0.3f))
        text(s, L.small[i].center.x, L.small[i].bottom + u * 0.03f, u * 0.02f, fin.ink, Faces.sansBold, Align.Center, spacing = 0.15f)
    }
    val tl = listOf("◀◀", "PLAY", "▶▶", "SHUFFLE", if (np.repeat == com.retrodeck.app.media.Repeat.One) "REPEAT 1" else "REPEAT", "SKINS")
    L.toggles.forEachIndexed { i, r ->
        text(tl[i], r.center.x, r.bottom + u * 0.035f, u * 0.022f, fin.ink, Faces.sansBold, Align.Center, spacing = 0.12f)
        // only the latching switches get a status lamp, lit when that function is actually on
        val on = when (i) { 1 -> np.isPlaying; 3 -> np.shuffle; 4 -> np.repeat != com.retrodeck.app.media.Repeat.Off; else -> null }
        if (on != null) {
            val lc = Offset(r.center.x, r.top - u * 0.02f)
            drawCircle(Color.Black.copy(alpha = 0.45f), u * 0.009f, lc)
            drawCircle(if (on) Color(0xFFFFB13B) else Color(0xFF4A3412), u * 0.0065f, lc)
            if (on) glow(lc, u * 0.03f, Color(0xFFFFB13B))
        }
    }
    text("ANALOG WOOD", L.dial.left, L.dial.top - u * 0.02f, u * 0.03f, fin.ink, Faces.serifBold, spacing = 0.25f)
    text("MODEL 74 · AM/FM STEREO RECEIVER", L.dial.right, L.dial.top - u * 0.02f, u * 0.02f, fin.ink.copy(alpha = 0.7f), Faces.sansBold, Align.Right, spacing = 0.12f)
    // headphone jack
    drawCircle(Color(0xFF0A0A0C), u * 0.02f, L.jack)
    drawCircle(Brush.sweepGradient(listOf(Color.White, Color(0xFF8A9099), Color.White), L.jack), u * 0.034f, L.jack, style = Stroke(u * 0.01f))
    text("PHONES", L.jack.x, L.jack.y + u * 0.06f, u * 0.02f, fin.ink, Faces.sansBold, Align.Center, spacing = 0.15f)
    listOf(Offset(L.plate.left + u * 0.025f, L.plate.top + u * 0.025f), Offset(L.plate.right - u * 0.025f, L.plate.top + u * 0.025f),
        Offset(L.plate.left + u * 0.025f, L.plate.bottom - u * 0.025f), Offset(L.plate.right - u * 0.025f, L.plate.bottom - u * 0.025f)).forEach { screw(it, u * 0.012f) }
}

private fun DrawScope.drawWood(r: Rect) {
    drawRect(Brush.linearGradient(listOf(Color(0xFF6E4029), Walnut, Color(0xFF3A1F12), Walnut), r.topLeft, r.bottomRight), r.topLeft, r.size)
    clipRect(r.left, r.top, r.right, r.bottom) {
        val rnd = Random(42)
        val horizontal = r.width > r.height
        repeat(70) {
            val base = rnd.nextFloat()
            val a = rnd.nextFloat() * 0.6f + 0.2f
            val phase = rnd.nextFloat() * 6f
            var t = 0f
            val len = if (horizontal) r.width else r.height
            val across = if (horizontal) r.height else r.width
            var prev: Offset? = null
            while (t <= len) {
                val o = base * across + sin(t / len * 9f + phase) * across * 0.04f
                val p = if (horizontal) Offset(r.left + t, r.top + o) else Offset(r.left + o, r.top + t)
                prev?.let { drawLine(Color.Black.copy(alpha = 0.12f * a), it, p, 1.4f) }
                prev = p; t += 10f
            }
        }
    }
    // lacquer sheen
    drawRect(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.12f), Color.Transparent, Color.Black.copy(alpha = 0.2f)), r.top, r.bottom), r.topLeft, r.size)
}

/** Backlit tuning dial: the needle sweeps the FM scale as the song plays; RDS-style text strip below. */
private fun DrawScope.drawDial(np: NowPlaying, pos: Long, fin: AwFinish, timeMs: Long, raw: Boolean = false, musicLegend: Boolean = false) {
    drawRect(Brush.verticalGradient(listOf(Color(0xFF05080A), Color(0xFF0A1418), Color(0xFF05080A))))
    val glowC = fin.dial
    drawRect(Brush.verticalGradient(listOf(Color.Transparent, glowC.copy(alpha = 0.10f), Color.Transparent), 0f, size.height * 0.6f))
    // the album cover lit from behind the dial glass, in the backlight's color, fading into the dark
    val img = np.art?.asImageBitmap()
    val side = size.height * 0.96f
    val c = Offset(size.width * 0.6f, size.height / 2)
    val artRect = Rect(c, side / 2)
    val win = Rect(Offset.Zero, size)
    clipRect(0f, 0f, size.width, size.height) {
        drawContext.canvas.saveLayer(win, androidx.compose.ui.graphics.Paint())
        if (img != null) {
            if (raw) drawArtStyled(img, artRect, alpha = 0.9f) else drawArtStyled(img, artRect, alpha = 0.5f, filter = monoTint(glowC))
        } else if (raw) {
            drawArt(null, artRect, np.album.ifBlank { np.title })
        } else {
            drawCircle(glowC.copy(alpha = 0.14f), side * 0.45f, c)
            drawCircle(glowC.copy(alpha = 0.34f), side * 0.36f, c, style = Stroke(2f))
            drawCircle(glowC.copy(alpha = 0.25f), side * 0.22f, c, style = Stroke(1.5f))
            drawCircle(glowC.copy(alpha = 0.4f), side * 0.08f, c)
        }
        drawRect(
            Brush.radialGradient(
                listOf(Color.Black, Color.Black, Color.Black.copy(alpha = if (raw) 0.7f else 0.45f), Color.Transparent),
                c, side * 0.52f,
            ),
            blendMode = androidx.compose.ui.graphics.BlendMode.DstIn,
        )
        drawContext.canvas.restore()
    }
    val l = size.width * 0.1f
    val r = size.width * 0.95f
    val y0 = size.height * 0.16f
    val fm = listOf(88, 90, 92, 94, 96, 98, 100, 102, 104, 106, 108)
    for (i in 0..50) {
        val x = l + (r - l) * i / 50f
        val major = i % 5 == 0
        drawLine(glowC.copy(alpha = if (major) 0.95f else 0.55f), Offset(x, y0), Offset(x, y0 + size.height * if (major) 0.13f else 0.07f), if (major) 2.5f else 1.3f)
    }
    fm.forEachIndexed { i, f -> text("$f", l + (r - l) * i / (fm.size - 1), y0 + size.height * 0.25f, size.height * 0.1f, glowC, Faces.sansBold, Align.Center) }
    text("FM", size.width * 0.04f, y0 + size.height * 0.25f, size.height * 0.08f, glowC.copy(alpha = 0.7f), Faces.sansBold, Align.Center)
    val am = listOf(53, 60, 70, 80, 100, 120, 140, 160)
    am.forEachIndexed { i, f -> text("$f", l + (r - l) * i / (am.size - 1), y0 + size.height * 0.42f, size.height * 0.08f, glowC.copy(alpha = 0.6f), Faces.sansBold, Align.Center) }
    // needle
    val p = if (np.durationMs > 0) (pos.toFloat() / np.durationMs).coerceIn(0f, 1f) else 0f
    val nx = l + (r - l) * p
    drawLine(Color(0xFFFF5A1F).copy(alpha = 0.35f), Offset(nx, size.height * 0.05f), Offset(nx, size.height * 0.62f), 10f)
    drawLine(Color(0xFFFF6A2B), Offset(nx, size.height * 0.05f), Offset(nx, size.height * 0.62f), 3f)
    if (musicLegend) text("♫ MY MUSIC", size.width * 0.04f, size.height * 0.1f, size.height * 0.075f, glowC.copy(alpha = 0.7f), Faces.sansBold, spacing = 0.15f)
    // "STEREO" lamp
    val lamp = Offset(size.width * 0.9f, size.height * 0.07f)
    if (np.isPlaying) glow(lamp, size.height * 0.08f, Color(0xFFFF4A3A))
    text("STEREO", lamp.x, lamp.y + size.height * 0.03f, size.height * 0.075f, if (np.isPlaying) Color(0xFFFF6A5A) else Color(0xFF3A1A18), Faces.sansBold, Align.Center, spacing = 0.15f)
    // mode lamps, lit like the STEREO indicator
    val lampOn = Color(0xFFFFC35A)
    val lampOff = Color(0xFF3A2A12)
    val rptOn = np.repeat != com.retrodeck.app.media.Repeat.Off
    if (np.shuffle) glow(Offset(size.width * 0.52f, size.height * 0.07f), size.height * 0.07f, lampOn)
    text("SHUFFLE", size.width * 0.52f, size.height * 0.1f, size.height * 0.07f, if (np.shuffle) lampOn else lampOff, Faces.sansBold, Align.Center, spacing = 0.12f)
    if (rptOn) glow(Offset(size.width * 0.71f, size.height * 0.07f), size.height * 0.07f, lampOn)
    text(if (np.repeat == com.retrodeck.app.media.Repeat.One) "REPEAT 1" else "REPEAT", size.width * 0.71f, size.height * 0.1f, size.height * 0.07f, if (rptOn) lampOn else lampOff, Faces.sansBold, Align.Center, spacing = 0.12f)
    // text strip (station memory display)
    val strip = Rect(size.width * 0.05f, size.height * 0.68f, size.width * 0.95f, size.height * 0.92f)
    drawRect(Color(0xFF020304), strip.topLeft, strip.size)
    val px = strip.height / 10f
    with(com.retrodeck.app.ui.render.PixelFont) {
        val s = com.retrodeck.app.ui.render.PixelFont.clean(if (np.hasTrack) "${np.title} - ${np.artist}   ".uppercase() else "TUNE TO A STATION   ")
        val tw = com.retrodeck.app.ui.render.PixelFont.width(s, px)
        val off = marquee(timeMs, tw, strip.width * 0.96f, px * 16)
        clipRect(strip.left, strip.top, strip.right, strip.bottom) {
            drawPixelText(s, Offset(strip.left + strip.width * 0.02f - off, strip.top + px * 1.5f), px, glowC)
            if (off > 0f) drawPixelText(s, Offset(strip.left + strip.width * 0.02f - off + tw + strip.width * 0.3f, strip.top + px * 1.5f), px, glowC)
        }
    }
    glassGlare(rrect(Rect(Offset.Zero, size), 0f), 1.3f)
}

private fun DrawScope.drawVu(label: String, clock: MusicClock?, band: Int) {
    // backlit cream meter face
    drawRect(Brush.verticalGradient(listOf(Color(0xFFFFF4D6), Color(0xFFF6DFA6))))
    drawRect(Brush.radialGradient(listOf(Color(0xFFFFE6A0).copy(alpha = 0.6f), Color.Transparent), Offset(size.width / 2, size.height * 0.8f), size.width * 0.7f))
    val pivot = Offset(size.width / 2, size.height * 1.12f)
    val rad = min(size.height * 0.92f, size.width * 0.62f)
    val sweep = 90f
    val start = 270f - sweep / 2
    val arcTl = Offset(pivot.x - rad, pivot.y - rad)
    drawArc(Color(0xFF2B2015), start, sweep * 0.7f, false, arcTl, Size(rad * 2, rad * 2), style = Stroke(2.2f))
    drawArc(Color(0xFFD0231B), start + sweep * 0.7f, sweep * 0.3f, false, arcTl, Size(rad * 2, rad * 2), style = Stroke(6f))
    val marks = listOf("20", "10", "7", "5", "3", "1", "0", "+1", "+2", "+3")
    for (i in 0..9) {
        val a = Math.toRadians((start + sweep * i / 9f).toDouble()).toFloat()
        drawLine(if (i >= 6) Color(0xFFD0231B) else Color(0xFF2B2015), Offset(pivot.x + cos(a) * rad * 0.9f, pivot.y + sin(a) * rad * 0.9f), Offset(pivot.x + cos(a) * rad, pivot.y + sin(a) * rad), 1.6f)
        text(marks[i], pivot.x + cos(a) * rad * 1.1f, pivot.y + sin(a) * rad * 1.1f + size.height * 0.03f, size.height * 0.075f, if (i >= 6) Color(0xFFD0231B) else Color(0xFF2B2015), Faces.sansBold, Align.Center)
    }
    text("VU", size.width / 2, size.height * 0.68f, size.height * 0.13f, Color(0xFF2B2015), Faces.serifBold, Align.Center)
    text(label, size.width * 0.08f, size.height * 0.93f, size.height * 0.07f, Color(0xFF2B2015), Faces.sansBold, spacing = 0.15f)
    val level = clock?.let { (it.level(band, 6) * 0.85f + it.beat() * 0.15f).coerceIn(0f, 1f) } ?: 0f
    val a = Math.toRadians((start + sweep * level).toDouble()).toFloat()
    val tip = Offset(pivot.x + cos(a) * rad * 1.02f, pivot.y + sin(a) * rad * 1.02f)
    drawLine(Color.Black.copy(alpha = 0.2f), pivot + Offset(3f, 2f), tip + Offset(3f, 2f), 2.5f)
    drawLine(Color(0xFF15100A), pivot, tip, 2.2f, StrokeCap.Round)
    innerShadow(rrect(Rect(Offset.Zero, size), 0f), Color.Black.copy(alpha = 0.55f), blur = size.height * 0.06f, dy = size.height * 0.03f)
    glassGlare(rrect(Rect(Offset.Zero, size), 0f), 1f)
}

// ------------------------------------------------------------------ widget: slim receiver strip

/** Widget layout: the dial keeps its proportions (its text is sized from its height) and the controls scale with
 *  the narrower of height and width, so nothing crowds or overlaps on squarish or very wide widgets. */
private class AwWidgetLayout(w: Float, h: Float) {
    val cheek = w * 0.05f
    val s = min(h, w / 1.5f)
    val dial: Rect
    val ctrlY: Float
    val knobR = s * 0.15f
    val knobL: Offset
    val knobR2: Offset
    val toggles: List<Rect>
    init {
        val dl = cheek + w * 0.03f
        val dr = w - cheek - w * 0.03f
        val dh = min(h * 0.45f, (dr - dl) / 3.25f)
        val top = h * 0.1f
        dial = Rect(dl, top, dr, top + dh)
        ctrlY = dial.bottom + (h - dial.bottom) * 0.5f
        knobL = Offset(dl + knobR * 1.05f, ctrlY)
        knobR2 = Offset(dr - knobR * 1.05f, ctrlY)
        val tw = s * 0.13f
        val gap = min(s * 0.216f, (knobR2.x - knobL.x - 2 * knobR) / 3.2f)
        toggles = List(3) { i -> Rect(Offset(w / 2 + (i - 1) * gap - tw / 2, ctrlY - tw / 2), tw) }
    }
}

private fun awWidgetGeo(w: Float, h: Float): WidgetGeometry {
    val l = AwWidgetLayout(w, h)
    return WidgetGeometry(l.dial, l.toggles)
}

private fun DrawScope.drawAwWidget(f: WidgetFrame) {
    val fin = awFinish(f.variant, f.custom)
    val cheek = size.width * 0.05f
    drawWood(Rect(0f, 0f, cheek, size.height))
    drawWood(Rect(size.width - cheek, 0f, size.width, size.height))
    brushedMetal(rrect(Rect(cheek, 0f, size.width - cheek, size.height), 0f), fin.plate, 0.5f)
    val d = f.geo.screen
    recess(rrect(d.inflate(3f), 3f), Color.Black, 3f)
    translate(d.left, d.top) { drawIntoLcd(d.size) { drawDial(f.np, f.np.livePosition(), fin, f.timeMs, f.rawArt) } }
    val lay = AwWidgetLayout(size.width, size.height)
    knob(lay.knobL, lay.knobR, 0f, fin.plate.lighten(0.3f))
    knob(lay.knobR2, lay.knobR, 30f, fin.plate.lighten(0.3f))
    val labels = listOf("◀◀", if (f.np.isPlaying) "PAUSE" else "PLAY", "▶▶")
    f.geo.buttons.forEachIndexed { i, r ->
        val c = r.center
        val w = r.width
        drawCircle(Brush.radialGradient(listOf(Color(0xFFF4F4F4), Color(0xFF8C8C90)), c, w * 0.4f), w * 0.3f, c)
        val tip = c + Offset(0f, if (i == 1 && f.np.isPlaying) -w * 0.35f else w * 0.35f)
        drawLine(Color(0xFFDCDCDC), c, tip, w * 0.13f, StrokeCap.Round)
        drawCircle(Color.White, w * 0.1f, tip)
        text(labels[i], c.x, r.bottom + lay.s * 0.08f, lay.s * 0.06f, fin.ink, Faces.sansBold, Align.Center)
    }
}
