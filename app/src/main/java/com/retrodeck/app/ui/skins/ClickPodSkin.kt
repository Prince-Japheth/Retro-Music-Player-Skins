package com.retrodeck.app.ui.skins

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import com.retrodeck.app.media.Battery
import com.retrodeck.app.media.NowPlaying
import com.retrodeck.app.media.Repeat
import com.retrodeck.app.ui.render.Align
import com.retrodeck.app.ui.render.Faces
import com.retrodeck.app.ui.render.Textures
import com.retrodeck.app.ui.render.batteryGauge
import com.retrodeck.app.ui.render.circlePath
import com.retrodeck.app.ui.render.clickDown
import com.retrodeck.app.ui.render.clickUp
import com.retrodeck.app.ui.render.dropShadow
import com.retrodeck.app.ui.render.glassGlare
import com.retrodeck.app.ui.render.innerShadow
import com.retrodeck.app.ui.render.plastic
import com.retrodeck.app.ui.render.repeatIcon
import com.retrodeck.app.ui.render.rrect
import com.retrodeck.app.ui.render.shuffleIcon
import com.retrodeck.app.ui.render.text
import com.retrodeck.app.ui.render.tick
import kotlinx.coroutines.delay
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

/** Colors of one finish: face plastic + the wheel/center-button parts. */
private class PodFinish(
    val face: Color, val wheel: Color, val ring: Color, val label: Color,
    val centerTop: Color, val centerBottom: Color, val centerEdge: Color, val dark: Boolean,
)

private val PodVariants = listOf(Variant("White", Color(0xFFF3F3F4)), Variant("Black", Color(0xFF1B1B1E)), Variant("Silver", Color(0xFFBFC3C8)))
private val PodFinishes = listOf(
    PodFinish(Color(0xFFF5F5F6), Color(0xFFF1F1F2), Color(0xFFD2D4D7), Color(0xFF9CA1A7), Color.White, Color(0xFFE9EAEC), Color(0xFFCDD0D3), false),
    PodFinish(Color(0xFF17171A), Color(0xFF2E2E33), Color(0xFF1A1A1D), Color(0xFF8B8E95), Color(0xFF34343A), Color(0xFF222226), Color(0xFF45454C), true),
    PodFinish(Color(0xFFC3C7CC), Color(0xFFF1F1F2), Color(0xFFD2D4D7), Color(0xFF9CA1A7), Color.White, Color(0xFFE9EAEC), Color(0xFFCDD0D3), false),
)

/** Custom bodies keep the white or black wheel parts, whichever suits the chosen color. */
private fun podFinish(variant: Int, custom: Color?): PodFinish {
    if (custom == null) return PodFinishes[variant.mod(PodFinishes.size)]
    val base = if (custom.brightness() < 0.4f) PodFinishes[1] else PodFinishes[0]
    return PodFinish(custom, base.wheel, base.ring, base.label, base.centerTop, base.centerBottom, base.centerEdge, base.dark)
}

/** What the bottom of the Now Playing screen shows; the center button cycles it (like the real thing). */
private object Panel { const val Scrub = 0; const val Shuffle = 1; const val Repeat = 2 }

private class PodLayout(val screen: Rect, val wheel: Rect, val u: Float)

private fun podLayout(s: DeviceScope, form: Form): PodLayout {
    val w = s.w
    val h = s.h
    if (form is Form.Landscape) {
        val sh = h * 0.72f
        val sw = sh * 4f / 3f
        val left = max(s.safeLeft, 0f) + w * 0.05f
        val screen = Rect(left, (h - sh) / 2, left + sw, (h + sh) / 2)
        val restL = screen.right
        val d = min(h * 0.82f, (w - s.safeRight - restL) * 0.86f)
        val c = Offset((restL + w - s.safeRight) / 2, h / 2)
        return PodLayout(screen, Rect(c, d / 2), h)
    }
    val tabletop = form as? Form.Tabletop
    val top = max(s.safeTop, 0f) + w * 0.08f
    var sw = w * 0.84f
    var sh = sw * 0.75f
    if (tabletop != null && top + sh > tabletop.hingeTop - w * 0.05f) { sh = tabletop.hingeTop - w * 0.05f - top; sw = sh * 4f / 3f }
    val screen = Rect(w / 2 - sw / 2, top, w / 2 + sw / 2, top + sh)
    val restTop = tabletop?.hingeBottom ?: screen.bottom
    val avail = h - restTop - s.safeBottom
    val d = min(w * 0.80f, avail * 0.84f)
    return PodLayout(screen, Rect(Offset(w / 2, restTop + avail / 2), d / 2), w)
}

