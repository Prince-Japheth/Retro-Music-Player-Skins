package com.retrodeck.app.ui.skins

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Constraints
import com.retrodeck.app.media.NowPlaying
import com.retrodeck.app.ui.render.Align
import com.retrodeck.app.ui.render.Faces
import com.retrodeck.app.ui.render.Pressable
import com.retrodeck.app.ui.render.Textures
import com.retrodeck.app.ui.render.bevel
import com.retrodeck.app.ui.render.brushedMetal
import com.retrodeck.app.ui.render.darken
import com.retrodeck.app.ui.render.dropShadow
import com.retrodeck.app.ui.render.glassGlare
import com.retrodeck.app.ui.render.glow
import com.retrodeck.app.ui.render.innerShadow
import com.retrodeck.app.ui.render.lighten
import com.retrodeck.app.ui.render.plastic
import com.retrodeck.app.ui.render.repeatIcon
import com.retrodeck.app.ui.render.rrect
import com.retrodeck.app.ui.render.screw
import com.retrodeck.app.ui.render.shuffleIcon
import com.retrodeck.app.ui.render.speakerHoles
import com.retrodeck.app.ui.render.text
import com.retrodeck.app.ui.render.tick
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/*
 * "Side A 82" — an upright portable cassette player shown as an object lying on a dark surface.
 * It's the one skin where the device sits *in* the screen instead of being the screen.
 * All geometry is in device units: body width = 1, body height = 1 / ASPECT.
 */

private const val ASPECT = 0.66f
private const val PAD = 0.07f

private val SaVariants = listOf(
    Variant("Cherry", Color(0xFFC41E2A)),
    Variant("Oxblood", Color(0xFF521519)),
    Variant("Mint", Color(0xFFA9DCC6)),
    Variant("Steel", Color(0xFF9BA2AA)),
    Variant("Carbon", Color(0xFF26272B)),
    Variant("Walnut", Color(0xFF6B3F21)),
)

private enum class Finish { Plastic, Steel, Carbon, Walnut }

private class SaLook(
    val body: Color,
    val finish: Finish,
    /** Top PLAY bar. */
    val bar: Color,
    /** Window surround. */
    val frame: Color,
    /** Print on the body. */
    val ink: Color,
    /** Key icon color, and the lit color when active. */
    val icon: Color,
    val lit: Color,
    /** Left (window) half of the two-tone steel body. */
    val left: Color? = null,
)

private val Green = Color(0xFF6BFF5C)

private fun saLook(variant: Int, custom: Color?): SaLook {
    if (custom != null) {
        val light = custom.brightness() > 0.6f
        return SaLook(custom, Finish.Plastic, Color(0xFFFF8A1E), custom.darken(0.3f), if (light) Color(0xFF1E1E22) else Color(0xFFF2EEE6), Color(0xFFEDEDED), Green)
    }
    return when (variant.mod(SaVariants.size)) {
        1 -> SaLook(SaVariants[1].swatch, Finish.Plastic, Color(0xFFFF8A1E), Color(0xFF2A0B0D), Color(0xFFE9D8C8), Color(0xFF59E04A), Green)
        2 -> SaLook(SaVariants[2].swatch, Finish.Plastic, Color(0xFFFF8A1E), Color(0xFFF4A3B6), Color(0xFF26443A), Color(0xFFEDEDED), Green)
        3 -> SaLook(SaVariants[3].swatch, Finish.Steel, Color(0xFFF3F3F0), Color(0xFF1D3F78), Color(0xFF15171B), Color(0xFFEDEDED), Green, left = Color(0xFF2F5FA6))
        4 -> SaLook(SaVariants[4].swatch, Finish.Carbon, Color(0xFFFF8A1E), Color(0xFF0E0E10), Color(0xFFD9D9DC), Color(0xFFEDEDED), Green)
        5 -> SaLook(SaVariants[5].swatch, Finish.Walnut, Color(0xFFFF8A1E), Color(0xFF2A170B), Color(0xFFF1E3CC), Color(0xFFEDEDED), Green)
        else -> SaLook(SaVariants[0].swatch, Finish.Plastic, Color(0xFFFF8A1E), Color(0xFF6E0E15), Color(0xFFF7EBDD), Color(0xFFEDEDED), Green)
    }
}

/** Device geometry in canvas px: body sits at [pad] inside a canvas of [cw] × [ch] (room for shadow and protruding parts). */
/** [compact] = the home-screen widget: a wider cassette window and a slimmer strip so the label reads at that size. */
private class SaGeo(val bw: Float, tall: Float = bw / ASPECT, val compact: Boolean = false) {
    /** Natural body height; the real one ([bh]) may be taller to fill the screen. */
    val n = bw / ASPECT
    val bh = maxOf(tall, n)
    val pad = bw * PAD
    val cw = bw + 2 * pad
    val ch = bh + 2 * pad
    fun x(f: Float) = pad + f * bw
    /** Anchored to the top edge (natural proportions). */
    fun y(f: Float) = pad + f * n
    /** Anchored to the bottom edge. */
    fun yb(f: Float) = pad + bh - (1f - f) * n
    fun r(l: Float, t: Float, rr: Float, b: Float) = Rect(x(l), y(t), x(rr), yb(b))
    val body = r(0f, 0f, 1f, 1f)
    // the window shrink-wraps a real-proportioned cassette; spare height becomes a second grille below it
    val window: Rect = run {
        val wl = x(if (compact) 0.05f else 0.075f); val wr = x(if (compact) 0.745f else 0.635f); val wt = y(0.19f)
        val cassH = (wr - wl - bw * 0.052f) * 1.94f
        Rect(wl, wt, wr, minOf(yb(0.87f), wt + cassH + bw * 0.044f))
    }
    val cassette = Rect(window.left + bw * 0.03f, window.top + bw * 0.022f, window.right - bw * 0.022f, window.bottom - bw * 0.022f)
    val specY = window.bottom + 0.035f * n
    val grille: Rect? = Rect(window.left, specY + 0.06f * n, window.right, yb(0.955f)).takeIf { it.height > bw * 0.12f }
    val panel = r(0.82f, 0.225f, 0.96f, 0.81f)
    val keys: List<Rect> = run {
        val k = bw * 0.108f
        val inner = panel.height - bw * 0.06f
        val gap = (inner - 6 * k) / 5
        List(6) { i -> val t = panel.top + bw * 0.03f + i * (k + gap); Rect(panel.center.x - k / 2, t, panel.center.x + k / 2, t + k) }
    }
    val speaker = Rect(x(0.80f), yb(0.84f), x(0.96f), yb(0.955f))
    val strip = if (compact) r(0.762f, 0.06f, 0.80f, 0.95f) else r(0.665f, 0.06f, 0.735f, 0.95f)
    /** Knurled MODE cap sticking out of the top-left. */
    val cap = Rect(x(0.08f), y(0f) - bw * 0.05f, x(0.25f), y(0f) + bw * 0.012f)
    /** PLAY bar on the top edge. */
    val bar = Rect(x(0.46f), y(0f) - bw * 0.04f, x(0.78f), y(0f) + bw * 0.008f)
    /** Volume wheel poking out of the right edge. */
    val wheel = Rect(x(1f) - bw * 0.02f, y(0.38f), x(1f) + bw * 0.035f, y(0.6f))
    val wheelTouch = Rect(wheel.left - bw * 0.06f, wheel.top, wheel.right + bw * 0.01f, wheel.bottom)

