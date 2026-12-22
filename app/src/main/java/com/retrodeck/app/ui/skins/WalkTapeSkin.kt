package com.retrodeck.app.ui.skins

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import com.retrodeck.app.media.NowPlaying
import com.retrodeck.app.ui.render.Align
import com.retrodeck.app.ui.render.Faces
import com.retrodeck.app.ui.render.KeyControl
import com.retrodeck.app.ui.render.RubberKey
import com.retrodeck.app.ui.render.SlideSelector
import com.retrodeck.app.ui.render.Textures
import com.retrodeck.app.ui.render.bevel
import com.retrodeck.app.ui.render.brushedMetal
import com.retrodeck.app.ui.render.darken
import com.retrodeck.app.ui.render.lighten
import com.retrodeck.app.ui.render.dropShadow
import com.retrodeck.app.ui.render.glassGlare
import com.retrodeck.app.ui.render.innerShadow
import com.retrodeck.app.ui.render.pianoKey
import com.retrodeck.app.ui.render.rrect
import com.retrodeck.app.ui.render.screw
import com.retrodeck.app.ui.render.text
import com.retrodeck.app.ui.render.tick
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

private val WtVariants = listOf(Variant("Cobalt", Color(0xFF2F5CA8)), Variant("Crimson", Color(0xFFA8302F)), Variant("Silver", Color(0xFFB4B9C1)), Variant("Gold", Color(0xFFB8913F)))
private val Chrome = Color(0xFFDDE1E6)
private val Orange = Color(0xFFFF7A1A)

private class WtLayout(
    val door: Rect, val tape: Rect, val logo: Offset, val counter: Rect, val keys: List<Rect>, val wheel: Rect,
    val jack: Offset, val u: Float, val screws: List<Offset>, val landscape: Boolean,
    val open: Rect, val shuffle: Rect, val repeat: Rect,
)

private fun wtLayout(s: DeviceScope, form: Form): WtLayout {
    val w = s.w
    val h = s.h
    if (form is Form.Landscape) {
        val th = h * 0.6f
        val tw = th * 1.58f
        val left = max(s.safeLeft, 0f) + w * 0.06f
        val tape = Rect(left + th * 0.08f, h * 0.26f, left + th * 0.08f + tw, h * 0.26f + th)
        val door = tape.inflate(th * 0.07f)
        val kx = door.right + w * 0.05f
        val kw = (w - s.safeRight - w * 0.12f - kx)
        val kh = h * 0.13f
        val keys = List(4) { i -> Rect(kx, h * 0.08f + i * (kh + h * 0.03f), kx + kw, h * 0.08f + i * (kh + h * 0.03f) + kh) }
        val sw = (kw - w * 0.02f) / 2
        val shuffle = Rect(kx, h * 0.73f, kx + sw, h * 0.82f)
        val repeat = Rect(kx + sw + w * 0.02f, h * 0.73f, kx + kw, h * 0.82f)
        val wheel = Rect(w - s.safeRight - w * 0.08f, h * 0.2f, w - s.safeRight - w * 0.02f, h * 0.8f)
        val counter = Rect(door.right - h * 0.24f, h * 0.06f, door.right, h * 0.15f)
        return WtLayout(
            door, tape, Offset(door.left, h * 0.12f), counter, keys, wheel,
            Offset(door.center.x, h * 0.96f), h, listOf(Offset(w * 0.02f, h * 0.05f), Offset(w * 0.02f, h * 0.95f)), true,
            open = Rect(kx + kw * 0.25f, h * 0.855f, kx + kw * 0.75f, h * 0.975f), shuffle = shuffle, repeat = repeat,
        )
    }
    val tabletop = form as? Form.Tabletop
    val top = max(s.safeTop, 0f) + w * 0.26f
    var tw = w * 0.80f
    var th = tw / 1.58f
    if (tabletop != null && top + th * 1.2f > tabletop.hingeTop) { th = (tabletop.hingeTop - top) / 1.2f; tw = th * 1.58f }
    val tape = Rect(w / 2 - tw / 2, top, w / 2 + tw / 2, top + th)
    val door = tape.inflate(tw * 0.045f)
    val rowTop = door.bottom + w * 0.06f
    val keysTop = tabletop?.hingeBottom?.plus(w * 0.1f) ?: (door.bottom + (h - door.bottom) * 0.36f)
    val kh = min(w * 0.36f, (h - keysTop) * 0.42f)
    val gap = w * 0.025f
    val kw = (w * 0.80f - gap * 3) / 4
    val keys = List(4) { i -> Rect(w * 0.08f + i * (kw + gap), keysTop, w * 0.08f + i * (kw + gap) + kw, keysTop + kh) }
    val wheel = Rect(w * 0.88f, rowTop, w * 0.97f, rowTop + min(kh * 0.95f, keysTop - rowTop - w * 0.04f).coerceAtLeast(w * 0.2f))
    val rowH = w * 0.1f
    return WtLayout(
        door, tape, Offset(door.left, top - w * 0.15f), Rect(w * 0.08f, rowTop, w * 0.27f, rowTop + w * 0.09f), keys, wheel,
        Offset(w / 2, h - max(s.safeBottom, 0f) - w * 0.08f), w,
        listOf(Offset(w * 0.035f, max(s.safeTop, 0f) + w * 0.035f), Offset(w * 0.965f, max(s.safeTop, 0f) + w * 0.035f), Offset(w * 0.04f, h - w * 0.05f), Offset(w * 0.96f, h - w * 0.05f)), false,
        open = Rect(w * 0.70f, top - w * 0.2f, w * 0.92f, top - w * 0.1f),
        shuffle = Rect(w * 0.32f, rowTop, w * 0.55f, rowTop + rowH),
        repeat = Rect(w * 0.59f, rowTop, w * 0.84f, rowTop + rowH),
    )
}

