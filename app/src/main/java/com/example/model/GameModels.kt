package com.example.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonGold
import com.example.ui.theme.NeonLime
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NeonOrange
import com.example.ui.theme.NeonViolet

enum class WorldTheme(
    val index: Int,
    val title: String,
    val subtitle: String,
    val skyTop: Color,
    val skyBottom: Color,
    val gridColor: Color,
    val trackPrimary: Color,
    val trackSecondary: Color,
    val hazardColor: Color,
    val particleAccent: Color,
    val gravityScale: Float,
    val gripMultiplier: Float,
    val starsToUnlock: Int
) {
    NEON_CITY(
        index = 1,
        title = "Neon City",
        subtitle = "Skyline Megastructures & Laser Bridges",
        skyTop = Color(0xFF060919),
        skyBottom = Color(0xFF141138),
        gridColor = Color(0xFF1E2B66),
        trackPrimary = NeonCyan,
        trackSecondary = NeonMagenta,
        hazardColor = NeonCrimson,
        particleAccent = NeonCyan,
        gravityScale = 1.0f,
        gripMultiplier = 1.0f,
        starsToUnlock = 0
    ),
    DESERT_HIGHWAY(
        index = 2,
        title = "Desert Highway",
        subtitle = "Solar Canyons & Hyper Boost Ramps",
        skyTop = Color(0xFF160814),
        skyBottom = Color(0xFF3A1224),
        gridColor = Color(0xFF542032),
        trackPrimary = NeonOrange,
        trackSecondary = NeonGold,
        hazardColor = NeonCrimson,
        particleAccent = NeonGold,
        gravityScale = 0.98f,
        gripMultiplier = 0.96f,
        starsToUnlock = 12
    ),
    FROZEN_MOUNTAINS(
        index = 3,
        title = "Frozen Mountains",
        subtitle = "Glacial Peaks & Zero-Friction Ice",
        skyTop = Color(0xFF041322),
        skyBottom = Color(0xFF0B2F4A),
        gridColor = Color(0xFF154E73),
        trackPrimary = Color(0xFF66F7FF),
        trackSecondary = Color(0xFFB8C0FF),
        hazardColor = NeonMagenta,
        particleAccent = Color(0xFFA8F9FF),
        gravityScale = 0.95f,
        gripMultiplier = 0.86f,
        starsToUnlock = 24
    ),
    INDUSTRIAL_ZONE(
        index = 4,
        title = "Industrial Zone",
        subtitle = "Foundry Cranes & Spinning Saw Blades",
        skyTop = Color(0xFF120C07),
        skyBottom = Color(0xFF28190B),
        gridColor = Color(0xFF472C12),
        trackPrimary = NeonLime,
        trackSecondary = NeonOrange,
        hazardColor = NeonCrimson,
        particleAccent = NeonLime,
        gravityScale = 1.05f,
        gripMultiplier = 1.04f,
        starsToUnlock = 36
    ),
    CYBER_SPACE(
        index = 5,
        title = "Cyber Space",
        subtitle = "Quantum Grid & Anti-Gravity Loops",
        skyTop = Color(0xFF08041A),
        skyBottom = Color(0xFF1E0B42),
        gridColor = Color(0xFF3A1A78),
        trackPrimary = NeonMagenta,
        trackSecondary = NeonCyan,
        hazardColor = NeonGold,
        particleAccent = NeonViolet,
        gravityScale = 0.88f,
        gripMultiplier = 1.02f,
        starsToUnlock = 48
    );

    companion object {
        fun fromIndex(index: Int): WorldTheme =
            entries.firstOrNull { it.index == index } ?: NEON_CITY
    }
}

enum class NeonSkin(
    val id: String,
    val label: String,
    val primary: Color,
    val secondary: Color,
    val diamondCost: Int
) {
    CYAN("cyan", "Electric Cyan", NeonCyan, Color(0xFF0088FF), 0),
    MAGENTA("magenta", "Hyper Magenta", NeonMagenta, NeonViolet, 0),
    LIME("lime", "Toxic Lime", NeonLime, NeonCyan, 10),
    GOLD("gold", "Solar Gold", NeonGold, NeonOrange, 15),
    CRIMSON("crimson", "Reactor Red", NeonCrimson, NeonOrange, 20),
    PLASMA("plasma", "Plasma Violet", NeonViolet, NeonMagenta, 25),
    ARCTIC("arctic", "Arctic Frost", Color(0xFFB8FFFF), Color(0xFF5E9BFF), 30),
    SOLAR("solar", "Nova White", Color(0xFFFFFFFF), NeonCyan, 40);

    companion object {
        fun fromId(id: String): NeonSkin = entries.firstOrNull { it.id == id } ?: CYAN
    }
}

