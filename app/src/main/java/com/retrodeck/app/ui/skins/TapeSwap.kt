package com.retrodeck.app.ui.skins

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import com.retrodeck.app.media.NowPlaying
import kotlin.math.abs

/**
 * When the song changes, the old cassette slides out of the deck and the next one slides in.
 * The state is only read while drawing, so the animation redraws the tape and nothing else.
 */
@Stable
class TapeSwap internal constructor(
    private val current: State<NowPlaying>,
    private val previous: State<NowPlaying?>,
    private val progress: State<Float>,
    private val ref: TrackRef,
) {
    /** Draws [tape] for the current track, or both tapes mid-swap, clipped to [clip]. */
    fun draw(scope: DrawScope, clip: Rect, tape: DrawScope.(NowPlaying) -> Unit) = with(scope) {
        val cur = current.value
        // On the very first frame of a new song the animation hasn't started yet: keep showing the old tape
        // (instead of flashing the new one) until it has.
        val pending = previous.value == null && cur.hasTrack && trackKey(cur) != ref.key
        val old = previous.value ?: if (pending) ref.np else null
        val p = if (pending) 0f else progress.value
        if (old == null || p >= 1f) {
            tape(current.value)
            return@with
        }
        val e = 1f - (1f - p) * (1f - p) * (1f - p)
        val dx = clip.width * 1.05f
        clipRect(clip.left, clip.top, clip.right, clip.bottom) {
            translate(left = -dx * e) { tape(old) }
            translate(left = dx * (1f - e)) { tape(current.value) }
        }
    }
}

@Composable
fun rememberTapeSwap(np: NowPlaying): TapeSwap {
    val key = trackKey(np)
    val ref = remember { TrackRef(key, np) }
    val previous = remember { mutableStateOf<NowPlaying?>(null) }
    val progress = remember { Animatable(1f) }
    // keep the remembered "last track" current while the same song plays on
    SideEffect { if (ref.key == key) ref.np = np }
    LaunchedEffect(key) {
        if (ref.key != key) {
            val old = ref.np
            ref.key = key
            ref.np = np
            if (np.hasTrack) {
                previous.value = old
                progress.snapTo(0f)
                progress.animateTo(1f, tween(750, easing = LinearEasing))
                previous.value = null
            }
        }
    }
    val current = rememberUpdatedState(np)
    return remember { TapeSwap(current, previous, progress.asState(), ref) }
}

internal class TrackRef(var key: String, var np: NowPlaying)

private fun trackKey(np: NowPlaying) = "${np.title}|${np.artist}|${np.album}"

/** How one cassette looks: shell, paper label, stripes and pen. Each song gets its own tape. */
class TapeStyle(
    val shellTop: Color,
    val shellMid: Color,
    val shellBottom: Color,
    val paper: Color,
    val stripeA: Color,
    val stripeB: Color,
    val rule: Color,
    val pen: Color,
    val ink: Color,
    /** 0 none, 1 polka dots, 2 chevrons, 3 grid. */
    val pattern: Int = 0,
)

