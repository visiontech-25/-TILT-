package com.example.domain.physics

import com.example.domain.model.BALL_RADIUS
import com.example.domain.model.GateDirection
import com.example.domain.model.Hole
import com.example.domain.model.ImpactRipple
import com.example.domain.model.LevelDefinition
import com.example.domain.model.MAX_HEARTS
import com.example.domain.model.MovingObstacle
import com.example.domain.model.ObstacleSnapshot
import com.example.domain.model.OneWayGate
import com.example.domain.model.PhysicsEvent
import com.example.domain.model.SimulationState
import com.example.domain.model.Vec2
import com.example.domain.model.WORLD_HEIGHT
import com.example.domain.model.WORLD_WIDTH
import com.example.domain.model.Wall
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

class PhysicsEngine {

    companion object {
        private const val ACCELERATION_SCALE = 1550f
        private const val DAMPING_PER_SECOND = 2.6f
        private const val MAX_SPEED = 780f
        private const val WALL_RESTITUTION = 0.48f
        private const val OBSTACLE_RESTITUTION = 0.62f
        private const val SUB_STEPS = 4
        private const val HOLE_FALL_DURATION = 0.42f
        private const val RESPAWN_SHIELD_DURATION = 0.7f
        private const val MAX_TRAIL_POINTS = 14
        private const val MIN_BOUNCE_EVENT_SPEED = 95f
    }

    fun initialState(level: LevelDefinition): SimulationState {
        return SimulationState(
            ballPos = level.startPos,
            ballVel = Vec2(0f, 0f),
            trail = emptyList(),
            elapsedTime = 0f,
            timeRemaining = level.timeLimitSeconds.toFloat(),
            hearts = MAX_HEARTS,
            activePassingGateIds = emptySet(),
            obstacles = evaluateObstacles(level.movingObstacles, 0f),
            fallingHole = null,
            holeFallProgress = 0f,
            respawnShieldTimer = RESPAWN_SHIELD_DURATION,
            ripples = emptyList(),
        )
    }

