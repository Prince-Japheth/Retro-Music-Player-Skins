package com.retrodeck.app.ui.skins

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import com.retrodeck.app.media.NowPlaying
import com.retrodeck.app.ui.render.Align
import com.retrodeck.app.ui.render.repeatIcon
import com.retrodeck.app.ui.render.shuffleIcon
import com.retrodeck.app.ui.render.Faces
import com.retrodeck.app.ui.render.KeyControl
import com.retrodeck.app.ui.render.PixelFont
import com.retrodeck.app.ui.render.RubberKey
import com.retrodeck.app.ui.render.Textures
import com.retrodeck.app.ui.render.circlePath
import com.retrodeck.app.ui.render.dropShadow
import com.retrodeck.app.ui.render.glassGlare
import com.retrodeck.app.ui.render.innerShadow
import com.retrodeck.app.ui.render.pianoKey
import com.retrodeck.app.ui.render.plastic
import com.retrodeck.app.ui.render.recess
import com.retrodeck.app.ui.render.rrect
import com.retrodeck.app.ui.render.screw
import com.retrodeck.app.ui.render.speakerHoles
import com.retrodeck.app.ui.render.text
import kotlin.math.max
import kotlin.math.min

private val SbVariants = listOf(Variant("Midnight", Color(0xFF1B1C1F)), Variant("Chrome", Color(0xFF9EA4AC)), Variant("Candy Red", Color(0xFFB0222C)))
private val ChromeHi = Color(0xFFE6E9ED)
private val Vfd = Color(0xFF52F5E9)
private val Red = Color(0xFFE0283C)

private class SbLayout(val keys: List<Rect>, val display: Rect, val deck: Rect, val tape: Rect, val speakers: List<Offset>, val spR: Float, val tweeters: List<Offset>, val u: Float, val screws: List<Offset>) {
    /** SHUFFLE / REPEAT / SKINS function keys, right-aligned under the display. */
    val modeKeys: List<Rect> get() {
        val top = display.bottom + u * 0.025f
        val bottom = deck.top - u * 0.025f
        val kh = min(bottom - top, u * 0.1f)
        val right = display.right
        val kw = min(display.width * 0.17f, u * 0.17f)
        return List(3) { i -> Rect(right - (3 - i) * kw - (2 - i) * u * 0.01f, top, right - (2 - i) * kw - (2 - i) * u * 0.01f, top + kh) }
    }
}

private fun sbLayout(s: DeviceScope, form: Form): SbLayout {
    val w = s.w
    val h = s.h
    if (form is Form.Landscape) {
        val spR = min(h * 0.36f, w * 0.145f)
        val l = Offset(max(s.safeLeft, 0f) + w * 0.02f + spR, h * 0.56f)
        val r = Offset(w - max(s.safeRight, 0f) - w * 0.02f - spR, h * 0.56f)
        val cl = l.x + spR + w * 0.03f
        val cr = r.x - spR - w * 0.03f
        val cw = cr - cl
        val kh = h * 0.16f
        val gap = cw * 0.02f
        val kw = (cw - gap * 5) / 6
        val keys = List(6) { i -> Rect(cl + i * (kw + gap), h * 0.04f, cl + i * (kw + gap) + kw, h * 0.04f + kh) }
        val display = Rect(cl, h * 0.24f, cr, h * 0.46f)
        val th = h * 0.3f
        val tape = Rect(w / 2 - th * 0.79f, h * 0.63f, w / 2 + th * 0.79f, h * 0.63f + th)
        return SbLayout(keys, display, tape.inflate(th * 0.08f), tape, listOf(l, r), spR,
            listOf(Offset(l.x, h * 0.1f), Offset(r.x, h * 0.1f)), h, listOf(Offset(w * 0.5f, h * 0.97f)))
    }
    val tabletop = form as? Form.Tabletop
    val top = max(s.safeTop, 0f) + w * 0.03f
    val kh = w * 0.15f
    val gap = w * 0.015f
    val kw = (w * 0.88f - gap * 5) / 6
    val keys = List(6) { i -> Rect(w * 0.06f + i * (kw + gap), top, w * 0.06f + i * (kw + gap) + kw, top + kh) }
    val display = Rect(w * 0.06f, top + kh + w * 0.05f, w * 0.94f, top + kh + w * 0.05f + w * 0.32f)
    var th = w * 0.36f
    val tapeTop = display.bottom + w * 0.17f
    if (tabletop != null) th = min(th, tabletop.hingeTop - tapeTop - w * 0.05f)
    val tape = Rect(w / 2 - th * 0.79f, tapeTop, w / 2 + th * 0.79f, tapeTop + th)
    val deck = tape.inflate(th * 0.08f)
    val spTop = (tabletop?.hingeBottom ?: deck.bottom) + w * 0.05f
    val avail = h - spTop - max(s.safeBottom, 0f) - w * 0.03f
    val speakers: List<Offset>
    val spR: Float
    if (avail > w * 1.05f && tabletop == null) {
        spR = min(w * 0.4f, avail / 4.2f)
        speakers = listOf(Offset(w / 2, spTop + avail * 0.27f), Offset(w / 2, spTop + avail * 0.73f))
    } else {
        spR = min(w * 0.23f, avail * 0.46f)
        speakers = listOf(Offset(w * 0.27f, spTop + avail / 2), Offset(w * 0.73f, spTop + avail / 2))
    }
    return SbLayout(keys, display, deck, tape, speakers, spR, emptyList(), w,
        listOf(Offset(w * 0.03f, display.top), Offset(w * 0.97f, display.top), Offset(w * 0.03f, h - w * 0.03f), Offset(w * 0.97f, h - w * 0.03f)))
}

