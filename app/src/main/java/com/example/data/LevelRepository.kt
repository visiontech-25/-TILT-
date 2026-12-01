package com.example.data

import com.example.domain.model.GateDirection
import com.example.domain.model.Hole
import com.example.domain.model.LevelDefinition
import com.example.domain.model.MovingObstacle
import com.example.domain.model.OneWayGate
import com.example.domain.model.Vec2
import com.example.domain.model.WORLD_HEIGHT
import com.example.domain.model.WORLD_WIDTH
import com.example.domain.model.Wall

object LevelRepository {

    private val borderThickness = 24f

    private fun borderWalls(): List<Wall> = listOf(
        Wall(0f, 0f, WORLD_WIDTH, borderThickness),
        Wall(0f, WORLD_HEIGHT - borderThickness, WORLD_WIDTH, borderThickness),
        Wall(0f, 0f, borderThickness, WORLD_HEIGHT),
        Wall(WORLD_WIDTH - borderThickness, 0f, borderThickness, WORLD_HEIGHT),
    )

    val levels: List<LevelDefinition> by lazy {
        listOf(
            level1(),
            level2(),
            level3(),
            level4(),
            level5(),
            level6(),
            level7(),
            level8(),
        )
    }

    fun getLevel(id: Int): LevelDefinition =
        levels.firstOrNull { it.id == id } ?: levels.first()

    private fun level1(): LevelDefinition = LevelDefinition(
        id = 1,
        name = "Neon Awakening",
        subtitle = "Master the tilt and dodge the void",
        mechanicBadge = null,
        timeLimitSeconds = 45,
        threeStarThresholdSeconds = 25,
        twoStarThresholdSeconds = 12,
        startPos = Vec2(150f, 1340f),
        goalPos = Vec2(850f, 150f),
        walls = borderWalls() + listOf(
            Wall(24f, 1140f, 680f, 28f),
            Wall(296f, 840f, 680f, 28f),
            Wall(24f, 540f, 680f, 28f),
            Wall(296f, 280f, 680f, 28f),
        ),
        holes = listOf(
            Hole(520f, 1310f, 32f),
            Hole(480f, 990f, 32f),
            Hole(520f, 410f, 32f),
        ),
    )

    private fun level2(): LevelDefinition = LevelDefinition(
        id = 2,
        name = "Circuit Switchback",
        subtitle = "Navigate tight baffles and bounce corners",
        mechanicBadge = null,
        timeLimitSeconds = 55,
        threeStarThresholdSeconds = 30,
        twoStarThresholdSeconds = 15,
        startPos = Vec2(140f, 160f),
        goalPos = Vec2(850f, 1340f),
        walls = borderWalls() + listOf(
            Wall(24f, 340f, 700f, 26f),
            Wall(276f, 620f, 700f, 26f),
            Wall(490f, 366f, 26f, 120f),
            Wall(24f, 900f, 700f, 26f),
            Wall(276f, 1180f, 700f, 26f),
            Wall(500f, 1056f, 26f, 124f),
        ),
        holes = listOf(
            Hole(420f, 180f, 32f),
            Hole(840f, 490f, 32f),
            Hole(160f, 760f, 32f),
            Hole(680f, 760f, 32f),
            Hole(360f, 1040f, 32f),
            Hole(540f, 1340f, 32f),
        ),
    )

    private fun level3(): LevelDefinition = LevelDefinition(
        id = 3,
        name = "Void Gauntlet",
        subtitle = "Spiral into the core chamber",
        mechanicBadge = null,
        timeLimitSeconds = 60,
        threeStarThresholdSeconds = 32,
        twoStarThresholdSeconds = 16,
        startPos = Vec2(140f, 1350f),
        goalPos = Vec2(560f, 750f),
        walls = borderWalls() + listOf(
            Wall(24f, 1200f, 730f, 26f),
            Wall(740f, 320f, 26f, 710f),
            Wall(234f, 320f, 506f, 26f),
            Wall(234f, 346f, 26f, 684f),
            Wall(260f, 1004f, 330f, 26f),
            Wall(420f, 560f, 180f, 26f),
            Wall(420f, 586f, 26f, 240f),
        ),
        holes = listOf(
            Hole(480f, 1340f, 34f),
            Hole(860f, 880f, 34f),
            Hole(860f, 480f, 34f),
            Hole(500f, 170f, 34f),
            Hole(130f, 520f, 34f),
            Hole(130f, 880f, 34f),
            Hole(294f, 690f, 28f),
        ),
    )