val WalkTapeSkin = Skin(
    id = "walktape",
    name = "Walk-Tape 84",
    inspiredBy = "Portable cassette player",
    era = "80s",
    variants = WtVariants,
    device = { env -> WalkTapeDevice(env) },
    widgetLayout = { w, h -> wtWidgetGeo(w, h) },
    widget = { f -> drawWtWidget(f) },
    tipLook = TipLooks.WalkTape,
    tips = listOf(
        "Tap the tape counter to pick songs from your phone.",
        "REW / FF skip songs. PLAY stays pressed while playing; STOP pauses.",
        "Slide SHUFFLE and REPEAT to change play mode. Roll the VOL wheel for volume.",
        "OPEN · SKINS opens the theme menu.",
        "Tap the cover printed on the cassette label to see the original image.",
    ),
    widgetAnim = WidgetAnim({ g, _, _ -> g.screen.inflate(g.screen.height * 0.07f) }, frames = 8, dt = 0.1f),
)

@Composable
private fun WalkTapeDevice(env: SkinEnv) {
    val np = env.np
    val body = WtVariants.pick(env.variant, env.custom)
    val pos by rememberLivePositionState(np)
    val clock = rememberMusicClock(np.isPlaying, spinUpSeconds = 0.3f)
    val swap = rememberTapeSwap(np)
    DeviceBox {
        val L = remember(w, h, env.form, safeTop, safeBottom) { wtLayout(this, env.form) }
        Canvas(Modifier.at(Rect(0f, 0f, w, h))) { drawWtShell(L, body) }
        // cassette + door glass (animated)
        Canvas(Modifier.at(L.door)) {
            val local = Rect(L.tape.left - L.door.left, L.tape.top - L.door.top, L.tape.right - L.door.left, L.tape.bottom - L.door.top)
            drawDoor(local, np, if (np.durationMs > 0) pos.toFloat() / np.durationMs else 0f, clock.t, env.rawArt, swap)
        }
        Canvas(Modifier.at(L.counter)) { drawCounter((pos / 1000) % 1000, (pos % 1000) / 1000f) }
        val labels = listOf("◀◀" to "REW", "▶" to "PLAY", "▶▶" to "FF", "■" to "STOP")
        ArtTapZone(env, SpotShape.RoundRect(0.08f)) { cassetteArtRect(L.tape) }
        LibraryTapZone(env, L.counter, caption = Rect(L.counter.left, L.counter.bottom, L.counter.left + L.u * 0.22f, L.counter.bottom + L.u * 0.05f))
        KeyControl({ env.actions.previous() }, Modifier.at(L.keys[0]), Chrome, labels[0].first, caption = labels[0].second)
        KeyControl({ env.actions.playPause() }, Modifier.at(L.keys[1]), Orange, labels[1].first, latched = np.isPlaying, caption = labels[1].second)
        KeyControl({ env.actions.next() }, Modifier.at(L.keys[2]), Chrome, labels[2].first, caption = labels[2].second)
        KeyControl({ env.actions.stop() }, Modifier.at(L.keys[3]), Chrome, labels[3].first, caption = labels[3].second)
        ThumbWheel(Modifier.at(L.wheel), body) { dir -> if (dir > 0) env.actions.volumeUp() else env.actions.volumeDown() }
        RubberKey({ env.actions.openMenu() }, Modifier.at(L.open), Chrome, "OPEN · SKINS", Chrome, icon = { c, s, col -> ejectIcon(c, s, col) })
        MenuAnchor(env, L.open, SpotShape.RoundRect(0.24f))
        SlideSelector(if (np.shuffle) 1 else 0, listOf("OFF", "SHUF"), { env.actions.toggleShuffle() }, Modifier.at(L.shuffle), Color(0xFF111114), Chrome, Chrome)
        SlideSelector(np.repeat.ordinal, listOf("OFF", "ALL", "ONE"), { env.actions.cycleRepeat() }, Modifier.at(L.repeat), Color(0xFF111114), Chrome, Chrome)
    }
}

