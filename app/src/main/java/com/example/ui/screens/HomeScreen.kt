package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.ControlMode
import com.example.domain.model.TOTAL_LEVELS
import com.example.ui.components.CyberBackground
import com.example.ui.components.NeonButton
import com.example.ui.theme.CardNavy
import com.example.ui.theme.MutedSteel
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonGold
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.PureWhite
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun HomeScreen(
    totalStarsEarned: Int,
    highestUnlockedLevel: Int,
    controlMode: ControlMode,
    onPlayClick: () -> Unit,
    onLevelSelectClick: () -> Unit,
    onSettingsClick: () -> Unit,
) {
    val maxStars = TOTAL_LEVELS * 3
    val infiniteTransition = rememberInfiniteTransition(label = "home_emblem")
    val orbitAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "orbit_angle",
    )
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.7f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "emblem_pulse",
    )

    CyberBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top status bar: total stars pill
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val modeText = when (controlMode) {
                    ControlMode.BUTTONS -> "D-PAD BUTTONS"
                    ControlMode.JOYSTICK -> "VIRTUAL STICK"
                    ControlMode.TILT -> "GYRO TILT"
                }
                Text(
                    text = modeText,
                    style = MaterialTheme.typography.labelSmall,
                    color = NeonCyan.copy(alpha = 0.85f),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(CardNavy.copy(alpha = 0.8f))
                        .border(1.dp, NeonCyan.copy(alpha = 0.35f), RoundedCornerShape(50))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                )

                Row(
                    modifier = Modifier
                        .testTag("home_stars_badge")
                        .clip(RoundedCornerShape(50))
                        .background(CardNavy.copy(alpha = 0.85f))
                        .border(1.dp, NeonGold.copy(alpha = 0.45f), RoundedCornerShape(50))
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Star,
                        contentDescription = null,
                        tint = NeonGold,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.home_stars_earned, totalStarsEarned, maxStars),
                        style = MaterialTheme.typography.labelMedium,
                        color = NeonGold,
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Procedural Cyber Maze Emblem + Title
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.widthIn(max = 520.dp),
            ) {
                Canvas(modifier = Modifier.size(172.dp)) {
                    val center = Offset(size.width * 0.5f, size.height * 0.5f)
                    val outerR = size.minDimension * 0.44f
                    val midR = size.minDimension * 0.31f

                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                NeonCyan.copy(alpha = 0.25f * pulse),
                                NeonMagenta.copy(alpha = 0.08f),
                                Color.Transparent,
                            ),
                            center = center,
                            radius = size.minDimension * 0.5f,
                        ),
                        radius = size.minDimension * 0.5f,
                        center = center,
                    )

                    rotate(degrees = orbitAngle, pivot = center) {
                        drawArc(
                            color = NeonCyan,
                            startAngle = 15f,
                            sweepAngle = 140f,
                            useCenter = false,
                            topLeft = Offset(center.x - outerR, center.y - outerR),
                            size = Size(outerR * 2f, outerR * 2f),
                            style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round),
                        )
                        drawArc(
                            color = NeonMagenta,
                            startAngle = 195f,
                            sweepAngle = 140f,
                            useCenter = false,
                            topLeft = Offset(center.x - outerR, center.y - outerR),
                            size = Size(outerR * 2f, outerR * 2f),
                            style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round),
                        )
                    }

                    rotate(degrees = -orbitAngle * 1.4f, pivot = center) {
                        drawArc(
                            color = NeonGold.copy(alpha = 0.85f),
                            startAngle = 40f,
                            sweepAngle = 210f,
                            useCenter = false,
                            topLeft = Offset(center.x - midR, center.y - midR),
                            size = Size(midR * 2f, midR * 2f),
                            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round),
                        )
                    }

                    // Orbiting energy ball
                    val rad = (orbitAngle * 1.5f) * (PI / 180.0)
                    val orbCenter = Offset(
                        x = center.x + (midR * 0.62f * cos(rad)).toFloat(),
                        y = center.y + (midR * 0.62f * sin(rad)).toFloat(),
                    )
                    drawCircle(
                        color = NeonCyan.copy(alpha = 0.45f),
                        radius = 16.dp.toPx(),
                        center = orbCenter,
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(PureWhite, NeonCyan),
                            center = orbCenter,
                            radius = 10.dp.toPx(),
                        ),
                        radius = 10.dp.toPx(),
                        center = orbCenter,
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "TILT QUEST",
                    style = MaterialTheme.typography.displayLarge,
                    color = NeonCyan,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("home_title"),
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "NEON GRAVITY LABYRINTH",
                    style = MaterialTheme.typography.labelLarge,
                    color = MutedSteel,
                    textAlign = TextAlign.Center,
                )
            }

            Spacer(modifier = Modifier.height(32.dp))

            // Primary Action Buttons
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 380.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                val playLabel = if (highestUnlockedLevel > 1) {
                    stringResource(R.string.home_continue_level, highestUnlockedLevel)
                } else {
                    stringResource(R.string.home_play)
                }
                NeonButton(
                    text = playLabel,
                    onClick = onPlayClick,
                    accentColor = NeonCyan,
                    filled = true,
                    icon = Icons.Filled.PlayArrow,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "home_play_button",
                )

                NeonButton(
                    text = stringResource(R.string.home_level_select),
                    onClick = onLevelSelectClick,
                    accentColor = NeonMagenta,
                    filled = false,
                    icon = Icons.Filled.GridView,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "home_level_select_button",
                )

                NeonButton(
                    text = stringResource(R.string.home_settings),
                    onClick = onSettingsClick,
                    accentColor = NeonCyan,
                    filled = false,
                    icon = Icons.Filled.Settings,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "home_settings_button",
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
