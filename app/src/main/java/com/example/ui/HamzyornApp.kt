package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Games
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Games
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.GameCatalogItem
import com.example.data.GameKeys
import com.example.data.Lesson
import com.example.data.SoundEffects
import com.example.data.ThemePreferences
import com.example.data.reauthenticateWithGoogle
import com.example.data.signOutUser
import com.example.ui.components.GlassCard
import com.example.ui.components.gameAccentColor
import com.example.ui.components.gameIconFor
import com.example.ui.components.subjectIconFor
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.CompeteScreen
import com.example.ui.screens.GamesHubScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LearnScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.VaultScreen
import com.example.ui.screens.games.CurrentAffairsGameScreen
import com.example.ui.screens.games.GameArenaScreen
import com.example.ui.theme.CoralError
import com.example.ui.theme.ElectricBlue
import kotlinx.coroutines.launch

private enum class MainTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("Home", Icons.Rounded.Home, Icons.Outlined.Home),
    GAMES("Games", Icons.Rounded.Games, Icons.Outlined.Games),
    LEARN("Learn", Icons.Rounded.MenuBook, Icons.Outlined.MenuBook),
    COMPETE("Compete", Icons.Rounded.EmojiEvents, Icons.Outlined.EmojiEvents),
    PROFILE("Profile", Icons.Rounded.Person, Icons.Outlined.Person)
}

