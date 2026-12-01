package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.example.domain.model.BALL_RADIUS
import com.example.domain.model.GateDirection
import com.example.domain.model.Hole
import com.example.domain.model.LevelDefinition
import com.example.domain.model.MovingObstacle
import com.example.domain.model.ObstacleSnapshot
import com.example.domain.model.OneWayGate
import com.example.domain.model.SimulationState
import com.example.domain.model.WORLD_HEIGHT
import com.example.domain.model.WORLD_WIDTH
import com.example.domain.model.Wall
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.ElevatedNavy
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonGold
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.PureWhite
import kotlin.math.min

@Composable
fun MazeCanvas(
    level: LevelDefinition,
    simulation: SimulationState,
    modifier: Modifier = Modifier,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "maze_fx")
    val pulsePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "pulse_phase",
    )
    val vortexRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "vortex_rotation",
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        val scale = min(size.width / WORLD_WIDTH, size.height / WORLD_HEIGHT)
        val boardWidth = WORLD_WIDTH * scale
        val boardHeight = WORLD_HEIGHT * scale
        val originX = (size.width - boardWidth) * 0.5f
        val originY = (size.height - boardHeight) * 0.5f

        fun toScreenX(wx: Float) = originX + wx * scale
        fun toScreenY(wy: Float) = originY + wy * scale
        fun toScreen(wx: Float, wy: Float) = Offset(toScreenX(wx), toScreenY(wy))

        // 1. Maze floor + subtle cyber grid
        drawRoundRect(
            brush = Brush.radialGradient(
                colors = listOf(ElevatedNavy, DeepNavy),
                center = Offset(originX + boardWidth * 0.5f, originY + boardHeight * 0.5f),
                radius = boardHeight * 0.72f,
            ),
            topLeft = Offset(originX, originY),
            size = Size(boardWidth, boardHeight),
            cornerRadius = CornerRadius(14f * scale, 14f * scale),
        )

        val gridSpacing = 100f
        var gx = gridSpacing
        while (gx < WORLD_WIDTH) {
            drawLine(
                color = NeonCyan.copy(alpha = 0.06f),
                start = toScreen(gx, 0f),
                end = toScreen(gx, WORLD_HEIGHT),
                strokeWidth = 1.2f * scale,
            )
            gx += gridSpacing
        }
        var gy = gridSpacing
        while (gy < WORLD_HEIGHT) {
            drawLine(
                color = NeonCyan.copy(alpha = 0.06f),
                start = toScreen(0f, gy),
                end = toScreen(WORLD_WIDTH, gy),
                strokeWidth = 1.2f * scale,
            )
            gy += gridSpacing
        }

        // Start spawn pad marker
        val startCenter = toScreen(level.startPos.x, level.startPos.y)
        drawCircle(
            color = NeonCyan.copy(alpha = 0.16f),
            radius = 34f * scale,
            center = startCenter,
            style = Stroke(width = 2.5f * scale),
        )
        drawCircle(
            color = NeonCyan.copy(alpha = 0.08f),
            radius = 22f * scale,
            center = startCenter,
        )

        // 2. Moving obstacle patrol tracks
        for (obs in level.movingObstacles) {
            drawPatrolTrack(obs, scale, originX, originY)
        }

        // 3. Holes
        for (hole in level.holes) {
            drawHole(hole, pulsePhase, scale, originX, originY)
        }

        // 4. Goal Portal
        drawGoalPortal(
            goalPos = toScreen(level.goalPos.x, level.goalPos.y),
            goalRadius = level.goalRadius * scale,
            rotationDeg = vortexRotation,
            pulse = pulsePhase,
            scale = scale,
        )

        // 5. One-Way Gates
        for (gate in level.oneWayGates) {
            drawOneWayGate(gate, pulsePhase, scale, originX, originY)
        }

        // 6. Static Maze Walls
        for (wall in level.walls) {
            drawNeonWall(wall, scale, originX, originY)
        }

        // 7. Moving Obstacles
        for (obs in simulation.obstacles) {
            drawMovingObstacle(obs, pulsePhase, scale, originX, originY)
        }

        // 8. Impact Ripples
        for (ripple in simulation.ripples) {
            val progress = (ripple.age / 0.55f).coerceIn(0f, 1f)
            val rippleColor = when {
                ripple.isGoal -> NeonGold
                ripple.isHole -> NeonMagenta
                else -> NeonCyan
            }
            drawCircle(
                color = rippleColor.copy(alpha = (1f - progress) * 0.65f),
                radius = (18f + progress * 55f) * scale,
                center = toScreen(ripple.x, ripple.y),
                style = Stroke(width = (4f * (1f - progress)).coerceAtLeast(1f) * scale),
            )
        }

        // 9. Ball Motion Trail & Player Ball
        val fallScale = if (simulation.fallingHole != null) {
            (1f - simulation.holeFallProgress * 0.88f).coerceIn(0.12f, 1f)
        } else {
            1f
        }

        if (simulation.fallingHole == null) {
            val trailSize = simulation.trail.size
            simulation.trail.forEachIndexed { index, point ->
                val factor = 1f - (index.toFloat() / trailSize.coerceAtLeast(1))
                drawCircle(
                    color = NeonCyan.copy(alpha = factor * 0.22f),
                    radius = BALL_RADIUS * scale * (0.35f + 0.55f * factor),
                    center = toScreen(point.x, point.y),
                )
            }
        }

        val ballCenter = toScreen(simulation.ballPos.x, simulation.ballPos.y)
        val ballScreenRadius = BALL_RADIUS * scale * fallScale

        // Respawn shield ring
        if (simulation.respawnShieldTimer > 0f) {
            drawCircle(
                color = NeonEmerald.copy(alpha = (simulation.respawnShieldTimer / 0.7f) * 0.55f),
                radius = (BALL_RADIUS + 14f) * scale,
                center = ballCenter,
                style = Stroke(width = 3f * scale),
            )
        }

        // Outer neon aura
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    NeonCyan.copy(alpha = 0.55f),
                    NeonCyan.copy(alpha = 0.14f),
                    Color.Transparent,
                ),
                center = ballCenter,
                radius = ballScreenRadius * 2.1f,
            ),
            radius = ballScreenRadius * 2.1f,
            center = ballCenter,
        )

        // Core sphere
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(PureWhite, NeonCyan, Color(0xFF007B99)),
                center = Offset(
                    ballCenter.x - ballScreenRadius * 0.28f,
                    ballCenter.y - ballScreenRadius * 0.28f,
                ),
                radius = ballScreenRadius * 1.25f,
            ),
            radius = ballScreenRadius,
            center = ballCenter,
        )
        drawCircle(
            color = PureWhite.copy(alpha = 0.85f),
            radius = ballScreenRadius,
            center = ballCenter,
            style = Stroke(width = 2.2f * scale),
        )
    }
}

