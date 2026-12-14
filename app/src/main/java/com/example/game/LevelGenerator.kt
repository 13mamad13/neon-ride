package com.example.game

import com.example.model.WorldTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

object LevelGenerator {

    private const val UNITS_PER_METER = 40f

    private val levelNamesByWorld = mapOf(
        1 to listOf(
            "Neon Dawn", "Skyline Hop", "Pulse Strip", "Cyber Ramp", "Metro Loop",
            "Laser Bridge", "Overpass Dash", "Voltage Drop", "Grid Apex", "City Core"
        ),
        2 to listOf(
            "Dune Entry", "Solar Boost", "Canyon Leap", "Mirage Span", "Redline Ridge",
            "Twin Arches", "Sandstorm Loop", "Oasis Gap", "Scorpion Tail", "Horizon Burn"
        ),
        3 to listOf(
            "Frostbite Run", "Glacier Ramp", "Ice Drift", "Cryo Loop", "Avalanche Drop",
            "Frozen Bridge", "Subzero Leap", "Crystal Ridge", "Blizzard Spire", "Polar Zenith"
        ),
        4 to listOf(
            "Foundry Gate", "Piston Jump", "Sawmill Alley", "Reactor Loop", "Crane Span",
            "Smelter Gap", "Turbine Spin", "Steel Viaduct", "Hazard Sector", "Core Meltdown"
        ),
        5 to listOf(
            "Matrix Entry", "Quantum Flip", "Void Bridge", "Singularity Loop", "Data Stream",
            "Flux Canyon", "Hyperion Ring", "Photon Drift", "Neural Abyss", "Omega Final"
        )
    )

    fun allLevelsMeta(): List<Triple<String, WorldTheme, Int>> {
        val list = ArrayList<Triple<String, WorldTheme, Int>>(50)
        for (w in 1..5) {
            val theme = WorldTheme.fromIndex(w)
            for (l in 1..10) {
                val globalNum = (w - 1) * 10 + l
                list.add(Triple(levelIdFor(w, l), theme, globalNum))
            }
        }
        return list
    }

    fun levelIdFor(worldIndex: Int, levelInWorld: Int): String =
        "w${worldIndex}_l${levelInWorld.toString().padStart(2, '0')}"

    fun levelTitle(worldIndex: Int, levelInWorld: Int): String =
        levelNamesByWorld[worldIndex]?.getOrNull(levelInWorld - 1) ?: "Sector $worldIndex-$levelInWorld"

