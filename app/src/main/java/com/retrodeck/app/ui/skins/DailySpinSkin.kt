package com.retrodeck.app.ui.skins

import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import com.retrodeck.app.media.ArtCache
import com.retrodeck.app.media.NowPlaying
import com.retrodeck.app.ui.render.Align
import com.retrodeck.app.ui.render.Faces
import com.retrodeck.app.ui.render.Pressable
import com.retrodeck.app.ui.render.Textures
import com.retrodeck.app.ui.render.measureText
import com.retrodeck.app.ui.render.text
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

private val DsVariants = listOf(Variant("Morning", Color(0xFFF1E8D4)), Variant("Evening Pink", Color(0xFFF3D9D2)), Variant("Financial", Color(0xFFF5DCC0)))
private val Ink = Color(0xFF1B1813)
private val StampRed = Color(0xFFB3261E)

private class DsLayout(val page: Rect, val stamps: List<Rect>, val progress: Rect, val u: Float, val landscape: Boolean, val fold: Float, val modes: List<Rect>)

private fun dsLayout(s: DeviceScope, form: Form): DsLayout {
    val w = s.w
    val h = s.h
    val m = min(w, h) * 0.05f
    val page = Rect(max(s.safeLeft, 0f) + m, max(s.safeTop, 0f) + m, w - max(s.safeRight, 0f) - m, h - max(s.safeBottom, 0f) - m)
    if (form is Form.Landscape) {
        val colL = page.left + page.width * 0.74f
        val sh = page.height * 0.13f
        val stamps = List(3) { i -> Rect(colL, page.top + page.height * (0.5f + i * 0.16f), page.right, page.top + page.height * (0.5f + i * 0.16f) + sh) }
        val mw = (page.right - colL - m * 0.2f) / 2
        val modes = List(4) { i ->
            val c = i % 2; val r = i / 2
            Rect(colL + c * (mw + m * 0.2f), page.top + page.height * (0.3f + r * 0.09f), colL + c * (mw + m * 0.2f) + mw, page.top + page.height * (0.3f + r * 0.09f) + page.height * 0.075f)
        }
        return DsLayout(page, stamps, Rect(colL, page.top + page.height * 0.23f, page.right, page.top + page.height * 0.28f), h, true, w * 0.5f, modes)
    }
    val tabletop = form as? Form.Tabletop
    val sh = w * 0.15f
    val by = page.bottom - sh
    val gap = w * 0.025f
    val sw = (page.width - gap * 2) / 3
    val stamps = List(3) { i -> Rect(page.left + i * (sw + gap), by, page.left + i * (sw + gap) + sw, by + sh) }
    val mh = w * 0.085f
    val my = by - gap - mh
    val mw = (page.width - gap * 3) / 4
    val modes = List(4) { i -> Rect(page.left + i * (mw + gap), my, page.left + i * (mw + gap) + mw, my + mh) }
    return DsLayout(page, stamps, Rect(page.left, my - w * 0.075f, page.right, my - w * 0.02f), w, false, tabletop?.let { (it.hingeTop + it.hingeBottom) / 2 } ?: h * 0.5f, modes)
}

/** Where the page's body text lives, measured while the page is drawn (the lyrics layer and photo tap use it). */
private class PageGeometry {
    var photo by mutableStateOf<Rect?>(null)
    var textCol: Rect = Rect.Zero
    var page: Rect = Rect.Zero
    var top = 0f
    var bottom = 0f
    var wrapUnder = 0f
    var landscape = false
}

val DailySpinSkin = Skin(
    id = "dailyspin",
    name = "The Daily Spin",
    inspiredBy = "Vintage broadsheet newspaper",
    era = "1950s print",
    variants = DsVariants,
    device = { env -> DailySpinDevice(env) },
    widgetLayout = { w, h -> dsWidgetGeo(w, h) },
    widget = { f -> drawDsWidget(f) },
    tipLook = TipLooks.DailySpin,
    tips = listOf(
        "Tap the masthead to pick songs from your phone.",
        "Every song gets its own (ridiculous) front page.",
        "PREVIOUS / NEXT EDITION skip songs; STOP THE PRESSES plays and pauses.",
        "LYRICS prints the song's lyrics on the page instead; the line being sung gets highlighted when timing is available.",
        "Tap the photo to see the cover in full color.",
    ),
)

