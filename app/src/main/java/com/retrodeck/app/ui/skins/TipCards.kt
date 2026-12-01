package com.retrodeck.app.ui.skins

import android.graphics.Typeface
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import com.retrodeck.app.ui.render.Align
import com.retrodeck.app.ui.render.Faces
import com.retrodeck.app.ui.render.PixelFont
import com.retrodeck.app.ui.render.Textures
import com.retrodeck.app.ui.render.bevel
import com.retrodeck.app.ui.render.brushedMetal
import com.retrodeck.app.ui.render.darken
import com.retrodeck.app.ui.render.domeButton
import com.retrodeck.app.ui.render.dropShadow
import com.retrodeck.app.ui.render.glassGlare
import com.retrodeck.app.ui.render.glow
import com.retrodeck.app.ui.render.innerShadow
import com.retrodeck.app.ui.render.lcdGrid
import com.retrodeck.app.ui.render.lighten
import com.retrodeck.app.ui.render.measureText
import com.retrodeck.app.ui.render.pianoKey
import com.retrodeck.app.ui.render.plastic
import com.retrodeck.app.ui.render.recess
import com.retrodeck.app.ui.render.rrect
import com.retrodeck.app.ui.render.rubberPill
import com.retrodeck.app.ui.render.screw
import com.retrodeck.app.ui.render.text
import kotlin.math.min
import kotlin.random.Random

/**
 * First-visit tips drawn as a real piece of each device — the same materials, screens and buttons the
 * device itself uses — instead of a generic card.
 */
class TipLook(
    val title: String,
    val button: String,
    val accent: Color,
    /** Padding around the text, as a fraction of the card width. */
    val pad: Float,
    /** Height of the button strip, as a fraction of the card width. */
    val buttonH: Float,
    val text: TipText,
    /** Draws the device material + the "screen" the tips are printed on. */
    val panel: DrawScope.(card: Rect, content: Rect, button: Rect, body: Color) -> Unit,
    /** Draws the device's own button (label included). */
    val buttonPaint: DrawScope.(r: Rect, pressed: Boolean, label: String, body: Color) -> Unit,
    /** Optional final pass over the text (glass glare, scanlines...). */
    val overlay: (DrawScope.(content: Rect) -> Unit)? = null,
)

sealed interface TipText
/** Dot-matrix LCD text (the app's 5x7 font). */
class PixelTipText(val ink: Color, val titleInk: Color, val ghost: Color? = null, val charsPerLine: Int = 28, val glowColor: Color? = null) : TipText
/** Printed/engraved type. */
class TypeTipText(val face: Typeface, val titleFace: Typeface, val ink: Color, val titleInk: Color, val scale: Float = 0.043f, val titleScale: Float = 1.75f) : TipText

private class TipLine(val text: String, val x: Float, val y: Float, val size: Float, val title: Boolean, val accent: Boolean)

class TipLayout internal constructor(val width: Float, val height: Float, val content: Rect, val button: Rect, internal val lines: List<Any>)

