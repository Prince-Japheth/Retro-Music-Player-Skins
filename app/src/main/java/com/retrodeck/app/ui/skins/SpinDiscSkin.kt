package com.retrodeck.app.ui.skins

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.clipRect
import com.retrodeck.app.ui.render.PixelFont
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import com.retrodeck.app.media.NowPlaying
import com.retrodeck.app.ui.render.Align
import com.retrodeck.app.ui.render.repeatIcon
import com.retrodeck.app.ui.render.shuffleIcon
import com.retrodeck.app.ui.render.DomeButton
import com.retrodeck.app.ui.render.Faces
import com.retrodeck.app.ui.render.SevenSeg
import com.retrodeck.app.ui.render.SlideSwitch
import com.retrodeck.app.ui.render.circlePath
import com.retrodeck.app.ui.render.darken
import com.retrodeck.app.ui.render.domeButton
import com.retrodeck.app.ui.render.dropShadow
import com.retrodeck.app.ui.render.glow
import com.retrodeck.app.ui.render.innerShadow
import com.retrodeck.app.ui.render.lighten
import com.retrodeck.app.ui.render.plastic
import com.retrodeck.app.ui.render.recess
import com.retrodeck.app.ui.render.rrect
import com.retrodeck.app.ui.render.spunMetal
import com.retrodeck.app.ui.render.text
import kotlin.math.max
import kotlin.math.min

private val SdVariants = listOf(Variant("Silver", Color(0xFFD3D7DC)), Variant("Graphite", Color(0xFF5A5E66)), Variant("Ice Blue", Color(0xFF9FC3DA)))
private val Amber = Color(0xFFFFB13B)
private val AmberInk = Color(0xFF3A2200)

private class SdLayout(
    val lid: Offset, val lidR: Float, val window: Rect, val lcd: Rect, val keys: List<Rect>, val hold: Rect, val volDn: Rect, val volUp: Rect, val u: Float,
    val shuffle: Rect, val repeat: Rect,
) {
    /** OPEN key on the body, in the free corner below-right of the round lid (clear of the disc). */
    val latch get() = Rect(lid.x + lidR * 0.58f, lid.y + lidR * 0.84f, lid.x + lidR * 1.02f, lid.y + lidR * 1.05f)
}

private fun sdLayout(s: DeviceScope, form: Form): SdLayout {
    val w = s.w
    val h = s.h
    if (form is Form.Landscape) {
        val d = h * 0.9f
        val lid = Offset(max(s.safeLeft, 0f) + w * 0.03f + d / 2, h / 2)
        val px = lid.x + d / 2 + w * 0.05f
        val pw = w - s.safeRight - w * 0.04f - px
        val lcd = Rect(px, h * 0.1f, px + pw, h * 0.1f + h * 0.34f)
        val kr = min(pw / 10f, h * 0.085f) * 1.16f
        val ky = lcd.bottom + h * 0.2f
        val keys = List(4) { i -> Rect(Offset(px + pw * (0.125f + i * 0.25f), ky), kr * if (i == 2) 1.25f else 1f) }
        return SdLayout(lid, d / 2, Rect(lid, d * 0.33f), lcd, keys,
            Rect(px, h * 0.8f, px + pw * 0.2f, h * 0.8f + h * 0.07f),
            Rect(Offset(px + pw * 0.72f, h * 0.84f), kr * 0.6f), Rect(Offset(px + pw * 0.9f, h * 0.84f), kr * 0.6f), h,
            Rect(Offset(px + pw * 0.36f, h * 0.84f), kr * 0.6f), Rect(Offset(px + pw * 0.52f, h * 0.84f), kr * 0.6f))
    }
    val tabletop = form as? Form.Tabletop
    val top = max(s.safeTop, 0f) + w * 0.04f
    var d = w * 0.94f
    if (tabletop != null) d = min(d, tabletop.hingeTop - top - w * 0.04f)
    val lid = Offset(w / 2, top + d / 2)
    val pTop = (tabletop?.hingeBottom ?: (top + d)) + w * 0.06f
    val avail = h - pTop - max(s.safeBottom, 0f)
    val lcd = Rect(w * 0.1f, pTop, w * 0.9f, pTop + min(w * 0.3f, avail * 0.36f))
    val kr = min(w * 0.075f, avail * 0.11f) * 1.16f
    val ky = lcd.bottom + (avail - lcd.height) * 0.36f
    val keys = List(4) { i -> Rect(Offset(w * (0.18f + i * 0.213f), ky), kr * if (i == 2) 1.25f else 1f) }
    val by = lcd.bottom + (avail - lcd.height) * 0.74f
    return SdLayout(lid, d / 2, Rect(lid, d * 0.33f), lcd, keys,
        Rect(w * 0.08f, by - w * 0.035f, w * 0.24f, by + w * 0.035f),
        Rect(Offset(w * 0.72f, by), kr * 0.6f), Rect(Offset(w * 0.87f, by), kr * 0.6f), w,
        Rect(Offset(w * 0.38f, by), kr * 0.6f), Rect(Offset(w * 0.53f, by), kr * 0.6f))
}

