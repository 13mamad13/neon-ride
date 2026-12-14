package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.audio.NeonAudioEngine
import com.example.data.BikeProgress
import com.example.data.PlayerProfile
import com.example.game.CollectibleKind
import com.example.game.GameEvent
import com.example.game.HudSnapshot
import com.example.game.LevelGenerator
import com.example.game.RiderPhysicsEngine
import com.example.game.SurfaceType
import com.example.model.BikeCatalog
import com.example.model.ControlLayout
import com.example.model.GameMode
import com.example.model.NeonSkin
import com.example.model.StuntChallengeSpec
import com.example.model.WorldTheme
import com.example.ui.components.drawNeonMotorcycle
import com.example.ui.theme.CyberSurface
import com.example.ui.theme.CyberVoid
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonGold
import com.example.ui.theme.NeonLime
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun GameCanvasScreen(
    mode: GameMode,
    world: WorldTheme,
    worldIndex: Int,
    levelInWorld: Int,
    stuntChallenge: StuntChallengeSpec?,
    profile: PlayerProfile,
    bikes: List<BikeProgress>,
    audioEngine: NeonAudioEngine,
    onRunCompleted: (
        coinsEarned: Int,
        diamondsEarned: Int,
        flips: Int,
        perfects: Int,
        distanceMeters: Int,
        crashed: Boolean,
        isEndless: Boolean,
        endlessScore: Int,
        levelId: String?,
        worldIdx: Int,
        levelNum: Int,
        completedLevel: Boolean,
        stars: Int,
        elapsedMs: Long,
        runScore: Int
    ) -> Unit,
    onNextLevel: (nextWorld: Int, nextLevelInWorld: Int) -> Unit,
    onExitToMenu: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val controlLayout = ControlLayout.fromRaw(profile.controlLayout)
    val bikeSpec = BikeCatalog.byId(profile.selectedBikeId)
    val bikeProg = bikes.firstOrNull { it.bikeId == bikeSpec.id }
    val skin = NeonSkin.fromId(profile.selectedSkinId)

    var runInstance by remember { mutableIntStateOf(0) }
    var isPaused by remember { mutableStateOf(false) }
    var resultSavedForRun by remember { mutableStateOf(false) }

    val levelData = remember(mode, worldIndex, levelInWorld, runInstance) {
        if (mode == GameMode.ENDLESS) null else LevelGenerator.generateLevel(worldIndex, levelInWorld)
    }

    val engine = remember(mode, world, worldIndex, levelInWorld, runInstance, bikeSpec.id, skin.id) {
        RiderPhysicsEngine(
            mode = mode,
            world = world,
            bikeSpec = bikeSpec,
            bikeProgress = bikeProg,
            skin = skin,
            levelData = levelData,
            stuntChallenge = stuntChallenge,
            onEvent = { ev ->
                audioEngine.playEvent(ev)
                when (ev) {
                    GameEvent.FLIP, GameEvent.LAND_PERFECT -> haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    GameEvent.CRASH -> haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    else -> Unit
                }
            }
        )
    }

    var hud by remember { mutableStateOf(engine.snapshot()) }
    var frameTick by remember { mutableLongStateOf(0L) }

    // Touch input states
    var leftZoneHeld by remember { mutableStateOf(false) }
    var rightZoneHeld by remember { mutableStateOf(false) }
    var btnGas by remember { mutableStateOf(false) }
    var btnBrake by remember { mutableStateOf(false) }
    var btnBackflip by remember { mutableStateOf(false) }
    var btnFrontflip by remember { mutableStateOf(false) }

    BackHandler {
        if (!hud.crashed && !hud.finished) {
            isPaused = !isPaused
        } else {
            onExitToMenu()
        }
    }

    DisposableEffect(world) {
        audioEngine.setWorldMusic(world)
        audioEngine.isPlayingRun = true
        onDispose {
            audioEngine.isPlayingRun = false
            audioEngine.setWorldMusic(null)
            audioEngine.setEngineState(0f, false)
        }
    }

    // 60 FPS Game Loop
    LaunchedEffect(engine, isPaused, controlLayout) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { nanos ->
                if (lastNanos == 0L) lastNanos = nanos
                val dt = ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastNanos = nanos

                if (!isPaused) {
                    val throttle: Boolean
                    val brake: Boolean
                    val rotBack: Boolean
                    val rotFront: Boolean

                    when (controlLayout) {
                        ControlLayout.SPLIT -> {
                            throttle = rightZoneHeld
                            brake = leftZoneHeld
                            rotBack = rightZoneHeld
                            rotFront = leftZoneHeld
                        }
                        ControlLayout.INVERTED -> {
                            throttle = leftZoneHeld
                            brake = rightZoneHeld
                            rotBack = leftZoneHeld
                            rotFront = rightZoneHeld
                        }
                        ControlLayout.BUTTONS -> {
                            throttle = btnGas
                            brake = btnBrake
                            rotBack = btnBackflip
                            rotFront = btnFrontflip
                        }
                    }

                    engine.step(
                        dtRaw = dt,
                        throttleInput = throttle,
                        brakeInput = brake,
                        rotateLeftInput = rotBack,
                        rotateRightInput = rotFront
                    )

                    val speedNorm = hypot(engine.bike.vx, engine.bike.vy) / 750f
                    audioEngine.isPlayingRun = !engine.bike.crashed && !engine.bike.finished
                    audioEngine.setEngineState(speedNorm, throttle)

                    val snap = engine.snapshot()
                    hud = snap
                    frameTick++

                    // Save run once upon finishing or non-checkpoint-continuable crash (or Endless crash)
                    if (!resultSavedForRun && (snap.finished || (snap.crashed && mode != GameMode.CAREER))) {
                        resultSavedForRun = true
                        val bonusCoins = if (snap.finished && stuntChallenge != null && snap.stuntCompleted) stuntChallenge.coinReward else 0
                        val bonusDiamonds = if (snap.finished && stuntChallenge != null && snap.stuntCompleted) stuntChallenge.diamondReward else 0
                        onRunCompleted(
                            snap.coinsEarned + bonusCoins,
                            snap.diamondsEarned + bonusDiamonds,
                            snap.flipsCount,
                            snap.perfectLandingsCount,
                            snap.distanceMeters,
                            snap.crashed,
                            mode == GameMode.ENDLESS,
                            snap.score,
                            levelData?.levelId,
                            worldIndex,
                            levelData?.levelNumber ?: 1,
                            snap.finished,
                            snap.starsEarned,
                            snap.elapsedMs,
                            snap.score
                        )
                    }
                } else {
                    audioEngine.isPlayingRun = false
                }
            }
        }
    }

    val textPaint = remember {
        android.graphics.Paint().apply {
            textSize = 34f
            isFakeBoldText = true
            textAlign = android.graphics.Paint.Align.CENTER
            isAntiAlias = true
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(world.skyTop)
    ) {
        // 1. Live 60 FPS Game Canvas + Multi-touch Split Controls
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (controlLayout != ControlLayout.BUTTONS) {
                        Modifier.pointerInput(controlLayout) {
                            awaitEachGesture {
                                awaitPointerEvent(PointerEventPass.Main)
                                do {
                                    val event = awaitPointerEvent(PointerEventPass.Main)
                                    var l = false
                                    var r = false
                                    for (change in event.changes) {
                                        if (change.pressed) {
                                            if (change.position.x < size.width * 0.5f) l = true else r = true
                                        }
                                    }
                                    leftZoneHeld = l
                                    rightZoneHeld = r
                                } while (event.changes.any { it.pressed })
                                leftZoneHeld = false
                                rightZoneHeld = false
                            }
                        }
                    } else {
                        Modifier
                    }
                )
        ) {
            // Read frameTick to bind draw pass to 60fps loop
            val tick = frameTick
            val w = size.width
            val h = size.height
            val simT = engine.getSimTime()

            // Sky gradient
            drawRect(
                brush = Brush.verticalGradient(listOf(world.skyTop, world.skyBottom)),
                size = size
            )

            // Multi-layer Parallax Backdrop per World
            drawWorldParallax(world, engine.camX, engine.camY, w, h, simT, tick)

            // Camera Transform + Screen Shake
            val shakeX = if (engine.shakeIntensity > 0.2f) (Random.nextFloat() - 0.5f) * engine.shakeIntensity * 2f else 0f
            val shakeY = if (engine.shakeIntensity > 0.2f) (Random.nextFloat() - 0.5f) * engine.shakeIntensity * 2f else 0f
            val baseScale = (h / 560f).coerceIn(0.75f, 1.45f) * engine.camZoom

            withTransform({
                translate(left = w * 0.36f + shakeX, top = h * 0.56f + shakeY)
                scale(scaleX = baseScale, scaleY = baseScale, pivot = Offset.Zero)
                translate(left = -engine.camX, top = -engine.camY)
            }) {
                val viewLeft = engine.camX - w / baseScale
                val viewRight = engine.camX + w / baseScale

                // Loops
                for (loop in engine.activeLoops()) {
                    if (loop.centerX + loop.radius < viewLeft || loop.centerX - loop.radius > viewRight) continue
                    drawCircle(
                        color = world.trackSecondary.copy(alpha = 0.22f),
                        radius = loop.radius,
                        center = Offset(loop.centerX, loop.centerY),
                        style = Stroke(width = 16f)
                    )
                    drawCircle(
                        color = world.trackSecondary,
                        radius = loop.radius,
                        center = Offset(loop.centerX, loop.centerY),
                        style = Stroke(width = 5f)
                    )
                }

                // Track Segments
                for (seg in engine.activeSegments()) {
                    if (seg.x2 < viewLeft - 60f || seg.x1 > viewRight + 60f) continue
                    drawTrackSegment(seg.x1, seg.y1, seg.x2, seg.y2, seg.surfaceType, world, simT)
                }

                // Moving Platforms
                for (mp in engine.activeMovingPlatforms()) {
                    val seg = mp.currentSegment(simT)
                    drawTrackSegment(seg.x1, seg.y1, seg.x2, seg.y2, SurfaceType.BRIDGE, world, simT)
                }

                // Checkpoints
                for (cp in engine.activeCheckpoints()) {
                    if (cp.x < viewLeft || cp.x > viewRight) continue
                    val col = if (cp.activated) NeonLime else NeonCyan.copy(alpha = 0.7f)
                    drawLine(col.copy(alpha = 0.35f), Offset(cp.x, cp.y), Offset(cp.x, cp.y - 110f), strokeWidth = 10f, cap = StrokeCap.Round)
                    drawLine(col, Offset(cp.x, cp.y), Offset(cp.x, cp.y - 110f), strokeWidth = 4f, cap = StrokeCap.Round)
                    drawCircle(col, radius = 9f, center = Offset(cp.x, cp.y - 114f))
                }

                // Finish Line Gate
                if (levelData != null) {
                    val fx = levelData.finishX
                    val fy = levelData.segments.lastOrNull()?.y1 ?: 0f
                    if (fx in viewLeft..viewRight) {
                        drawLine(NeonLime.copy(alpha = 0.4f), Offset(fx, fy), Offset(fx, fy - 150f), strokeWidth = 14f)
                        drawLine(NeonLime, Offset(fx, fy), Offset(fx, fy - 150f), strokeWidth = 5f)
                        drawRect(NeonLime, topLeft = Offset(fx, fy - 150f), size = Size(48f, 32f))
                    }
                }

                // Rotating Laser/Saw Hazards
                for (haz in engine.activeHazards()) {
                    if (haz.centerX + haz.radius < viewLeft || haz.centerX - haz.radius > viewRight) continue
                    val rot = simT * haz.angularSpeedRad
                    drawCircle(world.hazardColor.copy(alpha = 0.25f), radius = haz.radius, center = Offset(haz.centerX, haz.centerY))
                    for (b in 0 until haz.bladeCount) {
                        val ang = rot + b * (2f * PI.toFloat() / haz.bladeCount)
                        val ex = haz.centerX + cos(ang) * haz.radius
                        val ey = haz.centerY + sin(ang) * haz.radius
                        drawLine(world.hazardColor, Offset(haz.centerX, haz.centerY), Offset(ex, ey), strokeWidth = 7f, cap = StrokeCap.Round)
                        drawLine(Color.White, Offset(haz.centerX, haz.centerY), Offset(ex, ey), strokeWidth = 2.5f, cap = StrokeCap.Round)
                    }
                    drawCircle(Color.White, radius = 7f, center = Offset(haz.centerX, haz.centerY))
                }

                // Coins & Diamonds
                for (item in engine.activeCollectibles()) {
                    if (item.collected || item.x < viewLeft || item.x > viewRight) continue
                    val bob = sin(simT * 4.5f + item.x * 0.02f) * 5f
                    val center = Offset(item.x, item.y + bob)
                    if (item.kind == CollectibleKind.DIAMOND) {
                        val dPath = Path().apply {
                            moveTo(center.x, center.y - 14f)
                            lineTo(center.x + 12f, center.y)
                            lineTo(center.x, center.y + 14f)
                            lineTo(center.x - 12f, center.y)
                            close()
                        }
                        drawPath(dPath, NeonCyan.copy(alpha = 0.35f), style = Stroke(width = 6f))
                        drawPath(dPath, NeonCyan)
                        drawPath(dPath, Color.White, style = Stroke(width = 2f))
                    } else {
                        drawCircle(NeonGold.copy(alpha = 0.3f), radius = 14f, center = center)
                        drawCircle(NeonGold, radius = 9.5f, center = center)
                        drawCircle(Color.White, radius = 4f, center = center)
                    }
                }

                // Neon Particles
                for (p in engine.particles) {
                    val alpha = (p.life / p.maxLife).coerceIn(0f, 1f)
                    drawCircle(
                        color = p.color.copy(alpha = alpha),
                        radius = p.size * alpha,
                        center = Offset(p.x, p.y)
                    )
                }

                // Motorcycle (hidden if crashed explosion)
                if (!engine.bike.crashed) {
                    drawNeonMotorcycle(
                        center = Offset(engine.bike.x, engine.bike.y),
                        angleRad = engine.bike.angleRad,
                        wheelRotRad = engine.bike.wheelRotRad,
                        chassisStyle = bikeSpec.chassisStyle,
                        skin = skin,
                        scale = 1.0f,
                        boostActive = engine.bike.boostTimerSec > 0f
                    )
                }

                // Floating Stunt Callouts
                for (c in engine.callouts) {
                    val alpha = (c.life / c.maxLife).coerceIn(0f, 1f)
                    textPaint.color = android.graphics.Color.argb(
                        (alpha * 255).toInt(),
                        (c.color.red * 255).toInt(),
                        (c.color.green * 255).toInt(),
                        (c.color.blue * 255).toInt()
                    )
                    drawContext.canvas.nativeCanvas.drawText(c.text, c.x, c.y, textPaint)
                }
            }
        }

        // 2. Gameplay HUD (Safe area padded)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top HUD Bar
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Left: Distance + Speed + Mode Info
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        HudBadge(
                            label = if (mode == GameMode.ENDLESS) "${hud.distanceMeters}m" else "${hud.distanceMeters}/${hud.totalMeters}m",
                            subLabel = "${hud.speedKmh} KM/H",
                            accent = world.trackPrimary
                        )
                        if (mode == GameMode.TIME_TRIAL) {
                            HudBadge(
                                label = "${"%.1f".format(hud.remainingTimeSec)}s",
                                subLabel = "TIME LEFT",
                                accent = if (hud.remainingTimeSec < 7f) NeonCrimson else NeonGold
                            )
                        }
                        if (stuntChallenge != null) {
                            HudBadge(
                                label = "FLIPS ${hud.flipsCount}/${stuntChallenge.requiredFlips}",
                                subLabel = "PERF ${hud.perfectLandingsCount}/${stuntChallenge.requiredPerfectLandings}",
                                accent = NeonLime
                            )
                        }
                    }

                    // Center: Score & Combo
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${hud.score}",
                            style = MaterialTheme.typography.headlineLarge,
                            color = TextPrimary
                        )
                        if (hud.comboMultiplier > 1) {
                            Text(
                                text = "COMBO x${hud.comboMultiplier}",
                                style = MaterialTheme.typography.labelMedium,
                                color = NeonMagenta
                            )
                        }
                    }

                    // Right: Coins, Diamonds, Pause
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        CurrencyChip(Icons.Default.MonetizationOn, "+${hud.coinsEarned}", NeonGold, "hud_coins")
                        CurrencyChip(Icons.Default.Diamond, "+${hud.diamondsEarned}", NeonCyan, "hud_diamonds")
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = CyberSurface.copy(alpha = 0.85f),
                            border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.6f))
                        ) {
                            IconButton(
                                onClick = { isPaused = true },
                                modifier = Modifier.minimumInteractiveComponentSize().testTag("hud_pause_button")
                            ) {
                                Icon(Icons.Default.Pause, contentDescription = "Pause", tint = NeonCyan)
                            }
                        }
                    }
                }

                // Level Progress Bar
                if (mode != GameMode.ENDLESS) {
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { hud.progressFraction },
                        color = world.trackPrimary,
                        trackColor = CyberSurface.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp))
                    )
                }
            }

            // Bottom Control Hints or Dedicated Button Pads
            if (controlLayout == ControlLayout.BUTTONS) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        TouchPadButton("BRAKE", NeonCrimson, { btnBrake = it }, "pad_brake")
                        TouchPadButton("FRONT\nFLIP", NeonMagenta, { btnFrontflip = it }, "pad_frontflip")
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        TouchPadButton("BACK\nFLIP", NeonCyan, { btnBackflip = it }, "pad_backflip")
                        TouchPadButton("GAS", NeonLime, { btnGas = it }, "pad_gas")
                    }
                }
            } else if (hud.elapsedMs < 3500L && !hud.crashed && !hud.finished) {
                val leftLabel = if (controlLayout == ControlLayout.SPLIT) "HOLD LEFT: BRAKE / FRONTFLIP" else "HOLD LEFT: GAS / BACKFLIP"
                val rightLabel = if (controlLayout == ControlLayout.SPLIT) "HOLD RIGHT: GAS / BACKFLIP" else "HOLD RIGHT: BRAKE / FRONTFLIP"
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(leftLabel, style = MaterialTheme.typography.labelSmall, color = TextSecondary.copy(alpha = 0.8f))
                    Text(rightLabel, style = MaterialTheme.typography.labelSmall, color = TextSecondary.copy(alpha = 0.8f))
                }
            }
        }

        // 3. Pause / Crash / Finish Overlays
        if (isPaused || hud.crashed || hud.finished) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(CyberVoid.copy(alpha = 0.72f))
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    modifier = Modifier.widthIn(max = 460.dp),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = CyberSurface),
                    border = BorderStroke(
                        2.dp,
                        when {
                            hud.finished -> NeonLime
                            hud.crashed -> NeonCrimson
                            else -> NeonCyan
                        }
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        when {
                            hud.finished -> {
                                Text("TRACK COMPLETE!", style = MaterialTheme.typography.headlineLarge, color = NeonLime)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    for (s in 1..3) {
                                        Icon(
                                            Icons.Default.Star,
                                            contentDescription = null,
                                            tint = if (s <= hud.starsEarned) NeonGold else Color(0xFF2D3860),
                                            modifier = Modifier.size(34.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "Score: ${hud.score} • Flips: ${hud.flipsCount} • Perfects: ${hud.perfectLandingsCount}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextPrimary
                                )
                                if (stuntChallenge != null) {
                                    Text(
                                        text = if (hud.stuntCompleted) "STUNT CHALLENGE CLEARED! (+${stuntChallenge.diamondReward}♦)" else "STUNT TARGET MISSED — RETRY!",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (hud.stuntCompleted) NeonCyan else NeonGold
                                    )
                                }
                            }
                            hud.crashed -> {
                                Text("WIPEOUT!", style = MaterialTheme.typography.headlineLarge, color = NeonCrimson)
                                Text(
                                    text = "Distance: ${hud.distanceMeters}m • Score: ${hud.score} • Flips: ${hud.flipsCount}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextPrimary
                                )
                            }
                            else -> {
                                Text("PAUSED", style = MaterialTheme.typography.headlineLarge, color = NeonCyan)
                                Text(
                                    text = "${world.title} • ${levelData?.title ?: "Endless Mode"}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (isPaused && !hud.crashed && !hud.finished) {
                                Button(
                                    onClick = { isPaused = false },
                                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = CyberVoid),
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("overlay_resume_button")
                                ) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                                    Spacer(Modifier.width(4.dp))
                                    Text("RESUME", style = MaterialTheme.typography.labelMedium)
                                }
                            } else if (hud.crashed && hud.canRespawnCheckpoint) {
                                Button(
                                    onClick = {
                                        engine.resetRun(fullReset = false)
                                        hud = engine.snapshot()
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = NeonLime, contentColor = CyberVoid),
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("overlay_checkpoint_button")
                                ) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                                    Spacer(Modifier.width(4.dp))
                                    Text("CHECKPOINT", style = MaterialTheme.typography.labelMedium)
                                }
                            } else if (hud.finished && mode == GameMode.CAREER && (worldIndex < 5 || levelInWorld < 10)) {
                                val nextWorld = if (levelInWorld < 10) worldIndex else worldIndex + 1
                                val nextLvl = if (levelInWorld < 10) levelInWorld + 1 else 1
                                Button(
                                    onClick = {
                                        resultSavedForRun = false
                                        onNextLevel(nextWorld, nextLvl)
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = NeonLime, contentColor = CyberVoid),
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("overlay_next_button")
                                ) {
                                    Icon(Icons.Default.FastForward, contentDescription = null)
                                    Spacer(Modifier.width(4.dp))
                                    Text("NEXT", style = MaterialTheme.typography.labelMedium)
                                }
                            }

                            Button(
                                onClick = {
                                    isPaused = false
                                    resultSavedForRun = false
                                    runInstance++
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = NeonMagenta, contentColor = TextPrimary),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("overlay_restart_button")
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text("RESTART", style = MaterialTheme.typography.labelMedium)
                            }

                            OutlinedButton(
                                onClick = {
                                    if (!resultSavedForRun && hud.crashed && mode == GameMode.CAREER && hud.distanceMeters > 10) {
                                        resultSavedForRun = true
                                        onRunCompleted(
                                            hud.coinsEarned, hud.diamondsEarned, hud.flipsCount,
                                            hud.perfectLandingsCount, hud.distanceMeters, true, false,
                                            hud.score, levelData?.levelId, worldIndex, levelData?.levelNumber ?: 1,
                                            false, 0, hud.elapsedMs, hud.score
                                        )
                                    }
                                    onExitToMenu()
                                },
                                border = BorderStroke(1.dp, NeonCyan),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("overlay_menu_button")
                            ) {
                                Icon(Icons.Default.Home, contentDescription = null, tint = NeonCyan)
                                Spacer(Modifier.width(4.dp))
                                Text("MENU", style = MaterialTheme.typography.labelMedium, color = NeonCyan)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HudBadge(label: String, subLabel: String, accent: Color) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = CyberSurface.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f))
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
            Text(label, style = MaterialTheme.typography.labelLarge, color = accent)
            Text(subLabel, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        }
    }
}