val StreetBoxSkin = Skin(
    id = "streetbox",
    name = "StreetBox 88",
    inspiredBy = "80s boombox stereo",
    era = "80s",
    variants = SbVariants,
    device = { env -> StreetBoxDevice(env) },
    widgetLayout = { w, h -> sbWidgetGeo(w, h) },
    widget = { f -> drawSbWidget(f) },
    // woofers + analyzer replay the last moments of the real audio; the title strip scrolls in its own loop
    widgetAnim = WidgetAnim({ _, w, h -> val (c, r) = sbWidgetSpeaker(w, h, 0); Rect(c, r * 1.07f) }, frames = 6, dt = 0.085f),
    widgetExtraAnims = listOf(
        WidgetAnim({ _, w, h -> val (c, r) = sbWidgetSpeaker(w, h, 1); Rect(c, r * 1.07f) }, frames = 6, dt = 0.085f),
        WidgetAnim({ g, _, _ -> val d = g.screen; Rect(d.left, d.top + d.height * 0.3f, d.right, d.bottom) }, frames = 6, dt = 0.085f),
        WidgetAnim({ g, _, _ -> val d = g.screen; Rect(d.left, d.top, d.right, d.top + d.height * 0.3f) }, frames = 24, dt = 0f),
    ),
    tipLook = TipLooks.StreetBox,
    tips = listOf(
        "Tap the glowing display to pick songs from your phone.",
        "Top keys: REW, PLAY, F.FWD, STOP and volume.",
        "SHUFFLE and REPEAT light up when on; SKINS opens the theme menu.",
        "The woofers and the spectrum analyzer react to the actual music.",
        "Tap the cover on the cassette label to see the original image.",
    ),
)