enum class ChassisStyle {
    SPORT,
    BLADE,
    CRUISER,
    HYPER,
    TITAN,
    SINGULARITY
}

data class MotorcycleSpec(
    val id: String,
    val name: String,
    val className: String,
    val chassisStyle: ChassisStyle,
    val maxSpeed: Float,       // 0.5 .. 1.0 normalized display & m/s scale
    val acceleration: Float,   // 0.4 .. 1.0
    val rotationSpeed: Float,  // 0.5 .. 1.0
    val stability: Float,      // 0.4 .. 1.0
    val weight: Float,         // 0.6 .. 1.3 (lower = lighter / floatier)
    val jumpPerformance: Float,// 0.5 .. 1.0
    val coinCost: Int,
    val diamondCost: Int
)

object BikeCatalog {
    val bikes: List<MotorcycleSpec> = listOf(
        MotorcycleSpec("bike_01", "Pulse S1", "Street Neon", ChassisStyle.SPORT, 0.58f, 0.56f, 0.60f, 0.68f, 1.00f, 0.58f, 0, 0),
        MotorcycleSpec("bike_02", "Volt Viper", "Stunt Agile", ChassisStyle.BLADE, 0.63f, 0.64f, 0.74f, 0.62f, 0.88f, 0.68f, 450, 0),
        MotorcycleSpec("bike_03", "Cyber Hawk", "Aero Sprint", ChassisStyle.SPORT, 0.70f, 0.66f, 0.65f, 0.70f, 0.94f, 0.64f, 950, 0),
        MotorcycleSpec("bike_04", "Dune Striker", "Heavy Torque", ChassisStyle.CRUISER, 0.68f, 0.72f, 0.58f, 0.84f, 1.15f, 0.62f, 1500, 0),
        MotorcycleSpec("bike_05", "Frost Blade", "Glacier Grip", ChassisStyle.BLADE, 0.74f, 0.70f, 0.76f, 0.78f, 0.90f, 0.74f, 2400, 0),
        MotorcycleSpec("bike_06", "Ion Phantom", "Flip Master", ChassisStyle.HYPER, 0.76f, 0.75f, 0.88f, 0.66f, 0.78f, 0.82f, 3600, 0),
        MotorcycleSpec("bike_07", "Torque Titan", "Foundry Tank", ChassisStyle.TITAN, 0.78f, 0.86f, 0.64f, 0.90f, 1.18f, 0.72f, 4800, 0),
        MotorcycleSpec("bike_08", "Hyper Nova", "Velocity MK-II", ChassisStyle.HYPER, 0.88f, 0.82f, 0.78f, 0.76f, 0.86f, 0.80f, 6500, 0),
        MotorcycleSpec("bike_09", "Quantum GX", "Cyber Circuit", ChassisStyle.SPORT, 0.86f, 0.84f, 0.85f, 0.85f, 0.84f, 0.84f, 0, 25),
        MotorcycleSpec("bike_10", "Solaris X9", "Sky Stunter", ChassisStyle.BLADE, 0.85f, 0.88f, 0.92f, 0.80f, 0.74f, 0.94f, 0, 45),
        MotorcycleSpec("bike_11", "Omega Specter", "Pro Apex", ChassisStyle.TITAN, 0.94f, 0.90f, 0.88f, 0.92f, 0.92f, 0.88f, 0, 75),
        MotorcycleSpec("bike_12", "Singularity", "Quantum Hyper", ChassisStyle.SINGULARITY, 1.00f, 0.98f, 0.96f, 0.95f, 0.76f, 0.98f, 0, 120)
    )

    fun byId(id: String): MotorcycleSpec = bikes.firstOrNull { it.id == id } ?: bikes.first()
}

enum class GameMode(val title: String, val description: String) {
    CAREER("Career", "Conquer 50 handcrafted tracks across 5 neon worlds"),
    ENDLESS("Endless", "Infinite procedural track — ride as far as you survive"),
    TIME_TRIAL("Time Trial", "Beat the neon clock before time runs out"),
    STUNT_CHALLENGE("Stunt Challenge", "Hit flip & perfect landing targets for big rewards")
}

enum class ControlLayout(val title: String, val summary: String) {
    SPLIT("Split Touch", "Hold Left: Brake / Frontflip • Hold Right: Gas / Backflip"),
    BUTTONS("Dual Buttons", "Dedicated Gas, Brake, Frontflip & Backflip pads"),
    INVERTED("Inverted Split", "Hold Left: Gas / Backflip • Hold Right: Brake / Frontflip");

    companion object {
        fun fromRaw(raw: String): ControlLayout = entries.firstOrNull { it.name == raw } ?: SPLIT
    }
}

