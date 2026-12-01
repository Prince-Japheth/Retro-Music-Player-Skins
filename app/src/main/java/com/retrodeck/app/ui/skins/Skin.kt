package com.retrodeck.app.ui.skins

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.retrodeck.app.media.NowPlaying

/** How the phone is held / folded. The whole phone face *is* the device in every form. */
sealed interface Form {
    data object Portrait : Form
    data object Landscape : Form
    /** Flip / fold phone half-open like a laptop. The hinge spans [hingeTop]..[hingeBottom] px. */
    data class Tabletop(val hingeTop: Float, val hingeBottom: Float) : Form
}

@Stable
interface PlayerActions {
    fun playPause()
    fun next()
    fun previous()
    fun stop()
    fun seekBy(deltaMs: Long)
    fun seekTo(positionMs: Long)
    fun volumeUp()
    fun volumeDown()
    fun openMenu()
    fun toggleShuffle()
    fun cycleRepeat()
    /** Cycle the device's colorway (e.g. SELECT on the handhelds). */
    fun nextVariant()
    /** Flip between the device-styled cover and the original image. */
    fun toggleRawArt()
}

@Stable
class SkinEnv(
    val np: NowPlaying,
    val actions: PlayerActions,
    val form: Form,
    val variant: Int,
    /** User-picked (or album-derived) body color, overriding the colorway; null = use the colorway. */
    val custom: Color? = null,
    /** Show album art plainly instead of in the device's own style (toggled by tapping the art). */
    val rawArt: Boolean = false,
    /** Skins report where their "open the theme menu" control is, for first-visit tips. */
    val onMenuAnchor: (Rect) -> Unit = {},
)

@Immutable
data class Variant(val name: String, val swatch: Color)

/** Colorway index meaning "the user's custom color". */
const val VARIANT_CUSTOM = -1
/** Colorway index meaning "follow the album art". */
const val VARIANT_DYNAMIC = -2

/** Body color override for a skin: custom pick, color from the album art, or null (use the colorway). */
fun resolveBodyColor(variant: Int, customArgb: Int?, art: android.graphics.Bitmap?): Color? = when (variant) {
    VARIANT_CUSTOM -> customArgb?.let { Color(it) }
    VARIANT_DYNAMIC -> art?.let { Color(com.retrodeck.app.media.ArtCache.dynamicColor(it)) }
    else -> null
}

/** The device's main color: the user's custom pick if set, else the selected colorway. */
fun List<Variant>.pick(variant: Int, custom: Color?): Color = custom ?: this[variant.mod(size)].swatch

/** Perceived brightness 0..1, to pick contrasting print colors for custom bodies. */
fun Color.brightness() = 0.299f * red + 0.587f * green + 0.114f * blue

/** Where a widget's display and its three tap targets (previous, play/pause, next) sit, in px. */
class WidgetGeometry(val screen: Rect, val buttons: List<Rect>)

/** Everything a widget painter needs: it draws a miniature of the device into a bitmap. */
class WidgetFrame(
    val np: NowPlaying,
    val variant: Int,
    val art: android.graphics.Bitmap?,
    val geo: WidgetGeometry,
    /** Music time in seconds (drives reels, discs, dancers) — advanced per animation frame. */
    val t: Float = 0f,
    /** Wall-clock ms for blinking / scrolling bits. */
    val timeMs: Long = 0L,
    val battery: com.retrodeck.app.media.Battery = com.retrodeck.app.media.Battery(100, false),
    val custom: Color? = null,
    /** Real audio band levels captured for this frame (null = silent). */
    val levels: FloatArray? = null,
    /** Which beat this frame is on (pose for dancers). */
    val beatIndex: Int = 0,
    /** 0..1 position in the animation loop — for scrolling tickers that must loop seamlessly. */
    val phase: Float = 0f,
    /** Show the album art as-is instead of in the device's style. */
    val rawArt: Boolean = false,
)

/**
 * Home-screen widgets can't run code per frame, so animated parts are pre-rendered as a short loop
 * of frames that the launcher flips through while music plays.
 */
class WidgetAnim(
    /** The part of the widget that moves (only this area is re-rendered per frame). */
    val region: (WidgetGeometry, Float, Float) -> Rect,
    val frames: Int = 8,
    /** Music seconds advanced per frame. */
    val dt: Float = 0.12f,
)

class Skin(
    val id: String,
    /** Store-safe display name. */
    val name: String,
    val inspiredBy: String,
    val era: String,
    val variants: List<Variant>,
    /** Full-screen device. Must fill the whole window — the phone face is the device. */
    val device: @Composable (SkinEnv) -> Unit,
    /** Lays out the home-screen widget for a bitmap of the given size (px). */
    val widgetLayout: (w: Float, h: Float) -> WidgetGeometry,
    /** Paints the home-screen widget as a miniature of this device. */
    val widget: DrawScope.(WidgetFrame) -> Unit,
    val widgetAnim: WidgetAnim? = null,
    /** More animated regions (e.g. a scrolling title ticker), layered over [widgetAnim] in order. */
    val widgetExtraAnims: List<WidgetAnim> = emptyList(),
    /** First-visit tips: what each control does on this device. */
    val tips: List<String> = emptyList(),
    /** How the tips card looks, so it matches this device. */
    val tipStyle: TipStyle = TipStyle.Default,
)