@Composable
private fun StreetBoxDevice(env: SkinEnv) {
    val np = env.np
    val body = SbVariants.pick(env.variant, env.custom)
    val clock = rememberMusicClock(np.isPlaying, spinUpSeconds = 0.25f)
    val swap = rememberTapeSwap(np)
    val time = rememberFrameTime()
    val pos by rememberLivePositionState(np)
    DeviceBox {
        val L = remember(w, h, env.form, safeTop, safeBottom) { sbLayout(this, env.form) }
        Canvas(Modifier.at(Rect(0f, 0f, w, h))) { drawSbBody(L, body) }
        Canvas(Modifier.at(L.display)) { drawVfd(np, pos, clock, time.value) }
        Canvas(Modifier.at(L.deck)) {
            val local = Rect(L.tape.left - L.deck.left, L.tape.top - L.deck.top, L.tape.right - L.deck.left, L.tape.bottom - L.deck.top)
            drawDoor(local, np, np.progress(), clock.t, env.rawArt, swap)
        }
        L.speakers.forEach { c ->
            Canvas(Modifier.at(Rect(c, L.spR))) { drawWoofer(clock.beat(), clock.energy) }
        }
        val k = listOf("◀◀" to "REW", "▶" to "PLAY", "▶▶" to "F.FWD", "■" to "STOP", "–" to "VOL", "+" to "VOL")
        val acts = listOf<() -> Unit>({ env.actions.previous() }, { env.actions.playPause() }, { env.actions.next() }, { env.actions.stop() }, { env.actions.volumeDown() }, { env.actions.volumeUp() })
        ArtTapZone(env, SpotShape.RoundRect(0.08f)) { cassetteArtRect(L.tape) }
        LibraryTapZone(env, L.display)
        val mk = L.modeKeys
        val keyFace = Color(0xFF2E3036)
        RubberKey({ env.actions.toggleShuffle() }, Modifier.at(mk[0]), keyFace, "SHUFFLE", ChromeHi, lit = np.shuffle,
            icon = { c, sz, col -> shuffleIcon(c, sz, col) })
        RubberKey({ env.actions.cycleRepeat() }, Modifier.at(mk[1]), keyFace, if (np.repeat == com.retrodeck.app.media.Repeat.One) "REPEAT 1" else "REPEAT", ChromeHi,
            lit = np.repeat != com.retrodeck.app.media.Repeat.Off, icon = { c, sz, col -> repeatIcon(c, sz, col) })
        MenuAnchor(env, mk[2], SpotShape.RoundRect(0.24f))
        RubberKey({ env.actions.openMenu() }, Modifier.at(mk[2]), keyFace, "SKINS", ChromeHi, icon = { c, sz, col ->
            drawRect(col, c - Offset(sz * 0.45f, sz * 0.3f), Size(sz * 0.9f, sz * 0.12f))
            drawRect(col, c - Offset(sz * 0.45f, sz * 0.05f), Size(sz * 0.9f, sz * 0.12f))
            drawRect(col, c - Offset(sz * 0.45f, -sz * 0.2f), Size(sz * 0.9f, sz * 0.12f))
        })
        L.keys.forEachIndexed { i, r ->
            KeyControl(acts[i], Modifier.at(r), if (i == 1) Red else if (i >= 4) Color(0xFF3A3C42) else ChromeHi, k[i].first,
                glyphColor = if (i == 1 || i >= 4) Color.White else Color(0xFF1B1C1F), latched = i == 1 && np.isPlaying, caption = k[i].second)
        }
    }
}