/** Wraps the tips into the look's screen at [width] px and measures the card height. */
fun layoutTips(look: TipLook, skinName: String, tips: List<String>, note: String?, width: Float): TipLayout {
    val pad = width * look.pad
    val cw = width - pad * 2
    val lines = mutableListOf<TipLine>()
    var y = pad
    when (val t = look.text) {
        is PixelTipText -> {
            val px = cw / (t.charsPerLine * 6f)
            fun wrap(s: String, cols: Int): List<String> {
                val out = mutableListOf<String>(); var line = ""
                for (w in PixelFont.clean(s).split(' ')) {
                    val cand = if (line.isEmpty()) w else "$line $w"
                    if (cand.length <= cols || line.isEmpty()) line = cand else { out += line; line = w }
                }
                if (line.isNotEmpty()) out += line
                return out
            }
            val tp = px * 1.6f
            wrap(look.title, (cw / (tp * 6)).toInt()).forEach { lines += TipLine(it, pad, y, tp, true, false); y += tp * 9.5f }
            lines += TipLine(skinName.uppercase(), pad, y, px * 0.8f, false, true); y += px * 0.8f * 11f
            tips.forEach { tip ->
                wrap(tip, t.charsPerLine - 2).forEachIndexed { i, l -> lines += TipLine((if (i == 0) "> " else "  ") + l, pad, y, px, false, false); y += px * 10f }
                y += px * 3f
            }
            note?.let { n -> wrap(n, t.charsPerLine).forEach { lines += TipLine(it, pad, y, px, false, true); y += px * 10f } }
        }
        is TypeTipText -> {
            val size = width * t.scale
            val ts = size * t.titleScale
            fun wrap(s: String, w: Float, sz: Float, tf: Typeface): List<String> {
                val out = mutableListOf<String>(); var line = ""
                for (word in s.split(' ')) {
                    val cand = if (line.isEmpty()) word else "$line $word"
                    if (measureText(cand, sz, tf) <= w || line.isEmpty()) line = cand else { out += line; line = word }
                }
                if (line.isNotEmpty()) out += line
                return out
            }
            wrap(look.title, cw, ts, t.titleFace).forEach { lines += TipLine(it, pad, y + ts, ts, true, false); y += ts * 1.15f }
            lines += TipLine(skinName.uppercase(), pad, y + size * 0.9f, size * 0.75f, false, true); y += size * 1.6f
            val indent = size * 1.2f
            tips.forEach { tip ->
                wrap(tip, cw - indent, size, t.face).forEachIndexed { i, l ->
                    if (i == 0) lines += TipLine("•", pad, y + size, size, false, true)
                    lines += TipLine(l, pad + indent, y + size, size, false, false); y += size * 1.35f
                }
                y += size * 0.45f
            }
            note?.let { n -> wrap(n, cw, size * 0.92f, t.titleFace).forEach { lines += TipLine(it, pad, y + size, size * 0.92f, false, true); y += size * 1.3f } }
        }
    }
    val contentBottom = y + pad * 0.4f
    val content = Rect(pad * 0.6f, pad * 0.6f, width - pad * 0.6f, contentBottom)
    val bh = width * look.buttonH
    val button = Rect(pad, contentBottom + pad * 0.7f, width - pad, contentBottom + pad * 0.7f + bh)
    return TipLayout(width, button.bottom + pad, content, button, lines)
}

/** Paints the card: device material, screen, then the tips in the device's own lettering. */
fun DrawScope.drawTips(look: TipLook, layout: TipLayout, body: Color) {
    val card = Rect(0f, 0f, layout.width, layout.height)
    look.panel(this, card, layout.content, layout.button, body)
    @Suppress("UNCHECKED_CAST")
    val lines = layout.lines as List<TipLine>
    when (val t = look.text) {
        is PixelTipText -> with(PixelFont) {
            lines.forEach { l ->
                val ink = when { l.title -> t.titleInk; l.accent -> look.accent; else -> t.ink }
                if (t.glowColor != null) drawPixelText(l.text, Offset(l.x - l.size * 0.3f, l.y - l.size * 0.3f), l.size, t.glowColor.copy(alpha = 0.18f), dot = 1.3f)
                drawPixelText(l.text, Offset(l.x, l.y), l.size, ink, ghost = t.ghost)
            }
        }
        is TypeTipText -> lines.forEach { l ->
            val face = if (l.title) t.titleFace else if (l.accent && l.text != "•") Faces.sansBold else t.face
            val ink = when { l.title -> t.titleInk; l.accent -> look.accent; else -> t.ink }
            text(l.text, l.x, l.y, l.size, ink, face, spacing = if (l.accent && l.text != "•") 0.12f else 0f)
        }
    }
    look.overlay?.invoke(this, layout.content)
}

// ------------------------------------------------------------------ shared bits

private fun DrawScope.labelUnder(r: Rect, label: String, ink: Color, face: Typeface = Faces.sansBold) =
    text(label, r.center.x, r.bottom - r.height * 0.06f, r.height * 0.2f, ink, face, Align.Center, spacing = 0.12f)