    // ---- the cassette, laid on its side (long axis vertical); everything relative to [cassette]
    private val cl = cassette
    private fun cx(f: Float) = cl.left + f * cl.width
    private fun cy(f: Float) = cl.top + f * cl.height
    val label = Rect(cx(0.11f), cy(0.03f), cx(0.95f), cy(0.97f))
    val reelWin = Rect(cx(0.47f), cy(0.11f), cx(0.87f), cy(0.89f))
    val reelA = Offset(cx(0.67f), cy(0.25f))
    val reelB = Offset(cx(0.67f), cy(0.75f))
    val tapeWin = Rect(cx(0.55f), cy(0.36f), cx(0.79f), cy(0.64f))
    val art: Rect = run { val s = cl.width * 0.29f; Rect(cx(0.15f), cy(0.06f), cx(0.15f) + s, cy(0.06f) + s) }
}

val SideASkin = Skin(
    id = "sidea",
    name = "Side A 82",
    inspiredBy = "Upright cassette player",
    era = "80s",
    variants = SaVariants,
    device = { env -> SideADevice(env) },
    widgetLayout = { w, h -> saWidgetGeo(w, h) },
    widget = { f -> drawSaWidget(f) },
    tips = listOf(
        "Tap the cassette window to pick songs from your phone.",
        "The six keys: ◀◀ previous, ▶ play / pause, ▶▶ next, ■ stop, then SHUFFLE and REPEAT.",
        "The orange bar on top also plays / pauses. Roll the VOLUME wheel on the right edge.",
        "The knurled MODE cap at the top left opens the theme menu.",
        "Tap the cover printed on the cassette label to see the original image.",
    ),
    widgetAnim = WidgetAnim({ g, _, _ -> g.screen }, frames = 8, dt = 0.1f),
)

// ------------------------------------------------------------------ app

@Composable
private fun SideADevice(env: SkinEnv) {
    val np = env.np
    val look = saLook(env.variant, env.custom)
    val pos by rememberLivePositionState(np)
    val clock = rememberMusicClock(np.isPlaying, spinUpSeconds = 0.4f)
    val swap = rememberTapeSwap(np)
    val d = LocalDensity.current
    val flags by com.retrodeck.app.SkinPrefs.flags.collectAsState()
    val classic = "sa_full" !in flags
    BoxWithConstraints(Modifier.fillMaxSize().drawBehind { drawBackdrop() }) {
        val sw = constraints.maxWidth.toFloat()
        val sh = constraints.maxHeight.toFloat()
        val rotated = env.form is Form.Landscape || sw > sh * 1.05f
        val availH = (env.form as? Form.Tabletop)?.hingeTop ?: sh
        // width fills the short side (the body's margins are just its shadow and the bits that stick out);
        // in full-height mode the body then stretches along the long side, in classic it keeps its proportions
        val across = if (rotated) sh else sw
        val along = if (rotated) sw else availH
        val margin = 0.045f
        val bw = min(across * 0.99f / (1f + 2 * margin), along * 0.985f / (1f / ASPECT + 2 * margin))
        val tall = if (classic) bw / ASPECT else along * 0.985f - 2 * bw * margin
        val G = remember(bw, tall) { SaGeo(bw, tall) }
        val cx = sw / 2
        val cy = if (rotated) sh / 2 else availH / 2
        // local canvas px -> screen px (for the first-visit tips)
        fun toScreen(r: Rect): Rect {
            fun pt(x: Float, y: Float): Offset {
                val dx = x - G.cw / 2
                val dy = y - G.ch / 2
                return if (rotated) Offset(cx - dy, cy + dx) else Offset(cx + dx, cy + dy)
            }
            val a = pt(r.left, r.top)
            val b = pt(r.right, r.bottom)
            return Rect(min(a.x, b.x), min(a.y, b.y), maxOf(a.x, b.x), maxOf(a.y, b.y))
        }
        Box(
            Modifier
                .layout { m, c ->
                    val p = m.measure(Constraints.fixed(G.cw.roundToInt(), G.ch.roundToInt()))
                    layout(c.maxWidth, c.maxHeight) { p.place((cx - G.cw / 2).roundToInt(), (cy - G.ch / 2).roundToInt()) }
                }
                .graphicsLayer { rotationZ = if (rotated) 90f else 0f },
        ) {
            val scope = remember(G, d) { DeviceScope(G.cw, G.ch, 0f, 0f, 0f, 0f, d) }
            with(scope) {
                Canvas(Modifier.at(Rect(0f, 0f, G.cw, G.ch))) { drawSaBody(G, look, np.isPlaying) }
                Canvas(Modifier.at(G.window)) {
                    translate(-G.window.left, -G.window.top) {
                        val prog = if (np.durationMs > 0) pos.toFloat() / np.durationMs else 0f
                        swap.draw(this, G.window) { n -> drawSaCassette(G, n, if (n === np) prog else 0.9f, clock.t, env.rawArt) }
                        drawSaGlass(G, look)
                    }
                }
                // the cassette window opens your music; the printed cover on it flips the art (below, on top)
                LibraryTapZone(env, G.window, onScreen = toScreen(G.window), caption = Rect(G.window.right - G.bw * 0.22f, G.specY - G.bw * 0.035f, G.window.right, G.specY + G.bw * 0.012f))
                // tap the printed cover to flip between label print and the original image
                val view = LocalView.current
                Box(Modifier.at(G.art).pointerInput(env.actions) {
                    detectTapGestures {
                        com.retrodeck.app.ui.render.TactileEngine.playPress(view)
                        env.actions.toggleRawArt()
                    }
                })
                LaunchedEffect(G, rotated) { env.onArtAnchor(CoachTarget(toScreen(G.art), SpotShape.RoundRect(0.08f))) }

                val keyActs = listOf<() -> Unit>(
                    { env.actions.previous() }, { env.actions.playPause() }, { env.actions.next() },
                    { env.actions.stop() }, { env.actions.toggleShuffle() }, { env.actions.cycleRepeat() },
                )
                G.keys.indices.forEach { i ->
                    val k = G.keys[if (rotated) 5 - i else i]
                    val active = when (i) { 1 -> np.isPlaying; 4 -> np.shuffle; 5 -> np.repeat.ordinal > 0; else -> false }
                    Pressable(keyActs[i], Modifier.at(k)) { pressed ->
                        drawSaKey(i, Rect(Offset.Zero, size), look, pressed, active, np.repeat.ordinal == 2, rotated)
                    }
                }
                Pressable({ env.actions.playPause() }, Modifier.at(G.bar.inflate(G.bw * 0.02f))) { pressed ->
                    translate(G.bw * 0.02f, G.bw * 0.02f) { drawSaBar(Rect(Offset.Zero, G.bar.size), look, pressed) }
                }
                Pressable({ env.actions.openMenu() }, Modifier.at(G.cap.inflate(G.bw * 0.03f))) { pressed ->
                    translate(G.bw * 0.03f, G.bw * 0.03f) { drawSaCap(Rect(Offset.Zero, G.cap.size), pressed) }
                }
                LaunchedEffect(G, rotated) { env.onMenuAnchor(CoachTarget(toScreen(G.cap), SpotShape.RoundRect(0.22f))) }
                SaWheel(Modifier.at(G.wheelTouch), G) { dir -> if (dir > 0) env.actions.volumeUp() else env.actions.volumeDown() }
            }
        }
    }
}