    private fun level4(): LevelDefinition = LevelDefinition(
        id = 4,
        name = "Pulse Patrol",
        subtitle = "Time your sprint past patrolling blocks",
        mechanicBadge = "Moving Obstacles",
        timeLimitSeconds = 65,
        threeStarThresholdSeconds = 35,
        twoStarThresholdSeconds = 18,
        startPos = Vec2(500f, 1360f),
        goalPos = Vec2(500f, 140f),
        walls = borderWalls() + listOf(
            Wall(24f, 1080f, 340f, 26f),
            Wall(636f, 1080f, 340f, 26f),
            Wall(280f, 740f, 440f, 26f),
            Wall(24f, 400f, 340f, 26f),
            Wall(636f, 400f, 340f, 26f),
        ),
        holes = listOf(
            Hole(140f, 1220f, 32f),
            Hole(860f, 1220f, 32f),
            Hole(500f, 620f, 32f),
            Hole(150f, 210f, 32f),
            Hole(850f, 210f, 32f),
        ),
        movingObstacles = listOf(
            MovingObstacle(
                id = "m4_1",
                width = 160f,
                height = 34f,
                startX = 120f,
                startY = 900f,
                endX = 720f,
                endY = 900f,
                speed = 260f,
                phaseOffset = 0f,
            ),
            MovingObstacle(
                id = "m4_2",
                width = 160f,
                height = 34f,
                startX = 720f,
                startY = 540f,
                endX = 120f,
                endY = 540f,
                speed = 300f,
                phaseOffset = 0.25f,
            ),
            MovingObstacle(
                id = "m4_3",
                width = 140f,
                height = 32f,
                startX = 240f,
                startY = 260f,
                endX = 620f,
                endY = 260f,
                speed = 240f,
                phaseOffset = 0.5f,
            ),
        ),
    )

    private fun level5(): LevelDefinition = LevelDefinition(
        id = 5,
        name = "Crossfire Matrix",
        subtitle = "Dual-axis laser barricades in motion",
        mechanicBadge = "Moving Obstacles",
        timeLimitSeconds = 70,
        threeStarThresholdSeconds = 38,
        twoStarThresholdSeconds = 18,
        startPos = Vec2(140f, 1360f),
        goalPos = Vec2(860f, 140f),
        walls = borderWalls() + listOf(
            Wall(24f, 1140f, 580f, 26f),
            Wall(396f, 840f, 580f, 26f),
            Wall(24f, 540f, 580f, 26f),
            Wall(396f, 280f, 580f, 26f),
        ),
        holes = listOf(
            Hole(480f, 1310f, 32f),
            Hole(860f, 1000f, 32f),
            Hole(500f, 690f, 32f),
            Hole(140f, 400f, 32f),
            Hole(660f, 410f, 32f),
        ),
        movingObstacles = listOf(
            MovingObstacle(
                id = "m5_1",
                width = 34f,
                height = 130f,
                startX = 760f,
                startY = 920f,
                endX = 760f,
                endY = 1260f,
                speed = 260f,
            ),
            MovingObstacle(
                id = "m5_2",
                width = 150f,
                height = 34f,
                startX = 180f,
                startY = 980f,
                endX = 560f,
                endY = 980f,
                speed = 280f,
                phaseOffset = 0.3f,
            ),
            MovingObstacle(
                id = "m5_3",
                width = 34f,
                height = 130f,
                startX = 200f,
                startY = 340f,
                endX = 200f,
                endY = 700f,
                speed = 290f,
                phaseOffset = 0.5f,
            ),
            MovingObstacle(
                id = "m5_4",
                width = 140f,
                height = 32f,
                startX = 420f,
                startY = 135f,
                endX = 650f,
                endY = 135f,
                speed = 230f,
            ),
        ),
    )

    private fun level6(): LevelDefinition = LevelDefinition(
        id = 6,
        name = "Vector Lock",
        subtitle = "Follow the chevrons—no turning back",
        mechanicBadge = "One-Way Gates",
        timeLimitSeconds = 75,
        threeStarThresholdSeconds = 40,
        twoStarThresholdSeconds = 20,
        startPos = Vec2(150f, 1330f),
        goalPos = Vec2(150f, 150f),
        walls = borderWalls() + listOf(
            Wall(24f, 1180f, 730f, 26f),
            Wall(487f, 926f, 26f, 254f),
            Wall(244f, 640f, 732f, 26f),
            Wall(24f, 320f, 710f, 26f),
            Wall(487f, 24f, 26f, 160f),
        ),
        holes = listOf(
            Hole(460f, 1330f, 32f),
            Hole(720f, 960f, 32f),
            Hole(260f, 980f, 32f),
            Hole(520f, 490f, 32f),
            Hole(720f, 150f, 32f),
        ),
        oneWayGates = listOf(
            OneWayGate(
                id = "g6_1",
                x = 754f,
                y = 1180f,
                width = 222f,
                height = 26f,
                allowedDirection = GateDirection.UP,
            ),
            OneWayGate(
                id = "g6_2",
                x = 487f,
                y = 666f,
                width = 26f,
                height = 260f,
                allowedDirection = GateDirection.LEFT,
            ),
            OneWayGate(
                id = "g6_3",
                x = 487f,
                y = 184f,
                width = 26f,
                height = 136f,
                allowedDirection = GateDirection.LEFT,
            ),
        ),
    )

