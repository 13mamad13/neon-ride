package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.audio.NeonAudioEngine
import com.example.data.PlayerProgressRepository
import com.example.model.AchievementCatalog
import com.example.model.GameMode
import com.example.model.StuntChallengeSpec
import com.example.model.WorldTheme
import com.example.ui.auth.AuthScreen
import com.example.ui.screens.AchievementsScreen
import com.example.ui.screens.DailyRewardsScreen
import com.example.ui.screens.GameCanvasScreen
import com.example.ui.screens.GarageScreen
import com.example.ui.screens.MainMenuScreen
import com.example.ui.screens.ModeSelectScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.WorldSelectScreen
import com.example.ui.theme.CyberSurface
import com.example.ui.theme.CyberVoid
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonRiderTheme
import com.example.ui.theme.TextPrimary
import com.example.viewmodel.GameDataUiState
import com.example.viewmodel.NeonRiderViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface NeonScreen {
    data object Menu : NeonScreen
    data object ModeSelect : NeonScreen
    data object Garage : NeonScreen
    data class Worlds(val mode: GameMode = GameMode.CAREER) : NeonScreen
    data object DailyRewards : NeonScreen
    data object Achievements : NeonScreen
    data object Settings : NeonScreen
    data class Playing(
        val mode: GameMode,
        val world: WorldTheme,
        val worldIndex: Int,
        val levelInWorld: Int,
        val stuntChallenge: StuntChallengeSpec? = null
    ) : NeonScreen
}

class MainActivity : ComponentActivity() {
    private val audioEngine = NeonAudioEngine()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NeonRiderTheme {
                AppRoot(audioEngine = audioEngine)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        audioEngine.start()
    }

    override fun onPause() {
        super.onPause()
        audioEngine.stop()
    }
}

@Composable
private fun AppRoot(audioEngine: NeonAudioEngine) {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            NeonRiderApp(
                currentUserId = user.uid,
                displayName = user.displayName ?: "NeonRider",
                audioEngine = audioEngine
            )
        }
    }
}

