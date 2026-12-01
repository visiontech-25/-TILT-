package com.example

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.domain.model.AppScreen
import com.example.ui.screens.GameScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LevelSelectScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.TiltQuestTheme
import com.example.ui.viewmodel.GameViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        setContent {
            TiltQuestTheme {
                TiltQuestApp(
                    onSetKeepScreenAwake = { keepOn ->
                        if (keepOn) {
                            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                        } else {
                            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                        }
                    },
                )
            }
        }
    }
}

@Composable
fun TiltQuestApp(
    onSetKeepScreenAwake: (Boolean) -> Unit,
    viewModel: GameViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val rawTilt by viewModel.rawTiltFlow.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> viewModel.onLifecycleResume()
                Lifecycle.Event.ON_PAUSE -> viewModel.onLifecyclePause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(uiState.currentScreen, uiState.settings.keepScreenAwake) {
        val shouldKeepAwake = uiState.currentScreen == AppScreen.GAME && uiState.settings.keepScreenAwake
        onSetKeepScreenAwake(shouldKeepAwake)
    }

    BackHandler(enabled = uiState.currentScreen != AppScreen.HOME) {
        viewModel.handleSystemBack()
    }

    Crossfade(
        targetState = uiState.currentScreen,
        animationSpec = tween(durationMillis = 220),
        label = "screen_transition",
    ) { screen ->
        when (screen) {
            AppScreen.HOME -> {
                HomeScreen(
                    totalStarsEarned = uiState.totalStarsEarned,
                    highestUnlockedLevel = uiState.highestUnlockedLevelId,
                    controlMode = uiState.effectiveControlMode,
                    onPlayClick = viewModel::playHighestUnlocked,
                    onLevelSelectClick = viewModel::openLevelSelect,
                    onSettingsClick = { viewModel.openSettings(fromGame = false) },
                )
            }
            AppScreen.LEVEL_SELECT -> {
                LevelSelectScreen(
                    levelProgress = uiState.levelProgress,
                    totalStarsEarned = uiState.totalStarsEarned,
                    onSelectLevel = viewModel::startLevel,
                    onBack = viewModel::returnHome,
                )
            }
            AppScreen.GAME -> {
                GameScreen(
                    uiState = uiState,
                    onStepPhysics = viewModel::stepPhysics,
                    onControlVectorChanged = viewModel::updateJoystickVector,
                    onCycleControlMode = viewModel::cycleControlMode,
                    onPauseClick = viewModel::pauseGame,
                    onResumeClick = viewModel::resumeGame,
                    onRestartClick = viewModel::restartLevel,
                    onSettingsClick = { viewModel.openSettings(fromGame = true) },
                    onNextLevelClick = viewModel::nextLevel,
                    onExitToLevelSelect = viewModel::exitGameToLevelSelect,
                )
            }
            AppScreen.SETTINGS -> {
                SettingsScreen(
                    settings = uiState.settings,
                    hasAccelerometer = uiState.hasAccelerometer,
                    rawTilt = rawTilt,
                    calibrationFeedbackId = uiState.calibrationFeedbackId,
                    onSensitivityChange = viewModel::setSensitivity,
                    onCalibrateFlat = viewModel::calibrateFlat,
                    onResetCalibration = viewModel::resetCalibration,
                    onSoundToggle = viewModel::setSoundEnabled,
                    onHapticsToggle = viewModel::setHapticsEnabled,
                    onShakeToRestartToggle = viewModel::setShakeToRestart,
                    onAutoPauseToggle = viewModel::setAutoPauseOnBackground,
                    onKeepScreenAwakeToggle = viewModel::setKeepScreenAwake,
                    onControlModeChange = viewModel::setControlMode,
                    onResetProgress = viewModel::resetProgress,
                    onBack = viewModel::returnFromSettings,
                )
            }
        }
    }
}