    private fun level7(): LevelDefinition = LevelDefinition(
        id = 7,
        name = "Diode Labyrinth",
        subtitle = "One-way airlocks meet roaming sentinels",
        mechanicBadge = "Gates + Obstacles",
        timeLimitSeconds = 85,
        threeStarThresholdSeconds = 45,
        twoStarThresholdSeconds = 22,
        startPos = Vec2(500f, 1360f),
        goalPos = Vec2(500f, 140f),
        walls = borderWalls() + listOf(
            Wall(240f, 1140f, 520f, 26f),
            Wall(487f, 800f, 26f, 200f),
            Wall(24f, 634f, 340f, 26f),
            Wall(636f, 634f, 340f, 26f),
            Wall(260f, 340f, 480f, 26f),
        ),
        holes = listOf(
            Hole(160f, 1340f, 32f),
            Hole(840f, 1340f, 32f),
            Hole(260f, 940f, 32f),
            Hole(740f, 940f, 32f),
            Hole(140f, 480f, 32f),
            Hole(860f, 480f, 32f),
        ),
        movingObstacles = listOf(
            MovingObstacle(
                id = "m7_1",
                width = 170f,
                height = 32f,
                startX = 140f,
                startY = 730f,
                endX = 690f,
                endY = 730f,
                speed = 290f,
            ),
            MovingObstacle(
                id = "m7_2",
                width = 160f,
                height = 32f,
                startX = 640f,
                startY = 230f,
                endX = 200f,
                endY = 230f,
                speed = 320f,
                phaseOffset = 0.4f,
            ),
        ),
        oneWayGates = listOf(
            OneWayGate(
                id = "g7_1",
                x = 24f,
                y = 1140f,
                width = 216f,
                height = 26f,
                allowedDirection = GateDirection.UP,
            ),
            OneWayGate(
                id = "g7_2",
                x = 760f,
                y = 1140f,
                width = 216f,
                height = 26f,
                allowedDirection = GateDirection.UP,
            ),
            OneWayGate(
                id = "g7_3",
                x = 364f,
                y = 634f,
                width = 272f,
                height = 26f,
                allowedDirection = GateDirection.UP,
            ),
        ),
    )

    private fun level8(): LevelDefinition = LevelDefinition(
        id = 8,
        name = "Core Override",
        subtitle = "Breach the final neon citadel",
        mechanicBadge = "Master Protocol",
        timeLimitSeconds = 90,
        threeStarThresholdSeconds = 45,
        twoStarThresholdSeconds = 22,
        startPos = Vec2(140f, 1360f),
        goalPos = Vec2(500f, 730f),
        walls = borderWalls() + listOf(
            Wall(24f, 1200f, 720f, 26f),
            Wall(718f, 280f, 26f, 920f),
            Wall(240f, 280f, 478f, 26f),
            Wall(240f, 306f, 26f, 700f),
            Wall(266f, 960f, 280f, 26f),
            Wall(440f, 520f, 278f, 26f),
        ),
        holes = listOf(
            Hole(440f, 1340f, 32f),
            Hole(860f, 920f, 30f),
            Hole(640f, 150f, 30f),
            Hole(120f, 640f, 30f),
            Hole(340f, 640f, 30f),
            Hole(640f, 640f, 30f),
        ),
        movingObstacles = listOf(
            MovingObstacle(
                id = "m8_1",
                width = 110f,
                height = 30f,
                startX = 750f,
                startY = 520f,
                endX = 860f,
                endY = 520f,
                speed = 240f,
            ),
            MovingObstacle(
                id = "m8_2",
                width = 32f,
                height = 120f,
                startX = 300f,
                startY = 36f,
                endX = 300f,
                endY = 152f,
                speed = 250f,
                phaseOffset = 0.25f,
            ),
            MovingObstacle(
                id = "m8_3",
                width = 140f,
                height = 30f,
                startX = 290f,
                startY = 850f,
                endX = 560f,
                endY = 850f,
                speed = 280f,
                phaseOffset = 0.5f,
            ),
        ),
        oneWayGates = listOf(
            OneWayGate(
                id = "g8_1",
                x = 744f,
                y = 1200f,
                width = 232f,
                height = 26f,
                allowedDirection = GateDirection.UP,
            ),
            OneWayGate(
                id = "g8_2",
                x = 487f,
                y = 24f,
                width = 26f,
                height = 256f,
                allowedDirection = GateDirection.LEFT,
            ),
            OneWayGate(
                id = "g8_3",
                x = 240f,
                y = 1006f,
                width = 26f,
                height = 194f,
                allowedDirection = GateDirection.RIGHT,
            ),
        ),
    )
}
