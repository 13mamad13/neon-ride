package com.example.game

import androidx.compose.ui.graphics.Color
import com.example.data.BikeProgress
import com.example.model.GameMode
import com.example.model.MotorcycleSpec
import com.example.model.NeonSkin
import com.example.model.StuntChallengeSpec
import com.example.model.WorldTheme
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonGold
import com.example.ui.theme.NeonLime
import com.example.ui.theme.NeonMagenta
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

data class NeonParticle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var life: Float,
    val maxLife: Float,
    val size: Float,
    val color: Color
)

data class FloatingCallout(
    val text: String,
    var x: Float,
    var y: Float,
    var vy: Float,
    var life: Float,
    val maxLife: Float,
    val color: Color
)

data class BikeState(
    var x: Float = 120f,
    var y: Float = -20f,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var angleRad: Float = 0f,
    var angularVel: Float = 0f,
    var wheelRotRad: Float = 0f,
    var grounded: Boolean = false,
    var groundAngleRad: Float = 0f,
    var inLoopId: String? = null,
    var loopAngleRad: Float = 0f,
    var loopAngularSpeed: Float = 0f,
    var completedLoops: MutableSet<String> = mutableSetOf(),
    var airRotationAccumRad: Float = 0f,
    var airtimeSec: Float = 0f,
    var boostTimerSec: Float = 0f,
    var crashed: Boolean = false,
    var finished: Boolean = false
)

enum class GameEvent {
    JUMP,
    LAND_NORMAL,
    LAND_PERFECT,
    FLIP,
    COIN,
    DIAMOND,
    BOOST,
    CRASH,
    CHECKPOINT,
    FINISH
}

data class HudSnapshot(
    val distanceMeters: Int = 0,
    val totalMeters: Int = 100,
    val progressFraction: Float = 0f,
    val score: Int = 0,
    val coinsEarned: Int = 0,
    val diamondsEarned: Int = 0,
    val flipsCount: Int = 0,
    val perfectLandingsCount: Int = 0,
    val comboMultiplier: Int = 1,
    val speedKmh: Int = 0,
    val elapsedMs: Long = 0L,
    val remainingTimeSec: Float = 0f,
    val crashed: Boolean = false,
    val finished: Boolean = false,
    val starsEarned: Int = 0,
    val stuntCompleted: Boolean = false,
    val canRespawnCheckpoint: Boolean = false,
    val runEndReason: String = ""
)