val SpinDiscSkin = Skin(
    id = "spindisc",
    name = "SpinDisc 99",
    inspiredBy = "Portable CD player",
    era = "late 90s",
    variants = SdVariants,
    device = { env -> SpinDiscDevice(env) },
    widgetLayout = { w, h -> sdWidgetGeo(w, h) },
    widget = { f -> drawSdWidget(f) },
    tipLook = TipLooks.SpinDisc,
    tips = listOf(
        "Tap the little screen to pick songs from your phone.",
        "SKIP, STOP and the blue PLAY/PAUSE key work like the real thing. Flip HOLD to lock the keys.",
        "PLAY MODE toggles shuffle; REPEAT cycles repeat. The LCD shows SHUF / RPT.",
        "The disc spins up and coasts to a stop on pause. The LCD shows your phone's battery.",
        "OPEN · SKINS opens themes. Tap the disc to turn it into a picture disc.",
    ),
    // 8 frames x 45° = one full, seamless revolution of the disc
    widgetAnim = WidgetAnim({ _, w, h -> val (c, d) = sdWidgetLid(w, h); Rect(c, d * 0.33f) }, frames = 8, dt = 45f / 280f),
)

@Composable
private fun SpinDiscDevice(env: SkinEnv) {
    val np = env.np
    val body = SdVariants.pick(env.variant, env.custom)
    val clock = rememberMusicClock(np.isPlaying, spinUpSeconds = 1.8f) // discs coast down slowly
    val time = rememberFrameTime()
    val pos by rememberLivePositionState(np)
    val art = rememberArt(np.art)
    var hold by remember { mutableStateOf(false) }
    val battery = rememberBattery()
    DeviceBox {
        val L = remember(w, h, env.form, safeTop, safeBottom) { sdLayout(this, env.form) }
        Canvas(Modifier.at(Rect(0f, 0f, w, h))) { drawSdBody(L, body) }
        Canvas(Modifier.at(L.window)) { drawDiscWindow(np, art, clock.t, env.rawArt) }
        ArtTapZone(env, SpotShape.Oval) { L.window }
        MenuAnchor(env, L.latch, SpotShape.RoundRect(0.25f))
        Canvas(Modifier.at(L.lcd)) { drawSdLcd(np, pos, hold, battery.value, time.value) }
        LibraryTapZone(env, L.lcd, caption = Rect(L.lcd.center.x - L.u * 0.14f, L.lcd.bottom + L.u * 0.015f, L.lcd.center.x + L.u * 0.14f, L.lcd.bottom + L.u * 0.065f))
        val glyphs = listOf("⏮", "■", if (np.isPlaying) "❚❚" else "▶", "⏭")
        val acts = listOf<() -> Unit>({ env.actions.previous() }, { env.actions.stop() }, { env.actions.playPause() }, { env.actions.next() })
        L.keys.forEachIndexed { i, r ->
            DomeButton(acts[i], Modifier.at(r), if (i == 2) Color(0xFF2B8FD6) else body.darken(0.12f), glyphs[i],
                labelColor = if (i == 2) Color.White.copy(alpha = 0.9f) else Color(0xFF2A2E35), gloss = 0.35f, enabled = !hold)
        }
        DomeButton({ env.actions.volumeDown() }, Modifier.at(L.volDn), body.darken(0.2f), "–", Color(0xFF2A2E35), gloss = 0.3f, enabled = !hold)
        DomeButton({ env.actions.volumeUp() }, Modifier.at(L.volUp), body.darken(0.2f), "+", Color(0xFF2A2E35), gloss = 0.3f, enabled = !hold)
        SlideSwitch(hold, { hold = !hold }, Modifier.at(L.hold), Color(0xFF3C4048), Color(0xFFE9ECEF), Color(0xFFFF6A3D))
        com.retrodeck.app.ui.render.Pressable({ env.actions.toggleShuffle() }, Modifier.at(L.shuffle), enabled = !hold) { p ->
            val r = size.minDimension / 2 / 1.16f
            domeButton(center, r, body.darken(0.2f), p, gloss = 0.3f)
            shuffleIcon(center + Offset(0f, if (p) r * 0.04f else 0f), r * 0.9f, if (np.shuffle) Color(0xFF0E6FB8) else Color(0xFF2A2E35))
        }
        com.retrodeck.app.ui.render.Pressable({ env.actions.cycleRepeat() }, Modifier.at(L.repeat), enabled = !hold) { p ->
            val r = size.minDimension / 2 / 1.16f
            domeButton(center, r, body.darken(0.2f), p, gloss = 0.3f)
            repeatIcon(center + Offset(0f, if (p) r * 0.04f else 0f), r * 0.9f, if (np.repeat != com.retrodeck.app.media.Repeat.Off) Color(0xFF0E6FB8) else Color(0xFF2A2E35), np.repeat == com.retrodeck.app.media.Repeat.One)
        }
        // the lid's OPEN latch swaps the "disc" — i.e. opens the skins menu
        com.retrodeck.app.ui.render.RubberKey({ env.actions.openMenu() }, Modifier.at(L.latch), Color(0xFF4A505A), "OPEN · SKINS",
            if (body.red < 0.5f) Color(0xFFD8DCE2) else Color(0xFF3F454E), icon = { c, sz, col ->
                drawPath(androidx.compose.ui.graphics.Path().apply { moveTo(c.x, c.y - sz * 0.45f); lineTo(c.x + sz * 0.45f, c.y + sz * 0.1f); lineTo(c.x - sz * 0.45f, c.y + sz * 0.1f); close() }, col)
                drawRect(col, Offset(c.x - sz * 0.45f, c.y + sz * 0.22f), Size(sz * 0.9f, sz * 0.18f))
            })
    }
}

