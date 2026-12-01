package com.example

import com.example.data.LevelRepository
import com.example.domain.model.BALL_RADIUS
import com.example.domain.model.GateDirection
import com.example.domain.model.LevelDefinition
import com.example.domain.model.OneWayGate
import com.example.domain.model.PhysicsEvent
import com.example.domain.model.Vec2
import com.example.domain.model.WORLD_HEIGHT
import com.example.domain.model.WORLD_WIDTH
import com.example.domain.physics.PhysicsEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.hypot

class LevelSolvabilityAndPhysicsTest {

    @Test
    fun allEightLevelsAreSolvableWithBallClearance() {
        val levels = LevelRepository.levels
        assertEquals(8, levels.size)

        for (level in levels) {
            assertTrue(
                "Level ${level.id} (${level.name}) must have a valid clear path from start to goal",
                hasValidPath(level),
            )
        }
    }

    @Test
    fun physicsEngineWallBounceAndGoalAndHoleAndGates() {
        val engine = PhysicsEngine()
        val level1 = LevelRepository.getLevel(1)
        var state = engine.initialState(level1)

        // Move ball left into the left border wall (x = 24f)
        state = state.copy(ballPos = Vec2(55f, 1340f), ballVel = Vec2(-400f, 0f))
        var bounced = false
        for (i in 0 until 20) {
            val (next, events) = engine.step(state, level1, Vec2(-1f, 0f), 0.016f)
            state = next
            if (events.any { it is PhysicsEvent.WallBounce }) {
                bounced = true
                break
            }
        }
        assertTrue("Expected wall bounce event", bounced)
        assertTrue("Ball must remain inside border wall", state.ballPos.x >= 24f + BALL_RADIUS - 0.1f)

        // One-way gate test on Level 6 (g6_1 allows UP at x=[754..976], y=1180..1206)
        val level6 = LevelRepository.getLevel(6)
        var gateState = engine.initialState(level6)
        // Approach from blocked side (top, moving DOWN)
        gateState = gateState.copy(ballPos = Vec2(860f, 1150f), ballVel = Vec2(0f, 350f))
        repeat(25) {
            gateState = engine.step(gateState, level6, Vec2(0f, 1f), 0.016f).first
        }
        assertTrue(
            "One-way UP gate must block ball trying to move DOWN through it",
            gateState.ballPos.y <= 1180f - BALL_RADIUS + 0.5f,
        )

        // Approach from allowed side (bottom, moving UP)
        var passState = engine.initialState(level6)
        passState = passState.copy(ballPos = Vec2(860f, 1245f), ballVel = Vec2(0f, -450f))
        var gatePassed = false
        repeat(35) {
            val (next, events) = engine.step(passState, level6, Vec2(0f, -1f), 0.016f)
            passState = next
            if (events.any { it is PhysicsEvent.GatePassed }) {
                gatePassed = true
            }
        }
        assertTrue("Expected GatePassed event when moving in allowed direction", gatePassed)
        assertTrue("Ball should pass through gate above y=1180", passState.ballPos.y < 1180f)
    }

    @Test
    fun holeFallDeductsHeartsAndTriggersGameOver() {
        val engine = PhysicsEngine()
        val level1 = LevelRepository.getLevel(1)
        val hole = level1.holes.first()
        var state = engine.initialState(level1).copy(hearts = 1)

        // Place ball directly inside hole
        state = state.copy(ballPos = Vec2(hole.x, hole.y))
        val eventsCollected = mutableListOf<PhysicsEvent>()
        repeat(45) {
            val (next, events) = engine.step(state, level1, Vec2(0f, 0f), 0.02f)
            state = next
            eventsCollected.addAll(events)
        }
        assertTrue(eventsCollected.any { it is PhysicsEvent.HoleFallStart })
        assertTrue(eventsCollected.any { it is PhysicsEvent.OutOfHearts })
    }

    private fun hasValidPath(level: LevelDefinition): Boolean {
        val cellSize = 16f
        val cols = (WORLD_WIDTH / cellSize).toInt()
        val rows = (WORLD_HEIGHT / cellSize).toInt()
        val clearance = BALL_RADIUS + 4f

        fun isBlocked(px: Float, py: Float): Boolean {
            for (w in level.walls) {
                val cx = px.coerceIn(w.x, w.x + w.width)
                val cy = py.coerceIn(w.y, w.y + w.height)
                if (hypot(px - cx, py - cy) < clearance) return true
            }
            for (h in level.holes) {
                if (hypot(px - h.x, py - h.y) < h.radius + BALL_RADIUS * 0.7f) return true
            }
            return false
        }

        fun crossesGateWrongWay(fromX: Float, fromY: Float, toX: Float, toY: Float): Boolean {
            for (g in level.oneWayGates) {
                if (pointNearGate(toX, toY, g, clearance) || pointNearGate(fromX, fromY, g, clearance)) {
                    val allowed = when (g.allowedDirection) {
                        GateDirection.UP -> toY <= fromY
                        GateDirection.DOWN -> toY >= fromY
                        GateDirection.LEFT -> toX <= fromX
                        GateDirection.RIGHT -> toX >= fromX
                    }
                    if (!allowed) return true
                }
            }
            return false
        }

        val startCol = (level.startPos.x / cellSize).toInt().coerceIn(0, cols - 1)
        val startRow = (level.startPos.y / cellSize).toInt().coerceIn(0, rows - 1)
        val goalCol = (level.goalPos.x / cellSize).toInt().coerceIn(0, cols - 1)
        val goalRow = (level.goalPos.y / cellSize).toInt().coerceIn(0, rows - 1)

        if (isBlocked(level.startPos.x, level.startPos.y)) return false
        if (isBlocked(level.goalPos.x, level.goalPos.y)) return false

        val visited = BooleanArray(cols * rows)
        val queue = ArrayDeque<Int>()
        val startIdx = startRow * cols + startCol
        visited[startIdx] = true
        queue.addLast(startIdx)

        val dirs = arrayOf(
            intArrayOf(1, 0),
            intArrayOf(-1, 0),
            intArrayOf(0, 1),
            intArrayOf(0, -1),
        )

        while (queue.isNotEmpty()) {
            val idx = queue.removeFirst()
            val c = idx % cols
            val r = idx / cols
            if (hypot((c - goalCol) * cellSize, (r - goalRow) * cellSize) <= level.goalRadius) {
                return true
            }
            val fromX = (c + 0.5f) * cellSize
            val fromY = (r + 0.5f) * cellSize

            for (d in dirs) {
                val nc = c + d[0]
                val nr = r + d[1]
                if (nc !in 0 until cols || nr !in 0 until rows) continue
                val nIdx = nr * cols + nc
                if (visited[nIdx]) continue
                val toX = (nc + 0.5f) * cellSize
                val toY = (nr + 0.5f) * cellSize
                if (isBlocked(toX, toY)) continue
                if (crossesGateWrongWay(fromX, fromY, toX, toY)) continue
                visited[nIdx] = true
                queue.addLast(nIdx)
            }
        }
        return false
    }

    private fun pointNearGate(px: Float, py: Float, gate: OneWayGate, radius: Float): Boolean {
        val cx = px.coerceIn(gate.x, gate.x + gate.width)
        val cy = py.coerceIn(gate.y, gate.y + gate.height)
        return hypot(px - cx, py - cy) < radius
    }
}
