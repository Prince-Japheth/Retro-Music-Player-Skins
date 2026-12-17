package com.retrodeck.app.ui.skins

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.Stroke
import com.retrodeck.app.ui.render.circlePath
import com.retrodeck.app.ui.render.Pressable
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
import androidx.compose.ui.graphics.drawscope.translate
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
import com.retrodeck.app.ui.render.domeButton
import com.retrodeck.app.ui.render.dpad
import com.retrodeck.app.ui.render.dropShadow
import com.retrodeck.app.ui.render.glassGlare
import com.retrodeck.app.ui.render.glow
import com.retrodeck.app.ui.render.lcdGrid
import com.retrodeck.app.ui.render.lighten
import com.retrodeck.app.ui.render.plastic
import com.retrodeck.app.ui.render.recess
import com.retrodeck.app.ui.render.rrect
import com.retrodeck.app.ui.render.rubberPill
import com.retrodeck.app.ui.render.speakerHoles
import com.retrodeck.app.ui.render.text
import kotlin.math.max
import kotlin.math.min

private val PcVariants = listOf(
    Variant("Grape", Color(0xFF5B2DB6)),
    Variant("Teal", Color(0xFF169FA5)),
    Variant("Berry", Color(0xFFD03A6C)),
    Variant("Kiwi", Color(0xFF86B52B)),
    Variant("Dandelion", Color(0xFFF0B81C)),
    Variant("Smoke", Color(0xFF4F4C55)),
    Variant("Blossom", Color(0xFFF8D5DD)),
)
// Blossom: soft pastel pink with everything molded in the same pink — screen frame included — and
// thin mauve outlines on the controls, white markings and labels.
private val Blossom = Color(0xFFF8D5DD)
private val BlossomFace = Color(0xFFF9DAE1)
private val BlossomFrame = Color(0xFFF3CAD4)
private val Mauve = Color(0xFF7E5A65)
private fun isBlossom(body: Color) = body == Blossom

/** Most colorways have dark rubber controls; Blossom's are molded in the same pastel pink as the shell. */
private fun buttonsFor(body: Color) = if (isBlossom(body)) BlossomFace else ButtonDark
private fun pillsFor(body: Color) = if (isBlossom(body)) BlossomFace else Color(0xFF3B3A40)

/** White marking with a thin mauve edge, as printed on the pink handheld. */
private fun DrawScope.whiteMark(s: String, x: Float, y: Float, size: Float, face: android.graphics.Typeface, align: Align, spacing: Float = 0f) {
    text(s, x, y + size * 0.07f, size, Mauve.copy(alpha = 0.85f), face, align, spacing)
    text(s, x, y, size, Color.White, face, align, spacing)
}

/** Pastel D-pad: pink face, mauve outline, white line markings on each arm. */
private fun DrawScope.blossomDpad(rect: Rect, pressedArm: Int) {
    val s = min(rect.width, rect.height) * 0.94f
    val o = Offset(rect.center.x - s / 2, rect.center.y - s / 2)
    val arm = s / 3f
    val cr = arm * 0.14f
    val v = rrect(Rect(o.x + arm, o.y, o.x + arm * 2, o.y + s), cr)
    val hz = rrect(Rect(o.x, o.y + arm, o.x + s, o.y + arm * 2), cr)
    val cross = androidx.compose.ui.graphics.Path().apply { op(v, hz, androidx.compose.ui.graphics.PathOperation.Union) }
    dropShadow(cross, Mauve.copy(alpha = 0.28f), blur = s * 0.03f, dy = s * 0.025f)
    drawPath(cross, Brush.verticalGradient(listOf(BlossomFace.lighten(0.35f), BlossomFace, BlossomFace.darken(0.04f)), o.y, o.y + s))
    if (pressedArm >= 0) {
        val r = when (pressedArm) {
            0 -> Rect(o.x + arm, o.y, o.x + arm * 2, o.y + arm); 1 -> Rect(o.x + arm * 2, o.y + arm, o.x + s, o.y + arm * 2)
            2 -> Rect(o.x + arm, o.y + arm * 2, o.x + arm * 2, o.y + s); else -> Rect(o.x, o.y + arm, o.x + arm, o.y + arm * 2)
        }
        drawRect(Mauve.copy(alpha = 0.12f), r.topLeft, r.size)
    }
    drawPath(cross, Mauve, style = Stroke(s * 0.016f))
    val w = s * 0.022f
    val c = Offset(o.x + s / 2, o.y + s / 2)
    // | on the vertical arms, — on the horizontal arms
    listOf(Offset(c.x, o.y + arm * 0.5f), Offset(c.x, o.y + s - arm * 0.5f)).forEach { p ->
        drawLine(Color.White, p - Offset(0f, arm * 0.2f), p + Offset(0f, arm * 0.2f), w, androidx.compose.ui.graphics.StrokeCap.Round)
    }
    listOf(Offset(o.x + arm * 0.5f, c.y), Offset(o.x + s - arm * 0.5f, c.y)).forEach { p ->
        drawLine(Color.White, p - Offset(arm * 0.2f, 0f), p + Offset(arm * 0.2f, 0f), w, androidx.compose.ui.graphics.StrokeCap.Round)
    }
}

