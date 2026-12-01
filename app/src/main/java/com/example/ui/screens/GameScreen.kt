package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.ControlMode
import com.example.domain.model.GameOverReason
import com.example.domain.model.GameStatus
import com.example.domain.model.MAX_HEARTS
import com.example.domain.model.Vec2
import com.example.ui.components.CyberBackground
import com.example.ui.components.DirectionPad
import com.example.ui.components.MazeCanvas
import com.example.ui.components.VirtualJoystick
import com.example.ui.theme.CardNavy
import com.example.ui.theme.DimSlate
import com.example.ui.theme.ElevatedNavy
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonMagenta
import com.example.ui.viewmodel.GameUiState
import kotlinx.coroutines.isActive
import java.util.Locale
import kotlin.math.ceil

@Composable
fun GameScreen(
    uiState: GameUiState,
    onStepPhysics: (Float) -> Unit,
    onControlVectorChanged: (Vec2) -> Unit,
    onCycleControlMode: () -> Unit,
    onPauseClick: () -> Unit,
    onResumeClick: () -> Unit,
    onRestartClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onNextLevelClick: () -> Unit,
    onExitToLevelSelect: () -> Unit,
) {
    LaunchedEffect(uiState.gameStatus, uiState.currentLevel.id) {
        if (uiState.gameStatus == GameStatus.PLAYING) {
            var lastFrameNanos = 0L
            while (isActive) {
                withFrameNanos { frameNanos ->
                    if (lastFrameNanos != 0L) {
                        val dt = (frameNanos - lastFrameNanos) / 1_000_000_000f
                        onStepPhysics(dt)
                    }
                    lastFrameNanos = frameNanos
                }
            }
        }
    }

    val controlMode = uiState.effectiveControlMode

    CyberBackground {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                GameHudBar(
                    levelId = uiState.currentLevel.id,
                    timeRemainingSeconds = uiState.simulation.timeRemaining,
                    hearts = uiState.simulation.hearts,
                    controlMode = controlMode,
                    onCycleControlMode = onCycleControlMode,
                    onPauseClick = onPauseClick,
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    MazeCanvas(
                        level = uiState.currentLevel,
                        simulation = uiState.simulation,
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                AnimatedVisibility(visible = controlMode != ControlMode.TILT) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp, bottom = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        when (controlMode) {
                            ControlMode.BUTTONS -> {
                                DirectionPad(
                                    onVectorChanged = onControlVectorChanged,
                                )
                            }
                            ControlMode.JOYSTICK -> {
                                VirtualJoystick(
                                    onVectorChanged = onControlVectorChanged,
                                    size = 118.dp,
                                )
                            }
                            ControlMode.TILT -> Unit
                        }
                    }
                }
            }

            when (uiState.gameStatus) {
                GameStatus.PLAYING -> Unit
                GameStatus.PAUSED -> {
                    PauseOverlay(
                        level = uiState.currentLevel,
                        onResume = onResumeClick,
                        onRestart = onRestartClick,
                        onSettings = onSettingsClick,
                        onExitToLevels = onExitToLevelSelect,
                    )
                }
                GameStatus.LEVEL_COMPLETE -> {
                    LevelCompleteOverlay(
                        level = uiState.currentLevel,
                        earnedStars = uiState.earnedStarsThisRun,
                        completionTimeSeconds = uiState.completionTimeThisRun,
                        isNewRecord = uiState.isNewRecordThisRun,
                        onNextLevel = onNextLevelClick,
                        onReplay = onRestartClick,
                        onLevelSelect = onExitToLevelSelect,
                    )
                }
                GameStatus.GAME_OVER -> {
                    GameOverOverlay(
                        level = uiState.currentLevel,
                        reason = uiState.gameOverReason ?: GameOverReason.OUT_OF_HEARTS,
                        onTryAgain = onRestartClick,
                        onLevelSelect = onExitToLevelSelect,
                    )
                }
            }
        }
    }
}

@Composable
private fun GameHudBar(
    levelId: Int,
    timeRemainingSeconds: Float,
    hearts: Int,
    controlMode: ControlMode,
    onCycleControlMode: () -> Unit,
    onPauseClick: () -> Unit,
) {
    val totalSec = ceil(timeRemainingSeconds).toInt().coerceAtLeast(0)
    val mins = totalSec / 60
    val secs = totalSec % 60
    val formattedTime = String.format(Locale.US, "%02d:%02d", mins, secs)
    val isLowTime = totalSec in 1..9

    val infiniteTransition = rememberInfiniteTransition(label = "hud_timer")
    val timerPulse by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 420, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "timer_pulse",
    )

    val modeIcon = when (controlMode) {
        ControlMode.BUTTONS -> Icons.Filled.Gamepad
        ControlMode.JOYSTICK -> Icons.Filled.RadioButtonChecked
        ControlMode.TILT -> Icons.Filled.ScreenRotation
    }
    val modeLabel = when (controlMode) {
        ControlMode.BUTTONS -> "PAD"
        ControlMode.JOYSTICK -> "STICK"
        ControlMode.TILT -> "TILT"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(ElevatedNavy.copy(alpha = 0.92f))
            .border(1.dp, NeonCyan.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .testTag("hud_level_badge")
                    .clip(RoundedCornerShape(10.dp))
                    .background(NeonCyan.copy(alpha = 0.14f))
                    .border(1.dp, NeonCyan.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 9.dp, vertical = 6.dp),
            ) {
                Text(
                    text = String.format(Locale.US, "L%02d", levelId),
                    style = MaterialTheme.typography.labelLarge,
                    color = NeonCyan,
                )
            }

            // Quick control mode toggle
            Row(
                modifier = Modifier
                    .testTag("game_control_mode_button")
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(10.dp))
                    .background(CardNavy)
                    .border(1.dp, NeonEmerald.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                    .clickable(onClick = onCycleControlMode)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = modeIcon,
                    contentDescription = "Switch control mode",
                    tint = NeonEmerald,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = modeLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = NeonEmerald,
                )
            }
        }

        // Countdown timer
        Text(
            text = formattedTime,
            style = MaterialTheme.typography.titleLarge,
            color = if (isLowTime || totalSec == 0) NeonMagenta else MaterialTheme.colorScheme.onBackground,
            modifier = Modifier
                .testTag("hud_timer_text")
                .scale(if (isLowTime) timerPulse else 1f)
                .alpha(if (isLowTime) 0.95f else 1f),
        )

        // Hearts & Pause button
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            for (i in 1..MAX_HEARTS) {
                val active = i <= hearts
                Icon(
                    imageVector = if (active) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = stringResource(
                        if (active) R.string.cd_heart_active else R.string.cd_heart_lost,
                    ),
                    tint = if (active) NeonMagenta else DimSlate,
                    modifier = Modifier.size(19.dp),
                )
            }

            Spacer(modifier = Modifier.width(4.dp))

            IconButton(
                onClick = onPauseClick,
                modifier = Modifier
                    .testTag("game_pause_button")
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(CardNavy)
                    .border(1.dp, NeonCyan.copy(alpha = 0.4f), RoundedCornerShape(12.dp)),
            ) {
                Icon(
                    imageVector = Icons.Filled.Pause,
                    contentDescription = stringResource(R.string.cd_pause),
                    tint = NeonCyan,
                )
            }
        }
    }
}
