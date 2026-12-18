package com.retrodeck.app.ui.skins

import android.content.Context
import android.graphics.Typeface
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.animation.core.animateFloat
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import com.retrodeck.app.media.LocalLibrary
import com.retrodeck.app.media.LocalPlayer
import com.retrodeck.app.media.Song
import com.retrodeck.app.ui.render.Align
import com.retrodeck.app.ui.render.Faces
import com.retrodeck.app.ui.render.PixelFont
import com.retrodeck.app.ui.render.PixelFont.drawPixelText
import com.retrodeck.app.ui.render.measureText
import com.retrodeck.app.ui.render.text
import com.retrodeck.app.ui.render.tick
import kotlin.concurrent.thread
import kotlin.math.abs

/** One line in the on-device music menu. */
class BrowserRow(val label: String, val detail: String = "", val opens: Boolean = false, val onSelect: () -> Unit)

/** One screen of the menu. Rows are rebuilt when the library finishes loading. */
@Stable
class BrowserPage(val title: String, build: () -> List<BrowserRow>) {
    val rows by derivedStateOf(build)
    var sel by mutableIntStateOf(0)
    var top by mutableIntStateOf(0)
}

/**
 * The music menu that devices with a screen show in place of Now Playing: browse the songs on the
 * phone by song, artist or album and play them, without leaving the device. Driven by the device's
 * own controls (wheel, D-pad, buttons) and by touch on its screen.
 */
@Stable
class MusicBrowser(context: Context) {
    private val app = context.applicationContext
    var isOpen by mutableStateOf(false)
        private set
    private val stack = mutableStateListOf<BrowserPage>()
    val page: BrowserPage? get() = stack.lastOrNull()
    val depth: Int get() = stack.size
    var songs by mutableStateOf<List<Song>?>(null)
        private set
    var granted by mutableStateOf(LocalLibrary.hasPermission(app))
        private set
    private var loading = false

    /** Set by the host screen. */
    var onThemes: () -> Unit = {}
    var askPermission: () -> Unit = {}

    /** How many rows the device's screen shows; the renderer reports it so scrolling keeps the selection in view. */
    internal var visible = 6

    fun open() {
        if (isOpen) return
        stack.clear()
        stack += root()
        isOpen = true
        load()
    }

    fun close() {
        isOpen = false
        stack.clear()
    }

    /** One level up; from the top menu, back to Now Playing. */
    fun back() {
        if (stack.size > 1) stack.removeAt(stack.lastIndex) else close()
    }

    /** MENU key: opens the menu, or goes back a level when it is already open. */
    fun menu() = if (isOpen) back() else open()

    fun move(delta: Int) {
        val p = page ?: return
        val n = p.rows.size
        if (n == 0) return
        p.sel = (p.sel + delta).coerceIn(0, n - 1)
        if (p.sel < p.top) p.top = p.sel
        if (p.sel >= p.top + visible) p.top = p.sel - visible + 1
    }

    fun select() {
        val p = page ?: return
        p.rows.getOrNull(p.sel)?.onSelect?.invoke()
    }

    fun tap(index: Int) {
        val p = page ?: return
        if (index !in p.rows.indices) return
        p.sel = index
        select()
    }

    fun permissionResult(ok: Boolean) {
        granted = ok
        if (ok) load(force = true)
    }

    private fun load(force: Boolean = false) {
        if (!granted || loading || (songs != null && !force)) return
        loading = true
        thread(name = "browser-library") {
            val list = LocalLibrary.load(app)
            android.os.Handler(android.os.Looper.getMainLooper()).post {
                songs = list
                loading = false
            }
        }
    }

    private fun push(p: BrowserPage) { stack += p }

    private fun needSongs(then: () -> Unit) {
        if (!granted) askPermission() else then()
    }

    private fun play(list: List<Song>, index: Int, shuffle: Boolean = false) {
        if (list.isEmpty()) return
        LocalPlayer.play(app, list, index, shuffle)
        close()
    }

    private val ci = String.CASE_INSENSITIVE_ORDER