@Composable
private fun DailySpinDevice(env: SkinEnv) {
    val np = env.np
    val paper = DsVariants.pick(env.variant, env.custom)
    val pos by rememberLivePositionState(np)
    val grid = remember(np.art, np.title) { np.art?.let { ArtCache.luminanceGrid(it, 44, 44) } ?: pixelRecord(44, np.title) }
    val rawImg = rememberArt(np.art)
    val date = remember { SimpleDateFormat("EEEE, MMMM d, yyyy", Locale.US).format(Date()).uppercase() }
    val edition = remember(np.title, np.artist, np.album, np.durationMs) { NewsDesk.edition(np) }
    val flags by com.retrodeck.app.SkinPrefs.flags.collectAsState()
    // lyrics are on by default; "ds_story" means the reader switched to the made-up story instead
    val lyricsMode = "ds_story" !in flags
    val lyrics by com.retrodeck.app.media.LyricsRepository.state.collectAsState()
    val geo = remember { PageGeometry() }
    // No lyrics for this song (or it's instrumental)? Print the regular paper instead, with a short note.
    val thisSong = lyrics.key == com.retrodeck.app.media.LyricsRepository.keyOf(np.title, np.artist)
    val noWords = thisSong && (lyrics.status == com.retrodeck.app.media.LyricsRepository.Status.Missing || lyrics.status == com.retrodeck.app.media.LyricsRepository.Status.Instrumental)
    val printLyrics = lyricsMode && !noWords
    val lyricsLoading = printLyrics && (!thisSong || lyrics.status == com.retrodeck.app.media.LyricsRepository.Status.Loading || lyrics.status == com.retrodeck.app.media.LyricsRepository.Status.Idle)
    val time = rememberFrameTime()
    val note = when {
        !lyricsMode || !noWords -> ""
        lyrics.status == com.retrodeck.app.media.LyricsRepository.Status.Instrumental -> "[EDITOR'S NOTE: This one has no words, so the presses ran the news instead.] "
        else -> "[EDITOR'S NOTE: No lyrics on file for this one, so the presses ran the news instead.] "
    }
    DeviceBox {
        val L = remember(w, h, env.form, safeTop, safeBottom) { dsLayout(this, env.form) }
        Canvas(Modifier.at(Rect(0f, 0f, w, h))) { drawFrontPage(L, np, paper, grid, date, edition, printLyrics, if (env.rawArt) rawImg else null, env.rawArt, geo, note) }
        // lyrics live on their own layer so only they redraw as the song moves
        if (printLyrics && np.hasTrack) Canvas(Modifier.at(Rect(0f, 0f, w, h))) { drawLyrics(geo, lyrics, np, pos, L.u, if (lyricsLoading) time.value else 0L) }
        ArtTapZone(env, SpotShape.RoundRect(0.02f)) { geo.photo }
        // the masthead opens the record library
        val mastBottom = L.page.top + L.u * (if (L.landscape) 0.13f else 0.15f)
        LibraryTapZone(
            env, Rect(L.page.left, L.page.top, L.page.right, mastBottom),
            // "♫ MY MUSIC" in the dateline's price slot
            caption = Rect(L.page.right - L.u * 0.25f, mastBottom, L.page.right, mastBottom + 8f + L.u * 0.045f),
        )
        Canvas(Modifier.at(L.progress)) { drawReadingTime(np, pos) }
        val labels = listOf("PREVIOUS\nEDITION", if (np.isPlaying) "STOP THE\nPRESSES!" else "START THE\nPRESSES!", "NEXT\nEDITION")
        val acts = listOf<() -> Unit>({ env.actions.previous() }, { env.actions.playPause() }, { env.actions.next() })
        L.stamps.forEachIndexed { i, r ->
            Pressable(acts[i], Modifier.at(r), onLongPress = { env.actions.openMenu() }) { pressed -> drawClassified(labels[i], i == 1, pressed) }
        }
        val modeLabels = listOf(
            "SHUFFLE: " + if (np.shuffle) "ON" else "OFF",
            "REPEAT: " + when (np.repeat) { com.retrodeck.app.media.Repeat.Off -> "OFF"; com.retrodeck.app.media.Repeat.All -> "ALL"; com.retrodeck.app.media.Repeat.One -> "ONE" },
            if (lyricsMode) "LYRICS: ON" else "LYRICS: OFF",
            "SECTIONS ▸",
        )
        val modeActs = listOf<() -> Unit>(
            { env.actions.toggleShuffle() }, { env.actions.cycleRepeat() },
            { com.retrodeck.app.SkinPrefs.toggleFlag("ds_story") }, { env.actions.openMenu() },
        )
        L.modes.forEachIndexed { i, r ->
            val active = (i == 0 && np.shuffle) || (i == 1 && np.repeat != com.retrodeck.app.media.Repeat.Off) || (i == 2 && lyricsMode)
            Pressable(modeActs[i], Modifier.at(r)) { pressed -> drawClassified(modeLabels[i], false, pressed, inverted = active) }
        }
        MenuAnchor(env, L.modes[3], SpotShape.RoundRect(0.03f))
    }
}