@Composable
private fun NeonRiderApp(
    currentUserId: String,
    displayName: String,
    audioEngine: NeonAudioEngine
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: NeonRiderViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                NeonRiderViewModel(
                    repository = PlayerProgressRepository(db, Firebase.auth),
                    currentUserId = currentUserId,
                    initialDisplayName = displayName
                )
            }
        }
    )

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val banner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var currentScreen by remember { mutableStateOf<NeonScreen>(NeonScreen.Menu) }

    LaunchedEffect(banner) {
        val msg = banner
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearBanner()
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(CyberVoid)) {
        when (val state = uiState) {
            GameDataUiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = NeonCyan, modifier = Modifier.size(48.dp))
                        Spacer(Modifier.height(14.dp))
                        Text("LOADING NEON RIDER...", style = MaterialTheme.typography.titleLarge, color = NeonCyan)
                    }
                }
            }

            is GameDataUiState.Error -> {
                Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = CyberSurface,
                        border = BorderStroke(1.5.dp, NeonCrimson)
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text("CONNECTION ERROR", style = MaterialTheme.typography.headlineMedium, color = NeonCrimson)
                            Text(state.message, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                            Button(
                                onClick = { viewModel.retrySync() },
                                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = CyberVoid)
                            ) {
                                Text("RETRY SYNC", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }

            is GameDataUiState.Ready -> {
                val profile = state.profile
                LaunchedEffect(profile.soundEnabled, profile.musicEnabled) {
                    audioEngine.soundEnabled = profile.soundEnabled
                    audioEngine.musicEnabled = profile.musicEnabled
                }

                val todayEpochDay = System.currentTimeMillis() / 86_400_000L
                val dailyAvailable = profile.lastDailyClaimEpochDay != todayEpochDay
                val unclaimedAch = state.achievements.count { it.unlocked && !it.claimed }

                AnimatedContent(targetState = currentScreen, label = "screenNav") { screen ->
                    when (screen) {
                        NeonScreen.Menu -> MainMenuScreen(
                            profile = profile,
                            levels = state.levels,
                            dailyAvailable = dailyAvailable,
                            unclaimedAchievements = unclaimedAch,
                            onPlayClick = { currentScreen = NeonScreen.ModeSelect },
                            onGarageClick = { currentScreen = NeonScreen.Garage },
                            onWorldsClick = { currentScreen = NeonScreen.Worlds(GameMode.CAREER) },
                            onDailyClick = { currentScreen = NeonScreen.DailyRewards },
                            onAchievementsClick = { currentScreen = NeonScreen.Achievements },
                            onSettingsClick = { currentScreen = NeonScreen.Settings }
                        )

                        NeonScreen.ModeSelect -> ModeSelectScreen(
                            levelsProgress = state.levels,
                            onStartCareer = { currentScreen = NeonScreen.Worlds(GameMode.CAREER) },
                            onStartEndless = { w ->
                                currentScreen = NeonScreen.Playing(
                                    mode = GameMode.ENDLESS,
                                    world = w,
                                    worldIndex = w.index,
                                    levelInWorld = 1
                                )
                            },
                            onStartTimeTrial = { currentScreen = NeonScreen.Worlds(GameMode.TIME_TRIAL) },
                            onStartStuntChallenge = { ch ->
                                val w = WorldTheme.fromIndex(ch.worldIndex)
                                val lvlInW = ((ch.levelNumber - 1) % 10) + 1
                                currentScreen = NeonScreen.Playing(
                                    mode = GameMode.STUNT_CHALLENGE,
                                    world = w,
                                    worldIndex = ch.worldIndex,
                                    levelInWorld = lvlInW,
                                    stuntChallenge = ch
                                )
                            },
                            onBack = { currentScreen = NeonScreen.Menu }
                        )

                        NeonScreen.Garage -> GarageScreen(
                            profile = profile,
                            bikes = state.bikes,
                            onUnlockOrEquip = { spec, skin -> viewModel.unlockOrEquipBike(spec, skin) },
                            onUpgradeStat = { bike, key, cost -> viewModel.upgradeStat(bike, key, cost) },
                            onBack = { currentScreen = NeonScreen.Menu }
                        )

                        is NeonScreen.Worlds -> WorldSelectScreen(
                            levelsProgress = state.levels,
                            initialMode = screen.mode,
                            onLaunchLevel = { wIdx, lvlInW, mode ->
                                currentScreen = NeonScreen.Playing(
                                    mode = mode,
                                    world = WorldTheme.fromIndex(wIdx),
                                    worldIndex = wIdx,
                                    levelInWorld = lvlInW
                                )
                            },
                            onBack = { currentScreen = NeonScreen.Menu }
                        )

                        NeonScreen.DailyRewards -> DailyRewardsScreen(
                            profile = profile,
                            onClaimDaily = { viewModel.claimDailyReward() },
                            onBack = { currentScreen = NeonScreen.Menu }
                        )

                        NeonScreen.Achievements -> AchievementsScreen(
                            profile = profile,
                            achievements = state.achievements,
                            levelsCount = state.levels.count { it.completed },
                            onClaimAchievement = { ach, c, d -> viewModel.claimAchievement(ach, c, d) },
                            onBack = { currentScreen = NeonScreen.Menu }
                        )

                        NeonScreen.Settings -> SettingsScreen(
                            profile = profile,
                            onUpdateSettings = { s, m, layout -> viewModel.updateSettings(s, m, layout) },
                            onSignOut = {
                                scope.launch {
                                    withContext(NonCancellable) {
                                        try {
                                            credentialManager.clearCredentialState(ClearCredentialStateRequest())
                                        } catch (_: Exception) {
                                        } finally {
                                            Firebase.auth.signOut()
                                        }
                                    }
                                }
                            },
                            onBack = { currentScreen = NeonScreen.Menu }
                        )

                        is NeonScreen.Playing -> GameCanvasScreen(
                            mode = screen.mode,
                            world = screen.world,
                            worldIndex = screen.worldIndex,
                            levelInWorld = screen.levelInWorld,
                            stuntChallenge = screen.stuntChallenge,
                            profile = profile,
                            bikes = state.bikes,
                            audioEngine = audioEngine,
                            onRunCompleted = { coins, diamonds, flips, perfects, dist, crashed, isEndless, endlessScore, lvlId, wIdx, lvlNum, completed, stars, elapsed, runScore ->
                                viewModel.recordRunResult(
                                    coinsEarned = coins,
                                    diamondsEarned = diamonds,
                                    flipsCompleted = flips,
                                    perfectLandings = perfects,
                                    distanceMeters = dist,
                                    crashed = crashed,
                                    isEndless = isEndless,
                                    endlessScore = endlessScore,
                                    levelId = lvlId,
                                    worldIndex = wIdx,
                                    levelNumber = lvlNum,
                                    completedLevel = completed,
                                    starsEarned = stars,
                                    elapsedMs = elapsed,
                                    runScore = runScore
                                )
                            },
                            onNextLevel = { nextW, nextL ->
                                currentScreen = NeonScreen.Playing(
                                    mode = GameMode.CAREER,
                                    world = WorldTheme.fromIndex(nextW),
                                    worldIndex = nextW,
                                    levelInWorld = nextL
                                )
                            },
                            onExitToMenu = { currentScreen = NeonScreen.Menu }
                        )
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp)
        )
    }
}
