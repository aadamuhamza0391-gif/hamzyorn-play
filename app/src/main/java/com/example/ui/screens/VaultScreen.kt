package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.VaultItem
import com.example.data.VaultMember
import com.example.data.VaultRequest
import com.example.data.isSafeHttpsUrl
import java.util.Calendar

// Distinct private palette for THE VAULT (obsidian & champagne gold)
internal val VaultObsidian = Color(0xFF070709)
internal val VaultCharcoal = Color(0xFF121217)
internal val VaultCharcoalHigh = Color(0xFF1A1A22)
internal val VaultGold = Color(0xFFD4AF37)
internal val VaultGoldLight = Color(0xFFF0D47A)
internal val VaultIvory = Color(0xFFF5F1E6)
internal val VaultSlate = Color(0xFFA7A49B)
internal val VaultEmerald = Color(0xFF4CC38A)
internal val VaultCrimson = Color(0xFFE05D66)

@Composable
fun VaultScreen(
    isVerifiedAdmin: Boolean,
    request: VaultRequest?,
    member: VaultMember?,
    items: List<VaultItem>,
    onSubmitRequest: (birthYear: Int, adultConfirmed: Boolean, note: String) -> Unit,
    onLogView: (String) -> Unit,
    onSignOutVault: () -> Unit,
    onOpenAdminVault: () -> Unit,
    onShowMessage: (String) -> Unit,
    onExit: () -> Unit
) {
    BackHandler { onExit() }
    val context = LocalContext.current
    val hasAccess = isVerifiedAdmin || member?.isActive() == true

    var selectedCategory by remember { mutableStateOf("All") }
    var activeItem by remember { mutableStateOf<VaultItem?>(null) }

    val categories = remember(items) {
        listOf("All") + items.map { it.category }.distinct().sorted()
    }
    val filteredItems = remember(items, selectedCategory) {
        if (selectedCategory == "All") items else items.filter { it.category == selectedCategory }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF0D0C0A), VaultObsidian, Color(0xFF040406))
                )
            ),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 820.dp)
        ) {
            // Private Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onExit,
                    modifier = Modifier.testTag("vault_back_button")
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Return to Hamzyorn Play",
                        tint = VaultIvory
                    )
                }
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(VaultGold.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        if (hasAccess) Icons.Rounded.VerifiedUser else Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = VaultGold,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "THE VAULT",
                        style = MaterialTheme.typography.titleMedium.copy(
                            letterSpacing = 3.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = VaultGoldLight
                    )
                    Text(
                        text = if (hasAccess) "Private Members Library" else "Invitation & Approval Only",
                        style = MaterialTheme.typography.labelSmall,
                        color = VaultSlate
                    )
                }
                if (isVerifiedAdmin) {
                    TextButton(
                        onClick = onOpenAdminVault,
                        modifier = Modifier.testTag("vault_manage_button")
                    ) {
                        Text("Manage", color = VaultGoldLight, style = MaterialTheme.typography.labelLarge)
                    }
                }
                IconButton(
                    onClick = {
                        onSignOutVault()
                        onExit()
                    },
                    modifier = Modifier.testTag("vault_signout_button")
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = "Sign out of The Vault",
                        tint = VaultSlate
                    )
                }
            }

            if (!hasAccess) {
                VaultLockedContent(
                    request = request,
                    member = member,
                    onSubmitRequest = onSubmitRequest,
                    onSignOutVault = {
                        onSignOutVault()
                        onExit()
                    }
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = VaultCharcoal,
                            border = BorderStroke(1.dp, VaultGold.copy(alpha = 0.28f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Shield, contentDescription = null, tint = VaultGold, modifier = Modifier.size(28.dp))
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isVerifiedAdmin) "Administrator Access" else "Approved Member",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = VaultGoldLight
                                    )
                                    Text(
                                        text = "Authorized, licensed private video catalogue. Access is enforced by backend security rules.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = VaultSlate
                                    )
                                }
                            }
                        }
                    }

                    if (categories.size > 1) {
                        item {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(categories) { cat ->
                                    val selected = selectedCategory == cat
                                    FilterChip(
                                        selected = selected,
                                        onClick = { selectedCategory = cat },
                                        label = {
                                            Text(
                                                cat,
                                                color = if (selected) VaultObsidian else VaultIvory
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = VaultGold,
                                            containerColor = VaultCharcoal
                                        ),
                                        border = FilterChipDefaults.filterChipBorder(
                                            enabled = true,
                                            selected = selected,
                                            borderColor = VaultGold.copy(alpha = 0.3f),
                                            selectedBorderColor = VaultGoldLight
                                        )
                                    )
                                }
                            }
                        }
                    }

                    if (filteredItems.isEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = VaultCharcoal,
                                border = BorderStroke(1.dp, VaultGold.copy(alpha = 0.18f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(28.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(Icons.Rounded.Movie, contentDescription = null, tint = VaultGold.copy(alpha = 0.6f), modifier = Modifier.size(40.dp))
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text("No Titles Published Yet", style = MaterialTheme.typography.titleMedium, color = VaultIvory)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        "Check back soon or add authorized titles from the Admin Console.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = VaultSlate
                                    )
                                }
                            }
                        }
                    } else {
                        items(filteredItems, key = { it.id }) { item ->
                            VaultCatalogueCard(
                                item = item,
                                onOpen = { activeItem = item }
                            )
                        }
                    }

                    item {
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = {
                                onSignOutVault()
                                onExit()
                            },
                            border = BorderStroke(1.dp, VaultGold.copy(alpha = 0.4f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("vault_exit_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = VaultGoldLight, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Sign Out of The Vault", color = VaultGoldLight)
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }
            }
        }
    }

    activeItem?.let { item ->
        AlertDialog(
            containerColor = VaultCharcoalHigh,
            onDismissRequest = { activeItem = null },
            title = {
                Column {
                    Text(item.category.uppercase(), style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 2.sp), color = VaultGold)
                    Text(item.title, style = MaterialTheme.typography.titleLarge, color = VaultIvory)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        VaultBadge(item.ageRating, VaultGold)
                        VaultBadge("${item.durationMinutes} min", VaultSlate)
                    }
                    Text(item.description, style = MaterialTheme.typography.bodyMedium, color = VaultIvory.copy(alpha = 0.9f))
                    Text(
                        "Licensed content verified by administrator. Opens securely in your authorized HTTPS video host.",
                        style = MaterialTheme.typography.labelSmall,
                        color = VaultSlate
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (isSafeHttpsUrl(item.videoUrl)) {
                            onLogView(item.title)
                            runCatching {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(item.videoUrl.trim()))
                                context.startActivity(intent)
                            }.onFailure {
                                onShowMessage("No compatible app found to open this video link.")
                            }
                            activeItem = null
                        } else {
                            onShowMessage("Invalid or insecure video link blocked.")
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = VaultGold, contentColor = VaultObsidian),
                    modifier = Modifier.testTag("vault_play_confirm_button")
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Watch Securely", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { activeItem = null }) {
                    Text("Close", color = VaultSlate)
                }
            }
        )
    }
}