    private fun root() = BrowserPage("Music") {
        buildList {
            add(BrowserRow("Now Playing") { close() })
            add(BrowserRow("Shuffle Songs") { needSongs { songs?.let { if (it.isNotEmpty()) play(it, it.indices.random(), shuffle = true) } } })
            add(BrowserRow("Songs", opens = true) { needSongs { push(songList("Songs") { songs.orEmpty() }) } })
            add(BrowserRow("Artists", opens = true) { needSongs { push(artists()) } })
            add(BrowserRow("Albums", opens = true) { needSongs { push(albums()) } })
            add(BrowserRow("Recently Added", opens = true) {
                needSongs { push(songList("Recently Added") { songs.orEmpty().sortedByDescending { it.dateAdded }.take(100) }) }
            })
            add(BrowserRow("Themes", opens = true) { close(); onThemes() })
        }
    }

    private fun songList(title: String, source: () -> List<Song>) = BrowserPage(title) {
        val list = source()
        list.mapIndexed { i, s -> BrowserRow(s.title, s.artist) { play(list, i) } }
    }

    private fun artists() = BrowserPage("Artists") {
        songs.orEmpty().groupBy { it.artist }.toSortedMap(ci).map { (artist, list) ->
            BrowserRow(artist, "${list.size}", opens = true) {
                push(songList(artist) { list.sortedWith(compareBy(ci) { s: Song -> s.album }.thenBy(ci) { it.title }) })
            }
        }
    }

    private fun albums() = BrowserPage("Albums") {
        songs.orEmpty().filter { it.album.isNotBlank() }.groupBy { it.album }.toSortedMap(ci).map { (album, list) ->
            BrowserRow(album, list.first().artist, opens = true) { push(songList(album) { list.sortedWith(compareBy(ci) { s: Song -> s.title }) }) }
        }
    }

    /** What to print when the current page has no rows. */
    val emptyText: String
        get() = when {
            !granted -> "Allow music access to see your songs"
            songs == null -> "Loading…"
            else -> "No songs on this phone"
        }
}

/** How a device draws the menu: its screen's colors and type. */
class BrowserStyle(
    val bg: Brush,
    val ink: Color,
    val dim: Color,
    val selBg: Brush,
    val selInk: Color,
    val selDim: Color,
    val headBg: Brush,
    val headInk: Color,
    val rule: Color,
    val face: Typeface = Faces.sans,
    val headFace: Typeface = Faces.sansBold,
    /** Draw with the 5x7 dot font, like a handheld's LCD. */
    val pixel: Boolean = false,
    /** Rows that fit below the title bar. */
    val rows: Int = 6,
)

/** Title bar and row sizes for a screen of [size]. Shared by drawing and touch so taps land on the drawn rows. */
class BrowserMetrics(val head: Float, val row: Float, val visible: Int)

fun browserMetrics(size: Size, style: BrowserStyle): BrowserMetrics {
    val head = size.height / (style.rows + 1.15f)
    val row = (size.height - head) / style.rows
    return BrowserMetrics(head, row, style.rows)
}

