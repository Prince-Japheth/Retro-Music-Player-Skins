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
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import com.retrodeck.app.media.NowPlaying
import com.retrodeck.app.ui.render.Align
import com.retrodeck.app.ui.render.repeatIcon
import com.retrodeck.app.ui.render.shuffleIcon
import com.retrodeck.app.ui.render.DomeButton
import com.retrodeck.app.ui.render.Faces
import com.retrodeck.app.ui.render.PixelFont
import com.retrodeck.app.ui.render.Pressable
import com.retrodeck.app.ui.render.bevel
import com.retrodeck.app.ui.render.darken
import com.retrodeck.app.ui.render.domeButton
import com.retrodeck.app.ui.render.dropShadow
import com.retrodeck.app.ui.render.glassGlare
import com.retrodeck.app.ui.render.innerShadow
import com.retrodeck.app.ui.render.lighten
import com.retrodeck.app.ui.render.plastic
import com.retrodeck.app.ui.render.recess
import com.retrodeck.app.ui.render.rrect
import com.retrodeck.app.ui.render.text
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

private val PetVariants = listOf(Variant("Bubblegum", Color(0xFFE6559A)), Variant("Grape Soda", Color(0xFF8A63D6)), Variant("Mint", Color(0xFF34B99E)), Variant("Sunny", Color(0xFFF4B42A)))
private val LcdBg = Color(0xFFB9C6A6)
private val Dot = Color(0xFF1C2418)
private const val GW = 48
private const val GH = 32

private fun eggPath(r: Rect) = Path().apply {
    val w = r.width
    val h = r.height
    moveTo(r.left + w / 2, r.top)
    cubicTo(r.left + w * 0.95f, r.top, r.right, r.top + h * 0.55f, r.right, r.top + h * 0.66f)
    cubicTo(r.right, r.top + h * 0.9f, r.left + w * 0.78f, r.bottom, r.left + w / 2, r.bottom)
    cubicTo(r.left + w * 0.22f, r.bottom, r.left, r.top + h * 0.9f, r.left, r.top + h * 0.66f)
    cubicTo(r.left, r.top + h * 0.55f, r.left + w * 0.05f, r.top, r.left + w / 2, r.top)
    close()
}

private class PetLayout(val egg: Rect, val face: Rect, val lcd: Rect, val buttons: List<Rect>, val reset: Rect, val ring: Offset, val u: Float) {
    /** Centers of the 8 printed icons: 0..3 above the LCD, 4..7 below. */
    fun icon(i: Int) = Offset(lcd.left + lcd.width * ((i % 4) + 0.5f) / 4, if (i < 4) lcd.top - u * 0.065f else lcd.bottom + u * 0.065f)
    fun iconHit(i: Int) = Rect(icon(i), u * 0.06f)
}

private fun petLayout(s: DeviceScope, form: Form): PetLayout {
    val w = s.w
    val h = s.h
    val tabletop = form as? Form.Tabletop
    val availTop = s.safeTop + min(w, h) * 0.12f
    val availH = h - availTop - s.safeBottom - min(w, h) * 0.04f
    val ew = min(w * 0.92f, availH * 0.8f)
    val eh = ew * 1.25f
    val ex = (w - ew) / 2
    val ey = if (tabletop != null) availTop else availTop + (availH - eh) / 2
    val egg = Rect(ex, ey, ex + ew, ey + eh)
    val face = Rect(ex + ew * 0.1f, ey + eh * 0.16f, ex + ew * 0.9f, ey + eh * 0.74f)
    var lw = ew * 0.62f
    var lh = lw * GH / GW
    if (tabletop != null) { val maxH = tabletop.hingeTop - (ey + eh * 0.27f) - ew * 0.08f; if (lh > maxH) { lh = maxH; lw = lh * GW / GH } }
    val lcd = Rect(w / 2 - lw / 2, ey + eh * 0.27f, w / 2 + lw / 2, ey + eh * 0.27f + lh)
    val by = (tabletop?.hingeBottom?.plus(ew * 0.12f)) ?: (ey + eh * 0.82f)
    val br = ew * 0.075f * 1.16f
    val buttons = listOf(
        Rect(Offset(w / 2 - ew * 0.24f, by - ew * 0.02f), br),
        Rect(Offset(w / 2, by + ew * 0.04f), br),
        Rect(Offset(w / 2 + ew * 0.24f, by - ew * 0.02f), br),
    )
    val reset = Rect(Offset(w / 2, ey + eh * 0.95f), ew * 0.035f)
    return PetLayout(egg, face, lcd, buttons, reset, Offset(w / 2, ey - ew * 0.02f), ew)
}

