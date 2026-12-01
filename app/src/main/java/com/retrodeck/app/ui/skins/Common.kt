package com.retrodeck.app.ui.skins

import android.graphics.Bitmap
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameMillis
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.retrodeck.app.media.ArtCache
import com.retrodeck.app.media.NowPlaying
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin

// ------------------------------------------------------------------ time & motion

fun formatTime(ms: Long): String {
    val total = (ms / 1000).coerceAtLeast(0)
    return "%d:%02d".format(total / 60, total % 60)
}

/** Live playback position that ticks while playing. */
@Composable
fun rememberLivePosition(np: NowPlaying): Long {
    var pos by remember { mutableLongStateOf(np.livePosition()) }
    LaunchedEffect(np) {
        pos = np.livePosition()
        while (np.isPlaying) {
            delay(200)
            pos = np.livePosition()
        }
    }
    return pos
}

/**
 * Live playback position as State. Use with `val pos by rememberLivePositionState(np)` so it's read
 * only inside draw code: the clock then redraws just that layer, not the whole device, as it ticks.
 */
@Composable
fun rememberLivePositionState(np: NowPlaying): State<Long> {
    val pos = remember { androidx.compose.runtime.mutableLongStateOf(np.livePosition()) }
    LaunchedEffect(np) {
        pos.longValue = np.livePosition()
        while (np.isPlaying) {
            delay(200)
            pos.longValue = np.livePosition()
        }
    }
    return pos
}

/** Wall-clock frame time; read it only inside draw lambdas so only that layer redraws. */
@Composable
fun rememberFrameTime(): State<Long> = produceState(0L) {
    while (true) withFrameMillis { value = it }
}

/**
 * A clock that only advances while music plays, with inertia: it spins up when play starts and
 * coasts to a stop on pause. Reels, discs, needles and speakers all hang off this.
 */
@Stable
class MusicClock(private val fixed: FloatArray? = null) {
    /** Seconds of "music time" (advances while playing) — drives reels and discs, which are mechanical, not visualizers. */
    var t by mutableFloatStateOf(0f)
    /** 0 = stopped, 1 = full speed (inertia for spinning parts). */
    var energy by mutableFloatStateOf(0f)
    /** Bumps every frame so draw code that reads levels redraws. */
    var frame by mutableIntStateOf(0)
    /** Counts detected beats (bass onsets) — e.g. the pet swaps dance pose on each one. */
    var beats by mutableIntStateOf(0)

    private val shown = FloatArray(com.retrodeck.app.media.AudioAnalyzer.BANDS).also { fixed?.copyInto(it) }
    private val target = FloatArray(com.retrodeck.app.media.AudioAnalyzer.BANDS)
    private var bass = fixed?.let { com.retrodeck.app.media.AudioAnalyzer.bass(it) } ?: 0f
    private var armed = true

    /** Pulls the latest real levels and eases toward them: quick attack, slower release (like real meters). */
    internal fun pull(dt: Float) {
        com.retrodeck.app.media.AudioAnalyzer.read(target)
        val up = min(1f, dt * 30f)
        val down = min(1f, dt * 7f)
        for (i in shown.indices) shown[i] += (target[i] - shown[i]) * (if (target[i] > shown[i]) up else down)
        val b = com.retrodeck.app.media.AudioAnalyzer.bass(shown)
        bass = b
        if (armed && b > 0.62f) { beats++; armed = false } else if (b < 0.42f) armed = true
        frame++
    }

    val active: Boolean get() = shown.any { it > 0.01f }

    /** Bass punch 0..1 from the real audio. */
    fun beat(): Float {
        frame
        return ((bass - 0.25f) / 0.75f).coerceIn(0f, 1f)
    }

    /** Real level of band [i] of [n] (resampled from the analyzer's bands), 0..1. */
    fun level(i: Int, n: Int): Float {
        frame
        val pos = (i + 0.5f) / n * shown.size - 0.5f
        val i0 = pos.toInt().coerceIn(0, shown.size - 1)
        val i1 = (i0 + 1).coerceAtMost(shown.size - 1)
        val f = (pos - i0).coerceIn(0f, 1f)
        return (shown[i0] * (1 - f) + shown[i1] * f).coerceIn(0f, 1f)
    }
}