private fun DrawScope.drawSbBody(L: SbLayout, body: Color) {
    val u = L.u
    plastic(rrect(Rect(Offset.Zero, size), 0f), body, light = 0.1f, grain = 0.8f, gloss = 0.05f)
    // pebbled texture typical of 80s boombox plastic
    drawRect(Textures.grainBrush, alpha = 0.6f, blendMode = BlendMode.Overlay)
    // chrome trim strips
    listOf(L.display.top - u * 0.025f, L.deck.bottom + u * 0.025f).forEach { y ->
        drawRect(Brush.verticalGradient(listOf(Color.White, ChromeHi, Color(0xFF7C838C), ChromeHi), y, y + u * 0.012f), Offset(0f, y), Size(size.width, u * 0.012f))
    }
    // key bed
    val kb = Rect(L.keys.first().left, L.keys.first().top, L.keys.last().right, L.keys.last().bottom).inflate(u * 0.012f)
    drawPath(rrect(kb, u * 0.01f), Color.Black.copy(alpha = 0.8f))
    // display glass bezel
    val dp = rrect(L.display.inflate(u * 0.015f), u * 0.02f)
    dropShadow(dp, blur = u * 0.015f, dy = u * 0.01f)
    drawPath(dp, Brush.verticalGradient(listOf(ChromeHi, Color(0xFF7C838C)), L.display.top, L.display.bottom))
    // deck door frame
    val df = rrect(L.deck.inflate(u * 0.012f), u * 0.015f)
    drawPath(df, Brush.linearGradient(listOf(ChromeHi, Color(0xFF6E747C), ChromeHi), L.deck.topLeft, L.deck.bottomRight))
    text("STREETBOX 88", L.display.left, L.modeKeys[0].center.y + u * 0.015f, u * 0.04f, ChromeHi, Faces.sansBlackItalic, spacing = 0.1f, emboss = 1f, maxWidth = L.modeKeys[0].left - L.display.left - u * 0.02f)
    if (L.tweeters.isEmpty()) text("STEREO RADIO CASSETTE RECORDER", L.display.left, L.modeKeys[0].center.y + u * 0.045f, u * 0.018f, ChromeHi.copy(alpha = 0.7f), Faces.sansBold, spacing = 0.1f)
    // speaker baffles: recessed rings with drilled perforated chrome bands
    L.speakers.forEach { c ->
        val outer = circlePath(c, L.spR * 1.06f)
        dropShadow(outer, blur = u * 0.02f, dy = u * 0.01f)
        drawCircle(Brush.sweepGradient(listOf(ChromeHi, Color(0xFF6E747C), Color.White, Color(0xFF6E747C), ChromeHi), c), L.spR * 1.06f, c)
        drawCircle(Color(0xFF0B0B0D), L.spR * 1.0f, c)
        innerShadow(circlePath(c, L.spR), Color.Black, blur = L.spR * 0.06f, dy = L.spR * 0.03f)
        for (i in 0 until 6) rotate(i * 60f, c) { screw(c + Offset(0f, -L.spR * 1.03f), u * 0.009f) }
    }
    L.tweeters.forEach { c ->
        val r = L.spR * 0.22f
        drawCircle(Brush.sweepGradient(listOf(ChromeHi, Color(0xFF6E747C), ChromeHi), c), r * 1.2f, c)
        speakerHoles(Rect(c, r), r / 3.5f, r / 12f, Color(0xFF8A9099), circular = true)
    }
    L.screws.forEach { screw(it, u * 0.012f) }
}

/** Exposed woofer: rubber surround, paper cone pumping on the beat, chrome dust cap. */
private fun DrawScope.drawWoofer(beat: Float, energy: Float) {
    val c = center
    val r = size.minDimension / 2 * 0.98f
    val k = 1f + beat * 0.06f
    // rubber surround (half-roll)
    drawCircle(Brush.radialGradient(listOf(Color(0xFF2A2B2F), Color(0xFF111214), Color(0xFF3A3B40), Color(0xFF0E0F11)), c, r), r, c)
    // cone
    val cr = r * 0.82f * k
    drawCircle(Brush.radialGradient(listOf(Color(0xFF3A3C42), Color(0xFF1C1D21), Color(0xFF2A2C31)), c + Offset(0f, -cr * 0.1f), cr), cr, c)
    drawCircle(Textures.grainBrush, cr, c, alpha = 0.5f, blendMode = BlendMode.Overlay)
    for (i in 0 until 24) rotate(i * 15f, c) { drawLine(Color.White.copy(alpha = 0.025f), c + Offset(0f, -cr * 0.3f), c + Offset(0f, -cr), 1.5f) }
    drawCircle(Color.White.copy(alpha = 0.06f + beat * 0.06f), cr, c, style = Stroke(r * 0.02f))
    // dust cap
    val dr = r * 0.28f * k
    dropShadow(circlePath(c, dr), blur = dr * 0.3f, dy = dr * 0.15f)
    drawCircle(Brush.radialGradient(listOf(Color.White, Color(0xFFB9BEC5), Color(0xFF5E636B)), c + Offset(-dr * 0.3f, -dr * 0.35f), dr * 1.3f), dr, c)
    if (energy > 0f) drawCircle(Color.White.copy(alpha = beat * 0.12f), r, c)
}