val PocketPetSkin = Skin(
    id = "pocketpet",
    name = "Pocket Pet",
    inspiredBy = "90s keychain virtual pet",
    era = "1996",
    variants = PetVariants,
    device = { env -> PocketPetDevice(env) },
    widgetLayout = { w, h -> petWidgetGeo(w, h) },
    widget = { f -> drawPetWidget(f) },
    tipLook = TipLooks.PocketPet,
    tips = listOf(
        "The three buttons are PREV, PLAY and NEXT.",
        "Tap the printed shuffle and repeat icons above the screen to change play mode.",
        "The pet dances to the real beat and naps when the music stops.",
        "The ♫ icon opens your music. The gear icon opens themes. Tap the dotted poster to see the original cover.",
    ),
    widgetAnim = WidgetAnim({ g, _, _ -> g.screen }, frames = 8, dt = 0.25f),
)

@Composable
private fun PocketPetDevice(env: SkinEnv) {
    val np = env.np
    val body = PetVariants.pick(env.variant, env.custom)
    val clock = rememberMusicClock(np.isPlaying)
    val time = rememberFrameTime()
    val pos by rememberLivePositionState(np)
    val rawImg = rememberArt(np.art)
    DeviceBox {
        val L = remember(w, h, env.form, safeTop, safeBottom) { petLayout(this, env.form) }
        Canvas(Modifier.at(Rect(0f, 0f, w, h))) { drawPetShell(L, body, np) }
        Canvas(Modifier.at(L.lcd)) {
            drawPetLcd(np, pos, clock, time.value, if (env.rawArt) rawImg else null, rawMode = env.rawArt)
            glassGlare(rrect(Rect(Offset.Zero, size), 6f), 1f)
        }
        ArtTapZone(env, SpotShape.RoundRect(0.08f)) { val d = L.lcd.width / GW; Rect(L.lcd.left + 32 * d, L.lcd.top + 10 * d, L.lcd.left + 47 * d, L.lcd.top + 25 * d) }
        listOf<() -> Unit>({ env.actions.previous() }, { env.actions.playPause() }, { env.actions.next() }).forEachIndexed { i, act ->
            DomeButton(act, Modifier.at(L.buttons[i]), Color(0xFFFFD447), gloss = 0.6f)
        }
        // the printed icons double as buttons, like the menu icons on the real toy
        Pressable({ env.actions.toggleShuffle() }, Modifier.at(L.iconHit(2))) { p -> if (p) drawCircle(Color.Black.copy(alpha = 0.08f)) }
        Pressable({ env.actions.cycleRepeat() }, Modifier.at(L.iconHit(3))) { p -> if (p) drawCircle(Color.Black.copy(alpha = 0.08f)) }
        Pressable({ env.actions.openMenu() }, Modifier.at(L.iconHit(7))) { p -> if (p) drawCircle(Color.Black.copy(alpha = 0.08f)) }
        Pressable({ env.actions.openLibrary() }, Modifier.at(L.iconHit(5))) { p -> if (p) drawCircle(Color.Black.copy(alpha = 0.08f)) }
        MenuAnchor(env, L.iconHit(7), SpotShape.Oval)
        androidx.compose.runtime.LaunchedEffect(L) { env.onMusicAnchor(CoachTarget(L.iconHit(5), SpotShape.Oval)) }
    }
}

