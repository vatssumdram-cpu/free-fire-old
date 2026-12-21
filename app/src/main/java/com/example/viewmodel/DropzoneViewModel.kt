package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.TacticalSoundEngine
import com.example.data.DropzoneRepository
import com.example.game.BattleRoyaleEngine
import com.example.game.MatchSummary
import com.example.model.AchievementRecord
import com.example.model.GameCatalog
import com.example.model.GameMode
import com.example.model.GraphicsProfile
import com.example.model.LeaderboardEntry
import com.example.model.MatchRecord
import com.example.model.PlayerProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class AppScreen(val isTopLevelTab: Boolean) {
    LOBBY(true),
    LOADOUT(true),
    OPERATORS(true),
    LEADERBOARDS(true),
    PROFILE(true),
    MODE_SELECT(false),
    SETTINGS(false),
    MATCHMAKING(false),
    IN_GAME(false),
    RESULTS(false)
}

data class MatchmakingState(
    val active: Boolean = false,
    val foundPlayers: Int = 1,
    val totalPlayers: Int = 20,
    val secondsRemaining: Int = 4,
    val pingMs: Int = 28,
    val region: String = "AUTO-EDGE"
)

data class LastResultsState(
    val summary: MatchSummary,
    val newlyUnlockedAchievements: List<String> = emptyList(),
    val xpEarned: Int = 0,
    val saveStatusMessage: String? = null
)

