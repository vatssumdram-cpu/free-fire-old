package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.signOutUser
import com.example.data.DropzoneRepository
import com.example.data.LocalOfflineStore
import com.example.model.GameCatalog
import com.example.model.GameMode
import com.example.ui.components.DropzoneBottomBar
import com.example.ui.components.DropzoneNavRail
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BattleRoyaleGameScreen
import com.example.ui.screens.InventoryScreen
import com.example.ui.screens.LeaderboardScreen
import com.example.ui.screens.LobbyScreen
import com.example.ui.screens.MatchmakingScreen
import com.example.ui.screens.ModeSelectionScreen
import com.example.ui.screens.OperatorsScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ResultsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.DropzoneTheme
import com.example.ui.theme.FlareOrange
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.AppScreen
import com.example.viewmodel.DropzoneViewModel
import com.example.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            DropzoneTheme {
                DropzoneRoot()
            }
        }
    }
}

@Composable
private fun DropzoneRoot() {
    var showSplash by remember { mutableStateOf(true) }
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var guestMode by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
            if (auth.currentUser != null) guestMode = false
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    when {
        showSplash -> SplashScreen(onFinished = { showSplash = false })
        currentUser == null && !guestMode -> AuthScreen(
            onAuthSuccess = {
                guestMode = false
                currentUser = Firebase.auth.currentUser
            },
            onContinueAsGuest = { guestMode = true }
        )
        guestMode && currentUser == null -> {
            key("guest_session") {
                AuthenticatedDropzoneApp(
                    currentUserId = "guest_local",
                    initialDisplayName = "Survivor",
                    isGuest = true,
                    onExitGuest = { guestMode = false }
                )
            }
        }
        else -> {
            val uid = currentUser!!.uid
            val displayName = currentUser?.displayName
            key(uid) {
                AuthenticatedDropzoneApp(
                    currentUserId = uid,
                    initialDisplayName = displayName,
                    isGuest = false,
                    onExitGuest = {}
                )
            }
        }
    }
}