private fun DrawScope.drawPetShell(L: PetLayout, body: Color, np: NowPlaying) {
    val playing = np.isPlaying
    val u = L.u
    // the phone face: the back half of the toy's translucent shell
    plastic(rrect(Rect(Offset.Zero, size), 0f), body.darken(0.25f), light = 0.12f, grain = 0.5f)
    drawGlitter(Rect(Offset.Zero, size), body, 900, 3)
    // keychain ring + chain
    val ringR = u * 0.07f
    val rc = Offset(L.ring.x, L.ring.y - ringR * 1.6f)
    drawCircle(Color.Black.copy(alpha = 0.3f), ringR, rc + Offset(3f, 5f), style = Stroke(u * 0.018f))
    drawCircle(Brush.sweepGradient(listOf(Color(0xFFF2F2F5), Color(0xFF8A8D93), Color(0xFFF2F2F5), Color(0xFF6E7278), Color(0xFFF2F2F5)), rc), ringR, rc, style = Stroke(u * 0.016f))
    // egg body: raised, glossy, translucent with glitter
    val egg = eggPath(L.egg)
    dropShadow(egg, Color.Black.copy(alpha = 0.5f), blur = u * 0.05f, dy = u * 0.03f)
    plastic(egg, body, light = 0.18f, grain = 0.35f)
    clipPath(egg) {
        drawGlitter(L.egg, body, 450, 7)
        drawRect(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.25f), Color.Transparent), L.egg.topLeft + Offset(L.egg.width * 0.3f, L.egg.height * 0.18f), L.egg.width * 0.5f))
        drawRect(Brush.radialGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.28f)), L.egg.center, L.egg.width * 0.75f))
    }
    bevel(egg, u * 0.012f, 0.55f, 0.4f)
    // printed faceplate sticker
    val face = rrect(L.face, u * 0.12f)
    drawPath(face, Brush.verticalGradient(listOf(Color(0xFFFFF4FA), Color(0xFFFCE3EF)), L.face.top, L.face.bottom))
    clipPath(face) {
        val rnd = Random(4)
        repeat(26) {
            val c = Offset(L.face.left + rnd.nextFloat() * L.face.width, L.face.top + rnd.nextFloat() * L.face.height)
            val col = listOf(Color(0xFFFF8CC0), Color(0xFF8AD7F0), Color(0xFFFFD447), Color(0xFFB99BFF))[it % 4].copy(alpha = 0.45f)
            if (it % 2 == 0) drawStar(c, u * 0.025f, col) else drawCircle(col, u * 0.012f, c)
        }
    }
    innerShadow(face, Color.Black.copy(alpha = 0.25f), blur = u * 0.01f, dy = u * 0.006f)
    // icons printed above and below the LCD; active ones are printed bold, idle ones faded
    val on = Color(0xFF6B2F8A)
    val off = Color(0xFF6B4B7A).copy(alpha = 0.35f)
    val isz = u * 0.055f
    text("♪", L.icon(0).x, L.icon(0).y + isz * 0.35f, isz, if (playing) on else off, Faces.sansBold, Align.Center)
    text("♥", L.icon(1).x, L.icon(1).y + isz * 0.35f, isz, if (np.hasTrack) on else off, Faces.sansBold, Align.Center)
    shuffleIcon(L.icon(2), isz, if (np.shuffle) on else off)
    repeatIcon(L.icon(3), isz, if (np.repeat != com.retrodeck.app.media.Repeat.Off) on else off, np.repeat == com.retrodeck.app.media.Repeat.One)
    text("Zz", L.icon(4).x, L.icon(4).y + isz * 0.3f, isz * 0.8f, if (!playing) on else off, Faces.sansBlack, Align.Center)
    text("♫", L.icon(5).x, L.icon(5).y + isz * 0.35f, isz, on, Faces.sansBold, Align.Center)
    text("★", L.icon(6).x, L.icon(6).y + isz * 0.35f, isz, off, Faces.sansBold, Align.Center)
    gearIcon(L.icon(7), isz * 0.45f, on)
    val cap = u * 0.022f
    text("SHUFFLE", L.icon(2).x, L.icon(2).y - isz * 0.7f, cap, on, Faces.sansBold, Align.Center)
    text("REPEAT", L.icon(3).x, L.icon(3).y - isz * 0.7f, cap, on, Faces.sansBold, Align.Center)
    text("SKINS", L.icon(7).x, L.icon(7).y + isz * 1.05f, cap, on, Faces.sansBold, Align.Center)
    text("MUSIC", L.icon(5).x, L.icon(5).y + isz * 1.05f, cap, on, Faces.sansBold, Align.Center)
    // LCD window
    recess(rrect(L.lcd.inflate(u * 0.03f), u * 0.04f), Color(0xFF3C3C46), u * 0.01f)
    // A B C molded letters
    listOf("PREV", "PLAY", "NEXT").forEachIndexed { i, s ->
        val b = L.buttons[i]
        text(s, b.center.x, b.bottom + u * 0.04f, u * 0.03f, body.darken(0.5f), Faces.sansBlack, Align.Center, emboss = 1.2f)
    }
    text("Pocket Pet", L.egg.center.x, L.egg.top + L.egg.height * 0.1f, u * 0.06f, Color.White.copy(alpha = 0.9f), Faces.sansBlackItalic, Align.Center, emboss = 1.5f)
    if (playing) text("♪", L.egg.center.x + u * 0.17f, L.egg.top + L.egg.height * 0.09f, u * 0.05f, Color.White.copy(alpha = 0.8f), Faces.sansBold)
}