private fun DrawScope.drawSdBody(L: SdLayout, body: Color) {
    val u = L.u
    plastic(rrect(Rect(Offset.Zero, size), 0f), body.darken(0.1f), light = 0.12f, grain = 0.4f, gloss = 0.1f)
    // hinge block behind the lid
    val hinge = rrect(Rect(L.lid.x - L.lidR * 0.35f, L.lid.y - L.lidR * 1.04f, L.lid.x + L.lidR * 0.35f, L.lid.y - L.lidR * 0.9f), u * 0.01f)
    drawPath(hinge, Brush.verticalGradient(listOf(body.lighten(0.3f), body.darken(0.4f)), L.lid.y - L.lidR * 1.04f, L.lid.y - L.lidR * 0.9f))
    // lid: raised spun-metal disc
    val lid = circlePath(L.lid, L.lidR)
    dropShadow(lid, Color.Black.copy(alpha = 0.55f), blur = u * 0.04f, dy = u * 0.025f)
    spunMetal(L.lid, L.lidR, body)
    drawCircle(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.7f), Color.Transparent, Color.Black.copy(alpha = 0.35f)), L.lid.y - L.lidR, L.lid.y + L.lidR), L.lidR - u * 0.004f, L.lid, style = Stroke(u * 0.008f))
    // a second, inset ring (lid step)
    drawCircle(Color.Black.copy(alpha = 0.18f), L.lidR * 0.9f, L.lid, style = Stroke(2f))
    drawCircle(Color.White.copy(alpha = 0.35f), L.lidR * 0.9f + 2f, L.lid, style = Stroke(1.2f))
    // printing on the lid
    val ink = if (body.red < 0.5f) Color(0xFFD8DCE2) else Color(0xFF3F454E)
    text("SPINDISC", L.lid.x, L.lid.y - L.lidR * 0.55f, u * 0.05f, ink, Faces.sansBlackItalic, Align.Center, spacing = 0.18f)
    text("COMPACT DISC PLAYER · ESP 45s", L.lid.x, L.lid.y - L.lidR * 0.45f, u * 0.022f, ink.copy(alpha = 0.8f), Faces.sansBold, Align.Center, spacing = 0.1f)
    text("1-BIT DAC · DIGITAL MEGA BASS", L.lid.x, L.lid.y + L.lidR * 0.52f, u * 0.022f, ink.copy(alpha = 0.8f), Faces.sansBold, Align.Center, spacing = 0.1f)
    // window cut-out rim
    val win = circlePath(L.window.center, L.window.width / 2 + u * 0.012f)
    drawPath(win, Color(0xFF15181D))
    innerShadow(win, Color.Black, blur = u * 0.015f, dy = u * 0.008f)
    // LCD bezel
    recess(rrect(L.lcd.inflate(u * 0.015f), u * 0.02f), Color(0xFF2A2D33), u * 0.012f)
    // key captions
    val labels = listOf("SKIP", "STOP", "PLAY/PAUSE", "SKIP")
    L.keys.forEachIndexed { i, r -> text(labels[i], r.center.x, r.bottom + u * 0.03f, u * 0.022f, ink, Faces.sansBold, Align.Center, spacing = 0.1f) }
    text("♫ MY MUSIC", L.lcd.center.x, L.lcd.bottom + u * 0.05f, u * 0.024f, ink, Faces.sansBold, Align.Center, spacing = 0.15f)
    text("HOLD", L.hold.center.x, L.hold.bottom + u * 0.035f, u * 0.024f, ink, Faces.sansBold, Align.Center, spacing = 0.15f)
    text("VOLUME", (L.volDn.center.x + L.volUp.center.x) / 2, L.volDn.bottom + u * 0.035f, u * 0.024f, ink, Faces.sansBold, Align.Center, spacing = 0.15f)
    text("PLAY MODE", L.shuffle.center.x, L.shuffle.bottom + u * 0.035f, u * 0.02f, ink, Faces.sansBold, Align.Center, spacing = 0.05f)
    text("REPEAT", L.repeat.center.x, L.repeat.bottom + u * 0.035f, u * 0.02f, ink, Faces.sansBold, Align.Center, spacing = 0.05f)

}