/** Dark felt-ish surface with a soft pool of light. */
private fun DrawScope.drawBackdrop() {
    drawRect(Color(0xFF111113))
    drawRect(Textures.grainBrush, alpha = 0.35f, blendMode = BlendMode.Overlay)
    drawRect(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.07f), Color.Transparent), Offset(size.width * 0.45f, size.height * 0.38f), size.maxDimension * 0.7f))
    drawRect(Brush.radialGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.55f)), center, size.maxDimension * 0.75f))
}

// ------------------------------------------------------------------ body

private val carbonBrush: ShaderBrush by lazy {
    val n = 16
    val bmp = Bitmap.createBitmap(n * 2, n * 2, Bitmap.Config.ARGB_8888)
    for (y in 0 until n * 2) for (x in 0 until n * 2) {
        val horiz = ((x / n) + (y / n)) % 2 == 0
        val u = if (horiz) (y % n) / n.toFloat() else (x % n) / n.toFloat()
        val along = if (horiz) (x % n) / n.toFloat() else (y % n) / n.toFloat()
        val v = (34 + 40 * sin(u * Math.PI).toFloat() * (0.75f + 0.25f * sin(along * Math.PI).toFloat())).toInt().coerceIn(0, 255)
        bmp.setPixel(x, y, android.graphics.Color.rgb(v, v, (v * 1.05f).toInt().coerceAtMost(255)))
    }
    ShaderBrush(ImageShader(bmp.asImageBitmap(), TileMode.Repeated, TileMode.Repeated))
}

private val woodBrush: ShaderBrush by lazy {
    val w = 256
    val h = 512
    val rnd = kotlin.random.Random(7)
    val phases = FloatArray(6) { rnd.nextFloat() * 6.28f }
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    for (y in 0 until h) for (x in 0 until w) {
        // grain runs along the device's long axis; wobble so it looks cut from a plank
        val xx = x + 9f * sin(y * 0.012f + phases[0]) + 4f * sin(y * 0.041f + x * 0.02f + phases[1])
        val ring = sin(xx * 0.21f + 2.2f * sin(xx * 0.031f + phases[2])) * 0.5f + 0.5f
        val fine = sin(xx * 1.7f + phases[3]) * 0.5f + 0.5f
        val pore = if (rnd.nextFloat() < 0.012f) 0.55f else 1f
        val t = (0.55f * ring + 0.15f * fine) * pore
        val r = (118 - 62 * t).toInt().coerceIn(0, 255)
        val g = (70 - 40 * t).toInt().coerceIn(0, 255)
        val b = (38 - 22 * t).toInt().coerceIn(0, 255)
        bmp.setPixel(x, y, android.graphics.Color.rgb(r, g, b))
    }
    ShaderBrush(ImageShader(bmp.asImageBitmap(), TileMode.Mirror, TileMode.Mirror))
}