@Composable
fun HamzyornApp(
    viewModel: HamzyornViewModel,
    themePreferences: ThemePreferences,
    isDarkMode: Boolean,
    soundEnabled: Boolean,
    lastGameKey: String,
    lastLessonId: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    val soundEffects = remember { SoundEffects(context) }
    LaunchedEffect(soundEnabled) { soundEffects.enabled = soundEnabled }

    val profile by viewModel.userProfile.collectAsStateWithLifecycle()
    val games by viewModel.gamesCatalog.collectAsStateWithLifecycle()
    val lessons by viewModel.lessons.collectAsStateWithLifecycle()
    val questions by viewModel.quizQuestions.collectAsStateWithLifecycle()
    val leaderboard by viewModel.leaderboard.collectAsStateWithLifecycle()
    val scores by viewModel.userScores.collectAsStateWithLifecycle()
    val progress by viewModel.lessonProgress.collectAsStateWithLifecycle()
    val achievements by viewModel.achievements.collectAsStateWithLifecycle()
    val competitions by viewModel.competitions.collectAsStateWithLifecycle()
    val announcements by viewModel.announcements.collectAsStateWithLifecycle()
    val settings by viewModel.platformSettings.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()

    // Admin data (REAL Firestore records only — never mixed with local fallback data)
    val adminUsers by viewModel.adminUsers.collectAsStateWithLifecycle()
    val adminFeedback by viewModel.adminFeedback.collectAsStateWithLifecycle()
    val adminLogs by viewModel.adminActivityLogs.collectAsStateWithLifecycle()
    val cloudGames by viewModel.cloudGames.collectAsStateWithLifecycle()
    val cloudLessons by viewModel.cloudLessons.collectAsStateWithLifecycle()
    val cloudQuestions by viewModel.cloudQuizQuestions.collectAsStateWithLifecycle()
    val cloudCompetitions by viewModel.cloudCompetitions.collectAsStateWithLifecycle()
    val cloudAnnouncements by viewModel.cloudAnnouncements.collectAsStateWithLifecycle()
    val cloudSettingsRaw by viewModel.cloudSettingsRaw.collectAsStateWithLifecycle()
    val syncState by viewModel.syncState.collectAsStateWithLifecycle()
    val adminDataError by viewModel.adminDataError.collectAsStateWithLifecycle()
    val isDeletingAccount by viewModel.isDeletingAccount.collectAsStateWithLifecycle()

    // THE VAULT state
    val myVaultRequest by viewModel.myVaultRequest.collectAsStateWithLifecycle()
    val myVaultMember by viewModel.myVaultMember.collectAsStateWithLifecycle()
    val vaultPublishedItems by viewModel.vaultPublishedItems.collectAsStateWithLifecycle()
    val adminVaultRequests by viewModel.adminVaultRequests.collectAsStateWithLifecycle()
    val adminVaultMembers by viewModel.adminVaultMembers.collectAsStateWithLifecycle()
    val adminVaultItems by viewModel.adminVaultItems.collectAsStateWithLifecycle()
    val adminVaultLogs by viewModel.adminVaultLogs.collectAsStateWithLifecycle()

    // Current Affairs Challenge state
    val currentAffairsQuestions by viewModel.currentAffairsQuestions.collectAsStateWithLifecycle()
    val adminCurrentAffairsQuestions by viewModel.adminCurrentAffairsQuestions.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(MainTab.HOME) }
    var activeGame by remember { mutableStateOf<GameCatalogItem?>(null) }
    var selectedLesson by remember { mutableStateOf<Lesson?>(null) }
    var showAdminDashboard by remember { mutableStateOf(false) }
    var adminInitialTab by remember { mutableStateOf("OVERVIEW") }
    var showVault by remember { mutableStateOf(false) }
    var showSearchDialog by remember { mutableStateOf(false) }
    var showNotificationsDialog by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusMessage) {
        statusMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessage()
        }
    }

    val openGame: (GameCatalogItem) -> Unit = { game ->
        scope.launch { themePreferences.setLastGameKey(game.gameKey) }
        activeGame = game
    }

    val openLesson: (Lesson) -> Unit = { lesson ->
        scope.launch { themePreferences.setLastLessonId(lesson.id) }
        selectedLesson = lesson
        currentTab = MainTab.LEARN
    }

    val inFullOverlay = activeGame != null || showAdminDashboard || showVault

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val useRail = maxWidth >= 600.dp

            Row(modifier = Modifier.fillMaxSize()) {
                if (useRail && !inFullOverlay) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(modifier = Modifier.height(16.dp))
                        MainTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    currentTab = tab
                                    if (tab != MainTab.LEARN) selectedLesson = null
                                },
                                icon = {
                                    Icon(
                                        if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) }
                            )
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    // Suspended notice banner if applicable
                    if (profile?.isSuspended() == true) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(CoralError.copy(alpha = 0.2f))
                                .padding(12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "Your account is currently suspended. Contact ${settings.supportEmail} for assistance.",
                                style = MaterialTheme.typography.bodySmall,
                                color = CoralError
                            )
                        }
                    }

                    Box(modifier = Modifier.weight(1f)) {
                        when {
                            showAdminDashboard -> AdminDashboardScreen(
                                isVerifiedAdmin = viewModel.isVerifiedAdmin,
                                users = adminUsers,
                                games = cloudGames,
                                lessons = cloudLessons,
                                questions = cloudQuestions,
                                competitions = cloudCompetitions,
                                announcements = cloudAnnouncements,
                                feedbackReports = adminFeedback,
                                activityLogs = adminLogs,
                                settings = settings,
                                cloudSettingsConfigured = cloudSettingsRaw != null,
                                syncState = syncState,
                                adminDataError = adminDataError,
                                onToggleUserStatus = viewModel::adminToggleUserStatus,
                                onPublishAnnouncement = viewModel::adminPublishAnnouncement,
                                onDeleteAnnouncement = viewModel::adminRemoveAnnouncement,
                                onSaveLesson = viewModel::adminSaveLesson,
                                onDeleteLesson = viewModel::adminDeleteLesson,
                                onSaveQuestion = viewModel::adminSaveQuestion,
                                onDeleteQuestion = viewModel::adminDeleteQuestion,
                                onSaveGame = viewModel::adminSaveGame,
                                onDeleteGame = viewModel::adminDeleteGame,
                                onSaveCompetition = viewModel::adminSaveCompetition,
                                onDeleteCompetition = viewModel::adminDeleteCompetition,
                                onUpdateFeedbackStatus = viewModel::adminResolveFeedback,
                                onSaveSettings = viewModel::adminUpdateSettings,
                                onSeedCatalog = viewModel::adminSeedCatalog,
                                onDismissSyncState = viewModel::clearSyncState,
                                onDismissAdminError = viewModel::clearAdminError,
                                vaultRequests = adminVaultRequests,
                                vaultMembers = adminVaultMembers,
                                vaultItems = adminVaultItems,
                                vaultLogs = adminVaultLogs,
                                onApproveVaultRequest = viewModel::adminApproveVaultRequest,
                                onRejectVaultRequest = viewModel::adminRejectVaultRequest,
                                onRevokeVaultMember = viewModel::adminRevokeVaultMember,
                                onSaveVaultItem = viewModel::adminSaveVaultItem,
                                onDeleteVaultItem = viewModel::adminDeleteVaultItem,
                                currentAffairsQuestions = adminCurrentAffairsQuestions,
                                onSaveCurrentAffairsQuestion = viewModel::adminSaveCurrentAffairsQuestion,
                                onToggleCurrentAffairsPublished = viewModel::adminToggleCurrentAffairsPublished,
                                onDeleteCurrentAffairsQuestion = viewModel::adminDeleteCurrentAffairsQuestion,
                                onSeedCurrentAffairsBank = viewModel::adminSeedCurrentAffairsBank,
                                initialTab = adminInitialTab,
                                onBack = {
                                    showAdminDashboard = false
                                    adminInitialTab = "OVERVIEW"
                                }
                            )

                            showVault -> VaultScreen(
                                isVerifiedAdmin = viewModel.isVerifiedAdmin,
                                request = myVaultRequest,
                                member = myVaultMember,
                                items = vaultPublishedItems,
                                onSubmitRequest = viewModel::submitVaultAccessRequest,
                                onLogView = viewModel::logVaultView,
                                onSignOutVault = viewModel::logVaultSignOut,
                                onOpenAdminVault = {
                                    showVault = false
                                    adminInitialTab = "VAULT"
                                    showAdminDashboard = true
                                },
                                onShowMessage = viewModel::showMessage,
                                onExit = { showVault = false }
                            )

                            activeGame?.gameKey == GameKeys.CURRENT_AFFAIRS -> CurrentAffairsGameScreen(
                                questionBank = currentAffairsQuestions,
                                soundEffects = soundEffects,
                                soundEnabled = soundEnabled,
                                onToggleSound = {
                                    scope.launch { themePreferences.setSoundEnabled(!soundEnabled) }
                                },
                                onRecordResult = { res -> viewModel.completeGame(res) },
                                onExit = { activeGame = null }
                            )

                            activeGame != null -> GameArenaScreen(
                                game = activeGame!!,
                                allQuestions = questions,
                                soundEffects = soundEffects,
                                soundEnabled = soundEnabled,
                                onToggleSound = {
                                    scope.launch { themePreferences.setSoundEnabled(!soundEnabled) }
                                },
                                onRecordResult = { res -> viewModel.completeGame(res) },
                                onExit = { activeGame = null }
                            )

                            else -> when (currentTab) {
                                MainTab.HOME -> HomeScreen(
                                    profile = profile,
                                    games = games,
                                    lessons = lessons,
                                    leaderboard = leaderboard,
                                    announcements = announcements,
                                    settings = settings,
                                    lastGameKey = lastGameKey,
                                    lastLessonId = lastLessonId,
                                    onOpenGame = openGame,
                                    onOpenLesson = openLesson,
                                    onNavigateGames = { currentTab = MainTab.GAMES },
                                    onNavigateLearn = { currentTab = MainTab.LEARN },
                                    onNavigateCompete = { currentTab = MainTab.COMPETE },
                                    onOpenSearch = { showSearchDialog = true },
                                    onOpenNotifications = { showNotificationsDialog = true },
                                    onOpenVault = { showVault = true }
                                )

                                MainTab.GAMES -> GamesHubScreen(
                                    games = games,
                                    recentScores = scores,
                                    onOpenGame = openGame
                                )

                                MainTab.LEARN -> LearnScreen(
                                    lessons = lessons,
                                    progress = progress,
                                    selectedLesson = selectedLesson,
                                    onSelectLesson = { l ->
                                        selectedLesson = l
                                        l?.let { scope.launch { themePreferences.setLastLessonId(it.id) } }
                                    },
                                    onCompleteLesson = viewModel::completeLesson
                                )

                                MainTab.COMPETE -> CompeteScreen(
                                    currentUserId = viewModel.currentUserId,
                                    leaderboard = leaderboard,
                                    competitions = competitions,
                                    achievements = achievements,
                                    games = games,
                                    onOpenGame = openGame
                                )

                                MainTab.PROFILE -> ProfileScreen(
                                    profile = profile,
                                    isVerifiedAdmin = viewModel.isVerifiedAdmin,
                                    isDarkMode = isDarkMode,
                                    soundEnabled = soundEnabled,
                                    isDeletingAccount = isDeletingAccount,
                                    supportEmail = settings.supportEmail,
                                    onToggleDarkMode = { enabled ->
                                        scope.launch { themePreferences.setDarkMode(enabled) }
                                    },
                                    onToggleSound = { enabled ->
                                        scope.launch { themePreferences.setSoundEnabled(enabled) }
                                    },
                                    onToggleActivityConsent = { enabled ->
                                        viewModel.updateActivityTrackingConsent(enabled)
                                    },
                                    onUpdateProfile = { u, d -> viewModel.updateProfile(u, d, soundEnabled) },
                                    onSendFeedback = viewModel::sendFeedback,
                                    onOpenNotifications = { showNotificationsDialog = true },
                                    onOpenAdmin = { showAdminDashboard = true },
                                    onDeleteAccount = {
                                        scope.launch {
                                            val reauth = reauthenticateWithGoogle(context, credentialManager)
                                            if (reauth.isSuccess) {
                                                viewModel.deleteAccount {
                                                    signOutUser(credentialManager, scope)
                                                }
                                            } else {
                                                viewModel.showMessage(
                                                    "Account deletion cancelled or Google verification failed. No data was deleted."
                                                )
                                            }
                                        }
                                    },
                                    onLogout = {
                                        signOutUser(credentialManager, scope)
                                    }
                                )
                            }
                        }
                    }

                    if (!useRail && !inFullOverlay) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                        ) {
                            MainTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        currentTab = tab
                                        if (tab != MainTab.LEARN) selectedLesson = null
                                    },
                                    icon = {
                                        Icon(
                                            if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Back handler for non-Home tabs
    if (!inFullOverlay && currentTab != MainTab.HOME && selectedLesson == null) {
        BackHandler { currentTab = MainTab.HOME }
    }

    if (showSearchDialog) {
        var searchQuery by remember { mutableStateOf("") }
        val matchedGames = games.filter { it.active && (searchQuery.isBlank() || it.title.contains(searchQuery, true) || it.category.contains(searchQuery, true)) }.take(5)
        val matchedLessons = lessons.filter { it.published && (searchQuery.isBlank() || it.title.contains(searchQuery, true) || it.subject.contains(searchQuery, true)) }.take(5)
        AlertDialog(
            onDismissRequest = { showSearchDialog = false },
            title = { Text("Search Hamzyorn Play") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Games, subjects, lessons...") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyColumn(modifier = Modifier.height(260.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(matchedGames, key = { "g_${it.gameKey}" }) { g ->
                            GlassCard(
                                onClick = {
                                    showSearchDialog = false
                                    openGame(g)
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(gameIconFor(g.gameKey), contentDescription = null, tint = gameAccentColor(g.gameKey))
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(g.title, style = MaterialTheme.typography.titleSmall)
                                        Text("Game • ${g.category}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                        items(matchedLessons, key = { "l_${it.id}" }) { l ->
                            GlassCard(
                                onClick = {
                                    showSearchDialog = false
                                    openLesson(l)
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(subjectIconFor(l.subject), contentDescription = null, tint = ElectricBlue)
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(l.title, style = MaterialTheme.typography.titleSmall)
                                        Text("Lesson • ${l.subject}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSearchDialog = false }) { Text("Close") }
            }
        )
    }

    if (showNotificationsDialog) {
        AlertDialog(
            onDismissRequest = { showNotificationsDialog = false },
            title = { Text("Announcements") },
            text = {
                LazyColumn(modifier = Modifier.height(280.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(announcements, key = { it.id }) { a ->
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
                                Icon(Icons.Rounded.Campaign, contentDescription = null, tint = ElectricBlue)
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(a.title, style = MaterialTheme.typography.titleSmall)
                                    Text(a.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showNotificationsDialog = false }) { Text("Done") }
            }
        )
    }
}