/** Pastel face button: pink dome, mauve outline, white letter. */
private fun DrawScope.blossomButton(size: Size, pressed: Boolean, letter: String) {
    val r = size.minDimension / 2 * 0.86f
    val c = Offset(size.width / 2, size.height / 2 + if (pressed) r * 0.04f else 0f)
    if (!pressed) dropShadow(circlePath(c, r), Mauve.copy(alpha = 0.3f), blur = r * 0.14f, dy = r * 0.1f)
    drawCircle(Brush.radialGradient(listOf(BlossomFace.lighten(0.45f), BlossomFace, BlossomFace.darken(0.05f)), c + Offset(-r * 0.3f, -r * 0.4f), r * 1.5f), r, c)
    if (pressed) drawCircle(Mauve.copy(alpha = 0.1f), r, c)
    drawCircle(Mauve, r, c, style = Stroke(r * 0.07f))
    whiteMark(letter, c.x, c.y + r * 0.3f, r * 0.85f, Faces.sansBold, Align.Center)
}

/** Pastel small button (MENU / START / SELECT style). */
private fun DrawScope.blossomPill(size: Size, pressed: Boolean) {
    val h = size.height * 0.62f
    val rect = Rect(size.width * 0.12f, (size.height - h) / 2 + if (pressed) h * 0.06f else 0f, size.width * 0.88f, (size.height + h) / 2 + if (pressed) h * 0.06f else 0f)
    val p = rrect(rect, h / 2)
    if (!pressed) dropShadow(p, Mauve.copy(alpha = 0.3f), blur = h * 0.25f, dy = h * 0.18f)
    drawPath(p, Brush.verticalGradient(listOf(BlossomFace.lighten(0.4f), BlossomFace), rect.top, rect.bottom))
    drawPath(p, Mauve, style = Stroke(h * 0.1f))
}
private val ButtonDark = Color(0xFF26252B)
private val Bezel = Color(0xFF2B2B33)
private val LogoColors = listOf(Color(0xFFE5433D), Color(0xFFF39A2B), Color(0xFFF5D43A), Color(0xFF45B04B), Color(0xFF3C7FE0))

private class PcLayout(
    val bezel: Rect, val bezelShape: Path, val lcd: Rect, val led: Offset, val logo: Offset, val logoSize: Float,
    val dpad: Rect, val a: Rect, val b: Rect, val select: Rect, val start: Rect, val menu: Rect, val speaker: Rect,
    val labelSize: Float, val brand: Offset,
)