private fun DrawScope.drawSaBody(G: SaGeo, look: SaLook, playing: Boolean) {
    val bw = G.bw
    val shell = rrect(G.body, bw * 0.05f)
    // contact + cast shadow on the surface
    dropShadow(shell, Color.Black.copy(alpha = 0.75f), blur = bw * 0.05f, dx = bw * 0.012f, dy = bw * 0.03f)
    dropShadow(shell, Color.Black.copy(alpha = 0.5f), blur = bw * 0.012f, dy = bw * 0.006f)
    // parts sticking out of the top and right edge sit *behind* the front shell: draw their housings first
    drawSaBarSlot(G, look)
    // side wall (thickness peeking below the front face)
    drawPath(rrect(G.body.translate(0f, bw * 0.012f), bw * 0.05f), look.body.darken(0.55f))
    // front face
    when (look.finish) {
        Finish.Plastic -> plastic(shell, look.body, light = 0.12f, grain = 0.35f, gloss = 0.14f)
        Finish.Carbon -> {
            drawPath(shell, look.body)
            drawPath(shell, carbonBrush)
            drawPath(shell, Brush.linearGradient(listOf(Color.White.copy(alpha = 0.16f), Color.Transparent, Color.White.copy(alpha = 0.06f), Color.Transparent), G.body.topLeft, G.body.bottomRight))
        }
        Finish.Walnut -> {
            drawPath(shell, woodBrush)
            drawPath(shell, Textures.grainBrush, alpha = 0.2f, blendMode = BlendMode.Overlay)
            // satin varnish
            drawPath(shell, Brush.linearGradient(listOf(Color.White.copy(alpha = 0.14f), Color.Transparent, Color.Black.copy(alpha = 0.18f)), G.body.topLeft, G.body.bottomRight))
        }
        Finish.Steel -> {
            brushedMetal(shell, look.body, 0.7f)
            // anodized blue half that carries the cassette window
            clipPath(shell) {
                val split = G.x(0.65f)
                val blue = rrect(Rect(G.body.left, G.body.top, split, G.body.bottom), 0f)
                brushedMetal(blue, look.left ?: look.body, 0.6f)
                drawLine(Color.Black.copy(alpha = 0.55f), Offset(split, G.body.top), Offset(split, G.body.bottom), bw * 0.004f)
                drawLine(Color.White.copy(alpha = 0.35f), Offset(split + bw * 0.004f, G.body.top), Offset(split + bw * 0.004f, G.body.bottom), bw * 0.002f)
            }
        }
    }
    // rounded edge: light catches the top/left, falls off bottom/right
    drawPath(shell, Brush.linearGradient(listOf(Color.White.copy(alpha = 0.55f), Color.White.copy(alpha = 0.1f), Color.Black.copy(alpha = 0.45f)), G.body.topLeft, G.body.bottomRight), style = Stroke(bw * 0.008f))
    bevel(shell, bw * 0.012f, 0.35f, 0.4f)

    // ---- top: brand (the steel model's window half is blue, so it gets light print)
    val ink = look.ink
    val inkL = if (look.left != null) Color(0xFFEEF2F7) else ink
    text("SIDE A", G.x(0.085f), G.y(0.085f), bw * 0.085f, inkL, Faces.sansBlackItalic, spacing = 0.04f, emboss = 1.4f)
    text("82", G.x(0.085f) + com.retrodeck.app.ui.render.measureText("SIDE A ", bw * 0.085f, Faces.sansBlackItalic, 0.04f), G.y(0.085f), bw * 0.04f, look.bar.takeIf { look.finish != Finish.Steel } ?: Color(0xFFE23A2E), Faces.sansBlackItalic)
    text("STEREO CASSETTE PLAYER", G.x(0.088f), G.y(0.115f), bw * 0.026f, inkL.copy(alpha = 0.85f), Faces.sansBold, spacing = 0.16f)
    text("MODE", G.cap.center.x, G.y(0.03f), bw * 0.022f, inkL.copy(alpha = 0.8f), Faces.sansBold, Align.Center, spacing = 0.2f)
    text("PLAY", G.bar.center.x, G.y(0.03f), bw * 0.022f, inkL.copy(alpha = 0.8f), Faces.sansBold, Align.Center, spacing = 0.2f)
    // tape-running lamp
    val lamp = Offset(G.x(0.585f), G.y(0.105f))
    drawCircle(Color.Black.copy(alpha = 0.55f), bw * 0.016f, lamp)
    drawCircle(if (playing) Color(0xFFFF3B2F) else Color(0xFF4A1210), bw * 0.011f, lamp)
    if (playing) glow(lamp, bw * 0.05f, Color(0xFFFF3B2F).copy(alpha = 0.35f))
    drawCircle(Color.White.copy(alpha = 0.6f), bw * 0.003f, lamp + Offset(-bw * 0.004f, -bw * 0.004f))
    text("RUN", lamp.x, lamp.y + bw * 0.04f, bw * 0.018f, inkL.copy(alpha = 0.75f), Faces.sansBold, Align.Center, spacing = 0.15f)

    // ---- window surround: a molded lip around the smoked door
    val lip = rrect(G.window.inflate(bw * 0.016f), bw * 0.03f)
    dropShadow(lip, Color.Black.copy(alpha = 0.35f), blur = bw * 0.01f, dy = bw * 0.004f)
    drawPath(lip, Brush.linearGradient(listOf(look.frame.lighten(0.25f), look.frame, look.frame.darken(0.35f)), G.window.topLeft, G.window.bottomRight))
    drawPath(lip, Textures.grainBrush, alpha = 0.25f, blendMode = BlendMode.Overlay)
    bevel(lip, bw * 0.006f, 0.4f, 0.4f)
    val well = rrect(G.window, bw * 0.02f)
    drawPath(well, Color(0xFF0B0B0D))
    // under-window spec line
    text("NORMAL · CrO2 · METAL", G.window.left + bw * 0.01f, G.specY, bw * 0.022f, inkL.copy(alpha = 0.8f), Faces.sansBold, spacing = 0.16f)
    text(if (G.compact) "AUTO STOP" else "♫ MY MUSIC", G.window.right - bw * 0.01f, G.specY, bw * 0.022f, inkL.copy(alpha = 0.8f), Faces.sansBold, Align.Right, spacing = 0.16f)
    text("⏏ PUSH OPEN", G.window.left + bw * 0.01f, G.specY + 0.035f * G.n, bw * 0.019f, inkL.copy(alpha = 0.6f), Faces.sansBold, spacing = 0.16f)

    // ---- chrome divider strip with a chamfered top
    val s = G.strip
    val strip = Path().apply {
        moveTo(s.left, s.top + s.width); lineTo(s.right, s.top); lineTo(s.right, s.bottom - s.width * 0.3f)
        quadraticBezierTo(s.right, s.bottom, s.right - s.width * 0.3f, s.bottom); lineTo(s.left + s.width * 0.3f, s.bottom)
        quadraticBezierTo(s.left, s.bottom, s.left, s.bottom - s.width * 0.3f); close()
    }
    dropShadow(strip, Color.Black.copy(alpha = 0.45f), blur = bw * 0.008f, dx = bw * 0.003f, dy = bw * 0.004f)
    drawPath(strip, Brush.horizontalGradient(listOf(Color(0xFF8E949C), Color.White, Color(0xFFC9CED5), Color(0xFF7D838B), Color(0xFFE8EBEE)), s.left, s.right))
    drawPath(strip, Textures.brushedBrush, alpha = 0.35f, blendMode = BlendMode.Overlay)
    bevel(strip, bw * 0.003f, 0.6f, 0.5f)
    // engraved along the strip
    rotate(-90f, Offset(s.center.x, s.center.y)) {
        val tx = s.center.x
        text("AUTO REVERSE  ·  2 HEAD  ·  STEREO", tx, s.center.y + bw * (if (G.compact) 0.008f else 0.011f), bw * (if (G.compact) 0.022f else 0.03f), Color(0xFF3A3E44), Faces.sansBold, Align.Center, spacing = 0.18f, emboss = 0.8f)
    }

    // ---- direction lamps (tape direction): ▲ forward lit while playing
    val ax = G.x(if (G.compact) 0.89f else 0.778f)
    fun tri(c: Offset, up: Boolean, col: Color) = drawPath(Path().apply {
        val r = bw * 0.017f
        if (up) { moveTo(c.x, c.y - r); lineTo(c.x + r, c.y + r * 0.8f); lineTo(c.x - r, c.y + r * 0.8f) } else { moveTo(c.x, c.y + r); lineTo(c.x + r, c.y - r * 0.8f); lineTo(c.x - r, c.y - r * 0.8f) }
        close()
    }, col)
    val up = Offset(ax, G.y(0.10f))
    val dn = Offset(ax, G.y(0.145f))
    tri(up + Offset(0f, 1.5f), true, Color.Black.copy(alpha = 0.5f))
    tri(up, true, if (playing) Green else Color(0xFF1F3A1C))
    if (playing) glow(up, bw * 0.045f, Green.copy(alpha = 0.3f))
    tri(dn + Offset(0f, 1.5f), false, Color.Black.copy(alpha = 0.5f))
    tri(dn, false, Color(0xFF3A1A12))
    text("DIR", ax, G.y(0.18f), bw * 0.018f, ink.copy(alpha = 0.75f), Faces.sansBold, Align.Center, spacing = 0.15f)

    // ---- key panel: a black inset carrying the six keys
    val pnl = rrect(G.panel, bw * 0.025f)
    dropShadow(pnl, Color.White.copy(alpha = 0.12f), blur = bw * 0.004f, dy = bw * 0.004f)
    drawPath(pnl, Brush.verticalGradient(listOf(Color(0xFF1B1B1E), Color(0xFF0C0C0E)), G.panel.top, G.panel.bottom))
    innerShadow(pnl, Color.Black, blur = bw * 0.012f, dy = bw * 0.006f)
    // ---- second (left) speaker grille when the body is stretched tall
    G.grille?.let { gr ->
        val gp = rrect(gr, bw * 0.03f)
        drawPath(gp, look.body.darken(0.35f))
        innerShadow(gp, Color.Black.copy(alpha = 0.7f), blur = bw * 0.01f, dy = bw * 0.005f)
        speakerHoles(gr.deflate(bw * 0.02f), bw * 0.028f, bw * 0.0075f, look.body, diagonal = true)
        drawPath(gp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.06f), Color.Transparent), gr.top, gr.bottom))
    }
    // ---- speaker grille
    val spk = rrect(G.speaker, bw * 0.02f)
    drawPath(spk, look.body.darken(0.35f))
    innerShadow(spk, Color.Black.copy(alpha = 0.7f), blur = bw * 0.008f, dy = bw * 0.004f)
    speakerHoles(G.speaker.deflate(bw * 0.012f), bw * 0.024f, bw * 0.0065f, look.body)
    text("SPEAKER", G.speaker.center.x, G.speaker.top - bw * 0.012f, bw * 0.018f, ink.copy(alpha = 0.7f), Faces.sansBold, Align.Center, spacing = 0.2f)

    // ---- volume wheel housing + label
    rotate(-90f, Offset(G.x(0.985f), G.y(0.7f))) {
        text("VOLUME", G.x(0.985f), G.y(0.7f) + bw * 0.008f, bw * 0.021f, ink.copy(alpha = 0.85f), Faces.sansBold, Align.Center, spacing = 0.2f)
    }
    // rear wheel body (the part in front is drawn by the control)
    screwsOf(G).forEach { screw(it, bw * 0.014f) }
}