    fun step(
        state: SimulationState,
        level: LevelDefinition,
        tiltInput: Vec2,
        rawDt: Float,
    ): Pair<SimulationState, List<PhysicsEvent>> {
        val dt = rawDt.coerceIn(0.0001f, 0.045f)
        val events = mutableListOf<PhysicsEvent>()

        val nextElapsed = state.elapsedTime + dt
        val nextTimeRemaining = (state.timeRemaining - dt).coerceAtLeast(0f)
        val updatedRipples = state.ripples
            .map { it.copy(age = it.age + dt) }
            .filter { it.age < 0.55f }
            .toMutableList()

        val obstacles = evaluateObstacles(level.movingObstacles, nextElapsed)

        if (nextTimeRemaining <= 0f) {
            events.add(PhysicsEvent.TimeUp)
            return state.copy(
                elapsedTime = nextElapsed,
                timeRemaining = 0f,
                obstacles = obstacles,
                ripples = updatedRipples,
            ) to events
        }

        // Handle hole fall animation before respawning
        val activeHole = state.fallingHole
        if (activeHole != null) {
            val nextProgress = state.holeFallProgress + dt / HOLE_FALL_DURATION
            val pulledPos = Vec2(
                x = state.ballPos.x + (activeHole.x - state.ballPos.x) * (dt * 10f).coerceAtMost(1f),
                y = state.ballPos.y + (activeHole.y - state.ballPos.y) * (dt * 10f).coerceAtMost(1f),
            )
            if (nextProgress >= 1f) {
                val remainingHearts = state.hearts - 1
                if (remainingHearts <= 0) {
                    events.add(PhysicsEvent.OutOfHearts)
                    return state.copy(
                        ballPos = Vec2(activeHole.x, activeHole.y),
                        ballVel = Vec2(0f, 0f),
                        elapsedTime = nextElapsed,
                        timeRemaining = nextTimeRemaining,
                        hearts = 0,
                        obstacles = obstacles,
                        fallingHole = activeHole,
                        holeFallProgress = 1f,
                        ripples = updatedRipples,
                    ) to events
                } else {
                    events.add(PhysicsEvent.Respawned)
                    return state.copy(
                        ballPos = level.startPos,
                        ballVel = Vec2(0f, 0f),
                        trail = emptyList(),
                        elapsedTime = nextElapsed,
                        timeRemaining = nextTimeRemaining,
                        hearts = remainingHearts,
                        activePassingGateIds = emptySet(),
                        obstacles = obstacles,
                        fallingHole = null,
                        holeFallProgress = 0f,
                        respawnShieldTimer = RESPAWN_SHIELD_DURATION,
                        ripples = updatedRipples,
                    ) to events
                }
            } else {
                return state.copy(
                    ballPos = pulledPos,
                    ballVel = Vec2(0f, 0f),
                    elapsedTime = nextElapsed,
                    timeRemaining = nextTimeRemaining,
                    obstacles = obstacles,
                    holeFallProgress = nextProgress,
                    ripples = updatedRipples,
                ) to events
            }
        }

        var bx = state.ballPos.x
        var by = state.ballPos.y
        var vx = state.ballVel.x
        var vy = state.ballVel.y
        val activeGates = state.activePassingGateIds.toMutableSet()
        var strongestBounce = 0f
        var bounceX = bx
        var bounceY = by
        var gatePassedThisFrame = false

        val subDt = dt / SUB_STEPS
        val dampingFactor = (1f - DAMPING_PER_SECOND * subDt).coerceIn(0.5f, 1f)

        for (stepIdx in 0 until SUB_STEPS) {
            // Apply acceleration from tilt
            vx += tiltInput.x * ACCELERATION_SCALE * subDt
            vy += tiltInput.y * ACCELERATION_SCALE * subDt

            // Subtle hole rim gravity pull when grazing a hole
            for (hole in level.holes) {
                val hdx = hole.x - bx
                val hdy = hole.y - by
                val dist = hypot(hdx, hdy)
                if (dist > 1f && dist < hole.radius * 1.18f) {
                    val pull = (1f - dist / (hole.radius * 1.18f)) * 520f * subDt
                    vx += (hdx / dist) * pull
                    vy += (hdy / dist) * pull
                }
            }

            // Subtle goal vortex pull when right next to portal
            run {
                val gdx = level.goalPos.x - bx
                val gdy = level.goalPos.y - by
                val dist = hypot(gdx, gdy)
                if (dist > 1f && dist < level.goalRadius * 1.25f) {
                    val pull = (1f - dist / (level.goalRadius * 1.25f)) * 480f * subDt
                    vx += (gdx / dist) * pull
                    vy += (gdy / dist) * pull
                }
            }

            // Apply damping & speed cap
            vx *= dampingFactor
            vy *= dampingFactor
            val speed = hypot(vx, vy)
            if (speed > MAX_SPEED) {
                val scale = MAX_SPEED / speed
                vx *= scale
                vy *= scale
            }

            bx += vx * subDt
            by += vy * subDt

            // Collide with static walls
            for (wall in level.walls) {
                val res = resolveCircleVsRect(
                    bx = bx,
                    by = by,
                    vx = vx,
                    vy = vy,
                    rx = wall.x,
                    ry = wall.y,
                    rw = wall.width,
                    rh = wall.height,
                    objVx = 0f,
                    objVy = 0f,
                    restitution = WALL_RESTITUTION,
                )
                if (res != null) {
                    bx = res.bx
                    by = res.by
                    vx = res.vx
                    vy = res.vy
                    if (res.impactSpeed > strongestBounce) {
                        strongestBounce = res.impactSpeed
                        bounceX = res.contactX
                        bounceY = res.contactY
                    }
                }
            }

            // Collide with moving obstacles
            for (obs in obstacles) {
                val res = resolveCircleVsRect(
                    bx = bx,
                    by = by,
                    vx = vx,
                    vy = vy,
                    rx = obs.x,
                    ry = obs.y,
                    rw = obs.width,
                    rh = obs.height,
                    objVx = obs.vx,
                    objVy = obs.vy,
                    restitution = OBSTACLE_RESTITUTION,
                )
                if (res != null) {
                    bx = res.bx
                    by = res.by
                    vx = res.vx
                    vy = res.vy
                    if (res.impactSpeed > strongestBounce) {
                        strongestBounce = res.impactSpeed
                        bounceX = res.contactX
                        bounceY = res.contactY
                    }
                }
            }

            // Handle One-Way Gates
            for (gate in level.oneWayGates) {
                val overlaps = circleOverlapsRect(bx, by, BALL_RADIUS, gate.x, gate.y, gate.width, gate.height)
                if (overlaps) {
                    if (gate.id !in activeGates) {
                        if (isApproachingAllowedSide(bx, by, vx, vy, gate)) {
                            activeGates.add(gate.id)
                            gatePassedThisFrame = true
                        } else {
                            val res = resolveCircleVsRect(
                                bx = bx,
                                by = by,
                                vx = vx,
                                vy = vy,
                                rx = gate.x,
                                ry = gate.y,
                                rw = gate.width,
                                rh = gate.height,
                                objVx = 0f,
                                objVy = 0f,
                                restitution = WALL_RESTITUTION,
                            )
                            if (res != null) {
                                bx = res.bx
                                by = res.by
                                vx = res.vx
                                vy = res.vy
                                if (res.impactSpeed > strongestBounce) {
                                    strongestBounce = res.impactSpeed
                                    bounceX = res.contactX
                                    bounceY = res.contactY
                                }
                            }
                        }
                    }
                } else {
                    activeGates.remove(gate.id)
                }
            }

            // Clamp safely inside virtual world bounds as last-resort guard
            bx = bx.coerceIn(BALL_RADIUS, WORLD_WIDTH - BALL_RADIUS)
            by = by.coerceIn(BALL_RADIUS, WORLD_HEIGHT - BALL_RADIUS)

            // Check goal portal
            if (hypot(bx - level.goalPos.x, by - level.goalPos.y) <= level.goalRadius * 0.78f) {
                events.add(PhysicsEvent.GoalReached)
                updatedRipples.add(ImpactRipple(level.goalPos.x, level.goalPos.y, 0f, isGoal = true))
                return state.copy(
                    ballPos = Vec2(level.goalPos.x, level.goalPos.y),
                    ballVel = Vec2(0f, 0f),
                    elapsedTime = nextElapsed,
                    timeRemaining = nextTimeRemaining,
                    activePassingGateIds = activeGates,
                    obstacles = obstacles,
                    ripples = updatedRipples,
                ) to events
            }

            // Check holes
            for (hole in level.holes) {
                if (hypot(bx - hole.x, by - hole.y) <= hole.radius * 0.85f) {
                    events.add(PhysicsEvent.HoleFallStart)
                    updatedRipples.add(ImpactRipple(hole.x, hole.y, 0f, isHole = true))
                    return state.copy(
                        ballPos = Vec2(bx, by),
                        ballVel = Vec2(0f, 0f),
                        elapsedTime = nextElapsed,
                        timeRemaining = nextTimeRemaining,
                        activePassingGateIds = activeGates,
                        obstacles = obstacles,
                        fallingHole = hole,
                        holeFallProgress = 0f,
                        ripples = updatedRipples,
                    ) to events
                }
            }
        }

        if (strongestBounce >= MIN_BOUNCE_EVENT_SPEED) {
            events.add(PhysicsEvent.WallBounce(strongestBounce))
            updatedRipples.add(ImpactRipple(bounceX, bounceY, 0f))
        }
        if (gatePassedThisFrame) {
            events.add(PhysicsEvent.GatePassed)
        }

        // Update motion trail
        val newPos = Vec2(bx, by)
        val nextTrail = buildList {
            add(newPos)
            for (point in state.trail) {
                if (size >= MAX_TRAIL_POINTS) break
                add(point)
            }
        }

        val nextShield = (state.respawnShieldTimer - dt).coerceAtLeast(0f)

        return state.copy(
            ballPos = newPos,
            ballVel = Vec2(vx, vy),
            trail = nextTrail,
            elapsedTime = nextElapsed,
            timeRemaining = nextTimeRemaining,
            activePassingGateIds = activeGates,
            obstacles = obstacles,
            respawnShieldTimer = nextShield,
            ripples = updatedRipples,
        ) to events
    }