/** Disc under smoked glass, spinning at [t]. */
fun DrawScope.drawDiscWindow(np: NowPlaying, art: ImageBitmap?, t: Float, raw: Boolean = false) {
    val r = size.minDimension / 2
    val c = center
    clipPath(circlePath(c, r)) {
        drawRect(Color(0xFF0C0F13))
        // spindle tray shadow
        drawCircle(Color.Black.copy(alpha = 0.6f), r * 0.98f, c + Offset(0f, r * 0.03f))
        rotate(t * 280f, c) {
            // data side rainbow sheen
            drawCircle(
                Brush.sweepGradient(
                    listOf(
                        Color(0xFFDDE2E8), Color(0xFFB6F0FF), Color(0xFFE6D9FF), Color(0xFFFFF0B5), Color(0xFFDDE2E8),
                        Color(0xFFC6FFDA), Color(0xFFFFC7E6), Color(0xFFDDE2E8),
                    ),
                    c,
                ),
                r * 0.96f, c,
            )
            // the cover "burnt" into the data side: visible as a ghost within the rainbow
            if (art != null) clipPath(circlePath(c, r * 0.96f)) { drawArtStyled(art, Rect(c, r * 0.96f), alpha = 0.22f, filter = desaturate(0.5f), blend = androidx.compose.ui.graphics.BlendMode.Multiply) }
            for (k in 0 until 18) drawCircle(Color.Black.copy(alpha = 0.04f), r * (0.4f + k * 0.031f), c, style = Stroke(1f))
            // printed label
            val lr = r * 0.62f
            clipPath(circlePath(c, lr)) {
                drawArt(art, Rect(c, lr), np.album.ifBlank { np.title })
                // screen-printed label: slight gloss rings
                for (k in 1..3) drawCircle(Color.White.copy(alpha = 0.06f), lr * (0.45f + k * 0.17f), c, style = Stroke(1.5f))
            }
            drawCircle(Color.White.copy(alpha = 0.5f), lr, c, style = Stroke(1.5f))
            // picture-disc mode: the original cover printed across the whole disc
            if (raw) clipPath(circlePath(c, r * 0.96f)) {
                if (art != null) drawArtStyled(art, Rect(c, r * 0.96f))
                else drawArt(null, Rect(c, r * 0.96f), np.album.ifBlank { np.title })
            }
            // clear hub ring + center hole
            drawCircle(Color(0xFFDDE3EA).copy(alpha = 0.75f), r * 0.2f, c)
            drawCircle(Color.White.copy(alpha = 0.5f), r * 0.2f, c, style = Stroke(1.5f))
            for (i in 0 until 3) rotate(i * 120f, c) { drawCircle(Color(0xFF9AA2AD), r * 0.03f, c + Offset(0f, -r * 0.1f)) }
            drawCircle(Color(0xFF1A1D22), r * 0.05f, c)
        }
        // smoked glass + fixed reflections
        drawRect(Color(0xFF1C2836).copy(alpha = 0.32f))
        drawArc(Color.White.copy(alpha = 0.22f), 200f, 75f, false, Offset(r * 0.12f, r * 0.12f), Size(r * 1.76f, r * 1.76f), style = Stroke(r * 0.1f))
        drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.18f), Color.Transparent), c + Offset(-r * 0.35f, -r * 0.45f), r * 0.5f), r * 0.5f, c + Offset(-r * 0.35f, -r * 0.45f))
    }
}