@Composable
private fun VaultLockedContent(
    request: VaultRequest?,
    member: VaultMember?,
    onSubmitRequest: (birthYear: Int, adultConfirmed: Boolean, note: String) -> Unit,
    onSignOutVault: () -> Unit
) {
    val maxYear = remember { Calendar.getInstance().get(Calendar.YEAR) - 18 }
    val status = when {
        member?.status == "REVOKED" -> "REVOKED"
        request != null -> request.status
        else -> "NOT_REQUESTED"
    }
    var birthYearText by remember(request) { mutableStateOf(request?.birthYear?.takeIf { it > 0L }?.toString() ?: "") }
    var adultConfirmed by remember(request) { mutableStateOf(false) }
    var note by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }

    val statusColor = when (status) {
        "PENDING" -> VaultGoldLight
        "APPROVED" -> VaultEmerald
        "REJECTED", "REVOKED" -> VaultCrimson
        else -> VaultSlate
    }
    val statusLabel = when (status) {
        "PENDING" -> "PENDING REVIEW"
        "APPROVED" -> "APPROVED"
        "REJECTED" -> "REJECTED"
        "REVOKED" -> "ACCESS REVOKED"
        else -> "MEMBERS ONLY"
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = VaultIvory,
        unfocusedTextColor = VaultIvory,
        focusedBorderColor = VaultGold,
        unfocusedBorderColor = VaultGold.copy(alpha = 0.28f),
        focusedLabelColor = VaultGoldLight,
        unfocusedLabelColor = VaultSlate,
        cursorColor = VaultGoldLight
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = VaultCharcoal,
                border = BorderStroke(1.dp, VaultGold.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(VaultGold.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Lock, contentDescription = "Locked", tint = VaultGold, modifier = Modifier.size(30.dp))
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    VaultBadge(statusLabel, statusColor)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Private Curated Access",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = VaultIvory
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "The Vault is restricted to adults (18+) personally approved by the administrator. Protected catalogue items are never readable without backend verification.",
                        style = MaterialTheme.typography.bodySmall,
                        color = VaultSlate
                    )
                    if (!request?.adminNote.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = statusColor.copy(alpha = 0.12f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Administrator note: ${request?.adminNote}",
                                style = MaterialTheme.typography.bodySmall,
                                color = statusColor,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            }
        }

        if (status == "NOT_REQUESTED" || status == "REJECTED") {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = VaultCharcoal,
                    border = BorderStroke(1.dp, VaultGold.copy(alpha = 0.22f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = if (status == "REJECTED") "Submit Updated Request" else "Request Membership",
                            style = MaterialTheme.typography.titleMedium,
                            color = VaultGoldLight
                        )
                        OutlinedTextField(
                            value = birthYearText,
                            onValueChange = { input ->
                                birthYearText = input.filter { it.isDigit() }.take(4)
                                localError = null
                            },
                            label = { Text("Birth Year ($maxYear or earlier for 18+)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = fieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("vault_birth_year_input")
                        )
                        OutlinedTextField(
                            value = note,
                            onValueChange = { note = it.take(400) },
                            label = { Text("Optional message to administrator") },
                            minLines = 2,
                            colors = fieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("vault_note_input")
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = adultConfirmed,
                                onCheckedChange = {
                                    adultConfirmed = it
                                    localError = null
                                },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = VaultGold,
                                    uncheckedColor = VaultSlate,
                                    checkmarkColor = VaultObsidian
                                ),
                                modifier = Modifier.testTag("vault_adult_checkbox")
                            )
                            Text(
                                text = "I confirm I am at least 18 years old and agree to follow The Vault's licensed-content rules.",
                                style = MaterialTheme.typography.bodySmall,
                                color = VaultIvory
                            )
                        }
                        localError?.let {
                            Text(it, style = MaterialTheme.typography.bodySmall, color = VaultCrimson)
                        }
                        Button(
                            onClick = {
                                val year = birthYearText.toIntOrNull()
                                when {
                                    !adultConfirmed -> localError = "Please confirm you are 18 or older."
                                    year == null || year < 1900 || year > maxYear ->
                                        localError = "Enter a valid adult birth year ($maxYear or earlier)."
                                    else -> onSubmitRequest(year, true, note)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = VaultGold,
                                contentColor = VaultObsidian
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("vault_request_access_button")
                        ) {
                            Text("Request Access", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        } else if (status == "PENDING") {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = VaultGold.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, VaultGold.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Schedule, contentDescription = null, tint = VaultGoldLight)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            "Your request is awaiting administrator approval. This screen unlocks automatically once approved.",
                            style = MaterialTheme.typography.bodySmall,
                            color = VaultIvory
                        )
                    }
                }
            }
        }

        item {
            OutlinedButton(
                onClick = onSignOutVault,
                border = BorderStroke(1.dp, VaultGold.copy(alpha = 0.35f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("vault_locked_signout_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = VaultSlate, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Sign Out of The Vault", color = VaultIvory)
            }
        }
    }
}

@Composable
private fun VaultCatalogueCard(
    item: VaultItem,
    onOpen: () -> Unit
) {
    Surface(
        onClick = onOpen,
        shape = RoundedCornerShape(18.dp),
        color = VaultCharcoal,
        border = BorderStroke(1.dp, VaultGold.copy(alpha = 0.24f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("vault_item_card_${item.id}")
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(width = 86.dp, height = 64.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFF2B2412), Color(0xFF13131A))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = "Watch ${item.title}", tint = VaultGoldLight, modifier = Modifier.size(30.dp))
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    VaultBadge(item.category.uppercase(), VaultGold)
                    VaultBadge(item.ageRating, VaultSlate)
                }
                Text(
                    item.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = VaultIvory,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "${item.durationMinutes} min • ${item.description}",
                    style = MaterialTheme.typography.bodySmall,
                    color = VaultSlate,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
internal fun VaultBadge(label: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = color.copy(alpha = 0.14f),
        border = BorderStroke(0.5.dp, color.copy(alpha = 0.4f))
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp, fontWeight = FontWeight.SemiBold),
            color = color,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}
