package com.retrodeck.app.ui.skins

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.toArgb
import com.retrodeck.app.media.ArtCache
import com.retrodeck.app.media.NowPlaying
import com.retrodeck.app.ui.render.Align
import com.retrodeck.app.ui.render.DPadControl
import com.retrodeck.app.ui.render.DomeButton
import com.retrodeck.app.ui.render.Faces
import com.retrodeck.app.ui.render.PillButton
import com.retrodeck.app.ui.render.PixelFont
import com.retrodeck.app.ui.render.bevel
import com.retrodeck.app.ui.render.darken
import com.retrodeck.app.ui.render.dropShadow
import com.retrodeck.app.ui.render.glassGlare
import com.retrodeck.app.ui.render.glow
import com.retrodeck.app.ui.render.innerShadow
import com.retrodeck.app.ui.render.lighten
import com.retrodeck.app.ui.render.plastic
import com.retrodeck.app.ui.render.recess
import com.retrodeck.app.ui.render.rrect
import com.retrodeck.app.ui.render.text
import kotlin.math.max
import kotlin.math.min

// Four-shade pea-green LCD (dark → light).
private val G0 = Color(0xFF0F380F)
private val G1 = Color(0xFF306230)
private val G2 = Color(0xFF8BAC0F)
private val G3 = Color(0xFF9BBC0F)
private val PbVariants = listOf(
    Variant("Classic", Color(0xFFC9C5BC)),
    Variant("Clear", Color(0xFFB9BDC4)),
    Variant("Play It Loud Red", Color(0xFFC8303A)),
    Variant("Jet Black", Color(0xFF2C2C30)),
)
private val Maroon = Color(0xFF9E2556)
private val Navy = Color(0xFF2B3990)
private val BoyBezel = Color(0xFF5B5D6F)

private class PbLayout(
    val bezel: Rect, val bezelShape: Path, val lcd: Rect, val led: Offset, val brand: Offset, val unit: Float,
    val dpad: Rect, val a: Rect, val b: Rect, val select: Rect, val start: Rect, val speaker: Offset, val angled: Boolean,
)