/** A dome button centered in the upper part of [r] with its printed caption below. */
private fun DrawScope.domeWithCaption(r: Rect, pressed: Boolean, color: Color, glyph: String, glyphInk: Color, caption: String, captionInk: Color) {
    val rad = r.height * 0.32f
    val c = Offset(r.center.x, r.top + r.height * 0.38f)
    domeButton(c, rad, color, pressed, gloss = 0.45f)
    text(glyph, c.x, c.y + rad * 0.25f + if (pressed) rad * 0.04f else 0f, rad * 0.7f, glyphInk, Faces.sansBlack, Align.Center)
    labelUnder(r, caption, captionInk)
}

private fun DrawScope.paperFibres(r: Rect, base: Color) {
    drawRect(base, r.topLeft, r.size)
    drawRect(Textures.fibreBrush, r.topLeft, r.size, alpha = 0.35f, blendMode = BlendMode.Overlay)
    drawRect(Textures.grainBrush, r.topLeft, r.size, alpha = 0.2f, blendMode = BlendMode.Multiply)
}

private fun DrawScope.wood(r: Rect) {
    drawRect(Brush.linearGradient(listOf(Color(0xFF6E4029), Color(0xFF5B3520), Color(0xFF3A1F12), Color(0xFF5B3520)), r.topLeft, r.bottomRight), r.topLeft, r.size)
    val rnd = Random(42)
    repeat((r.height / 6).toInt().coerceAtMost(80)) {
        val x = r.left + rnd.nextFloat() * r.width
        drawLine(Color.Black.copy(alpha = 0.12f), Offset(x, r.top), Offset(x + (rnd.nextFloat() - 0.5f) * 8f, r.bottom), 1.3f)
    }
    drawRect(Brush.horizontalGradient(listOf(Color.White.copy(alpha = 0.1f), Color.Transparent, Color.Black.copy(alpha = 0.2f)), r.left, r.right), r.topLeft, r.size)
}

// ------------------------------------------------------------------ the looks

object TipLooks {
    private val Mono = Faces.mono

    /** Color handheld: your shell, a dark bezel, and a game-style dialog on the LCD. */
    val PocketColor = TipLook(
        title = "HOW TO PLAY!", button = "OK", accent = Color(0xFF2A58C8), pad = 0.1f, buttonH = 0.2f,
        text = PixelTipText(Color(0xFF202030), Color(0xFFD02040), charsPerLine = 28),
        panel = { card, content, _, body ->
            val shell = rrect(card, card.width * 0.06f)
            dropShadow(shell, blur = 24f, dy = 10f)
            plastic(shell, body, light = 0.14f, grain = 0.45f, gloss = 0.12f)
            val bez = Rect(card.left + card.width * 0.035f, card.top + card.width * 0.035f, card.right - card.width * 0.035f, content.bottom + card.width * 0.05f)
            val bp = rrect(bez, card.width * 0.03f, card.width * 0.03f, card.width * 0.12f, card.width * 0.03f)
            drawPath(bp, Brush.verticalGradient(listOf(Color(0xFF33333B), Color(0xFF24242A)), bez.top, bez.bottom))
            bevel(bp, 2f, 0.25f, 0.4f)
            recess(rrect(content, 4f), Color(0xFF202030), 4f)
            drawRect(Color(0xFFF8F4E3), content.topLeft + Offset(4f, 4f), Size(content.width - 8f, content.height - 8f))
            drawRect(Color(0xFF9090B0), Offset(content.left + 10f, content.top + 10f), Size(content.width - 20f, 2f))
        },
        buttonPaint = { r, pressed, label, body ->
            val pw = r.height * 1.6f
            rubberPill(Rect(r.center.x - pw / 2, r.top + r.height * 0.18f, r.center.x + pw / 2, r.top + r.height * 0.48f), Color(0xFF3B3A40), pressed)
            text(label, r.center.x, r.bottom - r.height * 0.18f, r.height * 0.22f, body.darken(0.5f), Faces.sansBold, Align.Center, spacing = 0.12f, emboss = 1f)
        },
        overlay = { c -> lcdGrid(c.deflate(4f), c.width / 170f, Color.Black.copy(alpha = 0.04f)); glassGlare(rrect(c, 4f), 0.8f) },
    )