private fun pcLayout(s: DeviceScope, form: Form): PcLayout {
    val w = s.w
    val h = s.h
    if (form is Form.Landscape) {
        val lcdH = h * 0.66f
        val lcdW = lcdH / 0.9f
        val cx = w / 2
        val lcd = Rect(cx - lcdW / 2, h * 0.055f, cx + lcdW / 2, h * 0.055f + lcdH)
        val bezel = Rect(lcd.left - lcdW * 0.1f, -h * 0.05f, lcd.right + lcdW * 0.1f, lcd.bottom + h * 0.105f)
        val leftW = bezel.left - s.safeLeft
        val leftC = s.safeLeft + leftW / 2
        val rightW = w - s.safeRight - bezel.right
        val ds = min(leftW * 0.68f, h * 0.42f)
        val dc = Offset(leftC, h * 0.64f)
        val r = min(rightW * 0.16f, h * 0.105f) * 1.16f
        val ac = Offset(bezel.right + rightW * 0.70f, h * 0.56f)
        val bc = Offset(bezel.right + rightW * 0.36f, h * 0.71f)
        val pillW = lcdW * 0.2f
        val py = bezel.bottom + (h - bezel.bottom) * 0.36f
        return PcLayout(
            bezel, rrect(bezel, 0f, 0f, h * 0.11f, h * 0.11f), lcd,
            Offset((bezel.left + lcd.left) / 2, lcd.top + lcdH * 0.3f), Offset(cx, lcd.bottom + h * 0.08f), h * 0.05f,
            Rect(dc, ds / 2), Rect(ac, r), Rect(bc, r),
            Rect(cx - lcdW * 0.19f - pillW / 2, py - pillW * 0.2f, cx - lcdW * 0.19f + pillW / 2, py + pillW * 0.2f),
            Rect(cx + lcdW * 0.19f - pillW / 2, py - pillW * 0.2f, cx + lcdW * 0.19f + pillW / 2, py + pillW * 0.2f),
            Rect(leftC - leftW * 0.2f, h * 0.10f, leftC + leftW * 0.2f, h * 0.10f + leftW * 0.14f),
            Rect(bezel.right + rightW * 0.38f, h * 0.08f, bezel.right + rightW * 0.86f, h * 0.30f),
            h * 0.032f, Offset(leftC, h * 0.94f),
        )
    }
    val tabletop = form as? Form.Tabletop
    val top = max(s.safeTop + w * 0.03f, h * 0.035f)
    val bl = w * 0.055f
    val br = w * 0.945f
    val bw = br - bl
    var lcdW = bw * 0.80f
    var lcdH = lcdW * 0.9f
    val padTop = bw * 0.085f
    val padBottom = bw * 0.155f
    if (tabletop != null) {
        val avail = tabletop.hingeTop - top - w * 0.04f - padTop - padBottom
        if (lcdH > avail) { lcdH = avail; lcdW = lcdH / 0.9f }
    }
    val cx = w / 2
    val lcd = Rect(cx - lcdW / 2, top + padTop, cx + lcdW / 2, top + padTop + lcdH)
    val bezel = Rect(bl, top, br, lcd.bottom + padBottom)
    val ctlTop = (tabletop?.hingeBottom ?: bezel.bottom) + w * 0.03f
    val ch = h - ctlTop - max(s.safeBottom, w * 0.03f)
    val ds = min(w * 0.38f, ch * 0.46f)
    val dc = Offset(w * 0.26f, ctlTop + ch * 0.40f)
    val r = min(w * 0.088f, ch * 0.11f) * 1.16f
    val pillW = w * 0.17f
    val py = ctlTop + ch * 0.80f
    return PcLayout(
        bezel, rrect(bezel, w * 0.035f, w * 0.035f, w * 0.17f, w * 0.035f), lcd,
        Offset((bezel.left + lcd.left) / 2, lcd.top + lcdH * 0.3f), Offset(cx, lcd.bottom + padBottom * 0.62f), w * 0.052f,
        Rect(dc, ds / 2), Rect(Offset(w * 0.82f, ctlTop + ch * 0.33f), r), Rect(Offset(w * 0.635f, ctlTop + ch * 0.45f), r),
        Rect(w * 0.40f - pillW / 2, py - pillW * 0.2f, w * 0.40f + pillW / 2, py + pillW * 0.2f),
        Rect(w * 0.60f - pillW / 2, py - pillW * 0.2f, w * 0.60f + pillW / 2, py + pillW * 0.2f),
        Rect(w * 0.06f, ctlTop + ch * 0.03f, w * 0.2f, ctlTop + ch * 0.03f + w * 0.05f),
        Rect(w * 0.70f, ctlTop + ch * 0.66f, w * 0.94f, ctlTop + ch * 0.95f),
        w * 0.03f, Offset(w * 0.18f, ctlTop + ch * 0.97f),
    )
}

/** The music menu on the color LCD: dot-font rows, highlighted like a game's menu cursor. */
private val PcMenuStyle = BrowserStyle(
    bg = SolidColor(Color(0xFFF4F1E6)),
    ink = Color(0xFF1E2250),
    dim = Color(0xFF6C6F8E),
    selBg = SolidColor(Color(0xFF3A46B8)),
    selInk = Color(0xFFFFF6C8),
    selDim = Color(0xFFFFF6C8),
    headBg = SolidColor(Color(0xFFE2384D)),
    headInk = Color.White,
    rule = Color(0xFF1E2250),
    pixel = true,
    rows = 8,
)