private fun DrawScope.drawPaper(paper: Color, fold: Float?, horizontalFold: Boolean = true) {
    drawRect(paper)
    drawRect(Textures.fibreBrush, alpha = 0.35f, blendMode = BlendMode.Overlay)
    drawRect(Textures.grainBrush, alpha = 0.25f, blendMode = BlendMode.Multiply)
    // yellowed, slightly darker edges
    drawRect(Brush.radialGradient(listOf(Color.Transparent, Color(0x40A07A3A)), center, size.maxDimension * 0.72f))
    if (fold != null) {
        val band = size.minDimension * 0.05f
        if (horizontalFold) {
            drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.10f)), fold - band, fold), Offset(0f, fold - band), Size(size.width, band))
            drawRect(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.22f), Color.Transparent), fold, fold + band), Offset(0f, fold), Size(size.width, band))
            drawLine(Color.Black.copy(alpha = 0.12f), Offset(0f, fold), Offset(size.width, fold), 1.2f)
        } else {
            drawRect(Brush.horizontalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.10f)), fold - band, fold), Offset(fold - band, 0f), Size(band, size.height))
            drawRect(Brush.horizontalGradient(listOf(Color.White.copy(alpha = 0.22f), Color.Transparent), fold, fold + band), Offset(fold, 0f), Size(band, size.height))
        }
    }
}

private fun wrap(s: String, width: Float, size: Float, tf: Typeface): List<String> {
    val out = mutableListOf<String>()
    var line = ""
    for (word in s.split(' ')) {
        val t = if (line.isEmpty()) word else "$line $word"
        if (measureText(t, size, tf) <= width || line.isEmpty()) line = t else { out += line; line = word }
    }
    if (line.isNotEmpty()) out += line
    return out
}

/**
 * Newspaper-style justified text that can change width line by line (to wrap around a photo).
 * [lineBox] maps a line's top y to its (x, width).
 */
private fun DrawScope.flowJustified(s: String, top: Float, bottom: Float, size: Float, lead: Float, lineBox: (Float) -> Pair<Float, Float>) {
    val words = s.split(' ').filter { it.isNotEmpty() }
    val space = measureText(" ", size, Faces.serif)
    var i = 0
    var y = top + size
    while (i < words.size && y <= bottom) {
        val (x, w) = lineBox(y - size)
        val line = mutableListOf(words[i]); i++
        var lw = measureText(line[0], size, Faces.serif)
        while (i < words.size) {
            val ww = measureText(words[i], size, Faces.serif)
            if (lw + space + ww > w) break
            line += words[i]; lw += space + ww; i++
        }
        val last = i >= words.size || y + size * lead > bottom
        val gap = if (line.size > 1 && !last) (w - (lw - space * (line.size - 1))) / (line.size - 1) else space
        var cx = x
        line.forEach { word ->
            text(word, cx, y, size, Ink, Faces.serif)
            cx += measureText(word, size, Faces.serif) + gap
        }
        y += size * lead
    }
}

/**
 * Loading placeholder for lyrics: rows of soft ink bars shaped like verse lines (with stanza gaps).
 * [t] (seconds) drives a gentle shimmer on the page; the widget passes 0 for a still frame.
 */
private fun DrawScope.lyricSkeleton(top: Float, bottom: Float, size: Float, lead: Float, t: Float, lineBox: (Float) -> Pair<Float, Float>) {
    val widths = floatArrayOf(0.86f, 0.64f, 0.78f, 0.52f, 0f, 0.9f, 0.7f, 0.82f, 0.58f, 0f)
    var y = top + size * 0.25f
    var k = 0
    while (y + size <= bottom) {
        val wf = widths[k % widths.size]
        if (wf == 0f) { y += size * 0.6f; k++; continue }
        val (x, w) = lineBox(y)
        val shimmer = if (t > 0f) 0.5f + 0.5f * kotlin.math.sin(t * 3.2f - k * 0.45f) else 0.5f
        drawRoundRect(
            Ink.copy(alpha = 0.07f + 0.07f * shimmer),
            Offset(x, y + size * 0.15f), Size(w * wf, size * 0.72f),
            androidx.compose.ui.geometry.CornerRadius(size * 0.36f),
        )
        y += size * lead
        k++
    }
}

