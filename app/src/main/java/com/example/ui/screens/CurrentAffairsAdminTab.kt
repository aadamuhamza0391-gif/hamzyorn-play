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
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.CurrentAffairsConstants
import com.example.data.CurrentAffairsLogic
import com.example.data.CurrentAffairsQuestion
import com.example.data.GameDifficulty
import com.example.data.isSafeHttpsUrl
import com.example.ui.components.GlassCard
import com.example.ui.theme.CoralError
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.NeonMint
import com.example.ui.theme.VictoryGold

@Composable
fun CurrentAffairsAdminTab(
    questions: List<CurrentAffairsQuestion>,
    onSaveQuestion: (CurrentAffairsQuestion) -> Unit,
    onTogglePublished: (String, Boolean) -> Unit,
    onDeleteQuestion: (String) -> Unit,
    onSeedStarterBank: () -> Unit
) {
    var filter by remember { mutableStateOf("ALL") }
    var editingQuestion by remember { mutableStateOf<CurrentAffairsQuestion?>(null) }
    var showDialog by remember { mutableStateOf(false) }

    val outdatedCount = remember(questions) {
        questions.count { CurrentAffairsLogic.isOutdated(it) }
    }
    val filtered = remember(questions, filter) {
        when (filter) {
            "NIGERIA" -> questions.filter { it.category == CurrentAffairsConstants.CATEGORY_NIGERIA }
            "WORLD" -> questions.filter { it.category == CurrentAffairsConstants.CATEGORY_WORLD }
            "REVIEW" -> questions.filter { CurrentAffairsLogic.isOutdated(it) }
            "DRAFTS" -> questions.filter { !it.published }
            else -> questions
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item { FilterChip(filter == "ALL", { filter = "ALL" }, { Text("All (${questions.size})") }) }
            item { FilterChip(filter == "NIGERIA", { filter = "NIGERIA" }, { Text("Nigeria") }) }
            item { FilterChip(filter == "WORLD", { filter = "WORLD" }, { Text("World") }) }
            item { FilterChip(filter == "REVIEW", { filter = "REVIEW" }, { Text("Needs Review ($outdatedCount)") }) }
            item { FilterChip(filter == "DRAFTS", { filter = "DRAFTS" }, { Text("Unpublished") }) }
        }

        Spacer(modifier = Modifier.height(8.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (outdatedCount > 0) {
                item {
                    GlassCard(
                        borderColor = CoralError.copy(alpha = 0.6f),
                        containerColor = CoralError.copy(alpha = 0.12f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Warning, contentDescription = null, tint = CoralError)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "$outdatedCount time-sensitive question(s) have not been verified in over 90 days. Review and update their sources.",
                                style = MaterialTheme.typography.bodySmall,
                                color = CoralError
                            )
                        }
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = {
                            editingQuestion = null
                            showDialog = true
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("ca_admin_add_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add Question")
                    }
                    OutlinedButton(
                        onClick = onSeedStarterBank,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("ca_admin_seed_button")
                    ) {
                        Icon(Icons.Rounded.CloudUpload, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Sync Bank")
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    Text(
                        "No questions match this filter. Tap \"Sync Bank\" to load the 60 verified starter questions or add your own.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(filtered, key = { it.id }) { q ->
                    val outdated = CurrentAffairsLogic.isOutdated(q)
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColor = if (outdated) CoralError.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    "${if (q.category == CurrentAffairsConstants.CATEGORY_NIGERIA) "Nigeria" else "World"} • ${q.difficulty} • ${if (q.timeSensitive) "Current" else "Historical"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (q.timeSensitive) VictoryGold else ElectricBlue
                                )
                                Text(
                                    when {
                                        outdated -> "NEEDS REVIEW"
                                        q.published -> "PUBLISHED"
                                        else -> "DRAFT"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = when {
                                        outdated -> CoralError
                                        q.published -> NeonMint
                                        else -> VictoryGold
                                    }
                                )
                            }
                            Text(q.prompt, style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${q.subCategory} • Verified: ${q.lastVerifiedDate} • Source: ${q.sourceName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TextButton(onClick = { onTogglePublished(q.id, !q.published) }) {
                                    Text(if (q.published) "Unpublish" else "Publish")
                                }
                                Spacer(modifier = Modifier.weight(1f))
                                IconButton(onClick = {
                                    editingQuestion = q
                                    showDialog = true
                                }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Edit question", tint = ElectricBlue)
                                }
                                IconButton(onClick = { onDeleteQuestion(q.id) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Delete question", tint = CoralError)
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }

    if (showDialog) {
        val base = editingQuestion
        val today = CurrentAffairsConstants.todayIsoDate()
        var category by remember(base) { mutableStateOf(base?.category ?: CurrentAffairsConstants.CATEGORY_NIGERIA) }
        val availableSubs = CurrentAffairsConstants.subCategoriesFor(category)
        var subCategory by remember(base, category) {
            mutableStateOf(
                base?.subCategory?.takeIf { it in availableSubs } ?: availableSubs.first()
            )
        }
        var difficulty by remember(base) { mutableStateOf(base?.difficulty ?: GameDifficulty.EASY.name) }
        var prompt by remember(base) { mutableStateOf(base?.prompt ?: "") }
        var opt0 by remember(base) { mutableStateOf(base?.options?.getOrNull(0) ?: "") }
        var opt1 by remember(base) { mutableStateOf(base?.options?.getOrNull(1) ?: "") }
        var opt2 by remember(base) { mutableStateOf(base?.options?.getOrNull(2) ?: "") }
        var opt3 by remember(base) { mutableStateOf(base?.options?.getOrNull(3) ?: "") }
        var correctIdx by remember(base) { mutableIntStateOf(base?.correctIndex ?: 0) }
        var explanation by remember(base) { mutableStateOf(base?.explanation ?: "") }
        var timeSensitive by remember(base) { mutableStateOf(base?.timeSensitive ?: true) }
        var pubDate by remember(base) { mutableStateOf(base?.publicationDate ?: today) }
        var verifiedDate by remember(base) { mutableStateOf(base?.lastVerifiedDate ?: today) }
        var sourceName by remember(base) { mutableStateOf(base?.sourceName ?: "") }
        var sourceUrl by remember(base) { mutableStateOf(base?.sourceUrl ?: "") }
        var published by remember(base) { mutableStateOf(base?.published ?: true) }

        val valid = prompt.trim().length >= 8 &&
            listOf(opt0, opt1, opt2, opt3).all { it.trim().isNotEmpty() } &&
            explanation.trim().length >= 4 &&
            CurrentAffairsLogic.isIsoDate(pubDate) &&
            CurrentAffairsLogic.isIsoDate(verifiedDate) &&
            sourceName.trim().length >= 2 &&
            isSafeHttpsUrl(sourceUrl)

        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text(if (base == null) "Add Current Affairs Question" else "Edit Question") },
            text = {
                LazyColumn(
                    modifier = Modifier.height(420.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = category == CurrentAffairsConstants.CATEGORY_NIGERIA,
                                onClick = { category = CurrentAffairsConstants.CATEGORY_NIGERIA },
                                label = { Text("Nigeria") }
                            )
                            FilterChip(
                                selected = category == CurrentAffairsConstants.CATEGORY_WORLD,
                                onClick = { category = CurrentAffairsConstants.CATEGORY_WORLD },
                                label = { Text("World") }
                            )
                        }
                    }
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(availableSubs) { sub ->
                                FilterChip(
                                    selected = subCategory == sub,
                                    onClick = { subCategory = sub },
                                    label = { Text(sub) }
                                )
                            }
                        }
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GameDifficulty.entries.forEach { d ->
                                FilterChip(difficulty == d.name, { difficulty = d.name }, { Text(d.label) })
                            }
                        }
                    }
                    item { OutlinedTextField(prompt, { prompt = it }, label = { Text("Question prompt") }, minLines = 2, modifier = Modifier.fillMaxWidth()) }
                    item { OutlinedTextField(opt0, { opt0 = it }, label = { Text("Option A") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                    item { OutlinedTextField(opt1, { opt1 = it }, label = { Text("Option B") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                    item { OutlinedTextField(opt2, { opt2 = it }, label = { Text("Option C") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                    item { OutlinedTextField(opt3, { opt3 = it }, label = { Text("Option D") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("Correct:", style = MaterialTheme.typography.labelLarge)
                            (0..3).forEach { i ->
                                FilterChip(correctIdx == i, { correctIdx = i }, { Text(('A' + i).toString()) })
                            }
                        }
                    }
                    item { OutlinedTextField(explanation, { explanation = it }, label = { Text("Explanation") }, minLines = 2, modifier = Modifier.fillMaxWidth()) }
                    item { OutlinedTextField(pubDate, { pubDate = it.take(10) }, label = { Text("Publication date (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                    item { OutlinedTextField(verifiedDate, { verifiedDate = it.take(10) }, label = { Text("Last verified date (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                    item { OutlinedTextField(sourceName, { sourceName = it }, label = { Text("Reliable source name") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                    item { OutlinedTextField(sourceUrl, { sourceUrl = it }, label = { Text("Source URL (https://...)") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Switch(timeSensitive, { timeSensitive = it })
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Time-sensitive (auto-flags after 90 days)")
                        }
                    }
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Switch(published, { published = it })
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Published to players")
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveQuestion(
                            CurrentAffairsQuestion(
                                id = base?.id ?: "",
                                prompt = prompt.trim(),
                                options = listOf(opt0.trim(), opt1.trim(), opt2.trim(), opt3.trim()),
                                correctIndex = correctIdx,
                                explanation = explanation.trim(),
                                category = category,
                                subCategory = subCategory,
                                difficulty = difficulty,
                                timeSensitive = timeSensitive,
                                publicationDate = pubDate.trim(),
                                lastVerifiedDate = verifiedDate.trim(),
                                sourceName = sourceName.trim(),
                                sourceUrl = sourceUrl.trim(),
                                published = published
                            )
                        )
                        showDialog = false
                    },
                    enabled = valid
                ) { Text("Save") }
            },
            dismissButton = { TextButton({ showDialog = false }) { Text("Cancel") } }
        )
    }
}
