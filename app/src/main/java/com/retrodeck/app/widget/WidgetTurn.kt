package com.retrodeck.app.widget

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import com.retrodeck.app.ui.skins.WidgetGeometry

/**
 * "Rotate widget": a landscape device is laid out sideways and turned a quarter turn so it fills a tall
 * widget instead of being stretched or letterboxed. Every layout rect (tap targets, moving parts) is
 * mapped with the same turn as the drawing so they stay lined up.
 */
object WidgetTurn {
    fun flag(skinId: String) = "turn_$skinId"

    /** Only a widget that is clearly taller than wide is turned; wide ones always keep the normal layout. */
    fun applies(skinId: String, flags: Set<String>, w: Float, h: Float) = h > w * 1.2f && flag(skinId) in flags

    /** A point (x, y) in the sideways layout (lw x lh) lands at (lh - y, x) on the tall widget. */
    fun rect(r: Rect, lh: Float) = Rect(lh - r.bottom, r.left, lh - r.top, r.right)

    fun geometry(g: WidgetGeometry, lh: Float) = WidgetGeometry(rect(g.screen, lh), g.buttons.map { rect(it, lh) })

    fun DrawScope.turned(lh: Float, block: DrawScope.() -> Unit) =
        withTransform({
            translate(lh, 0f)
            rotate(90f, Offset.Zero)
        }) { block() }
}