@Composable
fun rememberMusicClock(playing: Boolean, spinUpSeconds: Float = 0.6f): MusicClock {
    val clock = remember { MusicClock() }
    val isPlaying by rememberUpdatedState(playing)
    LaunchedEffect(clock) {
        while (true) {
            if (!isPlaying && clock.energy == 0f && !clock.active) snapshotFlow { isPlaying }.first { it }
            var last = 0L
            while (isPlaying || clock.energy > 0f || clock.active) {
                withFrameNanos { now ->
                    if (last != 0L) {
                        val dt = ((now - last) / 1e9f).coerceAtMost(0.1f)
                        val step = dt / spinUpSeconds
                        clock.energy = if (isPlaying) min(1f, clock.energy + step) else (clock.energy - step).coerceAtLeast(0f)
                        clock.t += dt * clock.energy
                        clock.pull(dt)
                    }
                    last = now
                }
            }
        }
    }
    return clock
}

/** A clock frozen at a widget frame: its time, plus the real audio levels captured for that frame. */
fun WidgetFrame.clock(): MusicClock = MusicClock(levels).apply {
    t = this@clock.t
    energy = if (np.isPlaying) 1f else 0f
    beats = beatIndex
}

/** Horizontal scroll offset for marquee text that doesn't fit (with a pause at the start). */
fun marquee(timeMs: Long, textW: Float, boxW: Float, pxPerSec: Float): Float {
    if (textW <= boxW) return 0f
    val gap = boxW * 0.35f
    val travel = textW + gap
    val pause = 1400L
    val cycle = (travel / pxPerSec * 1000).toLong() + pause
    val t = timeMs % cycle
    return if (t < pause) 0f else (t - pause) / 1000f * pxPerSec
}

/** The phone's live battery level. */
@Composable
fun rememberBattery(): State<com.retrodeck.app.media.Battery> =
    com.retrodeck.app.media.BatteryMonitor.state.collectAsState()

// ------------------------------------------------------------------ album art

fun colorsFor(seed: String): Pair<Color, Color> {
    val h = abs(seed.hashCode())
    val hue1 = (h % 360).toFloat()
    val hue2 = (hue1 + 40 + (h / 360) % 80) % 360
    return Color.hsv(hue1, 0.55f, 0.85f) to Color.hsv(hue2, 0.65f, 0.45f)
}

@Composable
fun rememberArt(art: Bitmap?): ImageBitmap? = remember(art) { art?.asImageBitmap() }

@Composable
fun rememberPosterized(art: Bitmap?, size: Int, palette: IntArray): ImageBitmap? =
    remember(art, size) { art?.let { ArtCache.posterize(it, size, palette).asImageBitmap() } }

@Composable
fun rememberPixelated(art: Bitmap?, size: Int, levels: Int = 4): ImageBitmap? =
    remember(art, size) { art?.let { ArtCache.pixelate(it, size, levels).asImageBitmap() } }

/** Album art (or a generated record-sleeve placeholder) cropped into [rect]. */
fun DrawScope.drawArt(img: ImageBitmap?, rect: Rect, seed: String, pixelated: Boolean = false) {
    if (img != null) {
        val side = min(img.width, img.height)
        drawImage(
            img,
            srcOffset = IntOffset((img.width - side) / 2, (img.height - side) / 2),
            srcSize = IntSize(side, side),
            dstOffset = IntOffset(rect.left.toInt(), rect.top.toInt()),
            dstSize = IntSize(rect.width.toInt(), rect.height.toInt()),
            filterQuality = if (pixelated) FilterQuality.None else FilterQuality.Medium,
        )
    } else {
        val (a, b) = colorsFor(seed)
        drawRect(Brush.linearGradient(listOf(a, b), rect.topLeft, rect.bottomRight), rect.topLeft, rect.size)
        val c = rect.center
        val r = min(rect.width, rect.height) * 0.34f
        drawCircle(Color.Black.copy(alpha = 0.6f), r, c)
        for (k in 1..3) drawCircle(Color.White.copy(alpha = 0.08f), r * (0.5f + k * 0.15f), c, style = Stroke(1f))
        drawCircle(Color.White.copy(alpha = 0.8f), r * 0.3f, c)
        drawCircle(Color.Black.copy(alpha = 0.7f), r * 0.06f, c)
    }
}