fun DrawScope.drawBrowser(b: MusicBrowser, style: BrowserStyle, isPlaying: Boolean) {
    val m = browserMetrics(size, style)
    b.visible = m.visible
    val p = b.page ?: return
    drawRect(style.bg)
    val w = size.width
    val pad = w * 0.04f
    // title bar: back arrow, title, play state
    drawRect(style.headBg, size = Size(w, m.head))
    drawLine(style.rule, Offset(0f, m.head), Offset(w, m.head), 1f)
    val hText = m.head * 0.42f
    if (style.pixel) {
        val px = hText / 7f
        val t = PixelFont.clean(p.title.uppercase())
        drawPixelText(t, Offset((w - PixelFont.width(t, px)) / 2, (m.head - 7 * px) / 2), px, style.headInk)
    } else {
        text(p.title, w / 2, m.head * 0.68f, hText, style.headInk, style.headFace, Align.Center, maxWidth = w * 0.7f)
    }
    chevron(Offset(pad + m.head * 0.12f, m.head / 2), m.head * 0.16f, style.headInk, left = true)
    if (isPlaying) {
        val s = m.head * 0.18f
        val c = Offset(w - pad - s, m.head / 2)
        drawPath(Path().apply { moveTo(c.x - s * 0.6f, c.y - s); lineTo(c.x + s * 0.8f, c.y); lineTo(c.x - s * 0.6f, c.y + s); close() }, style.headInk)
    }
    val rows = p.rows
    if (rows.isEmpty()) {
        val y = m.head + (size.height - m.head) / 2
        if (style.pixel) {
            val px = m.row * 0.5f / 7f
            val t = PixelFont.clean(b.emptyText.uppercase())
            val fit = (t.length).coerceAtMost(((w - pad * 2) / (6 * px)).toInt().coerceAtLeast(1))
            drawPixelText(t.take(fit), Offset((w - PixelFont.width(t.take(fit), px)) / 2, y - 3.5f * px), px, style.dim)
        } else {
            text(b.emptyText, w / 2, y, m.row * 0.36f, style.dim, style.face, Align.Center, maxWidth = w - pad * 2)
        }
        return
    }
    val top = p.top.coerceIn(0, (rows.size - m.visible).coerceAtLeast(0))
    val scrollW = if (rows.size > m.visible) w * 0.025f else 0f
    clipRect(0f, m.head + 1f, w, size.height) {
        for (i in 0 until m.visible) {
            val idx = top + i
            val r = rows.getOrNull(idx) ?: break
            val y0 = m.head + 1f + i * m.row
            val sel = idx == p.sel
            if (sel) drawRect(style.selBg, Offset(0f, y0), Size(w - scrollW, m.row))
            val ink = if (sel) style.selInk else style.ink
            val dim = if (sel) style.selDim else style.dim
            val right = w - scrollW - pad
            val chevW = if (r.opens) m.row * 0.3f else 0f
            if (r.opens) chevron(Offset(right - chevW * 0.4f, y0 + m.row / 2), m.row * 0.13f, ink, left = false)
            if (style.pixel) {
                val px = m.row * 0.52f / 7f
                val maxChars = ((right - chevW - pad) / (6 * px)).toInt().coerceAtLeast(1)
                var label = PixelFont.clean(r.label.uppercase())
                if (label.length > maxChars) label = label.take(maxChars - 1) + "."
                drawPixelText(label, Offset(pad, y0 + (m.row - 7 * px) / 2), px, ink)
            } else {
                val size1 = m.row * 0.38f
                if (r.detail.isNotEmpty()) {
                    // two lines when the rows are tall, otherwise the detail sits on the right
                    if (style.rows <= 6) {
                        text(r.label, pad, y0 + m.row * 0.46f, size1, ink, style.face, maxWidth = right - chevW - pad)
                        text(r.detail, pad, y0 + m.row * 0.82f, m.row * 0.27f, dim, style.face, maxWidth = right - chevW - pad)
                    } else {
                        val dw = minOf(measureText(r.detail, m.row * 0.3f, style.face), (right - pad) * 0.4f)
                        text(r.label, pad, y0 + m.row * 0.66f, size1, ink, style.face, maxWidth = right - chevW - pad - dw - pad)
                        text(r.detail, right - chevW, y0 + m.row * 0.66f, m.row * 0.3f, dim, style.face, Align.Right, maxWidth = dw)
                    }
                } else {
                    text(r.label, pad, y0 + m.row * 0.64f, size1, ink, style.face, maxWidth = right - chevW - pad)
                }
            }
            if (!sel && i < m.visible - 1) drawLine(style.rule.copy(alpha = style.rule.alpha * 0.4f), Offset(pad, y0 + m.row), Offset(w - scrollW, y0 + m.row), 1f)
        }
    }
    if (scrollW > 0f) {
        val trackTop = m.head + 1f
        val trackH = size.height - trackTop
        drawRect(style.rule.copy(alpha = 0.25f), Offset(w - scrollW, trackTop), Size(scrollW, trackH))
        val thumbH = (trackH * m.visible / rows.size).coerceAtLeast(trackH * 0.08f)
        val thumbY = trackTop + (trackH - thumbH) * top / (rows.size - m.visible).coerceAtLeast(1)
        drawRect(style.ink, Offset(w - scrollW, thumbY), Size(scrollW, thumbH))
    }
}