private fun DrawScope.drawWtShell(L: WtLayout, body: Color) {
    val u = L.u
    brushedMetal(rrect(Rect(Offset.Zero, size), 0f), body, 0.65f)
    // engraved logo + specs
    text("WALK-TAPE", L.logo.x, L.logo.y, u * (if (L.landscape) 0.09f else 0.075f), Chrome, Faces.sansBlackItalic, spacing = 0.12f, emboss = 1.5f)
    text("STEREO CASSETTE PLAYER · AUTO REVERSE", L.logo.x, L.logo.y + u * 0.042f, u * 0.024f, Chrome.copy(alpha = 0.8f), Faces.sansBold, spacing = 0.12f)
    // door frame: chrome bezel with a shadow onto the body
    val frame = rrect(L.door.inflate(u * 0.012f), u * 0.025f)
    dropShadow(frame, Color.Black.copy(alpha = 0.5f), blur = u * 0.02f, dy = u * 0.012f)
    drawPath(frame, Brush.linearGradient(listOf(Color.White, Chrome, Color(0xFF8A9099), Chrome, Color.White), L.door.topLeft, L.door.bottomRight))
    drawPath(frame, Textures.brushedBrush, alpha = 0.5f, blendMode = BlendMode.Overlay)
    // counter window
    val cw = rrect(L.counter.inflate(u * 0.008f), u * 0.01f)
    drawPath(cw, Color(0xFF111114))
    innerShadow(cw, Color.Black, blur = u * 0.01f, dy = u * 0.006f)
    text("♫ MY MUSIC", L.counter.left, L.counter.bottom + u * 0.035f, u * 0.022f, Chrome.copy(alpha = 0.85f), Faces.sansBold, spacing = 0.15f)
    // key bed: recessed channel the keys sit in
    val kb = Rect(L.keys.first().left, L.keys.first().top, L.keys.last().right, L.keys.last().bottom).inflate(u * 0.018f)
    val bed = rrect(kb, u * 0.02f)
    drawPath(bed, body.darken(0.55f))
    innerShadow(bed, Color.Black.copy(alpha = 0.8f), blur = u * 0.02f, dy = u * 0.012f)
    // thumbwheel slot
    val slot = rrect(L.wheel.inflate(u * 0.006f), u * 0.015f)
    drawPath(slot, Color(0xFF0E0E10))
    innerShadow(slot, Color.Black, blur = u * 0.01f, dy = u * 0.005f)
    text("VOL", L.wheel.center.x, L.wheel.top - u * 0.015f, u * 0.026f, Chrome, Faces.sansBold, Align.Center)
    // captions for the mode switches
    text("SHUFFLE", L.shuffle.center.x, L.shuffle.top - u * 0.012f, u * 0.022f, Chrome, Faces.sansBold, Align.Center, spacing = 0.15f)
    text("REPEAT", L.repeat.center.x, L.repeat.top - u * 0.012f, u * 0.022f, Chrome, Faces.sansBold, Align.Center, spacing = 0.15f)
    drawCircle(Color(0xFF0A0A0C), u * 0.025f, L.jack)
    drawCircle(Brush.radialGradient(listOf(Color(0xFFE8C66A), Color(0xFF9B7A2A)), L.jack, u * 0.04f), u * 0.04f, L.jack, style = Stroke(u * 0.012f))
    text("Φ PHONES", L.jack.x, L.jack.y + u * 0.075f, u * 0.024f, Chrome, Faces.sansBold, Align.Center, spacing = 0.15f)
    L.screws.forEach { screw(it, u * 0.018f) }
}

