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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AllInclusive
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Timer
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.AchievementProgress
import com.example.data.LevelProgress
import com.example.data.PlayerProfile
import com.example.model.AchievementCatalog
import com.example.model.ControlLayout
import com.example.model.DailyRewardCatalog
import com.example.model.GameMode
import com.example.model.StuntChallengeCatalog
import com.example.model.StuntChallengeSpec
import com.example.model.WorldTheme
import com.example.ui.theme.CyberDeep
import com.example.ui.theme.CyberSurface
import com.example.ui.theme.CyberSurfaceVariant
import com.example.ui.theme.CyberVoid
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonGold
import com.example.ui.theme.NeonLime
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun ModeSelectScreen(
    levelsProgress: List<LevelProgress>,
    onStartCareer: () -> Unit,
    onStartEndless: (WorldTheme) -> Unit,
    onStartTimeTrial: () -> Unit,
    onStartStuntChallenge: (StuntChallengeSpec) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val totalStars = levelsProgress.sumOf { it.stars.toInt() }
    var selectedEndlessWorld by remember { mutableIntStateOf(1) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(CyberVoid, CyberDeep)))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(16.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize().testTag("mode_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = NeonCyan)
                }
                Spacer(Modifier.width(8.dp))
                Text("SELECT GAME MODE", style = MaterialTheme.typography.headlineLarge, color = NeonCyan)
            }

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth().weight(1f),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Career Mode
                ModeCard(
                    title = "CAREER",
                    subtitle = "50 Levels • 5 Worlds",
                    description = "Conquer ramps, loops, moving platforms & laser blades.",
                    icon = Icons.Default.Flag,
                    accent = NeonCyan,
                    buttonLabel = "PICK LEVEL",
                    testTag = "mode_career_card",
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    onClick = onStartCareer
                )

                // Endless Mode with World Picker
                Card(
                    modifier = Modifier.weight(1.1f).fillMaxHeight(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = CyberSurface),
                    border = BorderStroke(1.5.dp, NeonMagenta.copy(alpha = 0.65f))
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(14.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.AllInclusive, contentDescription = null, tint = NeonMagenta, modifier = Modifier.size(26.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("ENDLESS", style = MaterialTheme.typography.headlineMedium, color = NeonMagenta)
                            }
                            Spacer(Modifier.height(4.dp))
                            Text("Infinite procedural tracks. Ride as far as possible!", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            Spacer(Modifier.height(10.dp))
                            Text("WORLD THEME", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            Spacer(Modifier.height(6.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(WorldTheme.entries) { w ->
                                    val unlocked = totalStars >= w.starsToUnlock
                                    val selected = selectedEndlessWorld == w.index
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (selected) w.trackPrimary else CyberVoid,
                                        border = BorderStroke(1.dp, w.trackPrimary.copy(alpha = if (unlocked) 0.9f else 0.3f)),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clickable(enabled = unlocked) { selectedEndlessWorld = w.index }
                                    ) {
                                        Text(
                                            text = "W${w.index}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (selected) CyberVoid else if (unlocked) w.trackPrimary else TextSecondary,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Button(
                            onClick = { onStartEndless(WorldTheme.fromIndex(selectedEndlessWorld)) },
                            colors = ButtonDefaults.buttonColors(containerColor = NeonMagenta, contentColor = TextPrimary),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("start_endless_button")
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("RIDE ENDLESS", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }

                // Time Trial
                ModeCard(
                    title = "TIME TRIAL",
                    subtitle = "Beat the Clock",
                    description = "Finish any unlocked track before the countdown hits zero!",
                    icon = Icons.Default.Timer,
                    accent = NeonGold,
                    buttonLabel = "CHOOSE TRACK",
                    testTag = "mode_timetrial_card",
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    onClick = onStartTimeTrial
                )

                // Stunt Challenge
                Card(
                    modifier = Modifier.weight(1.15f).fillMaxHeight(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = CyberSurface),
                    border = BorderStroke(1.5.dp, NeonLime.copy(alpha = 0.65f))
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(14.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.LocalFireDepartment, contentDescription = null, tint = NeonLime, modifier = Modifier.size(26.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("STUNT CHALLENGE", style = MaterialTheme.typography.titleLarge, color = NeonLime)
                        }
                        LazyColumn(
                            modifier = Modifier.weight(1f).padding(vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(StuntChallengeCatalog.challenges) { ch ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = CyberSurfaceVariant,
                                    border = BorderStroke(1.dp, NeonLime.copy(alpha = 0.4f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .clickable { onStartStuntChallenge(ch) }
                                        .testTag("stunt_${ch.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(ch.title, style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                                            Text("${ch.requiredFlips} Flips • ${ch.requiredPerfectLandings} Perfects", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                        }
                                        Text("+${ch.diamondReward}♦", style = MaterialTheme.typography.labelMedium, color = NeonCyan)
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
private fun ModeCard(
    title: String,
    subtitle: String,
    description: String,
    icon: ImageVector,
    accent: Color,
    buttonLabel: String,
    testTag: String,
    modifier: Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = CyberSurface),
        border = BorderStroke(1.5.dp, accent.copy(alpha = 0.65f))
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(26.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(title, style = MaterialTheme.typography.headlineMedium, color = accent)
                }
                Spacer(Modifier.height(4.dp))
                Text(subtitle, style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                Spacer(Modifier.height(8.dp))
                Text(description, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            }
            Button(
                onClick = onClick,
                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = CyberVoid),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag(testTag)
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(buttonLabel, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
fun DailyRewardsScreen(
    profile: PlayerProfile,
    onClaimDaily: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val todayEpochDay = System.currentTimeMillis() / 86_400_000L
    val alreadyClaimedToday = profile.lastDailyClaimEpochDay == todayEpochDay
    val currentDayIndex = if (alreadyClaimedToday) {
        ((profile.dailyRewardStreak - 1).coerceAtLeast(0) % 7).toInt()
    } else {
        (profile.dailyRewardStreak % 7).toInt()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(CyberVoid, CyberDeep)))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(16.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize().testTag("daily_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = NeonCyan)
                    }
                    Spacer(Modifier.width(8.dp))
                    Text("DAILY REWARDS", style = MaterialTheme.typography.headlineLarge, color = NeonGold)
                }
                Text("STREAK: ${profile.dailyRewardStreak} DAYS", style = MaterialTheme.typography.labelLarge, color = NeonLime)
            }

            Row(
                modifier = Modifier.fillMaxWidth().weight(1f).padding(vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DailyRewardCatalog.rewards.forEachIndexed { idx, reward ->
                    val isClaimed = if (alreadyClaimedToday) idx <= currentDayIndex else idx < currentDayIndex
                    val isCurrent = !alreadyClaimedToday && idx == currentDayIndex
                    Card(
                        modifier = Modifier.weight(1f).fillMaxHeight(0.82f),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isCurrent) CyberSurfaceVariant else CyberSurface
                        ),
                        border = BorderStroke(
                            width = if (isCurrent) 2.dp else 1.dp,
                            color = when {
                                isCurrent -> NeonGold
                                isClaimed -> NeonLime
                                else -> Color(0xFF2B386B)
                            }
                        )
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize().padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceEvenly
                        ) {
                            Text("DAY ${reward.day}", style = MaterialTheme.typography.labelLarge, color = if (isCurrent) NeonGold else TextSecondary)
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Default.MonetizationOn, contentDescription = null, tint = NeonGold, modifier = Modifier.size(24.dp))
                                Text("${reward.coins}", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Default.Diamond, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(20.dp))
                                Text("+${reward.diamonds}", style = MaterialTheme.typography.labelMedium, color = NeonCyan)
                            }
                            if (isClaimed) {
                                Icon(Icons.Default.CheckCircle, contentDescription = "Claimed", tint = NeonLime, modifier = Modifier.size(22.dp))
                            }
                        }
                    }
                }
            }

            Button(
                onClick = onClaimDaily,
                enabled = !alreadyClaimedToday,
                colors = ButtonDefaults.buttonColors(containerColor = NeonGold, contentColor = CyberVoid),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .height(52.dp)
                    .width(280.dp)
                    .testTag("claim_daily_button")
            ) {
                Text(
                    text = if (alreadyClaimedToday) "CLAIMED TODAY — COME BACK TOMORROW" else "CLAIM TODAY'S REWARD",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
fun AchievementsScreen(
    profile: PlayerProfile,
    achievements: List<AchievementProgress>,
    levelsCount: Int,
    onClaimAchievement: (AchievementProgress, Int, Int) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(CyberVoid, CyberDeep)))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(16.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize().testTag("ach_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = NeonCyan)
                }
                Spacer(Modifier.width(8.dp))
                Text("ACHIEVEMENTS & STATISTICS", style = MaterialTheme.typography.headlineLarge, color = NeonLime)
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth().weight(1f),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Left: Lifetime Player Statistics
                Card(
                    modifier = Modifier.weight(0.75f).fillMaxHeight(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = CyberSurface),
                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(14.dp),
                        verticalArrangement = Arrangement.SpaceEvenly
                    ) {
                        Text("RIDER STATS", style = MaterialTheme.typography.headlineMedium, color = NeonCyan)
                        StatLine("Total Distance", "${profile.totalDistanceMeters} m")
                        StatLine("Endless Best", "${profile.bestEndlessDistance} m")
                        StatLine("Total Flips", "${profile.totalFlips}")
                        StatLine("Perfect Landings", "${profile.totalPerfectLandings}")
                        StatLine("Levels Cleared", "$levelsCount / 50")
                        StatLine("Total Runs", "${profile.totalRuns}")
                        StatLine("Crashes", "${profile.totalCrashes}")
                    }
                }

                // Right: 12 Achievements List
                LazyColumn(
                    modifier = Modifier.weight(1.35f).fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 12.dp)
                ) {
                    items(AchievementCatalog.items, key = { it.id }) { def ->
                        val prog = achievements.firstOrNull { it.achievementId == def.id }
                        val currentVal = (prog?.progress ?: 0L).toInt().coerceAtMost(def.target)
                        val unlocked = prog?.unlocked == true
                        val claimed = prog?.claimed == true

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = CyberSurface,
                            border = BorderStroke(1.dp, if (unlocked && !claimed) NeonGold else Color(0xFF2B386B)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = if (unlocked) NeonGold else TextSecondary, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(def.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                    }
                                    Text(def.description, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                    Spacer(Modifier.height(6.dp))
                                    LinearProgressIndicator(
                                        progress = { currentVal.toFloat() / def.target.toFloat() },
                                        color = if (unlocked) NeonLime else NeonCyan,
                                        trackColor = CyberVoid,
                                        modifier = Modifier.fillMaxWidth(0.85f).height(6.dp).clip(RoundedCornerShape(3.dp))
                                    )
                                }

                                Spacer(Modifier.width(10.dp))

                                when {
                                    claimed -> Text("CLAIMED", style = MaterialTheme.typography.labelSmall, color = NeonLime)
                                    unlocked && prog != null -> Button(
                                        onClick = { onClaimAchievement(prog, def.coinReward, def.diamondReward) },
                                        colors = ButtonDefaults.buttonColors(containerColor = NeonGold, contentColor = CyberVoid),
                                        modifier = Modifier.height(48.dp).testTag("claim_${def.id}")
                                    ) {
                                        Text("CLAIM", style = MaterialTheme.typography.labelMedium)
                                    }
                                    else -> Text("${def.coinReward}c / ${def.diamondReward}♦", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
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
private fun StatLine(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        Text(value, style = MaterialTheme.typography.labelMedium, color = TextPrimary)
    }
}

@Composable
fun SettingsScreen(
    profile: PlayerProfile,
    onUpdateSettings: (Boolean, Boolean, ControlLayout) -> Unit,
    onSignOut: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val currentLayout = ControlLayout.fromRaw(profile.controlLayout)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(CyberVoid, CyberDeep)))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(16.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize().testTag("settings_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = NeonCyan)
                }
                Spacer(Modifier.width(8.dp))
                Text("SETTINGS", style = MaterialTheme.typography.headlineLarge, color = NeonViolet)
            }

            Spacer(Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth().weight(1f),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Audio & Account Card
                Card(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = CyberSurface),
                    border = BorderStroke(1.dp, NeonViolet.copy(alpha = 0.5f))
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(18.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Text("AUDIO & ACCOUNT", style = MaterialTheme.typography.headlineMedium, color = NeonCyan)

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, tint = NeonCyan)
                                    Spacer(Modifier.width(10.dp))
                                    Text("Sound Effects & Engine", style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
                                }
                                Switch(
                                    checked = profile.soundEnabled,
                                    onCheckedChange = { onUpdateSettings(it, profile.musicEnabled, currentLayout) },
                                    modifier = Modifier.testTag("sound_switch")
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.MusicNote, contentDescription = null, tint = NeonMagenta)
                                    Spacer(Modifier.width(10.dp))
                                    Text("Synthwave Music", style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
                                }
                                Switch(
                                    checked = profile.musicEnabled,
                                    onCheckedChange = { onUpdateSettings(profile.soundEnabled, it, currentLayout) },
                                    modifier = Modifier.testTag("music_switch")
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = onSignOut,
                            border = BorderStroke(1.dp, NeonCrimson),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("sign_out_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = NeonCrimson)
                            Spacer(Modifier.width(8.dp))
                            Text("SIGN OUT (${profile.displayName})", style = MaterialTheme.typography.labelLarge, color = NeonCrimson)
                        }
                    }
                }

                // Control Layout Selector Card
                Card(
                    modifier = Modifier.weight(1.1f).fillMaxHeight(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = CyberSurface),
                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.5f))
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("TOUCH CONTROL LAYOUT", style = MaterialTheme.typography.headlineMedium, color = NeonCyan)
                        ControlLayout.entries.forEach { layout ->
                            val selected = layout == currentLayout
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) CyberSurfaceVariant else CyberVoid,
                                border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) NeonCyan else Color(0xFF2B386B)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .clickable { onUpdateSettings(profile.soundEnabled, profile.musicEnabled, layout) }
                                    .testTag("layout_${layout.name}")
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(layout.title.uppercase(), style = MaterialTheme.typography.labelLarge, color = if (selected) NeonCyan else TextPrimary)
                                    Spacer(Modifier.height(2.dp))
                                    Text(layout.summary, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