private fun DrawScope.chevron(at: Offset, s: Float, color: Color, left: Boolean) {
    val d = if (left) -1f else 1f
    drawPath(
        Path().apply { moveTo(at.x - d * s * 0.5f, at.y - s); lineTo(at.x + d * s * 0.5f, at.y); lineTo(at.x - d * s * 0.5f, at.y + s) },
        color,
        style = androidx.compose.ui.graphics.drawscope.Stroke(width = s * 0.45f, cap = androidx.compose.ui.graphics.StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round),
    )
}

/**
 * Touch on the device's screen while the menu is showing: drag to scroll, tap a row to choose it,
 * tap the title bar to go back.
 */
@Composable
fun BrowserTouch(b: MusicBrowser, style: BrowserStyle, modifier: Modifier) {
    val view = LocalView.current
    val st by rememberUpdatedState(style)
    Box(
        modifier.pointerInput(b) {
            awaitEachGesture {
                val down = awaitFirstDown()
                val m = browserMetrics(Size(size.width.toFloat(), size.height.toFloat()), st)
                var dragged = false
                var acc = 0f
                var last = down.position.y
                while (true) {
                    val ev = awaitPointerEvent()
                    val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                    if (!ch.pressed) break
                    val dy = ch.position.y - last
                    last = ch.position.y
                    acc += dy
                    if (abs(ch.position.y - down.position.y) > m.row * 0.25f) dragged = true
                    if (dragged) {
                        // finger up = list moves up = further down the list
                        while (acc <= -m.row * 0.6f) { acc += m.row * 0.6f; b.move(1); view.tick() }
                        while (acc >= m.row * 0.6f) { acc -= m.row * 0.6f; b.move(-1); view.tick() }
                        ch.consume()
                    }
                }
                if (!dragged) {
                    val y = down.position.y
                    if (y < m.head) b.back()
                    else {
                        val p = b.page
                        val top = p?.top?.coerceIn(0, ((p.rows.size) - m.visible).coerceAtLeast(0)) ?: 0
                        b.tap(top + ((y - m.head) / m.row).toInt())
                    }
                    view.tick()
                }
            }
        },
    )
}

/** What a handheld's buttons do: normal playback, or menu navigation while the music menu is open. */
class HandheldControls(val dpad: (Int) -> Unit, val a: () -> Unit, val b: () -> Unit, val menu: () -> Unit)

fun handheldControls(env: SkinEnv): HandheldControls {
    val br = env.browser
    fun browsing() = br?.isOpen == true
    return HandheldControls(
        dpad = { arm ->
            if (browsing()) when (arm) { 0 -> br!!.move(-1); 1 -> br!!.select(); 2 -> br!!.move(1); else -> br!!.back() }
            else when (arm) { 0 -> env.actions.volumeUp(); 1 -> env.actions.next(); 2 -> env.actions.volumeDown(); else -> env.actions.previous() }
        },
        a = { if (browsing()) br!!.select() else env.actions.playPause() },
        b = { if (browsing()) br!!.back() else env.actions.toggleShuffle() },
        menu = { if (br != null) br.menu() else env.actions.openMenu() },
    )
}

/**
 * For devices without a screen to browse on: tapping this part of the device (its display, cassette
 * window or masthead) opens the songs on the phone. A tap on the album art inside it still flips the art.
 */
@Composable
fun DeviceScope.LibraryTapZone(
    env: SkinEnv,
    rect: androidx.compose.ui.geometry.Rect,
    /** Where [rect] is on the phone screen, when the device is drawn in its own (e.g. rotated) space. */
    onScreen: androidx.compose.ui.geometry.Rect = rect,
    art: (() -> androidx.compose.ui.geometry.Rect?)? = null,
) {
    val view = LocalView.current
    androidx.compose.runtime.LaunchedEffect(onScreen) { env.onMusicAnchor(CoachTarget(onScreen, SpotShape.RoundRect(0.12f))) }
    val artRect by rememberUpdatedState(art)
    Box(
        Modifier.at(rect).pointerInput(env.actions) {
            detectTapGestures { p ->
                com.retrodeck.app.ui.render.TactileEngine.playPress(view)
                val a = artRect?.invoke()
                if (a != null && a.contains(p + rect.topLeft)) env.actions.toggleRawArt() else env.actions.openLibrary()
            }
        },
    )
    MusicBadge(env, rect)
}