private fun DrawScope.gearIcon(c: Offset, r: Float, color: Color) {
    for (i in 0 until 8) {
        val a = Math.toRadians(i * 45.0)
        val p = Offset(c.x + (kotlin.math.cos(a) * r * 1.05f).toFloat(), c.y + (kotlin.math.sin(a) * r * 1.05f).toFloat())
        drawCircle(color, r * 0.28f, p)
    }
    drawCircle(color, r * 0.95f, c)
    drawCircle(Color(0xFFFFF4FA), r * 0.38f, c)
}

private fun DrawScope.drawGlitter(r: Rect, body: Color, count: Int, seed: Int) {
    val rnd = Random(seed)
    repeat(count) {
        val c = Offset(r.left + rnd.nextFloat() * r.width, r.top + rnd.nextFloat() * r.height)
        val s = rnd.nextFloat() * 2.6f + 0.6f
        val col = when (rnd.nextInt(5)) { 0 -> Color.White; 1 -> body.lighten(0.6f); 2 -> Color(0xFFFFE9A8); else -> body.lighten(0.3f) }
        drawCircle(col.copy(alpha = 0.25f + rnd.nextFloat() * 0.5f), s, c)
    }
}

private fun DrawScope.drawStar(c: Offset, r: Float, color: Color) {
    val p = Path()
    for (i in 0 until 10) {
        val a = Math.toRadians((i * 36 - 90).toDouble())
        val rr = if (i % 2 == 0) r else r * 0.45f
        val x = c.x + (kotlin.math.cos(a) * rr).toFloat()
        val y = c.y + (kotlin.math.sin(a) * rr).toFloat()
        if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
    }
    p.close()
    drawPath(p, color)
}

// ------------------------------------------------------------------ the dot-matrix LCD (48 x 32 dots)

private val PetDanceA = listOf(
    "....######....", "..##......##..", ".#..........#.", "##..........##", "##..#....#..##", "##..........##", ".#...#..#...#.",
    ".#....##....#.", "..##......##..", "#...######...#", ".#..#....#..#.", "..##......##..", "...#......#...", "..##......##..",
)
private val PetDanceB = listOf(
    "....######....", "..##......##..", ".#..........#.", "##..........##", "##.#.#..#.#.##", "##..........##", ".#..........#.",
    ".#...####...#.", "..##......##..", "....######....", "..#.#....#.#..", ".#..........#.", "....#....#....", "...##....##...",
)
private val PetSleep = listOf(
    "..............", "..............", "....######....", "..##......##..", ".#..........#.", "#............#", "#..###..###..#",
    "#............#", "#.....##.....#", ".#..........#.", "..##########..", "..............", "..............", "..............",
)
private val Note = listOf("..##", "..#.", "..#.", "###.", "##..")
private val Zee = listOf("###", "..#", ".#.", "###")