/** Draws wrapped paragraph text into [r]; returns the y where it stopped. */
private fun DrawScope.paragraph(s: String, r: Rect, size: Float, tf: Typeface, color: Color = Ink, lead: Float = 1.28f, align: Align = Align.Left): Float {
    var y = r.top + size
    for (line in wrap(s, r.width, size, tf)) {
        if (y > r.bottom) break
        val x = when (align) { Align.Left -> r.left; Align.Center -> r.center.x; Align.Right -> r.right }
        text(line, x, y, size, color, tf, align)
        y += size * lead
    }
    return y
}

private fun DrawScope.rule(x0: Float, x1: Float, y: Float, thick: Float) = drawRect(Ink, Offset(x0, y), Size(x1 - x0, thick))

private fun DrawScope.drawFrontPage(
    L: DsLayout, np: NowPlaying, paper: Color, grid: FloatArray, date: String,
    ed: NewsDesk.Edition, lyricsMode: Boolean, raw: ImageBitmap?, rawMode: Boolean, geo: PageGeometry, note: String = "",
) {
    val u = L.u
    drawPaper(paper, if (L.landscape) null else L.fold)
    val p = L.page
    var y = p.top
    // ear boxes + masthead
    val earW = if (L.landscape) p.width * 0.2f else 0f
    val mast = if (L.landscape) u * 0.13f else u * 0.15f
    if (L.landscape) {
        drawRect(Ink, Offset(p.left, y), Size(earW, mast * 0.9f), style = Stroke(1.5f))
        paragraph(ed.weather, Rect(p.left + 4f, y + 2f, p.left + earW - 4f, y + mast * 0.9f), mast * 0.12f, Faces.serif, lead = 1.2f, align = Align.Center)
        drawRect(Ink, Offset(p.right - earW, y), Size(earW, mast * 0.9f), style = Stroke(1.5f))
        paragraph("LATE CITY EDITION · ALL THE HITS THAT ARE FIT TO SPIN", Rect(p.right - earW + 4f, y + 2f, p.right - 4f, y + mast * 0.9f), mast * 0.12f, Faces.serifBold, lead = 1.2f, align = Align.Center)
    }
    val mastSize = min(mast * 0.62f, (p.width - earW * 2.2f) / 6.2f)
    text("The Daily Spin", p.center.x, y + mast * 0.66f, mastSize * 1.0f, Ink, Faces.serifBold, Align.Center)
    y += mast
    rule(p.left, p.right, y, 3f); y += 5f; rule(p.left, p.right, y, 1f); y += 3f
    val es = u * 0.022f
    text("VOL. XXVI · No. ${np.trackSerial}", p.left, y + es * 1.2f, es, Ink, Faces.serif)
    text(date, p.center.x, y + es * 1.2f, es, Ink, Faces.serif, Align.Center)
    text("♫ MY MUSIC", p.right, y + es * 1.2f, es, Ink, Faces.serif, Align.Right)
    y += es * 1.7f
    rule(p.left, p.right, y, 1f); y += 3f; rule(p.left, p.right, y, 3f); y += u * 0.02f

    val headCol = if (L.landscape) Rect(p.left + p.width * 0.3f, y, p.left + p.width * 0.71f, p.bottom) else Rect(p.left, y, p.right, p.bottom)
    if (!np.hasTrack) {
        y = paragraph("PRESSES IDLE: NO MUSIC REPORTED", headCol, u * 0.08f, Faces.serifBold, align = Align.Center, lead = 1.05f)
        val subEnd = paragraph("Readers are urged to play a song, in any app. Correspondents standing by.", Rect(headCol.left, y, headCol.right, headCol.bottom), u * 0.035f, Faces.serifItalic, align = Align.Center)
        val idleBottom = if (L.landscape) p.bottom else L.progress.top - u * 0.03f
        val availH = (idleBottom - subEnd - u * 0.03f).coerceAtLeast(0f)
        val idleSide = min(headCol.width * 0.56f, availH)
        if (idleSide > 20f) {
            val idlePhoto = Rect(headCol.center.x - idleSide / 2f, subEnd + u * 0.02f, headCol.center.x + idleSide / 2f, subEnd + u * 0.02f + idleSide)
            if (rawMode) {
                drawArt(raw, idlePhoto, "The Daily Spin")
                drawRect(Ink, idlePhoto.topLeft, idlePhoto.size, style = Stroke(1.5f))
            } else {
                drawHalftone(grid, 44, idlePhoto)
            }
            geo.photo = idlePhoto
        } else {
            geo.photo = null
        }
        return
    }
    // headline: biggest size that fits in 3 lines
    val title = ed.headlineOverride ?: np.title.uppercase()
    var hs = u * 0.11f
    while (hs > u * 0.05f && wrap(title, headCol.width, hs, Faces.serifBold).size > 3) hs *= 0.9f
    y = paragraph(title, Rect(headCol.left, y, headCol.right, y + hs * 4f), hs, Faces.serifBold, align = Align.Center, lead = 1.02f)
    val deck = if (lyricsMode) "The Complete Words, Printed in Full by Popular Demand — As Sung by ${np.artist.ifBlank { "the Artist" }}" else ed.deck
    y = paragraph(deck, Rect(headCol.left + u * 0.03f, y - hs * 0.2f, headCol.right - u * 0.03f, y + u * 0.12f), u * 0.034f, Faces.serifItalic, align = Align.Center, lead = 1.2f)
    rule(headCol.left + headCol.width * 0.3f, headCol.right - headCol.width * 0.3f, y, 1f)
    y += u * 0.025f

    // body: photo + text. In portrait the text runs beside the photo, then wraps under it full-width.
    val bodyBottom = if (L.landscape) p.bottom else L.progress.top - u * 0.03f
    val photoCol: Rect
    val textCol: Rect
    if (L.landscape) {
        photoCol = Rect(p.left, p.top + mast + es * 2.5f + u * 0.04f, p.left + p.width * 0.28f, p.bottom)
        textCol = Rect(headCol.left, y, headCol.right, bodyBottom)
    } else {
        photoCol = Rect(p.left, y, p.left + p.width * 0.5f, bodyBottom)
        textCol = Rect(photoCol.right + u * 0.03f, y, p.right, bodyBottom)
    }
    val side = min(photoCol.width, photoCol.height * (if (L.landscape) 0.8f else 0.55f))
    val photo = Rect(photoCol.left, photoCol.top, photoCol.left + side, photoCol.top + side)
    if (rawMode || raw != null) {
        drawArt(raw, photo, np.album.ifBlank { np.title })
        drawRect(Ink, photo.topLeft, photo.size, style = Stroke(1.5f))
    } else drawHalftone(grid, 44, photo)
    geo.photo = photo
    val capEnd = paragraph(if (lyricsMode) "PICTURED: “${np.album.ifBlank { np.title }}.”" else ed.caption, Rect(photo.left, photo.bottom + 4f, photo.right, photoCol.bottom), u * 0.022f, Faces.serifItalic, lead = 1.2f)
    text("By ${np.artist.uppercase()}", textCol.left, textCol.top + u * 0.025f, u * 0.026f, Ink, Faces.serifBold, maxWidth = textCol.width)
    text(if (lyricsMode) "Words & Music" else "Staff Musician", textCol.left, textCol.top + u * 0.055f, u * 0.022f, Ink, Faces.serifItalic)
    val wrapUnder = capEnd + u * 0.015f
    geo.textCol = textCol; geo.page = p; geo.top = textCol.top + u * 0.07f; geo.bottom = bodyBottom; geo.wrapUnder = wrapUnder; geo.landscape = L.landscape
    if (!lyricsMode) {
        flowJustified(note + ed.body, textCol.top + u * 0.07f, bodyBottom, u * 0.027f, 1.32f) { lineTop ->
            if (L.landscape || lineTop < wrapUnder) textCol.left to textCol.width else p.left to p.width
        }
    }
    if (L.landscape) {
        val sideCol = Rect(L.stamps[0].left, p.top + mast + es * 2.5f + u * 0.02f, p.right, L.progress.top - u * 0.02f)
        text("ALSO INSIDE", sideCol.left, sideCol.top + u * 0.03f, u * 0.032f, Ink, Faces.serifBold)
        paragraph(ed.alsoInside.joinToString("  ") { "■ $it" }, Rect(sideCol.left, sideCol.top + u * 0.05f, sideCol.right, sideCol.bottom), u * 0.024f, Faces.serif)
    }
    // the rubber stamp (left off when showing the plain cover)
    if (raw == null) rotate(-11f, Offset(photo.center.x, photo.bottom - side * 0.15f)) {
        val label = if (!np.isPlaying) "ON HOLD" else if (lyricsMode) "SING ALONG" else ed.stamp
        val ss = u * 0.07f * if (label.length > 8) 0.75f else 1f
        val tw = measureText(label, ss, Faces.serifBold)
        val c = Offset(photo.center.x, photo.bottom - side * 0.15f)
        val box = Rect(c.x - tw / 2 - ss * 0.3f, c.y - ss * 0.95f, c.x + tw / 2 + ss * 0.3f, c.y + ss * 0.3f)
        drawRect(StampRed.copy(alpha = 0.8f), box.topLeft, box.size, style = Stroke(ss * 0.1f))
        text(label, c.x, c.y, ss, StampRed.copy(alpha = 0.82f), Faces.serifBold, Align.Center)
        clipRect(box.left - 6f, box.top - 6f, box.right + 6f, box.bottom + 6f) { drawRect(Textures.fibreBrush, alpha = 0.6f, blendMode = BlendMode.Screen) }
    }
}