private fun DrawScope.drawNeonWall(
    wall: Wall,
    scale: Float,
    originX: Float,
    originY: Float,
) {
    val left = originX + wall.x * scale
    val top = originY + wall.y * scale
    val w = wall.width * scale
    val h = wall.height * scale
    val corner = CornerRadius(6f * scale, 6f * scale)

    // Soft outer neon glow
    drawRoundRect(
        color = NeonCyan.copy(alpha = 0.16f),
        topLeft = Offset(left - 4f * scale, top - 4f * scale),
        size = Size(w + 8f * scale, h + 8f * scale),
        cornerRadius = CornerRadius(9f * scale, 9f * scale),
    )
    // Solid dark-cyber core
    drawRoundRect(
        color = Color(0xFF0E2144),
        topLeft = Offset(left, top),
        size = Size(w, h),
        cornerRadius = corner,
    )
    // Crisp bright neon cyan border
    drawRoundRect(
        color = NeonCyan,
        topLeft = Offset(left, top),
        size = Size(w, h),
        cornerRadius = corner,
        style = Stroke(width = 2.6f * scale),
    )
}

private fun DrawScope.drawHole(
    hole: Hole,
    pulse: Float,
    scale: Float,
    originX: Float,
    originY: Float,
) {
    val center = Offset(originX + hole.x * scale, originY + hole.y * scale)
    val r = hole.radius * scale

    // Outer magenta singularity aura
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                NeonMagenta.copy(alpha = 0.42f),
                NeonMagenta.copy(alpha = 0.12f),
                Color.Transparent,
            ),
            center = center,
            radius = r * 1.65f,
        ),
        radius = r * 1.65f,
        center = center,
    )
    // Void interior
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF020307), Color(0xFF090D1C), NeonMagenta.copy(alpha = 0.55f)),
            center = center,
            radius = r,
        ),
        radius = r,
        center = center,
    )
    // Crisp rim
    drawCircle(
        color = NeonMagenta,
        radius = r,
        center = center,
        style = Stroke(width = 2.8f * scale),
    )
    // Subtle inner pulsing danger ring
    drawCircle(
        color = NeonMagenta.copy(alpha = 0.35f + 0.25f * (1f - pulse)),
        radius = r * (0.45f + 0.35f * pulse),
        center = center,
        style = Stroke(width = 1.6f * scale),
    )
}