@Composable
private fun TouchPadButton(
    label: String,
    accent: Color,
    onPressedChange: (Boolean) -> Unit,
    tag: String
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = accent.copy(alpha = 0.16f),
        border = BorderStroke(1.5.dp, accent.copy(alpha = 0.7f)),
        modifier = Modifier
            .size(width = 86.dp, height = 66.dp)
            .pointerInput(tag) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    onPressedChange(true)
                    do {
                        val event = awaitPointerEvent()
                    } while (event.changes.any { it.pressed })
                    onPressedChange(false)
                }
            }
            .testTag(tag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = accent)
        }
    }
}

private fun DrawScope.drawTrackSegment(
    x1: Float,
    y1: Float,
    x2: Float,
    y2: Float,
    type: SurfaceType,
    world: WorldTheme,
    simTime: Float
) {
    val start = Offset(x1, y1)
    val end = Offset(x2, y2)
    val lineColor = when (type) {
        SurfaceType.NORMAL -> world.trackPrimary
        SurfaceType.BOOST -> NeonGold
        SurfaceType.ICE -> Color(0xFFB8FFFF)
        SurfaceType.BRIDGE -> world.trackSecondary
        SurfaceType.FINISH -> NeonLime
    }

    // Track structural under-beam
    if (type != SurfaceType.BRIDGE) {
        drawLine(
            color = world.gridColor.copy(alpha = 0.45f),
            start = Offset(x1, y1 + 8f),
            end = Offset(x2, y2 + 8f),
            strokeWidth = 14f,
            cap = StrokeCap.Round
        )
    }

    // Outer neon glow
    drawLine(
        color = lineColor.copy(alpha = 0.35f),
        start = start,
        end = end,
        strokeWidth = 12f,
        cap = StrokeCap.Round
    )
    // Core bright laser line
    drawLine(
        color = lineColor,
        start = start,
        end = end,
        strokeWidth = 4.5f,
        cap = StrokeCap.Round
    )
    // White specular core
    drawLine(
        color = Color.White.copy(alpha = if (type == SurfaceType.BOOST) 0.95f else 0.7f),
        start = start,
        end = end,
        strokeWidth = 1.6f,
        cap = StrokeCap.Round
    )

    if (type == SurfaceType.BOOST) {
        val pulse = ((simTime * 3f) % 1f)
        val bx = x1 + (x2 - x1) * pulse
        val by = y1 + (y2 - y1) * pulse - 12f
        drawCircle(NeonGold, radius = 5f, center = Offset(bx, by))
    }
}