/** The cassette seen through the smoked door window. [t] is music time (reels), [progress] moves tape between reels. */
fun DrawScope.drawDoor(tape: Rect, np: NowPlaying, progress: Float, t: Float, raw: Boolean = false, swap: TapeSwap? = null) {
    // inside of the deck
    drawRect(Color(0xFF141416))
    if (swap != null) swap.draw(this, Rect(Offset.Zero, size)) { n -> drawCassette(tape, n, if (n === np) progress else 0.9f, t, raw) }
    else drawCassette(tape, np, progress, t, raw)
    // smoked window tint + reflections
    drawRect(Color(0xFF1A2130).copy(alpha = 0.28f))
    glassGlare(rrect(Rect(Offset.Zero, size), 0f), 1.4f)
    innerShadow(rrect(Rect(Offset.Zero, size), 0f), Color.Black.copy(alpha = 0.7f), blur = size.minDimension * 0.04f, dy = size.minDimension * 0.02f)
}

/** Where the cover is printed on a cassette drawn in [r] (shared with the tap-to-toggle zone). */
fun cassetteArtRect(r: Rect): Rect {
    val w = r.width
    val label = Rect(r.left + w * 0.055f, r.top + r.height * 0.06f, r.left + w * 0.945f, r.top + r.height * 0.66f)
    val artSide = label.height * 0.58f
    return Rect(label.right - w * 0.03f - artSide, label.top + label.height * 0.03f, label.right - w * 0.03f, label.top + label.height * 0.03f + artSide)
}