private fun screwsOf(G: SaGeo) = listOf(Offset(G.x(0.035f), G.y(0.03f)), Offset(G.x(0.965f), G.y(0.03f)), Offset(G.x(0.035f), G.yb(0.97f)), Offset(G.x(0.72f), G.yb(0.975f)))

/** The dark slot the PLAY bar and MODE cap rise out of (behind the shell). */
private fun DrawScope.drawSaBarSlot(G: SaGeo, look: SaLook) {
    val bw = G.bw
    drawPath(rrect(Rect(G.bar.left - bw * 0.006f, G.bar.top + bw * 0.01f, G.bar.right + bw * 0.006f, G.body.top + bw * 0.02f), bw * 0.01f), Color(0xFF0E0E10))
    drawPath(rrect(Rect(G.wheel.left, G.wheel.top - bw * 0.01f, G.wheel.right - bw * 0.01f, G.wheel.bottom + bw * 0.01f), bw * 0.012f), Color(0xFF0E0E10))
    drawPath(rrect(Rect(G.cap.left + bw * 0.01f, G.cap.top + bw * 0.02f, G.cap.right - bw * 0.01f, G.body.top + bw * 0.02f), bw * 0.01f), look.body.darken(0.6f))
}

/** Square rubber-topped key with its function printed on it. */
private fun DrawScope.drawSaKey(i: Int, r: Rect, look: SaLook, pressed: Boolean, active: Boolean, one: Boolean, upright: Boolean) {
    val k = r.width
    val travel = if (pressed) k * 0.05f else if (active && i == 1) k * 0.025f else 0f
    val skirt = rrect(r.deflate(k * 0.02f).translate(0f, k * 0.04f), k * 0.12f)
    drawPath(skirt, Color.Black.copy(alpha = 0.85f))
    val faceR = r.deflate(k * 0.04f).translate(0f, travel)
    val face = rrect(faceR, k * 0.11f)
    drawPath(face, Brush.verticalGradient(listOf(Color(0xFF3A3A3F), Color(0xFF222225), Color(0xFF18181A)), faceR.top, faceR.bottom))
    drawPath(face, Textures.grainBrush, alpha = 0.45f, blendMode = BlendMode.Overlay)
    // soft rubber sheen + edge
    drawPath(face, Brush.radialGradient(listOf(Color.White.copy(alpha = if (pressed) 0.04f else 0.1f), Color.Transparent), faceR.topLeft + Offset(k * 0.3f, k * 0.25f), k * 0.7f))
    drawPath(face, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.25f), Color.Black.copy(alpha = 0.5f)), faceR.top, faceR.bottom), style = Stroke(k * 0.02f))
    if (active && i == 1) drawPath(rrect(faceR.deflate(k * 0.035f), k * 0.09f), look.lit.copy(alpha = 0.9f), style = Stroke(k * 0.025f))
    val col = if (active) look.lit else look.icon
    val c = faceR.center
    rotate(if (upright) -90f else 0f, c) {
        val ic = c + Offset(0f, -k * 0.08f)
        val s = k * 0.36f
        when (i) {
            0 -> { triangle(ic + Offset(s * 0.1f, 0f), s * 0.42f, false, col); triangle(ic + Offset(-s * 0.32f, 0f), s * 0.42f, false, col) }
            1 -> {
                triangle(ic + Offset(-s * 0.28f, 0f), s * 0.42f, true, col)
                drawRect(col, Offset(ic.x + s * 0.12f, ic.y - s * 0.32f), Size(s * 0.12f, s * 0.64f))
                drawRect(col, Offset(ic.x + s * 0.32f, ic.y - s * 0.32f), Size(s * 0.12f, s * 0.64f))
            }
            2 -> { triangle(ic + Offset(-s * 0.1f, 0f), s * 0.42f, true, col); triangle(ic + Offset(s * 0.32f, 0f), s * 0.42f, true, col) }
            3 -> drawRect(col, Offset(ic.x - s * 0.3f, ic.y - s * 0.3f), Size(s * 0.6f, s * 0.6f))
            4 -> shuffleIcon(ic, s * 0.95f, col)
            else -> repeatIcon(ic, s * 0.95f, col, one)
        }
        if (active && i != 1) glow(ic, s, look.lit.copy(alpha = 0.18f))
        val cap = listOf("PREV", "PLAY", "NEXT", "STOP", "SHUF", if (one) "RPT 1" else "RPT")[i]
        text(cap, c.x, c.y + k * 0.33f, k * 0.15f, col.copy(alpha = 0.85f), Faces.condensed, Align.Center, spacing = 0.06f)
    }
}