val PocketColorSkin = Skin(
    id = "console",
    name = "Pocket Color",
    inspiredBy = "Color handheld game system",
    era = "late 90s",
    variants = PcVariants,
    device = { env -> PocketColorDevice(env) },
    widgetLayout = { w, h -> pcWidgetGeo(w, h) },
    widget = { f -> drawPcWidget(f) },
    tipLook = TipLooks.PocketColor,
    tips = listOf(
        "A plays / pauses. B toggles shuffle. START cycles repeat (off, all, one).",
        "D-pad: left / right skip songs, up / down change volume.",
        "MENU opens your music on the screen: D-pad to scroll, A to play, B to go back. Themes are in there too.",
        "SELECT cycles this console's colors.",
        "Tap the cover on the screen to switch between pixel art and the original image.",
    ),
    widgetAnim = WidgetAnim({ g, _, _ -> g.screen }, frames = 8, dt = 0.12f),
)

@Composable
private fun PocketColorDevice(env: SkinEnv) {
    val np = env.np
    val body = PcVariants.pick(env.variant, env.custom)
    val pos by rememberLivePositionState(np)
    val rawImg = rememberArt(np.art)
    val time = rememberFrameTime()
    val art = rememberPixelated(np.art, 56, 5)
    val placeholder = remember(np.album, np.title) { pixelPlaceholder(np.album.ifBlank { np.title }, 28) }
    val battery = rememberBattery()
    DeviceBox {
        val L = remember(w, h, env.form, safeTop, safeBottom) { pcLayout(this, env.form) }
        val landscape = env.form is Form.Landscape
        // ---- static shell
        Canvas(Modifier.at(Rect(0f, 0f, w, h))) {
            plastic(rrect(Rect(Offset.Zero, size), 0f), body, light = 0.14f, grain = 0.45f, gloss = 0.12f)
            // a soft parting-line seam around the face
            drawRect(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.18f), Color.Transparent), 0f, size.height * 0.02f))
            drawShellPrint(L, body, landscape, env.browser?.isOpen == true)
            drawBezel(L, np.isPlaying, battery.value.percent <= 15, isBlossom(body))
            speakerHoles(L.speaker, L.speaker.width / 6.2f, L.speaker.width / 26f, body, diagonal = true)
        }
        // ---- live LCD
        val b = env.browser
        val browsing = b?.isOpen == true
        Canvas(Modifier.at(L.lcd)) {
            clipRect {
                if (browsing) drawBrowser(b!!, PcMenuStyle, np.isPlaying)
                else drawPocketColorLcd(np, pos, art ?: placeholder, time.value, if (env.rawArt) rawImg else null, rawMode = env.rawArt)
            }
            lcdGrid(Rect(Offset.Zero, size), size.width / 160f, Color.Black.copy(alpha = 0.06f))
            glassGlare(rrect(Rect(Offset.Zero, size), 2f), 0.8f)
        }
        // ---- controls
        ArtTapZone(env, SpotShape.RoundRect(0.06f)) { val vp = L.lcd.width / 160f; Rect(L.lcd.left + 50 * vp, L.lcd.top + 8 * vp, L.lcd.left + 110 * vp, L.lcd.top + 68 * vp) }
        if (browsing) BrowserTouch(b!!, PcMenuStyle, Modifier.at(L.lcd))
        val hc = handheldControls(env)
        DPadControl(Modifier.at(L.dpad), buttonsFor(body), painter = if (isBlossom(body)) { r, a -> blossomDpad(r, a) } else null, onArm = hc.dpad)
        if (isBlossom(body)) {
            Pressable(hc.a, Modifier.at(L.a)) { p -> blossomButton(size, p, "A") }
            Pressable(hc.b, Modifier.at(L.b)) { p -> blossomButton(size, p, "B") }
            Pressable({ env.actions.nextVariant() }, Modifier.at(L.select)) { p -> blossomPill(size, p) }
            Pressable({ env.actions.cycleRepeat() }, Modifier.at(L.start)) { p -> blossomPill(size, p) }
            Pressable(hc.menu, Modifier.at(L.menu)) { p -> blossomPill(size, p) }
        } else {
            DomeButton(hc.a, Modifier.at(L.a), buttonsFor(body), gloss = 0.35f)
            DomeButton(hc.b, Modifier.at(L.b), buttonsFor(body), gloss = 0.35f)
            PillButton({ env.actions.nextVariant() }, Modifier.at(L.select), pillsFor(body))
            PillButton({ env.actions.cycleRepeat() }, Modifier.at(L.start), pillsFor(body))
            PillButton(hc.menu, Modifier.at(L.menu), pillsFor(body))
        }
        MenuAnchor(
            env,
            Rect(L.menu.left + L.menu.width * 0.08f, L.menu.top + L.menu.height * 0.15f, L.menu.right - L.menu.width * 0.08f, L.menu.bottom - L.menu.height * 0.15f),
            SpotShape.RoundRect(0.5f),
        )
        MusicAnchorAt(
            env,
            Rect(L.menu.left + L.menu.width * 0.08f, L.menu.top + L.menu.height * 0.15f, L.menu.right - L.menu.width * 0.08f, L.menu.bottom - L.menu.height * 0.15f),
            SpotShape.RoundRect(0.5f),
        )
    }
}

