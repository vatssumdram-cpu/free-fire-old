package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.TacticalSoundEngine
import com.example.data.DropzoneRepository
import com.example.data.LocalOfflineStore
import com.example.game.BattleRoyaleEngine
import com.example.game.MatchSummary
import com.example.model.AchievementRecord
import com.example.model.GameCatalog
import com.example.model.GameMode
import com.example.model.GraphicsProfile
import com.example.model.LeaderboardEntry
import com.example.model.MatchRecord
import com.example.model.PlayerProfile
import com.example.model.RankProgress
import com.example.model.SquadChatMessage
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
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
    LOADOUT(true),      // Vault (Clothes, Backpacks, All Weapons)
    OPERATORS(true),
    LEADERBOARDS(true), // 8-Tier Rank Ladder + Cloud Leaderboard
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
    val totalPlayers: Int = GameCatalog.TOTAL_PLAYERS,
    val secondsRemaining: Int = 4,
    val pingMs: Int = 24,
    val region: String = "INDIA-MUM"
)

data class LastResultsState(
    val summary: MatchSummary,
    val newlyUnlockedAchievements: List<String> = emptyList(),
    val xpEarned: Int = 0,
    val oldRank: RankProgress? = null,
    val newRank: RankProgress? = null,
    val rankedUp: Boolean = false,
    val saveStatusMessage: String? = null
)