val ClickPodSkin = Skin(
    id = "clickpod",
    name = "ClickPod",
    inspiredBy = "Click-wheel MP3 player",
    era = "2000s",
    variants = PodVariants,
    device = { env -> ClickPodDevice(env) },
    widgetLayout = { w, h -> podWidgetGeo(w, h) },
    widget = { f -> drawPodWidget(f) },
    tipLook = TipLooks.ClickPod,
    tips = listOf(
        "MENU opens your music: turn the wheel to scroll, press the center to play. Themes are in there too.",
        "Tap ⏮ ⏭ to skip, ▶❚❚ to play / pause.",
        "Drag your thumb around the wheel to scrub through the song.",
        "Press the center button for Shuffle, again for Repeat, then turn the wheel to change it.",
        "Tap the cover to show it full screen.",
    ),
)

@Composable
private fun ClickPodDevice(env: SkinEnv) {
    val np = env.np
    val fin = podFinish(env.variant, env.custom)
    val pos by rememberLivePositionState(np)
    val time = rememberFrameTime()
    val art = rememberArt(np.art)
    val battery = rememberBattery()
    var panel by remember { mutableIntStateOf(Panel.Scrub) }
    var touched by remember { mutableLongStateOf(0L) }
    // Like the original, the Shuffle / Repeat panel slides back to the scrubber after a few idle seconds.
    LaunchedEffect(panel, touched) {
        if (panel != Panel.Scrub) { delay(5_000); panel = Panel.Scrub }
    }
    DeviceBox {
        val L = remember(w, h, env.form, safeTop, safeBottom) { podLayout(this, env.form) }
        Canvas(Modifier.at(Rect(0f, 0f, w, h))) {
            val face = rrect(Rect(Offset.Zero, size), 0f)
            plastic(face, fin.face, light = if (fin.dark) 0.08f else 0.05f, grain = 0.12f, gloss = if (fin.dark) 0.16f else 0.5f)
            if (fin === PodFinishes[2]) drawPath(face, Textures.brushedBrush, alpha = 0.45f, blendMode = BlendMode.Overlay)
            val mask = rrect(L.screen.inflate(L.u * 0.025f), L.u * 0.02f)
            drawPath(mask, Color(0xFF0B0B0D))
            innerShadow(mask, Color.Black.copy(alpha = 0.6f), blur = 4f, dy = 2f)
        }
        val browsing = env.browser?.isOpen == true
        Canvas(Modifier.at(L.screen)) {
            clipRect {
                if (browsing) drawBrowser(env.browser!!, PodMenuStyle, np.isPlaying)
                else drawPodLcd(np, pos, art, time.value, battery.value, panel, env.rawArt)
            }
            glassGlare(rrect(Rect(Offset.Zero, size), 0f), 1.1f)
        }
        ArtTapZone(env, SpotShape.RoundRect(0.05f)) { if (env.rawArt) L.screen else { val u = L.screen.width / 320f; Rect(L.screen.left + 12 * u, L.screen.top + 32 * u, L.screen.left + 132 * u, L.screen.top + 152 * u) } }
        if (browsing) BrowserTouch(env.browser!!, PodMenuStyle, Modifier.at(L.screen))
        val wr = L.wheel.minDimension / 2f * 0.97f
        val wc = L.wheel.center
        MenuAnchor(
            env,
            Rect(wc.x - wr * 0.24f, wc.y - wr * 0.86f, wc.x + wr * 0.24f, wc.y - wr * 0.68f),
            SpotShape.RoundRect(0.5f),
        )
        MusicAnchorAt(
            env,
            Rect(wc.x - wr * 0.24f, wc.y - wr * 0.86f, wc.x + wr * 0.24f, wc.y - wr * 0.68f),
            SpotShape.RoundRect(0.5f),
        )
        ClickWheel(
            env, fin, Modifier.at(L.wheel),
            panel = panel,
            onCenter = { panel = (panel + 1) % 3; touched = System.currentTimeMillis() },
            onTouched = { touched = System.currentTimeMillis() },
        )
    }
}