/** Amber backlit segment LCD. */
fun DrawScope.drawSdLcd(np: NowPlaying, pos: Long, hold: Boolean, battery: com.retrodeck.app.media.Battery, timeMs: Long = 0L) {
    drawRect(Brush.verticalGradient(listOf(Amber.lighten(0.25f), Amber, Amber.darken(0.08f))))
    val off = AmberInk.copy(alpha = 0.07f)
    if (size.width < size.height * 2.2f) return drawSdLcdCompact(np, pos, battery, off)
    // top two thirds: track, time and status segments
    val segH = size.height * 0.66f
    drawIntoLcd(Size(size.width, segH)) { drawSdSegments(np, pos, hold, battery, off) }
    // bottom row: CD-TEXT — the song title and artist scrolling in dot-matrix, like CD-Text players did
    val h = size.height
    drawLine(AmberInk.copy(alpha = 0.35f), Offset(h * 0.12f, segH), Offset(size.width - h * 0.12f, segH), 1.5f)
    val row = Rect(h * 0.12f, segH + h * 0.05f, size.width - h * 0.12f, h - h * 0.05f)
    val px = row.height / 8.5f
    val msg = PixelFont.clean(if (np.hasTrack) "${np.title}  -  ${np.artist}" else "NO DISC").let { if (np.hasTrack) "$it     " else it }
    val tw = PixelFont.width(msg, px)
    val off2 = marquee(timeMs, tw, row.width, px * 14)
    clipRect(row.left, row.top, row.right, row.bottom) {
        with(PixelFont) {
            // unlit dot cells along the row, then the lit text (scrolling when it doesn't fit)
            drawPixelText(" ".repeat((row.width / (px * 6)).toInt() + 1), Offset(row.left, row.top + px * 0.6f), px, AmberInk, ghost = AmberInk.copy(alpha = 0.06f))
            drawPixelText(msg, Offset(row.left - off2, row.top + px * 0.6f), px, AmberInk)
            if (off2 > 0f) drawPixelText(msg, Offset(row.left - off2 + tw + row.width * 0.35f, row.top + px * 0.6f), px, AmberInk)
        }
    }
    drawRect(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.18f), Color.Transparent), Offset(size.width * 0.5f, h * 0.2f), size.width * 0.6f))
}