class DropzoneViewModel(
    private val repository: DropzoneRepository?,
    val currentUserId: String,
    initialDisplayName: String?,
    val isGuest: Boolean = false
) : ViewModel() {

    val soundEngine = TacticalSoundEngine()

    private val _screen = MutableStateFlow(AppScreen.LOBBY)
    val screen: StateFlow<AppScreen> = _screen.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _matchmaking = MutableStateFlow(MatchmakingState())
    val matchmaking: StateFlow<MatchmakingState> = _matchmaking.asStateFlow()

    private val _activeEngine = MutableStateFlow<BattleRoyaleEngine?>(null)
    val activeEngine: StateFlow<BattleRoyaleEngine?> = _activeEngine.asStateFlow()

    private val _lastResults = MutableStateFlow<LastResultsState?>(null)
    val lastResults: StateFlow<LastResultsState?> = _lastResults.asStateFlow()

    // In-memory state used strictly when playing in local Guest Mode (zero Firestore calls)
    private val _guestProfile = MutableStateFlow(defaultProfile(currentUserId, initialDisplayName ?: "Survivor"))
    private val _guestMatches = MutableStateFlow<List<MatchRecord>>(emptyList())
    private val _guestAchievements = MutableStateFlow<List<AchievementRecord>>(emptyList())

    private var matchmakingJob: Job? = null

    val profileState: StateFlow<UiState<PlayerProfile>> = if (isGuest || repository == null) {
        _guestProfile
            .map<PlayerProfile, UiState<PlayerProfile>> { UiState.Success(it) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Success(_guestProfile.value))
    } else {
        repository.observeProfile(currentUserId)
            .map<PlayerProfile?, UiState<PlayerProfile>> { profile ->
                UiState.Success(profile ?: defaultProfile(currentUserId, initialDisplayName))
            }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                val root = fsError ?: error
                emit(UiState.Error(root.message ?: "Failed to load profile"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )
    }

    val matchesState: StateFlow<UiState<List<MatchRecord>>> = if (isGuest || repository == null) {
        _guestMatches
            .map<List<MatchRecord>, UiState<List<MatchRecord>>> { UiState.Success(it) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Success(emptyList()))
    } else {
        repository.observeMatches(currentUserId)
            .map<List<MatchRecord>, UiState<List<MatchRecord>>> { UiState.Success(it) }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                val root = fsError ?: error
                emit(UiState.Error(root.message ?: "Failed to load match history"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )
    }

    val achievementsState: StateFlow<UiState<List<AchievementRecord>>> = if (isGuest || repository == null) {
        _guestAchievements
            .map<List<AchievementRecord>, UiState<List<AchievementRecord>>> { UiState.Success(it) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Success(emptyList()))
    } else {
        repository.observeAchievements(currentUserId)
            .map<List<AchievementRecord>, UiState<List<AchievementRecord>>> { UiState.Success(it) }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                val root = fsError ?: error
                emit(UiState.Error(root.message ?: "Failed to load achievements"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )
    }

    val leaderboardState: StateFlow<UiState<List<LeaderboardEntry>>> = if (isGuest || repository == null) {
        _guestProfile.map<PlayerProfile, UiState<List<LeaderboardEntry>>> { p ->
            val rating = 1000L + p.wins * 120L + p.kills * 18L + p.matchesPlayed * 8L
            UiState.Success(
                listOf(
                    LeaderboardEntry(
                        id = p.userId,
                        userId = p.userId,
                        callsign = "${p.callsign} (Guest)",
                        level = p.level,
                        wins = p.wins,
                        kills = p.kills,
                        matchesPlayed = p.matchesPlayed,
                        rating = rating,
                        publicBoard = false
                    )
                )
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Success(emptyList()))
    } else {
        repository.observeLeaderboard()
            .map<List<LeaderboardEntry>, UiState<List<LeaderboardEntry>>> { UiState.Success(it) }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                val root = fsError ?: error
                emit(UiState.Error(root.message ?: "Failed to load leaderboards"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )
    }

    init {
        if (!isGuest && repository != null) {
            viewModelScope.launch {
                repository.ensureProfileInitialized(currentUserId, initialDisplayName)
            }
        }
    }

    private fun currentProfileOrDefault(): PlayerProfile =
        (profileState.value as? UiState.Success)?.data ?: _guestProfile.value

    fun navigateTo(target: AppScreen) {
        _screen.value = target
    }

    fun navigateBack() {
        when (_screen.value) {
            AppScreen.MATCHMAKING -> cancelMatchmaking()
            AppScreen.IN_GAME -> _activeEngine.value?.exitToResults()
            AppScreen.RESULTS, AppScreen.MODE_SELECT, AppScreen.SETTINGS -> _screen.value = AppScreen.LOBBY
            AppScreen.LOADOUT, AppScreen.OPERATORS, AppScreen.LEADERBOARDS, AppScreen.PROFILE -> _screen.value = AppScreen.LOBBY
            AppScreen.LOBBY -> Unit
        }
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    private fun showToast(msg: String) {
        _toastMessage.value = msg
    }

    fun selectMode(mode: GameMode) {
        if (isGuest || repository == null) {
            _guestProfile.value = _guestProfile.value.copy(selectedMode = mode.id)
            showToast("${mode.label} mode selected")
        } else {
            updateProfile(mapOf("selectedMode" to mode.id), "${mode.label} mode selected")
        }
        _screen.value = AppScreen.LOBBY
    }

    fun equipWeapon(slotIndex: Int, weaponId: String) {
        if (isGuest || repository == null) {
            _guestProfile.value = if (slotIndex == 0) _guestProfile.value.copy(primaryWeaponId = weaponId)
            else _guestProfile.value.copy(secondaryWeaponId = weaponId)
            showToast("Loadout saved")
        } else {
            val key = if (slotIndex == 0) "primaryWeaponId" else "secondaryWeaponId"
            updateProfile(mapOf(key to weaponId), "Loadout saved")
        }
    }

    fun selectOperator(operatorId: String) {
        if (isGuest || repository == null) {
            _guestProfile.value = _guestProfile.value.copy(selectedOperatorId = operatorId)
            showToast("Character equipped")
        } else {
            updateProfile(mapOf("selectedOperatorId" to operatorId), "Character equipped")
        }
    }

    fun selectSkin(skinId: String) {
        if (isGuest || repository == null) {
            _guestProfile.value = _guestProfile.value.copy(selectedSkinId = skinId)
            showToast("Skin equipped")
        } else {
            updateProfile(mapOf("selectedSkinId" to skinId), "Skin equipped")
        }
    }

    fun updateSettings(
        graphics: GraphicsProfile? = null,
        targetFps: Int? = null,
        batterySaver: Boolean? = null,
        masterVolume: Int? = null,
        sfxVolume: Int? = null,
        musicVolume: Int? = null,
        sensitivity: Int? = null,
        callsign: String? = null
    ) {
        if (isGuest || repository == null) {
            val cur = _guestProfile.value
            _guestProfile.value = cur.copy(
                graphicsProfile = graphics?.id ?: cur.graphicsProfile,
                targetFps = targetFps?.toLong() ?: cur.targetFps,
                batterySaver = batterySaver ?: cur.batterySaver,
                masterVolume = masterVolume?.coerceIn(0, 100)?.toLong() ?: cur.masterVolume,
                sfxVolume = sfxVolume?.coerceIn(0, 100)?.toLong() ?: cur.sfxVolume,
                musicVolume = musicVolume?.coerceIn(0, 100)?.toLong() ?: cur.musicVolume,
                sensitivity = sensitivity?.coerceIn(10, 200)?.toLong() ?: cur.sensitivity,
                callsign = callsign?.let { DropzoneRepository.sanitizeCallsign(it) } ?: cur.callsign
            )
            if (callsign != null) showToast("Callsign updated")
            return
        }
        val map = mutableMapOf<String, Any>()
        graphics?.let { map["graphicsProfile"] = it.id }
        targetFps?.let { map["targetFps"] = it.toLong() }
        batterySaver?.let { map["batterySaver"] = it }
        masterVolume?.let { map["masterVolume"] = it.coerceIn(0, 100).toLong() }
        sfxVolume?.let { map["sfxVolume"] = it.coerceIn(0, 100).toLong() }
        musicVolume?.let { map["musicVolume"] = it.coerceIn(0, 100).toLong() }
        sensitivity?.let { map["sensitivity"] = it.coerceIn(10, 200).toLong() }
        callsign?.let { map["callsign"] = DropzoneRepository.sanitizeCallsign(it) }
        if (map.isNotEmpty()) {
            updateProfile(map, if (callsign != null) "Callsign updated" else null)
        }
    }

    private fun updateProfile(updates: Map<String, Any>, successToast: String?) {
        val repo = repository ?: return
        viewModelScope.launch {
            val res = repo.updateProfileFields(currentUserId, updates)
            res.onSuccess {
                if (successToast != null) showToast(successToast)
            }.onFailure { err ->
                showToast(err.message ?: "Could not save changes")
            }
        }
    }

    fun startMatchmaking() {
        matchmakingJob?.cancel()
        _screen.value = AppScreen.MATCHMAKING
        _matchmaking.value = MatchmakingState(active = true, foundPlayers = 4, totalPlayers = 20, secondsRemaining = 3)
        matchmakingJob = viewModelScope.launch {
            val steps = listOf(3 to 10, 2 to 16, 1 to 20)
            for ((sec, players) in steps) {
                _matchmaking.value = _matchmaking.value.copy(foundPlayers = players, secondsRemaining = sec)
                delay(650L)
            }
            launchMatch()
        }
    }

    fun cancelMatchmaking() {
        matchmakingJob?.cancel()
        matchmakingJob = null
        _matchmaking.value = MatchmakingState(active = false)
        _screen.value = AppScreen.LOBBY
    }

    private fun launchMatch() {
        val profile = currentProfileOrDefault()
        val mode = GameMode.fromId(profile.selectedMode)
        val masterVol = profile.masterVolume.toInt()
        val sfxVol = profile.sfxVolume.toInt()

        val engine = BattleRoyaleEngine(
            mode = mode,
            playerName = profile.callsign,
            primaryWeaponId = profile.primaryWeaponId,
            secondaryWeaponId = profile.secondaryWeaponId,
            sensitivityPct = profile.sensitivity.toInt(),
            onShotFired = { cat -> soundEngine.playShot(cat, masterVol, sfxVol) },
            onHitConfirmed = { soundEngine.playHitmarker(masterVol, sfxVol) },
            onLootPicked = { soundEngine.playPickup(masterVol, sfxVol) },
            onReloadTriggered = { soundEngine.playReload(masterVol, sfxVol) },
            onZoneAlert = { soundEngine.playZoneAlert(masterVol, sfxVol) }
        )
        _activeEngine.value = engine
        _matchmaking.value = MatchmakingState(active = false)
        _screen.value = AppScreen.IN_GAME
    }

    fun onMatchFinished(summary: MatchSummary) {
        if (_screen.value == AppScreen.RESULTS) return
        val profile = currentProfileOrDefault()
        if (summary.victory) {
            soundEngine.playVictory(profile.masterVolume.toInt(), profile.sfxVolume.toInt())
        }
        val baseXp = when {
            summary.placement == 1 -> 280
            summary.placement <= 5 -> 160
            summary.placement <= 10 -> 100
            else -> 50
        } + summary.kills * 45 + summary.revives * 35 + (summary.survivalSeconds / 10)

        val existingCodes = (achievementsState.value as? UiState.Success)?.data
            ?.map { it.code }?.toSet().orEmpty()

        if (isGuest || repository == null) {
            val unlocked = mutableListOf<String>()
            fun check(code: String, cond: Boolean) {
                if (cond && code !in existingCodes && code !in unlocked) unlocked.add(code)
            }
            check("first_drop", true)
            check("first_elim", summary.kills >= 1)
            check("top_five", summary.placement <= 5)
            check("first_win", summary.placement == 1)
            check("sharp_shooter", summary.kills >= 3)
            check("field_medic", summary.revives >= 1)
            val bonus = unlocked.sumOf { c -> GameCatalog.achievements.firstOrNull { it.code == c }?.xpBonus ?: 0 }
            val totalXp = baseXp + bonus
            val newXp = profile.xp + totalXp
            _guestProfile.value = profile.copy(
                xp = newXp,
                level = GameCatalog.levelFromXp(newXp).toLong(),
                wins = profile.wins + if (summary.placement == 1) 1L else 0L,
                matchesPlayed = profile.matchesPlayed + 1L,
                kills = profile.kills + summary.kills,
                damageDealt = profile.damageDealt + summary.damageDealt,
                revives = profile.revives + summary.revives
            )
            _guestMatches.value = listOf(
                MatchRecord(
                    id = "guest_${System.currentTimeMillis()}",
                    mode = summary.mode.id,
                    placement = summary.placement.toLong(),
                    totalPlayers = summary.totalPlayers.toLong(),
                    kills = summary.kills.toLong(),
                    damageDealt = summary.damageDealt.toLong(),
                    survivalSeconds = summary.survivalSeconds.toLong(),
                    xpEarned = totalXp.toLong(),
                    revives = summary.revives.toLong()
                )
            ) + _guestMatches.value
            if (unlocked.isNotEmpty()) {
                _guestAchievements.value = _guestAchievements.value + unlocked.map { AchievementRecord(id = it, code = it) }
            }
            _lastResults.value = LastResultsState(
                summary = summary,
                newlyUnlockedAchievements = unlocked,
                xpEarned = totalXp,
                saveStatusMessage = "Guest Mode (local only · sign in with Google to save online)"
            )
            _activeEngine.value = null
            _screen.value = AppScreen.RESULTS
            return
        }

        _lastResults.value = LastResultsState(
            summary = summary,
            xpEarned = baseXp,
            saveStatusMessage = "Syncing match results..."
        )
        _activeEngine.value = null
        _screen.value = AppScreen.RESULTS

        viewModelScope.launch {
            val res = repository.recordMatchResult(
                userId = currentUserId,
                currentProfile = profile,
                mode = summary.mode.id,
                placement = summary.placement,
                totalPlayers = summary.totalPlayers,
                kills = summary.kills,
                damageDealt = summary.damageDealt,
                survivalSeconds = summary.survivalSeconds,
                revives = summary.revives,
                existingAchievementCodes = existingCodes
            )
            res.onSuccess { unlocked ->
                _lastResults.value = _lastResults.value?.copy(
                    newlyUnlockedAchievements = unlocked,
                    saveStatusMessage = "Synced to cloud progression"
                )
            }.onFailure { err ->
                _lastResults.value = _lastResults.value?.copy(
                    saveStatusMessage = "Sync failed: ${err.localizedMessage ?: "offline"}"
                )
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        matchmakingJob?.cancel()
        soundEngine.release()
    }

    companion object {
        private const val STOP_TIMEOUT_MS = 5000L

        fun defaultProfile(uid: String, displayName: String?): PlayerProfile = PlayerProfile(
            id = uid,
            userId = uid,
            callsign = DropzoneRepository.sanitizeCallsign(displayName ?: "Operator")
        )
    }
}