    fun generateLevel(worldIndex: Int, levelInWorld: Int): LevelData {
        val world = WorldTheme.fromIndex(worldIndex)
        val globalNumber = (worldIndex - 1) * 10 + levelInWorld
        val seed = worldIndex * 10007 + levelInWorld * 313
        val rng = Random(seed)

        val difficulty = (globalNumber - 1) / 49f // 0.0 .. 1.0
        val moduleCount = 8 + levelInWorld / 2 + worldIndex * 2

        val segments = mutableListOf<TrackSegment>()
        val loops = mutableListOf<LoopDeLoop>()
        val movingPlatforms = mutableListOf<MovingPlatform>()
        val hazards = mutableListOf<RotatingHazard>()
        val collectibles = mutableListOf<CollectibleItem>()
        val checkpoints = mutableListOf<CheckpointGate>()

        var curX = 0f
        var curY = 0f
        val startX = 120f
        val startY = -10f

        // Smooth starting runway
        segments.add(TrackSegment(-120f, 0f, 420f, 0f, SurfaceType.NORMAL))
        curX = 420f
        curY = 0f

        var lowestY = 200f
        var checkpointCount = 0

        for (m in 0 until moduleCount) {
            val progress = m.toFloat() / moduleCount.toFloat()
            if ((progress > 0.34f && checkpointCount == 0) || (progress > 0.68f && checkpointCount == 1)) {
                checkpointCount++
                segments.add(TrackSegment(curX, curY, curX + 200f, curY, SurfaceType.NORMAL))
                checkpoints.add(CheckpointGate("cp_${m}", curX + 100f, curY))
                curX += 200f
            }

            // Pick a feature module appropriate to world & difficulty
            val roll = rng.nextInt(100)
            when {
                // Loop-de-loop (introduced from level 2+)
                (globalNumber >= 2 && roll < 16 && m > 0) -> {
                    val boostLen = 190f
                    segments.add(TrackSegment(curX, curY, curX + boostLen, curY, SurfaceType.BOOST))
                    curX += boostLen

                    val radius = 165f + rng.nextFloat() * 35f
                    val centerX = curX + 60f
                    val centerY = curY - radius
                    loops.add(LoopDeLoop("loop_$m", centerX, centerY, radius))

                    // Coins around top of loop
                    for (deg in listOf(-120, -90, -60)) {
                        val rad = (deg * PI / 180.0).toFloat()
                        val kind = if (deg == -90) CollectibleKind.DIAMOND else CollectibleKind.COIN
                        collectibles.add(
                            CollectibleItem(
                                "c_loop_${m}_$deg",
                                centerX + cos(rad) * (radius - 28f),
                                centerY + sin(rad) * (radius - 28f),
                                kind
                            )
                        )
                    }

                    // Entry & exit connector deck
                    segments.add(TrackSegment(curX, curY, curX + 280f, curY, SurfaceType.NORMAL))
                    curX += 280f
                }

                // Moving platform over a canyon
                (globalNumber >= 4 && roll in 16..28) -> {
                    // Launch ramp
                    val rampW = 140f
                    val rampH = 55f
                    segments.add(TrackSegment(curX, curY, curX + rampW, curY - rampH, SurfaceType.NORMAL))
                    curX += rampW
                    val launchY = curY - rampH

                    val gap1 = 150f
                    val platW = 210f
                    val platX = curX + gap1 + platW * 0.5f
                    val platY = launchY + 25f
                    val ampX = if (rng.nextBoolean()) 55f else 0f
                    val ampY = if (ampX == 0f) 42f else 22f
                    movingPlatforms.add(
                        MovingPlatform(
                            id = "mp_$m",
                            baseX = platX,
                            baseY = platY,
                            width = platW,
                            ampX = ampX,
                            ampY = ampY,
                            periodSec = 2.6f - difficulty * 0.5f,
                            phaseRad = rng.nextFloat() * 3.14f
                        )
                    )
                    collectibles.add(CollectibleItem("c_mp_$m", platX, platY - 75f, CollectibleKind.DIAMOND))

                    curX = platX + platW * 0.5f + 165f
                    curY = platY + 20f
                    // Landing deck
                    segments.add(TrackSegment(curX, curY, curX + 270f, curY + 25f, SurfaceType.NORMAL))
                    curX += 270f
                    curY += 25f
                }

                // Narrow Neon Bridge + optional hazard underneath or above
                (roll in 29..42) -> {
                    val bridgeLen = 300f + rng.nextFloat() * 140f
                    val slope = (rng.nextFloat() - 0.5f) * 50f
                    val surface = if (world == WorldTheme.FROZEN_MOUNTAINS) SurfaceType.ICE else SurfaceType.BRIDGE
                    segments.add(TrackSegment(curX, curY, curX + bridgeLen, curY + slope, surface))
                    for (k in 1..3) {
                        val t = k / 4f
                        collectibles.add(
                            CollectibleItem(
                                "c_br_${m}_$k",
                                curX + bridgeLen * t,
                                curY + slope * t - 36f,
                                CollectibleKind.COIN
                            )
                        )
                    }
                    curX += bridgeLen
                    curY += slope
                }

                // High Launch Ramp + Floating Sky Platform + Diamond + Optional Saw Hazard
                (roll in 43..68) -> {
                    // Optional boost before big jump on higher difficulty
                    if (difficulty > 0.35f || rng.nextBoolean()) {
                        segments.add(TrackSegment(curX, curY, curX + 140f, curY, SurfaceType.BOOST))
                        curX += 140f
                    }
                    val rampW = 155f
                    val rampRise = 82f + difficulty * 28f
                    segments.add(
                        TrackSegment(
                            curX,
                            curY,
                            curX + rampW,
                            curY - rampRise,
                            if (world == WorldTheme.FROZEN_MOUNTAINS) SurfaceType.ICE else SurfaceType.NORMAL
                        )
                    )
                    val apexX = curX + rampW
                    val apexY = curY - rampRise

                    // Arc coins
                    val gapW = 200f + difficulty * 95f
                    for (k in 1..3) {
                        val t = k / 4f
                        val cx = apexX + gapW * t
                        val cy = apexY - 75f * sin(t * PI.toFloat()) - 20f
                        collectibles.add(
                            CollectibleItem(
                                "c_arc_${m}_$k",
                                cx,
                                cy,
                                if (k == 2) CollectibleKind.DIAMOND else CollectibleKind.COIN
                            )
                        )
                    }

                    // Rotating hazard placed safely below or ahead on worlds 2+
                    if (globalNumber >= 5 && rng.nextFloat() < 0.55f) {
                        hazards.add(
                            RotatingHazard(
                                id = "haz_$m",
                                centerX = apexX + gapW * 0.5f,
                                centerY = apexY + 42f,
                                radius = 42f + difficulty * 14f,
                                angularSpeedRad = (2.8f + difficulty * 2.2f) * (if (rng.nextBoolean()) 1f else -1f),
                                bladeCount = if (world == WorldTheme.INDUSTRIAL_ZONE) 4 else 3
                            )
                        )
                    }

                    // Floating landing deck
                    curX = apexX + gapW
                    curY = apexY + 40f
                    val deckW = 280f
                    segments.add(TrackSegment(curX, curY, curX + deckW, curY + 38f, SurfaceType.NORMAL))
                    curX += deckW
                    curY += 38f
                }

                // Rollercoaster wave hill + speed boost
                else -> {
                    val steps = 4
                    val stepW = 95f
                    val amp = 48f + rng.nextFloat() * 34f
                    val startWaveY = curY
                    for (s in 0 until steps) {
                        val nextX = curX + stepW
                        val phase = (s + 1).toFloat() / steps.toFloat() * 2f * PI.toFloat()
                        val nextY = startWaveY - sin(phase) * amp
                        val surf = when {
                            s == steps - 1 -> SurfaceType.BOOST
                            world == WorldTheme.FROZEN_MOUNTAINS && s % 2 == 1 -> SurfaceType.ICE
                            else -> SurfaceType.NORMAL
                        }
                        segments.add(TrackSegment(curX, curY, nextX, nextY, surf))
                        if (s == 1) {
                            collectibles.add(CollectibleItem("c_wv_${m}_$s", (curX + nextX) * 0.5f, nextY - 38f, CollectibleKind.COIN))
                        }
                        curX = nextX
                        curY = nextY
                    }
                }
            }

            if (curY > lowestY) lowestY = curY
        }

        // Finish platform
        segments.add(TrackSegment(curX, curY, curX + 160f, curY, SurfaceType.NORMAL))
        curX += 160f
        val finishX = curX + 40f
        segments.add(TrackSegment(curX, curY, curX + 360f, curY, SurfaceType.FINISH))
        curX += 360f

        val lengthMeters = (finishX / UNITS_PER_METER).roundToInt().coerceAtLeast(100)
        val timeLimit = (lengthMeters / 11 + 14 - (difficulty * 4).toInt()).coerceAtLeast(22)

        return LevelData(
            levelId = levelIdFor(worldIndex, levelInWorld),
            world = world,
            levelNumber = globalNumber,
            levelInWorld = levelInWorld,
            title = levelTitle(worldIndex, levelInWorld),
            lengthMeters = lengthMeters,
            timeTrialLimitSec = timeLimit,
            finishX = finishX,
            startX = startX,
            startY = startY,
            deathFloorY = lowestY + 580f,
            segments = segments,
            loops = loops,
            movingPlatforms = movingPlatforms,
            hazards = hazards,
            collectibles = collectibles,
            checkpoints = checkpoints
        )
    }