fun DrawScope.drawPetLcd(np: NowPlaying, pos: Long, clock: MusicClock?, timeMs: Long, raw: ImageBitmap? = null, rawMode: Boolean = false) {
    drawRect(Brush.verticalGradient(listOf(LcdBg.lighten(0.08f), LcdBg, LcdBg.darken(0.06f))))
    val d = size.width / GW
    val grid = Array(GH) { BooleanArray(GW) }
    fun sprite(s: List<String>, x0: Int, y0: Int) = s.forEachIndexed { y, row -> row.forEachIndexed { x, ch -> if (ch == '#') { val gx = x0 + x; val gy = y0 + y; if (gx in 0 until GW && gy in 0 until GH) grid[gy][gx] = true } } }
    // scrolling title along the top rows (5x7 font, 1 dot per pixel)
    val title = PixelFont.clean(if (np.hasTrack) "${np.title} - ${np.artist}".uppercase() else "FEED ME MUSIC").plus("   ")
    val cells = PixelFont.cells(title) + 6
    val scroll = ((timeMs / 110) % cells).toInt()
    // rasterize text into the grid by drawing into it manually
    rasterText(title, -scroll, 0, grid)
    rasterText(title, -scroll + cells, 0, grid)
    for (x in 0 until GW) grid[8][x] = (x % 2 == 0)
    // pet
    val energy = clock?.energy ?: if (np.isPlaying) 1f else 0f
    val t = clock?.t ?: 0f
    // dance moves follow the real music: a new pose on every detected beat, a bob on the bass
    val beats = clock?.beats ?: 0
    val beat = beats % 2 == 0
    val sway = if (energy > 0.2f) intArrayOf(-2, 0, 2, 0)[beats % 4] else 0
    val bob = if (energy > 0.2f && (clock?.beat() ?: 0f) > 0.4f) -1 else 0
    val sp = when { energy < 0.2f -> PetSleep; beat -> PetDanceA; else -> PetDanceB }
    sprite(sp, 14 + sway, 15 + bob)
    // the album cover as a 1-bit dithered poster on the wall, in the LCD's own dots
    val art = np.art
    val n = 13
    val dots = if (art != null) {
        com.retrodeck.app.media.ArtCache.dither(art, n)
    } else {
        val g = pixelRecord(n, np.title)
        BooleanArray(n * n) { g[it] < 0.45f }
    }
    val px0 = GW - n - 2
    val py0 = 11
    for (x in -1..n) { grid[py0 - 1][px0 + x] = true; grid[py0 + n][px0 + x] = true }
    for (y in -1..n) { grid[py0 + y][px0 - 1] = true; grid[py0 + y][(px0 + n).coerceAtMost(GW - 1)] = true }
    for (i in dots.indices) if (dots[i]) grid[py0 + i / n][px0 + i % n] = true
    if (energy < 0.2f) sprite(Zee, 6, 12 + ((timeMs / 600) % 2).toInt())
    else {
        val ph = beats % 6 // notes float up one step per beat
        sprite(Note, 8, 22 - ph)
        sprite(Note, 3, 14 - (ph + 3) % 6)
    }
    // progress as ground segments
    val p = if (np.durationMs > 0) (pos.toFloat() / np.durationMs) else 0f
    for (x in 0 until GW) grid[GH - 1][x] = x < (GW * p).toInt() || x % 4 == 0
    // draw the dots: unlit ones as faint ghosts, lit ones with a soft shadow on the reflector
    for (gy in 0 until GH) for (gx in 0 until GW) {
        val tl = Offset(gx * d + d * 0.06f, gy * d + d * 0.06f)
        if (grid[gy][gx]) {
            drawRect(Dot.copy(alpha = 0.18f), tl + Offset(d * 0.3f, d * 0.35f), Size(d * 0.88f, d * 0.88f))
            drawRect(Dot, tl, Size(d * 0.88f, d * 0.88f))
        } else drawRect(Dot.copy(alpha = 0.05f), tl, Size(d * 0.88f, d * 0.88f))
    }
    // plain cover instead of the dotted poster
    if (rawMode || raw != null) drawArt(raw, Rect(33 * d, 11 * d, 46 * d, 24 * d), np.album.ifBlank { np.title })
}