/**
 * Touch-sensitive wheel. Drag around the ring: scrub 5 s per detent (or change Shuffle / Repeat when
 * that panel is showing). Tap MENU (skins), ⏮, ⏭, ▶❚❚. The center button cycles the screen panel.
 */
@Composable
private fun ClickWheel(env: SkinEnv, fin: PodFinish, modifier: Modifier, panel: Int, onCenter: () -> Unit, onTouched: () -> Unit) {
    val view = LocalView.current
    var pressedZone by remember { mutableIntStateOf(-1) }
    val currentPanel by rememberUpdatedState(panel)
    val np by rememberUpdatedState(env.np)
    val center by rememberUpdatedState(onCenter)
    val touched by rememberUpdatedState(onTouched)
    Box(
        modifier
            .pointerInput(env.actions) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    val c = Offset(size.width / 2f, size.height / 2f)
                    val r = size.width / 2f
                    fun angleOf(p: Offset) = Math.toDegrees(atan2((p.y - c.y).toDouble(), (p.x - c.x).toDouble())).toFloat()
                    fun zoneOf(p: Offset): Int {
                        if (hypot(p.x - c.x, p.y - c.y) < r * 0.36f) return 4
                        val a = (angleOf(p) + 360f) % 360f
                        return when {
                            a >= 225 && a < 315 -> 0
                            a >= 315 || a < 45 -> 1
                            a >= 45 && a < 135 -> 2
                            else -> 3
                        }
                    }
                    val startZone = zoneOf(down.position)
                    pressedZone = startZone
                    view.clickDown()
                    var lastAngle = angleOf(down.position)
                    var acc = 0f
                    var scrolled = false
                    fun detent(dir: Int) {
                        view.tick()
                        touched()
                        val b = env.browser
                        if (b != null && b.isOpen) { b.move(dir); return }
                        when (currentPanel) {
                            Panel.Shuffle -> if ((dir > 0) != np.shuffle) env.actions.toggleShuffle()
                            Panel.Repeat -> if (dir > 0) env.actions.cycleRepeat() else { env.actions.cycleRepeat(); env.actions.cycleRepeat() }
                            else -> env.actions.seekBy(dir * 5_000L)
                        }
                    }
                    while (true) {
                        val event = awaitPointerEvent()
                        val ch = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!ch.pressed) break
                        if (hypot(ch.position.x - c.x, ch.position.y - c.y) > r * 0.36f) {
                            val a = angleOf(ch.position)
                            var d = a - lastAngle
                            if (d > 180) d -= 360
                            if (d < -180) d += 360
                            lastAngle = a
                            acc += d
                            if (kotlin.math.abs(acc) > 6f) scrolled = true
                            val step = if (env.browser?.isOpen == true) 18f else if (currentPanel == Panel.Scrub) 24f else 40f
                            while (acc >= step) { acc -= step; detent(1) }
                            while (acc <= -step) { acc += step; detent(-1) }
                            if (scrolled) { pressedZone = -1; ch.consume() }
                        }
                    }
                    view.clickUp()
                    val b = env.browser
                    if (!scrolled) when (startZone) {
                        0 -> if (b != null) b.menu() else env.actions.openMenu()
                        1 -> env.actions.next()
                        2 -> env.actions.playPause()
                        3 -> env.actions.previous()
                        4 -> if (b != null && b.isOpen) b.select() else center()
                    }
                    pressedZone = -1
                }
            }
            .drawBehind { drawWheel(fin, pressedZone) },
    )
}