private fun DrawScope.triangle(c: Offset, r: Float, right: Boolean, col: Color) = drawPath(Path().apply {
    if (right) { moveTo(c.x + r * 0.8f, c.y); lineTo(c.x - r * 0.6f, c.y - r); lineTo(c.x - r * 0.6f, c.y + r) } else { moveTo(c.x - r * 0.8f, c.y); lineTo(c.x + r * 0.6f, c.y - r); lineTo(c.x + r * 0.6f, c.y + r) }
    close()
}, col)

/** The PLAY bar rising out of the top edge. */
private fun DrawScope.drawSaBar(r: Rect, look: SaLook, pressed: Boolean) {
    val d = if (pressed) r.height * 0.35f else 0f
    val b = Rect(r.left, r.top + d, r.right, r.bottom)
    val p = rrect(b, r.height * 0.3f, r.height * 0.3f, 0f, 0f)
    drawPath(p, Brush.verticalGradient(listOf(look.bar.lighten(0.35f), look.bar, look.bar.darken(0.35f)), b.top, b.bottom))
    drawPath(p, Textures.grainBrush, alpha = 0.3f, blendMode = BlendMode.Overlay)
    drawLine(Color.White.copy(alpha = 0.6f), Offset(b.left + r.height * 0.3f, b.top + 1.5f), Offset(b.right - r.height * 0.3f, b.top + 1.5f), 1.5f)
    // grip ridges
    for (j in 0..6) {
        val x = b.left + b.width * (0.3f + j * 0.066f)
        drawLine(look.bar.darken(0.4f), Offset(x, b.top + b.height * 0.25f), Offset(x, b.top + b.height * 0.6f), r.height * 0.06f)
    }
}

/** Knurled cylindrical cap on the top-left corner (opens the theme menu). */
private fun DrawScope.drawSaCap(r: Rect, pressed: Boolean) {
    val d = if (pressed) r.height * 0.25f else 0f
    val b = Rect(r.left, r.top + d, r.right, r.bottom)
    val p = rrect(b, r.height * 0.2f, r.height * 0.2f, 0f, 0f)
    clipPath(p) {
        drawRect(Brush.horizontalGradient(listOf(Color(0xFF55595F), Color(0xFFE9ECEF), Color(0xFFB8BDC3), Color(0xFF6A6F76), Color(0xFF3A3D42)), b.left, b.right))
        val pitch = b.width / 18f
        var x = b.left
        while (x < b.right) {
            val nx = ((x - b.left) / b.width - 0.5f) * 2f
            val a = (1f - abs(nx)).coerceIn(0.1f, 1f)
            drawLine(Color.Black.copy(alpha = 0.4f * a), Offset(x, b.top), Offset(x, b.bottom), pitch * 0.35f)
            x += pitch
        }
    }
    drawLine(Color.White.copy(alpha = 0.7f), Offset(b.left + b.width * 0.15f, b.top + 1.2f), Offset(b.right - b.width * 0.15f, b.top + 1.2f), 1.2f)
}

/** Edge-mounted knurled volume wheel; drag along it. */
@Composable
private fun SaWheel(modifier: Modifier, G: SaGeo, onStep: (Int) -> Unit) {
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
                // the wheel sits at the right of the touch area
                val wr = Rect(size.width - G.wheel.width - (G.wheelTouch.right - G.wheel.right), 0f, size.width - (G.wheelTouch.right - G.wheel.right), size.height)
                drawSaWheel(wr, offset)
            },
    )
}

private fun DrawScope.drawSaWheel(wr: Rect, offset: Float) {
    val p = rrect(wr, wr.width * 0.35f)
    dropShadow(p, Color.Black.copy(alpha = 0.6f), blur = wr.width * 0.3f, dx = wr.width * 0.15f, dy = wr.width * 0.2f)
    clipPath(p) {
        drawRect(Brush.horizontalGradient(listOf(Color(0xFF2A2B2F), Color(0xFF9FA4AA), Color(0xFF3A3B40)), wr.left, wr.right), wr.topLeft, wr.size)
        val pitch = wr.width * 0.28f
        var y = wr.top + (offset % pitch) - pitch
        while (y < wr.bottom + pitch) {
            val ny = ((y - wr.top) / wr.height).coerceIn(0f, 1f)
            val shade = (1f - abs(ny - 0.5f) * 1.7f).coerceAtLeast(0.05f)
            drawLine(Color.Black.copy(alpha = 0.55f * shade), Offset(wr.left, y), Offset(wr.right, y), pitch * 0.35f)
            drawLine(Color.White.copy(alpha = 0.3f * shade), Offset(wr.left, y + pitch * 0.35f), Offset(wr.right, y + pitch * 0.35f), pitch * 0.12f)
            y += pitch
        }
        drawRect(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.6f), Color.Transparent, Color.Transparent, Color.Black.copy(alpha = 0.6f)), wr.top, wr.bottom), wr.topLeft, wr.size)
    }
}

// ------------------------------------------------------------------ cassette