/** Vacuum-fluorescent display: dot-matrix title + 16-band analyzer + tuner readout. */
fun DrawScope.drawVfd(np: NowPlaying, pos: Long, clock: MusicClock?, timeMs: Long, phase: Float? = null, compact: Boolean = false) {
    drawRect(Color(0xFF040708))
    drawRect(Brush.verticalGradient(listOf(Color(0xFF0B1A1C), Color(0xFF030506))))
    val px = size.height / 30f
    val ghost = Vfd.copy(alpha = 0.05f)
    with(PixelFont) {
        val title = PixelFont.clean(if (np.hasTrack) "${np.title} * ${np.artist}".uppercase() else "TUNE IN * PLAY SOMETHING").plus("     ")
        val tw = PixelFont.width(title, px)
        val off = if (phase != null && tw > size.width * 0.96f) phase * (tw + size.width * 0.3f) else marquee(timeMs, tw, size.width * 0.96f, px * 18)
        clipRect(size.width * 0.02f, 0f, size.width * 0.98f, px * 9) {
            drawPixelText(title, Offset(size.width * 0.02f - off, px * 1.2f), px, Vfd)
            if (off > 0f) drawPixelText(title, Offset(size.width * 0.02f - off + tw + size.width * 0.3f, px * 1.2f), px, Vfd)
        }
        // status row: state on the left, play modes in the middle, time on the right.
        // The small widget display uses short labels so the three never collide; the app keeps full ones.
        val t = "%d:%02d".format(pos / 60000, (pos / 1000) % 60)
        val narrow = compact
        val sp = px * 0.7f
        val y = size.height - px * 6.5f
        val state = if (narrow) (if (np.isPlaying) ">" else "||") else (if (np.isPlaying) "TAPE >" else "TAPE ||")
        val modes = listOfNotNull(
            if (np.shuffle) (if (narrow) "S" else "SHUF") else null,
            when (np.repeat) { com.retrodeck.app.media.Repeat.One -> if (narrow) "R1" else "RPT1"; com.retrodeck.app.media.Repeat.All -> if (narrow) "R" else "RPT"; else -> null },
        ).joinToString(" ")
        val left = size.width * 0.02f
        val right = size.width * 0.98f
        val tW = PixelFont.width(t, sp)
        val sW = PixelFont.width(state, sp)
        drawPixelText(state, Offset(left, y), sp, Vfd)
        drawPixelText(t, Offset(right - tW, y), sp, Vfd)
        val mW0 = if (modes.isNotEmpty()) PixelFont.width(modes, sp) else 0f
        if (!narrow) {
            // printed legend: the display opens your music
            val legend = "MY MUSIC"
            val ls = sp * 0.6f
            val lW = PixelFont.width(legend, ls)
            val free0 = left + sW + sp * 2 + (if (mW0 > 0f) mW0 + sp * 2 else 0f)
            val free1 = right - tW - sp * 2
            if (free1 - free0 >= lW) drawPixelText(legend, Offset((free0 + free1) / 2 - lW / 2, y + (sp - ls) * 3.5f), ls, Vfd.copy(alpha = 0.6f))
            if (mW0 > 0f) drawPixelText(modes, Offset(left + sW + sp * 3, y), sp, Color(0xFFFFB13B))
        } else if (modes.isNotEmpty()) {
            val mW = mW0
            // centered in the free space between the state and the time
            val free0 = left + sW + sp * 3
            val free1 = right - tW - sp * 3
            if (free1 - free0 >= mW) drawPixelText(modes, Offset((free0 + free1) / 2 - mW / 2, y), sp, Color(0xFFFFB13B))
        }
    }
    // analyzer
    val bands = 16
    val segs = 10
    val area = Rect(size.width * 0.02f, px * 10.5f, size.width * 0.98f, size.height - px * 8f)
    val bw = area.width / bands
    val sh = area.height / segs
    for (b in 0 until bands) {
        val lvl = ((clock?.level(b, bands) ?: if (np.isPlaying) 0.5f else 0.05f) * segs).toInt()
        for (s in 0 until segs) {
            val col = if (s >= 8) Color(0xFFFF5A6E) else Vfd
            val tl = Offset(area.left + b * bw + bw * 0.14f, area.bottom - (s + 1) * sh + sh * 0.18f)
            val sz = Size(bw * 0.72f, sh * 0.64f)
            if (s < lvl) {
                drawRect(col.copy(alpha = 0.22f), tl - Offset(sz.width * 0.15f, sz.height * 0.25f), Size(sz.width * 1.3f, sz.height * 1.5f))
                drawRect(col, tl, sz)
            } else drawRect(ghost, tl, sz)
        }
    }
    // VFD mesh grid + glass
    var x = 0f
    while (x < size.width) { drawLine(Color.Black.copy(alpha = 0.25f), Offset(x, 0f), Offset(x, size.height), 1f); x += px * 0.5f }
    glassGlare(rrect(Rect(Offset.Zero, size), 0f), 1.2f)
}