/** The classic look: satin wheel shading to a darker rim, soft shadow, raised glossy center button. */
private fun DrawScope.drawWheel(fin: PodFinish, pressedZone: Int) {
    val c = center
    val r = size.minDimension / 2 * 0.97f
    dropShadow(circlePath(c, r), Color.Black.copy(alpha = if (fin.dark) 0.5f else 0.22f), blur = r * 0.07f, dy = r * 0.03f)
    drawCircle(Brush.radialGradient(listOf(fin.wheel, fin.wheel, fin.ring), c, r), r, c)
    if (pressedZone in 0..3) {
        val start = when (pressedZone) { 0 -> 225f; 1 -> -45f; 2 -> 45f; else -> 135f }
        drawArc(Color.Black.copy(alpha = 0.06f), start, 90f, true, c - Offset(r, r), Size(r * 2, r * 2))
    }
    drawCircle(Color.White.copy(alpha = if (fin.dark) 0.08f else 0.5f), r - 2f, c, style = Stroke(2f))
    // labels
    val g = r * 0.075f
    text("MENU", c.x, c.y - r * 0.74f, r * 0.09f, fin.label, Faces.sansBold, Align.Center, spacing = 0.06f)
    skipGlyph(Offset(c.x + r * 0.76f, c.y), g, fin.label, true)
    skipGlyph(Offset(c.x - r * 0.76f, c.y), g, fin.label, false)
    val by = c.y + r * 0.76f
    drawPath(Path().apply { moveTo(c.x - g * 1.9f, by - g); lineTo(c.x - g * 0.4f, by); lineTo(c.x - g * 1.9f, by + g); close() }, fin.label)
    drawRect(fin.label, Offset(c.x + g * 0.1f, by - g), Size(g * 0.45f, g * 2))
    drawRect(fin.label, Offset(c.x + g * 0.95f, by - g), Size(g * 0.45f, g * 2))
    // center button
    val cr = r * 0.36f
    val pressed = pressedZone == 4
    if (!pressed) dropShadow(circlePath(c, cr), Color.Black.copy(alpha = if (fin.dark) 0.6f else 0.25f), blur = cr * 0.12f, dy = cr * 0.06f)
    drawCircle(Brush.verticalGradient(listOf(fin.centerTop, fin.centerBottom), c.y - cr, c.y + cr), cr, c)
    if (pressed) drawCircle(Color.Black.copy(alpha = 0.06f), cr, c)
    drawCircle(fin.centerEdge, cr, c, style = Stroke(r * 0.008f + 1f))
}

private fun DrawScope.skipGlyph(at: Offset, g: Float, color: Color, forward: Boolean) {
    val dir = if (forward) 1f else -1f
    fun tri(x0: Float) = Path().apply {
        moveTo(at.x + dir * x0, at.y - g); lineTo(at.x + dir * (x0 + g * 1.3f), at.y); lineTo(at.x + dir * x0, at.y + g); close()
    }
    drawPath(tri(-g * 1.6f), color)
    drawPath(tri(-g * 0.3f), color)
    drawRect(color, Offset(if (forward) at.x + g * 1.0f else at.x - g * 1.35f, at.y - g), Size(g * 0.35f, g * 2))
}

// ------------------------------------------------------------------ the LCD (320 x 240 virtual units)

private val Blue = Color(0xFF2E7BD6)

/** The music menu in the player's own look: white list, blue highlight, silver title bar. */
private val PodMenuStyle = BrowserStyle(
    bg = Brush.verticalGradient(listOf(Color.White, Color(0xFFEFF1F4))),
    ink = Color(0xFF1A1D22),
    dim = Color(0xFF7A828A),
    selBg = Brush.verticalGradient(listOf(Color(0xFF9CCBF5), Color(0xFF3D8BDB), Color(0xFF2569B5))),
    selInk = Color.White,
    selDim = Color.White.copy(alpha = 0.85f),
    headBg = Brush.verticalGradient(listOf(Color(0xFFF6F8FA), Color(0xFFD5DBE1), Color(0xFFBFC7CF))),
    headInk = Color(0xFF1A1D22),
    rule = Color(0xFF8E979F),
    face = Faces.sansBold,
    rows = 6,
)