private fun DrawScope.drawGoalPortal(
    goalPos: Offset,
    goalRadius: Float,
    rotationDeg: Float,
    pulse: Float,
    scale: Float,
) {
    // Outer radial glow
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                NeonGold.copy(alpha = 0.42f),
                NeonEmerald.copy(alpha = 0.18f),
                Color.Transparent,
            ),
            center = goalPos,
            radius = goalRadius * 1.85f,
        ),
        radius = goalRadius * 1.85f,
        center = goalPos,
    )

    // Rotating vortex arc ring
    rotate(degrees = rotationDeg, pivot = goalPos) {
        drawArc(
            color = NeonGold,
            startAngle = 0f,
            sweepAngle = 110f,
            useCenter = false,
            topLeft = Offset(goalPos.x - goalRadius, goalPos.y - goalRadius),
            size = Size(goalRadius * 2f, goalRadius * 2f),
            style = Stroke(width = 4.5f * scale, cap = StrokeCap.Round),
        )
        drawArc(
            color = NeonEmerald,
            startAngle = 180f,
            sweepAngle = 110f,
            useCenter = false,
            topLeft = Offset(goalPos.x - goalRadius, goalPos.y - goalRadius),
            size = Size(goalRadius * 2f, goalRadius * 2f),
            style = Stroke(width = 4.5f * scale, cap = StrokeCap.Round),
        )
    }

    // Counter-rotating inner ring
    rotate(degrees = -rotationDeg * 1.5f, pivot = goalPos) {
        val innerR = goalRadius * 0.68f
        drawArc(
            color = PureWhite.copy(alpha = 0.85f),
            startAngle = 45f,
            sweepAngle = 120f,
            useCenter = false,
            topLeft = Offset(goalPos.x - innerR, goalPos.y - innerR),
            size = Size(innerR * 2f, innerR * 2f),
            style = Stroke(width = 2.8f * scale, cap = StrokeCap.Round),
        )
        drawArc(
            color = NeonGold.copy(alpha = 0.9f),
            startAngle = 225f,
            sweepAngle = 120f,
            useCenter = false,
            topLeft = Offset(goalPos.x - innerR, goalPos.y - innerR),
            size = Size(innerR * 2f, innerR * 2f),
            style = Stroke(width = 2.8f * scale, cap = StrokeCap.Round),
        )
    }

    // Core pulse
    drawCircle(
        color = NeonGold.copy(alpha = 0.35f + 0.3f * pulse),
        radius = goalRadius * (0.28f + 0.14f * pulse),
        center = goalPos,
    )
}

private fun DrawScope.drawPatrolTrack(
    obs: MovingObstacle,
    scale: Float,
    originX: Float,
    originY: Float,
) {
    val startCenter = Offset(
        originX + (obs.startX + obs.width * 0.5f) * scale,
        originY + (obs.startY + obs.height * 0.5f) * scale,
    )
    val endCenter = Offset(
        originX + (obs.endX + obs.width * 0.5f) * scale,
        originY + (obs.endY + obs.height * 0.5f) * scale,
    )
    drawLine(
        color = NeonMagenta.copy(alpha = 0.25f),
        start = startCenter,
        end = endCenter,
        strokeWidth = 3f * scale,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f * scale, 10f * scale), 0f),
    )
    drawCircle(color = NeonMagenta.copy(alpha = 0.35f), radius = 5f * scale, center = startCenter)
    drawCircle(color = NeonMagenta.copy(alpha = 0.35f), radius = 5f * scale, center = endCenter)
}

private fun DrawScope.drawMovingObstacle(
    obs: ObstacleSnapshot,
    pulse: Float,
    scale: Float,
    originX: Float,
    originY: Float,
) {
    val left = originX + obs.x * scale
    val top = originY + obs.y * scale
    val w = obs.width * scale
    val h = obs.height * scale
    val corner = CornerRadius(7f * scale, 7f * scale)

    // Magenta glow aura
    drawRoundRect(
        color = NeonMagenta.copy(alpha = 0.22f + 0.10f * pulse),
        topLeft = Offset(left - 5f * scale, top - 5f * scale),
        size = Size(w + 10f * scale, h + 10f * scale),
        cornerRadius = CornerRadius(10f * scale, 10f * scale),
    )
    // Core fill
    drawRoundRect(
        color = Color(0xFF3E0A2B),
        topLeft = Offset(left, top),
        size = Size(w, h),
        cornerRadius = corner,
    )
    // Bright neon border
    drawRoundRect(
        color = NeonMagenta,
        topLeft = Offset(left, top),
        size = Size(w, h),
        cornerRadius = corner,
        style = Stroke(width = 3f * scale),
    )
    // Inner energy bar
    drawLine(
        color = PureWhite.copy(alpha = 0.7f),
        start = Offset(left + w * 0.18f, top + h * 0.5f),
        end = Offset(left + w * 0.82f, top + h * 0.5f),
        strokeWidth = 2.4f * scale,
        cap = StrokeCap.Round,
    )
}

