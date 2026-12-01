package com.example.ui.viewmodel

import android.app.Application
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.SoundEffect
import com.example.audio.SoundEngine
import com.example.data.GameDataStore
import com.example.data.LevelRepository
import com.example.domain.model.AppScreen
import com.example.domain.model.ControlMode
import com.example.domain.model.GameOverReason
import com.example.domain.model.GameSettings
import com.example.domain.model.GameStatus
import com.example.domain.model.LevelDefinition
import com.example.domain.model.LevelProgress
import com.example.domain.model.PhysicsEvent
import com.example.domain.model.SimulationState
import com.example.domain.model.TOTAL_LEVELS
import com.example.domain.model.Vec2
import com.example.domain.physics.PhysicsEngine
import com.example.haptics.HapticsManager
import com.example.input.SensorController
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Immutable
data class GameUiState(
    val currentScreen: AppScreen = AppScreen.HOME,
    val settingsReturnScreen: AppScreen = AppScreen.HOME,
    val settings: GameSettings = GameSettings(),
    val levelProgress: List<LevelProgress> = (1..TOTAL_LEVELS).map {
        LevelProgress(levelId = it, unlocked = it == 1, bestStars = 0, bestTimeSeconds = null)
    },
    val hasAccelerometer: Boolean = false,
    val currentLevel: LevelDefinition = LevelRepository.getLevel(1),
    val gameStatus: GameStatus = GameStatus.PLAYING,
    val simulation: SimulationState = SimulationState(),
    val earnedStarsThisRun: Int = 0,
    val completionTimeThisRun: Float = 0f,
    val isNewRecordThisRun: Boolean = false,
    val gameOverReason: GameOverReason? = null,
    val calibrationFeedbackId: Long = 0L,
) {
    val totalStarsEarned: Int
        get() = levelProgress.sumOf { it.bestStars }

    val highestUnlockedLevelId: Int
        get() = levelProgress.lastOrNull { it.unlocked }?.levelId ?: 1

    val effectiveControlMode: ControlMode
        get() = if (settings.controlMode == ControlMode.TILT && !hasAccelerometer) {
            ControlMode.BUTTONS
        } else {
            settings.controlMode
        }
}