    fun evaluateObstacles(obstacles: List<MovingObstacle>, elapsedTime: Float): List<ObstacleSnapshot> {
        return obstacles.map { obs ->
            val dx = obs.endX - obs.startX
            val dy = obs.endY - obs.startY
            val travelDist = hypot(dx, dy).coerceAtLeast(1f)
            val angularFreq = (obs.speed * PI.toFloat()) / travelDist
            val theta = angularFreq * elapsedTime + obs.phaseOffset * (2f * PI.toFloat())
            // Smooth sinusoidal ping-pong in [0, 1]
            val t = 0.5f - 0.5f * cos(theta)
            val dtdTime = 0.5f * angularFreq * sin(theta)
            ObstacleSnapshot(
                id = obs.id,
                x = obs.startX + dx * t,
                y = obs.startY + dy * t,
                width = obs.width,
                height = obs.height,
                vx = dx * dtdTime,
                vy = dy * dtdTime,
            )
        }
    }

    private fun isApproachingAllowedSide(
        bx: Float,
        by: Float,
        vx: Float,
        vy: Float,
        gate: OneWayGate,
    ): Boolean {
        val cx = gate.x + gate.width * 0.5f
        val cy = gate.y + gate.height * 0.5f
        return when (gate.allowedDirection) {
            GateDirection.RIGHT -> bx < cx && vx >= -25f
            GateDirection.LEFT -> bx > cx && vx <= 25f
            GateDirection.DOWN -> by < cy && vy >= -25f
            GateDirection.UP -> by > cy && vy <= 25f
        }
    }