    /** Brick handheld: warm gray shell, striped bezel, pea-green LCD. */
    val PocketBoy = TipLook(
        title = "HOW TO PLAY", button = "A", accent = Color(0xFF306230), pad = 0.1f, buttonH = 0.24f,
        text = PixelTipText(Color(0xFF0F380F), Color(0xFF0F380F), ghost = Color(0xFF8BAC0F), charsPerLine = 28),
        panel = { card, content, _, body ->
            val shell = rrect(card, card.width * 0.04f, card.width * 0.04f, card.width * 0.16f, card.width * 0.04f)
            dropShadow(shell, blur = 24f, dy = 10f)
            plastic(shell, body, light = 0.12f, grain = 0.5f)
            val bez = Rect(card.left + card.width * 0.035f, card.top + card.width * 0.035f, card.right - card.width * 0.035f, content.bottom + card.width * 0.04f)
            val bp = rrect(bez, card.width * 0.025f, card.width * 0.025f, card.width * 0.12f, card.width * 0.025f)
            drawPath(bp, Brush.verticalGradient(listOf(Color(0xFF66687A), Color(0xFF55576A)), bez.top, bez.bottom))
            drawRect(Color(0xFF9E2556), Offset(bez.left + 12f, bez.top + 8f), Size(bez.width * 0.3f, 3f))
            drawRect(Color(0xFF2B3990), Offset(bez.left + 12f, bez.top + 14f), Size(bez.width * 0.3f, 3f))
            recess(rrect(content, 3f), Color(0xFF9BBC0F), 4f)
        },
        buttonPaint = { r, pressed, label, _ ->
            domeWithCaption(r, pressed, Color(0xFF9E2556), label, Color.Black.copy(alpha = 0.3f), "PRESS A", Color(0xFF2B3990))
        },
        overlay = { c -> lcdGrid(c, c.width / 160f, Color(0xFF8BAC0F).copy(alpha = 0.4f)); glassGlare(rrect(c, 3f), 0.6f) },
    )

    /** Click-wheel player: glossy face, the familiar screen, the center button. */
    val ClickPod = TipLook(
        title = "Tips", button = "OK", accent = Color(0xFF2E7BD6), pad = 0.1f, buttonH = 0.26f,
        text = TypeTipText(Faces.sans, Faces.sansBold, Color(0xFF1A1D22), Color(0xFF1A1D22)),
        panel = { card, content, _, body ->
            val shell = rrect(card, card.width * 0.07f)
            dropShadow(shell, blur = 24f, dy = 10f)
            plastic(shell, body, light = 0.05f, grain = 0.12f, gloss = 0.5f)
            val mask = rrect(content.inflate(card.width * 0.02f), card.width * 0.02f)
            drawPath(mask, Color(0xFF0B0B0D))
            drawRect(Brush.verticalGradient(listOf(Color.White, Color(0xFFEFF1F4)), content.top, content.bottom), content.topLeft, content.size)
        },
        buttonPaint = { r, pressed, label, _ ->
            val c = r.center
            val rad = r.height * 0.42f
            dropShadow(com.retrodeck.app.ui.render.circlePath(c, rad), Color.Black.copy(alpha = if (pressed) 0f else 0.25f), blur = rad * 0.12f, dy = rad * 0.06f)
            drawCircle(Brush.verticalGradient(listOf(Color.White, Color(0xFFE9EAEC)), c.y - rad, c.y + rad), rad, c)
            if (pressed) drawCircle(Color.Black.copy(alpha = 0.06f), rad, c)
            drawCircle(Color(0xFFCDD0D3), rad, c, style = Stroke(2f))
            text(label, c.x, c.y + rad * 0.15f, rad * 0.42f, Color(0xFF9CA1A7), Faces.sansBold, Align.Center)
        },
        overlay = { c -> glassGlare(rrect(c, 0f), 1f) },
    )