object TapeStyles {
    val all: List<TapeStyle> = listOf(
        // 0 classic cream paper, red and orange stripes (the original look)
        TapeStyle(Color(0xFF34343A), Color(0xFF222226), Color(0xFF1A1A1D), Color(0xFFF2E9D2), Color(0xFFE8542F), Color(0xFFF3A33A), Color(0xFF9DB4D9), Color(0xFF1B2A6B), Color(0xFF2B2B2B)),
        // 1 chrome
        TapeStyle(Color(0xFF4A4D55), Color(0xFF30333A), Color(0xFF23252A), Color(0xFFC9CED6), Color(0xFF1D3A6B), Color(0xFF6FA8DC), Color(0xFF8A94A6), Color(0xFF0E1B3D), Color(0xFF1B1D22)),
        // 2 retro gold
        TapeStyle(Color(0xFF2B2B2E), Color(0xFF1C1C1F), Color(0xFF141416), Color(0xFFD9B04A), Color(0xFF5A3A1A), Color(0xFFF3E3B0), Color(0xFFB08A2E), Color(0xFF3A2410), Color(0xFF2A1C0C)),
        // 3 pink polka dot
        TapeStyle(Color(0xFFE88DB3), Color(0xFFD96B9A), Color(0xFFB9507F), Color(0xFFFFE0EC), Color(0xFFE23D86), Color(0xFFFF9CC4), Color(0xFFF2A8C6), Color(0xFF7A1F4B), Color(0xFF5A1A38), pattern = 1),
        // 4 80s geometric
        TapeStyle(Color(0xFF2B2F5C), Color(0xFF1E2145), Color(0xFF14172F), Color(0xFFF7F7FA), Color(0xFF14B8B8), Color(0xFF9B4BD1), Color(0xFFB8C4E6), Color(0xFF1F2A6B), Color(0xFF1F2147), pattern = 2),
        // 5 clear shell
        TapeStyle(Color(0xFF9DB0C2), Color(0xFF7F93A8), Color(0xFF677A8F), Color(0xFFFAFAF6), Color(0xFF2E9E6B), Color(0xFFB8E6C9), Color(0xFFA8C8B8), Color(0xFF1B3B2C), Color(0xFF23302A), pattern = 3),
        // 6 black with neon stripes
        TapeStyle(Color(0xFF26262B), Color(0xFF16161A), Color(0xFF0D0D10), Color(0xFF15151A), Color(0xFFB6FF3B), Color(0xFFFF3B9A), Color(0xFF3A3A44), Color(0xFFEDEDED), Color(0xFFDADAE0)),
        // 7 sunburst red
        TapeStyle(Color(0xFF8A2A2A), Color(0xFF6E1F1F), Color(0xFF521616), Color(0xFFF3E3C3), Color(0xFF151515), Color(0xFFC62F2F), Color(0xFFD9B58A), Color(0xFF3A1010), Color(0xFF2B1A1A)),
    )

    /** Tape for a track: the same song always gets the same cassette; an idle deck keeps the original. */
    fun of(np: NowPlaying): TapeStyle =
        if (!np.hasTrack) all[0] else all[abs("${np.title}|${np.artist}".hashCode()) % all.size]
}

/** Polka dots, chevrons or a grid printed lightly over a label. */
fun DrawScope.drawTapePattern(style: TapeStyle, r: Rect) {
    if (style.pattern == 0) return
    val col = style.stripeA.copy(alpha = 0.16f)
    clipRect(r.left, r.top, r.right, r.bottom) {
        when (style.pattern) {
            1 -> {
                val step = r.height / 6f
                var row = 0
                var y = r.top + step / 2
                while (y < r.bottom + step) {
                    var x = r.left + (if (row % 2 == 0) 0f else step / 2)
                    while (x < r.right + step) {
                        drawCircle(col, step * 0.2f, androidx.compose.ui.geometry.Offset(x, y))
                        x += step
                    }
                    y += step / 2
                    row++
                }
            }
            2 -> {
                val step = r.height / 5f
                var x = r.left - step
                while (x < r.right + step) {
                    for (k in 0..4) {
                        val y = r.top + k * step
                        drawLine(col, androidx.compose.ui.geometry.Offset(x, y), androidx.compose.ui.geometry.Offset(x + step / 2, y + step / 2), 2.2f)
                        drawLine(col, androidx.compose.ui.geometry.Offset(x + step / 2, y + step / 2), androidx.compose.ui.geometry.Offset(x + step, y), 2.2f)
                    }
                    x += step
                }
            }
            else -> {
                val step = r.height / 8f
                var x = r.left
                while (x < r.right) { drawLine(col, androidx.compose.ui.geometry.Offset(x, r.top), androidx.compose.ui.geometry.Offset(x, r.bottom), 1f); x += step }
                var y = r.top
                while (y < r.bottom) { drawLine(col, androidx.compose.ui.geometry.Offset(r.left, y), androidx.compose.ui.geometry.Offset(r.right, y), 1f); y += step }
            }
        }
    }
}