fun DrawScope.drawCassette(r: Rect, np: NowPlaying, progress: Float, t: Float, raw: Boolean = false) {
    val w = r.width
    val h = r.height
    fun p(x: Float, y: Float) = Offset(r.left + w * x, r.top + h * y)
    val st = TapeStyles.of(np)
    val shell = rrect(r, w * 0.03f)
    dropShadow(shell, Color.Black.copy(alpha = 0.7f), blur = w * 0.02f, dy = w * 0.01f)
    drawPath(shell, Brush.verticalGradient(listOf(st.shellTop, st.shellMid, st.shellBottom), r.top, r.bottom))
    drawPath(shell, Textures.grainBrush, alpha = 0.4f, blendMode = BlendMode.Overlay)
    // label
    val label = Rect(p(0.055f, 0.06f), p(0.945f, 0.66f))
    val lp = rrect(label, w * 0.015f)
    drawPath(lp, st.paper)
    drawPath(lp, Textures.fibreBrush, alpha = 0.25f, blendMode = BlendMode.Overlay)
    drawTapePattern(st, label)
    drawRect(st.stripeA, Offset(label.left, label.top + label.height * 0.62f), Size(label.width, label.height * 0.07f))
    drawRect(st.stripeB, Offset(label.left, label.top + label.height * 0.69f), Size(label.width, label.height * 0.05f))
    for (i in 0..1) {
        val ly = label.top + label.height * (0.30f + i * 0.2f)
        drawLine(st.rule, Offset(label.left + w * 0.05f, ly), Offset(label.right - w * 0.05f, ly), 1.3f)
    }
    // the album cover, printed onto the paper label (ink multiplied into the paper, a little faded)
    val art = np.art?.asImageBitmap()
    val artRect = cassetteArtRect(r)
    if (raw) {
        // the original cover, as a glossy photo sticker
        if (art != null) drawArtStyled(art, artRect) else drawArt(null, artRect, np.album.ifBlank { np.title })
        drawRect(Brush.linearGradient(listOf(Color.White.copy(alpha = 0.25f), Color.Transparent), artRect.topLeft, artRect.center), artRect.topLeft, artRect.size)
    } else if (art != null) {
        drawArtStyled(art, artRect, alpha = 0.92f, filter = desaturate(0.25f), blend = BlendMode.Multiply)
        drawRect(Textures.fibreBrush, artRect.topLeft, artRect.size, alpha = 0.35f, blendMode = BlendMode.Overlay)
        drawRect(Color(0xFF2B2B2B).copy(alpha = 0.35f), artRect.topLeft, artRect.size, style = Stroke(1f))
    } else {
        val ink = Color(0xFF2B2B2B).copy(alpha = 0.45f)
        drawRect(ink, artRect.topLeft, artRect.size, style = Stroke(1f))
        val c = artRect.center
        val rad = artRect.minDimension * 0.34f
        drawCircle(ink, rad, c, style = Stroke(1.3f))
        drawCircle(ink, rad * 0.58f, c, style = Stroke(0.9f))
        drawCircle(ink, rad * 0.2f, c)
    }
    val textRight = artRect.left - w * 0.02f
    text("A", label.left + w * 0.025f, label.top + label.height * 0.25f, h * 0.11f, st.ink, Faces.sansBlack)
    text("C-90", artRect.right, artRect.bottom + label.height * 0.12f, h * 0.06f, st.ink, Faces.sansBlack, Align.Right)
    val pen = st.pen
    val tMax = textRight - (label.left + w * 0.09f)
    text(if (np.hasTrack) np.title else "Mixtape Vol. 1", label.left + w * 0.09f, label.top + label.height * 0.28f, h * 0.12f, pen, Faces.cursive, maxWidth = tMax)
    text(if (np.hasTrack) np.artist else "play something", label.left + w * 0.09f, label.top + label.height * 0.48f, h * 0.085f, pen.copy(alpha = 0.85f), Faces.cursive, maxWidth = tMax)
    // window in the label showing reels
    val win = Rect(p(0.22f, 0.42f), p(0.78f, 0.62f))
    val winP = rrect(win, win.height / 2)
    drawPath(winP, Color(0xFF0D0D10))
    val lc = p(0.31f, 0.52f)
    val rc = p(0.69f, 0.52f)
    val hub = h * 0.085f
    val maxPack = h * 0.3f
    fun pack(f: Float) = sqrt(hub * hub + (maxPack * maxPack - hub * hub) * f)
    val lr = pack(1f - progress)
    val rr = pack(progress)
    clipPath(winP) {
        listOf(lc to lr, rc to rr).forEach { (c, rad) ->
            drawCircle(Brush.radialGradient(listOf(Color(0xFF5A3A26), Color(0xFF3C2416), Color(0xFF2A190F)), c, rad), rad, c)
            for (k in 1..6) drawCircle(Color.Black.copy(alpha = 0.12f), hub + (rad - hub) * k / 7f, c, style = Stroke(0.8f))
            drawCircle(Color.White.copy(alpha = 0.08f), rad * 0.94f, c, style = Stroke(rad * 0.06f))
        }
    }
    drawHub(lc, hub, t * 300f * (hub / lr) * 2.2f)
    drawHub(rc, hub, t * 300f * (hub / rr) * 2.2f)
    // lower trapezoid with capstan holes
    val trap = androidx.compose.ui.graphics.Path().apply {
        val a = p(0.2f, 0.78f); moveTo(a.x, a.y)
        p(0.8f, 0.78f).let { lineTo(it.x, it.y) }
        p(0.86f, 1f).let { lineTo(it.x, it.y) }
        p(0.14f, 1f).let { lineTo(it.x, it.y) }
        close()
    }
    drawPath(trap, Color(0xFF2C2C31))
    bevel(trap, 1.5f, 0.2f, 0.4f)
    listOf(0.3f, 0.5f, 0.7f).forEach { x -> drawCircle(Color.Black, h * 0.025f, p(x, 0.9f)) }
    // tape across the head opening
    drawLine(Color(0xFF3B2416), p(0.17f, 0.97f), p(0.83f, 0.97f), h * 0.012f)
    // shell screws
    listOf(p(0.035f, 0.08f), p(0.965f, 0.08f), p(0.035f, 0.92f), p(0.965f, 0.92f), p(0.5f, 0.86f)).forEach { screw(it, h * 0.022f) }
}

