package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.VaultItem
import com.example.data.VaultLog
import com.example.data.VaultMember
import com.example.data.VaultRequest
import com.example.data.isSafeHttpsUrl
import com.example.ui.components.GlassCard
import com.example.ui.theme.CoralError
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.NeonMint
import com.example.ui.theme.VictoryGold

@Composable
fun VaultAdminTab(
    requests: List<VaultRequest>,
    members: List<VaultMember>,
    items: List<VaultItem>,
    logs: List<VaultLog>,
    onApproveRequest: (VaultRequest, String) -> Unit,
    onRejectRequest: (VaultRequest, String) -> Unit,
    onRevokeMember: (String, String, String) -> Unit,
    onSaveItem: (VaultItem) -> Unit,
    onDeleteItem: (String, String) -> Unit
) {
    var subTab by remember { mutableStateOf("REQUESTS") }
    var editingItem by remember { mutableStateOf<VaultItem?>(null) }
    var showItemDialog by remember { mutableStateOf(false) }
    var rejectTarget by remember { mutableStateOf<VaultRequest?>(null) }
    var revokeTarget by remember { mutableStateOf<VaultMember?>(null) }

    val pendingCount = requests.count { it.status == "PENDING" }
    val activeCount = members.count { it.isActive() }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                FilterChip(
                    selected = subTab == "REQUESTS",
                    onClick = { subTab = "REQUESTS" },
                    label = { Text("Requests ($pendingCount)") }
                )
            }
            item {
                FilterChip(
                    selected = subTab == "MEMBERS",
                    onClick = { subTab = "MEMBERS" },
                    label = { Text("Members ($activeCount)") }
                )
            }
            item {
                FilterChip(
                    selected = subTab == "CATALOGUE",
                    onClick = { subTab = "CATALOGUE" },
                    label = { Text("Catalogue (${items.size})") }
                )
            }
            item {
                FilterChip(
                    selected = subTab == "LOGS",
                    onClick = { subTab = "LOGS" },
                    label = { Text("Audit Log (${logs.size})") }
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (subTab) {
                "REQUESTS" -> {
                    val sorted = requests.sortedBy { if (it.status == "PENDING") 0 else 1 }
                    if (sorted.isEmpty()) {
                        item {
                            Text("No Vault access requests yet.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    } else {
                        items(sorted, key = { it.userId }) { req ->
                            val badgeColor = when (req.status) {
                                "APPROVED" -> NeonMint
                                "PENDING" -> VictoryGold
                                else -> CoralError
                            }
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(req.displayName, style = MaterialTheme.typography.titleSmall)
                                        Text(req.status, style = MaterialTheme.typography.labelSmall, color = badgeColor)
                                    }
                                    if (req.email.isNotBlank()) {
                                        Text(req.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Text(
                                        "Birth year: ${req.birthYear} • 18+ confirmed: ${if (req.adultConfirmed) "Yes" else "No"}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ElectricBlue
                                    )
                                    if (req.note.isNotBlank()) {
                                        Text("\"${req.note}\"", style = MaterialTheme.typography.bodySmall)
                                    }
                                    if (req.status == "PENDING" || req.status == "REJECTED") {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(
                                                onClick = { onApproveRequest(req, "") },
                                                colors = ButtonDefaults.buttonColors(containerColor = NeonMint),
                                                modifier = Modifier.testTag("vault_approve_${req.userId}")
                                            ) {
                                                Text("Approve")
                                            }
                                            if (req.status == "PENDING") {
                                                OutlinedButton(
                                                    onClick = { rejectTarget = req },
                                                    modifier = Modifier.testTag("vault_reject_${req.userId}")
                                                ) {
                                                    Text("Reject", color = CoralError)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                "MEMBERS" -> {
                    if (members.isEmpty()) {
                        item {
                            Text("No Vault members approved yet.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    } else {
                        items(members, key = { it.userId }) { m ->
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(m.displayName, style = MaterialTheme.typography.titleSmall)
                                        if (m.email.isNotBlank()) {
                                            Text(m.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Text(
                                            "${m.status} • Approved by ${m.approvedBy}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (m.isActive()) NeonMint else CoralError
                                        )
                                    }
                                    if (m.isActive()) {
                                        OutlinedButton(
                                            onClick = { revokeTarget = m },
                                            modifier = Modifier.testTag("vault_revoke_${m.userId}")
                                        ) {
                                            Text("Revoke", color = CoralError)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                "CATALOGUE" -> {
                    item {
                        Button(
                            onClick = {
                                editingItem = null
                                showItemDialog = true
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("vault_add_item_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Add Licensed Video Title")
                        }
                    }
                    if (items.isEmpty()) {
                        item {
                            Text("No Vault catalogue items added yet.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    } else {
                        items(items, key = { it.id }) { item ->
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(item.title, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            "${item.category} • ${item.durationMinutes} min • ${item.ageRating} • ${if (item.published) "Published" else "Draft"}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (item.published) NeonMint else VictoryGold
                                        )
                                        Text(item.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    IconButton(onClick = {
                                        editingItem = item
                                        showItemDialog = true
                                    }) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "Edit title", tint = ElectricBlue)
                                    }
                                    IconButton(onClick = { onDeleteItem(item.id, item.title) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Delete title", tint = CoralError)
                                    }
                                }
                            }
                        }
                    }
                }

                "LOGS" -> {
                    if (logs.isEmpty()) {
                        item {
                            Text("No Vault activity logged yet.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    } else {
                        items(logs, key = { it.id }) { log ->
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(log.eventType, style = MaterialTheme.typography.labelSmall, color = VictoryGold)
                                        Text(log.username, style = MaterialTheme.typography.labelSmall, color = ElectricBlue)
                                    }
                                    Text(log.detail, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }

    rejectTarget?.let { target ->
        var note by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { rejectTarget = null },
            title = { Text("Reject ${target.displayName}") },
            text = {
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(400) },
                    label = { Text("Optional reason / note") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRejectRequest(target, note)
                        rejectTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CoralError)
                ) { Text("Reject") }
            },
            dismissButton = { TextButton({ rejectTarget = null }) { Text("Cancel") } }
        )
    }

    revokeTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { revokeTarget = null },
            title = { Text("Revoke Membership") },
            text = { Text("Immediately revoke The Vault access for ${target.displayName}? Firestore rules will block further catalogue reads.") },
            confirmButton = {
                Button(
                    onClick = {
                        onRevokeMember(target.userId, target.displayName, "Membership revoked by administrator.")
                        revokeTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CoralError)
                ) { Text("Revoke Access") }
            },
            dismissButton = { TextButton({ revokeTarget = null }) { Text("Cancel") } }
        )
    }

    if (showItemDialog) {
        val base = editingItem
        var title by remember(base) { mutableStateOf(base?.title ?: "") }
        var desc by remember(base) { mutableStateOf(base?.description ?: "") }
        var category by remember(base) { mutableStateOf(base?.category ?: "Documentary") }
        var duration by remember(base) { mutableStateOf((base?.durationMinutes ?: 10L).toString()) }
        var videoUrl by remember(base) { mutableStateOf(base?.videoUrl ?: "") }
        var thumbUrl by remember(base) { mutableStateOf(base?.thumbnailUrl ?: "") }
        var ageRating by remember(base) { mutableStateOf(base?.ageRating ?: "PG-13") }
        var published by remember(base) { mutableStateOf(base?.published ?: true) }
        var licenseConfirmed by remember(base) { mutableStateOf(base?.licenseConfirmed ?: false) }

        val valid = title.trim().length >= 2 &&
            desc.trim().length >= 4 &&
            isSafeHttpsUrl(videoUrl) &&
            (thumbUrl.isBlank() || isSafeHttpsUrl(thumbUrl)) &&
            licenseConfirmed

        AlertDialog(
            onDismissRequest = { showItemDialog = false },
            title = { Text(if (base == null) "Add Vault Title" else "Edit Vault Title") },
            text = {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    item { OutlinedTextField(title, { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                    item { OutlinedTextField(desc, { desc = it }, label = { Text("Description") }, minLines = 2, modifier = Modifier.fillMaxWidth()) }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(category, { category = it }, label = { Text("Category") }, singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(duration, { duration = it.filter { c -> c.isDigit() }.take(3) }, label = { Text("Min") }, singleLine = true, modifier = Modifier.width(84.dp))
                        }
                    }
                    item { OutlinedTextField(videoUrl, { videoUrl = it }, label = { Text("Authorized HTTPS Video URL") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                    item { OutlinedTextField(thumbUrl, { thumbUrl = it }, label = { Text("Optional HTTPS Thumbnail URL") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = ageRating == "PG-13", onClick = { ageRating = "PG-13" }, label = { Text("PG-13") })
                            FilterChip(selected = ageRating == "18+ Licensed", onClick = { ageRating = "18+ Licensed" }, label = { Text("18+ Licensed") })
                        }
                    }
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Switch(published, { published = it })
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Published to approved members")
                        }
                    }
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(licenseConfirmed, { licenseConfirmed = it })
                            Text("I confirm copyright/license permission for this video.", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveItem(
                            VaultItem(
                                id = base?.id ?: "",
                                title = title.trim(),
                                description = desc.trim(),
                                category = category.trim().ifEmpty { "Documentary" },
                                durationMinutes = (duration.toLongOrNull() ?: 10L).coerceIn(1L, 600L),
                                thumbnailUrl = thumbUrl.trim(),
                                videoUrl = videoUrl.trim(),
                                ageRating = ageRating,
                                published = published,
                                licenseConfirmed = licenseConfirmed
                            )
                        )
                        showItemDialog = false
                    },
                    enabled = valid
                ) { Text("Save") }
            },
            dismissButton = { TextButton({ showItemDialog = false }) { Text("Cancel") } }
        )
    }
}