@Composable
private fun AuthenticatedDropzoneApp(
    currentUserId: String,
    initialDisplayName: String?,
    isGuest: Boolean,
    onExitGuest: () -> Unit
) {
    val vm: DropzoneViewModel = viewModel(
        key = if (isGuest) "guest_local" else currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) { "APPLICATION_KEY missing" }
                val offlineStore = LocalOfflineStore(app)
                if (isGuest) {
                    DropzoneViewModel(
                        repository = null,
                        offlineStore = offlineStore,
                        currentUserId = currentUserId,
                        initialDisplayName = initialDisplayName,
                        isGuest = true
                    )
                } else {
                    val databaseId = app.getString(R.string.firestore_database_id)
                    val db = FirebaseFirestore.getInstance(databaseId)
                    DropzoneViewModel(
                        repository = DropzoneRepository(db),
                        offlineStore = offlineStore,
                        currentUserId = currentUserId,
                        initialDisplayName = initialDisplayName,
                        isGuest = false
                    )
                }
            }
        }
    )

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val screen by vm.screen.collectAsStateWithLifecycle()
    val profileState by vm.profileState.collectAsStateWithLifecycle()
    val matchesState by vm.matchesState.collectAsStateWithLifecycle()
    val achievementsState by vm.achievementsState.collectAsStateWithLifecycle()
    val leaderboardState by vm.leaderboardState.collectAsStateWithLifecycle()
    val matchmaking by vm.matchmaking.collectAsStateWithLifecycle()
    val activeEngine by vm.activeEngine.collectAsStateWithLifecycle()
    val lastResults by vm.lastResults.collectAsStateWithLifecycle()
    val toastMsg by vm.toastMessage.collectAsStateWithLifecycle()
    val selectedClothId by vm.selectedClothId.collectAsStateWithLifecycle()
    val selectedBackpackId by vm.selectedBackpackId.collectAsStateWithLifecycle()
    val rankPoints by vm.rankPoints.collectAsStateWithLifecycle()
    val squadNames by vm.lobbySquadNames.collectAsStateWithLifecycle()
    val squadChat by vm.lobbySquadChat.collectAsStateWithLifecycle()
    val showRankedLoginDialog by vm.showRankedLoginDialog.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(toastMsg) {
        val msg = toastMsg ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        vm.clearToast()
    }

    if (showRankedLoginDialog) {
        AlertDialog(
            onDismissRequest = { vm.dismissRankedLoginDialog() },
            containerColor = CarbonSurface,
            title = { Text("Login Required for Ranked", color = FlareOrange, style = MaterialTheme.typography.titleLarge) },
            text = {
                Text(
                    "To play Ranked 4-Player Squad matches and upgrade through Rank Levels 1–8 with cloud sync, sign in with Google (or configure Facebook in Firebase Console). Free offline India Map matches remain playable anytime!",
                    color = TextSecondary,
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        vm.dismissRankedLoginDialog()
                        onExitGuest()
                    }
                ) {
                    Text("GO TO LOGIN", color = FlareOrange, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { vm.dismissRankedLoginDialog() }) {
                    Text("KEEP PLAYING FREE", color = TextPrimary)
                }
            }
        )
    }

    if (screen == AppScreen.IN_GAME && activeEngine != null) {
        val profile = (profileState as? UiState.Success)?.data
            ?: DropzoneViewModel.defaultProfile(currentUserId, initialDisplayName)
        val cloth = GameCatalog.clothById(selectedClothId)
        val bag = GameCatalog.backpackById(selectedBackpackId)
        BattleRoyaleGameScreen(
            engine = activeEngine!!,
            targetFps = profile.targetFps.toInt(),
            clothPrimaryHex = cloth.primaryHex,
            backpackColorHex = bag.colorHex,
            onMatchComplete = { summary -> vm.onMatchFinished(summary) }
        )
        return
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(ObsidianVoid)) {
        val useNavRail = maxWidth >= 600.dp
        val showChrome = screen.isTopLevelTab

        Row(modifier = Modifier.fillMaxSize()) {
            if (useNavRail && showChrome) {
                DropzoneNavRail(currentScreen = screen, onSelect = { vm.navigateTo(it) })
            }

            Scaffold(
                containerColor = ObsidianVoid,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    if (!useNavRail && showChrome) {
                        DropzoneBottomBar(currentScreen = screen, onSelect = { vm.navigateTo(it) })
                    }
                },
                modifier = Modifier.weight(1f)
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.TopCenter
                ) {
                    val contentModifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = if (useNavRail) 1280.dp else 640.dp)

                    when (val pState = profileState) {
                        is UiState.Loading -> {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = FlareOrange)
                            }
                        }
                        is UiState.Error -> {
                            Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                                Text(pState.message, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.error)
                            }
                        }
                        is UiState.Success -> {
                            val profile = pState.data
                            val matches = (matchesState as? UiState.Success)?.data.orEmpty()
                            val achievements = (achievementsState as? UiState.Success)?.data.orEmpty()

                            Box(modifier = contentModifier) {
                                when (screen) {
                                    AppScreen.LOBBY -> LobbyScreen(
                                        profile = profile,
                                        selectedClothId = selectedClothId,
                                        selectedBackpackId = selectedBackpackId,
                                        rankPoints = rankPoints,
                                        squadNames = squadNames,
                                        squadChat = squadChat,
                                        onSendSquadChat = { msg, q -> vm.sendLobbySquadMessage(msg, q) },
                                        onDeploy = { vm.startMatchmaking() },
                                        onOpenModeSelect = { vm.navigateTo(AppScreen.MODE_SELECT) },
                                        onOpenLoadout = { vm.navigateTo(AppScreen.LOADOUT) },
                                        onOpenOperators = { vm.navigateTo(AppScreen.OPERATORS) },
                                        onOpenSettings = { vm.navigateTo(AppScreen.SETTINGS) },
                                        isGuest = isGuest
                                    )
                                    AppScreen.MODE_SELECT -> ModeSelectionScreen(
                                        selectedModeId = profile.selectedMode,
                                        isGuest = isGuest,
                                        onSelectMode = { vm.selectMode(it) },
                                        onBack = { vm.navigateBack() }
                                    )
                                    AppScreen.MATCHMAKING -> MatchmakingScreen(
                                        mode = GameMode.fromId(profile.selectedMode),
                                        state = matchmaking,
                                        onCancel = { vm.cancelMatchmaking() }
                                    )
                                    AppScreen.LOADOUT -> InventoryScreen(
                                        profile = profile,
                                        selectedClothId = selectedClothId,
                                        selectedBackpackId = selectedBackpackId,
                                        onEquipCloth = { vm.selectCloth(it) },
                                        onEquipBackpack = { vm.selectBackpack(it) },
                                        onEquipWeapon = { slot, id -> vm.equipWeapon(slot, id) }
                                    )
                                    AppScreen.OPERATORS -> OperatorsScreen(
                                        profile = profile,
                                        onSelectOperator = { vm.selectOperator(it) },
                                        onSelectSkin = { vm.selectSkin(it) }
                                    )
                                    AppScreen.LEADERBOARDS -> LeaderboardScreen(
                                        currentUserId = currentUserId,
                                        rankPoints = rankPoints,
                                        leaderboardState = leaderboardState
                                    )
                                    AppScreen.PROFILE -> ProfileScreen(
                                        profile = profile,
                                        matches = matches,
                                        achievements = achievements,
                                        onOpenSettings = { vm.navigateTo(AppScreen.SETTINGS) },
                                        onSignOut = {
                                            if (isGuest) onExitGuest()
                                            else signOutUser(credentialManager = credentialManager, scope = scope)
                                        }
                                    )
                                    AppScreen.SETTINGS -> SettingsScreen(
                                        profile = profile,
                                        onUpdateSettings = { g, fps, bat, mv, sv, mus, sens, cs ->
                                            vm.updateSettings(g, fps, bat, mv, sv, mus, sens, cs)
                                        },
                                        onBack = { vm.navigateBack() }
                                    )
                                    AppScreen.RESULTS -> {
                                        val res = lastResults
                                        if (res != null) {
                                            ResultsScreen(
                                                results = res,
                                                onPlayAgain = { vm.startMatchmaking() },
                                                onBackToLobby = { vm.navigateTo(AppScreen.LOBBY) }
                                            )
                                        } else {
                                            LobbyScreen(
                                                profile = profile,
                                                selectedClothId = selectedClothId,
                                                selectedBackpackId = selectedBackpackId,
                                                rankPoints = rankPoints,
                                                squadNames = squadNames,
                                                squadChat = squadChat,
                                                onSendSquadChat = { msg, q -> vm.sendLobbySquadMessage(msg, q) },
                                                onDeploy = { vm.startMatchmaking() },
                                                onOpenModeSelect = { vm.navigateTo(AppScreen.MODE_SELECT) },
                                                onOpenLoadout = { vm.navigateTo(AppScreen.LOADOUT) },
                                                onOpenOperators = { vm.navigateTo(AppScreen.OPERATORS) },
                                                onOpenSettings = { vm.navigateTo(AppScreen.SETTINGS) },
                                                isGuest = isGuest
                                            )
                                        }
                                    }
                                    AppScreen.IN_GAME -> Unit
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