    /** Cassette player: anodized brushed metal; the tips are handwritten on the tape's paper label. */
    val WalkTape = TipLook(
        title = "How to play this tape", button = "▶  PLAY", accent = Color(0xFFE8542F), pad = 0.11f, buttonH = 0.18f,
        text = TypeTipText(Faces.sans, Faces.cursive, Color(0xFF1B2A6B), Color(0xFF1B2A6B), scale = 0.042f, titleScale = 1.9f),
        panel = { card, content, _, body ->
            val shell = rrect(card, card.width * 0.04f)
            dropShadow(shell, blur = 24f, dy = 10f)
            brushedMetal(shell, body, 0.65f)
            listOf(Offset(card.left + 14f, card.top + 14f), Offset(card.right - 14f, card.top + 14f), Offset(card.left + 14f, card.bottom - 14f), Offset(card.right - 14f, card.bottom - 14f)).forEach { screw(it, 7f) }
            val label = rrect(content, 10f)
            dropShadow(label, blur = 6f, dy = 3f)
            clipPath(label) {
                paperFibres(content, Color(0xFFF2E9D2))
                var y = content.top + content.height * 0.12f
                while (y < content.bottom) { drawLine(Color(0xFF9DB4D9).copy(alpha = 0.6f), Offset(content.left, y), Offset(content.right, y), 1.2f); y += card.width * 0.058f }
                drawRect(Color(0xFFE8542F), Offset(content.left, content.bottom - 18f), Size(content.width, 8f))
                drawRect(Color(0xFFF3A33A), Offset(content.left, content.bottom - 10f), Size(content.width, 6f))
            }
        },
        buttonPaint = { r, pressed, label, _ ->
            pianoKey(r, Color(0xFFFF7A1A), pressed, r.height * 0.16f)
            text(label, r.center.x, r.center.y + r.height * 0.05f + if (pressed) r.height * 0.1f else 0f, r.height * 0.32f, Color(0xFF1C2230), Faces.sansBlack, Align.Center)
        },
    )

    /** Keychain pet: glittery shell, sticker faceplate, chunky dot LCD. */
    val PocketPet = TipLook(
        title = "HI FRIEND!", button = "OK", accent = Color(0xFF6B2F8A), pad = 0.12f, buttonH = 0.24f,
        text = PixelTipText(Color(0xFF1C2418), Color(0xFF1C2418), ghost = Color(0xFF1C2418).copy(alpha = 0.05f), charsPerLine = 26),
        panel = { card, content, _, body ->
            val shell = rrect(card, card.width * 0.12f)
            dropShadow(shell, blur = 24f, dy = 10f)
            plastic(shell, body, light = 0.18f, grain = 0.35f)
            clipPath(shell) {
                val rnd = Random(7)
                repeat(220) {
                    drawCircle((if (rnd.nextBoolean()) Color.White else body.lighten(0.6f)).copy(alpha = 0.3f + rnd.nextFloat() * 0.4f), rnd.nextFloat() * 2.5f + 0.6f,
                        Offset(card.left + rnd.nextFloat() * card.width, card.top + rnd.nextFloat() * card.height))
                }
            }
            bevel(shell, 4f, 0.5f, 0.4f)
            val face = rrect(content.inflate(card.width * 0.04f), card.width * 0.07f)
            drawPath(face, Color(0xFFFFF4FA))
            recess(rrect(content, 10f), Color(0xFFB9C6A6), 5f)
        },
        buttonPaint = { r, pressed, label, body ->
            domeWithCaption(r, pressed, Color(0xFFFFD447), label, Color(0xFF6B4B00).copy(alpha = 0.7f), "PRESS ME", body.darken(0.55f))
        },
        overlay = { c -> glassGlare(rrect(c, 10f), 1f) },
    )