fun DrawScope.drawPodLcd(np: NowPlaying, pos: Long, art: ImageBitmap?, timeMs: Long, battery: Battery, panel: Int = Panel.Scrub, fullArt: Boolean = false) {
    if (fullArt) {
        // full-screen cover view, like the real player's album art screen
        drawRect(Color.Black)
        val side = size.height
        drawArt(art, Rect((size.width - side) / 2, 0f, (size.width + side) / 2, side), np.album.ifBlank { np.title })
        val u0 = size.width / 320f
        drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.75f)), size.height * 0.7f, size.height), Offset(0f, size.height * 0.7f), Size(size.width, size.height * 0.3f))
        text(np.title.ifBlank { "RetroDeck" }, 12 * u0, size.height - 26 * u0, 14 * u0, Color.White, Faces.sansBold, maxWidth = size.width - 24 * u0)
        text(np.artist.ifBlank { "Play any song" }, 12 * u0, size.height - 10 * u0, 11 * u0, Color.White.copy(alpha = 0.8f), Faces.sans, maxWidth = size.width - 24 * u0)
        return
    }
    val u = size.width / 320f
    val ink = Color(0xFF1A1D22)
    drawRect(Brush.verticalGradient(listOf(Color.White, Color(0xFFEFF1F4))))
    // title bar
    drawRect(Brush.verticalGradient(listOf(Color(0xFFF6F8FA), Color(0xFFD5DBE1), Color(0xFFBFC7CF)), 0f, 20 * u), size = Size(size.width, 20 * u))
    drawLine(Color(0xFF8E979F), Offset(0f, 20 * u), Offset(size.width, 20 * u), u)
    text("Now Playing", size.width / 2, 14.5f * u, 11.5f * u, ink, Faces.sansBold, Align.Center)
    if (np.isPlaying) drawPath(Path().apply { moveTo(8 * u, 5 * u); lineTo(16 * u, 10 * u); lineTo(8 * u, 15 * u); close() }, Blue)
    else { drawRect(Blue, Offset(8 * u, 5 * u), Size(3 * u, 10 * u)); drawRect(Blue, Offset(13 * u, 5 * u), Size(3 * u, 10 * u)) }
    var ix = 30 * u
    if (np.shuffle) { shuffleIcon(Offset(ix, 10 * u), 12 * u, Blue); ix += 18 * u }
    if (np.repeat != Repeat.Off) repeatIcon(Offset(ix, 10 * u), 12 * u, Blue, np.repeat == Repeat.One)
    // real battery: icon fill + percentage
    batteryGauge(Rect(286 * u, 5 * u, 310 * u, 15 * u), battery, Color(0xFF5B636B))
    // art with a reflection
    val ar = Rect(12 * u, 32 * u, 132 * u, 152 * u)
    drawArt(art, ar, np.album.ifBlank { np.title })
    clipRect(ar.left, ar.bottom + 2 * u, ar.right, size.height) {
        translate(0f, ar.bottom * 2 + 2 * u) {
            scale(1f, -1f, Offset(0f, 0f)) { drawArt(art, ar, np.album.ifBlank { np.title }) }
        }
        drawRect(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.6f), Color.White), ar.bottom, ar.bottom + 60 * u), Offset(ar.left, ar.bottom), Size(ar.width, size.height))
    }
    // text block
    val tx = 146 * u
    val maxW = size.width - tx - 8 * u
    text("${(np.trackSerial % 20).coerceAtLeast(1)} of 20", tx, 42 * u, 10 * u, Color(0xFF7A828A), Faces.sans)
    val tw = com.retrodeck.app.ui.render.measureText(np.title, 15 * u, Faces.sansBold)
    val off = marquee(timeMs, tw, maxW, 26 * u)
    clipRect(tx, 46 * u, tx + maxW, 70 * u) {
        text(np.title.ifBlank { "Not Playing" }, tx - off, 64 * u, 15 * u, ink, Faces.sansBold)
        if (off > 0f) text(np.title, tx - off + tw + maxW * 0.35f, 64 * u, 15 * u, ink, Faces.sansBold)
    }
    text(np.artist, tx, 84 * u, 13 * u, ink, Faces.sans, maxWidth = maxW)
    text(np.album, tx, 102 * u, 12 * u, Color(0xFF6A727A), Faces.sans, maxWidth = maxW)
    val py = 132 * u
    when (panel) {
        Panel.Shuffle -> segmentPanel("Shuffle", listOf("Off", "Songs"), if (np.shuffle) 1 else 0, tx, py, maxW, u, ink)
        Panel.Repeat -> segmentPanel("Repeat", listOf("Off", "All", "One"), np.repeat.ordinal, tx, py, maxW, u, ink)
        else -> {
            val bw = maxW
            val p = if (np.durationMs > 0) (pos.toFloat() / np.durationMs).coerceIn(0f, 1f) else 0f
            drawRect(Color(0xFFBFC6CD), Offset(tx, py), Size(bw, 8 * u))
            drawRect(Brush.verticalGradient(listOf(Color(0xFF9CCBF5), Color(0xFF3D8BDB), Color(0xFF2569B5)), py, py + 8 * u), Offset(tx, py), Size(bw * p, 8 * u))
            drawRect(Color(0xFF7C858E), Offset(tx, py), Size(bw, 8 * u), style = Stroke(u))
            val dx = tx + bw * p
            drawPath(Path().apply { moveTo(dx, py - 3 * u); lineTo(dx + 6 * u, py + 4 * u); lineTo(dx, py + 11 * u); lineTo(dx - 6 * u, py + 4 * u); close() }, Color(0xFF1E4F8A))
            text(formatTime(pos), tx, py + 24 * u, 11 * u, ink, Faces.sansBold)
            text("-" + formatTime(np.durationMs - pos), tx + bw, py + 24 * u, 11 * u, ink, Faces.sansBold, Align.Right)
            text("Press center for Shuffle · Repeat", tx, 226 * u, 9 * u, Color(0xFF9AA2AA), Faces.sans, maxWidth = maxW)
        }
    }
    drawRect(Brush.radialGradient(listOf(Color.Transparent, Color(0x14000000)), center, size.maxDimension * 0.7f))
}