private fun DrawScope.drawHub(c: Offset, r: Float, deg: Float) {
    drawCircle(Brush.radialGradient(listOf(Color.White, Color(0xFFD8D8D8)), c, r), r, c)
    rotate(deg, c) {
        for (i in 0 until 6) rotate(i * 60f, c) {
            drawRect(Color(0xFF2A2A2E), Offset(c.x - r * 0.11f, c.y - r * 0.98f), Size(r * 0.22f, r * 0.3f))
        }
    }
    drawCircle(Color(0xFFBDBDBD), r * 0.45f, c, style = Stroke(r * 0.1f))
}

/** Three-digit mechanical counter; the last wheel rolls continuously. */
private fun DrawScope.drawCounter(value: Long, frac: Float) {
    val digits = "%03d".format(value)
    val dw = size.width / 3
    for (i in 0..2) {
        val x = i * dw
        clipRect(x + 2f, 0f, x + dw - 2f, size.height) {
            drawRect(Brush.verticalGradient(listOf(Color(0xFF9A9A9A), Color.White, Color(0xFF9A9A9A))), Offset(x + 2f, 0f), Size(dw - 4f, size.height))
            val d = digits[i].digitToInt()
            val roll = if (i == 2) frac else 0f
            val ts = size.height * 0.72f
            text("$d", x + dw / 2, size.height * 0.78f - roll * size.height, ts, Color(0xFF151515), Faces.mono, Align.Center)
            text("${(d + 1) % 10}", x + dw / 2, size.height * 1.78f - roll * size.height, ts, Color(0xFF151515), Faces.mono, Align.Center)
        }
    }
}

