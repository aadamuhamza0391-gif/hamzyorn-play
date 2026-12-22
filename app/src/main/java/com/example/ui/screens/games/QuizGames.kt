package com.example.ui.screens.games

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.GameDifficulty
import com.example.data.QuizQuestion
import com.example.data.SoundEffects
import com.example.ui.components.GlassCard
import com.example.ui.theme.CoralError
import com.example.ui.theme.NeonMint
import com.example.ui.theme.StreakOrange
import kotlinx.coroutines.delay
import kotlin.random.Random

private data class MathProblem(
    val expression: String,
    val answer: Int,
    val options: List<Int>,
    val explanation: String
)

private fun generateMathProblem(difficulty: GameDifficulty): MathProblem {
    val opPool = when (difficulty) {
        GameDifficulty.EASY -> listOf("+", "-")
        GameDifficulty.MEDIUM -> listOf("+", "-", "×")
        GameDifficulty.HARD -> listOf("+", "-", "×", "÷")
    }
    val op = opPool.random()
    val a: Int
    val b: Int
    val ans: Int
    val expr: String
    val expl: String
    when (op) {
        "+" -> {
            val max = when (difficulty) { GameDifficulty.EASY -> 25; GameDifficulty.MEDIUM -> 75; GameDifficulty.HARD -> 160 }
            a = Random.nextInt(5, max)
            b = Random.nextInt(4, max)
            ans = a + b
            expr = "$a + $b = ?"
            expl = "$a plus $b equals $ans."
        }
        "-" -> {
            val max = when (difficulty) { GameDifficulty.EASY -> 30; GameDifficulty.MEDIUM -> 90; GameDifficulty.HARD -> 180 }
            val x = Random.nextInt(10, max)
            val y = Random.nextInt(3, x)
            a = x; b = y; ans = x - y
            expr = "$a − $b = ?"
            expl = "Subtracting $b from $a leaves $ans."
        }
        "×" -> {
            val maxA = if (difficulty == GameDifficulty.MEDIUM) 12 else 18
            val maxB = if (difficulty == GameDifficulty.MEDIUM) 12 else 15
            a = Random.nextInt(3, maxA + 1)
            b = Random.nextInt(2, maxB + 1)
            ans = a * b
            expr = "$a × $b = ?"
            expl = "$a groups of $b equals $ans."
        }
        else -> {
            b = Random.nextInt(2, 13)
            ans = Random.nextInt(3, 18)
            a = b * ans
            expr = "$a ÷ $b = ?"
            expl = "Since $b × $ans = $a, the quotient is $ans."
        }
    }
    val opts = mutableSetOf(ans)
    while (opts.size < 4) {
        val delta = listOf(-10, -5, -4, -3, -2, -1, 1, 2, 3, 4, 5, 10).random()
        val candidate = ans + delta
        if (candidate >= 0) opts.add(candidate)
    }
    return MathProblem(expr, ans, opts.shuffled(), expl)
}