class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val dataStore = GameDataStore(application)
    private val physicsEngine = PhysicsEngine()
    private val sensorController = SensorController(application)
    private val soundEngine = SoundEngine()
    private val hapticsManager = HapticsManager(application)

    private val _uiState = MutableStateFlow(
        GameUiState(
            hasAccelerometer = sensorController.hasAccelerometer,
            currentLevel = LevelRepository.getLevel(1),
            simulation = physicsEngine.initialState(LevelRepository.getLevel(1)),
        ),
    )
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    val rawTiltFlow: StateFlow<Vec2> = sensorController.rawFilteredTilt

    init {
        sensorController.onShakeDetected = {
            viewModelScope.launch {
                val state = _uiState.value
                if (
                    state.currentScreen == AppScreen.GAME &&
                    state.gameStatus == GameStatus.PLAYING &&
                    state.settings.shakeToRestart
                ) {
                    restartLevel()
                }
            }
        }

        viewModelScope.launch {
            combine(dataStore.settingsFlow, dataStore.progressFlow) { settings, progress ->
                settings to progress
            }.collect { (settings, progress) ->
                _uiState.update { current ->
                    current.copy(
                        settings = settings,
                        levelProgress = progress,
                    )
                }
            }
        }
    }

    fun onLifecycleResume() {
        val screen = _uiState.value.currentScreen
        if (screen == AppScreen.GAME || screen == AppScreen.SETTINGS) {
            sensorController.start()
        }
    }

    fun onLifecyclePause() {
        sensorController.stop()
        sensorController.setJoystickInput(Vec2(0f, 0f))
        val state = _uiState.value
        if (
            state.currentScreen == AppScreen.GAME &&
            state.gameStatus == GameStatus.PLAYING &&
            state.settings.autoPauseOnBackground
        ) {
            _uiState.update { it.copy(gameStatus = GameStatus.PAUSED) }
        }
    }

    fun playHighestUnlocked() {
        playClickSound()
        startLevel(_uiState.value.highestUnlockedLevelId)
    }

    fun openLevelSelect() {
        playClickSound()
        sensorController.stop()
        _uiState.update { it.copy(currentScreen = AppScreen.LEVEL_SELECT) }
    }

    fun openSettings(fromGame: Boolean = false) {
        playClickSound()
        sensorController.start()
        _uiState.update { state ->
            state.copy(
                currentScreen = AppScreen.SETTINGS,
                settingsReturnScreen = if (fromGame) AppScreen.GAME else state.currentScreen,
            )
        }
    }

    fun returnFromSettings() {
        playClickSound()
        val target = _uiState.value.settingsReturnScreen
        if (target == AppScreen.GAME) {
            sensorController.start()
        } else {
            sensorController.stop()
        }
        _uiState.update { it.copy(currentScreen = target) }
    }

    fun returnHome() {
        playClickSound()
        sensorController.stop()
        _uiState.update { it.copy(currentScreen = AppScreen.HOME) }
    }

    fun startLevel(levelId: Int) {
        playClickSound()
        val level = LevelRepository.getLevel(levelId)
        sensorController.setJoystickInput(Vec2(0f, 0f))
        sensorController.start()
        _uiState.update { state ->
            state.copy(
                currentScreen = AppScreen.GAME,
                currentLevel = level,
                gameStatus = GameStatus.PLAYING,
                simulation = physicsEngine.initialState(level),
                earnedStarsThisRun = 0,
                completionTimeThisRun = 0f,
                isNewRecordThisRun = false,
                gameOverReason = null,
            )
        }
    }

    fun pauseGame() {
        playClickSound()
        sensorController.setJoystickInput(Vec2(0f, 0f))
        _uiState.update { state ->
            if (state.gameStatus == GameStatus.PLAYING) {
                state.copy(gameStatus = GameStatus.PAUSED)
            } else {
                state
            }
        }
    }

    fun resumeGame() {
        playClickSound()
        sensorController.start()
        _uiState.update { state ->
            if (state.gameStatus == GameStatus.PAUSED) {
                state.copy(gameStatus = GameStatus.PLAYING)
            } else {
                state
            }
        }
    }

    fun restartLevel() {
        playClickSound()
        val level = _uiState.value.currentLevel
        sensorController.setJoystickInput(Vec2(0f, 0f))
        sensorController.start()
        _uiState.update { state ->
            state.copy(
                gameStatus = GameStatus.PLAYING,
                simulation = physicsEngine.initialState(level),
                earnedStarsThisRun = 0,
                completionTimeThisRun = 0f,
                isNewRecordThisRun = false,
                gameOverReason = null,
            )
        }
    }

    fun nextLevel() {
        val nextId = (_uiState.value.currentLevel.id + 1).coerceAtMost(TOTAL_LEVELS)
        startLevel(nextId)
    }

    fun exitGameToLevelSelect() {
        playClickSound()
        sensorController.stop()
        sensorController.setJoystickInput(Vec2(0f, 0f))
        _uiState.update {
            it.copy(
                currentScreen = AppScreen.LEVEL_SELECT,
                gameStatus = GameStatus.PAUSED,
            )
        }
    }

    fun handleSystemBack(): Boolean {
        val state = _uiState.value
        return when (state.currentScreen) {
            AppScreen.HOME -> false
            AppScreen.LEVEL_SELECT -> {
                returnHome()
                true
            }
            AppScreen.SETTINGS -> {
                returnFromSettings()
                true
            }
            AppScreen.GAME -> {
                when (state.gameStatus) {
                    GameStatus.PLAYING -> pauseGame()
                    GameStatus.PAUSED -> resumeGame()
                    GameStatus.LEVEL_COMPLETE, GameStatus.GAME_OVER -> exitGameToLevelSelect()
                }
                true
            }
        }
    }

    fun updateJoystickVector(vector: Vec2) {
        sensorController.setJoystickInput(vector)
    }

    fun stepPhysics(dtSeconds: Float) {
        val state = _uiState.value
        if (state.currentScreen != AppScreen.GAME || state.gameStatus != GameStatus.PLAYING) {
            return
        }

        val tilt = sensorController.computeControlVector(state.settings)
        val (nextSim, events) = physicsEngine.step(
            state = state.simulation,
            level = state.currentLevel,
            tiltInput = tilt,
            rawDt = dtSeconds,
        )

        var nextStatus = state.gameStatus
        var gameOverReason = state.gameOverReason
        var earnedStars = state.earnedStarsThisRun
        var completionTime = state.completionTimeThisRun

        for (event in events) {
            when (event) {
                is PhysicsEvent.WallBounce -> {
                    val intensity = (event.impactSpeed / 550f).coerceIn(0.25f, 1f)
                    soundEngine.play(SoundEffect.WALL_BOUNCE, state.settings.soundEnabled, intensity)
                    hapticsManager.tapWall(state.settings.hapticsEnabled)
                }
                PhysicsEvent.HoleFallStart -> {
                    soundEngine.play(SoundEffect.HOLE_FALL, state.settings.soundEnabled)
                    hapticsManager.holeFall(state.settings.hapticsEnabled)
                }
                PhysicsEvent.GatePassed -> {
                    soundEngine.play(SoundEffect.GATE_PASS, state.settings.soundEnabled)
                    hapticsManager.gatePass(state.settings.hapticsEnabled)
                }
                PhysicsEvent.Respawned -> {
                    // Clean respawn
                }
                PhysicsEvent.GoalReached -> {
                    nextStatus = GameStatus.LEVEL_COMPLETE
                    val level = state.currentLevel
                    val remaining = nextSim.timeRemaining
                    completionTime = (level.timeLimitSeconds - remaining).coerceAtLeast(0.1f)
                    earnedStars = when {
                        remaining >= level.threeStarThresholdSeconds -> 3
                        remaining >= level.twoStarThresholdSeconds -> 2
                        else -> 1
                    }
                    soundEngine.play(SoundEffect.LEVEL_COMPLETE, state.settings.soundEnabled)
                    hapticsManager.levelComplete(state.settings.hapticsEnabled)
                    persistCompletion(level.id, earnedStars, completionTime)
                }
                PhysicsEvent.OutOfHearts -> {
                    nextStatus = GameStatus.GAME_OVER
                    gameOverReason = GameOverReason.OUT_OF_HEARTS
                    soundEngine.play(SoundEffect.GAME_OVER, state.settings.soundEnabled)
                    hapticsManager.gameOver(state.settings.hapticsEnabled)
                }
                PhysicsEvent.TimeUp -> {
                    nextStatus = GameStatus.GAME_OVER
                    gameOverReason = GameOverReason.TIME_UP
                    soundEngine.play(SoundEffect.GAME_OVER, state.settings.soundEnabled)
                    hapticsManager.gameOver(state.settings.hapticsEnabled)
                }
            }
        }

        _uiState.update { current ->
            current.copy(
                simulation = nextSim,
                gameStatus = nextStatus,
                gameOverReason = gameOverReason,
                earnedStarsThisRun = earnedStars,
                completionTimeThisRun = completionTime,
            )
        }
    }

    private fun persistCompletion(levelId: Int, stars: Int, completionTime: Float) {
        viewModelScope.launch {
            val isNewRecord = dataStore.recordLevelCompletion(
                levelId = levelId,
                starsEarned = stars,
                completionTimeSeconds = completionTime,
            )
            _uiState.update { it.copy(isNewRecordThisRun = isNewRecord) }
        }
    }

    // Settings actions
    fun setSensitivity(value: Float) {
        viewModelScope.launch {
            dataStore.updateSettings { it.copy(sensitivity = value.coerceIn(0.5f, 2.5f)) }
        }
    }

    fun calibrateFlat() {
        playClickSound()
        val offset = sensorController.captureFlatCalibration()
        viewModelScope.launch {
            dataStore.updateSettings {
                it.copy(
                    calibrationOffsetX = offset.x,
                    calibrationOffsetY = offset.y,
                    isCalibrated = true,
                )
            }
            _uiState.update { it.copy(calibrationFeedbackId = System.currentTimeMillis()) }
        }
    }

    fun resetCalibration() {
        playClickSound()
        viewModelScope.launch {
            dataStore.updateSettings {
                it.copy(
                    calibrationOffsetX = 0f,
                    calibrationOffsetY = 0f,
                    isCalibrated = false,
                )
            }
            _uiState.update { it.copy(calibrationFeedbackId = System.currentTimeMillis()) }
        }
    }

    fun setSoundEnabled(enabled: Boolean) {
        viewModelScope.launch {
            dataStore.updateSettings { it.copy(soundEnabled = enabled) }
            if (enabled) {
                soundEngine.play(SoundEffect.UI_CLICK, enabled = true)
            }
        }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            dataStore.updateSettings { it.copy(hapticsEnabled = enabled) }
            if (enabled) hapticsManager.gatePass(true)
        }
    }

    fun setShakeToRestart(enabled: Boolean) {
        playClickSound()
        viewModelScope.launch {
            dataStore.updateSettings { it.copy(shakeToRestart = enabled) }
        }
    }

    fun setAutoPauseOnBackground(enabled: Boolean) {
        playClickSound()
        viewModelScope.launch {
            dataStore.updateSettings { it.copy(autoPauseOnBackground = enabled) }
        }
    }

    fun setKeepScreenAwake(enabled: Boolean) {
        playClickSound()
        viewModelScope.launch {
            dataStore.updateSettings { it.copy(keepScreenAwake = enabled) }
        }
    }

    fun setControlMode(mode: ControlMode) {
        playClickSound()
        val resolved = if (mode == ControlMode.TILT && !sensorController.hasAccelerometer) {
            ControlMode.BUTTONS
        } else {
            mode
        }
        sensorController.setJoystickInput(Vec2(0f, 0f))
        viewModelScope.launch {
            dataStore.updateSettings { it.copy(controlMode = resolved) }
        }
    }

    fun cycleControlMode() {
        val current = _uiState.value.effectiveControlMode
        val next = when (current) {
            ControlMode.BUTTONS -> ControlMode.JOYSTICK
            ControlMode.JOYSTICK -> if (sensorController.hasAccelerometer) ControlMode.TILT else ControlMode.BUTTONS
            ControlMode.TILT -> ControlMode.BUTTONS
        }
        setControlMode(next)
    }

    fun resetProgress() {
        playClickSound()
        viewModelScope.launch {
            dataStore.resetProgress()
        }
    }

    private fun playClickSound() {
        soundEngine.play(SoundEffect.UI_CLICK, _uiState.value.settings.soundEnabled)
    }

    override fun onCleared() {
        super.onCleared()
        sensorController.stop()
        soundEngine.release()
    }
}