private fun DrawScope.drawShellPrint(L: PcLayout, body: Color, landscape: Boolean, browsing: Boolean) {
    if (isBlossom(body)) return drawBlossomPrint(L, landscape, browsing)
    val (up, down, left, right) = dpadLabels(browsing)
    val ink = body.darken(0.5f).copy(alpha = 0.9f)
    val ls = L.labelSize
    text("COLOR", L.select.center.x, L.select.bottom + ls * 1.25f, ls, ink, Faces.sansBold, Align.Center, spacing = 0.1f, emboss = 1f)
    text("REPEAT", L.start.center.x, L.start.bottom + ls * 1.25f, ls, ink, Faces.sansBold, Align.Center, spacing = 0.1f, emboss = 1f)
    text("MENU", L.menu.center.x, L.menu.bottom + ls * 1.25f, ls, ink, Faces.sansBold, Align.Center, spacing = 0.1f, emboss = 1f)
    text("A", L.a.center.x + L.a.width * 0.42f, L.a.bottom + ls * 0.2f, ls * 1.5f, ink, Faces.sansBlack, Align.Center, emboss = 1f)
    text(if (browsing) "OPEN" else "PLAY/PAUSE", L.a.center.x, L.a.top - ls * 0.35f, ls * 0.9f, ink, Faces.sansBold, Align.Center, spacing = 0.06f, emboss = 1f)
    text("B", L.b.center.x + L.b.width * 0.42f, L.b.bottom + ls * 0.2f, ls * 1.5f, ink, Faces.sansBlack, Align.Center, emboss = 1f)
    text(if (browsing) "BACK" else "SHUFFLE", L.b.center.x, L.b.bottom + ls * 1.5f, ls * 0.9f, ink, Faces.sansBold, Align.Center, spacing = 0.06f, emboss = 1f)
    // what the D-pad arms do now
    val d = L.dpad
    val dl = ls * 0.85f
    text(up, d.center.x, d.top - d.width * 0.075f, dl, ink, Faces.sansBold, Align.Center, emboss = 1f)
    text(down, d.center.x, d.bottom + d.width * 0.075f + dl, dl, ink, Faces.sansBold, Align.Center, emboss = 1f)
    text(left, d.left + d.width / 6, d.bottom - d.height * 0.2f, dl, ink, Faces.sansBold, Align.Center, emboss = 1f)
    text(right, d.right - d.width / 6, d.bottom - d.height * 0.2f, dl, ink, Faces.sansBold, Align.Center, emboss = 1f)
    if (!landscape) text("RETRODECK", L.brand.x, L.brand.y, ls * 1.1f, ink.copy(alpha = 0.55f), Faces.sansBlackItalic, Align.Center, spacing = 0.15f, emboss = 1.2f)
    // fine raised ridge around the D-pad well, like the molded shell has
    drawCircle(Color.White.copy(alpha = 0.06f), L.dpad.width * 0.62f, L.dpad.center, style = androidx.compose.ui.graphics.drawscope.Stroke(2f))
}