@Composable
fun MathChallengeGame(
    difficulty: GameDifficulty,
    soundEffects: SoundEffects,
    onScoreChange: (Int) -> Unit,
    onTimeChange: (Int) -> Unit,
    onFinished: (score: Int, correct: Int, total: Int, elapsedSec: Int) -> Unit
) {
    val totalTime = difficulty.timeSeconds
    var timeLeft by remember { mutableIntStateOf(totalTime) }
    var score by remember { mutableIntStateOf(0) }
    var streak by remember { mutableIntStateOf(0) }
    var correctCount by remember { mutableIntStateOf(0) }
    var totalAnswered by remember { mutableIntStateOf(0) }
    var problem by remember { mutableStateOf(generateMathProblem(difficulty)) }
    var selected by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(Unit) {
        onTimeChange(totalTime)
        onScoreChange(0)
        while (timeLeft > 0) {
            delay(1000L)
            timeLeft--
            onTimeChange(timeLeft)
        }
        soundEffects.victory()
        onFinished(score, correctCount, totalAnswered.coerceAtLeast(1), totalTime)
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        LinearProgressIndicator(
            progress = { timeLeft.toFloat() / totalTime.toFloat() },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(50)),
            color = if (timeLeft <= 10) CoralError else MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
        )

        if (streak >= 2) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = StreakOrange, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "${streak}× Combo Streak!",
                    style = MaterialTheme.typography.labelLarge,
                    color = StreakOrange
                )
            }
        }

        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 32.dp, horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "SOLVE FAST",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = problem.expression,
                    style = MaterialTheme.typography.displayLarge.copy(fontSize = 38.sp),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
            }
        }

        LaunchedEffect(selected) {
            if (selected != null) {
                delay(380L)
                problem = generateMathProblem(difficulty)
                selected = null
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            problem.options.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    pair.forEach { opt ->
                        val isPicked = selected == opt
                        val isRight = opt == problem.answer
                        val bgColor by animateColorAsState(
                            targetValue = when {
                                selected == null -> MaterialTheme.colorScheme.surfaceContainerHigh
                                isRight -> NeonMint.copy(alpha = 0.25f)
                                isPicked -> CoralError.copy(alpha = 0.28f)
                                else -> MaterialTheme.colorScheme.surfaceContainer
                            },
                            label = "math_opt"
                        )
                        val borderCol = when {
                            selected == null -> MaterialTheme.colorScheme.outline
                            isRight -> NeonMint
                            isPicked -> CoralError
                            else -> MaterialTheme.colorScheme.outlineVariant
                        }
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(68.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable(enabled = selected == null && timeLeft > 0) {
                                    selected = opt
                                    totalAnswered++
                                    if (opt == problem.answer) {
                                        soundEffects.correct()
                                        correctCount++
                                        streak++
                                        val pts = (20 + (streak - 1) * 5)
                                        score += pts
                                        onScoreChange(score)
                                    } else {
                                        soundEffects.wrong()
                                        streak = 0
                                    }
                                },
                            shape = RoundedCornerShape(16.dp),
                            color = bgColor,
                            border = BorderStroke(1.5.dp, borderCol)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = opt.toString(),
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MultipleChoiceQuizGame(
    questions: List<QuizQuestion>,
    difficulty: GameDifficulty,
    soundEffects: SoundEffects,
    onScoreChange: (Int) -> Unit,
    onTimeChange: (Int) -> Unit,
    onFinished: (score: Int, correct: Int, total: Int, elapsedSec: Int) -> Unit
) {
    val activeQuestions = remember(questions, difficulty) {
        val preferred = questions.filter { it.difficulty == difficulty.name }
        val pool = if (preferred.size >= 6) preferred else questions
        pool.shuffled().take(8)
    }

    var index by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }
    var correctCount by remember { mutableIntStateOf(0) }
    var streak by remember { mutableIntStateOf(0) }
    var selectedOption by remember { mutableStateOf<Int?>(null) }
    var elapsedSec by remember { mutableIntStateOf(0) }
    val perQuestionTime = when (difficulty) {
        GameDifficulty.EASY -> 20
        GameDifficulty.MEDIUM -> 15
        GameDifficulty.HARD -> 12
    }
    var questionTimer by remember { mutableIntStateOf(perQuestionTime) }

    LaunchedEffect(index, selectedOption) {
        if (selectedOption != null) return@LaunchedEffect
        questionTimer = perQuestionTime
        onTimeChange(questionTimer)
        while (questionTimer > 0 && selectedOption == null) {
            delay(1000L)
            questionTimer--
            elapsedSec++
            onTimeChange(questionTimer)
        }
        if (selectedOption == null) {
            soundEffects.wrong()
            streak = 0
            selectedOption = -1 // timeout sentinel
        }
    }

    if (activeQuestions.isEmpty()) {
        Text("No questions available yet.", style = MaterialTheme.typography.bodyLarge)
        return
    }

    val current = activeQuestions[index]

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Question ${index + 1} of ${activeQuestions.size}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            if (streak >= 2) {
                Text(
                    text = "${streak}× Streak",
                    style = MaterialTheme.typography.labelMedium,
                    color = StreakOrange
                )
            }
        }

        LinearProgressIndicator(
            progress = { (index + 1).toFloat() / activeQuestions.size.toFloat() },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(50))
        )

        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = current.subject.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = current.prompt,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            current.options.forEachIndexed { optIdx, text ->
                val isCorrect = optIdx == current.correctIndex.toInt()
                val isChosen = selectedOption == optIdx
                val revealed = selectedOption != null
                val bg by animateColorAsState(
                    targetValue = when {
                        !revealed -> MaterialTheme.colorScheme.surfaceContainerHigh
                        isCorrect -> NeonMint.copy(alpha = 0.22f)
                        isChosen -> CoralError.copy(alpha = 0.22f)
                        else -> MaterialTheme.colorScheme.surfaceContainer
                    },
                    label = "quiz_bg"
                )
                val border = when {
                    !revealed -> MaterialTheme.colorScheme.outline
                    isCorrect -> NeonMint
                    isChosen -> CoralError
                    else -> MaterialTheme.colorScheme.outlineVariant
                }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(enabled = !revealed) {
                            selectedOption = optIdx
                            if (isCorrect) {
                                soundEffects.correct()
                                correctCount++
                                streak++
                                val pts = 20 + questionTimer + (streak - 1) * 5
                                score += pts
                                onScoreChange(score)
                            } else {
                                soundEffects.wrong()
                                streak = 0
                            }
                        }
                        .testTag("quiz_option_$optIdx"),
                    shape = RoundedCornerShape(14.dp),
                    color = bg,
                    border = BorderStroke(1.3.dp, border)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = ('A' + optIdx).toString(),
                                style = MaterialTheme.typography.labelLarge,
                                color = if (revealed && isCorrect) NeonMint else MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = text,
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        if (revealed && isCorrect) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = "Correct", tint = NeonMint, modifier = Modifier.size(20.dp))
                        } else if (revealed && isChosen) {
                            Icon(Icons.Rounded.Close, contentDescription = "Incorrect", tint = CoralError, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }

        if (selectedOption != null) {
            GlassCard(
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        Icons.Rounded.Lightbulb,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = current.explanation,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Button(
                onClick = {
                    soundEffects.tap()
                    if (index + 1 >= activeQuestions.size) {
                        soundEffects.victory()
                        onFinished(score, correctCount, activeQuestions.size, elapsedSec.coerceAtLeast(1))
                    } else {
                        index++
                        selectedOption = null
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("quiz_next_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Text(
                    if (index + 1 >= activeQuestions.size) "See Results" else "Next Question",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}