    private fun circleOverlapsRect(
        bx: Float,
        by: Float,
        radius: Float,
        rx: Float,
        ry: Float,
        rw: Float,
        rh: Float,
    ): Boolean {
        val closestX = bx.coerceIn(rx, rx + rw)
        val closestY = by.coerceIn(ry, ry + rh)
        val dx = bx - closestX
        val dy = by - closestY
        return (dx * dx + dy * dy) < (radius * radius)
    }

    private data class CollisionResult(
        val bx: Float,
        val by: Float,
        val vx: Float,
        val vy: Float,
        val impactSpeed: Float,
        val contactX: Float,
        val contactY: Float,
    )

    private fun resolveCircleVsRect(
        bx: Float,
        by: Float,
        vx: Float,
        vy: Float,
        rx: Float,
        ry: Float,
        rw: Float,
        rh: Float,
        objVx: Float,
        objVy: Float,
        restitution: Float,
    ): CollisionResult? {
        val closestX = bx.coerceIn(rx, rx + rw)
        val closestY = by.coerceIn(ry, ry + rh)
        val dx = bx - closestX
        val dy = by - closestY
        val distSq = dx * dx + dy * dy

        if (distSq >= BALL_RADIUS * BALL_RADIUS) return null

        var nx: Float
        var ny: Float
        var outX = bx
        var outY = by

        if (distSq > 1e-5f) {
            val dist = hypot(dx, dy)
            nx = dx / dist
            ny = dy / dist
            val penetration = BALL_RADIUS - dist
            outX += nx * penetration
            outY += ny * penetration
        } else {
            // Ball center is inside the rectangle; push out along shallowest axis
            val leftPen = bx - rx
            val rightPen = (rx + rw) - bx
            val topPen = by - ry
            val bottomPen = (ry + rh) - by
            val minPen = min(min(leftPen, rightPen), min(topPen, bottomPen))
            when (minPen) {
                leftPen -> {
                    nx = -1f; ny = 0f; outX = rx - BALL_RADIUS
                }
                rightPen -> {
                    nx = 1f; ny = 0f; outX = rx + rw + BALL_RADIUS
                }
                topPen -> {
                    nx = 0f; ny = -1f; outY = ry - BALL_RADIUS
                }
                else -> {
                    nx = 0f; ny = 1f; outY = ry + rh + BALL_RADIUS
                }
            }
        }

        val relVx = vx - objVx
        val relVy = vy - objVy
        val relVelDotN = relVx * nx + relVy * ny
        var outVx = vx
        var outVy = vy
        var impact = 0f

        if (relVelDotN < 0f) {
            impact = -relVelDotN
            val impulse = -(1f + restitution) * relVelDotN
            outVx += nx * impulse
            outVy += ny * impulse
            // Clamp again after obstacle bounce
            val speed = hypot(outVx, outVy)
            if (speed > MAX_SPEED) {
                val scale = MAX_SPEED / speed
                outVx *= scale
                outVy *= scale
            }
        }

        return CollisionResult(
            bx = outX,
            by = outY,
            vx = outVx,
            vy = outVy,
            impactSpeed = impact,
            contactX = closestX,
            contactY = closestY,
        )
    }
}