private fun DrawScope.drawBlossomPrint(L: PcLayout, landscape: Boolean, browsing: Boolean) {
    val (up, down, left, right) = dpadLabels(browsing)
    val ls = L.labelSize
    whiteMark("COLOR", L.select.center.x, L.select.bottom + ls * 1.25f, ls, Faces.sansBold, Align.Center, 0.1f)
    whiteMark("REPEAT", L.start.center.x, L.start.bottom + ls * 1.25f, ls, Faces.sansBold, Align.Center, 0.1f)
    whiteMark("MENU", L.menu.center.x, L.menu.bottom + ls * 1.25f, ls, Faces.sansBold, Align.Center, 0.1f)
    whiteMark(if (browsing) "OPEN" else "PLAY/PAUSE", L.a.center.x, L.a.top - ls * 0.35f, ls * 0.9f, Faces.sansBold, Align.Center, 0.06f)
    whiteMark(if (browsing) "BACK" else "SHUFFLE", L.b.center.x, L.b.bottom + ls * 1.5f, ls * 0.9f, Faces.sansBold, Align.Center, 0.06f)
    val d = L.dpad
    val dl = ls * 0.85f
    whiteMark(up, d.center.x, d.top - d.width * 0.075f, dl, Faces.sansBold, Align.Center)
    whiteMark(down, d.center.x, d.bottom + d.width * 0.075f + dl, dl, Faces.sansBold, Align.Center)
    whiteMark(left, d.left + d.width / 6, d.bottom - d.height * 0.2f, dl, Faces.sansBold, Align.Center)
    whiteMark(right, d.right - d.width / 6, d.bottom - d.height * 0.2f, dl, Faces.sansBold, Align.Center)
    if (!landscape) whiteMark("RETRODECK", L.brand.x, L.brand.y, ls * 1.1f, Faces.sansBlackItalic, Align.Center, 0.15f)
}

private fun DrawScope.drawBezel(L: PcLayout, playing: Boolean, lowBattery: Boolean, blossom: Boolean = false) {
    if (blossom) {
        // pink molded screen frame with a mauve outline (no dark bezel on this colorway)
        dropShadow(L.bezelShape, Mauve.copy(alpha = 0.25f), blur = L.logoSize * 0.4f, dy = L.logoSize * 0.12f)
        drawPath(L.bezelShape, Brush.verticalGradient(listOf(BlossomFrame.lighten(0.25f), BlossomFrame, BlossomFrame.darken(0.04f)), L.bezel.top, L.bezel.bottom))
        drawPath(L.bezelShape, com.retrodeck.app.ui.render.Textures.grainBrush, alpha = 0.2f, blendMode = androidx.compose.ui.graphics.BlendMode.Overlay)
        drawPath(L.bezelShape, Mauve, style = Stroke(L.logoSize * 0.06f))
        drawPath(rrect(L.lcd.inflate(L.logoSize * 0.14f), 6f), Mauve, style = Stroke(L.logoSize * 0.06f))
    } else {
        dropShadow(L.bezelShape, Color.Black.copy(alpha = 0.45f), blur = L.logoSize * 0.5f, dy = L.logoSize * 0.18f)
        drawPath(L.bezelShape, Brush.verticalGradient(listOf(Bezel.lighten(0.1f), Bezel, Bezel.darken(0.25f)), L.bezel.top, L.bezel.bottom))
        drawPath(L.bezelShape, com.retrodeck.app.ui.render.Textures.grainBrush, alpha = 0.25f, blendMode = androidx.compose.ui.graphics.BlendMode.Overlay)
        bevel(L.bezelShape, 2.5f, light = 0.25f, dark = 0.4f)
    }
    // LCD window
    recess(rrect(L.lcd.inflate(L.logoSize * 0.08f), 4f), Color.Black, L.logoSize * 0.2f)
    // power LED
    val ledR = L.logoSize * 0.16f
    drawCircle(Color.Black.copy(alpha = 0.5f), ledR * 1.3f, L.led)
    // like the real thing, the power LED goes dim when the battery (your phone's) runs low
    val ledOn = if (lowBattery) Color(0xFF9A2A22) else Color(0xFFFF3B30)
    drawCircle(if (playing) ledOn else Color(0xFF4A1512), ledR, L.led)
    if (playing && !lowBattery) glow(L.led, ledR * 4f, Color(0xFFFF3B30))
    drawCircle(Color.White.copy(alpha = 0.55f), ledR * 0.35f, L.led + Offset(-ledR * 0.3f, -ledR * 0.35f))
    if (blossom) whiteMark("POWER", L.led.x, L.led.y + ledR * 3.4f, L.logoSize * 0.36f, Faces.sansBold, Align.Center, 0.08f)
    else text("POWER", L.led.x, L.led.y + ledR * 3.4f, L.logoSize * 0.36f, Color(0xFF9C9CA8), Faces.sansBold, Align.Center, spacing = 0.08f)
    // logo: "POCKET COLOR"
    val ls = L.logoSize
    val pocketW = com.retrodeck.app.ui.render.measureText("POCKET ", ls, Faces.sansBlackItalic)
    val colorW = com.retrodeck.app.ui.render.measureText("COLOR", ls, Faces.sansBlackItalic)
    var x = L.logo.x - (pocketW + colorW) / 2
    if (blossom) whiteMark("POCKET ", x, L.logo.y, ls, Faces.sansBlackItalic, Align.Left) else text("POCKET ", x, L.logo.y, ls, Color(0xFFE9E9F0), Faces.sansBlackItalic)
    x += pocketW
    "COLOR".forEachIndexed { i, c ->
        text(c.toString(), x, L.logo.y, ls, LogoColors[i], Faces.sansBlackItalic)
        x += com.retrodeck.app.ui.render.measureText(c.toString(), ls, Faces.sansBlackItalic)
    }
    glassGlare(L.bezelShape, 0.7f)
}

