package com.example.ui.screens.games

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.BadgeDefinition
import com.example.data.CurrentAffairsConstants
import com.example.data.CurrentAffairsLogic
import com.example.data.CurrentAffairsQuestion
import com.example.data.GameDifficulty
import com.example.data.GameKeys
import com.example.data.GameSessionResult
import com.example.data.SoundEffects
import com.example.data.isSafeHttpsUrl
import com.example.ui.components.GlassCard
import com.example.ui.theme.CobaltVolt
import com.example.ui.theme.CoralError
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.NeonMint
import com.example.ui.theme.StreakOrange
import com.example.ui.theme.VictoryGold
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CurrentAffairsGameScreen(
    questionBank: List<CurrentAffairsQuestion>,
    soundEffects: SoundEffects,
    soundEnabled: Boolean,
    onToggleSound: () -> Unit,
    onRecordResult: suspend (GameSessionResult) -> List<BadgeDefinition>,
    onExit: () -> Unit
) {
    BackHandler { onExit() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var phase by remember { mutableStateOf("SETUP") } // SETUP, PLAYING, RESULT
    var selectedCategory by remember { mutableStateOf(CurrentAffairsConstants.CATEGORY_MIXED) }
    var selectedDifficulty by remember { mutableStateOf(GameDifficulty.MEDIUM) }
    var selectedCount by remember { mutableIntStateOf(10) }
    var isDailyChallenge by remember { mutableStateOf(false) }

    var roundQuestions by remember { mutableStateOf<List<CurrentAffairsQuestion>>(emptyList()) }
    var currentIndex by remember { mutableIntStateOf(0) }
    var timeLeft by remember { mutableIntStateOf(CurrentAffairsConstants.SECONDS_PER_QUESTION) }
    var selectedOption by remember { mutableStateOf<Int?>(null) }
    var timedOut by remember { mutableStateOf(false) }
    var rawScore by remember { mutableIntStateOf(0) }
    var correctCount by remember { mutableIntStateOf(0) }
    var streak by remember { mutableIntStateOf(0) }
    var elapsedTotal by remember { mutableIntStateOf(0) }
    var result by remember { mutableStateOf<GameSessionResult?>(null) }

    val startRound: (Boolean) -> Unit = { daily ->
        val picked = CurrentAffairsLogic.selectQuestions(
            pool = questionBank,
            categoryFilter = if (daily) CurrentAffairsConstants.CATEGORY_MIXED else selectedCategory,
            difficulty = selectedDifficulty,
            targetCount = selectedCount,
            isDailyChallenge = daily
        )
        if (picked.isNotEmpty()) {
            soundEffects.tap()
            isDailyChallenge = daily
            roundQuestions = picked
            currentIndex = 0
            timeLeft = CurrentAffairsConstants.SECONDS_PER_QUESTION
            selectedOption = null
            timedOut = false
            rawScore = 0
            correctCount = 0
            streak = 0
            elapsedTotal = 0
            result = null
            phase = "PLAYING"
        }
    }

    val answered = selectedOption != null || timedOut

    // 30-second per-question countdown timer
    LaunchedEffect(phase, currentIndex, answered) {
        if (phase != "PLAYING" || answered) return@LaunchedEffect
        while (timeLeft > 0) {
            delay(1000L)
            timeLeft -= 1
            elapsedTotal += 1
        }
        if (timeLeft <= 0 && selectedOption == null) {
            timedOut = true
            streak = 0
            soundEffects.wrong()
        }
    }

    val finishRound: () -> Unit = {
        val points = CurrentAffairsLogic.calculateFinalPoints(rawScore, selectedDifficulty, isDailyChallenge)
        val xp = CurrentAffairsLogic.calculateFinalXp(rawScore, selectedDifficulty, isDailyChallenge)
        val title = if (isDailyChallenge) "Current Affairs Daily Challenge" else "Current Affairs Challenge"
        val provisional = GameSessionResult(
            gameKey = GameKeys.CURRENT_AFFAIRS,
            gameTitle = title,
            difficulty = selectedDifficulty,
            score = rawScore,
            pointsEarned = points,
            xpEarned = xp,
            durationSeconds = elapsedTotal.coerceAtLeast(1),
            correctCount = correctCount,
            totalCount = roundQuestions.size
        )
        result = provisional
        phase = "RESULT"
        scope.launch {
            val badges = onRecordResult(provisional)
            result = provisional.copy(newlyUnlockedBadges = badges)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.widthIn(max = 640.dp)) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onExit,
                    modifier = Modifier.testTag("ca_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to arena")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Current Affairs Challenge", style = MaterialTheme.typography.titleMedium, maxLines = 1)
                    Text(
                        text = if (isDailyChallenge && phase != "SETUP") "Daily Challenge • +50 Bonus" else "Nigeria & World Verified Quiz",
                        style = MaterialTheme.typography.labelSmall,
                        color = VictoryGold
                    )
                }
                IconButton(onClick = onToggleSound) {
                    Icon(
                        if (soundEnabled) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                        contentDescription = "Toggle sound",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            when (phase) {
                "SETUP" -> {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColor = VictoryGold.copy(alpha = 0.45f)
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(VictoryGold.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Language, contentDescription = null, tint = VictoryGold, modifier = Modifier.size(34.dp))
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Text("CURRENT AFFAIRS", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold), textAlign = TextAlign.Center)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                "Fact-checked Nigerian & World questions • 30s per question • Explanations & verified sources",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = NeonMint.copy(alpha = 0.14f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.Verified, contentDescription = null, tint = NeonMint, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("${questionBank.count { it.published }} verified published questions", style = MaterialTheme.typography.labelSmall, color = NeonMint)
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Daily Challenge Card
                    GlassCard(
                        onClick = { startRound(true) },
                        borderColor = StreakOrange.copy(alpha = 0.6f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ca_daily_challenge_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(StreakOrange.copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Bolt, contentDescription = null, tint = StreakOrange)
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("DAILY CHALLENGE", style = MaterialTheme.typography.labelSmall, color = StreakOrange)
                                Text("Today's 10 Mixed Questions", style = MaterialTheme.typography.titleSmall)
                                Text("+50 bonus points & +50 bonus XP", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Icon(Icons.Rounded.PlayArrow, contentDescription = "Start Daily Challenge", tint = StreakOrange)
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text("1. Choose Category", style = MaterialTheme.typography.titleSmall)
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            CurrentAffairsConstants.CATEGORY_MIXED,
                            CurrentAffairsConstants.CATEGORY_NIGERIA,
                            CurrentAffairsConstants.CATEGORY_WORLD
                        ).forEach { cat ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = cat },
                                label = { Text(cat) },
                                leadingIcon = if (cat == CurrentAffairsConstants.CATEGORY_WORLD) {
                                    { Icon(Icons.Rounded.Public, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                } else null
                            )
                        }
                    }

                    if (selectedCategory != CurrentAffairsConstants.CATEGORY_MIXED) {
                        Spacer(modifier = Modifier.height(6.dp))
                        val subs = CurrentAffairsConstants.subCategoriesFor(selectedCategory)
                        Text(
                            text = "Topics: ${subs.joinToString(" • ")}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text("2. Select Difficulty", style = MaterialTheme.typography.titleSmall)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        GameDifficulty.entries.forEach { diff ->
                            val selected = selectedDifficulty == diff
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        soundEffects.tap()
                                        selectedDifficulty = diff
                                    },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) ElectricBlue.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(1.5.dp, if (selected) ElectricBlue else MaterialTheme.colorScheme.outline)
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(diff.label, style = MaterialTheme.typography.labelLarge, color = if (selected) ElectricBlue else MaterialTheme.colorScheme.onSurface)
                                    Text("${diff.multiplier}× PTS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text("3. Question Count", style = MaterialTheme.typography.titleSmall)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CurrentAffairsConstants.GAME_MODES.forEach { count ->
                            val selected = selectedCount == count
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        soundEffects.tap()
                                        selectedCount = count
                                    },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) VictoryGold.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(1.5.dp, if (selected) VictoryGold else MaterialTheme.colorScheme.outline)
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text("$count", style = MaterialTheme.typography.titleMedium, color = if (selected) VictoryGold else MaterialTheme.colorScheme.onSurface)
                                    Text("Questions", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(22.dp))

                    Button(
                        onClick = { startRound(false) },
                        enabled = questionBank.any { it.published },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("ca_start_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = Color(0xFF031824))
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("START CHALLENGE", fontWeight = FontWeight.Bold)
                    }
                }

                "PLAYING" -> {
                    val q = roundQuestions.getOrNull(currentIndex)
                    if (q != null) {
                        val timerColor = when {
                            timeLeft <= 5 -> CoralError
                            timeLeft <= 10 -> StreakOrange
                            else -> ElectricBlue
                        }
                        // HUD Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            GlassCard(modifier = Modifier.weight(1f)) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Q ${currentIndex + 1}/${roundQuestions.size}", style = MaterialTheme.typography.labelLarge)
                                    Text("$rawScore pts", style = MaterialTheme.typography.titleSmall, color = ElectricBlue)
                                }
                            }
                            GlassCard(modifier = Modifier.width(96.dp), borderColor = timerColor.copy(alpha = 0.6f)) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.Timer, contentDescription = "Time left", tint = timerColor, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("${timeLeft}s", style = MaterialTheme.typography.titleSmall, color = timerColor)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { (timeLeft.toFloat() / CurrentAffairsConstants.SECONDS_PER_QUESTION.toFloat()).coerceIn(0f, 1f) },
                            color = timerColor,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(99.dp))
                        )

                        if (streak >= 2) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = StreakOrange, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Streak ×$streak${if (streak >= 3) " (+5 bonus!)" else ""}", style = MaterialTheme.typography.labelSmall, color = StreakOrange)
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Question Card
                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            borderColor = ElectricBlue.copy(alpha = 0.35f)
                        ) {
                            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    MetaPill(if (q.category == CurrentAffairsConstants.CATEGORY_NIGERIA) "NIGERIA" else "WORLD", ElectricBlue)
                                    MetaPill(q.subCategory, MaterialTheme.colorScheme.onSurfaceVariant)
                                    MetaPill(
                                        if (q.timeSensitive) "CURRENT EVENT" else "HISTORICAL FACT",
                                        if (q.timeSensitive) VictoryGold else NeonMint
                                    )
                                }
                                Text(q.prompt, style = MaterialTheme.typography.titleMedium)
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Options
                        q.options.forEachIndexed { idx, opt ->
                            val isSelected = selectedOption == idx
                            val isCorrect = idx == q.correctIndex
                            val borderColor = when {
                                answered && isCorrect -> NeonMint
                                answered && isSelected && !isCorrect -> CoralError
                                else -> MaterialTheme.colorScheme.outline
                            }
                            val bgColor = when {
                                answered && isCorrect -> NeonMint.copy(alpha = 0.16f)
                                answered && isSelected && !isCorrect -> CoralError.copy(alpha = 0.16f)
                                else -> MaterialTheme.colorScheme.surfaceContainer
                            }
                            Surface(
                                onClick = {
                                    if (!answered) {
                                        selectedOption = idx
                                        if (idx == q.correctIndex) {
                                            correctCount += 1
                                            streak += 1
                                            rawScore += CurrentAffairsLogic.calculateQuestionScore(true, timeLeft, streak)
                                            soundEffects.correct()
                                        } else {
                                            streak = 0
                                            soundEffects.wrong()
                                        }
                                    }
                                },
                                enabled = !answered,
                                shape = RoundedCornerShape(14.dp),
                                color = bgColor,
                                border = BorderStroke(1.5.dp, borderColor),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .testTag("ca_option_$idx")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(borderColor.copy(alpha = 0.2f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(('A' + idx).toString(), style = MaterialTheme.typography.labelLarge)
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(opt, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                                    if (answered && isCorrect) {
                                        Icon(Icons.Rounded.CheckCircle, contentDescription = "Correct answer", tint = NeonMint)
                                    }
                                }
                            }
                        }

                        if (answered) {
                            Spacer(modifier = Modifier.height(14.dp))
                            val wasRight = selectedOption == q.correctIndex
                            GlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                borderColor = if (wasRight) NeonMint.copy(alpha = 0.6f) else CoralError.copy(alpha = 0.6f)
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = when {
                                            timedOut -> "Time's Up! Correct answer: ${('A' + q.correctIndex)}"
                                            wasRight -> "Correct! +${CurrentAffairsLogic.calculateQuestionScore(true, timeLeft, streak)} pts"
                                            else -> "Not quite — Correct answer: ${('A' + q.correctIndex)}"
                                        },
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (wasRight) NeonMint else CoralError
                                    )
                                    Text(q.explanation, style = MaterialTheme.typography.bodySmall)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Published: ${q.publicationDate} • Last verified: ${q.lastVerifiedDate}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (isSafeHttpsUrl(q.sourceUrl)) {
                                        OutlinedButton(
                                            onClick = {
                                                runCatching {
                                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(q.sourceUrl)))
                                                }
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.height(40.dp)
                                        ) {
                                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Source: ${q.sourceName}", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))
                            Button(
                                onClick = {
                                    soundEffects.tap()
                                    if (currentIndex + 1 < roundQuestions.size) {
                                        currentIndex += 1
                                        timeLeft = CurrentAffairsConstants.SECONDS_PER_QUESTION
                                        selectedOption = null
                                        timedOut = false
                                    } else {
                                        finishRound()
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("ca_next_button"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = Color(0xFF031824))
                            ) {
                                Text(
                                    if (currentIndex + 1 < roundQuestions.size) "Next Question" else "View Results",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                "RESULT" -> {
                    val res = result
                    if (res != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(24.dp))
                                .background(Brush.linearGradient(listOf(CobaltVolt.copy(alpha = 0.25f), VictoryGold.copy(alpha = 0.14f))))
                                .padding(26.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(
                                    modifier = Modifier
                                        .size(68.dp)
                                        .clip(CircleShape)
                                        .background(VictoryGold.copy(alpha = 0.2f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.EmojiEvents, contentDescription = "Challenge complete", tint = VictoryGold, modifier = Modifier.size(38.dp))
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    if (isDailyChallenge) "DAILY CHALLENGE COMPLETE" else "ROUND COMPLETE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = VictoryGold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("${res.correctCount} / ${res.totalCount} Correct", style = MaterialTheme.typography.headlineLarge)
                                Spacer(modifier = Modifier.height(16.dp))
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("+${res.pointsEarned}", style = MaterialTheme.typography.headlineSmall, color = ElectricBlue)
                                        Text("Points", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("+${res.xpEarned}", style = MaterialTheme.typography.headlineSmall, color = NeonMint)
                                        Text("XP", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("${res.durationSeconds}s", style = MaterialTheme.typography.headlineSmall, color = VictoryGold)
                                        Text("Time", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }

                        if (res.newlyUnlockedBadges.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(14.dp))
                            GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = VictoryGold.copy(alpha = 0.55f)) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("NEW BADGES UNLOCKED", style = MaterialTheme.typography.labelSmall, color = VictoryGold)
                                    res.newlyUnlockedBadges.forEach { badge ->
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Rounded.MilitaryTech, contentDescription = null, tint = VictoryGold)
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Column {
                                                Text(badge.title, style = MaterialTheme.typography.titleSmall)
                                                Text("+${badge.xpReward} XP • ${badge.description}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(18.dp))
                        Button(
                            onClick = { phase = "SETUP" },
                            modifier = Modifier.fillMaxWidth().height(50.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = Color(0xFF031824))
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Play Another Round", fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = onExit,
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("Back to Games Hub")
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun MetaPill(label: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = color.copy(alpha = 0.14f)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}
