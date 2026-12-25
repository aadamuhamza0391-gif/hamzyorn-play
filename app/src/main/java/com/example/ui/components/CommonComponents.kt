package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.HistoryEdu
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Spellcheck
import androidx.compose.material.icons.rounded.ViewModule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.GameKeys
import com.example.ui.theme.CobaltVolt
import com.example.ui.theme.CyberPurple
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.NeonMint
import com.example.ui.theme.StreakOrange
import com.example.ui.theme.VictoryGold

fun gameIconFor(gameKey: String): ImageVector = when (gameKey) {
    GameKeys.MATH -> Icons.Rounded.Calculate
    GameKeys.GENERAL_KNOWLEDGE -> Icons.Rounded.Quiz
    GameKeys.WORD_GUESS -> Icons.Rounded.Spellcheck
    GameKeys.MEMORY_MATCH -> Icons.Rounded.GridView
    GameKeys.BRAIN_PUZZLE -> Icons.Rounded.Psychology
    GameKeys.NUMBER_PUZZLE -> Icons.Rounded.ViewModule
    GameKeys.REACTION_SPEED -> Icons.Rounded.Bolt
    GameKeys.GEOGRAPHY -> Icons.Rounded.Public
    GameKeys.SCIENCE -> Icons.Rounded.Science
    GameKeys.VOCABULARY -> Icons.Rounded.AutoStories
    GameKeys.CURRENT_AFFAIRS -> Icons.Rounded.Language
    else -> Icons.Rounded.Extension
}

fun gameAccentColor(gameKey: String): Color = when (gameKey) {
    GameKeys.MATH -> ElectricBlue
    GameKeys.GENERAL_KNOWLEDGE -> CobaltVolt
    GameKeys.WORD_GUESS -> NeonMint
    GameKeys.MEMORY_MATCH -> CyberPurple
    GameKeys.BRAIN_PUZZLE -> VictoryGold
    GameKeys.NUMBER_PUZZLE -> ElectricBlue
    GameKeys.REACTION_SPEED -> StreakOrange
    GameKeys.GEOGRAPHY -> NeonMint
    GameKeys.SCIENCE -> CobaltVolt
    GameKeys.VOCABULARY -> CyberPurple
    GameKeys.CURRENT_AFFAIRS -> VictoryGold
    else -> ElectricBlue
}

fun subjectIconFor(subject: String): ImageVector = when {
    subject.contains("Math", true) -> Icons.Rounded.Calculate
    subject.contains("English", true) -> Icons.Rounded.MenuBook
    subject.contains("Computer", true) -> Icons.Rounded.Memory
    subject.contains("Science", true) -> Icons.Rounded.Science
    subject.contains("Geo", true) -> Icons.Rounded.Language
    subject.contains("History", true) -> Icons.Rounded.HistoryEdu
    subject.contains("Program", true) -> Icons.Rounded.Code
    else -> Icons.Rounded.School
}

fun badgeIconFor(iconKey: String): ImageVector = when (iconKey) {
    "trophy" -> Icons.Rounded.EmojiEvents
    "calculate" -> Icons.Rounded.Calculate
    "psychology" -> Icons.Rounded.Psychology
    "spellcheck" -> Icons.Rounded.Spellcheck
    "grid" -> Icons.Rounded.GridView
    "extension" -> Icons.Rounded.Extension
    "bolt" -> Icons.Rounded.Bolt
    "school" -> Icons.Rounded.School
    "military" -> Icons.Rounded.MilitaryTech
    "flame" -> Icons.Rounded.LocalFireDepartment
    "public" -> Icons.Rounded.Public
    "language" -> Icons.Rounded.Language
    else -> Icons.Rounded.MilitaryTech
}

@Composable
fun BrandLogoMark(size: Dp = 56.dp, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.28f))
            .border(
                width = 1.5.dp,
                brush = Brush.linearGradient(listOf(ElectricBlue, CobaltVolt)),
                shape = RoundedCornerShape(size * 0.28f)
            )
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_launcher_hp),
            contentDescription = "Hamzyorn Play logo",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
fun ElectricLoader(modifier: Modifier = Modifier, size: Dp = 44.dp) {
    val transition = rememberInfiniteTransition(label = "loader")
    val angle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(950, easing = LinearEasing)),
        label = "angle"
    )
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val sweepBrush = androidx.compose.runtime.remember(primary, secondary) {
        Brush.sweepGradient(listOf(Color.Transparent, primary, secondary))
    }
    Canvas(
        modifier = modifier
            .size(size)
            .graphicsLayer { rotationZ = angle }
    ) {
        drawArc(
            brush = sweepBrush,
            startAngle = 0f,
            sweepAngle = 270f,
            useCenter = false,
            style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}

@Composable
fun HamzyornSplashOverlay(modifier: Modifier = Modifier) {
    val infinite = rememberInfiniteTransition(label = "splash")
    val pulse by infinite.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulse"
    )
    val glowAlpha by infinite.animateFloat(
        initialValue = 0.28f,
        targetValue = 0.56f,
        animationSpec = infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "glow"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF040814), Color(0xFF071127), Color(0xFF040814))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = glowAlpha }
        ) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(ElectricBlue, Color.Transparent),
                    center = Offset(size.width / 2f, size.height * 0.44f),
                    radius = size.minDimension * 0.55f
                ),
                center = Offset(size.width / 2f, size.height * 0.44f),
                radius = size.minDimension * 0.55f
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            BrandLogoMark(
                size = 104.dp,
                modifier = Modifier.graphicsLayer {
                    scaleX = pulse
                    scaleY = pulse
                }
            )
            Spacer(modifier = Modifier.height(22.dp))
            Text(
                text = "Hamzyorn Play",
                style = MaterialTheme.typography.displaySmall,
                color = Color(0xFFEAF2FF),
                letterSpacing = 2.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Play. Learn. Compete.",
                style = MaterialTheme.typography.titleMedium,
                color = ElectricBlue
            )
            Spacer(modifier = Modifier.height(28.dp))
            ElectricLoader(size = 38.dp)
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = "DEVELOPED BY HAMZYORN TECH",
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF7D93BA),
                modifier = Modifier.alpha(0.9f)
            )
        }
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    borderColor: Color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    content: @Composable () -> Unit
) {
    val clickableMod = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
    Surface(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .then(clickableMod),
        shape = MaterialTheme.shapes.medium,
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 2.dp
    ) {
        content()
    }
}

@Composable
fun UserAvatarCircle(
    photoUrl: String,
    displayName: String,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    val initial = displayName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "P"
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(listOf(CobaltVolt, ElectricBlue))
            )
            .border(1.5.dp, ElectricBlue.copy(alpha = 0.8f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initial,
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = (size.value * 0.42f).sp,
                fontWeight = FontWeight.Bold
            ),
            color = Color.White
        )
        if (photoUrl.isNotBlank()) {
            AsyncImage(
                model = photoUrl,
                contentDescription = "$displayName avatar",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
fun XpProgressBar(
    level: Long,
    xp: Long,
    progressFraction: Float,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "LVL $level",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "${xp % 250} / 250 XP",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(50))
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progressFraction.coerceIn(0.03f, 1f))
                    .height(8.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Brush.horizontalGradient(listOf(CobaltVolt, ElectricBlue)))
            )
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (actionLabel != null && onAction != null) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onAction)
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            )
        }
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    message: String,
    modifier: Modifier = Modifier
) {
    GlassCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = MaterialTheme.colorScheme.primary)
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(title, style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