/** Lyrics typeset like a poem in the paper; the line being sung gets a highlighter stroke (synced lyrics). */
private fun DrawScope.drawLyrics(geo: PageGeometry, ly: com.retrodeck.app.media.LyricsRepository.State, np: NowPlaying, pos: Long, u: Float, timeMs: Long = 0L) {
    if (geo.bottom <= geo.top) return
    val size = u * 0.03f
    val lead = 1.36f
    fun box(top: Float): Pair<Float, Float> = if (geo.landscape || top < geo.wrapUnder) geo.textCol.left to geo.textCol.width else geo.page.left to geo.page.width
    // still fetching (or the lyrics on hand belong to the previous song): placeholder lines, no fallback
    val ours = ly.key == com.retrodeck.app.media.LyricsRepository.keyOf(np.title, np.artist)
    if (!ours || ly.status == com.retrodeck.app.media.LyricsRepository.Status.Loading || ly.status == com.retrodeck.app.media.LyricsRepository.Status.Idle) {
        lyricSkeleton(geo.top, geo.bottom, size, lead, timeMs / 1000f) { box(it) }
        return
    }
    val note = when (ly.status) {
        com.retrodeck.app.media.LyricsRepository.Status.Instrumental ->
            "NO WORDS. This one is purely instrumental. Our staff poet has been sent home early and is, reportedly, thrilled."
        com.retrodeck.app.media.LyricsRepository.Status.Missing ->
            "LYRICS WITHHELD. Our reporters could not obtain the words to this one. The artist's representatives replied only with a thumbs-up emoji."
        else -> null
    }
    if (note != null) {
        flowJustified(note, geo.top, geo.bottom, size * 0.92f, 1.32f) { box(it) }
        return
    }
    val lines = ly.lines
    val synced = ly.synced.isNotEmpty()
    val cur = ly.currentIndex(pos + 300, np.durationMs)
    var i = (cur - 2).coerceAtLeast(0)
    var y = geo.top + size
    while (i < lines.size && y <= geo.bottom) {
        val raw = lines[i]
        if (raw.isBlank()) { y += size * 0.6f; i++; continue }
        val (x, w) = box(y - size)
        val parts = wrap(raw, w, size, Faces.serif)
        for ((k, part) in parts.withIndex()) {
            if (y > geo.bottom) break
            val lx = x + if (k > 0) size * 1.2f else 0f // hanging indent for wrapped lines
            if (synced && i == cur) {
                val tw = measureText(part, size, Faces.serifBold)
                drawRect(Color(0xFFFFE45C).copy(alpha = 0.75f), Offset(lx - size * 0.2f, y - size * 0.85f), Size(tw + size * 0.4f, size * 1.15f))
                text(part, lx, y, size, Ink, Faces.serifBold)
            } else {
                text(part, lx, y, size, Ink.copy(alpha = if (synced && i < cur) 0.55f else 1f), Faces.serif)
            }
            y += size * lead
        }
        i++
    }
}

