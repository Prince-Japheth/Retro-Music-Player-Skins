package com.retrodeck.app.ui.skins

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.retrodeck.app.media.NowPlaying

/** How the phone is physically held / folded right now. */
sealed interface Posture {
    data object Portrait : Posture
    data object Wide : Posture
    /** Flip/fold phone half-open like a laptop: hinge is horizontal at [hingeTopPx]..[hingeBottomPx]. */
    data class Tabletop(val hingeTopPx: Float, val hingeBottomPx: Float) : Posture
    /** Book-style foldable half-open: hinge is vertical. */
    data class Book(val hingeLeftPx: Float, val hingeRightPx: Float) : Posture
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
    fun volumeFraction(): Float
    fun openMenu()
}

@Stable
class SkinEnv(
    val np: NowPlaying,
    val actions: PlayerActions,
    val posture: Posture,
)

/** Colors the Glance home-screen widget uses to match the in-app skin. */
@Immutable
data class WidgetStyle(
    val body: Color,
    val screen: Color,
    val screenInk: Color,
    val buttonFace: Color,
    val buttonInk: Color,
    val accent: Color,
    val font: WidgetFont = WidgetFont.Mono,
)

enum class WidgetFont { Mono, Serif, Sans }

class Skin(
    val id: String,
    /** Store-safe display name. */
    val name: String,
    /** What it's a love letter to (shown small in the picker). */
    val inspiredBy: String,
    val era: String,
    val backdrop: Brush,
    /** width / height of the device in portrait. */
    val portraitAspect: Float,
    /** width / height of the device on wide screens (landscape, unfolded foldables). */
    val wideAspect: Float,
    /** Share of the device given to the screen part (vs controls) in the default layouts. */
    val screenWeight: Float,
    val swatch: List<Color>,
    val widget: WidgetStyle,
    /** Draws the device casing around [content]. */
    val shell: @Composable (Modifier, @Composable BoxScope.() -> Unit) -> Unit,
    val screen: @Composable (SkinEnv, Modifier) -> Unit,
    val controls: @Composable (SkinEnv, Modifier) -> Unit,
    /** Optional fully custom body for unsplit postures; falls back to shell(screen + controls). */
    val body: (@Composable (SkinEnv, wide: Boolean, Modifier) -> Unit)? = null,
)

object SkinCatalog {
    val all: List<Skin> by lazy {
        listOf(
            ClickPodSkin,
            PocketPetSkin,
            WalkTapeSkin,
            ConsoleSkin,
            PocketBoySkin,
            SpinDiscSkin,
            StreetBoxSkin,
            AnalogWoodSkin,
            DailySpinSkin,
        )
    }

    fun byId(id: String): Skin = all.firstOrNull { it.id == id } ?: all.first()
}
