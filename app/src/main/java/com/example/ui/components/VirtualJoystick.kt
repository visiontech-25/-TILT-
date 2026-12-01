package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.domain.model.Vec2
import com.example.ui.theme.CardNavy
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.PureWhite
import kotlin.math.hypot

@Composable
fun VirtualJoystick(
    onVectorChanged: (Vec2) -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 136.dp,
) {
    val density = LocalDensity.current
    val radiusPx = with(density) { (size / 2).toPx() }
    val knobRadiusPx = radiusPx * 0.36f
    val maxTravelPx = radiusPx - knobRadiusPx

    var knobOffset by remember { mutableStateOf(Offset.Zero) }
    var isActive by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .testTag("virtual_joystick")
            .size(size)
            .semantics { contentDescription = "Virtual tilt joystick" }
            .pointerInput(maxTravelPx) {
                detectDragGestures(
                    onDragStart = { startPos ->
                        isActive = true
                        val center = Offset(radiusPx, radiusPx)
                        val delta = startPos - center
                        val dist = hypot(delta.x, delta.y)
                        val clamped = if (dist > maxTravelPx && dist > 0f) {
                            delta * (maxTravelPx / dist)
                        } else {
                            delta
                        }
                        knobOffset = clamped
                        onVectorChanged(Vec2(clamped.x / maxTravelPx, clamped.y / maxTravelPx))
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val next = knobOffset + dragAmount
                        val dist = hypot(next.x, next.y)
                        val clamped = if (dist > maxTravelPx && dist > 0f) {
                            next * (maxTravelPx / dist)
                        } else {
                            next
                        }
                        knobOffset = clamped
                        onVectorChanged(Vec2(clamped.x / maxTravelPx, clamped.y / maxTravelPx))
                    },
                    onDragEnd = {
                        isActive = false
                        knobOffset = Offset.Zero
                        onVectorChanged(Vec2(0f, 0f))
                    },
                    onDragCancel = {
                        isActive = false
                        knobOffset = Offset.Zero
                        onVectorChanged(Vec2(0f, 0f))
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val center = Offset(this.size.width * 0.5f, this.size.height * 0.5f)
            // Outer base pad
            drawCircle(
                color = CardNavy.copy(alpha = if (isActive) 0.72f else 0.52f),
                radius = radiusPx - 2f,
                center = center,
            )
            drawCircle(
                color = NeonCyan.copy(alpha = if (isActive) 0.8f else 0.42f),
                radius = radiusPx - 2f,
                center = center,
                style = Stroke(width = 2.5.dp.toPx()),
            )
            // Crosshair guide lines
            drawLine(
                color = NeonCyan.copy(alpha = 0.16f),
                start = Offset(center.x - radiusPx * 0.65f, center.y),
                end = Offset(center.x + radiusPx * 0.65f, center.y),
                strokeWidth = 1.dp.toPx(),
            )
            drawLine(
                color = NeonCyan.copy(alpha = 0.16f),
                start = Offset(center.x, center.y - radiusPx * 0.65f),
                end = Offset(center.x, center.y + radiusPx * 0.65f),
                strokeWidth = 1.dp.toPx(),
            )
            // Thumbstick knob
            val knobCenter = center + knobOffset
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        NeonCyan.copy(alpha = 0.5f),
                        Color.Transparent,
                    ),
                    center = knobCenter,
                    radius = knobRadiusPx * 1.6f,
                ),
                radius = knobRadiusPx * 1.6f,
                center = knobCenter,
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(PureWhite, NeonCyan),
                    center = knobCenter,
                    radius = knobRadiusPx,
                ),
                radius = knobRadiusPx,
                center = knobCenter,
            )
        }
    }
}
