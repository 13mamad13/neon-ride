package com.example.data

import android.util.Log
import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import kotlinx.coroutines.CancellationException
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write"),
}

fun handleFirestoreError(exception: Throwable, operationType: OperationType, path: String?): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val auth = FirebaseAuth.getInstance()
    val currentUser = auth.currentUser

    val providerInfoList = currentUser?.providerData?.map { provider ->
        JSONObject().apply {
            put("providerId", provider.providerId)
            put("email", provider.email)
        }
    } ?: emptyList()

    val authInfoJson = JSONObject().apply {
        put("userId", currentUser?.uid)
        put("email", currentUser?.email)
        put("emailVerified", currentUser?.isEmailVerified)
        put("tenantId", currentUser?.tenantId)
        put("providerInfo", JSONArray(providerInfoList))
    }

    val errorInfoJson = JSONObject().apply {
        put("error", rootError.message ?: rootError.toString())
        put("operationType", operationType.value)
        put("path", path)
        put("authInfo", authInfoJson)
    }

    val jsonString = errorInfoJson.toString()
    Log.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
}

@Keep
@IgnoreExtraProperties
data class PlayerProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "NeonRider",
    val coins: Long = 0L,
    val diamonds: Long = 0L,
    val selectedBikeId: String = "bike_01",
    val selectedSkinId: String = "cyan",
    val bestEndlessDistance: Long = 0L,
    val bestEndlessScore: Long = 0L,
    val totalFlips: Long = 0L,
    val totalPerfectLandings: Long = 0L,
    val totalDistanceMeters: Long = 0L,
    val totalCrashes: Long = 0L,
    val totalRuns: Long = 0L,
    val dailyRewardStreak: Long = 0L,
    val lastDailyClaimEpochDay: Long = 0L,
    val soundEnabled: Boolean = true,
    val musicEnabled: Boolean = true,
    val controlLayout: String = "SPLIT",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BikeProgress(
    @DocumentId val id: String = "",
    val userId: String = "",
    val bikeId: String = "",
    val unlocked: Boolean = false,
    val speedLevel: Long = 0L,
    val accelLevel: Long = 0L,
    val rotationLevel: Long = 0L,
    val stabilityLevel: Long = 0L,
    val selectedSkin: String = "cyan",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LevelProgress(
    @DocumentId val id: String = "",
    val userId: String = "",
    val levelId: String = "",
    val worldIndex: Long = 1L,
    val levelNumber: Long = 1L,
    val completed: Boolean = false,
    val stars: Long = 0L,
    val bestTimeMs: Long = 0L,
    val bestScore: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AchievementProgress(
    @DocumentId val id: String = "",
    val userId: String = "",
    val achievementId: String = "",
    val unlocked: Boolean = false,
    val claimed: Boolean = false,
    val progress: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