private fun DrawScope.drawHalftone(grid: FloatArray, n: Int, r: Rect) {
    val cell = r.width / n
    for (y in 0 until n) for (x in 0 until n) {
        val dark = 1f - grid[y * n + x]
        val rad = cell * 0.66f * sqrt(dark)
        if (rad > 0.3f) drawCircle(Ink.copy(alpha = 0.92f), rad, Offset(r.left + x * cell + cell / 2, r.top + y * cell + cell / 2))
    }
    drawRect(Ink, r.topLeft, r.size, style = Stroke(1.5f))
}

private fun DrawScope.drawReadingTime(np: NowPlaying, pos: Long) {
    val s = size.height * 0.42f
    text(formatTime(pos), 0f, size.height * 0.68f, s, Ink, Faces.serifBold)
    val d = formatTime(np.durationMs)
    text(d, size.width, size.height * 0.68f, s, Ink, Faces.serifBold, Align.Right)
    val l = measureText("00:00", s, Faces.serifBold) + 8f
    val r = size.width - l
    val p = if (np.durationMs > 0) (pos.toFloat() / np.durationMs).coerceIn(0f, 1f) else 0f
    var x = l
    while (x < r) {
        val done = (x - l) / (r - l) <= p
        drawCircle(Ink.copy(alpha = if (done) 0.95f else 0.3f), if (done) size.height * 0.13f else size.height * 0.07f, Offset(x, size.height / 2))
        x += size.height * 0.4f
    }
}