private fun DrawScope.drawOneWayGate(
    gate: OneWayGate,
    pulse: Float,
    scale: Float,
    originX: Float,
    originY: Float,
) {
    val left = originX + gate.x * scale
    val top = originY + gate.y * scale
    val w = gate.width * scale
    val h = gate.height * scale

    // Gate laser field fill
    drawRoundRect(
        color = NeonEmerald.copy(alpha = 0.16f),
        topLeft = Offset(left, top),
        size = Size(w, h),
        cornerRadius = CornerRadius(4f * scale, 4f * scale),
    )

    // Blocked side vs allowed side laser rails
    when (gate.allowedDirection) {
        GateDirection.UP -> {
            drawLine(NeonAmber, Offset(left, top + h), Offset(left + w, top + h), 3f * scale)
            drawLine(NeonEmerald, Offset(left, top), Offset(left + w, top), 3f * scale)
        }
        GateDirection.DOWN -> {
            drawLine(NeonAmber, Offset(left, top), Offset(left + w, top), 3f * scale)
            drawLine(NeonEmerald, Offset(left, top + h), Offset(left + w, top + h), 3f * scale)
        }
        GateDirection.LEFT -> {
            drawLine(NeonAmber, Offset(left + w, top), Offset(left + w, top + h), 3f * scale)
            drawLine(NeonEmerald, Offset(left, top), Offset(left, top + h), 3f * scale)
        }
        GateDirection.RIGHT -> {
            drawLine(NeonAmber, Offset(left, top), Offset(left, top + h), 3f * scale)
            drawLine(NeonEmerald, Offset(left + w, top), Offset(left + w, top + h), 3f * scale)
        }
    }

    // Animated directional chevrons indicating allowed passage direction
    val isHorizontalGate = gate.width > gate.height
    val chevronCount = if (isHorizontalGate) (gate.width / 55f).toInt().coerceIn(2, 5)
    else (gate.height / 55f).toInt().coerceIn(2, 5)

    for (i in 0 until chevronCount) {
        val t = (i + 0.5f) / chevronCount
        val cx = if (isHorizontalGate) left + w * t else left + w * 0.5f
        val cy = if (isHorizontalGate) top + h * 0.5f else top + h * t
        val shift = (pulse - 0.5f) * 14f * scale
        val sizeC = 11f * scale

        val chevronPath = Path()
        when (gate.allowedDirection) {
            GateDirection.UP -> {
                val py = cy - shift
                chevronPath.moveTo(cx - sizeC, py + sizeC * 0.5f)
                chevronPath.lineTo(cx, py - sizeC * 0.5f)
                chevronPath.lineTo(cx + sizeC, py + sizeC * 0.5f)
            }
            GateDirection.DOWN -> {
                val py = cy + shift
                chevronPath.moveTo(cx - sizeC, py - sizeC * 0.5f)
                chevronPath.lineTo(cx, py + sizeC * 0.5f)
                chevronPath.lineTo(cx + sizeC, py - sizeC * 0.5f)
            }
            GateDirection.LEFT -> {
                val px = cx - shift
                chevronPath.moveTo(px + sizeC * 0.5f, cy - sizeC)
                chevronPath.lineTo(px - sizeC * 0.5f, cy)
                chevronPath.lineTo(px + sizeC * 0.5f, cy + sizeC)
            }
            GateDirection.RIGHT -> {
                val px = cx + shift
                chevronPath.moveTo(px - sizeC * 0.5f, cy - sizeC)
                chevronPath.lineTo(px + sizeC * 0.5f, cy)
                chevronPath.lineTo(px - sizeC * 0.5f, cy + sizeC)
            }
        }
        drawPath(
            path = chevronPath,
            color = NeonEmerald.copy(alpha = 0.9f),
            style = Stroke(width = 3.2f * scale, cap = StrokeCap.Round),
        )
    }
}
