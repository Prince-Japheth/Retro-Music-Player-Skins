package com.retrodeck.app.ui.skins

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs

/** Cross-shaped D-pad. Arms: 0 up, 1 right, 2 down, 3 left. */
@Composable
fun DPad(
    modifier: Modifier,
    color: Color = Color(0xFF2B2B2E),
    onArm: (Int) -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    var pressed by remember { mutableIntStateOf(-1) }
    val handler by rememberUpdatedState(onArm)
    Box(
        modifier
            .aspectRatio(1f)
            .pointerInput(Unit) {
                detectTapGestures(onPress = { p ->
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val dx = p.x - cx
                    val dy = p.y - cy
                    val arm = if (abs(dx) > abs(dy)) (if (dx > 0) 1 else 3) else (if (dy > 0) 2 else 0)
                    pressed = arm
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    val released = tryAwaitRelease()
                    pressed = -1
                    if (released) handler(arm)
                })
            }
            .drawBehind {
                val s = size.minDimension
                val arm = s / 3f
                val r = CornerRadius(s * 0.04f)
                val shadow = Color.Black.copy(alpha = 0.35f)
                val off = s * 0.025f
                // drop shadow
                drawRoundRect(shadow, Offset(arm, off), Size(arm, s), r)
                drawRoundRect(shadow, Offset(off, arm + off), Size(s, arm), r)
                drawRoundRect(color, Offset(arm, 0f), Size(arm, s), r)
                drawRoundRect(color, Offset(0f, arm), Size(s, arm), r)
                // pressed arm darkening
                val pressedTint = Color.Black.copy(alpha = 0.35f)
                when (pressed) {
                    0 -> drawRect(pressedTint, Offset(arm, 0f), Size(arm, arm))
                    1 -> drawRect(pressedTint, Offset(arm * 2, arm), Size(arm, arm))
                    2 -> drawRect(pressedTint, Offset(arm, arm * 2), Size(arm, arm))
                    3 -> drawRect(pressedTint, Offset(0f, arm), Size(arm, arm))
                }
                // center dimple + arrows
                drawCircle(Color.Black.copy(alpha = 0.25f), arm * 0.32f, center)
                val g = Color.White.copy(alpha = 0.12f)
                fun tri(cx: Float, cy: Float, dir: Int) = Path().apply {
                    val k = arm * 0.18f
                    when (dir) {
                        0 -> { moveTo(cx, cy - k); lineTo(cx + k, cy + k * 0.6f); lineTo(cx - k, cy + k * 0.6f) }
                        1 -> { moveTo(cx + k, cy); lineTo(cx - k * 0.6f, cy + k); lineTo(cx - k * 0.6f, cy - k) }
                        2 -> { moveTo(cx, cy + k); lineTo(cx + k, cy - k * 0.6f); lineTo(cx - k, cy - k * 0.6f) }
                        else -> { moveTo(cx - k, cy); lineTo(cx + k * 0.6f, cy + k); lineTo(cx + k * 0.6f, cy - k) }
                    }
                    close()
                }
                drawPath(tri(s / 2, arm / 2, 0), g)
                drawPath(tri(s - arm / 2, s / 2, 1), g)
                drawPath(tri(s / 2, s - arm / 2, 2), g)
                drawPath(tri(arm / 2, s / 2, 3), g)
                // top highlight
                drawRoundRect(Color.White.copy(alpha = 0.08f), Offset(arm, 0f), Size(arm, arm * 0.5f), r)
            },
    )
}

/** Big round face button (A / B style). */
@Composable
fun RoundButton(
    label: String,
    onClick: () -> Unit,
    size: Dp,
    color: Color,
    modifier: Modifier = Modifier,
    labelColor: Color = Color(0xFF8E1B2E),
    labelBelow: Boolean = true,
    labelSize: TextUnit = 14.sp,
) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        PressButton(onClick, Modifier.size(size), CircleShape, depth = 4.dp) { pressed ->
            Box(
                Modifier
                    .matchParentSize()
                    .background(
                        Brush.radialGradient(
                            listOf(color.lighten(if (pressed) 0.05f else 0.25f), color, color.darken(0.25f)),
                        ),
                    ),
            )
        }
        if (labelBelow) {
            Txt(
                label,
                TextStyle(color = labelColor, fontSize = labelSize, fontWeight = FontWeight.Bold, fontFamily = FontFamily.SansSerif),
                Modifier.padding(top = 4.dp),
            )
        }
    }
}

/** Rubber pill button (SELECT / START style). */
@Composable
fun PillButton(
    label: String,
    onClick: () -> Unit,
    color: Color,
    modifier: Modifier = Modifier,
    labelColor: Color = Color(0xFF8E1B2E),
    width: Dp = 46.dp,
    angle: Float = 0f,
) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        PressButton(onClick, Modifier.rotate(angle).size(width, width * 0.3f), RoundedCornerShape(50), depth = 2.dp) { _ ->
            Box(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(color.lighten(0.2f), color))))
        }
        Txt(
            label,
            TextStyle(color = labelColor, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp),
            Modifier.padding(top = 5.dp),
        )
    }
}

fun Color.lighten(f: Float) = Color(red + (1 - red) * f, green + (1 - green) * f, blue + (1 - blue) * f, alpha)
fun Color.darken(f: Float) = Color(red * (1 - f), green * (1 - f), blue * (1 - f), alpha)