/** Edge-mounted knurled thumbwheel; drag up/down for volume. */
@Composable
private fun ThumbWheel(modifier: Modifier, body: Color, onStep: (Int) -> Unit) {
    val view = LocalView.current
    var offset by remember { mutableFloatStateOf(0f) }
    Box(
        modifier
            .pointerInput(Unit) {
                var acc = 0f
                detectVerticalDragGestures { ch, dy ->
                    ch.consume()
                    offset += dy
                    acc += dy
                    val step = size.height / 8f
                    while (acc <= -step) { acc += step; onStep(1); view.tick() }
                    while (acc >= step) { acc -= step; onStep(-1); view.tick() }
                }
            }
            .drawBehind {
                val r = rrect(Rect(Offset.Zero, size).deflate(2f), size.width * 0.35f)
                clipPath(r) {
                    drawRect(Brush.horizontalGradient(listOf(Color(0xFF3A3A40), Color(0xFFBFC3C9), Color(0xFF3A3A40))))
                    val pitch = size.width * 0.32f
                    var y = (offset % pitch) - pitch
                    while (y < size.height + pitch) {
                        // ridges compress toward the top and bottom (cylinder)
                        val ny = (y / size.height).coerceIn(0f, 1f)
                        val shade = 1f - kotlin.math.abs(ny - 0.5f) * 1.6f
                        drawLine(Color.Black.copy(alpha = 0.45f * shade.coerceAtLeast(0.1f)), Offset(0f, y), Offset(size.width, y), 2.5f)
                        drawLine(Color.White.copy(alpha = 0.35f * shade.coerceAtLeast(0f)), Offset(0f, y + 2.5f), Offset(size.width, y + 2.5f), 1.2f)
                        y += pitch
                    }
                }
                drawPath(r, body.copy(alpha = 0.15f))
            },
    )
}

// ------------------------------------------------------------------ widget: mini cassette player

/** Squarish cells stack the deck (cassette, counter, a row of keys); wider ones sit the keys beside the cassette. */
private fun wtStacked(w: Float, h: Float) = w / h < 1.6f

private fun wtWidgetGeo(w: Float, h: Float): WidgetGeometry {
    if (wtStacked(w, h)) {
        val m = min(w, h) * 0.07f
        val kh = h * 0.2f
        var tw = w - 2 * m
        var th = tw / 1.58f
        if (th > h * 0.5f) { th = h * 0.5f; tw = th * 1.58f }
        val tl = (w - tw) / 2
        val tape = Rect(tl, m + th * 0.07f, tl + tw, m + th * 0.07f + th)
        val gap = m * 0.5f
        val kw = (w - 2 * m - 2 * gap) / 3
        val ky = h - m - kh
        val keys = List(3) { i -> Rect(m + i * (kw + gap), ky, m + i * (kw + gap) + kw, ky + kh) }
        return WidgetGeometry(tape, keys)
    }
    val th = h * 0.62f
    val tw = min(th * 1.58f, w * 0.6f)
    val kw = min(w - tw - h * 0.34f, h * 0.85f)
    // keep the cassette + keys group centred on very wide cells instead of stretching the keys
    val ox = maxOf(0f, (w - (h * 0.12f + tw + h * 0.12f + kw + h * 0.1f)) / 2)
    // cassette sits high so the counter + tape-progress strip fits under the door
    val tape = Rect(ox + h * 0.12f, h * 0.08f, ox + h * 0.12f + tw, h * 0.08f + tw / 1.58f)
    val kx = tape.right + h * 0.12f
    val kh = (h * 0.78f) / 3.3f
    // the first key's top lines up with the top of the cassette door
    val doorTop = tape.top - tape.height * 0.07f
    val keys = List(3) { i -> Rect(kx, doorTop + i * kh * 1.13f, kx + kw, doorTop + i * kh * 1.13f + kh) }
    return WidgetGeometry(tape, keys)
}