/** Look of a device's first-visit tips card. */
@Immutable
class TipStyle(
    val card: androidx.compose.ui.graphics.Brush,
    val border: Color,
    val borderWidth: androidx.compose.ui.unit.Dp,
    val radius: androidx.compose.ui.unit.Dp,
    val ink: Color,
    val titleInk: Color,
    val accent: Color,
    val font: androidx.compose.ui.text.font.FontFamily,
    val titleFont: androidx.compose.ui.text.font.FontFamily = font,
    val title: String,
    val bullet: String,
    val button: String,
    val buttonBg: Color,
    val buttonInk: Color,
    val titleSize: Float = 22f,
) {
    companion object {
        private fun solid(c: Color) = androidx.compose.ui.graphics.SolidColor(c)
        private fun v(a: Color, b: Color) = androidx.compose.ui.graphics.Brush.verticalGradient(listOf(a, b))
        private val Mono = androidx.compose.ui.text.font.FontFamily.Monospace
        private val Serif = androidx.compose.ui.text.font.FontFamily.Serif
        private val Sans = androidx.compose.ui.text.font.FontFamily.SansSerif
        private val Cursive = androidx.compose.ui.text.font.FontFamily.Cursive
        private val Dp = { d: Int -> androidx.compose.ui.unit.Dp(d.toFloat()) }

        val Default = TipStyle(solid(Color(0xFF1C1D22)), Color.Transparent, Dp(0), Dp(22), Color(0xFFCFD2DA), Color.White, Color(0xFFFF5A36), Sans,
            title = "", bullet = "•", button = "Got it", buttonBg = Color(0xFFFF5A36), buttonInk = Color.White)
        val PocketColor = TipStyle(solid(Color(0xFFF8F4E3)), Color(0xFF202030), Dp(4), Dp(6), Color(0xFF202030), Color(0xFFD02040), Color(0xFFFF3B30), Mono,
            title = "HOW TO PLAY!", bullet = "▶", button = "A: OK!", buttonBg = Color(0xFF2A58C8), buttonInk = Color.White)
        val PocketBoy = TipStyle(solid(Color(0xFF9BBC0F)), Color(0xFF0F380F), Dp(4), Dp(4), Color(0xFF0F380F), Color(0xFF0F380F), Color(0xFF9E2556), Mono,
            title = "HOW TO PLAY", bullet = "▸", button = "PRESS A", buttonBg = Color(0xFF0F380F), buttonInk = Color(0xFF9BBC0F))
        val ClickPod = TipStyle(v(Color.White, Color(0xFFE9EDF1)), Color(0xFF8E979F), Dp(1), Dp(14), Color(0xFF1A1D22), Color(0xFF1A1D22), Color(0xFF2E7BD6), Sans,
            title = "Tips", bullet = "›", button = "OK", buttonBg = Color(0xFF3D8BDB), buttonInk = Color.White)
        val WalkTape = TipStyle(solid(Color(0xFFF2E9D2)), Color(0xFFE8542F), Dp(3), Dp(8), Color(0xFF2B2B2B), Color(0xFF1B2A6B), Color(0xFFFF7A1A), Sans,
            titleFont = Cursive, title = "How to play this tape", bullet = "◆", button = "▶ PLAY", buttonBg = Color(0xFFFF7A1A), buttonInk = Color.White, titleSize = 26f)
        val PocketPet = TipStyle(v(Color(0xFFFFE0EE), Color(0xFFF7B8D6)), Color.White, Dp(3), Dp(28), Color(0xFF6B2F8A), Color(0xFF6B2F8A), Color(0xFFE6559A), Mono,
            title = "HI FRIEND! ♥", bullet = "♥", button = "OK!", buttonBg = Color(0xFFFFD447), buttonInk = Color(0xFF6B4B00))
        val SpinDisc = TipStyle(v(Color(0xFFFFCE7A), Color(0xFFFFB13B)), Color(0xFF3C4048), Dp(4), Dp(10), Color(0xFF3A2200), Color(0xFF3A2200), Color(0xFF2B8FD6), Mono,
            title = "READ ME", bullet = "▶", button = "PLAY", buttonBg = Color(0xFF2B8FD6), buttonInk = Color.White)
        val StreetBox = TipStyle(solid(Color(0xFF05080A)), Color(0xFFE6E9ED), Dp(2), Dp(8), Color(0xFF52F5E9), Color(0xFFFF3B6B), Color(0xFF52F5E9), Mono,
            title = "LISTEN UP!", bullet = "★", button = "PUMP IT", buttonBg = Color(0xFFE0283C), buttonInk = Color.White)
        val AnalogWood = TipStyle(v(Color(0xFF6E4029), Color(0xFF3A1F12)), Color(0xFFC9A35B), Dp(3), Dp(6), Color(0xFFF4E4C1), Color(0xFFFFC35A), Color(0xFFFFC35A), Serif,
            title = "Operating Instructions", bullet = "●", button = "POWER ON", buttonBg = Color(0xFFC9A35B), buttonInk = Color(0xFF3A1F12))
        val DailySpin = TipStyle(solid(Color(0xFFF1E8D4)), Color(0xFF1B1813), Dp(2), Dp(2), Color(0xFF1B1813), Color(0xFF1B1813), Color(0xFFB3261E), Serif,
            title = "A READER'S GUIDE", bullet = "■", button = "READ ON", buttonBg = Color(0xFF1B1813), buttonInk = Color(0xFFF1E8D4), titleSize = 24f)
    }
}

object SkinCatalog {
    val all: List<Skin> by lazy {
        listOf(
            PocketColorSkin,
            PocketBoySkin,
            ClickPodSkin,
            WalkTapeSkin,
            PocketPetSkin,
            SpinDiscSkin,
            StreetBoxSkin,
            AnalogWoodSkin,
            DailySpinSkin,
        )
    }

    fun byId(id: String): Skin = all.firstOrNull { it.id == id } ?: all.first()
}
