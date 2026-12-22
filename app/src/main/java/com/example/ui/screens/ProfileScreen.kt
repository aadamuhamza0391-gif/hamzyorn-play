package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Feedback
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.UserProfile
import com.example.ui.components.GlassCard
import com.example.ui.components.UserAvatarCircle
import com.example.ui.components.XpProgressBar
import com.example.ui.theme.CoralError
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.NeonMint
import com.example.ui.theme.VictoryGold

@Composable
fun ProfileScreen(
    profile: UserProfile?,
    isVerifiedAdmin: Boolean,
    isDarkMode: Boolean,
    soundEnabled: Boolean,
    isDeletingAccount: Boolean,
    supportEmail: String,
    onToggleDarkMode: (Boolean) -> Unit,
    onToggleSound: (Boolean) -> Unit,
    onToggleActivityConsent: (Boolean) -> Unit,
    onUpdateProfile: (username: String, displayName: String) -> Unit,
    onSendFeedback: (category: String, message: String) -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenAdmin: () -> Unit,
    onDeleteAccount: () -> Unit,
    onLogout: () -> Unit
) {
    var showEditDialog by remember { mutableStateOf(false) }
    var showFeedbackDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var infoModal by remember { mutableStateOf<Pair<String, String>?>(null) }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text("Profile & Settings", style = MaterialTheme.typography.headlineLarge)
            }

            // Player Identity Card
            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = ElectricBlue.copy(alpha = 0.45f)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            UserAvatarCircle(
                                photoUrl = profile?.photoUrl ?: "",
                                displayName = profile?.displayName ?: "Player",
                                size = 64.dp
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    profile?.displayName ?: "Player",
                                    style = MaterialTheme.typography.titleLarge
                                )
                                Text(
                                    "@${profile?.username ?: "player"}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = ElectricBlue
                                )
                                Text(
                                    "ID: ${profile?.uniqueCode ?: "HP-000000"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            OutlinedButton(
                                onClick = { showEditDialog = true },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Edit profile", modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Edit")
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                        XpProgressBar(
                            level = profile?.level ?: 1L,
                            xp = profile?.xp ?: 0L,
                            progressFraction = profile?.xpProgressFraction() ?: 0f
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            MiniStat((profile?.totalPoints ?: 0).toString(), "Points", ElectricBlue)
                            MiniStat((profile?.gamesPlayed ?: 0).toString(), "Games", NeonMint)
                            MiniStat((profile?.lessonsCompleted ?: 0).toString(), "Lessons", VictoryGold)
                        }
                    }
                }
            }

            // Protected Admin Console Button (STRICTLY visible to verified admins only)
            if (isVerifiedAdmin) {
                item {
                    GlassCard(
                        onClick = onOpenAdmin,
                        borderColor = VictoryGold.copy(alpha = 0.65f),
                        containerColor = VictoryGold.copy(alpha = 0.1f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("open_admin_dashboard_button")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(VictoryGold.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = VictoryGold)
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Administrator Dashboard", style = MaterialTheme.typography.titleMedium, color = VictoryGold)
                                Text(
                                    "Manage users, games, lessons, quizzes, announcements & settings",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = VictoryGold)
                        }
                    }
                }
            }

            // Preferences Card
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                        Text(
                            "PREFERENCES",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                        ToggleSettingRow(
                            icon = if (isDarkMode) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                            title = "Dark Gaming Mode",
                            subtitle = if (isDarkMode) "Obsidian & electric blue theme" else "Arctic light theme",
                            checked = isDarkMode,
                            onCheckedChange = onToggleDarkMode
                        )
                        ToggleSettingRow(
                            icon = Icons.Rounded.VolumeUp,
                            title = "Game Sound & Haptics",
                            subtitle = "Play tones on correct answers & taps",
                            checked = soundEnabled,
                            onCheckedChange = onToggleSound
                        )
                        ToggleSettingRow(
                            icon = Icons.Rounded.Timeline,
                            title = "Activity Tracking Consent",
                            subtitle = "Log sign-ins and gameplay activity for platform analytics",
                            checked = profile?.privacyAccepted ?: true,
                            onCheckedChange = onToggleActivityConsent
                        )
                    }
                }
            }

            // Support & Legal
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(vertical = 6.dp)) {
                        Text(
                            "SUPPORT & POLICIES",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                        ActionSettingRow(Icons.Rounded.Notifications, "Notifications & Announcements", onOpenNotifications)
                        ActionSettingRow(Icons.Rounded.Feedback, "Send Feedback or Report Issue") { showFeedbackDialog = true }
                        ActionSettingRow(Icons.Rounded.HelpOutline, "Help & Support") {
                            infoModal = "Help & Support" to
                                "Need help with your account, scores, or lessons?\n\nContact HAMZYORN TECH:\n$supportEmail\n\nTip: Use the Feedback button to send a bug report directly into the Administrator Dashboard."
                        }
                        ActionSettingRow(Icons.Rounded.PrivacyTip, "Privacy Policy") {
                            infoModal = "Privacy Policy" to
                                "Hamzyorn Play (developed by HAMZYORN TECH) collects only essential information required to operate your account:\n\n• Account Identity: Google display name, profile photo, and email address (email is never shown to other players).\n• Gameplay & Learning: Game scores, lesson progress, badges, XP, and level used to power leaderboards.\n• Optional Activity Logs: Sign-ins and activity feed entries controlled by your Activity Tracking Consent toggle in Profile & Settings.\n• Support Reports: Messages you voluntarily send via Feedback.\n\nSecurity & Control:\n• Data is encrypted in transit via HTTPS/TLS and protected by strict database security rules.\n• Administrator views are restricted to verified administrators.\n• You can permanently delete your account and all associated cloud data anytime using Delete Account & Data below.\n\nContact: $supportEmail"
                        }
                        ActionSettingRow(Icons.Rounded.Description, "Terms of Service") {
                            infoModal = "Terms of Service" to
                                "By using Hamzyorn Play (developed by HAMZYORN TECH), you agree to play fairly, respect other competitors, and avoid attempting to exploit scoring, quiz, or administrative systems.\n\n• You remain responsible for the Google account used to sign in.\n• Accounts violating community rules may be suspended by verified administrators.\n• You may stop using the service and permanently delete your account and stored data at any time from Profile & Settings.\n\nSupport: $supportEmail"
                        }
                    }
                }
            }

            // Secure Logout
            item {
                Button(
                    onClick = onLogout,
                    enabled = !isDeletingAccount,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("logout_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CoralError.copy(alpha = 0.16f),
                        contentColor = CoralError
                    )
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Secure Logout", style = MaterialTheme.typography.labelLarge)
                }
            }

            // Permanent Account Deletion (Google Play requirement)
            item {
                OutlinedButton(
                    onClick = { showDeleteDialog = true },
                    enabled = !isDeletingAccount,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("delete_account_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CoralError)
                ) {
                    if (isDeletingAccount) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = CoralError,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Deleting Account & Data...", style = MaterialTheme.typography.labelLarge)
                    } else {
                        Icon(Icons.Rounded.DeleteForever, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Delete Account & Data", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            item {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text(
                        "Hamzyorn Play • By HAMZYORN TECH",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }

    if (showEditDialog) {
        var username by remember { mutableStateOf(profile?.username ?: "") }
        var displayName by remember { mutableStateOf(profile?.displayName ?: "") }
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text("Edit Profile") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = displayName,
                        onValueChange = { displayName = it },
                        label = { Text("Display Name") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = it },
                        label = { Text("Username") },
                        singleLine = true
                    )
                    Text(
                        "Your unique player ID (${profile?.uniqueCode ?: "HP-000000"}) and Google account email remain protected.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateProfile(username, displayName)
                        showEditDialog = false
                    },
                    enabled = username.trim().length >= 2 && displayName.isNotBlank()
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showFeedbackDialog) {
        var category by remember { mutableStateOf("FEEDBACK") }
        var message by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showFeedbackDialog = false },
            title = { Text("Send Feedback / Report") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("FEEDBACK", "BUG", "CONTENT").forEach { cat ->
                            FilterChip(
                                selected = category == cat,
                                onClick = { category = cat },
                                label = { Text(cat) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = message,
                        onValueChange = { message = it },
                        label = { Text("Describe your feedback or issue") },
                        minLines = 3,
                        maxLines = 5,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSendFeedback(category, message)
                        showFeedbackDialog = false
                    },
                    enabled = message.trim().length >= 4
                ) {
                    Text("Submit")
                }
            },
            dismissButton = {
                TextButton(onClick = { showFeedbackDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (infoModal != null) {
        val (title, body) = infoModal!!
        AlertDialog(
            onDismissRequest = { infoModal = null },
            title = { Text(title) },
            text = { Text(body, style = MaterialTheme.typography.bodyMedium) },
            confirmButton = {
                TextButton(onClick = { infoModal = null }) { Text("Close") }
            }
        )
    }

    if (showDeleteDialog) {
        var confirmText by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete Account Permanently?", color = CoralError) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "This permanently deletes your Hamzyorn Play profile, game scores, lesson progress, badges, leaderboard entry, feedback reports, and activity logs. You will be asked to verify your Google account before deletion begins.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = confirmText,
                        onValueChange = { confirmText = it },
                        label = { Text("Type DELETE to confirm") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("delete_account_confirm_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteDialog = false
                        onDeleteAccount()
                    },
                    enabled = confirmText.trim().equals("DELETE", ignoreCase = true) && !isDeletingAccount,
                    colors = ButtonDefaults.buttonColors(containerColor = CoralError, contentColor = Color.White),
                    modifier = Modifier.testTag("confirm_delete_account_button")
                ) {
                    Text("Verify & Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun MiniStat(value: String, label: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge, color = color)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ToggleSettingRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun ActionSettingRow(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(12.dp))
        Text(title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