private fun pbLayout(s: DeviceScope, form: Form): PbLayout {
    val w = s.w
    val h = s.h
    if (form is Form.Landscape) {
        val lcdH = h * 0.62f
        val lcdW = lcdH / 0.9f
        val cx = w / 2
        val lcd = Rect(cx - lcdW / 2, h * 0.14f, cx + lcdW / 2, h * 0.14f + lcdH)
        val bezel = Rect(lcd.left - lcdW * 0.17f, h * 0.04f, lcd.right + lcdW * 0.09f, lcd.bottom + h * 0.05f)
        val leftW = bezel.left - s.safeLeft
        val leftC = s.safeLeft + leftW / 2
        val rightW = w - s.safeRight - bezel.right
        val ds = min(leftW * 0.66f, h * 0.42f)
        val r = min(rightW * 0.15f, h * 0.1f) * 1.16f
        val pw = lcdW * 0.2f
        val py = bezel.bottom + (h - bezel.bottom) * 0.42f
        return PbLayout(
            bezel, rrect(bezel, h * 0.03f, h * 0.03f, h * 0.14f, h * 0.03f), lcd,
            Offset((bezel.left + lcd.left) / 2, lcd.top + lcdH * 0.35f), Offset(leftC - leftW * 0.3f, h * 0.15f), h,
            Rect(Offset(leftC, h * 0.6f), ds / 2), Rect(Offset(bezel.right + rightW * 0.68f, h * 0.46f), r), Rect(Offset(bezel.right + rightW * 0.36f, h * 0.6f), r),
            Rect(cx - lcdW * 0.2f - pw / 2, py - pw * 0.18f, cx - lcdW * 0.2f + pw / 2, py + pw * 0.18f),
            Rect(cx + lcdW * 0.2f - pw / 2, py - pw * 0.18f, cx + lcdW * 0.2f + pw / 2, py + pw * 0.18f),
            Offset(bezel.right + rightW * 0.55f, h * 0.84f), angled = false,
        )
    }
    val tabletop = form as? Form.Tabletop
    val top = max(s.safeTop, 0f) + w * 0.09f
    val bl = w * 0.07f
    val br = w * 0.93f
    val bw = br - bl
    var lcdW = bw * 0.70f
    var lcdH = lcdW * 0.9f
    val padTop = bw * 0.13f
    val padBottom = bw * 0.08f
    if (tabletop != null) {
        val avail = tabletop.hingeTop - top - w * 0.12f - padTop - padBottom
        if (lcdH > avail) { lcdH = avail; lcdW = lcdH / 0.9f }
    }
    val lcd = Rect(w / 2 - lcdW / 2, top + padTop, w / 2 + lcdW / 2, top + padTop + lcdH)
    val bezel = Rect(bl, top, br, lcd.bottom + padBottom)
    val brand = Offset(bl + w * 0.02f, bezel.bottom + w * 0.09f)
    val ctlTop = (tabletop?.hingeBottom ?: brand.y) + w * 0.04f
    val ch = h - ctlTop - max(s.safeBottom, w * 0.03f)
    val ds = min(w * 0.36f, ch * 0.5f)
    val r = min(w * 0.085f, ch * 0.12f) * 1.16f
    val pw = w * 0.15f
    val py = ctlTop + ch * 0.74f
    return PbLayout(
        bezel, rrect(bezel, w * 0.025f, w * 0.025f, w * 0.16f, w * 0.025f), lcd,
        Offset((bezel.left + lcd.left) / 2, lcd.top + lcdH * 0.35f), brand, w,
        Rect(Offset(w * 0.24f, ctlTop + ch * 0.32f), ds / 2),
        Rect(Offset(w * 0.83f, ctlTop + ch * 0.25f), r), Rect(Offset(w * 0.64f, ctlTop + ch * 0.36f), r),
        Rect(w * 0.37f - pw / 2, py - pw * 0.18f, w * 0.37f + pw / 2, py + pw * 0.18f),
        Rect(w * 0.55f - pw / 2, py - pw * 0.18f, w * 0.55f + pw / 2, py + pw * 0.18f),
        Offset(w * 0.8f, ctlTop + ch * 0.82f), angled = true,
    )
}

val PocketBoySkin = Skin(
    id = "pocketboy",
    name = "Pocket Boy",
    inspiredBy = "Brick handheld game system",
    era = "1989",
    variants = PbVariants,
    device = { env -> PocketBoyDevice(env) },
    widgetLayout = { w, h -> handheldWidgetGeo(w, h) },
    widgetAnim = WidgetAnim({ g, _, _ -> g.screen }, frames = 8, dt = 0.12f),
    tipLook = TipLooks.PocketBoy,
    tips = listOf(
        "A plays / pauses. B toggles shuffle. START cycles repeat.",
        "D-pad: left / right skip songs, up / down change volume.",
        "MENU opens your music on the screen: D-pad to scroll, A to play, B to go back. Themes are in there too.",
        "The EQ bars move with the actual music.",
        "Tap the cover on the screen to switch between 4-shade green and the original image.",
    ),
    widget = { f ->
        val body = PbVariants.pick(f.variant, f.custom)
        val art = f.np.art?.let { ArtCache.posterize(it, 48, intArrayOf(G0.toArgb(), G1.toArgb(), G2.toArgb(), G3.toArgb())).asImageBitmap() }
        drawHandheldWidget(f, body, BoyBezel, Maroon, Color(0xFF2A2A2E), Navy) { drawDmgLcd(f.np, f.np.livePosition(), art, f.clock(), f.timeMs, if (f.rawArt) f.np.art?.asImageBitmap() else null) }
    },
)