// ------------------------------------------------------------------ the LCD (160 x 144 virtual pixels)

private val Sky = listOf(Color(0xFF8FD3FF), Color(0xFF7CC4F7), Color(0xFF68B3EE), Color(0xFF58A2E2), Color(0xFF4B92D6))
private val Cream = Color(0xFFF8F4E3)
private val LcdInk = Color(0xFF202030)

fun DrawScope.drawPocketColorLcd(np: NowPlaying, pos: Long, art: ImageBitmap?, timeMs: Long, raw: ImageBitmap? = null, rawMode: Boolean = false) {
    val vp = size.width / 160f
    fun r(x: Float, y: Float, w: Float, h: Float) = Rect(x * vp, y * vp, (x + w) * vp, (y + h) * vp)
    // sky bands
    Sky.forEachIndexed { i, c -> drawRect(c, Offset(0f, i * 16 * vp), Size(size.width, 16 * vp)) }
    // pixel clouds drifting while music plays
    val drift = if (np.isPlaying) (timeMs / 120f) % 200f else 20f
    fun cloud(x: Float, y: Float) {
        val cx = ((x + drift) % 200f) - 30f
        listOf(r(cx, y + 3, 22f, 5f), r(cx + 4, y, 12f, 4f), r(cx + 9, y - 2, 8f, 3f)).forEach { drawRect(Color.White, it.topLeft, it.size) }
    }
    cloud(0f, 14f); cloud(110f, 30f); cloud(60f, 58f)
    // shuffle / repeat badges
    with(PixelFont) {
        if (np.shuffle) {
            drawRect(Color.White, r(3f, 3f, 27f, 11f).topLeft, r(3f, 3f, 27f, 11f).size)
            drawPixelText("SHUF", Offset(5 * vp, 5 * vp), vp, Color(0xFF2A58C8))
        }
        if (np.repeat != com.retrodeck.app.media.Repeat.Off) {
            val t = if (np.repeat == com.retrodeck.app.media.Repeat.One) "RPT1" else "RPT"
            val w = PixelFont.cells(t) + 4f
            drawRect(Color.White, r(157f - w, 3f, w, 11f).topLeft, r(157f - w, 3f, w, 11f).size)
            drawPixelText(t, Offset((159f - w) * vp, 5 * vp), vp, Color(0xFFD02040))
        }
    }
    // album art in a framed window
    val ar = r(50f, 8f, 60f, 60f)
    drawRect(LcdInk, ar.topLeft, ar.size)
    drawRect(Color.White, r(51f, 9f, 58f, 58f).topLeft, r(51f, 9f, 58f, 58f).size)
    if (rawMode || raw != null) drawArt(raw, r(53f, 11f, 54f, 54f), np.album.ifBlank { np.title }) else drawArt(art, r(53f, 11f, 54f, 54f), np.album.ifBlank { np.title }, pixelated = true)
    // dialog box
    val box = r(3f, 75f, 154f, 66f)
    drawRect(LcdInk, box.topLeft, box.size)
    drawRect(Cream, r(4f, 76f, 152f, 64f).topLeft, r(4f, 76f, 152f, 64f).size)
    drawRect(Color(0xFF9090B0), r(6f, 78f, 148f, 1f).topLeft, r(6f, 78f, 148f, 1f).size)
    with(PixelFont) {
        val title = PixelFont.clean(if (np.hasTrack) np.title.uppercase() else "NO MUSIC")
        val tw = PixelFont.width(title, vp)
        val box2 = r(9f, 82f, 142f, 9f)
        val off = marquee(timeMs, tw, box2.width, 22 * vp)
        clipRect(box2.left, box2.top, box2.right, box2.bottom) {
            drawPixelText(title, Offset(box2.left - off, box2.top), vp, LcdInk)
            if (off > 0f) drawPixelText(title, Offset(box2.left - off + tw + box2.width * 0.35f, box2.top), vp, LcdInk)
        }
        val artist = PixelFont.clean(if (np.hasTrack) np.artist else "Play any song")
        // long artist names scroll like the title instead of being cut off
        val aw = PixelFont.width(artist, vp)
        val abox = r(9f, 94f, 142f, 8f)
        val aoff = marquee(timeMs, aw, abox.width, 22 * vp)
        clipRect(abox.left, abox.top, abox.right, abox.bottom) {
            drawPixelText(artist, Offset(abox.left - aoff, abox.top), vp, Color(0xFF2A58C8))
            if (aoff > 0f) drawPixelText(artist, Offset(abox.left - aoff + aw + abox.width * 0.35f, abox.top), vp, Color(0xFF2A58C8))
        }
        // progress "HP" bar
        drawPixelText("TIME", Offset(9 * vp, 108 * vp), vp, LcdInk)
        val bar = r(36f, 108f, 115f, 7f)
        drawRect(LcdInk, bar.topLeft, bar.size)
        drawRect(Color(0xFF505060), r(37f, 109f, 113f, 5f).topLeft, r(37f, 109f, 113f, 5f).size)
        val p = if (np.durationMs > 0) (pos.toFloat() / np.durationMs).coerceIn(0f, 1f) else 0f
        val fillColor = when { p < 0.5f -> Color(0xFF38D048); p < 0.8f -> Color(0xFFF8C820); else -> Color(0xFFF84838) }
        drawRect(fillColor, r(37f, 109f, 113f * p, 5f).topLeft, r(37f, 109f, 113f * p, 5f).size)
        drawRect(Color.White.copy(alpha = 0.5f), r(37f, 109f, 113f * p, 1f).topLeft, r(37f, 109f, 113f * p, 1f).size)
        drawPixelText(formatTime(pos), Offset(9 * vp, 124 * vp), vp, LcdInk)
        val dur = formatTime(np.durationMs)
        drawPixelText(dur, Offset((151 - PixelFont.cells(dur)) * vp, 124 * vp), vp, LcdInk)
        val blink = (timeMs / 520) % 2 == 0L
        val status = if (np.isPlaying) ">PLAY" else if (blink) "PAUSE" else ""
        drawPixelText(status, Offset((80 - PixelFont.cells(status) / 2f) * vp, 124 * vp), vp, Color(0xFFD02040))
    }
    // gentle backlight falloff
    drawRect(Brush.radialGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.18f)), center, size.maxDimension * 0.75f))
}

// ------------------------------------------------------------------ widget

private fun pcWidgetGeo(w: Float, h: Float) = handheldWidgetGeo(w, h)

private fun DrawScope.drawPcWidget(f: WidgetFrame) {
    val body = PcVariants.pick(f.variant, f.custom)
    val art = f.np.art?.let { ArtCache.pixelate(it, 56, 5).asImageBitmap() } ?: pixelPlaceholder(f.np.album.ifBlank { f.np.title }, 28)
    drawHandheldWidget(f, body, if (isBlossom(body)) BlossomFrame else Bezel, buttonsFor(body), buttonsFor(body), if (isBlossom(body)) Mauve else body.darken(0.5f)) {
        drawPocketColorLcd(f.np, f.np.livePosition(), art, f.timeMs, if (f.rawArt) f.np.art?.asImageBitmap() else null)
    }
}