private fun DrawScope.drawWorldParallax(
    world: WorldTheme,
    camX: Float,
    camY: Float,
    w: Float,
    h: Float,
    simTime: Float,
    tick: Long
) {
    // Sun / Core Orb
    val sunX = w * 0.72f - (camX * 0.015f) % 160f
    val sunY = h * 0.28f
    drawCircle(
        brush = Brush.verticalGradient(listOf(world.trackSecondary.copy(alpha = 0.45f), world.trackPrimary.copy(alpha = 0.08f))),
        radius = h * 0.22f,
        center = Offset(sunX, sunY)
    )

    // Distant Parallax Silhouettes
    val p1Offset = -(camX * 0.14f) % 240f
    val baseLine = h * 0.76f
    for (i in -1..(w / 240f).toInt() + 2) {
        val bx = i * 240f + p1Offset
        val pillarH = when (world) {
            WorldTheme.NEON_CITY -> 110f + ((i * 53).and(127))
            WorldTheme.DESERT_HIGHWAY -> 55f + ((i * 37).and(63))
            WorldTheme.FROZEN_MOUNTAINS -> 130f + ((i * 61).and(95))
            WorldTheme.INDUSTRIAL_ZONE -> 95f + ((i * 47).and(95))
            WorldTheme.CYBER_SPACE -> 80f + ((i * 71).and(111))
        }
        if (world == WorldTheme.FROZEN_MOUNTAINS) {
            val peak = Path().apply {
                moveTo(bx, h)
                lineTo(bx + 120f, baseLine - pillarH)
                lineTo(bx + 240f, h)
                close()
            }
            drawPath(peak, world.gridColor.copy(alpha = 0.35f))
            drawPath(peak, world.trackPrimary.copy(alpha = 0.25f), style = Stroke(width = 2f))
        } else {
            drawRect(
                color = world.gridColor.copy(alpha = 0.32f),
                topLeft = Offset(bx + 18f, baseLine - pillarH),
                size = Size(165f, h - (baseLine - pillarH))
            )
            drawLine(
                color = world.trackPrimary.copy(alpha = 0.22f),
                start = Offset(bx + 18f, baseLine - pillarH),
                end = Offset(bx + 183f, baseLine - pillarH),
                strokeWidth = 2f
            )
        }
    }

    // Star / Cyber Space / Snow motes
    val moteCount = 18
    for (m in 0 until moteCount) {
        val mx = ((m * 193f - camX * 0.32f + simTime * 24f) % w + w) % w
        val my = ((m * 97f + simTime * (if (world == WorldTheme.FROZEN_MOUNTAINS) 42f else 6f)) % (h * 0.72f))
        drawCircle(
            color = world.particleAccent.copy(alpha = 0.38f),
            radius = if (world == WorldTheme.FROZEN_MOUNTAINS) 3.2f else 2f,
            center = Offset(mx, my)
        )
    }
    // Suppress unused warning on tick
    if (tick < 0) drawCircle(Color.Transparent, 0f)
}
