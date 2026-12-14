package com.example.data

import com.example.model.AchievementCatalog
import com.example.model.AchievementMetric
import com.example.model.ControlLayout
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.math.max

class PlayerProgressRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth
) {
    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observeProfile(userId: String): Flow<PlayerProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "User mismatch while observing profile" }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObject(PlayerProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeBikes(userId: String): Flow<List<BikeProgress>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "User mismatch while observing bikes" }
        val path = "users/$uid/bikes"
        emitAll(
            db.collection("users").document(uid).collection("bikes")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(BikeProgress::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeLevels(userId: String): Flow<List<LevelProgress>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "User mismatch while observing levels" }
        val path = "users/$uid/levels"
        emitAll(
            db.collection("users").document(uid).collection("levels")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(LevelProgress::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeAchievements(userId: String): Flow<List<AchievementProgress>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "User mismatch while observing achievements" }
        val path = "users/$uid/achievements"
        emitAll(
            db.collection("users").document(uid).collection("achievements")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(AchievementProgress::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureInitialized(displayName: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not authenticated"))
        val userDoc = db.collection("users").document(uid)
        val starterBikeDoc = userDoc.collection("bikes").document("bike_01")
        return try {
            val snap = userDoc.get().await()
            val safeName = displayName.trim().ifBlank { "NeonRider" }.take(50)
            if (!snap.exists()) {
                val profilePayload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "coins" to 300L,
                    "diamonds" to 10L,
                    "selectedBikeId" to "bike_01",
                    "selectedSkinId" to "cyan",
                    "bestEndlessDistance" to 0L,
                    "bestEndlessScore" to 0L,
                    "totalFlips" to 0L,
                    "totalPerfectLandings" to 0L,
                    "totalDistanceMeters" to 0L,
                    "totalCrashes" to 0L,
                    "totalRuns" to 0L,
                    "dailyRewardStreak" to 0L,
                    "lastDailyClaimEpochDay" to 0L,
                    "soundEnabled" to true,
                    "musicEnabled" to true,
                    "controlLayout" to "SPLIT",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                userDoc.set(profilePayload).await()
            }
            val bikeSnap = starterBikeDoc.get().await()
            if (!bikeSnap.exists()) {
                val bikePayload = mapOf(
                    "userId" to uid,
                    "bikeId" to "bike_01",
                    "unlocked" to true,
                    "speedLevel" to 0L,
                    "accelLevel" to 0L,
                    "rotationLevel" to 0L,
                    "stabilityLevel" to 0L,
                    "selectedSkin" to "cyan",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                starterBikeDoc.set(bikePayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, userDoc.path)
            Result.failure(e)
        }
    }

    suspend fun recordRunResult(
        currentProfile: PlayerProfile,
        existingLevels: List<LevelProgress>,
        existingBikes: List<BikeProgress>,
        existingAchievements: List<AchievementProgress>,
        coinsEarned: Int,
        diamondsEarned: Int,
        flipsCompleted: Int,
        perfectLandings: Int,
        distanceMeters: Int,
        crashed: Boolean,
        isEndless: Boolean,
        endlessScore: Int,
        levelId: String?,
        worldIndex: Int,
        levelNumber: Int,
        completedLevel: Boolean,
        starsEarned: Int,
        elapsedMs: Long,
        runScore: Int
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not authenticated"))
        val userDoc = db.collection("users").document(uid)
        return try {
            val newTotalFlips = (currentProfile.totalFlips + flipsCompleted).coerceAtMost(100_000_000L)
            val newTotalPerfect = (currentProfile.totalPerfectLandings + perfectLandings).coerceAtMost(100_000_000L)
            val newTotalDistance = (currentProfile.totalDistanceMeters + distanceMeters).coerceAtMost(1_000_000_000L)
            val newBestEndlessDist = if (isEndless) max(currentProfile.bestEndlessDistance, distanceMeters.toLong()) else currentProfile.bestEndlessDistance
            val newBestEndlessScore = if (isEndless) max(currentProfile.bestEndlessScore, endlessScore.toLong()) else currentProfile.bestEndlessScore

            userDoc.update(
                mapOf(
                    "coins" to (currentProfile.coins + coinsEarned).coerceIn(0L, 100_000_000L),
                    "diamonds" to (currentProfile.diamonds + diamondsEarned).coerceIn(0L, 10_000_000L),
                    "bestEndlessDistance" to newBestEndlessDist,
                    "bestEndlessScore" to newBestEndlessScore,
                    "totalFlips" to newTotalFlips,
                    "totalPerfectLandings" to newTotalPerfect,
                    "totalDistanceMeters" to newTotalDistance,
                    "totalCrashes" to (currentProfile.totalCrashes + if (crashed) 1L else 0L),
                    "totalRuns" to (currentProfile.totalRuns + 1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            var completedLevelsCount = existingLevels.count { it.completed }
            if (levelId != null && levelId.isNotBlank()) {
                val lvlRef = userDoc.collection("levels").document(levelId)
                val existing = existingLevels.firstOrNull { it.levelId == levelId }
                if (existing == null) {
                    if (completedLevel) completedLevelsCount += 1
                    lvlRef.set(
                        mapOf(
                            "userId" to uid,
                            "levelId" to levelId,
                            "worldIndex" to worldIndex.toLong().coerceIn(1L, 5L),
                            "levelNumber" to levelNumber.toLong().coerceIn(1L, 50L),
                            "completed" to completedLevel,
                            "stars" to starsEarned.toLong().coerceIn(0L, 3L),
                            "bestTimeMs" to if (completedLevel) elapsedMs.coerceAtLeast(0L) else 0L,
                            "bestScore" to runScore.toLong().coerceAtLeast(0L),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } else {
                    if (!existing.completed && completedLevel) completedLevelsCount += 1
                    val bestStars = max(existing.stars, starsEarned.toLong()).coerceIn(0L, 3L)
                    val bestTime = when {
                        !completedLevel -> existing.bestTimeMs
                        existing.bestTimeMs <= 0L -> elapsedMs.coerceAtLeast(0L)
                        else -> minOf(existing.bestTimeMs, elapsedMs.coerceAtLeast(0L))
                    }
                    lvlRef.update(
                        mapOf(
                            "completed" to (existing.completed || completedLevel),
                            "stars" to bestStars,
                            "bestTimeMs" to bestTime,
                            "bestScore" to max(existing.bestScore, runScore.toLong()),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }

            syncAchievements(
                uid = uid,
                existingAchievements = existingAchievements,
                totalFlips = newTotalFlips.toInt(),
                totalPerfect = newTotalPerfect.toInt(),
                completedLevels = completedLevelsCount,
                bestEndlessDist = newBestEndlessDist.toInt(),
                unlockedBikes = existingBikes.count { it.unlocked }.coerceAtLeast(1),
                totalDistance = newTotalDistance.toInt()
            )

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, userDoc.path)
            Result.failure(e)
        }
    }

    private suspend fun syncAchievements(
        uid: String,
        existingAchievements: List<AchievementProgress>,
        totalFlips: Int,
        totalPerfect: Int,
        completedLevels: Int,
        bestEndlessDist: Int,
        unlockedBikes: Int,
        totalDistance: Int
    ) {
        val achCol = db.collection("users").document(uid).collection("achievements")
        for (def in AchievementCatalog.items) {
            val metricVal = when (def.metric) {
                AchievementMetric.TOTAL_FLIPS -> totalFlips
                AchievementMetric.PERFECT_LANDINGS -> totalPerfect
                AchievementMetric.LEVELS_COMPLETED -> completedLevels
                AchievementMetric.ENDLESS_DISTANCE -> bestEndlessDist
                AchievementMetric.UNLOCKED_BIKES -> unlockedBikes
                AchievementMetric.TOTAL_DISTANCE -> totalDistance
            }
            val nowUnlocked = metricVal >= def.target
            val existing = existingAchievements.firstOrNull { it.achievementId == def.id }
            if (existing == null) {
                if (metricVal > 0 || nowUnlocked) {
                    achCol.document(def.id).set(
                        mapOf(
                            "userId" to uid,
                            "achievementId" to def.id,
                            "unlocked" to nowUnlocked,
                            "claimed" to false,
                            "progress" to metricVal.toLong(),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            } else if (existing.progress.toInt() != metricVal || (!existing.unlocked && nowUnlocked)) {
                achCol.document(def.id).update(
                    mapOf(
                        "unlocked" to (existing.unlocked || nowUnlocked),
                        "progress" to max(existing.progress, metricVal.toLong()),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        }
    }

    suspend fun claimAchievement(
        profile: PlayerProfile,
        achievement: AchievementProgress,
        coinReward: Int,
        diamondReward: Int
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not authenticated"))
        if (!achievement.unlocked || achievement.claimed) return Result.success(Unit)
        val userDoc = db.collection("users").document(uid)
        return try {
            userDoc.collection("achievements").document(achievement.achievementId).update(
                mapOf(
                    "claimed" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            userDoc.update(
                mapOf(
                    "coins" to (profile.coins + coinReward),
                    "diamonds" to (profile.diamonds + diamondReward),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, userDoc.path)
            Result.failure(e)
        }
    }

    suspend fun unlockOrEquipBike(
        profile: PlayerProfile,
        existingBike: BikeProgress?,
        bikeId: String,
        coinCost: Int,
        diamondCost: Int,
        skinId: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not authenticated"))
        val userDoc = db.collection("users").document(uid)
        val bikeRef = userDoc.collection("bikes").document(bikeId)
        return try {
            val isAlreadyUnlocked = existingBike?.unlocked == true
            if (!isAlreadyUnlocked) {
                require(profile.coins >= coinCost && profile.diamonds >= diamondCost) {
                    "Not enough coins or diamonds"
                }
                userDoc.update(
                    mapOf(
                        "coins" to (profile.coins - coinCost),
                        "diamonds" to (profile.diamonds - diamondCost),
                        "selectedBikeId" to bikeId,
                        "selectedSkinId" to skinId,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                if (existingBike == null) {
                    bikeRef.set(
                        mapOf(
                            "userId" to uid,
                            "bikeId" to bikeId,
                            "unlocked" to true,
                            "speedLevel" to 0L,
                            "accelLevel" to 0L,
                            "rotationLevel" to 0L,
                            "stabilityLevel" to 0L,
                            "selectedSkin" to skinId,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } else {
                    bikeRef.update(
                        mapOf(
                            "unlocked" to true,
                            "selectedSkin" to skinId,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            } else {
                userDoc.update(
                    mapOf(
                        "selectedBikeId" to bikeId,
                        "selectedSkinId" to skinId,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                bikeRef.update(
                    mapOf(
                        "selectedSkin" to skinId,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, bikeRef.path)
            Result.failure(e)
        }
    }

    suspend fun upgradeBikeStat(
        profile: PlayerProfile,
        bike: BikeProgress,
        statKey: String,
        coinCost: Int
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not authenticated"))
        require(bike.unlocked) { "Unlock motorcycle first" }
        require(profile.coins >= coinCost) { "Insufficient coins" }
        val currentLevel = when (statKey) {
            "speedLevel" -> bike.speedLevel
            "accelLevel" -> bike.accelLevel
            "rotationLevel" -> bike.rotationLevel
            "stabilityLevel" -> bike.stabilityLevel
            else -> throw IllegalArgumentException("Unknown stat key")
        }
        require(currentLevel < 5L) { "Stat already maxed" }
        val userDoc = db.collection("users").document(uid)
        val bikeRef = userDoc.collection("bikes").document(bike.bikeId)
        return try {
            bikeRef.update(
                mapOf(
                    statKey to (currentLevel + 1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            userDoc.update(
                mapOf(
                    "coins" to (profile.coins - coinCost),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, bikeRef.path)
            Result.failure(e)
        }
    }

    suspend fun claimDailyReward(
        profile: PlayerProfile,
        epochDay: Long,
        newStreak: Int,
        coins: Int,
        diamonds: Int
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not authenticated"))
        val userDoc = db.collection("users").document(uid)
        return try {
            userDoc.update(
                mapOf(
                    "coins" to (profile.coins + coins),
                    "diamonds" to (profile.diamonds + diamonds),
                    "dailyRewardStreak" to newStreak.toLong().coerceIn(1L, 3650L),
                    "lastDailyClaimEpochDay" to epochDay,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, userDoc.path)
            Result.failure(e)
        }
    }

    suspend fun updateSettings(
        soundEnabled: Boolean,
        musicEnabled: Boolean,
        controlLayout: ControlLayout
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not authenticated"))
        val userDoc = db.collection("users").document(uid)
        return try {
            userDoc.update(
                mapOf(
                    "soundEnabled" to soundEnabled,
                    "musicEnabled" to musicEnabled,
                    "controlLayout" to controlLayout.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, userDoc.path)
            Result.failure(e)
        }
    }
}