/** The music menu in four shades of green, in the LCD's dot font. */
private val PbMenuStyle = BrowserStyle(
    bg = SolidColor(G3),
    ink = G0,
    dim = G1,
    selBg = SolidColor(G0),
    selInk = G3,
    selDim = G2,
    headBg = SolidColor(G1),
    headInk = G3,
    rule = G0,
    pixel = true,
    rows = 8,
)

@Composable
private fun PocketBoyDevice(env: SkinEnv) {
    val np = env.np
    val body = PbVariants.pick(env.variant, env.custom)
    val dark = body.luminance() < 0.3f
    val pos by rememberLivePositionState(np)
    val rawImg = rememberArt(np.art)
    val time = rememberFrameTime()
    val clock = rememberMusicClock(np.isPlaying)
    val art = rememberPosterized(np.art, 48, intArrayOf(G0.toArgb(), G1.toArgb(), G2.toArgb(), G3.toArgb()))
    val pillColor = if (dark) Color(0xFF55555B) else Color(0xFF8E8A84)
    val battery = rememberBattery()
    DeviceBox {
        val L = remember(w, h, env.form, safeTop, safeBottom) { pbLayout(this, env.form) }
        Canvas(Modifier.at(Rect(0f, 0f, w, h))) {
            plastic(rrect(Rect(Offset.Zero, size), 0f), body, light = 0.12f, grain = 0.5f, gloss = 0.08f)
            drawBoyShell(L, body, dark, env.form is Form.Landscape, battery.value.percent <= 15, env.browser?.isOpen == true)
        }
        val b = env.browser
        val browsing = b?.isOpen == true
        Canvas(Modifier.at(L.lcd)) {
            clipRect {
                if (browsing) drawBrowser(b!!, PbMenuStyle, np.isPlaying)
                else drawDmgLcd(np, pos, art, clock, time.value, if (env.rawArt) rawImg else null, rawMode = env.rawArt)
            }
            glassGlare(rrect(Rect(Offset.Zero, size), 2f), 0.6f)
        }
        ArtTapZone(env, SpotShape.RoundRect(0.06f)) { val vp = L.lcd.width / 160f; Rect(L.lcd.left + 6 * vp, L.lcd.top + 18 * vp, L.lcd.left + 58 * vp, L.lcd.top + 70 * vp) }
        if (browsing) BrowserTouch(b!!, PbMenuStyle, Modifier.at(L.lcd))
        val hc = handheldControls(env)
        DPadControl(Modifier.at(L.dpad), Color(0xFF2A2A2E), onArm = hc.dpad)
        DomeButton(hc.a, Modifier.at(L.a), Maroon, gloss = 0.4f)
        DomeButton(hc.b, Modifier.at(L.b), Maroon, gloss = 0.4f)
        val rot = if (L.angled) -25f else 0f
        PillButton(hc.menu, Modifier.at(L.select).rotate(rot), pillColor)
        MenuAnchor(
            env,
            Rect(L.select.left + L.select.width * 0.08f, L.select.top + L.select.height * 0.15f, L.select.right - L.select.width * 0.08f, L.select.bottom - L.select.height * 0.15f),
            SpotShape.RoundRect(0.5f, angleDegrees = rot),
        )
        MusicAnchorAt(
            env,
            Rect(L.select.left + L.select.width * 0.08f, L.select.top + L.select.height * 0.15f, L.select.right - L.select.width * 0.08f, L.select.bottom - L.select.height * 0.15f),
            SpotShape.RoundRect(0.5f, angleDegrees = rot),
        )
        PillButton({ env.actions.cycleRepeat() }, Modifier.at(L.start).rotate(rot), pillColor)
    }
}

