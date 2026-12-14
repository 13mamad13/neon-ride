package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.BikeProgress
import com.example.data.PlayerProfile
import com.example.model.BikeCatalog
import com.example.model.MotorcycleSpec
import com.example.model.NeonSkin
import com.example.ui.components.drawNeonMotorcycle
import com.example.ui.theme.CyberDeep
import com.example.ui.theme.CyberSurface
import com.example.ui.theme.CyberSurfaceVariant
import com.example.ui.theme.CyberVoid
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonGold
import com.example.ui.theme.NeonLime
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.sin

@Composable
fun GarageScreen(
    profile: PlayerProfile,
    bikes: List<BikeProgress>,
    onUnlockOrEquip: (MotorcycleSpec, NeonSkin) -> Unit,
    onUpgradeStat: (BikeProgress, String, Int) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    var inspectedId by remember(profile.selectedBikeId) { mutableStateOf(profile.selectedBikeId) }
    val inspectedSpec = BikeCatalog.byId(inspectedId)
    val inspectedProg = bikes.firstOrNull { it.bikeId == inspectedId }
    val isUnlocked = inspectedProg?.unlocked == true || inspectedSpec.id == "bike_01"
    val isEquipped = profile.selectedBikeId == inspectedSpec.id

    var selectedSkin by remember(inspectedId, inspectedProg?.selectedSkin) {
        mutableStateOf(NeonSkin.fromId(inspectedProg?.selectedSkin ?: profile.selectedSkinId))
    }

    val infinite = rememberInfiniteTransition(label = "garageSpin")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 6.28318f,
        animationSpec = infiniteRepeatable(tween(3000, easing = LinearEasing), RepeatMode.Restart),
        label = "garagePhase"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(CyberVoid, CyberDeep)))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(16.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("garage_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = NeonCyan)
                    }
                    Spacer(Modifier.width(6.dp))
                    Text("GARAGE", style = MaterialTheme.typography.headlineLarge, color = NeonCyan)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CurrencyChip(Icons.Default.MonetizationOn, profile.coins.toString(), NeonGold, "garage_coins")
                    CurrencyChip(Icons.Default.Diamond, profile.diamonds.toString(), NeonCyan, "garage_diamonds")
                }
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth().weight(1f),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Left: 12-Bike Catalog List
                LazyColumn(
                    modifier = Modifier.weight(0.95f).fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 12.dp)
                ) {
                    items(BikeCatalog.bikes, key = { it.id }) { spec ->
                        val prog = bikes.firstOrNull { it.bikeId == spec.id }
                        val unlocked = prog?.unlocked == true || spec.id == "bike_01"
                        val equipped = profile.selectedBikeId == spec.id
                        val selected = inspectedId == spec.id

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) CyberSurfaceVariant else CyberSurface,
                            border = BorderStroke(
                                width = if (selected) 2.dp else 1.dp,
                                color = when {
                                    selected -> NeonCyan
                                    equipped -> NeonLime
                                    else -> Color(0xFF2B386B)
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clickable { inspectedId = spec.id }
                                .testTag("garage_bike_${spec.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(spec.name, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                                    Text(spec.className, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                }
                                when {
                                    equipped -> Surface(shape = RoundedCornerShape(8.dp), color = NeonLime.copy(alpha = 0.2f)) {
                                        Text("EQUIPPED", style = MaterialTheme.typography.labelSmall, color = NeonLime, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                                    }
                                    unlocked -> Text("OWNED", style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                                    spec.diamondCost > 0 -> Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Diamond, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("${spec.diamondCost}", style = MaterialTheme.typography.labelMedium, color = NeonCyan)
                                    }
                                    else -> Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.MonetizationOn, contentDescription = null, tint = NeonGold, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("${spec.coinCost}", style = MaterialTheme.typography.labelMedium, color = NeonGold)
                                    }
                                }
                            }
                        }
                    }
                }

                // Right: Live Preview + Skins + Stat Upgrades + Action
                Card(
                    modifier = Modifier.weight(1.35f).fillMaxHeight(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = CyberSurface),
                    border = BorderStroke(1.5.dp, selectedSkin.primary.copy(alpha = 0.5f))
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(14.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Top Preview + Skin Picker
                        Row(
                            modifier = Modifier.fillMaxWidth().weight(0.9f),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    drawLine(
                                        selectedSkin.primary.copy(alpha = 0.4f),
                                        Offset(16f, size.height * 0.8f),
                                        Offset(size.width - 16f, size.height * 0.8f),
                                        2.5f
                                    )
                                    drawNeonMotorcycle(
                                        center = Offset(size.width * 0.5f, size.height * 0.52f + sin(phase) * 4f),
                                        angleRad = -0.1f,
                                        wheelRotRad = phase * 5f,
                                        chassisStyle = inspectedSpec.chassisStyle,
                                        skin = selectedSkin,
                                        scale = 2.0f,
                                        boostActive = true
                                    )
                                }
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(inspectedSpec.name.uppercase(), style = MaterialTheme.typography.headlineMedium, color = selectedSkin.primary)
                                Text("Weight: ${"%.2f".format(inspectedSpec.weight)}t  •  Jump: ${(inspectedSpec.jumpPerformance * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                Spacer(Modifier.height(8.dp))
                                Text("NEON SKIN", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                Spacer(Modifier.height(4.dp))
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(NeonSkin.entries) { skin ->
                                        val isSkinSelected = selectedSkin == skin
                                        Box(
                                            modifier = Modifier
                                                .size(32.dp)
                                                .clip(CircleShape)
                                                .background(skin.primary)
                                                .clickable { selectedSkin = skin }
                                                .testTag("skin_${skin.id}"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (isSkinSelected) {
                                                Icon(Icons.Default.Check, contentDescription = skin.label, tint = CyberVoid, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Stat Upgrade Bars
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            val spdLv = (inspectedProg?.speedLevel ?: 0L).toInt()
                            val accLv = (inspectedProg?.accelLevel ?: 0L).toInt()
                            val rotLv = (inspectedProg?.rotationLevel ?: 0L).toInt()
                            val stbLv = (inspectedProg?.stabilityLevel ?: 0L).toInt()

                            StatUpgradeRow("MAX SPEED", inspectedSpec.maxSpeed, spdLv, isUnlocked, NeonCyan) {
                                inspectedProg?.let { onUpgradeStat(it, "speedLevel", 150 + spdLv * 120) }
                            }
                            StatUpgradeRow("ACCELERATION", inspectedSpec.acceleration, accLv, isUnlocked, NeonMagenta) {
                                inspectedProg?.let { onUpgradeStat(it, "accelLevel", 150 + accLv * 120) }
                            }
                            StatUpgradeRow("ROTATION", inspectedSpec.rotationSpeed, rotLv, isUnlocked, NeonGold) {
                                inspectedProg?.let { onUpgradeStat(it, "rotationLevel", 150 + rotLv * 120) }
                            }
                            StatUpgradeRow("STABILITY", inspectedSpec.stability, stbLv, isUnlocked, NeonLime) {
                                inspectedProg?.let { onUpgradeStat(it, "stabilityLevel", 150 + stbLv * 120) }
                            }
                        }

                        Spacer(Modifier.height(8.dp))

                        // Unlock / Equip CTA
                        Button(
                            onClick = { onUnlockOrEquip(inspectedSpec, selectedSkin) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isUnlocked) NeonCyan else NeonGold,
                                contentColor = CyberVoid
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("garage_action_button")
                        ) {
                            when {
                                !isUnlocked -> {
                                    Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    val price = if (inspectedSpec.diamondCost > 0) "${inspectedSpec.diamondCost} DIAMONDS" else "${inspectedSpec.coinCost} COINS"
                                    Text("UNLOCK FOR $price", style = MaterialTheme.typography.labelLarge)
                                }
                                isEquipped && profile.selectedSkinId == selectedSkin.id -> {
                                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("EQUIPPED", style = MaterialTheme.typography.labelLarge)
                                }
                                else -> {
                                    Text("EQUIP MOTORCYCLE & SKIN", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatUpgradeRow(
    label: String,
    baseStat: Float,
    level: Int,
    unlocked: Boolean,
    accent: Color,
    onUpgrade: () -> Unit
) {
    val cost = 150 + level * 120
    val progress = (baseStat * 0.75f + level * 0.05f).coerceIn(0.1f, 1f)
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary, modifier = Modifier.width(108.dp))
        LinearProgressIndicator(
            progress = { progress },
            color = accent,
            trackColor = CyberVoid,
            modifier = Modifier.weight(1f).height(8.dp).clip(RoundedCornerShape(4.dp))
        )
        Text("Lv.$level/5", style = MaterialTheme.typography.labelSmall, color = TextPrimary, modifier = Modifier.width(48.dp))
        if (unlocked && level < 5) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = accent.copy(alpha = 0.2f),
                border = BorderStroke(1.dp, accent),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clickable(onClick = onUpgrade)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Upgrade $label", tint = accent, modifier = Modifier.size(14.dp))
                    Text("$cost", style = MaterialTheme.typography.labelSmall, color = accent)
                }
            }
        } else {
            Spacer(Modifier.width(56.dp))
        }
    }
}
