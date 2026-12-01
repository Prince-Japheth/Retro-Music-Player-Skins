package com.retrodeck.app.ui.skins

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt

/** Pixel-space layout scope for a full-screen device. */
class DeviceScope(
    val w: Float,
    val h: Float,
    val safeTop: Float,
    val safeBottom: Float,
    val safeLeft: Float,
    val safeRight: Float,
    private val density: Density,
) {
    val portrait get() = h >= w

    /** Place a child exactly over [r] (px). */
    fun Modifier.at(r: Rect): Modifier = this
        .offset { IntOffset(r.left.roundToInt(), r.top.roundToInt()) }
        .size(with(density) { r.width.toDp() }, with(density) { r.height.toDp() })

    fun dp(v: Float) = v * density.density
}

/** Fills the whole window; [content] places drawn layers and controls in pixel coordinates. */
@Composable
fun DeviceBox(content: @Composable DeviceScope.() -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val d = LocalDensity.current
        val dir = LocalLayoutDirection.current
        val ins = WindowInsets.safeDrawing
        val scope = DeviceScope(
            constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat(),
            ins.getTop(d).toFloat(), ins.getBottom(d).toFloat(), ins.getLeft(d, dir).toFloat(), ins.getRight(d, dir).toFloat(), d,
        )
        scope.content()
    }
}