private fun DrawScope.drawSdSegments(np: NowPlaying, pos: Long, hold: Boolean, battery: com.retrodeck.app.media.Battery, off: Color) {
    val h = size.height
    with(SevenSeg) {
        val track = "%02d".format(np.trackSerial % 100)
        text("TRACK", h * 0.12f, h * 0.27f, h * 0.15f, AmberInk, Faces.sansBold, spacing = 0.1f)
        val th = min(h * 0.46f, size.width * 0.12f)
        drawSevenSeg(track, Offset(h * 0.12f, h * 0.36f), th, AmberInk, off)
        val tm = if (hold) "HoLd" else "%2d:%02d".format(pos / 60000, (pos / 1000) % 60)
        val dh = min(h * 0.62f, size.width * 0.15f)
        val tw = SevenSeg.width(tm, dh)
        drawSevenSeg(tm, Offset(size.width - tw - h * 0.2f, h * 0.2f), dh, AmberInk, off)
    }
    // icons
    text(if (np.isPlaying) "▶" else "❚❚", size.width * 0.32f, h * 0.55f, h * 0.24f, AmberInk, Faces.sansBlack)
    text("ESP", size.width * 0.32f, h * 0.84f, h * 0.17f, AmberInk.copy(alpha = if (np.isPlaying) 1f else 0.15f), Faces.sansBlack)
    text("SHUF", size.width * 0.42f, h * 0.84f, h * 0.17f, AmberInk.copy(alpha = if (np.shuffle) 1f else 0.12f), Faces.sansBlack)
    val rpt = if (np.repeat == com.retrodeck.app.media.Repeat.One) "RPT 1" else "RPT"
    text(rpt, size.width * 0.535f, h * 0.84f, h * 0.17f, AmberInk.copy(alpha = if (np.repeat != com.retrodeck.app.media.Repeat.Off) 1f else 0.12f), Faces.sansBlack)
    // segment battery gauge: 4 bars from the phone's real level, plus the exact percentage
    val bx = size.width * 0.32f
    drawRect(AmberInk, Offset(bx, h * 0.1f), Size(h * 0.36f, h * 0.16f), style = Stroke(1.5f))
    drawRect(AmberInk, Offset(bx + h * 0.36f, h * 0.14f), Size(h * 0.03f, h * 0.08f))
    val bars = ((battery.percent + 24) / 25).coerceIn(0, 4)
    for (i in 0 until 4) drawRect(AmberInk.copy(alpha = if (i < bars) 1f else 0.1f), Offset(bx + h * (0.03f + i * 0.08f), h * 0.13f), Size(h * 0.06f, h * 0.1f))
    text("${battery.percent}%", bx + h * 0.45f, h * 0.25f, h * 0.15f, AmberInk, Faces.sansBlack)
}

