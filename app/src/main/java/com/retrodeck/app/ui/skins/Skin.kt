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
    /** Open the songs on the phone (for devices without a screen to browse on). */
    fun openLibrary()
}

@Immutable
sealed interface SpotShape {
    data class RoundRect(val cornerFraction: Float = 0.16f, val angleDegrees: Float = 0f) : SpotShape
    data object Oval : SpotShape
}

@Immutable
data class CoachTarget(
    val rect: Rect,
    val shape: SpotShape = SpotShape.RoundRect(),
)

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
    val onMenuAnchor: (CoachTarget) -> Unit = {},
    /** Skins report where their tappable album art is (first-visit tips spotlight it). */
    val onArtAnchor: (CoachTarget?) -> Unit = {},
    /** Skins report where their "your music" control is (a one-time pointer shows it). */
    val onMusicAnchor: (CoachTarget) -> Unit = {},
    /** The on-screen music menu, for devices with a screen. */
    val browser: MusicBrowser? = null,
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
    /** The tips card drawn as part of this device. */
    val tipLook: TipLook? = null,
)

object SkinCatalog {
    val all: List<Skin> by lazy {
        listOf(
            PocketColorSkin,
            PocketBoySkin,
            ClickPodSkin,
            WalkTapeSkin,
            SideASkin,
            PocketPetSkin,
            SpinDiscSkin,
            StreetBoxSkin,
            AnalogWoodSkin,
            DailySpinSkin,
        )
    }

    fun byId(id: String): Skin = all.firstOrNull { it.id == id } ?: all.first()
}