/** The cassette (on its side) seen through the door. [progress] moves tape between the reels; [t] spins the hubs. */
private fun DrawScope.drawSaCassette(G: SaGeo, np: NowPlaying, progress: Float, t: Float, raw: Boolean) {
    val bw = G.bw
    val c = G.cassette
    val st = TapeStyles.of(np)
    // inside of the deck
    drawRect(Brush.verticalGradient(listOf(Color(0xFF17171A), Color(0xFF0C0C0E)), G.window.top, G.window.bottom), G.window.topLeft, G.window.size)
    // pressure pad side / heads hint on the left
    drawRect(Color(0xFF2A2A2E), Offset(G.window.left, c.top + c.height * 0.3f), Size(c.left - G.window.left, c.height * 0.4f))
    // shell
    val shell = rrect(c, bw * 0.018f)
    dropShadow(shell, Color.Black.copy(alpha = 0.8f), blur = bw * 0.014f, dx = bw * 0.004f, dy = bw * 0.006f)
    drawPath(shell, Brush.horizontalGradient(listOf(st.shellTop, st.shellMid, st.shellTop), c.left, c.right))
    drawPath(shell, Textures.grainBrush, alpha = 0.4f, blendMode = BlendMode.Overlay)
    // head-opening edge (left): trapezoid with capstan holes + the tape running across
    val trap = Path().apply {
        moveTo(c.left, c.top + c.height * 0.14f); lineTo(c.left + c.width * 0.09f, c.top + c.height * 0.2f)
        lineTo(c.left + c.width * 0.09f, c.top + c.height * 0.8f); lineTo(c.left, c.top + c.height * 0.86f); close()
    }
    drawPath(trap, Color(0xFF34343A))
    bevel(trap, 1.5f, 0.25f, 0.4f)
    listOf(0.3f, 0.5f, 0.7f).forEach { f -> drawCircle(Color.Black, c.width * 0.022f, Offset(c.left + c.width * 0.05f, c.top + c.height * f)) }
    drawLine(Color(0xFF3B2416), Offset(c.left + c.width * 0.012f, c.top + c.height * 0.16f), Offset(c.left + c.width * 0.012f, c.top + c.height * 0.84f), c.width * 0.012f)

    // ---- paper label
    val L = G.label
    val lp = rrect(L, bw * 0.01f)
    drawPath(lp, st.paper)
    drawPath(lp, Textures.fibreBrush, alpha = 0.28f, blendMode = BlendMode.Overlay)
    drawTapePattern(st, L)
    // stripes down the right edge + INDEX column
    drawRect(st.stripeA, Offset(L.right - L.width * 0.075f, L.top), Size(L.width * 0.035f, L.height))
    drawRect(st.stripeB, Offset(L.right - L.width * 0.035f, L.top), Size(L.width * 0.02f, L.height))
    rotate(-90f, Offset(L.right - L.width * 0.1f, L.bottom - L.height * 0.06f)) {
        text("INDEX", L.right - L.width * 0.1f, L.bottom - L.height * 0.06f, L.width * 0.04f, st.stripeA, Faces.sansBlack, spacing = 0.2f)
    }
    // the cover, printed into the paper (or a glossy sticker when raw)
    val art = np.art?.asImageBitmap()
    val A = G.art
    if (raw) {
        dropShadow(rrect(A, 2f), Color.Black.copy(alpha = 0.4f), blur = 4f, dy = 2f)
        if (art != null) drawArtStyled(art, A) else drawArt(null, A, np.album.ifBlank { np.title })
        drawRect(Brush.linearGradient(listOf(Color.White.copy(alpha = 0.28f), Color.Transparent), A.topLeft, A.center), A.topLeft, A.size)
    } else if (art != null) {
        drawArtStyled(art, A, alpha = 0.92f, filter = desaturate(0.25f), blend = BlendMode.Multiply)
        drawRect(Textures.fibreBrush, A.topLeft, A.size, alpha = 0.35f, blendMode = BlendMode.Overlay)
        drawRect(Color(0xFF2B2B2B).copy(alpha = 0.35f), A.topLeft, A.size, style = Stroke(1f))
    } else {
        // big "A" inside a subtle ink frame where the cover goes
        drawRect(Color(0xFFD7322A).copy(alpha = 0.45f), A.topLeft, A.size, style = Stroke(1.2f))
        text("A", A.center.x, A.center.y + A.height * 0.3f, A.height * 0.8f, Color(0xFFD7322A), Faces.sansBlack, Align.Center)
    }
    // handwritten title / artist, running up the label's long side, on red rule lines
    val textTop = A.bottom + L.height * 0.03f
    val textBottom = L.bottom - L.height * 0.04f
    val pen = st.pen
    val ruleCol = st.rule
    val col1 = A.left + A.width * 0.42f
    val col2 = A.left + A.width * 0.82f
    listOf(col1, col2).forEach { x -> drawLine(ruleCol, Offset(x + 1.5f, textTop), Offset(x + 1.5f, textBottom), 1.2f) }
    drawLine(ruleCol, Offset(A.left - 1f, textTop), Offset(A.left - 1f, textBottom), 1f)
    val span = textBottom - textTop
    rotate(-90f, Offset(col1, textBottom)) {
        text(if (np.hasTrack) np.title else "Mixtape Vol. 1", col1 + L.height * 0.005f, textBottom - A.width * 0.04f, A.width * (if (G.compact) 0.36f else 0.3f), pen, Faces.cursive, maxWidth = span * 0.98f)
    }
    rotate(-90f, Offset(col2, textBottom)) {
        text(if (np.hasTrack) np.artist else "play something", col2 + L.height * 0.005f, textBottom - A.width * 0.04f, A.width * (if (G.compact) 0.27f else 0.22f), pen.copy(alpha = 0.85f), Faces.cursive, maxWidth = span * 0.98f)
    }
    // side mark + type, top of the right column
    text("A", G.reelWin.center.x, L.top + L.height * 0.06f, L.width * 0.07f, st.ink, Faces.sansBlack, Align.Center)
    text("C-60", G.reelWin.center.x, L.bottom - L.height * 0.025f, L.width * 0.045f, st.ink, Faces.sansBlack, Align.Center)

    // ---- reel window cut in the label
    val rw = G.reelWin
    val win = rrect(rw, rw.width * 0.5f)
    drawPath(win, Color(0xFF0F0F12))
    val hub = c.width * 0.085f
    val maxPack = c.width * 0.27f
    fun pack(f: Float) = sqrt(hub * hub + (maxPack * maxPack - hub * hub) * f)
    val ra = pack(1f - progress)
    val rb = pack(progress)
    clipPath(win) {
        listOf(G.reelA to ra, G.reelB to rb).forEach { (cc, rad) ->
            drawCircle(Brush.radialGradient(listOf(Color(0xFF5A3A26), Color(0xFF3C2416), Color(0xFF2A190F)), cc, rad), rad, cc)
            for (k in 1..7) drawCircle(Color.Black.copy(alpha = 0.12f), hub + (rad - hub) * k / 8f, cc, style = Stroke(0.8f))
            drawCircle(Color.White.copy(alpha = 0.08f), rad * 0.94f, cc, style = Stroke(rad * 0.05f))
        }
        // tape spanning the packs
        drawLine(Color(0xFF3B2416).copy(alpha = 0.8f), Offset(G.reelA.x - ra, G.reelA.y), Offset(G.reelB.x - rb, G.reelB.y), 1.4f)
        // smoky clear plastic of the window
        drawRect(Color(0xFF8090A8).copy(alpha = 0.08f), rw.topLeft, rw.size)
    }
    drawSaHub(G.reelA, hub, -t * 300f * (hub / ra) * 2.2f)
    drawSaHub(G.reelB, hub, -t * 300f * (hub / rb) * 2.2f)
    // the little clear window between the reels, with its 0 / 50 / 100 scale
    val tw = G.tapeWin
    drawRect(Color.White.copy(alpha = 0.06f), tw.topLeft, tw.size)
    drawRect(Color.White.copy(alpha = 0.35f), tw.topLeft, tw.size, style = Stroke(1.2f))
    for (j in 0..10) {
        val yy = tw.top + tw.height * j / 10f
        val long = j % 5 == 0
        drawLine(Color.White.copy(alpha = 0.7f), Offset(tw.right, yy), Offset(tw.right - tw.width * (if (long) 0.2f else 0.1f), yy), 1f)
        if (long) rotate(-90f, Offset(tw.right - tw.width * 0.26f, yy)) {
            text("${100 - j * 10}", tw.right - tw.width * 0.26f, yy, tw.width * 0.11f, Color.White.copy(alpha = 0.8f), Faces.sansBold, Align.Center)
        }
    }
    bevel(win, 1.5f, 0.3f, 0.5f)
    // shell screws
    listOf(Offset(c.left + c.width * 0.06f, c.top + c.height * 0.03f), Offset(c.right - c.width * 0.035f, c.top + c.height * 0.03f),
        Offset(c.left + c.width * 0.06f, c.bottom - c.height * 0.03f), Offset(c.right - c.width * 0.035f, c.bottom - c.height * 0.03f))
        .forEach { screw(it, c.width * 0.022f) }
}