/** Narrow version of the LCD for the widget: track + battery on top, big time below. */
private fun DrawScope.drawSdLcdCompact(np: NowPlaying, pos: Long, battery: com.retrodeck.app.media.Battery, off: Color) {
    val h = size.height
    val ts = min(h * 0.2f, size.width * 0.1f)
    text((if (np.isPlaying) "▶ " else "❚❚ ") + "%02d".format(np.trackSerial % 100), size.width * 0.06f, h * 0.3f, ts, AmberInk, Faces.sansBlack)
    text("${battery.percent}%", size.width * 0.94f, h * 0.3f, ts * 0.9f, AmberInk, Faces.sansBlack, Align.Right)
    with(SevenSeg) {
        val tm = "%2d:%02d".format(pos / 60000, (pos / 1000) % 60)
        val dh = min(h * 0.52f, size.width * 0.2f)
        val tw = SevenSeg.width(tm, dh)
        drawSevenSeg(tm, Offset((size.width - tw) / 2, h * 0.4f), dh, AmberInk, off)
    }
}

// ------------------------------------------------------------------ widget

/** Lid diameter and center on the widget (shared by layout, painter and animation region). */
private fun sdWidgetLid(w: Float, h: Float): Pair<Offset, Float> {
    val d = min(h * 0.86f, w * 0.48f)
    return Offset(h * 0.07f + d / 2, h / 2) to d
}

private fun sdWidgetGeo(w: Float, h: Float): WidgetGeometry {
    val (lid, d) = sdWidgetLid(w, h)
    val px = lid.x + d / 2 + h * 0.1f
    val pw = w - px - h * 0.08f
    val lcd = Rect(px, h * 0.1f, px + pw, h * 0.1f + h * 0.38f)
    val kr = min(pw / 6.2f, h * 0.16f).coerceAtLeast(4f)
    val ky = h * 0.74f
    return WidgetGeometry(lcd, List(3) { i -> Rect(Offset(px + pw * (0.17f + i * 0.33f), ky), kr * if (i == 1) 1.2f else 1f) })
}

private fun DrawScope.drawSdWidget(f: WidgetFrame) {
    val body = SdVariants.pick(f.variant, f.custom)
    plastic(rrect(Rect(Offset.Zero, size), size.height * 0.18f), body.darken(0.1f), light = 0.14f, grain = 0.4f)
    val (lid, d) = sdWidgetLid(size.width, size.height)
    dropShadow(circlePath(lid, d / 2), blur = 6f, dy = 3f)
    spunMetal(lid, d / 2, body)
    val wr = d * 0.33f
    translate(lid.x - wr, lid.y - wr) { drawIntoLcd(Size(wr * 2, wr * 2)) { drawDiscWindow(f.np, f.np.art?.asImageBitmap(), f.t, f.rawArt) } }
    val l = f.geo.screen
    recess(rrect(l.inflate(4f), 6f), Color(0xFF2A2D33), 4f)
    translate(l.left, l.top) { drawIntoLcd(l.size) { drawSdLcd(f.np, f.np.livePosition(), false, f.battery) } }
    val glyphs = listOf("⏮", if (f.np.isPlaying) "❚❚" else "▶", "⏭")
    f.geo.buttons.forEachIndexed { i, b ->
        val r = b.width / 2 / 1.16f
        domeButton(b.center, r, if (i == 1) Color(0xFF2B8FD6) else body.darken(0.12f), false, gloss = 0.35f)
        text(glyphs[i], b.center.x, b.center.y + r * 0.22f, r * 0.62f, if (i == 1) Color.White else Color(0xFF2A2E35), Faces.sansBold, Align.Center)
    }
}