/** A classified-ad box that works as a button; pressing it smudges the ink. */
private fun DrawScope.drawClassified(label: String, red: Boolean, pressed: Boolean, inverted: Boolean = false) {
    val ink = if (red) StampRed else Ink
    if (inverted) {
        // reversed-out type (white on solid ink), how papers flag what's "on"
        drawRect(Ink.copy(alpha = if (pressed) 0.75f else 0.9f))
        val ts = min(size.height * 0.34f, size.width * 0.1f)
        text(label, size.width / 2, size.height / 2 + ts * 0.35f, ts, Color(0xFFF1E8D4), Faces.serifBold, Align.Center)
        return
    }
    if (pressed) drawRect(ink.copy(alpha = 0.12f))
    drawRect(ink, Offset.Zero, size, style = Stroke(if (red) 4f else 2f))
    drawRect(ink, Offset(5f, 5f), Size(size.width - 10f, size.height - 10f), style = Stroke(1f))
    val lines = label.split('\n')
    val ts = if (lines.size == 1) min(size.height * 0.34f, size.width * 0.1f) else min(size.height * 0.24f, size.width * 0.12f)
    lines.forEachIndexed { i, ln ->
        text(ln, size.width / 2, size.height / 2 + ts * 0.35f + (i - (lines.size - 1) / 2f) * ts * 1.15f, ts, ink, Faces.serifBold, Align.Center)
    }
}

// ------------------------------------------------------------------ widget: a clipped front page

private fun dsWidgetGeo(w: Float, h: Float): WidgetGeometry {
    val bh = h * 0.22f
    val gap = w * 0.02f
    val bw = (w * 0.9f - gap * 2) / 3
    val stamps = List(3) { i -> Rect(w * 0.05f + i * (bw + gap), h - bh - h * 0.07f, w * 0.05f + i * (bw + gap) + bw, h - h * 0.07f) }
    // leaves a strip above the stamps for the reading-time (progress) line
    return WidgetGeometry(Rect(w * 0.05f, h * 0.06f, w * 0.95f, stamps[0].top - h * 0.12f), stamps)
}

