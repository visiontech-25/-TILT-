package com.example.domain.model

import androidx.compose.runtime.Immutable

const val WORLD_WIDTH = 1000f
const val WORLD_HEIGHT = 1500f
const val BALL_RADIUS = 24f
const val MAX_HEARTS = 3
const val TOTAL_LEVELS = 8

@Immutable
data class Vec2(val x: Float, val y: Float)

@Immutable
data class Wall(
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
)

@Immutable
data class Hole(
    val x: Float,
    val y: Float,
    val radius: Float = 32f,
)

@Immutable
data class MovingObstacle(
    val id: String,
    val width: Float,
    val height: Float,
    val startX: Float,
    val startY: Float,
    val endX: Float,
    val endY: Float,
    val speed: Float,
    val phaseOffset: Float = 0f,
)

enum class GateDirection {
    UP,
    DOWN,
    LEFT,
    RIGHT,
}

@Immutable
data class OneWayGate(
    val id: String,
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    val allowedDirection: GateDirection,
)

@Immutable
data class LevelDefinition(
    val id: Int,
    val name: String,
    val subtitle: String,
    val mechanicBadge: String? = null,
    val timeLimitSeconds: Int,
    val threeStarThresholdSeconds: Int,
    val twoStarThresholdSeconds: Int,
    val startPos: Vec2,
    val goalPos: Vec2,
    val goalRadius: Float = 42f,
    val walls: List<Wall>,
    val holes: List<Hole>,
    val movingObstacles: List<MovingObstacle> = emptyList(),
    val oneWayGates: List<OneWayGate> = emptyList(),
)

@Immutable
data class LevelProgress(
    val levelId: Int,
    val unlocked: Boolean,
    val bestStars: Int,
    val bestTimeSeconds: Float?,
)

enum class ControlMode {
    BUTTONS,
    JOYSTICK,
    TILT,
}

@Immutable
data class GameSettings(
    val sensitivity: Float = 1.0f,
    val calibrationOffsetX: Float = 0f,
    val calibrationOffsetY: Float = 0f,
    val isCalibrated: Boolean = false,
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val shakeToRestart: Boolean = true,
    val autoPauseOnBackground: Boolean = true,
    val keepScreenAwake: Boolean = true,
    val controlMode: ControlMode = ControlMode.BUTTONS,
)

enum class AppScreen {
    HOME,
    LEVEL_SELECT,
    GAME,
    SETTINGS,
}

enum class GameStatus {
    PLAYING,
    PAUSED,
    LEVEL_COMPLETE,
    GAME_OVER,
}

enum class GameOverReason {
    OUT_OF_HEARTS,
    TIME_UP,
}

@Immutable
data class ObstacleSnapshot(
    val id: String,
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    val vx: Float,
    val vy: Float,
)

@Immutable
data class ImpactRipple(
    val x: Float,
    val y: Float,
    val age: Float,
    val isGoal: Boolean = false,
    val isHole: Boolean = false,
)

@Immutable
data class SimulationState(
    val ballPos: Vec2 = Vec2(0f, 0f),
    val ballVel: Vec2 = Vec2(0f, 0f),
    val trail: List<Vec2> = emptyList(),
    val elapsedTime: Float = 0f,
    val timeRemaining: Float = 60f,
    val hearts: Int = MAX_HEARTS,
    val activePassingGateIds: Set<String> = emptySet(),
    val obstacles: List<ObstacleSnapshot> = emptyList(),
    val fallingHole: Hole? = null,
    val holeFallProgress: Float = 0f,
    val respawnShieldTimer: Float = 0f,
    val ripples: List<ImpactRipple> = emptyList(),
)

sealed interface PhysicsEvent {
    data class WallBounce(val impactSpeed: Float) : PhysicsEvent
    data object HoleFallStart : PhysicsEvent
    data object Respawned : PhysicsEvent
    data object GatePassed : PhysicsEvent
    data object GoalReached : PhysicsEvent
    data object OutOfHearts : PhysicsEvent
    data object TimeUp : PhysicsEvent
}
