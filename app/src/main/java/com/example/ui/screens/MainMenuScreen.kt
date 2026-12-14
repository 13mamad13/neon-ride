package com.example.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Garage
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.LevelProgress
import com.example.data.PlayerProfile
import com.example.model.BikeCatalog
import com.example.model.NeonSkin
import com.example.ui.components.drawNeonMotorcycle
import com.example.ui.theme.CyberDeep
import com.example.ui.theme.CyberSurface
import com.example.ui.theme.CyberVoid
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonGold
import com.example.ui.theme.NeonLime
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.sin

@Composable
fun MainMenuScreen(
    profile: PlayerProfile,
    levels: List<LevelProgress>,
    dailyAvailable: Boolean,
    unclaimedAchievements: Int,
    onPlayClick: () -> Unit,
    onGarageClick: () -> Unit,
    onWorldsClick: () -> Unit,
    onDailyClick: () -> Unit,
    onAchievementsClick: () -> Unit,
    onSettingsClick: () -> Unit
) {
    val bikeSpec = BikeCatalog.byId(profile.selectedBikeId)
    val skin = NeonSkin.fromId(profile.selectedSkinId)
    val totalStars = levels.sumOf { it.stars.toInt() }
    val completedCount = levels.count { it.completed }

    val infinite = rememberInfiniteTransition(label = "menuAnim")
    val animPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 6.28318f,
        animationSpec = infiniteRepeatable(tween(3600, easing = LinearEasing), RepeatMode.Restart),
        label = "menuPhase"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(CyberVoid, CyberDeep, Color(0xFF140D2E))))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        // Animated synthwave background grid
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val horizon = h * 0.58f
            for (i in 0..7) {
                val t = i / 7f
                val y = horizon + (h - horizon) * (t * t)
                drawLine(skin.primary.copy(alpha = 0.14f), Offset(0f, y), Offset(w, y), 1.5f)
            }
            for (i in -6..6) {
                drawLine(
                    skin.secondary.copy(alpha = 0.11f),
                    Offset(w * 0.5f + i * 24f, horizon),
                    Offset(w * 0.5f + i * (w * 0.16f), h),
                    1.5f
                )
            }
        }

        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar: Title + Currency Counters + Rider name
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "NEON RIDER",
                        style = MaterialTheme.typography.displayMedium,
                        color = NeonCyan
                    )
                    Text(
                        text = "RIDER: ${profile.displayName.uppercase()}  •  $completedCount/50 LEVELS",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CurrencyChip(
                        icon = Icons.Default.Star,
                        value = "$totalStars / 150",
                        tint = NeonGold,
                        tag = "stars_counter"
                    )
                    CurrencyChip(
                        icon = Icons.Default.MonetizationOn,
                        value = profile.coins.toString(),
                        tint = NeonGold,
                        tag = "coins_counter"
                    )
                    CurrencyChip(
                        icon = Icons.Default.Diamond,
                        value = profile.diamonds.toString(),
                        tint = NeonCyan,
                        tag = "diamonds_counter"
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            // Main Split: Left bike showcase + Right action grid
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left Motorcycle Showcase Card
                Card(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = CyberSurface.copy(alpha = 0.78f)),
                    border = BorderStroke(1.5.dp, skin.primary.copy(alpha = 0.6f))
                ) {
                    Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawLine(
                                color = skin.primary.copy(alpha = 0.4f),
                                start = Offset(24f, size.height * 0.78f),
                                end = Offset(size.width - 24f, size.height * 0.78f),
                                strokeWidth = 3f
                            )
                            drawNeonMotorcycle(
                                center = Offset(size.width * 0.5f, size.height * 0.56f + sin(animPhase) * 6f),
                                angleRad = -0.14f + sin(animPhase * 0.5f) * 0.04f,
                                wheelRotRad = animPhase * 4.5f,
                                chassisStyle = bikeSpec.chassisStyle,
                                skin = skin,
                                scale = 2.4f,
                                boostActive = true
                            )
                        }
                        Column(modifier = Modifier.align(Alignment.TopStart)) {
                            Text(
                                text = bikeSpec.name.uppercase(),
                                style = MaterialTheme.typography.headlineMedium,
                                color = skin.primary
                            )
                            Text(
                                text = "${bikeSpec.className} • ${skin.label}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                        Text(
                            text = "ENDLESS BEST: ${profile.bestEndlessDistance}m",
                            style = MaterialTheme.typography.labelMedium,
                            color = NeonLime,
                            modifier = Modifier.align(Alignment.BottomStart)
                        )
                    }
                }

                // Right Navigation & Action Panel
                Column(
                    modifier = Modifier
                        .weight(1.05f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Giant Primary PLAY Button
                    Button(
                        onClick = onPlayClick,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NeonCyan,
                            contentColor = CyberVoid
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1.25f)
                            .testTag("menu_play_button")
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(34.dp))
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "PLAY",
                                style = MaterialTheme.typography.headlineLarge
                            )
                            Text(
                                text = "CAREER • ENDLESS • TIME TRIAL • STUNTS",
                                style = MaterialTheme.typography.labelSmall,
                                color = CyberVoid.copy(alpha = 0.8f)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MenuTileButton(
                            title = "GARAGE",
                            subtitle = "12 Bikes & Skins",
                            icon = Icons.Default.Garage,
                            accent = NeonMagenta,
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            testTag = "menu_garage_button",
                            onClick = onGarageClick
                        )
                        MenuTileButton(
                            title = "WORLDS",
                            subtitle = "50 Levels • 5 Worlds",
                            icon = Icons.Default.Explore,
                            accent = NeonCyan,
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            testTag = "menu_worlds_button",
                            onClick = onWorldsClick
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(0.95f),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MenuTileButton(
                            title = "DAILY",
                            subtitle = if (dailyAvailable) "Claim Ready!" else "Streak ${profile.dailyRewardStreak}d",
                            icon = Icons.Default.CardGiftcard,
                            accent = NeonGold,
                            badge = if (dailyAvailable) "!" else null,
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            testTag = "menu_daily_button",
                            onClick = onDailyClick
                        )
                        MenuTileButton(
                            title = "TROPHIES",
                            subtitle = if (unclaimedAchievements > 0) "$unclaimedAchievements Ready" else "Stats & Goals",
                            icon = Icons.Default.EmojiEvents,
                            accent = NeonLime,
                            badge = if (unclaimedAchievements > 0) unclaimedAchievements.toString() else null,
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            testTag = "menu_achievements_button",
                            onClick = onAchievementsClick
                        )
                        MenuTileButton(
                            title = "SETTINGS",
                            subtitle = "Audio & Controls",
                            icon = Icons.Default.Settings,
                            accent = NeonViolet,
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            testTag = "menu_settings_button",
                            onClick = onSettingsClick
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CurrencyChip(
    icon: ImageVector,
    value: String,
    tint: Color,
    tag: String
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = CyberSurface,
        border = BorderStroke(1.dp, tint.copy(alpha = 0.45f)),
        modifier = Modifier.testTag(tag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
            Text(text = value, style = MaterialTheme.typography.labelMedium, color = TextPrimary)
        }
    }
}

@Composable
private fun MenuTileButton(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    badge: String? = null,
    modifier: Modifier = Modifier,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = CyberSurface.copy(alpha = 0.92f),
        border = BorderStroke(1.2.dp, accent.copy(alpha = 0.55f)),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Box(modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.align(Alignment.CenterStart)
            ) {
                Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(26.dp))
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(text = title, style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                    Text(text = subtitle, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                }
            }
            if (badge != null) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = accent,
                    modifier = Modifier.align(Alignment.TopEnd)
                ) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall,
                        color = CyberVoid,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}
