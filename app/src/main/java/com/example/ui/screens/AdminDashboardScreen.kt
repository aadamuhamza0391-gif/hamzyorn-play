package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.ActivityLog
import com.example.data.Announcement
import com.example.data.Competition
import com.example.data.CurrentAffairsQuestion
import com.example.data.FeedbackReport
import com.example.data.GameCatalogItem
import com.example.data.Lesson
import com.example.data.PlatformSettings
import com.example.data.QuizQuestion
import com.example.data.StarterContent
import com.example.data.SyncUiState
import com.example.data.UserProfile
import com.example.data.VaultItem
import com.example.data.VaultLog
import com.example.data.VaultMember
import com.example.data.VaultRequest
import com.example.ui.components.GlassCard
import com.example.ui.theme.CoralError
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.NeonMint
import com.example.ui.theme.StreakOrange
import com.example.ui.theme.VictoryGold

@Composable
fun AdminDashboardScreen(
    isVerifiedAdmin: Boolean,
    users: List<UserProfile>,
    games: List<GameCatalogItem>,
    lessons: List<Lesson>,
    questions: List<QuizQuestion>,
    competitions: List<Competition>,
    announcements: List<Announcement>,
    feedbackReports: List<FeedbackReport>,
    activityLogs: List<ActivityLog>,
    settings: PlatformSettings,
    cloudSettingsConfigured: Boolean,
    syncState: SyncUiState,
    adminDataError: String?,
    onToggleUserStatus: (UserProfile) -> Unit,
    onPublishAnnouncement: (String, String, String, Boolean) -> Unit,
    onDeleteAnnouncement: (String) -> Unit,
    onSaveLesson: (Lesson) -> Unit,
    onDeleteLesson: (String) -> Unit,
    onSaveQuestion: (QuizQuestion) -> Unit,
    onDeleteQuestion: (String) -> Unit,
    onSaveGame: (GameCatalogItem) -> Unit,
    onDeleteGame: (String) -> Unit,
    onSaveCompetition: (Competition) -> Unit,
    onDeleteCompetition: (String) -> Unit,
    onUpdateFeedbackStatus: (String, String) -> Unit,
    onSaveSettings: (PlatformSettings) -> Unit,
    onSeedCatalog: () -> Unit,
    onDismissSyncState: () -> Unit,
    onDismissAdminError: () -> Unit,
    vaultRequests: List<VaultRequest> = emptyList(),
    vaultMembers: List<VaultMember> = emptyList(),
    vaultItems: List<VaultItem> = emptyList(),
    vaultLogs: List<VaultLog> = emptyList(),
    onApproveVaultRequest: (VaultRequest, String) -> Unit = { _, _ -> },
    onRejectVaultRequest: (VaultRequest, String) -> Unit = { _, _ -> },
    onRevokeVaultMember: (String, String, String) -> Unit = { _, _, _ -> },
    onSaveVaultItem: (VaultItem) -> Unit = {},
    onDeleteVaultItem: (String, String) -> Unit = { _, _ -> },
    currentAffairsQuestions: List<CurrentAffairsQuestion> = emptyList(),
    onSaveCurrentAffairsQuestion: (CurrentAffairsQuestion) -> Unit = {},
    onToggleCurrentAffairsPublished: (String, Boolean) -> Unit = { _, _ -> },
    onDeleteCurrentAffairsQuestion: (String) -> Unit = {},
    onSeedCurrentAffairsBank: () -> Unit = {},
    initialTab: String = "OVERVIEW",
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    if (!isVerifiedAdmin) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            GlassCard(borderColor = CoralError, modifier = Modifier.padding(24.dp)) {
                Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Access Denied", style = MaterialTheme.typography.headlineMedium, color = CoralError)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Administrator authorization required.", style = MaterialTheme.typography.bodyMedium)
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(onClick = onBack) { Text("Return") }
                }
            }
        }
        return
    }

    var tab by remember(initialTab) { mutableStateOf(initialTab) }
    var showAnnouncementDialog by remember { mutableStateOf(false) }
    var showLessonDialog by remember { mutableStateOf(false) }
    var showQuestionDialog by remember { mutableStateOf(false) }
    var showCompetitionDialog by remember { mutableStateOf(false) }
    var showGameDialog by remember { mutableStateOf(false) }

    val tabs = listOf(
        "OVERVIEW" to "Overview",
        "CURRENT_AFFAIRS" to "Current Affairs",
        "VAULT" to "The Vault",
        "USERS" to "Users",
        "GAMES" to "Games",
        "LEARN" to "Lessons",
        "QUIZ" to "Quizzes",
        "COMPS" to "Competitions",
        "NEWS" to "Broadcasts",
        "REPORTS" to "Reports",
        "SETTINGS" to "Settings"
    )

    val activeUsers = users.count { !it.isSuspended() }
    val suspendedUsers = users.count { it.isSuspended() }
    val totalGamesPlayed = users.sumOf { it.gamesPlayed }
    val totalLessonsDone = users.sumOf { it.lessonsCompleted }
    val openReports = feedbackReports.count { it.status == "OPEN" }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 820.dp)
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = VictoryGold)
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Admin Console", style = MaterialTheme.typography.titleLarge, color = VictoryGold)
                    Text("Hamzyorn Play Control Center", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(tabs) { (key, label) ->
                    FilterChip(
                        selected = tab == key,
                        onClick = { tab = key },
                        label = { Text(label) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (tab == "VAULT") {
                VaultAdminTab(
                    requests = vaultRequests,
                    members = vaultMembers,
                    items = vaultItems,
                    logs = vaultLogs,
                    onApproveRequest = onApproveVaultRequest,
                    onRejectRequest = onRejectVaultRequest,
                    onRevokeMember = onRevokeVaultMember,
                    onSaveItem = onSaveVaultItem,
                    onDeleteItem = onDeleteVaultItem
                )
            } else if (tab == "CURRENT_AFFAIRS") {
                CurrentAffairsAdminTab(
                    questions = currentAffairsQuestions,
                    onSaveQuestion = onSaveCurrentAffairsQuestion,
                    onTogglePublished = onToggleCurrentAffairsPublished,
                    onDeleteQuestion = onDeleteCurrentAffairsQuestion,
                    onSeedStarterBank = onSeedCurrentAffairsBank
                )
            } else LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (tab) {
                    "OVERVIEW" -> {
                        if (adminDataError != null) {
                            item {
                                GlassCard(
                                    borderColor = CoralError.copy(alpha = 0.7f),
                                    containerColor = CoralError.copy(alpha = 0.12f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = CoralError)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "Database read error: $adminDataError",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = CoralError,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(onClick = onDismissAdminError) {
                                            Icon(Icons.Rounded.Close, contentDescription = "Dismiss error", tint = CoralError)
                                        }
                                    }
                                }
                            }
                        }
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                AdminStatCard("Registered", users.size.toString(), ElectricBlue, Modifier.weight(1f))
                                AdminStatCard("Active", activeUsers.toString(), NeonMint, Modifier.weight(1f))
                                AdminStatCard("Suspended", suspendedUsers.toString(), CoralError, Modifier.weight(1f))
                            }
                        }
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                AdminStatCard("Games Played", totalGamesPlayed.toString(), StreakOrange, Modifier.weight(1f))
                                AdminStatCard("Lessons Done", totalLessonsDone.toString(), ElectricBlue, Modifier.weight(1f))
                                AdminStatCard("Open Reports", openReports.toString(), VictoryGold, Modifier.weight(1f))
                            }
                        }
                        item {
                            GlassCard(
                                borderColor = ElectricBlue.copy(alpha = 0.4f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        "Live Cloud Database Records",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = ElectricBlue
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        CloudCountChip("Games", games.size, StarterContent.games.size, Modifier.weight(1f))
                                        CloudCountChip("Lessons", lessons.size, StarterContent.lessons.size, Modifier.weight(1f))
                                        CloudCountChip("Quizzes", questions.size, StarterContent.quizQuestions.size, Modifier.weight(1f))
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        CloudCountChip("Challenges", competitions.size, StarterContent.competitions.size, Modifier.weight(1f))
                                        CloudCountChip("Broadcasts", announcements.size, StarterContent.announcements.size, Modifier.weight(1f))
                                        CloudCountChip("Settings", if (cloudSettingsConfigured) 1 else 0, 1, Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                        item {
                            val isSyncing = syncState is SyncUiState.Syncing
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = onSeedCatalog,
                                    enabled = !isSyncing,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("sync_starter_catalog_button"),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ElectricBlue,
                                        contentColor = Color(0xFF031824),
                                        disabledContainerColor = ElectricBlue.copy(alpha = 0.55f),
                                        disabledContentColor = Color(0xFF031824)
                                    )
                                ) {
                                    if (isSyncing) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            color = Color(0xFF031824),
                                            strokeWidth = 2.2.dp
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text("Syncing Starter Catalog...")
                                    } else {
                                        Icon(Icons.Rounded.CloudUpload, contentDescription = null)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Sync Starter Catalog to Cloud Database")
                                    }
                                }

                                if (isSyncing) {
                                    LinearProgressIndicator(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(4.dp)),
                                        color = ElectricBlue
                                    )
                                    Text(
                                        (syncState as SyncUiState.Syncing).message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                when (syncState) {
                                    is SyncUiState.Success -> {
                                        GlassCard(
                                            borderColor = NeonMint.copy(alpha = 0.65f),
                                            containerColor = NeonMint.copy(alpha = 0.12f),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("sync_success_banner")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(12.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(Icons.Rounded.CheckCircle, contentDescription = "Sync succeeded", tint = NeonMint)
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    text = syncState.summary,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = NeonMint,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                IconButton(onClick = onDismissSyncState) {
                                                    Icon(Icons.Rounded.Close, contentDescription = "Dismiss status", tint = NeonMint)
                                                }
                                            }
                                        }
                                    }

                                    is SyncUiState.Error -> {
                                        GlassCard(
                                            borderColor = CoralError.copy(alpha = 0.7f),
                                            containerColor = CoralError.copy(alpha = 0.12f),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("sync_error_banner")
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(12.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(Icons.Rounded.ErrorOutline, contentDescription = "Sync failed", tint = CoralError)
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                    Text(
                                                        text = syncState.message,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = CoralError,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    IconButton(onClick = onDismissSyncState) {
                                                        Icon(Icons.Rounded.Close, contentDescription = "Dismiss error", tint = CoralError)
                                                    }
                                                }
                                                OutlinedButton(onClick = onSeedCatalog) {
                                                    Text("Retry Sync")
                                                }
                                            }
                                        }
                                    }

                                    else -> Unit
                                }
                            }
                        }
                        item {
                            Text("Recent Activity", style = MaterialTheme.typography.titleMedium)
                        }
                        if (activityLogs.isEmpty()) {
                            item {
                                Text(
                                    "No user or administrator activity logged in the cloud database yet.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            items(activityLogs.take(20), key = { it.id.ifBlank { it.hashCode().toString() } }) { log ->
                                GlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("${log.username} • ${log.eventType}", style = MaterialTheme.typography.labelLarge, color = ElectricBlue)
                                            Text(log.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    "USERS" -> {
                        items(users, key = { it.userId }) { u ->
                            GlassCard(
                                borderColor = if (u.isSuspended()) CoralError.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(u.displayName, style = MaterialTheme.typography.titleSmall)
                                        Text("@${u.username} • ${u.uniqueCode}", style = MaterialTheme.typography.labelSmall, color = ElectricBlue)
                                        Text(
                                            "LVL ${u.level} • ${u.totalPoints} pts • ${u.gamesPlayed} games • ${u.status}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (u.isSuspended()) CoralError else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    OutlinedButton(onClick = { onToggleUserStatus(u) }) {
                                        Text(if (u.isSuspended()) "Reactivate" else "Suspend")
                                    }
                                }
                            }
                        }
                    }

                    "GAMES" -> {
                        item {
                            Button(onClick = { showGameDialog = true }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
                                Icon(Icons.Rounded.Add, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Add / Update Game")
                            }
                        }
                        if (games.isEmpty()) {
                            item {
                                Text(
                                    "No games in the cloud database yet. Tap \"Sync Starter Catalog to Cloud Database\" on Overview or add a game above.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            items(games, key = { it.id.ifBlank { it.gameKey } }) { g ->
                                GlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(g.title, style = MaterialTheme.typography.titleSmall)
                                            Text("${g.category} • ${if (g.active) "Active" else "Hidden"}", style = MaterialTheme.typography.labelSmall, color = ElectricBlue)
                                        }
                                        Switch(checked = g.active, onCheckedChange = { onSaveGame(g.copy(active = it)) })
                                        IconButton(onClick = { onDeleteGame(g.id.ifBlank { g.gameKey }) }) {
                                            Icon(Icons.Rounded.Delete, contentDescription = "Delete game", tint = CoralError)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    "LEARN" -> {
                        item {
                            Button(onClick = { showLessonDialog = true }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
                                Icon(Icons.Rounded.Add, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Create & Publish Lesson")
                            }
                        }
                        if (lessons.isEmpty()) {
                            item {
                                Text(
                                    "No lessons in the cloud database yet. Sync the starter catalog on Overview or create one above.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            items(lessons, key = { it.id }) { l ->
                                GlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(l.title, style = MaterialTheme.typography.titleSmall)
                                            Text("${l.subject} • ${l.difficulty} • +${l.xpReward} XP", style = MaterialTheme.typography.labelSmall, color = NeonMint)
                                        }
                                        IconButton(onClick = { onDeleteLesson(l.id) }) {
                                            Icon(Icons.Rounded.Delete, contentDescription = "Delete lesson", tint = CoralError)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    "QUIZ" -> {
                        item {
                            Button(onClick = { showQuestionDialog = true }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
                                Icon(Icons.Rounded.Add, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Add Quiz Question")
                            }
                        }
                        if (questions.isEmpty()) {
                            item {
                                Text(
                                    "No quiz questions in the cloud database yet. Sync the starter catalog on Overview or add one above.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            items(questions, key = { it.id }) { q ->
                                GlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(q.subject, style = MaterialTheme.typography.labelSmall, color = ElectricBlue)
                                            Text(q.prompt, style = MaterialTheme.typography.bodyMedium)
                                        }
                                        IconButton(onClick = { onDeleteQuestion(q.id) }) {
                                            Icon(Icons.Rounded.Delete, contentDescription = "Delete question", tint = CoralError)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    "COMPS" -> {
                        item {
                            Button(onClick = { showCompetitionDialog = true }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
                                Icon(Icons.Rounded.Add, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Create Competition")
                            }
                        }
                        if (competitions.isEmpty()) {
                            item {
                                Text(
                                    "No competitions in the cloud database yet. Sync the starter catalog on Overview or create one above.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            items(competitions, key = { it.id }) { c ->
                                GlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(c.title, style = MaterialTheme.typography.titleSmall)
                                            Text("${c.period} • Target ${c.targetScore} • +${c.xpReward} XP", style = MaterialTheme.typography.labelSmall, color = StreakOrange)
                                        }
                                        IconButton(onClick = { onDeleteCompetition(c.id) }) {
                                            Icon(Icons.Rounded.Delete, contentDescription = "Delete competition", tint = CoralError)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    "NEWS" -> {
                        item {
                            Button(onClick = { showAnnouncementDialog = true }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
                                Icon(Icons.Rounded.Add, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Send Announcement")
                            }
                        }
                        if (announcements.isEmpty()) {
                            item {
                                Text(
                                    "No broadcasts published in the cloud database yet. Sync the starter catalog on Overview or send one above.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            items(announcements, key = { it.id }) { a ->
                                GlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(a.title, style = MaterialTheme.typography.titleSmall)
                                            Text(a.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        IconButton(onClick = { onDeleteAnnouncement(a.id) }) {
                                            Icon(Icons.Rounded.Delete, contentDescription = "Delete announcement", tint = CoralError)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    "REPORTS" -> {
                        if (feedbackReports.isEmpty()) {
                            item {
                                Text("No feedback or reports submitted yet.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        } else {
                            items(feedbackReports, key = { it.id }) { r ->
                                GlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text("${r.username} • ${r.category}", style = MaterialTheme.typography.labelLarge, color = ElectricBlue)
                                            Text(r.status, style = MaterialTheme.typography.labelSmall, color = if (r.status == "RESOLVED") NeonMint else VictoryGold)
                                        }
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(r.message, style = MaterialTheme.typography.bodyMedium)
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedButton(onClick = { onUpdateFeedbackStatus(r.id, "REVIEWED") }) { Text("Review") }
                                            Button(onClick = { onUpdateFeedbackStatus(r.id, "RESOLVED") }) { Text("Resolve") }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    "SETTINGS" -> {
                        item {
                            var welcome by remember(settings) { mutableStateOf(settings.welcomeMessage) }
                            var dailyKey by remember(settings) { mutableStateOf(settings.dailyChallengeGameKey) }
                            var bonusXp by remember(settings) { mutableStateOf(settings.dailyChallengeBonusXp.toString()) }
                            var email by remember(settings) { mutableStateOf(settings.supportEmail) }
                            var maintenance by remember(settings) { mutableStateOf(settings.maintenanceMode) }

                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("Platform Settings", style = MaterialTheme.typography.titleMedium)
                                    OutlinedTextField(welcome, { welcome = it }, label = { Text("Home Welcome Message") }, modifier = Modifier.fillMaxWidth())
                                    OutlinedTextField(dailyKey, { dailyKey = it }, label = { Text("Daily Challenge Game Key") }, modifier = Modifier.fillMaxWidth())
                                    OutlinedTextField(bonusXp, { bonusXp = it.filter(Char::isDigit) }, label = { Text("Daily Bonus XP") }, modifier = Modifier.fillMaxWidth())
                                    OutlinedTextField(email, { email = it }, label = { Text("Support Email") }, modifier = Modifier.fillMaxWidth())
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                        Text("Maintenance Mode", modifier = Modifier.weight(1f))
                                        Switch(maintenance, { maintenance = it })
                                    }
                                    Button(
                                        onClick = {
                                            onSaveSettings(
                                                settings.copy(
                                                    welcomeMessage = welcome,
                                                    dailyChallengeGameKey = dailyKey,
                                                    dailyChallengeBonusXp = bonusXp.toLongOrNull() ?: 120L,
                                                    supportEmail = email,
                                                    maintenanceMode = maintenance
                                                )
                                            )
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Text("Save Platform Settings")
                                    }
                                }
                            }
                        }
                    }
                }
                item { Spacer(modifier = Modifier.height(24.dp)) }
            }
        }
    }

    if (showAnnouncementDialog) {
        var title by remember { mutableStateOf("") }
        var msg by remember { mutableStateOf("") }
        var pinned by remember { mutableStateOf(true) }
        AlertDialog(
            onDismissRequest = { showAnnouncementDialog = false },
            title = { Text("New Announcement") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(title, { title = it }, label = { Text("Title") })
                    OutlinedTextField(msg, { msg = it }, label = { Text("Message") }, minLines = 2)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(pinned, { pinned = it })
                        Text("Pin to top")
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onPublishAnnouncement(title, msg, "NEWS", pinned)
                        showAnnouncementDialog = false
                    },
                    enabled = title.length >= 2 && msg.length >= 4
                ) { Text("Publish") }
            },
            dismissButton = { TextButton({ showAnnouncementDialog = false }) { Text("Cancel") } }
        )
    }

    if (showLessonDialog) {
        var subject by remember { mutableStateOf("Mathematics") }
        var title by remember { mutableStateOf("") }
        var summary by remember { mutableStateOf("") }
        var content by remember { mutableStateOf("") }
        var prompt by remember { mutableStateOf("") }
        var answer by remember { mutableStateOf("") }
        var explanation by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showLessonDialog = false },
            title = { Text("Publish Lesson") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(subject, { subject = it }, label = { Text("Subject") }, singleLine = true)
                    OutlinedTextField(title, { title = it }, label = { Text("Title") }, singleLine = true)
                    OutlinedTextField(summary, { summary = it }, label = { Text("Summary") }, singleLine = true)
                    OutlinedTextField(content, { content = it }, label = { Text("Content") }, minLines = 2)
                    OutlinedTextField(prompt, { prompt = it }, label = { Text("Practice Question") }, singleLine = true)
                    OutlinedTextField(answer, { answer = it }, label = { Text("Practice Answer") }, singleLine = true)
                    OutlinedTextField(explanation, { explanation = it }, label = { Text("Explanation") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveLesson(
                            Lesson(
                                subject = subject,
                                title = title,
                                summary = summary.ifBlank { title },
                                content = content.ifBlank { "Lesson content." },
                                practicePrompt = prompt.ifBlank { "Review the key concept." },
                                practiceAnswer = answer.ifBlank { "ok" },
                                explanation = explanation.ifBlank { "Well done!" }
                            )
                        )
                        showLessonDialog = false
                    },
                    enabled = title.length >= 2 && subject.length >= 2
                ) { Text("Publish") }
            },
            dismissButton = { TextButton({ showLessonDialog = false }) { Text("Cancel") } }
        )
    }

    if (showQuestionDialog) {
        var subject by remember { mutableStateOf("General Knowledge") }
        var category by remember { mutableStateOf("general_knowledge") }
        var prompt by remember { mutableStateOf("") }
        var optA by remember { mutableStateOf("") }
        var optB by remember { mutableStateOf("") }
        var optC by remember { mutableStateOf("") }
        var optD by remember { mutableStateOf("") }
        var explanation by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showQuestionDialog = false },
            title = { Text("Add Quiz Question") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(subject, { subject = it }, label = { Text("Subject") }, singleLine = true)
                    OutlinedTextField(prompt, { prompt = it }, label = { Text("Question") }, singleLine = true)
                    OutlinedTextField(optA, { optA = it }, label = { Text("Option A (Correct)") }, singleLine = true)
                    OutlinedTextField(optB, { optB = it }, label = { Text("Option B") }, singleLine = true)
                    OutlinedTextField(optC, { optC = it }, label = { Text("Option C") }, singleLine = true)
                    OutlinedTextField(optD, { optD = it }, label = { Text("Option D") }, singleLine = true)
                    OutlinedTextField(explanation, { explanation = it }, label = { Text("Explanation") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveQuestion(
                            QuizQuestion(
                                subject = subject,
                                category = category,
                                prompt = prompt,
                                options = listOf(optA, optB, optC, optD).filter { it.isNotBlank() },
                                correctIndex = 0L,
                                explanation = explanation.ifBlank { "Option A is correct." },
                                difficulty = "EASY"
                            )
                        )
                        showQuestionDialog = false
                    },
                    enabled = prompt.length >= 4 && optA.isNotBlank() && optB.isNotBlank()
                ) { Text("Save") }
            },
            dismissButton = { TextButton({ showQuestionDialog = false }) { Text("Cancel") } }
        )
    }

    if (showCompetitionDialog) {
        var title by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var gameKey by remember { mutableStateOf("math_challenge") }
        var target by remember { mutableStateOf("100") }
        AlertDialog(
            onDismissRequest = { showCompetitionDialog = false },
            title = { Text("Create Competition") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(title, { title = it }, label = { Text("Title") })
                    OutlinedTextField(desc, { desc = it }, label = { Text("Description") })
                    OutlinedTextField(gameKey, { gameKey = it }, label = { Text("Game Key") })
                    OutlinedTextField(target, { target = it.filter(Char::isDigit) }, label = { Text("Target Score") })
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveCompetition(
                            Competition(
                                title = title,
                                description = desc.ifBlank { title },
                                gameKey = gameKey,
                                targetScore = target.toLongOrNull() ?: 100L,
                                xpReward = 200L,
                                period = "WEEKLY",
                                active = true
                            )
                        )
                        showCompetitionDialog = false
                    },
                    enabled = title.length >= 2 && desc.length >= 4
                ) { Text("Create") }
            },
            dismissButton = { TextButton({ showCompetitionDialog = false }) { Text("Cancel") } }
        )
    }

    if (showGameDialog) {
        var title by remember { mutableStateOf("") }
        var subtitle by remember { mutableStateOf("") }
        var category by remember { mutableStateOf("Quiz") }
        var key by remember { mutableStateOf("general_knowledge") }
        AlertDialog(
            onDismissRequest = { showGameDialog = false },
            title = { Text("Add / Update Game") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(key, { key = it }, label = { Text("Game Key") })
                    OutlinedTextField(title, { title = it }, label = { Text("Title") })
                    OutlinedTextField(subtitle, { subtitle = it }, label = { Text("Subtitle") })
                    OutlinedTextField(category, { category = it }, label = { Text("Category") })
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveGame(
                            GameCatalogItem(
                                id = key,
                                gameKey = key,
                                title = title,
                                subtitle = subtitle.ifBlank { "Custom challenge" },
                                category = category,
                                instructions = "Answer correctly and quickly to earn maximum XP!",
                                featured = false,
                                active = true,
                                hasTimer = true,
                                orderIndex = 20
                            )
                        )
                        showGameDialog = false
                    },
                    enabled = title.length >= 2 && key.length >= 2
                ) { Text("Save") }
            },
            dismissButton = { TextButton({ showGameDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun AdminStatCard(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    GlassCard(modifier = modifier, borderColor = color.copy(alpha = 0.45f)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.headlineMedium, color = color)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun CloudCountChip(label: String, current: Int, expected: Int, modifier: Modifier = Modifier) {
    val complete = current >= expected
    val accent = if (complete) NeonMint else StreakOrange
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(accent.copy(alpha = 0.12f))
            .padding(vertical = 8.dp, horizontal = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = if (current > expected) "$current" else "$current / $expected",
                style = MaterialTheme.typography.labelLarge,
                color = accent
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