private fun DrawScope.drawDsWidget(f: WidgetFrame) {
    val paper = DsVariants.pick(f.variant, f.custom)
    drawPaper(paper, null)
    val np = f.np
    val s = f.geo.screen
    val u = size.height
    text("The Daily Spin", s.center.x, s.top + u * 0.11f, u * 0.11f, Ink, Faces.serifBold, Align.Center)
    rule(s.left, s.right, s.top + u * 0.14f, 2f)
    val side = s.bottom - (s.top + u * 0.17f)
    val photo = Rect(s.left, s.top + u * 0.17f, s.left + side, s.bottom)
    if (f.rawArt && np.art != null) {
        drawArtStyled(np.art.asImageBitmap(), photo)
        drawRect(Ink, photo.topLeft, photo.size, style = Stroke(1.5f))
    } else drawHalftone(np.art?.let { ArtCache.luminanceGrid(it, 30, 30) } ?: pixelRecord(30, np.title), 30, photo)
    val tc = Rect(photo.right + u * 0.04f, photo.top, s.right, s.bottom)
    // Headline: drop "(feat. …)" (the byline names everyone) and shrink to fit one line; if it still
    // doesn't fit, wrap onto more lines. Never cut off.
    val t = if (np.hasTrack) np.title.replace(Regex("\\s*[\\(\\[](feat\\.?|ft\\.?|featuring|with)\\s[^)\\]]*[\\)\\]]", RegexOption.IGNORE_CASE), "").uppercase() else "PRESSES IDLE"
    var hs = u * 0.085f
    while (hs > u * 0.052f && measureText(t, hs, Faces.serifBold) > tc.width) hs *= 0.94f
    val headLines = wrap(t, tc.width, hs, Faces.serifBold)
    headLines.forEachIndexed { k, l -> text(l, tc.left, tc.top + hs + k * hs * 1.02f, hs, Ink, Faces.serifBold) }
    var y = tc.top + hs * (1.12f + (headLines.size - 1) * 1.02f) + u * 0.045f // room for the byline's ascenders
    text(if (np.hasTrack) "By ${np.artist}" else "Play a song in any app", tc.left, y + u * 0.02f, u * 0.05f, Ink, Faces.serifItalic, maxWidth = tc.width)
    y += u * 0.06f
    rule(tc.left, tc.right, y, 1f)
    y += u * 0.015f
    // the empty column now carries the lyrics (line being sung marked), or the story when there are none
    if (np.hasTrack) {
        val ly = com.retrodeck.app.media.LyricsRepository.state.value
        val ls = u * 0.048f
        val ours = ly.key == com.retrodeck.app.media.LyricsRepository.keyOf(np.title, np.artist)
        when {
            ours && ly.lines.isNotEmpty() -> {
                // full lyric lines, wrapped (never cut off); the line being sung is highlighted
                val lines = ly.lines
                val cur = ly.currentIndex(np.livePosition() + 300, np.durationMs)
                val indent = ls * 0.9f
                // past the last sung line (outro): keep showing the final line rather than going blank
                var i = if (lines.drop(cur).all { it.isBlank() }) lines.indexOfLast { it.isNotBlank() }.coerceAtLeast(0) else cur
                var ly2 = y + ls
                while (i < lines.size && ly2 <= tc.bottom) {
                    val line = lines[i]
                    if (line.isBlank()) { i++; continue }
                    val hi = i == cur && ly.synced.isNotEmpty()
                    val face = if (hi) Faces.serifBold else Faces.serif
                    val parts = wrap(line, tc.width - indent, ls, face)
                    for ((k, part) in parts.withIndex()) {
                        if (ly2 > tc.bottom) break
                        val x = tc.left + if (k > 0) indent else 0f
                        if (hi) drawRect(Color(0xFFFFE45C).copy(alpha = 0.75f), Offset(x - 2f, ly2 - ls * 0.85f), Size(measureText(part, ls, face) + 4f, ls * 1.15f))
                        text(part, x, ly2, ls, Ink, face)
                        ly2 += ls * 1.28f
                    }
                    i++
                }
            }
            !ours || ly.status == com.retrodeck.app.media.LyricsRepository.Status.Loading || ly.status == com.retrodeck.app.media.LyricsRepository.Status.Idle -> lyricSkeleton(y, tc.bottom, ls, 1.28f, 0f) { tc.left to tc.width }
            else -> flowJustified(NewsDesk.edition(np).body, y, tc.bottom, ls * 0.92f, 1.25f) { tc.left to tc.width }
        }
    }
    // reading time = song progress
    if (np.hasTrack) {
        val pr = Rect(s.left, s.bottom + u * 0.015f, s.right, f.geo.buttons[0].top - u * 0.02f)
        translate(pr.left, pr.top) { drawIntoLcd(pr.size) { drawReadingTime(np, np.livePosition()) } }
    }
    val labels = listOf("◀ PREV.", if (np.isPlaying) "STOP PRESSES" else "START PRESSES", "NEXT ▶")
    f.geo.buttons.forEachIndexed { i, r ->
        val ink = if (i == 1) StampRed else Ink
        drawRect(ink, r.topLeft, r.size, style = Stroke(if (i == 1) 3f else 1.5f))
        text(labels[i], r.center.x, r.center.y + r.height * 0.12f, min(r.height * 0.34f, r.width * 0.11f), ink, Faces.serifBold, Align.Center)
    }
}