private fun DrawScope.drawBoyShell(L: PbLayout, body: Color, dark: Boolean, landscape: Boolean, lowBattery: Boolean, browsing: Boolean) {
    val (up, down, left, right) = dpadLabels(browsing)
    val u = L.unit
    val ink = if (dark) Color(0xFF9DA6E0) else Navy
    // top ridge with the power switch groove
    if (!landscape) {
        val ridgeY = L.bezel.top - u * 0.05f
        drawLine(Color.Black.copy(alpha = 0.22f), Offset(0f, ridgeY), Offset(size.width, ridgeY), 2f)
        drawLine(Color.White.copy(alpha = 0.35f), Offset(0f, ridgeY + 2f), Offset(size.width, ridgeY + 2f), 1.5f)
        text("◁OFF·ON▷", u * 0.08f, ridgeY - u * 0.015f, u * 0.026f, body.darken(0.45f), Faces.sansBold, emboss = 1f)
    }
    // bezel
    dropShadow(L.bezelShape, Color.Black.copy(alpha = 0.25f), blur = u * 0.01f, dy = u * 0.004f)
    drawPath(L.bezelShape, Brush.verticalGradient(listOf(BoyBezel.lighten(0.08f), BoyBezel, BoyBezel.darken(0.18f)), L.bezel.top, L.bezel.bottom))
    drawPath(L.bezelShape, com.retrodeck.app.ui.render.Textures.grainBrush, alpha = 0.25f, blendMode = androidx.compose.ui.graphics.BlendMode.Overlay)
    bevel(L.bezelShape, 2f, 0.25f, 0.35f)
    // stripes + caption above the LCD
    val sy = (L.bezel.top + L.lcd.top) / 2
    val ts = (L.lcd.top - L.bezel.top) * 0.22f
    val caption = "DOT MATRIX · STEREO SOUND"
    val cw = com.retrodeck.app.ui.render.measureText(caption, ts, Faces.sansBlackItalic)
    val cx = L.lcd.center.x
    drawRect(Maroon, Offset(L.bezel.left + u * 0.03f, sy - ts * 0.55f), Size(cx - cw / 2 - L.bezel.left - u * 0.05f, ts * 0.16f))
    drawRect(Navy, Offset(L.bezel.left + u * 0.03f, sy + ts * 0.15f), Size(cx - cw / 2 - L.bezel.left - u * 0.05f, ts * 0.16f))
    drawRect(Maroon, Offset(cx + cw / 2 + u * 0.02f, sy - ts * 0.55f), Size(L.bezel.right - u * 0.03f - (cx + cw / 2 + u * 0.02f), ts * 0.16f))
    drawRect(Navy, Offset(cx + cw / 2 + u * 0.02f, sy + ts * 0.15f), Size(L.bezel.right - u * 0.03f - (cx + cw / 2 + u * 0.02f), ts * 0.16f))
    text(caption, cx, sy + ts * 0.35f, ts, Color(0xFFD8D8E4), Faces.sansBlackItalic, Align.Center)
    recess(rrect(L.lcd.inflate(3f), 3f), Color.Black, u * 0.012f)
    // battery LED
    val lr = (L.lcd.left - L.bezel.left) * 0.08f
    drawCircle(Color.Black.copy(alpha = 0.5f), lr * 1.3f, L.led)
    // the battery LED fades when the (phone's) battery is low, just like the original
    drawCircle(if (lowBattery) Color(0xFF6A1A1A) else Color(0xFFFF2B2B), lr, L.led)
    if (!lowBattery) glow(L.led, lr * 4f, Color(0xFFFF2B2B))
    text("BATTERY", L.led.x, L.led.y + lr * 3.6f, lr * 1.5f, Color(0xFFCACAD6), Faces.sansBold, Align.Center)
    glassGlare(L.bezelShape, 0.5f)
    // brand
    text("Pocket Boy", L.brand.x, L.brand.y, u * 0.075f, ink, Faces.sansBlackItalic, emboss = 1.2f)
    // angled groove behind A / B
    val mid = Offset((L.a.center.x + L.b.center.x) / 2, (L.a.center.y + L.b.center.y) / 2)
    val gw = (L.a.center - L.b.center).getDistance() + L.a.width * 1.05f
    val gh = L.a.height * 1.05f
    val angle = Math.toDegrees(kotlin.math.atan2((L.a.center.y - L.b.center.y).toDouble(), (L.a.center.x - L.b.center.x).toDouble())).toFloat()
    rotate(angle, mid) {
        val groove = rrect(Rect(mid.x - gw / 2, mid.y - gh / 2, mid.x + gw / 2, mid.y + gh / 2), gh / 2)
        drawPath(groove, body.darken(0.08f))
        innerShadow(groove, Color.Black.copy(alpha = 0.4f), blur = gh * 0.06f, dy = gh * 0.04f)
    }
    val ls = L.a.width * 0.24f
    text("A", L.a.center.x, L.a.bottom + ls * 1.2f, ls, ink, Faces.sansBlackItalic, Align.Center)
    text(if (browsing) "OPEN" else "PLAY/PAUSE", L.a.center.x, L.a.bottom + ls * 2.1f, ls * 0.55f, ink, Faces.sansBold, Align.Center, spacing = 0.06f)
    text("B", L.b.center.x, L.b.bottom + ls * 1.2f, ls, ink, Faces.sansBlackItalic, Align.Center)
    text(if (browsing) "BACK" else "SHUFFLE", L.b.center.x, L.b.bottom + ls * 2.1f, ls * 0.55f, ink, Faces.sansBold, Align.Center, spacing = 0.06f)
    val d = L.dpad
    val dl = ls * 0.55f
    text(up, d.center.x, d.top - d.width * 0.075f, dl, ink, Faces.sansBold, Align.Center)
    text(down, d.center.x, d.bottom + d.width * 0.075f + dl, dl, ink, Faces.sansBold, Align.Center)
    text(left, d.left + d.width / 6, d.bottom - d.height * 0.2f, dl, ink, Faces.sansBold, Align.Center)
    text(right, d.right - d.width / 6, d.bottom - d.height * 0.2f, dl, ink, Faces.sansBold, Align.Center)
    // SELECT / START captions (rotated with the pills)
    val rot = if (L.angled) -25f else 0f
    listOf(L.select to "MENU", L.start to "REPEAT").forEach { (r, label) ->
        rotate(rot, r.center) { text(label, r.center.x, r.bottom + ls * 0.9f, ls * 0.6f, ink, Faces.sansBold, Align.Center, spacing = 0.12f) }
    }
    // speaker slots
    val sw = if (L.angled) u * 0.024f else u * 0.02f
    val sl = if (L.angled) u * 0.13f else u * 0.12f
    rotate(if (L.angled) -28f else 0f, L.speaker) {
        for (i in -3..2) {
            val x = L.speaker.x + i * sw * 1.9f
            val slot = rrect(Rect(x, L.speaker.y - sl / 2, x + sw, L.speaker.y + sl / 2), sw / 2)
            drawPath(slot, body.darken(0.6f))
            innerShadow(slot, Color.Black.copy(alpha = 0.8f), blur = sw * 0.4f, dy = sw * 0.3f)
        }
    }
    if (!landscape) text("PHONES", size.width / 2, size.height - u * 0.025f, u * 0.024f, body.darken(0.4f), Faces.sansBold, Align.Center, spacing = 0.2f, emboss = 1f)
}

