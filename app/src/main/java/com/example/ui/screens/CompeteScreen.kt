package com.example.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AchievementRecord
import com.example.data.Competition
import com.example.data.GameCatalogItem
import com.example.data.LeaderboardEntry
import com.example.data.LeaderboardPeriod
import com.example.data.StarterContent
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GlassCard
import com.example.ui.components.UserAvatarCircle
import com.example.ui.components.badgeIconFor
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.NeonMint
import com.example.ui.theme.StreakOrange
import com.example.ui.theme.VictoryGold
import com.example.ui.theme.VoidNavy

@Composable
fun CompeteScreen(
    currentUserId: String,
    leaderboard: List<LeaderboardEntry>,
    competitions: List<Competition>,
    achievements: List<AchievementRecord>,
    games: List<GameCatalogItem>,
    onOpenGame: (GameCatalogItem) -> Unit
) {
    var period by remember { mutableStateOf(LeaderboardPeriod.GLOBAL) }
    var section by remember { mutableStateOf("LEADERBOARD") } // LEADERBOARD, CHALLENGES, BADGES

    val ranked = remember(leaderboard, period) {
        when (period) {
            LeaderboardPeriod.GLOBAL -> leaderboard.sortedByDescending { it.totalPoints }
            LeaderboardPeriod.WEEKLY -> leaderboard.sortedByDescending { it.weeklyPoints }
            LeaderboardPeriod.DAILY -> leaderboard.sortedByDescending { it.dailyPoints }
        }
    }
    val unlockedKeys = remember(achievements) { achievements.map { it.badgeKey }.toSet() }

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
                        painter = painterResource(id = R.drawable.img_compete_banner),
                        contentDescription = "Competition arena banner",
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
                        Text("COMPETE & RANK UP", style = MaterialTheme.typography.labelSmall, color = ElectricBlue)
                        Text("Leaderboards", style = MaterialTheme.typography.headlineLarge, color = Color.White)
                        Text(
                            "${unlockedKeys.size} / ${StarterContent.badges.size} badges unlocked",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFD0E0FA)
                        )
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("LEADERBOARD" to "Rankings", "CHALLENGES" to "Challenges", "BADGES" to "Badges").forEach { (key, label) ->
                        FilterChip(
                            selected = section == key,
                            onClick = { section = key },
                            label = { Text(label) }
                        )
                    }
                }
            }

            when (section) {
                "LEADERBOARD" -> {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            LeaderboardPeriod.entries.forEach { p ->
                                FilterChip(
                                    selected = period == p,
                                    onClick = { period = p },
                                    label = { Text(p.label) }
                                )
                            }
                        }
                    }
                    if (ranked.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Rounded.EmojiEvents,
                                title = "No Rankings Yet",
                                message = "Play any game to register your score on the live leaderboard!"
                            )
                        }
                    } else {
                        itemsIndexed(ranked, key = { _, e -> e.userId }) { idx, entry ->
                            val isMe = entry.userId == currentUserId
                            val scoreValue = when (period) {
                                LeaderboardPeriod.GLOBAL -> entry.totalPoints
                                LeaderboardPeriod.WEEKLY -> entry.weeklyPoints
                                LeaderboardPeriod.DAILY -> entry.dailyPoints
                            }
                            val rankColor = when (idx) {
                                0 -> VictoryGold
                                1 -> ElectricBlue
                                2 -> StreakOrange
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            GlassCard(
                                borderColor = if (isMe) ElectricBlue else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                                containerColor = if (isMe) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f) else MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(rankColor.copy(alpha = 0.18f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("#${idx + 1}", style = MaterialTheme.typography.labelMedium, color = rankColor)
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    UserAvatarCircle(entry.photoUrl, entry.displayName, size = 40.dp)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (isMe) "${entry.displayName} (You)" else entry.displayName,
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            "LVL ${entry.level} • ${entry.gamesPlayed} games",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(scoreValue.toString(), style = MaterialTheme.typography.titleMedium, color = rankColor)
                                        Text("PTS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }

                "CHALLENGES" -> {
                    val activeComps = competitions.filter { it.active }
                    items(activeComps, key = { it.id }) { comp ->
                        val game = games.firstOrNull { it.gameKey == comp.gameKey }
                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            borderColor = ElectricBlue.copy(alpha = 0.4f)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(comp.period, style = MaterialTheme.typography.labelSmall, color = StreakOrange)
                                    Text("+${comp.xpReward} XP", style = MaterialTheme.typography.labelLarge, color = NeonMint)
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(comp.title, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    comp.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Target Score: ${comp.targetScore}", style = MaterialTheme.typography.labelMedium, color = ElectricBlue)
                                    if (game != null) {
                                        Button(
                                            onClick = { onOpenGame(game) },
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = ElectricBlue,
                                                contentColor = Color(0xFF031824)
                                            )
                                        ) {
                                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Enter", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                "BADGES" -> {
                    items(StarterContent.badges, key = { it.key }) { badge ->
                        val unlocked = badge.key in unlockedKeys
                        GlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .alpha(if (unlocked) 1f else 0.7f),
                            borderColor = if (unlocked) VictoryGold.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (unlocked) VictoryGold.copy(alpha = 0.2f)
                                            else MaterialTheme.colorScheme.surfaceContainerHighest
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        if (unlocked) badgeIconFor(badge.iconKey) else Icons.Rounded.Lock,
                                        contentDescription = badge.title,
                                        tint = if (unlocked) VictoryGold else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(badge.title, style = MaterialTheme.typography.titleSmall)
                                    Text(badge.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(
                                    if (unlocked) "UNLOCKED" else "+${badge.xpReward} XP",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (unlocked) NeonMint else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}