    /** CD player: silver plastic and the amber backlit LCD. */
    val SpinDisc = TipLook(
        title = "READ ME", button = "▶", accent = Color(0xFF6B4300), pad = 0.1f, buttonH = 0.26f,
        text = PixelTipText(Color(0xFF3A2200), Color(0xFF3A2200), ghost = Color(0xFF3A2200).copy(alpha = 0.06f), charsPerLine = 28),
        panel = { card, content, _, body ->
            val shell = rrect(card, card.width * 0.09f)
            dropShadow(shell, blur = 24f, dy = 10f)
            plastic(shell, body.darken(0.1f), light = 0.12f, grain = 0.4f, gloss = 0.1f)
            recess(rrect(content.inflate(card.width * 0.02f), card.width * 0.03f), Color(0xFF2A2D33), 6f)
            drawRect(Brush.verticalGradient(listOf(Color(0xFFFFB13B).lighten(0.25f), Color(0xFFFFB13B), Color(0xFFFFB13B).darken(0.08f)), content.top, content.bottom), content.topLeft, content.size)
        },
        buttonPaint = { r, pressed, label, body ->
            domeWithCaption(r, pressed, Color(0xFF2B8FD6), label, Color.White, "PLAY", if (body.red < 0.5f) Color(0xFFD8DCE2) else Color(0xFF3F454E))
        },
        overlay = { c -> drawRect(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.18f), Color.Transparent), Offset(c.center.x, c.top + c.height * 0.2f), c.width * 0.6f), c.topLeft, c.size) },
    )

    /** Boombox: pebbled black plastic, chrome trim, glowing vacuum-fluorescent display. */
    val StreetBox = TipLook(
        title = "LISTEN UP!", button = "PLAY", accent = Color(0xFFFFB13B), pad = 0.1f, buttonH = 0.2f,
        text = PixelTipText(Color(0xFF52F5E9), Color(0xFFFF5A6E), ghost = Color(0xFF52F5E9).copy(alpha = 0.05f), charsPerLine = 28, glowColor = Color(0xFF52F5E9)),
        panel = { card, content, _, body ->
            val shell = rrect(card, card.width * 0.05f)
            dropShadow(shell, blur = 24f, dy = 10f)
            plastic(shell, body, light = 0.1f, grain = 0.8f, gloss = 0.05f)
            drawRect(Textures.grainBrush, card.topLeft, card.size, alpha = 0.5f, blendMode = BlendMode.Overlay)
            drawPath(shell, Brush.linearGradient(listOf(Color(0xFFE6E9ED), Color(0xFF6E747C), Color(0xFFE6E9ED)), card.topLeft, card.bottomRight), style = Stroke(5f))
            val bez = rrect(content.inflate(card.width * 0.025f), card.width * 0.03f)
            drawPath(bez, Brush.verticalGradient(listOf(Color(0xFFE6E9ED), Color(0xFF7C838C)), content.top, content.bottom))
            drawRect(Brush.verticalGradient(listOf(Color(0xFF0B1A1C), Color(0xFF030506)), content.top, content.bottom), content.topLeft, content.size)
        },
        buttonPaint = { r, pressed, label, _ ->
            pianoKey(r, Color(0xFFE0283C), pressed, r.height * 0.16f)
            text(label, r.center.x, r.center.y + r.height * 0.05f + if (pressed) r.height * 0.1f else 0f, r.height * 0.3f, Color.White, Faces.sansBlack, Align.Center, spacing = 0.15f)
        },
        overlay = { c ->
            var x = c.left
            while (x < c.right) { drawLine(Color.Black.copy(alpha = 0.25f), Offset(x, c.top), Offset(x, c.bottom), 1f); x += 3f }
            glassGlare(rrect(c, 0f), 1.2f)
        },
    )

    /** Hi-fi receiver: walnut cheeks, brushed faceplate, amber light behind the dial glass. */
    val AnalogWood = TipLook(
        title = "Operating Instructions", button = "POWER", accent = Color(0xFFFF6A2B), pad = 0.13f, buttonH = 0.16f,
        text = TypeTipText(Faces.serif, Faces.serifBold, Color(0xFFFFC35A), Color(0xFFF4E4C1), scale = 0.042f, titleScale = 1.6f),
        panel = { card, content, _, body ->
            dropShadow(rrect(card, 10f), blur = 24f, dy = 10f)
            val cheek = card.width * 0.06f
            wood(Rect(card.left, card.top, card.left + cheek, card.bottom))
            wood(Rect(card.right - cheek, card.top, card.right, card.bottom))
            val plate = Rect(card.left + cheek, card.top, card.right - cheek, card.bottom)
            brushedMetal(rrect(plate, 0f), body, 0.5f)
            listOf(Offset(plate.left + 12f, plate.top + 12f), Offset(plate.right - 12f, plate.top + 12f), Offset(plate.left + 12f, plate.bottom - 12f), Offset(plate.right - 12f, plate.bottom - 12f)).forEach { screw(it, 6f) }
            recess(rrect(content, 6f), Color.Black, 6f)
            drawRect(Brush.verticalGradient(listOf(Color(0xFF05080A), Color(0xFF1A0E04), Color(0xFF05080A)), content.top, content.bottom), content.topLeft, content.size)
            drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color(0xFFFFC35A).copy(alpha = 0.08f), Color.Transparent), content.top, content.bottom), content.topLeft, content.size)
        },
        buttonPaint = { r, pressed, label, body ->
            val bw = r.height * 2.6f
            val b = Rect(r.center.x - bw / 2, r.top, r.center.x + bw / 2, r.bottom)
            val rr = rrect(b, r.height * 0.18f)
            if (!pressed) dropShadow(rr, blur = 8f, dy = 5f)
            drawPath(rr, Brush.verticalGradient(listOf(body.lighten(0.4f), body.darken(if (pressed) 0.3f else 0.12f)), b.top, b.bottom))
            drawPath(rr, Textures.brushedBrush, alpha = 0.4f, blendMode = BlendMode.Overlay)
            bevel(rr, 2f, 0.5f, 0.4f)
            text(label, b.center.x, b.center.y + r.height * 0.12f, r.height * 0.32f, Color(0xFF26282C), Faces.sansBold, Align.Center, spacing = 0.15f)
        },
        overlay = { c ->
            glow(Offset(c.right - c.width * 0.08f, c.top + c.height * 0.08f), c.width * 0.05f, Color(0xFFFF4A3A))
            glassGlare(rrect(c, 6f), 1.2f)
        },
    )

    /** Newspaper: a newsprint clipping with a classified-ad button. */
    val DailySpin = TipLook(
        title = "A READER'S GUIDE", button = "READ ON", accent = Color(0xFFB3261E), pad = 0.08f, buttonH = 0.15f,
        text = TypeTipText(Faces.serif, Faces.serifBold, Color(0xFF1B1813), Color(0xFF1B1813), scale = 0.043f, titleScale = 1.9f),
        panel = { card, content, _, body ->
            dropShadow(rrect(card, 2f), blur = 20f, dy = 8f)
            paperFibres(card, body)
            drawRect(Brush.radialGradient(listOf(Color.Transparent, Color(0x40A07A3A)), card.center, card.maxDimension * 0.7f), card.topLeft, card.size)
            // double rules under the title area
            val ry = content.top + card.width * 0.12f
            drawRect(Color(0xFF1B1813), Offset(content.left, ry), Size(content.width, 3f))
            drawRect(Color(0xFF1B1813), Offset(content.left, ry + 5f), Size(content.width, 1f))
        },
        buttonPaint = { r, pressed, label, _ ->
            val ink = Color(0xFF1B1813)
            if (pressed) drawRect(ink.copy(alpha = 0.12f), r.topLeft, r.size)
            drawRect(ink, r.topLeft, r.size, style = Stroke(2.5f))
            drawRect(ink, r.topLeft + Offset(5f, 5f), Size(r.width - 10f, r.height - 10f), style = Stroke(1f))
            text(label, r.center.x, r.center.y + r.height * 0.13f, r.height * 0.36f, ink, Faces.serifBold, Align.Center, spacing = 0.1f)
        },
    )

    @Suppress("unused") private val keep = listOf(Mono, CornerRadius.Zero, innerShadowRef)
    private val innerShadowRef: Any = Unit
}

@Suppress("unused")
private fun DrawScope.keepImports(r: Rect) { innerShadow(rrect(r, 1f), blur = 1f); min(1f, 2f) }