/** iPod-style segmented chooser shown when the center button selects Shuffle or Repeat. */
private fun DrawScope.segmentPanel(title: String, options: List<String>, selected: Int, x: Float, y: Float, w: Float, u: Float, ink: Color) {
    text(title, x, y + 2 * u, 12 * u, ink, Faces.sansBold)
    val top = y + 8 * u
    val h = 20 * u
    val sw = w / options.size
    drawRect(Color(0xFF8E979F), Offset(x, top), Size(w, h), style = Stroke(u))
    options.forEachIndexed { i, o ->
        val l = x + i * sw
        if (i == selected) drawRect(Brush.verticalGradient(listOf(Color(0xFF9CCBF5), Color(0xFF3D8BDB), Color(0xFF2569B5)), top, top + h), Offset(l, top), Size(sw, h))
        if (i > 0) drawLine(Color(0xFF8E979F), Offset(l, top), Offset(l, top + h), u)
        text(o, l + sw / 2, top + h * 0.7f, 11 * u, if (i == selected) Color.White else ink, Faces.sansBold, Align.Center)
    }
    text("Turn the wheel to change", x, top + h + 16 * u, 9 * u, Color(0xFF7A828A), Faces.sans)
}

// ------------------------------------------------------------------ widget: horizontal mini player

private fun podWidgetGeo(w: Float, h: Float): WidgetGeometry {
    val pad = h * 0.1f
    val sh = h - pad * 2
    val sw = min(sh * 4f / 3f, w * 0.58f)
    val screen = Rect(pad, (h - sw * 0.75f) / 2, pad + sw, (h + sw * 0.75f) / 2)
    val d = min(h * 0.84f, w - screen.right - pad * 2)
    val wc = Offset((screen.right + w) / 2, h / 2)
    val r = d / 2
    return WidgetGeometry(
        screen,
        listOf(
            Rect(wc.x - r, wc.y - r * 0.35f, wc.x - r * 0.38f, wc.y + r * 0.35f),
            Rect(wc.x - r * 0.38f, wc.y - r * 0.38f, wc.x + r * 0.38f, wc.y + r),
            Rect(wc.x + r * 0.38f, wc.y - r * 0.35f, wc.x + r, wc.y + r * 0.35f),
        ),
    )
}

private fun DrawScope.drawPodWidget(f: WidgetFrame) {
    val fin = podFinish(f.variant, f.custom)
    val shell = rrect(Rect(Offset.Zero, size), size.height * 0.14f)
    plastic(shell, fin.face, light = 0.05f, grain = 0.12f, gloss = if (fin.dark) 0.16f else 0.5f)
    drawPath(shell, Brush.linearGradient(listOf(Color.White, Color(0xFF9AA0A6), Color.White, Color(0xFF7E848B)), Offset.Zero, Offset(size.width, size.height)), style = Stroke(size.height * 0.02f))
    val s = f.geo.screen
    drawPath(rrect(s.inflate(size.height * 0.03f), 4f), Color(0xFF0B0B0D))
    translate(s.left, s.top) {
        clipRect(0f, 0f, s.width, s.height) {
            drawIntoLcd(s.size) { drawPodLcd(f.np, f.np.livePosition(), f.np.art?.asImageBitmap(), f.timeMs, f.battery) }
        }
    }
    glassGlare(rrect(s, 0f), 1f)
    val b = f.geo.buttons
    val d = b[2].right - b[0].left
    val wc = Offset((b[0].left + b[2].right) / 2, b[0].center.y)
    translate(wc.x - d / 2, wc.y - d / 2) { drawIntoLcd(Size(d, d)) { drawWheel(fin, -1) } }
}