private fun DrawScope.drawWtWidget(f: WidgetFrame) {
    val body = WtVariants.pick(f.variant, f.custom)
    val shell = rrect(Rect(Offset.Zero, size), size.height * 0.1f)
    brushedMetal(shell, body, 0.65f)
    drawPath(shell, Brush.linearGradient(listOf(Color.White.copy(alpha = 0.6f), Color.Transparent, Color.Black.copy(alpha = 0.4f)), Offset.Zero, Offset(size.width, size.height)), style = Stroke(3f))
    val tape = f.geo.screen
    val door = tape.inflate(tape.height * 0.07f)
    drawPath(rrect(door.inflate(3f), 6f), Brush.linearGradient(listOf(Color.White, Chrome, Color(0xFF8A9099)), door.topLeft, door.bottomRight))
    translate(door.left, door.top) {
        drawIntoLcd(door.size) {
            drawDoor(Rect(tape.left - door.left, tape.top - door.top, tape.right - door.left, tape.bottom - door.top), f.np, f.np.progress(), f.t, f.rawArt)
        }
    }
    val kb = Rect(f.geo.buttons.first().left, f.geo.buttons.first().top, f.geo.buttons.last().right, f.geo.buttons.last().bottom).inflate(4f)
    drawPath(rrect(kb, 6f), body.darken(0.55f))
    val glyphs = listOf("◀◀", if (f.np.isPlaying) "❚❚" else "▶", "▶▶")
    f.geo.buttons.forEachIndexed { i, k ->
        pianoKey(k, if (i == 1) Orange else Chrome, false, k.height * 0.16f, latched = i == 1 && f.np.isPlaying)
        text(glyphs[i], k.center.x, k.center.y + k.height * 0.08f, k.height * 0.36f, Color(0xFF1C2230), Faces.sansBlack, Align.Center)
    }
    // counter + tape progress under the door
    val stacked = wtStacked(size.width, size.height)
    val pr = if (stacked) Rect(door.left, door.bottom + size.height * 0.02f, door.right, kb.top - size.height * 0.02f)
    else Rect(door.left, door.bottom + size.height * 0.05f, door.right, size.height - size.height * 0.05f)
    if (f.np.hasTrack && pr.height > 4f) {
        val pos = f.np.livePosition()
        // sized by the strip's width too, so the times never run into the progress groove
        val ts = min(pr.height * 0.62f, pr.width * 0.085f)
        val base = pr.center.y + ts * 0.36f
        val left = formatTime(pos)
        val right = formatTime(f.np.durationMs)
        text(left, pr.left, base, ts, Chrome, Faces.mono)
        text(right, pr.right, base, ts, Chrome, Faces.mono, Align.Right)
        val gp = ts * 0.6f
        val bl = pr.left + com.retrodeck.app.ui.render.measureText("00:00", ts, Faces.mono) + gp
        val br = pr.right - com.retrodeck.app.ui.render.measureText("00:00", ts, Faces.mono) - gp
        val gh = min(pr.height, ts)
        if (br - bl > gh) {
        val cy = pr.center.y
        val groove = rrect(Rect(bl, cy - gh * 0.28f, br, cy + gh * 0.28f), gh * 0.28f)
        drawPath(groove, Color(0xFF0E0E10))
        innerShadow(groove, blur = 3f, dy = 2f)
        val fw = (br - bl) * f.np.progress()
        if (fw > 1f) drawPath(rrect(Rect(bl, cy - gh * 0.28f, bl + fw, cy + gh * 0.22f), gh * 0.22f),
            Brush.verticalGradient(listOf(Orange.lighten(0.3f), Orange, Orange.darken(0.3f)), cy - gh * 0.22f, cy + gh * 0.22f))
        }
    }
    if (stacked) return
    // "playing" lamp
    val lamp = Offset(door.right + (kb.left - door.right) / 2, size.height * 0.5f)
    drawCircle(Color.Black.copy(alpha = 0.5f), size.height * 0.03f, lamp)
    drawCircle(if (f.np.isPlaying) Color(0xFFFF4B3A) else Color(0xFF4A1A16), size.height * 0.022f, lamp)
}

/** ⏏ glyph. */
private fun DrawScope.ejectIcon(c: Offset, s: Float, color: Color) {
    drawPath(androidx.compose.ui.graphics.Path().apply {
        moveTo(c.x, c.y - s * 0.45f); lineTo(c.x + s * 0.45f, c.y + s * 0.1f); lineTo(c.x - s * 0.45f, c.y + s * 0.1f); close()
    }, color)
    drawRect(color, Offset(c.x - s * 0.45f, c.y + s * 0.22f), Size(s * 0.9f, s * 0.18f))
}