// ------------------------------------------------------------------ widget: mini boombox

/** Center and radius of widget speaker [i] (0 = left, 1 = right). */
private fun sbWidgetSpeaker(w: Float, h: Float, i: Int): Pair<Offset, Float> {
    val spR = min(h * 0.34f, w * 0.12f)
    return (if (i == 0) Offset(h * 0.07f + spR, h / 2) else Offset(w - h * 0.07f - spR, h / 2)) to spR
}

/** Speaker centres and radius. Squarish cells put the display across the top and the speakers either side of the keys. */
private fun sbSpeakers(w: Float, h: Float): Pair<List<Offset>, Float> =
    if (w / h < 1.5f) {
        val r = min(h * 0.14f, w * 0.16f)
        val inset = h * 0.1f + r
        listOf(Offset(inset, h * 0.8f), Offset(w - inset, h * 0.8f)) to r
    } else {
        val r = min(h * 0.34f, w * 0.12f)
        listOf(Offset(h * 0.07f + r, h / 2), Offset(w - h * 0.07f - r, h / 2)) to r
    }

private fun sbWidgetGeo(w: Float, h: Float): WidgetGeometry {
    val (sp, spR) = sbSpeakers(w, h)
    if (w / h < 1.5f) {
        val m = h * 0.07f
        val display = Rect(m + h * 0.03f, m + h * 0.03f, w - m - h * 0.03f, h * 0.39f)
        val cl = display.left
        val cr = display.right
        val kw = (cr - cl - 8f) / 3
        return WidgetGeometry(display, List(3) { i -> Rect(cl + i * (kw + 4f), h * 0.45f, cl + i * (kw + 4f) + kw, h * 0.62f) })
    }
    val cl = spR * 2 + h * 0.14f
    val cr = w - spR * 2 - h * 0.14f
    val display = Rect(cl, h * 0.1f, cr, h * 0.52f)
    val kw = (cr - cl - 8f) / 3
    val keys = List(3) { i -> Rect(cl + i * (kw + 4f), h * 0.62f, cl + i * (kw + 4f) + kw, h * 0.9f) }
    return WidgetGeometry(display, keys)
}

private fun DrawScope.drawSbWidget(f: WidgetFrame) {
    val body = SbVariants.pick(f.variant, f.custom)
    val shell = rrect(Rect(Offset.Zero, size), size.height * 0.12f)
    plastic(shell, body, light = 0.1f, grain = 0.8f)
    drawPath(shell, Brush.linearGradient(listOf(ChromeHi, Color(0xFF6E747C), ChromeHi), Offset.Zero, Offset(size.width, size.height)), style = Stroke(4f))
    val (speakers, spR) = sbSpeakers(size.width, size.height)
    speakers.forEach { c ->
        drawCircle(Brush.sweepGradient(listOf(ChromeHi, Color(0xFF6E747C), Color.White, Color(0xFF6E747C), ChromeHi), c), spR * 1.06f, c)
        translate(c.x - spR, c.y - spR) { drawIntoLcd(Size(spR * 2, spR * 2)) { val k = f.clock(); drawWoofer(k.beat(), k.energy) } }
    }
    val d = f.geo.screen
    recess(rrect(d.inflate(3f), 4f), Color.Black, 3f)
    translate(d.left, d.top) { drawIntoLcd(d.size) { drawVfd(f.np, f.np.livePosition(), f.clock(), f.timeMs, f.phase, compact = true) } }
    val glyphs = listOf("◀◀", if (f.np.isPlaying) "❚❚" else "▶", "▶▶")
    f.geo.buttons.forEachIndexed { i, k ->
        pianoKey(k, if (i == 1) Red else ChromeHi, false, k.height * 0.16f, latched = i == 1 && f.np.isPlaying)
        text(glyphs[i], k.center.x, k.center.y + k.height * 0.05f, k.height * 0.36f, if (i == 1) Color.White else Color(0xFF1B1C1F), Faces.sansBlack, Align.Center)
    }
}
