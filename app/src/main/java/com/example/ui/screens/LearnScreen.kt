package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.Lesson
import com.example.data.LessonProgress
import com.example.data.StarterContent
import com.example.ui.components.GlassCard
import com.example.ui.components.subjectIconFor
import com.example.ui.theme.CoralError
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.NeonMint
import com.example.ui.theme.VoidNavy

@Composable
fun LearnScreen(
    lessons: List<Lesson>,
    progress: List<LessonProgress>,
    selectedLesson: Lesson?,
    onSelectLesson: (Lesson?) -> Unit,
    onCompleteLesson: (Lesson, Int) -> Unit
) {
    if (selectedLesson != null) {
        LessonDetailView(
            lesson = selectedLesson,
            alreadyCompleted = progress.any { it.lessonId == selectedLesson.id && it.completed },
            onBack = { onSelectLesson(null) },
            onComplete = { score -> onCompleteLesson(selectedLesson, score) }
        )
        return
    }

    var selectedSubject by remember { mutableStateOf("All") }
    val published = remember(lessons) { lessons.filter { it.published } }
    val subjects = remember(published) {
        listOf("All") + (StarterContent.subjects + published.map { it.subject }).distinct()
    }
    val completedIds = remember(progress) { progress.filter { it.completed }.map { it.lessonId }.toSet() }
    val filtered = remember(published, selectedSubject) {
        if (selectedSubject == "All") published else published.filter { it.subject == selectedSubject }
    }
    val overallPct = if (published.isEmpty()) 0f else completedIds.intersect(published.map { it.id }.toSet()).size.toFloat() / published.size

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(148.dp)
                        .clip(RoundedCornerShape(20.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_learn_banner),
                        contentDescription = "Learning hub banner",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Brush.horizontalGradient(listOf(VoidNavy.copy(alpha = 0.92f), VoidNavy.copy(alpha = 0.25f))))
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(18.dp)
                            .fillMaxWidth(0.75f)
                    ) {
                        Text("EDUCATION HUB", style = MaterialTheme.typography.labelSmall, color = ElectricBlue)
                        Text("Learn & Master", style = MaterialTheme.typography.headlineLarge, color = Color.White)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            "${completedIds.size} / ${published.size} lessons completed",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFD0E0FA)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { overallPct },
                            modifier = Modifier
                                .fillMaxWidth(0.85f)
                                .height(6.dp)
                                .clip(RoundedCornerShape(50)),
                            color = NeonMint,
                            trackColor = Color.White.copy(alpha = 0.2f)
                        )
                    }
                }
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(subjects) { subj ->
                        FilterChip(
                            selected = selectedSubject == subj,
                            onClick = { selectedSubject = subj },
                            label = { Text(subj) }
                        )
                    }
                }
            }

            items(filtered, key = { it.id }) { lesson ->
                val done = lesson.id in completedIds
                GlassCard(
                    onClick = { onSelectLesson(lesson) },
                    borderColor = if (done) NeonMint.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (done) NeonMint.copy(alpha = 0.16f)
                                    else MaterialTheme.colorScheme.primaryContainer
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                if (done) Icons.Rounded.CheckCircle else subjectIconFor(lesson.subject),
                                contentDescription = lesson.subject,
                                tint = if (done) NeonMint else MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(lesson.subject.uppercase(), style = MaterialTheme.typography.labelSmall, color = ElectricBlue)
                            Text(lesson.title, style = MaterialTheme.typography.titleMedium)
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                lesson.summary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(13.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("${lesson.durationMinutes} min", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(lesson.difficulty, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("+${lesson.xpReward} XP", style = MaterialTheme.typography.labelSmall, color = NeonMint)
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun LessonDetailView(
    lesson: Lesson,
    alreadyCompleted: Boolean,
    onBack: () -> Unit,
    onComplete: (Int) -> Unit
) {
    BackHandler { onBack() }

    var answerInput by remember { mutableStateOf("") }
    var checked by remember { mutableStateOf(false) }
    var isCorrect by remember { mutableStateOf(false) }
    var markedDone by remember { mutableStateOf(alreadyCompleted) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.widthIn(max = 640.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to lessons")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(lesson.subject.uppercase(), style = MaterialTheme.typography.labelSmall, color = ElectricBlue)
                    Text(lesson.title, style = MaterialTheme.typography.titleMedium)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text("LESSON CONTENT", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        lesson.content,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = ElectricBlue.copy(alpha = 0.45f)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text("PRACTICE EXERCISE", style = MaterialTheme.typography.labelSmall, color = ElectricBlue)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(lesson.practicePrompt, style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = answerInput,
                        onValueChange = { answerInput = it },
                        label = { Text("Your answer") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = {
                            val normInput = answerInput.trim().lowercase()
                            val normExpected = lesson.practiceAnswer.trim().lowercase()
                            isCorrect = normInput.isNotEmpty() && (normInput == normExpected || normInput.contains(normExpected))
                            checked = true
                            if (isCorrect) {
                                markedDone = true
                                onComplete(100)
                            }
                        },
                        enabled = answerInput.isNotBlank(),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Check Answer")
                    }

                    if (checked) {
                        Spacer(modifier = Modifier.height(12.dp))
                        GlassCard(
                            containerColor = if (isCorrect) NeonMint.copy(alpha = 0.16f) else CoralError.copy(alpha = 0.16f),
                            borderColor = if (isCorrect) NeonMint else CoralError,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
                                Icon(
                                    if (isCorrect) Icons.Rounded.CheckCircle else Icons.Rounded.Lightbulb,
                                    contentDescription = null,
                                    tint = if (isCorrect) NeonMint else CoralError,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        if (isCorrect) "Correct! Lesson mastered." else "Expected: ${lesson.practiceAnswer}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (isCorrect) NeonMint else CoralError
                                    )
                                    Text(lesson.explanation, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (!markedDone) {
                Button(
                    onClick = {
                        markedDone = true
                        onComplete(if (isCorrect) 100 else 75)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ElectricBlue,
                        contentColor = Color(0xFF031824)
                    )
                ) {
                    Text("Mark Complete (+${lesson.xpReward} XP)", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                }
            } else {
                GlassCard(
                    borderColor = NeonMint.copy(alpha = 0.5f),
                    containerColor = NeonMint.copy(alpha = 0.12f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = NeonMint)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Completed", style = MaterialTheme.typography.titleSmall, color = NeonMint)
                    }
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
