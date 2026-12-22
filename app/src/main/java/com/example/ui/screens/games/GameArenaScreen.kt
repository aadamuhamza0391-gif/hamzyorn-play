package com.example.ui.screens.games

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.BadgeDefinition
import com.example.data.GameCatalogItem
import com.example.data.GameDifficulty
import com.example.data.GameKeys
import com.example.data.GameSessionResult
import com.example.data.QuizQuestion
import com.example.data.SoundEffects
import com.example.ui.components.GlassCard
import com.example.ui.components.gameAccentColor
import com.example.ui.components.gameIconFor
import com.example.ui.theme.CobaltVolt
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.NeonMint
import com.example.ui.theme.VictoryGold
import kotlinx.coroutines.launch

@Composable
fun GameArenaScreen(
    game: GameCatalogItem,
    allQuestions: List<QuizQuestion>,
    soundEffects: SoundEffects,
    soundEnabled: Boolean,
    onToggleSound: () -> Unit,
    onRecordResult: suspend (GameSessionResult) -> List<BadgeDefinition>,
    onExit: () -> Unit
) {
    BackHandler { onExit() }

    val scope = rememberCoroutineScope()
    var phase by remember { mutableStateOf("INTRO") } // INTRO, PLAYING, RESULT
    var difficulty by remember { mutableStateOf(GameDifficulty.MEDIUM) }
    var restartKey by remember { mutableIntStateOf(0) }
    var hudScore by remember { mutableIntStateOf(0) }
    var hudTime by remember { mutableIntStateOf(0) }
    var result by remember { mutableStateOf<GameSessionResult?>(null) }

    val accent = gameAccentColor(game.gameKey)

    val handleFinish: (Int, Int, Int, Int) -> Unit = { rawScore, correct, total, elapsed ->
        val points = (rawScore * difficulty.multiplier).toInt().coerceAtLeast(20)
        val xp = (rawScore / 3f * difficulty.multiplier).toInt().coerceIn(25, 250)
        val provisional = GameSessionResult(
            gameKey = game.gameKey,
            gameTitle = game.title,
            difficulty = difficulty,
            score = rawScore,
            pointsEarned = points,
            xpEarned = xp,
            durationSeconds = elapsed,
            correctCount = correct,
            totalCount = total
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
        Column(modifier = Modifier.widthIn(max = 600.dp)) {
            // Top Arena Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onExit) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = game.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1
                    )
                    Text(
                        text = if (phase == "PLAYING") "${difficulty.label} Mode" else game.category,
                        style = MaterialTheme.typography.labelSmall,
                        color = accent
                    )
                }
                IconButton(onClick = onToggleSound) {
                    Icon(
                        if (soundEnabled) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                        contentDescription = "Toggle sound",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (phase == "PLAYING") {
                    IconButton(onClick = {
                        soundEffects.tap()
                        hudScore = 0
                        restartKey++
                    }) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Restart game")
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            when (phase) {
                "INTRO" -> {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColor = accent.copy(alpha = 0.45f)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(accent.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    gameIconFor(game.gameKey),
                                    contentDescription = game.title,
                                    tint = accent,
                                    modifier = Modifier.size(38.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = game.title,
                                style = MaterialTheme.typography.headlineMedium,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = game.subtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Instructions", style = MaterialTheme.typography.titleSmall)
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = game.instructions,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text("Select Difficulty", style = MaterialTheme.typography.titleSmall)
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        GameDifficulty.entries.forEach { diff ->
                            val selected = difficulty == diff
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        soundEffects.tap()
                                        difficulty = diff
                                    },
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) accent.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(
                                    1.5.dp,
                                    if (selected) accent else MaterialTheme.colorScheme.outline
                                )
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 14.dp, horizontal = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        diff.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) accent else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        "${diff.multiplier}× PTS",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    Button(
                        onClick = {
                            soundEffects.tap()
                            hudScore = 0
                            hudTime = 0
                            restartKey++
                            phase = "PLAYING"
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("start_game_button"),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElectricBlue,
                            contentColor = Color(0xFF031824)
                        )
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("PLAY NOW", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                    }
                }

                "PLAYING" -> {
                    // Live HUD Bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        GlassCard(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("SCORE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(hudScore.toString(), style = MaterialTheme.typography.titleMedium, color = ElectricBlue)
                            }
                        }
                        GlassCard(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Icon(Icons.Rounded.Timer, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                                Text("${hudTime}s", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    key(restartKey) {
                        when (game.gameKey) {
                            GameKeys.MATH -> MathChallengeGame(
                                difficulty = difficulty,
                                soundEffects = soundEffects,
                                onScoreChange = { hudScore = it },
                                onTimeChange = { hudTime = it },
                                onFinished = handleFinish
                            )
                            GameKeys.GENERAL_KNOWLEDGE -> MultipleChoiceQuizGame(
                                questions = allQuestions.filter { it.category == GameKeys.GENERAL_KNOWLEDGE || it.subject == "General Knowledge" },
                                difficulty = difficulty,
                                soundEffects = soundEffects,
                                onScoreChange = { hudScore = it },
                                onTimeChange = { hudTime = it },
                                onFinished = handleFinish
                            )
                            GameKeys.GEOGRAPHY -> MultipleChoiceQuizGame(
                                questions = allQuestions.filter { it.category == GameKeys.GEOGRAPHY || it.subject == "Geography" },
                                difficulty = difficulty,
                                soundEffects = soundEffects,
                                onScoreChange = { hudScore = it },
                                onTimeChange = { hudTime = it },
                                onFinished = handleFinish
                            )
                            GameKeys.SCIENCE -> MultipleChoiceQuizGame(
                                questions = allQuestions.filter { it.category == GameKeys.SCIENCE || it.subject == "General Science" },
                                difficulty = difficulty,
                                soundEffects = soundEffects,
                                onScoreChange = { hudScore = it },
                                onTimeChange = { hudTime = it },
                                onFinished = handleFinish
                            )
                            GameKeys.VOCABULARY -> MultipleChoiceQuizGame(
                                questions = allQuestions.filter { it.category == GameKeys.VOCABULARY || it.subject == "English Language" },
                                difficulty = difficulty,
                                soundEffects = soundEffects,
                                onScoreChange = { hudScore = it },
                                onTimeChange = { hudTime = it },
                                onFinished = handleFinish
                            )
                            GameKeys.WORD_GUESS -> WordGuessingGame(
                                difficulty = difficulty,
                                soundEffects = soundEffects,
                                onScoreChange = { hudScore = it },
                                onTimeChange = { hudTime = it },
                                onFinished = handleFinish
                            )
                            GameKeys.MEMORY_MATCH -> MemoryMatchingGame(
                                difficulty = difficulty,
                                soundEffects = soundEffects,
                                onScoreChange = { hudScore = it },
                                onTimeChange = { hudTime = it },
                                onFinished = handleFinish
                            )
                            GameKeys.BRAIN_PUZZLE -> BrainPuzzleGame(
                                difficulty = difficulty,
                                soundEffects = soundEffects,
                                onScoreChange = { hudScore = it },
                                onTimeChange = { hudTime = it },
                                onFinished = handleFinish
                            )
                            GameKeys.NUMBER_PUZZLE -> NumberSlidingPuzzleGame(
                                difficulty = difficulty,
                                soundEffects = soundEffects,
                                onScoreChange = { hudScore = it },
                                onTimeChange = { hudTime = it },
                                onFinished = handleFinish
                            )
                            GameKeys.REACTION_SPEED -> ReactionSpeedGame(
                                difficulty = difficulty,
                                soundEffects = soundEffects,
                                onScoreChange = { hudScore = it },
                                onTimeChange = { hudTime = it },
                                onFinished = handleFinish
                            )
                            else -> MultipleChoiceQuizGame(
                                questions = allQuestions,
                                difficulty = difficulty,
                                soundEffects = soundEffects,
                                onScoreChange = { hudScore = it },
                                onTimeChange = { hudTime = it },
                                onFinished = handleFinish
                            )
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
                                .background(Brush.linearGradient(listOf(CobaltVolt.copy(alpha = 0.25f), ElectricBlue.copy(alpha = 0.14f))))
                                .padding(28.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(
                                    modifier = Modifier
                                        .size(72.dp)
                                        .clip(CircleShape)
                                        .background(VictoryGold.copy(alpha = 0.2f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.EmojiEvents, contentDescription = "Victory", tint = VictoryGold, modifier = Modifier.size(40.dp))
                                }
                                Spacer(modifier = Modifier.height(14.dp))
                                Text("ROUND COMPLETE", style = MaterialTheme.typography.labelSmall, color = ElectricBlue)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("${res.score} Score", style = MaterialTheme.typography.displaySmall, color = MaterialTheme.colorScheme.onSurface)
                                Spacer(modifier = Modifier.height(18.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly
                                ) {
                                    ResultStat("+${res.pointsEarned}", "Points", ElectricBlue)
                                    ResultStat("+${res.xpEarned}", "XP", NeonMint)
                                    ResultStat("${res.durationSeconds}s", "Time", VictoryGold)
                                }
                            }
                        }

                        if (res.newlyUnlockedBadges.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(16.dp))
                            GlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                borderColor = VictoryGold.copy(alpha = 0.5f)
                            ) {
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

                        Spacer(modifier = Modifier.height(22.dp))
                        Button(
                            onClick = {
                                soundEffects.tap()
                                hudScore = 0
                                hudTime = 0
                                restartKey++
                                phase = "PLAYING"
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ElectricBlue,
                                contentColor = Color(0xFF031824)
                            )
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Play Again")
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = onExit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("Back to Arena")
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun ResultStat(value: String, label: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.headlineMedium, color = color)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
