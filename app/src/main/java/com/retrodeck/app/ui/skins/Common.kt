package com.retrodeck.app.ui.skins

import android.graphics.Bitmap
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.retrodeck.app.media.ArtCache
import com.retrodeck.app.media.NowPlaying
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlin.math.PI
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
            delay(250)
            pos = np.livePosition()
        }
    }
    return pos
}

/**
 * A clock that only advances while music plays, with inertia: it spins up when play starts and
 * coasts to a stop on pause — reels, discs and needles all hang off this.
 */
@Stable
class MusicClock {
    /** Seconds of "music time" elapsed (advances at [energy] speed). */
    var t by mutableFloatStateOf(0f)
    /** 0 = stopped, 1 = full speed. */
    var energy by mutableFloatStateOf(0f)

    /** Beat pulse 0..1 at ~118 bpm, sharp attack and decay. */
    fun beat(bpm: Float = 118f): Float {
        val phase = (t * bpm / 60f) % 1f
        return exp(-phase * 7f) * energy
    }

    /** Fake but musical-looking spectrum level for band [i] of [n], 0..1. */
    fun level(i: Int, n: Int): Float {
        val f = i.toFloat() / n
        val wobble = 0.5f + 0.5f * sin(t * (2.3f + f * 5.1f) + i * 1.7f)
        val shimmer = 0.5f + 0.5f * sin(t * (7.9f + f * 11f) + i * 0.6f)
        val bass = beat() * (1f - f) * 0.7f
        val v = 0.18f + 0.45f * wobble * (1f - 0.45f * f) + 0.25f * shimmer * f + bass
        return (v * energy).coerceIn(0f, 1f)
    }
}

@Composable
fun rememberMusicClock(playing: Boolean, spinUpSeconds: Float = 0.6f): MusicClock {
    val clock = remember { MusicClock() }
    val isPlaying by rememberUpdatedState(playing)
    LaunchedEffect(clock) {
        while (true) {
            if (!isPlaying && clock.energy == 0f) {
                snapshotFlow { isPlaying }.first { it }
            }
            var last = 0L
            while (isPlaying || clock.energy > 0f) {
                withFrameNanos { now ->
                    if (last != 0L) {
                        val dt = ((now - last) / 1e9f).coerceAtMost(0.1f)
                        val target = if (isPlaying) 1f else 0f
                        val step = dt / spinUpSeconds
                        clock.energy = if (target > clock.energy) min(1f, clock.energy + step) else (clock.energy - step).coerceAtLeast(0f)
                        clock.t += dt * clock.energy
                    }
                    last = now
                }
            }
        }
    }
    return clock
}

// ------------------------------------------------------------------ buttons

/**
 * A physical-feeling push button: sinks when pressed, buzzes the haptic motor, fires on release.
 * [face] draws the button; it receives whether it's currently held down.
 */
@Composable
fun PressButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(8.dp),
    depth: Dp = 4.dp,
    enabled: Boolean = true,
    onLongPress: (() -> Unit)? = null,
    face: @Composable BoxScope.(pressed: Boolean) -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    var pressed by remember { mutableStateOf(false) }
    val click by rememberUpdatedState(onClick)
    val long by rememberUpdatedState(onLongPress)
    Box(
        modifier
            .shadow(if (pressed) depth * 0.3f else depth, shape, clip = false)
            .graphicsLayer {
                translationY = if (pressed) depth.toPx() * 0.6f else 0f
                scaleX = if (pressed) 0.98f else 1f
                scaleY = if (pressed) 0.98f else 1f
            }
            .clip(shape)
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectTapGestures(
                    onPress = {
                        pressed = true
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        tryAwaitRelease()
                        pressed = false
                    },
                    onTap = { click() },
                    onLongPress = long?.let { { _ -> haptics.performHapticFeedback(HapticFeedbackType.LongPress); it() } },
                )
            },
        contentAlignment = Alignment.Center,
    ) { face(pressed) }
}

