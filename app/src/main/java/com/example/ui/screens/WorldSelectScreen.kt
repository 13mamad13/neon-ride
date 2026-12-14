package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.LevelProgress
import com.example.game.LevelGenerator
import com.example.model.GameMode
import com.example.model.WorldTheme
import com.example.ui.theme.CyberDeep
import com.example.ui.theme.CyberSurface
import com.example.ui.theme.CyberSurfaceVariant
import com.example.ui.theme.CyberVoid
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonGold
import com.example.ui.theme.NeonLime
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun WorldSelectScreen(
    levelsProgress: List<LevelProgress>,
    initialMode: GameMode = GameMode.CAREER,
    onLaunchLevel: (worldIndex: Int, levelInWorld: Int, mode: GameMode) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val totalStars = levelsProgress.sumOf { it.stars.toInt() }
    var selectedWorldIndex by remember { mutableIntStateOf(1) }
    var activeMode by remember(initialMode) {
        mutableIntStateOf(if (initialMode == GameMode.TIME_TRIAL) 1 else 0)
    }
    val launchMode = if (activeMode == 1) GameMode.TIME_TRIAL else GameMode.CAREER
    val activeWorld = WorldTheme.fromIndex(selectedWorldIndex)
    val worldUnlocked = totalStars >= activeWorld.starsToUnlock

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(activeWorld.skyTop, activeWorld.skyBottom)))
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
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("worlds_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = NeonCyan)
                    }
                    Spacer(Modifier.width(6.dp))
                    Text("WORLD & LEVEL SELECT", style = MaterialTheme.typography.headlineLarge, color = NeonCyan)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    ModePill(
                        label = "CAREER",
                        selected = activeMode == 0,
                        accent = NeonCyan,
                        onClick = { activeMode = 0 }
                    )
                    ModePill(
                        label = "TIME TRIAL",
                        selected = activeMode == 1,
                        accent = NeonGold,
                        onClick = { activeMode = 1 }
                    )
                    CurrencyChip(Icons.Default.Star, "$totalStars / 150", NeonGold, "worlds_stars")
                }
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth().weight(1f),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Left: 5 Worlds
                LazyColumn(
                    modifier = Modifier.weight(0.85f).fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(WorldTheme.entries) { world ->
                        val isSelected = world.index == selectedWorldIndex
                        val unlocked = totalStars >= world.starsToUnlock
                        val worldStars = levelsProgress
                            .filter { it.worldIndex.toInt() == world.index }
                            .sumOf { it.stars.toInt() }

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) CyberSurfaceVariant else CyberSurface.copy(alpha = 0.85f),
                            border = BorderStroke(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) world.trackPrimary else world.trackPrimary.copy(alpha = 0.35f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clickable { selectedWorldIndex = world.index }
                                .testTag("world_item_${world.index}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${world.index}. ${world.title.uppercase()}",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = world.trackPrimary
                                    )
                                    Text(
                                        text = world.subtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                }
                                if (!unlocked) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Lock, contentDescription = "Locked", tint = NeonGold, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("${world.starsToUnlock}", style = MaterialTheme.typography.labelSmall, color = NeonGold)
                                    }
                                } else {
                                    Text("$worldStars/30★", style = MaterialTheme.typography.labelMedium, color = NeonGold)
                                }
                            }
                        }
                    }
                }

                // Right: 10 Levels in Selected World
                Column(modifier = Modifier.weight(1.4f).fillMaxHeight()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${activeWorld.title.uppercase()} — 10 TRACKS",
                            style = MaterialTheme.typography.headlineMedium,
                            color = activeWorld.trackPrimary
                        )
                        if (!worldUnlocked) {
                            Text(
                                text = "Earn ${activeWorld.starsToUnlock} ★ to unlock",
                                style = MaterialTheme.typography.labelMedium,
                                color = NeonGold
                            )
                        }
                    }

                    val worldLevels = (1..10).toList()
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 8.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(worldLevels) { lvlInWorld ->
                            val lvlId = LevelGenerator.levelIdFor(selectedWorldIndex, lvlInWorld)
                            val prevId = if (lvlInWorld > 1) LevelGenerator.levelIdFor(selectedWorldIndex, lvlInWorld - 1) else null
                            val prog = levelsProgress.firstOrNull { it.levelId == lvlId }
                            val prevDone = prevId == null || levelsProgress.any { it.levelId == prevId && it.completed }
                            val levelPlayable = worldUnlocked && (lvlInWorld == 1 || prevDone || prog?.completed == true)
                            val globalNum = (selectedWorldIndex - 1) * 10 + lvlInWorld
                            val stars = (prog?.stars ?: 0L).toInt()

                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (levelPlayable) CyberSurface else CyberDeep.copy(alpha = 0.6f),
                                border = BorderStroke(
                                    1.2.dp,
                                    if (levelPlayable) activeWorld.trackPrimary.copy(alpha = 0.65f) else Color(0xFF283052)
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable(enabled = levelPlayable) {
                                        onLaunchLevel(selectedWorldIndex, lvlInWorld, launchMode)
                                    }
                                    .testTag("level_card_$lvlId")
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "LV $globalNum • ${LevelGenerator.levelTitle(selectedWorldIndex, lvlInWorld)}",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = if (levelPlayable) TextPrimary else TextSecondary
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                            for (s in 1..3) {
                                                Icon(
                                                    Icons.Default.Star,
                                                    contentDescription = null,
                                                    tint = if (s <= stars) NeonGold else Color(0xFF333D66),
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                            if (prog != null && prog.bestTimeMs > 0L) {
                                                Spacer(Modifier.width(6.dp))
                                                Text(
                                                    text = "${"%.1f".format(prog.bestTimeMs / 1000f)}s",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = NeonLime
                                                )
                                            }
                                        }
                                    }

                                    if (!levelPlayable) {
                                        Icon(Icons.Default.Lock, contentDescription = "Locked", tint = TextSecondary, modifier = Modifier.size(22.dp))
                                    } else {
                                        Icon(
                                            if (launchMode == GameMode.TIME_TRIAL) Icons.Default.Timer else Icons.Default.PlayArrow,
                                            contentDescription = "Play Level",
                                            tint = activeWorld.trackPrimary,
                                            modifier = Modifier.size(28.dp)
                                        )
                                    }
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
private fun ModePill(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) accent else CyberSurface,
        border = BorderStroke(1.dp, accent),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) CyberVoid else accent,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        )
    }
}