/** Maps an image to shades of one color (luminance x [c]) — for art seen through tinted glass or printed in one ink. */
fun monoTint(c: Color): androidx.compose.ui.graphics.ColorFilter = androidx.compose.ui.graphics.ColorFilter.colorMatrix(
    androidx.compose.ui.graphics.ColorMatrix(
        floatArrayOf(
            0.299f * c.red, 0.587f * c.red, 0.114f * c.red, 0f, 0f,
            0.299f * c.green, 0.587f * c.green, 0.114f * c.green, 0f, 0f,
            0.299f * c.blue, 0.587f * c.blue, 0.114f * c.blue, 0f, 0f,
            0f, 0f, 0f, 1f, 0f,
        ),
    ),
)

fun desaturate(amount: Float): androidx.compose.ui.graphics.ColorFilter =
    androidx.compose.ui.graphics.ColorFilter.colorMatrix(androidx.compose.ui.graphics.ColorMatrix().apply { setToSaturation(1f - amount) })

/** Center-cropped art drawn with a filter / blend so it reads as part of the device (printed, burnt, backlit). */
fun DrawScope.drawArtStyled(
    img: ImageBitmap,
    rect: Rect,
    alpha: Float = 1f,
    filter: androidx.compose.ui.graphics.ColorFilter? = null,
    blend: androidx.compose.ui.graphics.BlendMode = androidx.compose.ui.graphics.BlendMode.SrcOver,
) {
    val side = min(img.width, img.height)
    drawImage(
        img,
        srcOffset = IntOffset((img.width - side) / 2, (img.height - side) / 2),
        srcSize = IntSize(side, side),
        dstOffset = IntOffset(rect.left.toInt(), rect.top.toInt()),
        dstSize = IntSize(rect.width.toInt().coerceAtLeast(1), rect.height.toInt().coerceAtLeast(1)),
        alpha = alpha,
        colorFilter = filter,
        blendMode = blend,
        filterQuality = FilterQuality.Medium,
    )
}

/** A tiny pixel-art record used when an LCD has no art to posterize. */
fun pixelRecord(n: Int, seed: String): FloatArray {
    val off = (abs(seed.hashCode()) % 7) / 20f
    return FloatArray(n * n) { i ->
        val x = (i % n) / n.toFloat() - 0.5f
        val y = (i / n) / n.toFloat() - 0.5f
        val d = kotlin.math.sqrt(x * x + y * y)
        when {
            d < 0.06f -> 1f
            d < 0.16f -> 0.66f + off
            d < 0.44f -> if (((d * 30).toInt() % 2) == 0) 0.05f else 0.2f
            else -> 0.95f
        }
    }
}

/** Pixel-art record sleeve for LCD skins when the player gives no album art. */
fun pixelPlaceholder(seed: String, n: Int): ImageBitmap {
    val (a, b) = colorsFor(seed)
    val lum = pixelRecord(n, seed)
    val px = IntArray(n * n) { i ->
        val l = lum[i]
        val x = (i % n).toFloat() / n
        val base = if (l > 0.9f) androidx.compose.ui.graphics.lerp(a, b, x) else if (l > 0.6f) Color(0xFFF4F0E6) else if (l > 0.15f) Color(0xFF2A2A2E) else Color(0xFF101012)
        android.graphics.Color.argb(255, (base.red * 255).toInt(), (base.green * 255).toInt(), (base.blue * 255).toInt())
    }
    return Bitmap.createBitmap(px, n, n, Bitmap.Config.ARGB_8888).asImageBitmap()
}

// ------------------------------------------------------------------ UI text (non-device chrome)

@Composable
fun Txt(text: String, style: TextStyle, modifier: Modifier = Modifier, maxLines: Int = 1) {
    BasicText(text, modifier, style, overflow = TextOverflow.Ellipsis, maxLines = maxLines)
}

/** Rect helper for layouts expressed as fractions of the device. */
fun frac(w: Float, h: Float, l: Float, t: Float, r: Float, b: Float) = Rect(w * l, h * t, w * r, h * b)

@Suppress("unused")
private val keepOffset = Offset.Zero