private fun rasterText(s: String, x0: Int, y0: Int, grid: Array<BooleanArray>) {
    // Reuse the pixel font by sampling its glyph bitmaps.
    var x = x0
    for (ch in s) {
        for (col in 0 until 5) {
            val bits = PixelFont.glyph(ch)[col]
            for (row in 0 until 7) if ((bits shr row) and 1 == 1) {
                val gx = x + col; val gy = y0 + row
                if (gx in 0 until GW && gy in 0 until GH) grid[gy][gx] = true
            }
        }
        x += 6
    }
}

// ------------------------------------------------------------------ widget: the egg on its side of the home screen

/** Squarish cells put the three buttons in a row under the screen so nothing runs off the right edge. */
private fun petStacked(w: Float, h: Float) = w / h < 1.5f

private fun petWidgetGeo(w: Float, h: Float): WidgetGeometry {
    if (petStacked(w, h)) {
        val r = min(h * 0.085f, w * 0.075f)
        val by = h * 0.76f
        val lh = h * 0.5f
        val lw = min(lh * GW / GH, w - h * 0.36f)
        val lt = h * 0.12f + (lh - lw * GH / GW) / 2
        val lcd = Rect((w - lw) / 2, lt, (w + lw) / 2, lt + lw * GH / GW)
        return WidgetGeometry(lcd, List(3) { i -> Rect(Offset(w / 2 + (i - 1) * w * 0.22f, by), r) })
    }
    val lh = h * 0.62f
    val lw = min(lh * GW / GH, w * 0.6f)
    val lcd = Rect(h * 0.16f, (h - lw * GH / GW) / 2, h * 0.16f + lw, (h + lw * GH / GW) / 2)
    val bx = (lcd.right + w) / 2
    val r = min(h * 0.12f, (w - lcd.right) * 0.22f)
    return WidgetGeometry(lcd, listOf(Rect(Offset(bx, h * 0.22f), r), Rect(Offset(bx, h * 0.5f), r), Rect(Offset(bx, h * 0.78f), r)))
}

private fun DrawScope.drawPetWidget(f: WidgetFrame) {
    val body = PetVariants.pick(f.variant, f.custom)
    val stacked = petStacked(size.width, size.height)
    val shell = rrect(Rect(Offset.Zero, size), if (stacked) size.minDimension * 0.3f else size.height * 0.45f)
    plastic(shell, body, light = 0.2f, grain = 0.35f)
    clipPath(shell) { drawGlitter(Rect(Offset.Zero, size), body, 260, 8) }
    bevel(shell, 4f, 0.5f, 0.4f)
    val l = f.geo.screen
    val face = rrect(l.inflate(size.height * 0.08f), size.height * 0.12f)
    drawPath(face, Color(0xFFFFF4FA))
    recess(rrect(l.inflate(4f), 6f), Color(0xFF3C3C46), 4f)
    translate(l.left, l.top) { drawIntoLcd(l.size) { drawPetLcd(f.np, f.np.livePosition(), f.clock(), f.timeMs, if (f.rawArt) f.np.art?.asImageBitmap() else null) } }
    f.geo.buttons.forEachIndexed { i, b ->
        domeButton(b.center, b.width / 2 / 1.16f, Color(0xFFFFD447), false, gloss = 0.6f)
        val glyph = listOf("◀", "▶❚❚", "▶")[i]
        if (stacked) text(glyph, b.center.x, b.bottom + size.height * 0.075f, size.height * 0.06f, body.darken(0.55f), Faces.sansBold, Align.Center)
        else text(glyph, b.right + size.height * 0.02f, b.center.y + size.height * 0.025f, size.height * 0.07f, body.darken(0.55f), Faces.sansBold)
    }
}