class DropzoneViewModel(
    private val repository: DropzoneRepository?,
    private val offlineStore: LocalOfflineStore?,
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

    // Vault Clothes & Backpack selection (100% Free & persisted offline!)
    private val _selectedClothId = MutableStateFlow(offlineStore?.loadClothId() ?: GameCatalog.vaultClothes.first().id)
    val selectedClothId: StateFlow<String> = _selectedClothId.asStateFlow()

    private val _selectedBackpackId = MutableStateFlow(offlineStore?.loadBackpackId() ?: GameCatalog.vaultBackpacks.first().id)
    val selectedBackpackId: StateFlow<String> = _selectedBackpackId.asStateFlow()

    // 8-Tier Rank Points (LV.1 Bronze → LV.8 Legend)
    private val _rankPoints = MutableStateFlow(offlineStore?.loadRankPoints() ?: 0)
    val rankPoints: StateFlow<Int> = _rankPoints.asStateFlow()

    // 4-Player Lobby Squad Chat
    private var nextLobbyMsgId = 1
    private val _lobbySquadNames = MutableStateFlow(listOf("ARJUN", "KABIR", "PRIYA"))
    val lobbySquadNames: StateFlow<List<String>> = _lobbySquadNames.asStateFlow()

    private val _lobbySquadChat = MutableStateFlow(
        listOf(
            SquadChatMessage("lb_0", "ARJUN", "Squad ready! 40-player India Map lobby is open.", false, true),
            SquadChatMessage("lb_1", "PRIYA", "Let's land near Madhya Pradesh houses & grab guns!", false, true)
        )
    )
    val lobbySquadChat: StateFlow<List<SquadChatMessage>> = _lobbySquadChat.asStateFlow()

    // Prompt shown when a Guest taps Ranked 4-player mode
    private val _showRankedLoginDialog = MutableStateFlow(false)
    val showRankedLoginDialog: StateFlow<Boolean> = _showRankedLoginDialog.asStateFlow()

    // Local Guest profile (persisted via LocalOfflineStore)
    private val _guestProfile = MutableStateFlow(
        offlineStore?.loadGuestProfile(currentUserId, initialDisplayName ?: "Survivor")
            ?: defaultProfile(currentUserId, initialDisplayName ?: "Survivor")
    )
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
            val rating = 1000L + _rankPoints.value.toLong() + p.wins * 120L + p.kills * 18L
            UiState.Success(
                listOf(
                    LeaderboardEntry(
                        id = p.userId,
                        userId = p.userId,
                        callsign = "${p.callsign} (Offline Free)",
                        level = GameCatalog.rankForPoints(_rankPoints.value).tier.level.toLong(),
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

    fun dismissRankedLoginDialog() {
        _showRankedLoginDialog.value = false
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    private fun showToast(msg: String) {
        _toastMessage.value = msg
    }

    fun selectCloth(clothId: String) {
        _selectedClothId.value = clothId
        offlineStore?.saveClothId(clothId)
        val cloth = GameCatalog.clothById(clothId)
        showToast("Equipped ${cloth.name} (Free)")
    }

    fun selectBackpack(backpackId: String) {
        _selectedBackpackId.value = backpackId
        offlineStore?.saveBackpackId(backpackId)
        val bag = GameCatalog.backpackById(backpackId)
        showToast("Equipped ${bag.name} (Free)")
    }

    fun sendLobbySquadMessage(rawText: String, isQuickRadio: Boolean = false) {
        val text = rawText.trim().take(100)
        if (text.isEmpty()) return
        val callsign = currentProfileOrDefault().callsign.uppercase()
        val updated = _lobbySquadChat.value.toMutableList()
        updated.add(
            SquadChatMessage("lb_${nextLobbyMsgId++}", callsign, text, isMine = true, isQuickRadio = isQuickRadio)
        )
        val replyName = _lobbySquadNames.value[nextLobbyMsgId % _lobbySquadNames.value.size]
        val replyText = when {
            text.contains("house", ignoreCase = true) -> "Roger! Checking houses for AWM & AK-47."
            text.contains("medkit", ignoreCase = true) -> "I'll bring extra medkits in my pack!"
            text.contains("rush", ignoreCase = true) -> "Ready to push with our 4-player squad!"
            text.contains("zone", ignoreCase = true) -> "Moving to safe zone together!"
            else -> "Copy that, ready to drop on India Map!"
        }
        updated.add(
            SquadChatMessage("lb_${nextLobbyMsgId++}", replyName, replyText, isMine = false, isQuickRadio = true)
        )
        _lobbySquadChat.value = updated.takeLast(20)
    }

    fun selectMode(mode: GameMode) {
        if (mode.requiresLogin && isGuest) {
            _showRankedLoginDialog.value = true
            return
        }
        val firestoreMode = mode.firestoreMode
        if (isGuest || repository == null) {
            val next = _guestProfile.value.copy(selectedMode = mode.id)
            _guestProfile.value = next
            offlineStore?.saveGuestProfile(next)
            showToast("${mode.label} mode selected (40 Players)")
        } else {
            updateProfile(mapOf("selectedMode" to firestoreMode), "${mode.label} mode selected (40 Players)")
            // Also keep ranked intent locally when chosen
            _guestProfile.value = _guestProfile.value.copy(selectedMode = mode.id)
        }
        _screen.value = AppScreen.LOBBY
    }

    fun equipWeapon(slotIndex: Int, weaponId: String) {
        val wp = GameCatalog.weaponById(weaponId)
        if (isGuest || repository == null) {
            val next = if (slotIndex == 0) _guestProfile.value.copy(primaryWeaponId = weaponId)
            else _guestProfile.value.copy(secondaryWeaponId = weaponId)
            _guestProfile.value = next
            offlineStore?.saveGuestProfile(next)
            showToast("${wp.name} equipped (Free)")
        } else {
            val key = if (slotIndex == 0) "primaryWeaponId" else "secondaryWeaponId"
            updateProfile(mapOf(key to weaponId), "${wp.name} equipped (Free)")
        }
    }

    fun selectOperator(operatorId: String) {
        if (isGuest || repository == null) {
            val next = _guestProfile.value.copy(selectedOperatorId = operatorId)
            _guestProfile.value = next
            offlineStore?.saveGuestProfile(next)
            showToast("Character equipped")
        } else {
            updateProfile(mapOf("selectedOperatorId" to operatorId), "Character equipped")
        }
    }

    fun selectSkin(skinId: String) {
        if (isGuest || repository == null) {
            val next = _guestProfile.value.copy(selectedSkinId = skinId)
            _guestProfile.value = next
            offlineStore?.saveGuestProfile(next)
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
            val next = cur.copy(
                graphicsProfile = graphics?.id ?: cur.graphicsProfile,
                targetFps = targetFps?.toLong() ?: cur.targetFps,
                batterySaver = batterySaver ?: cur.batterySaver,
                masterVolume = masterVolume?.coerceIn(0, 100)?.toLong() ?: cur.masterVolume,
                sfxVolume = sfxVolume?.coerceIn(0, 100)?.toLong() ?: cur.sfxVolume,
                musicVolume = musicVolume?.coerceIn(0, 100)?.toLong() ?: cur.musicVolume,
                sensitivity = sensitivity?.coerceIn(10, 200)?.toLong() ?: cur.sensitivity,
                callsign = callsign?.let { DropzoneRepository.sanitizeCallsign(it) } ?: cur.callsign
            )
            _guestProfile.value = next
            offlineStore?.saveGuestProfile(next)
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
        val activeMode = GameMode.fromId(
            if (!isGuest && _guestProfile.value.selectedMode == GameMode.RANKED_SQUAD.id) GameMode.RANKED_SQUAD.id
            else currentProfileOrDefault().selectedMode
        )
        if (activeMode.requiresLogin && isGuest) {
            _showRankedLoginDialog.value = true
            return
        }
        matchmakingJob?.cancel()
        _screen.value = AppScreen.MATCHMAKING
        _matchmaking.value = MatchmakingState(active = true, foundPlayers = 4, totalPlayers = GameCatalog.TOTAL_PLAYERS, secondsRemaining = 3)
        matchmakingJob = viewModelScope.launch {
            val steps = listOf(3 to 14, 2 to 28, 1 to 40)
            for ((sec, players) in steps) {
                _matchmaking.value = _matchmaking.value.copy(foundPlayers = players, secondsRemaining = sec)
                delay(650L)
            }
            launchMatch(activeMode)
        }
    }

    fun cancelMatchmaking() {
        matchmakingJob?.cancel()
        matchmakingJob = null
        _matchmaking.value = MatchmakingState(active = false)
        _screen.value = AppScreen.LOBBY
    }

    private fun launchMatch(mode: GameMode) {
        val profile = currentProfileOrDefault()
        val masterVol = profile.masterVolume.toInt()
        val sfxVol = profile.sfxVolume.toInt()

        val engine = BattleRoyaleEngine(
            mode = mode,
            playerName = profile.callsign,
            primaryWeaponId = profile.primaryWeaponId,
            secondaryWeaponId = profile.secondaryWeaponId,
            equippedBackpackId = _selectedBackpackId.value,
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

        // Update 8-Tier Rank Points (LV.1–LV.8)
        val oldRp = _rankPoints.value
        val newRp = (oldRp + summary.rpDelta).coerceAtLeast(0)
        val oldRank = GameCatalog.rankForPoints(oldRp)
        val newRank = GameCatalog.rankForPoints(newRp)
        val rankedUp = newRank.tier.level > oldRank.tier.level
        _rankPoints.value = newRp
        offlineStore?.saveRankPoints(newRp)

        val baseXp = when {
            summary.placement == 1 -> 280
            summary.placement <= 5 -> 160
            summary.placement <= 15 -> 100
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
            val nextProfile = profile.copy(
                xp = newXp,
                level = GameCatalog.levelFromXp(newXp).toLong(),
                wins = profile.wins + if (summary.placement == 1) 1L else 0L,
                matchesPlayed = profile.matchesPlayed + 1L,
                kills = profile.kills + summary.kills,
                damageDealt = profile.damageDealt + summary.damageDealt,
                revives = profile.revives + summary.revives
            )
            _guestProfile.value = nextProfile
            offlineStore?.saveGuestProfile(nextProfile)

            _guestMatches.value = listOf(
                MatchRecord(
                    id = "offline_${System.currentTimeMillis()}",
                    mode = summary.mode.firestoreMode,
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
                oldRank = oldRank,
                newRank = newRank,
                rankedUp = rankedUp,
                saveStatusMessage = "Saved offline on device · Free play"
            )
            _activeEngine.value = null
            _screen.value = AppScreen.RESULTS
            return
        }

        _lastResults.value = LastResultsState(
            summary = summary,
            xpEarned = baseXp,
            oldRank = oldRank,
            newRank = newRank,
            rankedUp = rankedUp,
            saveStatusMessage = "Syncing match results..."
        )
        _activeEngine.value = null
        _screen.value = AppScreen.RESULTS

        viewModelScope.launch {
            val res = repository.recordMatchResult(
                userId = currentUserId,
                currentProfile = profile,
                mode = summary.mode.firestoreMode,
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
                    saveStatusMessage = "Synced to cloud & rank ladder"
                )
            }.onFailure { err ->
                _lastResults.value = _lastResults.value?.copy(
                    saveStatusMessage = "Saved locally (${err.localizedMessage ?: "offline"})"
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
            callsign = DropzoneRepository.sanitizeCallsign(displayName ?: "Survivor"),
            selectedMode = "SQUAD",
            primaryWeaponId = "m4a1",
            secondaryWeaponId = "mp40"
        )
    }
}