data class StuntChallengeSpec(
    val id: String,
    val title: String,
    val worldIndex: Int,
    val levelNumber: Int,
    val requiredFlips: Int,
    val requiredPerfectLandings: Int,
    val requiredScore: Int,
    val coinReward: Int,
    val diamondReward: Int
)

object StuntChallengeCatalog {
    val challenges: List<StuntChallengeSpec> = listOf(
        StuntChallengeSpec("stunt_1", "Neon Double Flip", 1, 2, requiredFlips = 2, requiredPerfectLandings = 1, requiredScore = 1400, coinReward = 250, diamondReward = 3),
        StuntChallengeSpec("stunt_2", "Canyon Air Ace", 2, 13, requiredFlips = 4, requiredPerfectLandings = 2, requiredScore = 2600, coinReward = 450, diamondReward = 5),
        StuntChallengeSpec("stunt_3", "Glacier Precision", 3, 24, requiredFlips = 5, requiredPerfectLandings = 3, requiredScore = 3600, coinReward = 700, diamondReward = 8),
        StuntChallengeSpec("stunt_4", "Foundry Daredevil", 4, 35, requiredFlips = 7, requiredPerfectLandings = 4, requiredScore = 5200, coinReward = 1100, diamondReward = 12),
        StuntChallengeSpec("stunt_5", "Quantum Gravity Master", 5, 46, requiredFlips = 10, requiredPerfectLandings = 5, requiredScore = 7500, coinReward = 1800, diamondReward = 20)
    )
}

data class AchievementDef(
    val id: String,
    val title: String,
    val description: String,
    val target: Int,
    val coinReward: Int,
    val diamondReward: Int,
    val metric: AchievementMetric
)

enum class AchievementMetric {
    TOTAL_FLIPS,
    PERFECT_LANDINGS,
    LEVELS_COMPLETED,
    ENDLESS_DISTANCE,
    UNLOCKED_BIKES,
    TOTAL_DISTANCE
}

object AchievementCatalog {
    val items: List<AchievementDef> = listOf(
        AchievementDef("ach_first_flip", "Airborne Initiate", "Perform 5 successful flips", 5, 200, 3, AchievementMetric.TOTAL_FLIPS),
        AchievementDef("ach_flip_master", "Gyro Legend", "Perform 50 successful flips", 50, 800, 10, AchievementMetric.TOTAL_FLIPS),
        AchievementDef("ach_flip_god", "Quantum Acrobat", "Perform 150 successful flips", 150, 2000, 25, AchievementMetric.TOTAL_FLIPS),
        AchievementDef("ach_smooth_10", "Velvet Tires", "Stick 10 perfect landings", 10, 300, 4, AchievementMetric.PERFECT_LANDINGS),
        AchievementDef("ach_smooth_50", "Laser Precision", "Stick 50 perfect landings", 50, 1200, 15, AchievementMetric.PERFECT_LANDINGS),
        AchievementDef("ach_career_10", "City Champion", "Complete 10 Career levels", 10, 500, 8, AchievementMetric.LEVELS_COMPLETED),
        AchievementDef("ach_career_25", "Halfway Horizon", "Complete 25 Career levels", 25, 1500, 18, AchievementMetric.LEVELS_COMPLETED),
        AchievementDef("ach_career_50", "Neon Overlord", "Complete all 50 Career levels", 50, 5000, 50, AchievementMetric.LEVELS_COMPLETED),
        AchievementDef("ach_endless_500", "Midnight Runner", "Reach 500m in Endless Mode", 500, 400, 5, AchievementMetric.ENDLESS_DISTANCE),
        AchievementDef("ach_endless_1500", "Infinite Drift", "Reach 1,500m in Endless Mode", 1500, 1500, 20, AchievementMetric.ENDLESS_DISTANCE),
        AchievementDef("ach_garage_4", "Neon Collector", "Unlock 4 motorcycles in the Garage", 4, 600, 10, AchievementMetric.UNLOCKED_BIKES),
        AchievementDef("ach_distance_5000", "Cyber Nomad", "Ride 5,000m total distance", 5000, 900, 12, AchievementMetric.TOTAL_DISTANCE)
    )
}

data class DailyRewardDef(
    val day: Int,
    val coins: Int,
    val diamonds: Int
)

object DailyRewardCatalog {
    val rewards: List<DailyRewardDef> = listOf(
        DailyRewardDef(1, 200, 2),
        DailyRewardDef(2, 350, 4),
        DailyRewardDef(3, 500, 6),
        DailyRewardDef(4, 750, 8),
        DailyRewardDef(5, 1000, 12),
        DailyRewardDef(6, 1400, 16),
        DailyRewardDef(7, 2500, 30)
    )
}
