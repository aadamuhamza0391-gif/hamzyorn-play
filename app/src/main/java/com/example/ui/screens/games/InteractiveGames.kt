package com.example.ui.screens.games

import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.GameDifficulty
import com.example.data.SoundEffects
import com.example.data.StarterContent
import com.example.ui.components.GlassCard
import com.example.ui.theme.CobaltVolt
import com.example.ui.theme.CoralError
import com.example.ui.theme.CyberPurple
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.NeonMint
import com.example.ui.theme.StreakOrange
import com.example.ui.theme.VictoryGold
import kotlinx.coroutines.delay
import kotlin.random.Random

// --- 1. WORD GUESSING GAME ---
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WordGuessingGame(
    difficulty: GameDifficulty,
    soundEffects: SoundEffects,
    onScoreChange: (Int) -> Unit,
    onTimeChange: (Int) -> Unit,
    onFinished: (score: Int, correct: Int, total: Int, elapsedSec: Int) -> Unit
) {
    val words = remember { StarterContent.wordGuessEntries.shuffled().take(3) }
    var round by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }
    var wordsSolved by remember { mutableIntStateOf(0) }
    val maxLives = when (difficulty) {
        GameDifficulty.EASY -> 7
        GameDifficulty.MEDIUM -> 6
        GameDifficulty.HARD -> 5
    }
    var wrongCount by remember(round) { mutableIntStateOf(0) }
    var guessed by remember(round) { mutableStateOf(setOf<Char>()) }
    var roundState by remember(round) { mutableStateOf("PLAYING") } // PLAYING, WON, LOST
    var elapsedSec by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        onTimeChange(0)
        while (true) {
            delay(1000L)
            elapsedSec++
            onTimeChange(elapsedSec)
        }
    }

    val (secret, clue) = words[round]
    val allRevealed = secret.all { it in guessed }

    LaunchedEffect(guessed, wrongCount) {
        if (roundState == "PLAYING") {
            if (allRevealed) {
                soundEffects.victory()
                val pts = 40 + (maxLives - wrongCount) * 10
                score += pts
                wordsSolved++
                onScoreChange(score)
                roundState = "WON"
            } else if (wrongCount >= maxLives) {
                soundEffects.wrong()
                roundState = "LOST"
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Word ${round + 1} of ${words.size}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                repeat(maxLives) { i ->
                    Icon(
                        imageVector = if (i < maxLives - wrongCount) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = null,
                        tint = if (i < maxLives - wrongCount) CoralError else MaterialTheme.colorScheme.outline,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("CLUE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.height(6.dp))
                Text(clue, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
                Spacer(modifier = Modifier.height(20.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    secret.forEach { ch ->
                        val show = ch in guessed || roundState == "LOST"
                        Box(
                            modifier = Modifier
                                .size(width = 30.dp, height = 40.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (show) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceContainerHighest
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (show) ch.toString() else "_",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (roundState == "LOST" && ch !in guessed) CoralError else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        if (roundState == "PLAYING") {
            val alphabet = ('A'..'Z').toList()
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                alphabet.forEach { letter ->
                    val already = letter in guessed
                    val hit = already && letter in secret
                    Surface(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(width = 40.dp, height = 44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(enabled = !already) {
                                guessed = guessed + letter
                                if (letter in secret) soundEffects.correct()
                                else {
                                    soundEffects.wrong()
                                    wrongCount++
                                }
                            },
                        shape = RoundedCornerShape(10.dp),
                        color = when {
                            hit -> NeonMint.copy(alpha = 0.25f)
                            already -> CoralError.copy(alpha = 0.18f)
                            else -> MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        border = BorderStroke(
                            1.dp,
                            when {
                                hit -> NeonMint
                                already -> CoralError.copy(alpha = 0.5f)
                                else -> MaterialTheme.colorScheme.outline
                            }
                        )
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = letter.toString(),
                                style = MaterialTheme.typography.labelLarge,
                                color = if (already && !hit) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        } else {
            GlassCard(
                containerColor = if (roundState == "WON") NeonMint.copy(alpha = 0.16f) else CoralError.copy(alpha = 0.16f),
                borderColor = if (roundState == "WON") NeonMint else CoralError,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        if (roundState == "WON") "Solved! +${40 + (maxLives - wrongCount) * 10} pts" else "The word was $secret",
                        style = MaterialTheme.typography.titleMedium,
                        color = if (roundState == "WON") NeonMint else CoralError
                    )
                }
            }
            Button(
                onClick = {
                    if (round + 1 >= words.size) {
                        onFinished(score, wordsSolved, words.size, elapsedSec.coerceAtLeast(1))
                    } else {
                        round++
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(if (round + 1 >= words.size) "See Results" else "Next Word")
            }
        }
    }
}

// --- 2. MEMORY MATCHING GAME ---
private data class MemoryCard(
    val id: Int,
    val pairId: Int,
    val icon: ImageVector,
    val color: Color,
    val faceUp: Boolean = false,
    val matched: Boolean = false
)

@Composable
fun MemoryMatchingGame(
    difficulty: GameDifficulty,
    soundEffects: SoundEffects,
    onScoreChange: (Int) -> Unit,
    onTimeChange: (Int) -> Unit,
    onFinished: (score: Int, correct: Int, total: Int, elapsedSec: Int) -> Unit
) {
    val pairCount = when (difficulty) {
        GameDifficulty.EASY -> 6 // 12 cards (3x4)
        GameDifficulty.MEDIUM -> 8 // 16 cards (4x4)
        GameDifficulty.HARD -> 8
    }
    val columns = if (difficulty == GameDifficulty.EASY) 3 else 4
    val palette = listOf(
        Icons.Rounded.Bolt to StreakOrange,
        Icons.Rounded.Code to ElectricBlue,
        Icons.Rounded.Science to NeonMint,
        Icons.Rounded.Public to CobaltVolt,
        Icons.Rounded.Psychology to CyberPurple,
        Icons.Rounded.RocketLaunch to VictoryGold,
        Icons.Rounded.Shield to ElectricBlue,
        Icons.Rounded.Memory to CoralError
    )

    val cards = remember(difficulty) {
        mutableStateListOf<MemoryCard>().apply {
            val deck = palette.take(pairCount).flatMapIndexed { idx, (icon, color) ->
                listOf(
                    MemoryCard(idx * 2, idx, icon, color),
                    MemoryCard(idx * 2 + 1, idx, icon, color)
                )
            }.shuffled()
            addAll(deck)
        }
    }
    var firstIdx by remember { mutableStateOf<Int?>(null) }
    var secondIdx by remember { mutableStateOf<Int?>(null) }
    var moves by remember { mutableIntStateOf(0) }
    var matchedPairs by remember { mutableIntStateOf(0) }
    var elapsedSec by remember { mutableIntStateOf(0) }
    var busy by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        while (matchedPairs < pairCount) {
            delay(1000L)
            elapsedSec++
            onTimeChange(elapsedSec)
        }
    }

    LaunchedEffect(secondIdx) {
        val i1 = firstIdx
        val i2 = secondIdx
        if (i1 != null && i2 != null) {
            busy = true
            delay(550L)
            if (cards[i1].pairId == cards[i2].pairId) {
                soundEffects.correct()
                cards[i1] = cards[i1].copy(matched = true)
                cards[i2] = cards[i2].copy(matched = true)
                matchedPairs++
                val runningScore = (matchedPairs * 25 - (moves - matchedPairs).coerceAtLeast(0) * 3).coerceAtLeast(10)
                onScoreChange(runningScore)
                if (matchedPairs == pairCount) {
                    delay(300L)
                    soundEffects.victory()
                    val finalScore = (pairCount * 30 - (moves - pairCount).coerceAtLeast(0) * 4).coerceAtLeast(40)
                    onFinished(finalScore, pairCount, moves, elapsedSec.coerceAtLeast(1))
                }
            } else {
                soundEffects.wrong()
                cards[i1] = cards[i1].copy(faceUp = false)
                cards[i2] = cards[i2].copy(faceUp = false)
            }
            firstIdx = null
            secondIdx = null
            busy = false
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Moves: $moves", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("Pairs: $matchedPairs / $pairCount", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            cards.chunked(columns).forEachIndexed { rowIdx, rowCards ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowCards.forEachIndexed { colIdx, card ->
                        val actualIdx = rowIdx * columns + colIdx
                        val show = card.faceUp || card.matched
                        val bg by animateColorAsState(
                            targetValue = when {
                                card.matched -> NeonMint.copy(alpha = 0.22f)
                                show -> MaterialTheme.colorScheme.surfaceContainerHighest
                                else -> MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                            label = "mem_card"
                        )
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable(enabled = !busy && !show) {
                                    soundEffects.flip()
                                    cards[actualIdx] = card.copy(faceUp = true)
                                    if (firstIdx == null) {
                                        firstIdx = actualIdx
                                    } else {
                                        moves++
                                        secondIdx = actualIdx
                                    }
                                },
                            shape = RoundedCornerShape(16.dp),
                            color = bg,
                            border = BorderStroke(
                                1.5.dp,
                                when {
                                    card.matched -> NeonMint
                                    show -> card.color
                                    else -> MaterialTheme.colorScheme.outline
                                }
                            )
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (show) {
                                    Icon(card.icon, contentDescription = "Symbol", tint = card.color, modifier = Modifier.size(34.dp))
                                } else {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = "Hidden card", tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f), modifier = Modifier.size(24.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// --- 3. BRAIN PUZZLE GAME ---
@Composable
fun BrainPuzzleGame(
    difficulty: GameDifficulty,
    soundEffects: SoundEffects,
    onScoreChange: (Int) -> Unit,
    onTimeChange: (Int) -> Unit,
    onFinished: (score: Int, correct: Int, total: Int, elapsedSec: Int) -> Unit
) {
    val puzzles = remember(difficulty) {
        StarterContent.brainPuzzles.shuffled().take(6)
    }
    var index by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }
    var correct by remember { mutableIntStateOf(0) }
    var selected by remember { mutableStateOf<Int?>(null) }
    var elapsed by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(1000L)
            elapsed++
            onTimeChange(elapsed)
        }
    }

    val current = puzzles[index]

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(
            "Puzzle ${index + 1} of ${puzzles.size}",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary
        )
        GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = VictoryGold.copy(alpha = 0.5f)) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text("LOGIC CHALLENGE", style = MaterialTheme.typography.labelSmall, color = VictoryGold)
                Spacer(modifier = Modifier.height(8.dp))
                Text(current.prompt, style = MaterialTheme.typography.titleLarge)
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            current.options.forEachIndexed { idx, label ->
                val revealed = selected != null
                val isRight = idx == current.correctIndex
                val isChosen = idx == selected
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(enabled = !revealed) {
                            selected = idx
                            if (isRight) {
                                soundEffects.correct()
                                correct++
                                score += 30
                                onScoreChange(score)
                            } else soundEffects.wrong()
                        },
                    shape = RoundedCornerShape(14.dp),
                    color = when {
                        !revealed -> MaterialTheme.colorScheme.surfaceContainerHigh
                        isRight -> NeonMint.copy(alpha = 0.22f)
                        isChosen -> CoralError.copy(alpha = 0.22f)
                        else -> MaterialTheme.colorScheme.surfaceContainer
                    },
                    border = BorderStroke(
                        1.4.dp,
                        when {
                            !revealed -> MaterialTheme.colorScheme.outline
                            isRight -> NeonMint
                            isChosen -> CoralError
                            else -> MaterialTheme.colorScheme.outlineVariant
                        }
                    )
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp)
                    )
                }
            }
        }
        if (selected != null) {
            GlassCard(
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
                    Icon(Icons.Rounded.Lightbulb, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(current.explanation, style = MaterialTheme.typography.bodyMedium)
                }
            }
            Button(
                onClick = {
                    if (index + 1 >= puzzles.size) {
                        soundEffects.victory()
                        onFinished(score, correct, puzzles.size, elapsed.coerceAtLeast(1))
                    } else {
                        index++
                        selected = null
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(if (index + 1 >= puzzles.size) "See Results" else "Next Puzzle")
            }
        }
    }
}

// --- 4. NUMBER SLIDING PUZZLE (3x3 8-PUZZLE) ---
private fun generateSolvableBoard(shuffleSteps: Int): List<Int> {
    val board = mutableListOf(1, 2, 3, 4, 5, 6, 7, 8, 0)
    var emptyIdx = 8
    var lastMoved = -1
    repeat(shuffleSteps) {
        val r = emptyIdx / 3
        val c = emptyIdx % 3
        val neighbors = buildList {
            if (r > 0) add(emptyIdx - 3)
            if (r < 2) add(emptyIdx + 3)
            if (c > 0) add(emptyIdx - 1)
            if (c < 2) add(emptyIdx + 1)
        }.filter { it != lastMoved }
        val pick = neighbors.random()
        board[emptyIdx] = board[pick]
        board[pick] = 0
        lastMoved = emptyIdx
        emptyIdx = pick
    }
    return board
}

@Composable
fun NumberSlidingPuzzleGame(
    difficulty: GameDifficulty,
    soundEffects: SoundEffects,
    onScoreChange: (Int) -> Unit,
    onTimeChange: (Int) -> Unit,
    onFinished: (score: Int, correct: Int, total: Int, elapsedSec: Int) -> Unit
) {
    val steps = when (difficulty) {
        GameDifficulty.EASY -> 14
        GameDifficulty.MEDIUM -> 28
        GameDifficulty.HARD -> 50
    }
    val target = listOf(1, 2, 3, 4, 5, 6, 7, 8, 0)
    var board by remember(difficulty) { mutableStateOf(generateSolvableBoard(steps)) }
    var moves by remember { mutableIntStateOf(0) }
    var elapsed by remember { mutableIntStateOf(0) }
    var solved by remember { mutableStateOf(false) }

    LaunchedEffect(solved) {
        while (!solved) {
            delay(1000L)
            elapsed++
            onTimeChange(elapsed)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Arrange 1 → 8", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            Text("Moves: $moves", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            for (r in 0..2) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    for (c in 0..2) {
                        val idx = r * 3 + c
                        val value = board[idx]
                        val inPlace = value != 0 && value == idx + 1
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(18.dp))
                                .clickable(enabled = value != 0 && !solved) {
                                    val empty = board.indexOf(0)
                                    val er = empty / 3
                                    val ec = empty % 3
                                    val adjacent = (kotlin.math.abs(r - er) + kotlin.math.abs(c - ec)) == 1
                                    if (adjacent) {
                                        soundEffects.tap()
                                        val next = board.toMutableList()
                                        next[empty] = value
                                        next[idx] = 0
                                        board = next
                                        moves++
                                        val running = (180 - moves * 2).coerceAtLeast(30)
                                        onScoreChange(running)
                                        if (next == target) {
                                            solved = true
                                            soundEffects.victory()
                                            onFinished(running, 8, moves, elapsed.coerceAtLeast(1))
                                        }
                                    }
                                },
                            shape = RoundedCornerShape(18.dp),
                            color = when {
                                value == 0 -> MaterialTheme.colorScheme.surfaceContainerLowest
                                inPlace -> MaterialTheme.colorScheme.primaryContainer
                                else -> MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                            border = BorderStroke(
                                1.5.dp,
                                when {
                                    value == 0 -> MaterialTheme.colorScheme.outlineVariant
                                    inPlace -> ElectricBlue
                                    else -> MaterialTheme.colorScheme.outline
                                }
                            )
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (value != 0) {
                                    Text(
                                        text = value.toString(),
                                        style = MaterialTheme.typography.displaySmall,
                                        color = if (inPlace) ElectricBlue else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        Text(
            "Tap any tile next to the empty space to slide it.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

// --- 5. REACTION SPEED GAME ---
@Composable
fun ReactionSpeedGame(
    difficulty: GameDifficulty,
    soundEffects: SoundEffects,
    onScoreChange: (Int) -> Unit,
    onTimeChange: (Int) -> Unit,
    onFinished: (score: Int, correct: Int, total: Int, elapsedSec: Int) -> Unit
) {
    val totalRounds = 5
    var round by remember { mutableIntStateOf(0) }
    var phase by remember { mutableStateOf("WAITING") } // WAITING, READY, TOO_EARLY, RESULT
    var greenShownAt by remember { mutableLongStateOf(0L) }
    var lastMs by remember { mutableIntStateOf(0) }
    val times = remember { mutableStateListOf<Int>() }
    var totalElapsed by remember { mutableIntStateOf(0) }

    LaunchedEffect(round, phase) {
        if (phase == "WAITING") {
            val minDelay = when (difficulty) {
                GameDifficulty.EASY -> 1400L
                GameDifficulty.MEDIUM -> 1100L
                GameDifficulty.HARD -> 900L
            }
            val waitMs = minDelay + Random.nextLong(1800L)
            delay(waitMs)
            greenShownAt = System.nanoTime()
            phase = "READY"
            soundEffects.alert()
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            delay(1000L)
            totalElapsed++
            onTimeChange(totalElapsed)
        }
    }

    val boxColor = when (phase) {
        "READY" -> NeonMint
        "TOO_EARLY" -> CoralError
        "RESULT" -> ElectricBlue.copy(alpha = 0.25f)
        else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Round ${minOf(round + 1, totalRounds)} / $totalRounds", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            if (times.isNotEmpty()) {
                Text("Avg: ${times.average().toInt()} ms", style = MaterialTheme.typography.labelLarge, color = NeonMint)
            }
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(270.dp)
                .clip(RoundedCornerShape(24.dp))
                .clickable {
                    when (phase) {
                        "WAITING" -> {
                            soundEffects.wrong()
                            phase = "TOO_EARLY"
                        }
                        "READY" -> {
                            val ms = ((System.nanoTime() - greenShownAt) / 1_000_000L).toInt().coerceAtLeast(80)
                            lastMs = ms
                            times.add(ms)
                            soundEffects.correct()
                            val avg = times.average().toInt()
                            val currentScore = (500 - avg).coerceAtLeast(40) / 2
                            onScoreChange(currentScore)
                            phase = "RESULT"
                        }
                        "TOO_EARLY" -> {
                            phase = "WAITING"
                        }
                        "RESULT" -> {
                            if (round + 1 >= totalRounds) {
                                soundEffects.victory()
                                val avg = times.average().toInt()
                                val finalScore = ((520 - avg).coerceAtLeast(60) * 0.65).toInt()
                                onFinished(finalScore, totalRounds, totalRounds, totalElapsed.coerceAtLeast(1))
                            } else {
                                round++
                                phase = "WAITING"
                            }
                        }
                    }
                },
            shape = RoundedCornerShape(24.dp),
            color = boxColor,
            border = BorderStroke(2.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    Icons.Rounded.Bolt,
                    contentDescription = null,
                    tint = if (phase == "READY") Color(0xFF022117) else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(48.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = when (phase) {
                        "WAITING" -> "Hold Steady...\nWait for GREEN"
                        "READY" -> "TAP NOW!"
                        "TOO_EARLY" -> "Too Early!\nTap to retry round"
                        else -> "$lastMs ms\nTap for next round"
                    },
                    style = MaterialTheme.typography.headlineMedium,
                    color = if (phase == "READY") Color(0xFF022117) else MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
            }
        }

        if (times.isNotEmpty()) {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    times.forEachIndexed { idx, ms ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("R${idx + 1}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("${ms}ms", style = MaterialTheme.typography.labelMedium, color = ElectricBlue)
                        }
                    }
                }
            }
        }
    }
}
