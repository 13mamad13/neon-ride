package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AchievementProgress
import com.example.data.BikeProgress
import com.example.data.LevelProgress
import com.example.data.PlayerProfile
import com.example.data.PlayerProgressRepository
import com.example.model.BikeCatalog
import com.example.model.ControlLayout
import com.example.model.DailyRewardCatalog
import com.example.model.MotorcycleSpec
import com.example.model.NeonSkin
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface GameDataUiState {
    data object Loading : GameDataUiState
    data class Ready(
        val profile: PlayerProfile,
        val bikes: List<BikeProgress>,
        val levels: List<LevelProgress>,
        val achievements: List<AchievementProgress>
    ) : GameDataUiState
    data class Error(val message: String) : GameDataUiState
}

class NeonRiderViewModel(
    private val repository: PlayerProgressRepository,
    private val currentUserId: String,
    private val initialDisplayName: String
) : ViewModel() {

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    val uiState: StateFlow<GameDataUiState> = combine(
        repository.observeProfile(currentUserId),
        repository.observeBikes(currentUserId),
        repository.observeLevels(currentUserId),
        repository.observeAchievements(currentUserId)
    ) { profile, bikes, levels, achievements ->
        if (profile == null) {
            GameDataUiState.Loading
        } else {
            GameDataUiState.Ready(
                profile = profile,
                bikes = bikes,
                levels = levels,
                achievements = achievements
            )
        }
    }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing Neon Rider progress", rootError)
            emit(GameDataUiState.Error(rootError.localizedMessage ?: "Failed to sync player progress"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = GameDataUiState.Loading
        )

    init {
        viewModelScope.launch {
            repository.ensureInitialized(initialDisplayName).onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Sync error"
            }
        }
    }

    fun retrySync() {
        viewModelScope.launch {
            repository.ensureInitialized(initialDisplayName).onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Sync error"
            }
        }
    }

    fun clearBanner() {
        _statusBanner.value = null
    }

    fun recordRunResult(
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
    ) {
        val ready = uiState.value as? GameDataUiState.Ready ?: return
        viewModelScope.launch {
            repository.recordRunResult(
                currentProfile = ready.profile,
                existingLevels = ready.levels,
                existingBikes = ready.bikes,
                existingAchievements = ready.achievements,
                coinsEarned = coinsEarned,
                diamondsEarned = diamondsEarned,
                flipsCompleted = flipsCompleted,
                perfectLandings = perfectLandings,
                distanceMeters = distanceMeters,
                crashed = crashed,
                isEndless = isEndless,
                endlessScore = endlessScore,
                levelId = levelId,
                worldIndex = worldIndex,
                levelNumber = levelNumber,
                completedLevel = completedLevel,
                starsEarned = starsEarned,
                elapsedMs = elapsedMs,
                runScore = runScore
            ).onFailure {
                _statusBanner.value = "Could not save run online"
            }
        }
    }

    fun unlockOrEquipBike(spec: MotorcycleSpec, skin: NeonSkin) {
        val ready = uiState.value as? GameDataUiState.Ready ?: return
        val existingBike = ready.bikes.firstOrNull { it.bikeId == spec.id }
        val isUnlocked = existingBike?.unlocked == true || spec.id == "bike_01"
        if (!isUnlocked && (ready.profile.coins < spec.coinCost || ready.profile.diamonds < spec.diamondCost)) {
            _statusBanner.value = "Need more coins or diamonds!"
            return
        }
        viewModelScope.launch {
            repository.unlockOrEquipBike(
                profile = ready.profile,
                existingBike = existingBike,
                bikeId = spec.id,
                coinCost = spec.coinCost,
                diamondCost = spec.diamondCost,
                skinId = skin.id
            ).onSuccess {
                _statusBanner.value = if (isUnlocked) "${spec.name} equipped!" else "${spec.name} unlocked!"
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Action failed"
            }
        }
    }

    fun upgradeStat(bike: BikeProgress, statKey: String, cost: Int) {
        val ready = uiState.value as? GameDataUiState.Ready ?: return
        if (ready.profile.coins < cost) {
            _statusBanner.value = "Need $cost coins to upgrade!"
            return
        }
        viewModelScope.launch {
            repository.upgradeBikeStat(
                profile = ready.profile,
                bike = bike,
                statKey = statKey,
                coinCost = cost
            ).onSuccess {
                _statusBanner.value = "Upgrade installed!"
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Upgrade failed"
            }
        }
    }

    fun claimDailyReward() {
        val ready = uiState.value as? GameDataUiState.Ready ?: return
        val todayEpochDay = System.currentTimeMillis() / 86_400_000L
        val lastDay = ready.profile.lastDailyClaimEpochDay
        if (lastDay == todayEpochDay) {
            _statusBanner.value = "Today's reward already claimed!"
            return
        }
        val nextStreak = if (lastDay == todayEpochDay - 1L) {
            ready.profile.dailyRewardStreak.toInt() + 1
        } else {
            1
        }
        val rewardIdx = ((nextStreak - 1) % DailyRewardCatalog.rewards.size)
        val reward = DailyRewardCatalog.rewards[rewardIdx]

        viewModelScope.launch {
            repository.claimDailyReward(
                profile = ready.profile,
                epochDay = todayEpochDay,
                newStreak = nextStreak,
                coins = reward.coins,
                diamonds = reward.diamonds
            ).onSuccess {
                _statusBanner.value = "Claimed +${reward.coins} Coins & +${reward.diamonds} Diamonds!"
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Could not claim reward"
            }
        }
    }

    fun claimAchievement(achievement: AchievementProgress, coinReward: Int, diamondReward: Int) {
        val ready = uiState.value as? GameDataUiState.Ready ?: return
        viewModelScope.launch {
            repository.claimAchievement(ready.profile, achievement, coinReward, diamondReward)
                .onSuccess {
                    _statusBanner.value = "+$coinReward Coins & +$diamondReward Diamonds claimed!"
                }
        }
    }

    fun updateSettings(sound: Boolean, music: Boolean, layout: ControlLayout) {
        viewModelScope.launch {
            repository.updateSettings(sound, music, layout)
        }
    }

    companion object {
        private const val TAG = "NeonRiderVM"
    }
}