/**
 * A "MY MUSIC" tag that is always on screenless devices, hanging from the bottom edge of the part that
 * opens your songs, so nobody has to guess where the library is. It breathes until the library is first
 * opened, then sits still.
 */
@Composable
private fun DeviceScope.MusicBadge(env: SkinEnv, zone: androidx.compose.ui.geometry.Rect) {
    val label = androidx.compose.ui.res.stringResource(com.retrodeck.app.R.string.music_badge)
    val flags by com.retrodeck.app.SkinPrefs.flags.collectAsState()
    val fresh = "lib_opened" !in flags
    val t = androidx.compose.animation.core.rememberInfiniteTransition(label = "badge")
    val wave = t.animateFloat(
        0f, 1f,
        androidx.compose.animation.core.infiniteRepeatable(
            androidx.compose.animation.core.tween(1100),
            androidx.compose.animation.core.RepeatMode.Reverse,
        ),
        label = "badge",
    )
    val size = dp(10.5f)
    val bh = dp(22f)
    val bw = measureText(label, size, Faces.sansBlack, 0.1f) + dp(22f)
    val r = androidx.compose.ui.geometry.Rect(
        zone.center.x - bw / 2f, zone.bottom - bh * 0.5f, zone.center.x + bw / 2f, zone.bottom + bh * 0.5f,
    )
    val view = LocalView.current
    androidx.compose.foundation.Canvas(
        Modifier.at(r.inflate(dp(6f))).pointerInput(env.actions) {
            detectTapGestures {
                com.retrodeck.app.ui.render.TactileEngine.playPress(view)
                env.actions.openLibrary()
            }
        },
    ) {
        val pulse = if (fresh) wave.value else 0f
        val pad = dp(6f)
        val body = androidx.compose.ui.geometry.Rect(pad, pad, pad + bw, pad + bh)
        val corner = androidx.compose.ui.geometry.CornerRadius(bh / 2f)
        // a soft halo while it is still new
        if (pulse > 0f) {
            val grow = dp(5f) * pulse
            drawRoundRect(
                Color(0xFFFF5A36).copy(alpha = 0.45f * (1f - pulse)),
                Offset(body.left - grow, body.top - grow), Size(body.width + grow * 2, body.height + grow * 2),
                androidx.compose.ui.geometry.CornerRadius(bh / 2f + grow),
            )
        }
        drawRoundRect(Color.Black.copy(alpha = 0.35f), body.topLeft + Offset(0f, dp(1.5f)), body.size, corner)
        drawRoundRect(Color(0xFFFF5A36), body.topLeft, body.size, corner)
        drawRoundRect(
            Color.White.copy(alpha = 0.25f), body.topLeft, body.size, corner,
            style = androidx.compose.ui.graphics.drawscope.Stroke(dp(1f)),
        )
        text(label, body.center.x, body.center.y + size * 0.36f, size, Color.White, Faces.sansBlack, Align.Center, spacing = 0.1f)
    }
}

/** Tells the host where this device's "your music" control is (a one-time pointer shows it). */
@Composable
fun MusicAnchorAt(env: SkinEnv, rect: androidx.compose.ui.geometry.Rect, shape: SpotShape = SpotShape.RoundRect(0.25f)) {
    androidx.compose.runtime.LaunchedEffect(rect, shape) { env.onMusicAnchor(CoachTarget(rect, shape)) }
}

/** What a handheld's printed D-pad labels say: music controls normally, menu moves while the music menu is open (up, down, left, right). A and B read OPEN and BACK then too. */
fun dpadLabels(browsing: Boolean): List<String> =
    if (browsing) listOf("UP", "DOWN", "BACK", "OPEN") else listOf("VOL+", "VOL–", "PREV", "NEXT")
