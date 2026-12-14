package com.example.game

import com.example.model.WorldTheme

enum class SurfaceType {
    NORMAL,
    BOOST,
    ICE,
    BRIDGE,
    FINISH
}

data class TrackSegment(
    val x1: Float,
    val y1: Float,
    val x2: Float,
    val y2: Float,
    val surfaceType: SurfaceType = SurfaceType.NORMAL
) {
    val dx: Float get() = x2 - x1
    val dy: Float get() = y2 - y1
    val lengthSq: Float get() = dx * dx + dy * dy
}

data class LoopDeLoop(
    val id: String,
    val centerX: Float,
    val centerY: Float,
    val radius: Float
) {
    val entryX: Float get() = centerX - radius * 0.2f
    val bottomY: Float get() = centerY + radius
}

data class MovingPlatform(
    val id: String,
    val baseX: Float,
    val baseY: Float,
    val width: Float,
    val ampX: Float,
    val ampY: Float,
    val periodSec: Float,
    val phaseRad: Float = 0f
) {
    fun currentSegment(timeSec: Float): TrackSegment {
        val omega = (2.0 * Math.PI / periodSec).toFloat()
        val s = kotlin.math.sin(omega * timeSec + phaseRad)
        val cx = baseX + ampX * s
        val cy = baseY + ampY * s
        return TrackSegment(cx - width * 0.5f, cy, cx + width * 0.5f, cy, SurfaceType.BRIDGE)
    }
}

data class RotatingHazard(
    val id: String,
    val centerX: Float,
    val centerY: Float,
    val radius: Float,
    val angularSpeedRad: Float,
    val bladeCount: Int = 3
)

enum class CollectibleKind {
    COIN,
    DIAMOND
}

data class CollectibleItem(
    val id: String,
    val x: Float,
    val y: Float,
    val kind: CollectibleKind,
    var collected: Boolean = false
)

data class CheckpointGate(
    val id: String,
    val x: Float,
    val y: Float,
    var activated: Boolean = false
)

data class LevelData(
    val levelId: String,
    val world: WorldTheme,
    val levelNumber: Int,
    val levelInWorld: Int,
    val title: String,
    val lengthMeters: Int,
    val timeTrialLimitSec: Int,
    val finishX: Float,
    val startX: Float,
    val startY: Float,
    val deathFloorY: Float,
    val segments: List<TrackSegment>,
    val loops: List<LoopDeLoop>,
    val movingPlatforms: List<MovingPlatform>,
    val hazards: List<RotatingHazard>,
    val collectibles: List<CollectibleItem>,
    val checkpoints: List<CheckpointGate>
)