// ------------------------------------------------------------------ the LCD (160 x 144 virtual pixels)

fun DrawScope.drawDmgLcd(np: NowPlaying, pos: Long, art: ImageBitmap?, clock: MusicClock?, timeMs: Long, raw: ImageBitmap? = null, rawMode: Boolean = false) {
    val vp = size.width / 160f
    drawRect(G2)
    // unlit-pixel grid (the screen's characteristic texture)
    var x = 0f
    while (x < size.width) { drawLine(G3.copy(alpha = 0.45f), Offset(x, 0f), Offset(x, size.height), vp * 0.12f); x += vp }
    var y = 0f
    while (y < size.height) { drawLine(G3.copy(alpha = 0.45f), Offset(0f, y), Offset(size.width, y), vp * 0.12f); y += vp }
    fun rect(c: Color, x0: Float, y0: Float, w: Float, h: Float) = drawRect(c, Offset(x0 * vp, y0 * vp), Size(w * vp, h * vp))
    with(PixelFont) {
        drawPixelText("NOW PLAYING", Offset((80 - PixelFont.cells("NOW PLAYING") / 2f) * vp, 4 * vp), vp, G0)
        if (np.shuffle) drawPixelText("SHF", Offset(6 * vp, 4 * vp), vp, G1)
        if (np.repeat != com.retrodeck.app.media.Repeat.Off) {
            val t = if (np.repeat == com.retrodeck.app.media.Repeat.One) "RP1" else "RPT"
            drawPixelText(t, Offset((154 - PixelFont.cells(t)) * vp, 4 * vp), vp, G1)
        }
        rect(G0, 6f, 13f, 148f, 1f)
        // art
        rect(G0, 6f, 18f, 52f, 52f)
        if (rawMode || raw != null) {
            drawArt(raw, Rect(8 * vp, 20 * vp, 56 * vp, 68 * vp), np.album.ifBlank { np.title })
        } else if (art != null) {
            drawImage(
                art, dstOffset = androidx.compose.ui.unit.IntOffset((8 * vp).toInt(), (20 * vp).toInt()),
                dstSize = androidx.compose.ui.unit.IntSize((48 * vp).toInt(), (48 * vp).toInt()), filterQuality = androidx.compose.ui.graphics.FilterQuality.None,
            )
        } else {
            val g = pixelRecord(24, np.title)
            val pal = listOf(G0, G1, G2, G3)
            for (i in g.indices) rect(pal[(g[i] * 3.99f).toInt()], 8f + (i % 24) * 2, 20f + (i / 24) * 2, 2f, 2f)
        }
        // equalizer
        val bands = 8
        for (b in 0 until bands) {
            val lvl = ((clock?.level(b, bands) ?: if (np.isPlaying) 0.5f else 0.1f) * 12).toInt().coerceAtLeast(1)
            for (k in 0 until lvl) rect(if (k > 8) G0 else G1, 64f + b * 11, 66f - k * 4, 9f, 3f)
        }
        val title = PixelFont.clean(if (np.hasTrack) np.title.uppercase() else "NO GAME PAK")
        val tw = PixelFont.width(title, vp)
        val bw = 148 * vp
        val off = marquee(timeMs, tw, bw, 20 * vp)
        clipRect(6 * vp, 76 * vp, 154 * vp, 84 * vp) {
            drawPixelText(title, Offset(6 * vp - off, 77 * vp), vp, G0)
            if (off > 0f) drawPixelText(title, Offset(6 * vp - off + tw + bw * 0.35f, 77 * vp), vp, G0)
        }
        drawPixelText(PixelFont.clean(np.artist.uppercase()).take(24), Offset(6 * vp, 89 * vp), vp, G1)
        // progress
        rect(G0, 6f, 103f, 148f, 7f)
        rect(G2, 7f, 104f, 146f, 5f)
        val p = if (np.durationMs > 0) (pos.toFloat() / np.durationMs).coerceIn(0f, 1f) else 0f
        rect(G1, 7f, 104f, 146f * p, 5f)
        drawPixelText(formatTime(pos), Offset(6 * vp, 114 * vp), vp, G0)
        val d = formatTime(np.durationMs)
        drawPixelText(d, Offset((154 - PixelFont.cells(d)) * vp, 114 * vp), vp, G0)
        val blink = (timeMs / 520) % 2 == 0L
        val status = if (np.isPlaying) "> PLAYING" else if (blink) "|| PAUSED" else ""
        drawPixelText(status, Offset((80 - PixelFont.cells(status) / 2f) * vp, 130 * vp), vp, G0)
    }
    // reflective panel: no backlight, slight shade at the top edge from the bezel
    drawRect(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.16f), Color.Transparent), 0f, size.height * 0.08f))
}

private fun Color.luminance() = 0.299f * red + 0.587f * green + 0.114f * blue