private fun DrawScope.drawSaHub(c: Offset, r: Float, deg: Float) {
    drawCircle(Brush.radialGradient(listOf(Color.White, Color(0xFFD4D4D4)), c, r), r, c)
    rotate(deg, c) {
        for (i in 0 until 6) rotate(i * 60f, c) {
            drawRect(Color(0xFF2A2A2E), Offset(c.x - r * 0.11f, c.y - r * 0.98f), Size(r * 0.22f, r * 0.3f))
        }
    }
    drawCircle(Color(0xFFBDBDBD), r * 0.45f, c, style = Stroke(r * 0.1f))
}

/** Smoked door glass over the cassette. */
private fun DrawScope.drawSaGlass(G: SaGeo, look: SaLook) {
    val w = rrect(G.window, G.bw * 0.02f)
    clipPath(w) {
        drawRect(Color(0xFF1A2130).copy(alpha = 0.22f), G.window.topLeft, G.window.size)
        // long diagonal reflection streaks
        drawRect(
            Brush.linearGradient(
                listOf(Color.Transparent, Color.White.copy(alpha = 0.10f), Color.Transparent, Color.Transparent, Color.White.copy(alpha = 0.05f), Color.Transparent),
                G.window.topLeft, G.window.topLeft + Offset(G.window.width * 1.1f, G.window.height * 0.7f),
            ),
            G.window.topLeft, G.window.size,
        )
    }
    glassGlare(w, 1.1f)
    innerShadow(w, Color.Black.copy(alpha = 0.8f), blur = G.bw * 0.02f, dy = G.bw * 0.01f)
}

// ------------------------------------------------------------------ widget: the player lying on its side

private class SaXf(val G: SaGeo, val cx: Float, val cy: Float) {
    fun map(r: Rect): Rect {
        fun pt(x: Float, y: Float) = Offset(cx - (y - G.ch / 2), cy + (x - G.cw / 2))
        val a = pt(r.left, r.top)
        val b = pt(r.right, r.bottom)
        return Rect(min(a.x, b.x), min(a.y, b.y), maxOf(a.x, b.x), maxOf(a.y, b.y))
    }
}

private fun saXf(w: Float, h: Float): SaXf {
    // lying on its side: the body's width runs down the widget and its length stretches across the full width.
    // Only the volume wheel sticks out downward, so the top margin is a hairline and the bottom just fits the wheel.
    val mTop = 0.01f
    val mBot = 0.04f
    val m = 0.05f
    val bw = min(h / (1f + mTop + mBot), w * 0.99f / (1f / ASPECT + 2 * m))
    // stretch the body a little on wide widgets, but not into a long empty speaker grille
    val tall = min(w * 0.99f - 2 * bw * m, bw / ASPECT * 1.12f)
    // centred vertically when the widget is taller than the body (squarish cells)
    val top = (h - bw * (1f + mTop + mBot)) / 2f
    return SaXf(SaGeo(bw, tall, compact = true), w / 2, top + bw * (mTop + 0.5f))
}

private fun saWidgetGeo(w: Float, h: Float): WidgetGeometry {
    val x = saXf(w, h)
    return WidgetGeometry(x.map(x.G.window), listOf(5, 4, 3).map { x.G.keys[it] }.map { x.map(it.inflate(x.G.bw * 0.02f)) })
}

private fun DrawScope.drawSaWidget(f: WidgetFrame) {
    val x = saXf(size.width, size.height)
    val G = x.G
    val look = saLook(f.variant, f.custom)
    withTransform({
        translate(x.cx - G.cw / 2, x.cy - G.ch / 2)
        rotate(90f, Offset(G.cw / 2, G.ch / 2))
    }) {
        drawSaBody(G, look, f.np.isPlaying)
        drawSaCassette(G, f.np, f.np.progress(), f.t, f.rawArt)
        drawSaGlass(G, look)
        G.keys.indices.forEach { i ->
            val k = G.keys[5 - i]
            val active = when (i) { 1 -> f.np.isPlaying; 4 -> f.np.shuffle; 5 -> f.np.repeat.ordinal > 0; else -> false }
            translate(k.left, k.top) { drawSaKey(i, Rect(Offset.Zero, k.size), look, false, active, f.np.repeat.ordinal == 2, true) }
        }
        translate(G.bar.left, G.bar.top) { drawSaBar(Rect(Offset.Zero, G.bar.size), look, f.np.isPlaying) }
        translate(G.cap.left, G.cap.top) { drawSaCap(Rect(Offset.Zero, G.cap.size), false) }
        drawSaWheel(G.wheel, 0f)
    }
}