    fun generateEndlessInitial(world: WorldTheme): MutableLevelChunk {
        val segs = mutableListOf<TrackSegment>()
        segs.add(TrackSegment(-120f, 0f, 440f, 0f, SurfaceType.NORMAL))
        return MutableLevelChunk(
            world = world,
            curX = 440f,
            curY = 0f,
            lowestY = 220f,
            chunkIndex = 0,
            segments = segs,
            loops = mutableListOf(),
            movingPlatforms = mutableListOf(),
            hazards = mutableListOf(),
            collectibles = mutableListOf()
        )
    }

    fun extendEndlessChunk(chunk: MutableLevelChunk, targetEndX: Float) {
        val rng = Random(chunk.chunkIndex * 7919 + chunk.world.index * 97)
        while (chunk.curX < targetEndX) {
            chunk.chunkIndex++
            val idx = chunk.chunkIndex
            val difficulty = (idx / 30f).coerceIn(0f, 1f)
            val roll = rng.nextInt(100)
            var x = chunk.curX
            var y = chunk.curY

            when {
                roll < 18 -> {
                    chunk.segments.add(TrackSegment(x, y, x + 175f, y, SurfaceType.BOOST))
                    x += 175f
                    val radius = 175f + rng.nextFloat() * 30f
                    val cx = x + 60f
                    val cy = y - radius
                    chunk.loops.add(LoopDeLoop("eloop_$idx", cx, cy, radius))
                    chunk.collectibles.add(CollectibleItem("ec_loop_$idx", cx, cy - radius + 30f, CollectibleKind.DIAMOND))
                    chunk.segments.add(TrackSegment(x, y, x + 280f, y, SurfaceType.NORMAL))
                    x += 280f
                }
                roll < 36 -> {
                    val rampW = 145f
                    val rampRise = 85f + difficulty * 25f
                    chunk.segments.add(TrackSegment(x, y, x + rampW, y - rampRise, SurfaceType.NORMAL))
                    val ax = x + rampW
                    val ay = y - rampRise
                    val gap = 210f + difficulty * 90f
                    for (k in 1..3) {
                        val t = k / 4f
                        chunk.collectibles.add(
                            CollectibleItem(
                                "ec_arc_${idx}_$k",
                                ax + gap * t,
                                ay - 75f * sin(t * PI.toFloat()) - 22f,
                                if (k == 2) CollectibleKind.DIAMOND else CollectibleKind.COIN
                            )
                        )
                    }
                    if (idx > 2 && rng.nextBoolean()) {
                        chunk.hazards.add(
                            RotatingHazard(
                                "ehaz_$idx",
                                ax + gap * 0.5f,
                                ay + 45f,
                                40f + difficulty * 14f,
                                3.0f + difficulty * 2.0f,
                                3
                            )
                        )
                    }
                    x = ax + gap
                    y = ay + 40f
                    chunk.segments.add(TrackSegment(x, y, x + 290f, y + 32f, SurfaceType.NORMAL))
                    x += 290f
                    y += 32f
                }
                roll < 52 -> {
                    val bridgeLen = 300f
                    chunk.segments.add(TrackSegment(x, y, x + bridgeLen, y - 20f, SurfaceType.BRIDGE))
                    chunk.collectibles.add(CollectibleItem("ec_br_$idx", x + bridgeLen * 0.5f, y - 55f, CollectibleKind.COIN))
                    x += bridgeLen
                    y -= 20f
                }
                else -> {
                    val stepW = 100f
                    val amp = 45f + rng.nextFloat() * 30f
                    val baseY = y
                    for (s in 0 until 4) {
                        val nx = x + stepW
                        val phase = (s + 1) / 4f * 2f * PI.toFloat()
                        val ny = baseY - sin(phase) * amp
                        val surf = if (s == 3) SurfaceType.BOOST else SurfaceType.NORMAL
                        chunk.segments.add(TrackSegment(x, y, nx, ny, surf))
                        if (s == 1) {
                            chunk.collectibles.add(CollectibleItem("ec_w_${idx}_$s", (x + nx) * 0.5f, ny - 36f, CollectibleKind.COIN))
                        }
                        x = nx
                        y = ny
                    }
                }
            }

            chunk.curX = x
            chunk.curY = y
            if (y > chunk.lowestY) chunk.lowestY = y
        }
    }
}

class MutableLevelChunk(
    val world: WorldTheme,
    var curX: Float,
    var curY: Float,
    var lowestY: Float,
    var chunkIndex: Int,
    val segments: MutableList<TrackSegment>,
    val loops: MutableList<LoopDeLoop>,
    val movingPlatforms: MutableList<MovingPlatform>,
    val hazards: MutableList<RotatingHazard>,
    val collectibles: MutableList<CollectibleItem>
)