// ------------------------------------------------------------------ text

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MarqueeText(text: String, style: TextStyle, modifier: Modifier = Modifier) {
    BasicText(
        text = text,
        style = style,
        maxLines = 1,
        modifier = modifier.basicMarquee(iterations = Int.MAX_VALUE, repeatDelayMillis = 1500, initialDelayMillis = 1200),
    )
}

@Composable
fun Txt(text: String, style: TextStyle, modifier: Modifier = Modifier, maxLines: Int = 1) {
    BasicText(text, modifier, style, overflow = TextOverflow.Ellipsis, maxLines = maxLines)
}

// ------------------------------------------------------------------ album art

/** Deterministic pleasant colors from a string, for art placeholders. */
fun colorsFor(seed: String): Pair<Color, Color> {
    val h = abs(seed.hashCode())
    val hue1 = (h % 360).toFloat()
    val hue2 = (hue1 + 40 + (h / 360) % 80) % 360
    return Color.hsv(hue1, 0.55f, 0.85f) to Color.hsv(hue2, 0.65f, 0.45f)
}

@Composable
fun AlbumArt(
    np: NowPlaying,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(4.dp),
    pixelated: Bitmap? = null,
) {
    Box(modifier.clip(shape)) {
        val bmp = pixelated ?: np.art
        if (bmp != null) {
            Image(
                painter = remember(bmp) {
                    BitmapPainter(bmp.asImageBitmap(), IntOffset.Zero, IntSize(bmp.width, bmp.height),
                        filterQuality = if (pixelated != null) FilterQuality.None else FilterQuality.Low)
                },
                contentDescription = "Album art",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            val (a, b) = colorsFor(np.album.ifBlank { np.title })
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Brush.linearGradient(listOf(a, b)))
                    .drawBehind { drawPlaceholderRecord() },
            )
        }
    }
}

private fun DrawScope.drawPlaceholderRecord() {
    val r = size.minDimension * 0.32f
    drawCircle(Color.Black.copy(alpha = 0.55f), r, center)
    for (k in 1..3) drawCircle(Color.White.copy(alpha = 0.08f), r * (0.5f + k * 0.15f), center, style = androidx.compose.ui.graphics.drawscope.Stroke(1f))
    drawCircle(Color.White.copy(alpha = 0.75f), r * 0.3f, center)
    drawCircle(Color.Black.copy(alpha = 0.7f), r * 0.06f, center)
}

@Composable
fun rememberPosterized(art: Bitmap?, size: Int, palette: IntArray): Bitmap? =
    remember(art, size) { art?.let { ArtCache.posterize(it, size, palette) } }

@Composable
fun rememberPixelated(art: Bitmap?, size: Int): Bitmap? =
    remember(art, size) { art?.let { ArtCache.pixelate(it, size) } }

// ------------------------------------------------------------------ drawing helpers

/** Horizontal scanlines / LCD pixel grid overlay. */
fun DrawScope.drawLcdGrid(color: Color, pitch: Float) {
    var y = 0f
    while (y < size.height) {
        drawLine(color, Offset(0f, y), Offset(size.width, y), 1f)
        y += pitch
    }
    var x = 0f
    while (x < size.width) {
        drawLine(color, Offset(x, 0f), Offset(x, size.height), 1f)
        x += pitch
    }
}

/** Simple battery glyph used by several LCDs. */
fun DrawScope.drawBattery(color: Color, topLeft: Offset, w: Float, h: Float, level: Float = 0.8f) {
    val s = androidx.compose.ui.graphics.drawscope.Stroke(h * 0.12f)
    drawRect(color, topLeft, androidx.compose.ui.geometry.Size(w * 0.9f, h), style = s)
    drawRect(color, Offset(topLeft.x + w * 0.9f, topLeft.y + h * 0.3f), androidx.compose.ui.geometry.Size(w * 0.1f, h * 0.4f))
    val pad = h * 0.22f
    drawRect(color, Offset(topLeft.x + pad, topLeft.y + pad), androidx.compose.ui.geometry.Size((w * 0.9f - pad * 2) * level, h - pad * 2))
}

const val TAU = (2 * PI).toFloat()