class RiderPhysicsEngine(
    val mode: GameMode,
    val world: WorldTheme,
    val bikeSpec: MotorcycleSpec,
    val bikeProgress: BikeProgress?,
    val skin: NeonSkin,
    val levelData: LevelData?,
    val stuntChallenge: StuntChallengeSpec?,
    val onEvent: (GameEvent) -> Unit
) {
    private val unitsPerMeter = 40f
    private val bikeRadius = 20f
    private val wheelBaseHalf = 19f

    val bike = BikeState()
    val particles = ArrayList<NeonParticle>(240)
    val callouts = ArrayList<FloatingCallout>(24)

    private var endlessChunk: MutableLevelChunk? = null
    private var simTimeSec = 0f
    private var elapsedMs = 0L
    private var trailSpawnTimer = 0f

    var camX = 120f
    var camY = -40f
    var camZoom = 1.0f
    var shakeIntensity = 0f

    var maxDistanceMeters = 0
    var score = 0
    var coinsEarned = 0
    var diamondsEarned = 0
    var flipsCount = 0
    var perfectLandingsCount = 0
    var comboMultiplier = 1
    var comboTimerSec = 0f
    var checkpointX = 120f
    var checkpointY = -24f

    // Derived upgraded bike stats
    private val maxSpeedPx: Float
    private val accelPx: Float
    private val rotRateRad: Float
    private val stabilityFactor: Float
    private val jumpBoostScale: Float
    private val gravityPx: Float

    init {
        val spdLvl = (bikeProgress?.speedLevel ?: 0L).toInt()
        val accLvl = (bikeProgress?.accelLevel ?: 0L).toInt()
        val rotLvl = (bikeProgress?.rotationLevel ?: 0L).toInt()
        val stbLvl = (bikeProgress?.stabilityLevel ?: 0L).toInt()

        maxSpeedPx = (520f + bikeSpec.maxSpeed * 380f) * (1f + spdLvl * 0.045f)
        accelPx = (480f + bikeSpec.acceleration * 420f) * (1f + accLvl * 0.055f)
        rotRateRad = (4.2f + bikeSpec.rotationSpeed * 3.1f) * (1f + rotLvl * 0.04f)
        stabilityFactor = (bikeSpec.stability + stbLvl * 0.04f).coerceIn(0.4f, 1.2f)
        jumpBoostScale = 0.88f + bikeSpec.jumpPerformance * 0.28f
        gravityPx = 940f * world.gravityScale * (0.94f + bikeSpec.weight * 0.06f)

        resetRun(fullReset = true)
    }

    fun resetRun(fullReset: Boolean) {
        if (fullReset) {
            if (mode == GameMode.ENDLESS) {
                endlessChunk = LevelGenerator.generateEndlessInitial(world).also {
                    LevelGenerator.extendEndlessChunk(it, 2600f)
                }
            } else {
                levelData?.collectibles?.forEach { it.collected = false }
                levelData?.checkpoints?.forEach { it.activated = false }
            }
            checkpointX = levelData?.startX ?: 120f
            checkpointY = (levelData?.startY ?: -20f) - 4f
            maxDistanceMeters = 0
            score = 0
            coinsEarned = 0
            diamondsEarned = 0
            flipsCount = 0
            perfectLandingsCount = 0
            comboMultiplier = 1
            comboTimerSec = 0f
            elapsedMs = 0L
            simTimeSec = 0f
            bike.completedLoops.clear()
        }

        bike.x = if (fullReset) (levelData?.startX ?: 120f) else checkpointX
        bike.y = if (fullReset) (levelData?.startY ?: -20f) else checkpointY
        bike.vx = 90f
        bike.vy = 0f
        bike.angleRad = 0f
        bike.angularVel = 0f
        bike.grounded = false
        bike.inLoopId = null
        bike.airRotationAccumRad = 0f
        bike.airtimeSec = 0f
        bike.boostTimerSec = 0f
        bike.crashed = false
        bike.finished = false

        camX = bike.x + 150f
        camY = bike.y - 30f
        shakeIntensity = 0f
        particles.clear()
        callouts.clear()
    }

    fun activeSegments(): List<TrackSegment> =
        endlessChunk?.segments ?: levelData?.segments ?: emptyList()

    fun activeLoops(): List<LoopDeLoop> =
        endlessChunk?.loops ?: levelData?.loops ?: emptyList()

    fun activeMovingPlatforms(): List<MovingPlatform> =
        endlessChunk?.movingPlatforms ?: levelData?.movingPlatforms ?: emptyList()

    fun activeHazards(): List<RotatingHazard> =
        endlessChunk?.hazards ?: levelData?.hazards ?: emptyList()

    fun activeCollectibles(): List<CollectibleItem> =
        endlessChunk?.collectibles ?: levelData?.collectibles ?: emptyList()

    fun activeCheckpoints(): List<CheckpointGate> =
        levelData?.checkpoints ?: emptyList()

    fun step(
        dtRaw: Float,
        throttleInput: Boolean,
        brakeInput: Boolean,
        rotateLeftInput: Boolean,
        rotateRightInput: Boolean
    ) {
        val dt = dtRaw.coerceIn(0.001f, 0.04f)
        simTimeSec += dt
        updateParticlesAndCallouts(dt)
        if (shakeIntensity > 0f) {
            shakeIntensity = (shakeIntensity - dt * 28f).coerceAtLeast(0f)
        }

        if (bike.crashed || bike.finished) return

        elapsedMs += (dt * 1000f).toLong()

        // Time trial countdown expiration check
        if (mode == GameMode.TIME_TRIAL && levelData != null) {
            val remaining = levelData.timeTrialLimitSec - elapsedMs / 1000f
            if (remaining <= 0f) {
                triggerCrash("TIME UP!")
                return
            }
        }

        // Extend endless track ahead of bike
        endlessChunk?.let { chunk ->
            if (bike.x + 2200f > chunk.curX) {
                LevelGenerator.extendEndlessChunk(chunk, bike.x + 2800f)
            }
        }

        if (comboTimerSec > 0f) {
            comboTimerSec -= dt
            if (comboTimerSec <= 0f) comboMultiplier = 1
        }
        if (bike.boostTimerSec > 0f) {
            bike.boostTimerSec -= dt
        }

        // Sub-step physics twice for crisp collision stability
        val subSteps = 2
        val subDt = dt / subSteps
        repeat(subSteps) {
            if (!bike.crashed && !bike.finished) {
                stepPhysicsSub(subDt, throttleInput, brakeInput, rotateLeftInput, rotateRightInput)
            }
        }

        // Update distance & score
        val distMeters = ((bike.x - 120f) / unitsPerMeter).roundToInt().coerceAtLeast(0)
        if (distMeters > maxDistanceMeters) {
            val deltaM = distMeters - maxDistanceMeters
            maxDistanceMeters = distMeters
            score += deltaM * 2
        }

        // Trail particles
        trailSpawnTimer += dt
        val speed = hypot(bike.vx, bike.vy)
        if (trailSpawnTimer >= 0.022f && speed > 80f) {
            trailSpawnTimer = 0f
            val tailX = bike.x - cos(bike.angleRad) * 22f
            val tailY = bike.y - sin(bike.angleRad) * 22f
            val color = if (bike.boostTimerSec > 0f) NeonGold else skin.primary
            particles.add(
                NeonParticle(
                    x = tailX + (Random.nextFloat() - 0.5f) * 6f,
                    y = tailY + (Random.nextFloat() - 0.5f) * 6f,
                    vx = -bike.vx * 0.14f + (Random.nextFloat() - 0.5f) * 40f,
                    vy = -bike.vy * 0.14f + (Random.nextFloat() - 0.5f) * 40f,
                    life = 0.36f,
                    maxLife = 0.36f,
                    size = if (bike.boostTimerSec > 0f) 7f else 5f,
                    color = color
                )
            )
        }

        // Smooth camera follow with velocity lookahead & dynamic zoom
        val targetCamX = bike.x + 170f + (bike.vx * 0.22f).coerceIn(-60f, 180f)
        val targetCamY = bike.y - 35f + (bike.vy * 0.08f).coerceIn(-70f, 70f)
        camX += (targetCamX - camX) * (1f - kotlin.math.exp(-7.5f * dt))
        camY += (targetCamY - camY) * (1f - kotlin.math.exp(-6.0f * dt))

        val speedFactor = (speed / 900f).coerceIn(0f, 1f)
        val airFactor = if (!bike.grounded && bike.airtimeSec > 0.2f) 0.10f else 0f
        val targetZoom = (1.0f - speedFactor * 0.18f - airFactor).coerceIn(0.74f, 1.02f)
        camZoom += (targetZoom - camZoom) * (1f - kotlin.math.exp(-4.0f * dt))
    }

    private fun stepPhysicsSub(
        dt: Float,
        throttleInput: Boolean,
        brakeInput: Boolean,
        rotateLeftInput: Boolean,
        rotateRightInput: Boolean
    ) {
        // Handle loop-de-loop centripetal traversal
        val activeLoopId = bike.inLoopId
        if (activeLoopId != null) {
            val loop = activeLoops().firstOrNull { it.id == activeLoopId }
            if (loop != null) {
                stepLoopPhysics(dt, loop, throttleInput, brakeInput)
                return
            } else {
                bike.inLoopId = null
            }
        }

        val wasGrounded = bike.grounded

        // Gravity & air drag
        bike.vy += gravityPx * dt
        bike.vx *= (1f - 0.12f * dt)
        bike.vy *= (1f - 0.06f * dt)

        // Check if entering a loop
        for (loop in activeLoops()) {
            if (!bike.completedLoops.contains(loop.id)) {
                val nearEntryX = abs(bike.x - loop.centerX) < 34f
                val nearBottomY = abs((bike.y + bikeRadius) - loop.bottomY) < 34f
                if (nearEntryX && nearBottomY && bike.vx > 340f) {
                    bike.inLoopId = loop.id
                    bike.loopAngleRad = (PI / 2.0).toFloat() // bottom of circle (90 deg)
                    val tangentSpeed = max(bike.vx, 520f)
                    bike.loopAngularSpeed = tangentSpeed / (loop.radius - bikeRadius)
                    bike.grounded = true
                    return
                }
            }
        }

        // Ground collision detection across track segments + moving platforms
        var bestGroundY = Float.MAX_VALUE
        var bestSeg: TrackSegment? = null

        val segs = activeSegments()
        val bikeBottomX = bike.x
        val bikeBottomY = bike.y + bikeRadius

        fun testSegment(seg: TrackSegment) {
            val minX = min(seg.x1, seg.x2) - 8f
            val maxX = max(seg.x1, seg.x2) + 8f
            if (bikeBottomX < minX || bikeBottomX > maxX) return
            val dx = seg.x2 - seg.x1
            if (abs(dx) < 0.01f) return
            val t = ((bikeBottomX - seg.x1) / dx).coerceIn(0f, 1f)
            val surfaceY = seg.y1 + (seg.y2 - seg.y1) * t
            val pen = bikeBottomY - surfaceY
            // Snap if within contact envelope and moving downward or already grounded
            if (pen >= -12f && pen <= 36f && bike.vy >= -120f) {
                if (surfaceY < bestGroundY) {
                    bestGroundY = surfaceY
                    bestSeg = seg
                }
            }
        }

        for (seg in segs) {
            testSegment(seg)
        }
        for (mp in activeMovingPlatforms()) {
            testSegment(mp.currentSegment(simTimeSec))
        }

        val hitSeg = bestSeg
        if (hitSeg != null) {
            val segAngle = atan2(hitSeg.dy, hitSeg.dx)
            val angleDiff = normalizeAngle(bike.angleRad - segAngle)

            if (!wasGrounded) {
                // Landing check!
                val diffDeg = abs(angleDiff) * (180f / PI.toFloat())
                if (diffDeg > 98f) {
                    triggerCrash("BAD LANDING!")
                    return
                }

                // Evaluate completed flips during airtime
                val totalFlipDeg = abs(bike.airRotationAccumRad) * (180f / PI.toFloat())
                val flipsNow = ((totalFlipDeg + 65f) / 360f).toInt()
                if (flipsNow > 0 && bike.airtimeSec > 0.35f) {
                    flipsCount += flipsNow
                    comboMultiplier = (comboMultiplier + flipsNow).coerceAtMost(8)
                    comboTimerSec = 3.5f
                    val flipBonus = flipsNow * 250 * comboMultiplier
                    score += flipBonus
                    val dirLabel = if (bike.airRotationAccumRad < 0f) "BACKFLIP" else "FRONTFLIP"
                    val prefix = if (flipsNow > 1) "${flipsNow}x " else ""
                    spawnCallout("$prefix$dirLabel +$flipBonus", bike.x, bike.y - 46f, NeonCyan)
                    onEvent(GameEvent.FLIP)
                }

                // Perfect landing check
                if (diffDeg <= 20f && bike.airtimeSec > 0.25f) {
                    perfectLandingsCount++
                    val perfectBonus = 150 * comboMultiplier
                    score += perfectBonus
                    bike.vx = min(bike.vx + 95f, maxSpeedPx * 1.25f)
                    spawnSparks(bike.x, bestGroundY, NeonLime, 14)
                    spawnCallout("PERFECT! +$perfectBonus", bike.x, bike.y - 26f, NeonLime)
                    onEvent(GameEvent.LAND_PERFECT)
                } else {
                    spawnSparks(bike.x, bestGroundY, world.trackPrimary, 7)
                    onEvent(GameEvent.LAND_NORMAL)
                }
                shakeIntensity = (bike.vy / 110f).coerceIn(1.5f, 8f)
            }

            bike.grounded = true
            bike.groundAngleRad = segAngle
            bike.airRotationAccumRad = 0f
            bike.airtimeSec = 0f

            // Snap wheel contact cleanly to track surface
            bike.y = bestGroundY - bikeRadius

            // Project velocity along slope tangent
            val tx = cos(segAngle)
            val ty = sin(segAngle)
            var tangentSpeed = bike.vx * tx + bike.vy * ty

            // Surface grip & boost pad
            val grip = world.gripMultiplier * (if (hitSeg.surfaceType == SurfaceType.ICE) 0.72f else 1.0f)
            if (hitSeg.surfaceType == SurfaceType.BOOST) {
                if (bike.boostTimerSec <= 0.1f) {
                    onEvent(GameEvent.BOOST)
                    spawnCallout("HYPER BOOST!", bike.x, bike.y - 34f, NeonGold)
                }
                bike.boostTimerSec = 0.65f
                tangentSpeed = max(tangentSpeed + 360f * dt * 4f, maxSpeedPx * 1.24f)
            }

            // Gravity along slope
            tangentSpeed += sin(segAngle) * gravityPx * dt

            // Acceleration & braking
            val effectiveMax = if (bike.boostTimerSec > 0f) maxSpeedPx * 1.28f else maxSpeedPx
            if (throttleInput) {
                tangentSpeed += accelPx * grip * dt
                if (tangentSpeed > effectiveMax) {
                    tangentSpeed = max(effectiveMax, tangentSpeed - 240f * dt)
                }
            } else if (brakeInput) {
                tangentSpeed -= accelPx * 1.25f * grip * dt
                if (tangentSpeed < -180f) tangentSpeed = -180f
            } else {
                // Rolling resistance
                tangentSpeed *= (1f - 0.35f * grip * dt)
            }

            // Subtle jump launch kick when cresting an upward ramp at speed
            val isRampUp = segAngle < -0.18f && tangentSpeed > 320f
            val prevSegEnd = hitSeg.x2
            val nearRampLip = (prevSegEnd - bike.x) in 0f..14f

            bike.vx = tx * tangentSpeed
            bike.vy = ty * tangentSpeed
            if (isRampUp && nearRampLip) {
                bike.vy -= (110f * jumpBoostScale)
            }

            // Smoothly align bike angle with track slope + slight wheelie pitch on hard gas
            val wheelieBias = if (throttleInput && tangentSpeed > 150f) -0.09f else 0f
            val targetAngle = segAngle + wheelieBias
            val diff = normalizeAngle(targetAngle - bike.angleRad)
            bike.angleRad = normalizeAngle(bike.angleRad + diff * min(1f, (11f + stabilityFactor * 5f) * dt))
            bike.angularVel = 0f
            bike.wheelRotRad += tangentSpeed * dt / 12f

            // Finish line detection
            if (hitSeg.surfaceType == SurfaceType.FINISH && !bike.finished) {
                if (levelData != null && bike.x >= levelData.finishX) {
                    completeLevel()
                    return
                }
            }
        } else {
            // Airborne
            if (wasGrounded) {
                bike.grounded = false
                bike.airtimeSec = 0f
                if (bike.vy < -140f) {
                    onEvent(GameEvent.JUMP)
                }
            }
            bike.airtimeSec += dt

            // Touch rotation while airborne
            val targetAngVel = when {
                rotateLeftInput && !rotateRightInput -> -rotRateRad // Backflip (CCW, nose up)
                rotateRightInput && !rotateLeftInput -> rotRateRad // Frontflip (CW, nose down)
                else -> bike.angularVel * (1f - 5.5f * dt)
            }
            bike.angularVel += (targetAngVel - bike.angularVel) * min(1f, 14f * dt)
            val dAngle = bike.angularVel * dt
            bike.angleRad = normalizeAngle(bike.angleRad + dAngle)
            bike.airRotationAccumRad += dAngle
            bike.wheelRotRad += bike.vx * dt / 14f
        }

        // Also check finish X crossing in case airborne over finish line
        if (levelData != null && !bike.finished && bike.x >= levelData.finishX && bike.y < levelData.deathFloorY) {
            completeLevel()
            return
        }

        // Check collectibles
        for (item in activeCollectibles()) {
            if (!item.collected) {
                val dist = hypot(bike.x - item.x, bike.y - item.y)
                if (dist < 40f) {
                    item.collected = true
                    if (item.kind == CollectibleKind.DIAMOND) {
                        diamondsEarned += 1
                        score += 200
                        spawnSparks(item.x, item.y, NeonCyan, 14)
                        spawnCallout("+1 DIAMOND", item.x, item.y - 20f, NeonCyan)
                        onEvent(GameEvent.DIAMOND)
                    } else {
                        coinsEarned += 10
                        score += 50
                        spawnSparks(item.x, item.y, NeonGold, 8)
                        onEvent(GameEvent.COIN)
                    }
                }
            }
        }

        // Check checkpoints
        for (cp in activeCheckpoints()) {
            if (!cp.activated && bike.x >= cp.x && abs(bike.y - cp.y) < 160f) {
                cp.activated = true
                checkpointX = cp.x
                checkpointY = cp.y - bikeRadius - 6f
                spawnSparks(cp.x, cp.y - 30f, NeonLime, 18)
                spawnCallout("CHECKPOINT!", cp.x, cp.y - 60f, NeonLime)
                onEvent(GameEvent.CHECKPOINT)
            }
        }

        // Check rotating hazards
        for (haz in activeHazards()) {
            val distCenter = hypot(bike.x - haz.centerX, bike.y - haz.centerY)
            if (distCenter < haz.radius + 14f) {
                // Check blade angles for crisp visual-accurate collision
                val relAngle = atan2(bike.y - haz.centerY, bike.x - haz.centerX)
                val baseRot = simTimeSec * haz.angularSpeedRad
                var hitBlade = distCenter < 18f
                if (!hitBlade) {
                    for (b in 0 until haz.bladeCount) {
                        val bladeAng = baseRot + b * (2f * PI.toFloat() / haz.bladeCount)
                        if (abs(normalizeAngle(relAngle - bladeAng)) < 0.34f) {
                            hitBlade = true
                            break
                        }
                    }
                }
                if (hitBlade) {
                    triggerCrash("LASER BLADE!")
                    return
                }
            }
        }

        // Fall into void check
        val deathY = levelData?.deathFloorY ?: ((endlessChunk?.lowestY ?: 300f) + 580f)
        if (bike.y > deathY) {
            triggerCrash("FELL INTO VOID!")
        }
    }

    private fun stepLoopPhysics(
        dt: Float,
        loop: LoopDeLoop,
        throttleInput: Boolean,
        brakeInput: Boolean
    ) {
        val r = loop.radius - bikeRadius
        if (throttleInput) {
            bike.loopAngularSpeed += (accelPx / r) * dt
        } else if (brakeInput) {
            bike.loopAngularSpeed -= (accelPx * 0.8f / r) * dt
        } else {
            bike.loopAngularSpeed *= (1f - 0.15f * dt)
        }
        // Maintain enough momentum if player holds gas, or fall out if stalling at top
        bike.loopAngularSpeed = bike.loopAngularSpeed.coerceIn(2.0f, 8.2f)
        val prevAngle = bike.loopAngleRad
        // Traverse counter-clockwise around the loop (from bottom 90 deg -> 0 -> -90 top -> -180 -> -270 bottom)
        bike.loopAngleRad -= bike.loopAngularSpeed * dt

        bike.x = loop.centerX + cos(bike.loopAngleRad) * r
        bike.y = loop.centerY + sin(bike.loopAngleRad) * r
        bike.angleRad = normalizeAngle(bike.loopAngleRad - (PI / 2.0).toFloat())
        val tangentSpeed = bike.loopAngularSpeed * r
        bike.vx = cos(bike.angleRad) * tangentSpeed
        bike.vy = sin(bike.angleRad) * tangentSpeed
        bike.wheelRotRad += tangentSpeed * dt / 12f

        // Collect items inside the loop
        for (item in activeCollectibles()) {
            if (!item.collected && hypot(bike.x - item.x, bike.y - item.y) < 42f) {
                item.collected = true
                if (item.kind == CollectibleKind.DIAMOND) {
                    diamondsEarned += 1
                    score += 200
                    onEvent(GameEvent.DIAMOND)
                } else {
                    coinsEarned += 10
                    score += 50
                    onEvent(GameEvent.COIN)
                }
            }
        }

        // Complete 360 degree loop when returning past bottom (pi/2 - 2*pi = -3*pi/2)
        val exitTarget = -(1.5f * PI.toFloat())
        if (prevAngle > exitTarget && bike.loopAngleRad <= exitTarget) {
            bike.completedLoops.add(loop.id)
            bike.inLoopId = null
            bike.angleRad = 0f
            bike.vx = max(tangentSpeed, 520f)
            bike.vy = 0f
            bike.y = loop.bottomY - bikeRadius
            score += 300 * comboMultiplier
            spawnCallout("LOOP CLEAR! +${300 * comboMultiplier}", bike.x, bike.y - 45f, NeonMagenta)
            spawnSparks(bike.x, bike.y, NeonMagenta, 16)
            onEvent(GameEvent.BOOST)
        }
    }

    private fun triggerCrash(reason: String) {
        if (bike.crashed) return
        bike.crashed = true
        shakeIntensity = 18f
        spawnSparks(bike.x, bike.y, NeonMagenta, 28)
        spawnSparks(bike.x, bike.y, NeonGold, 18)
        spawnCallout(reason, bike.x, bike.y - 30f, Color(0xFFFF3355))
        onEvent(GameEvent.CRASH)
    }

    private fun completeLevel() {
        if (bike.finished) return
        bike.finished = true
        val levelBonus = 400 + (levelData?.levelNumber ?: 1) * 20
        score += levelBonus
        coinsEarned += 40 + (levelData?.levelNumber ?: 1) * 5
        spawnSparks(bike.x, bike.y - 20f, NeonLime, 30)
        spawnCallout("FINISH! +$levelBonus", bike.x, bike.y - 50f, NeonLime)
        onEvent(GameEvent.FINISH)
    }

    private fun spawnSparks(x: Float, y: Float, color: Color, count: Int) {
        repeat(count) {
            val ang = Random.nextFloat() * 2f * PI.toFloat()
            val spd = 80f + Random.nextFloat() * 340f
            val life = 0.35f + Random.nextFloat() * 0.4f
            particles.add(
                NeonParticle(
                    x = x,
                    y = y,
                    vx = cos(ang) * spd,
                    vy = sin(ang) * spd - 60f,
                    life = life,
                    maxLife = life,
                    size = 3.5f + Random.nextFloat() * 4.5f,
                    color = color
                )
            )
        }
        if (particles.size > 260) {
            particles.subList(0, particles.size - 260).clear()
        }
    }

    private fun spawnCallout(text: String, x: Float, y: Float, color: Color) {
        callouts.add(FloatingCallout(text, x, y, vy = -55f, life = 1.15f, maxLife = 1.15f, color = color))
    }

    private fun updateParticlesAndCallouts(dt: Float) {
        val pIter = particles.iterator()
        while (pIter.hasNext()) {
            val p = pIter.next()
            p.life -= dt
            if (p.life <= 0f) {
                pIter.remove()
            } else {
                p.vy += 420f * dt
                p.x += p.vx * dt
                p.y += p.vy * dt
            }
        }
        val cIter = callouts.iterator()
        while (cIter.hasNext()) {
            val c = cIter.next()
            c.life -= dt
            if (c.life <= 0f) {
                cIter.remove()
            } else {
                c.y += c.vy * dt
            }
        }
    }

    fun snapshot(): HudSnapshot {
        val totalM = levelData?.lengthMeters ?: max(maxDistanceMeters + 100, 500)
        val frac = if (levelData != null) {
            ((bike.x - 120f) / (levelData.finishX - 120f)).coerceIn(0f, 1f)
        } else {
            ((maxDistanceMeters % 500) / 500f)
        }
        val remaining = if (mode == GameMode.TIME_TRIAL && levelData != null) {
            (levelData.timeTrialLimitSec - elapsedMs / 1000f).coerceAtLeast(0f)
        } else 0f

        val stars = if (bike.finished) {
            var s = 1
            if (flipsCount >= 2 || perfectLandingsCount >= 1) s++
            if (score >= 1800 + (levelData?.levelNumber ?: 1) * 40) s++
            s.coerceIn(1, 3)
        } else 0

        val stuntOk = stuntChallenge?.let { sc ->
            flipsCount >= sc.requiredFlips &&
                perfectLandingsCount >= sc.requiredPerfectLandings &&
                score >= sc.requiredScore
        } ?: false

        val canRespawn = mode == GameMode.CAREER && levelData != null && bike.crashed

        return HudSnapshot(
            distanceMeters = maxDistanceMeters,
            totalMeters = totalM,
            progressFraction = frac,
            score = score,
            coinsEarned = coinsEarned,
            diamondsEarned = diamondsEarned,
            flipsCount = flipsCount,
            perfectLandingsCount = perfectLandingsCount,
            comboMultiplier = comboMultiplier,
            speedKmh = (hypot(bike.vx, bike.vy) / unitsPerMeter * 3.6f * 1.7f).roundToInt().coerceAtMost(340),
            elapsedMs = elapsedMs,
            remainingTimeSec = remaining,
            crashed = bike.crashed,
            finished = bike.finished,
            starsEarned = stars,
            stuntCompleted = stuntOk,
            canRespawnCheckpoint = canRespawn
        )
    }

    private fun normalizeAngle(a: Float): Float {
        var r = a
        val twoPi = (2.0 * PI).toFloat()
        while (r > PI.toFloat()) r -= twoPi
        while (r < -PI.toFloat()) r += twoPi
        return r
    }

    fun getSimTime(): Float = simTimeSec
}
