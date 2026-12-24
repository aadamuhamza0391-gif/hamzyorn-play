package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.Announcement
import com.example.data.GameCatalogItem
import com.example.data.LeaderboardEntry
import com.example.data.Lesson
import com.example.data.PlatformSettings
import com.example.data.UserProfile
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.UserAvatarCircle
import com.example.ui.components.XpProgressBar
import com.example.ui.components.gameAccentColor
import com.example.ui.components.gameIconFor
import com.example.ui.components.subjectIconFor
import com.example.ui.theme.CobaltVolt
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.NeonMint
import com.example.ui.theme.StreakOrange
import com.example.ui.theme.VictoryGold
import com.example.ui.theme.VoidNavy

@Composable
fun HomeScreen(
    profile: UserProfile?,
    games: List<GameCatalogItem>,
    lessons: List<Lesson>,
    leaderboard: List<LeaderboardEntry>,
    announcements: List<Announcement>,
    settings: PlatformSettings,
    lastGameKey: String,
    lastLessonId: String,
    onOpenGame: (GameCatalogItem) -> Unit,
    onOpenLesson: (Lesson) -> Unit,
    onNavigateGames: () -> Unit,
    onNavigateLearn: () -> Unit,
    onNavigateCompete: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenVault: () -> Unit
) {
    val activeGames = games.filter { it.active }
    val featuredGames = activeGames.filter { it.featured }.ifEmpty { activeGames.take(4) }
    val continueGame = activeGames.firstOrNull { it.gameKey == lastGameKey } ?: activeGames.firstOrNull()
    val continueLesson = lessons.firstOrNull { it.id == lastLessonId } ?: lessons.firstOrNull()
    val dailyGame = activeGames.firstOrNull { it.gameKey == settings.dailyChallengeGameKey } ?: activeGames.firstOrNull()

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Top Brand Bar
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Hamzyorn Play",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Play. Learn. Compete.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(
                        onClick = onOpenSearch,
                        modifier = Modifier.testTag("home_search_button")
                    ) {
                        Icon(Icons.Rounded.Search, contentDescription = "Search platform")
                    }
                    IconButton(
                        onClick = onOpenNotifications,
                        modifier = Modifier.testTag("home_notifications_button")
                    ) {
                        Icon(Icons.Rounded.Notifications, contentDescription = "Announcements and notifications")
                    }
                }
            }

            // Welcome Hero Banner
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(176.dp)
                        .clip(RoundedCornerShape(22.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_hero_banner),
                        contentDescription = "Welcome banner",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(VoidNavy.copy(alpha = 0.92f), VoidNavy.copy(alpha = 0.3f))
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(20.dp)
                            .fillMaxWidth(0.76f)
                    ) {
                        Text(
                            text = "WELCOME BACK",
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricBlue
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = profile?.displayName?.substringBefore(" ") ?: "Champion",
                            style = MaterialTheme.typography.displaySmall,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = settings.welcomeMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFD0E0FA),
                            maxLines = 2
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = { continueGame?.let(onOpenGame) ?: onNavigateGames() },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ElectricBlue,
                                contentColor = Color(0xFF031824)
                            )
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Play Now", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                        }
                    }
                }
            }

            // Points & Level Summary Card
            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            UserAvatarCircle(
                                photoUrl = profile?.photoUrl ?: "",
                                displayName = profile?.displayName ?: "Player",
                                size = 48.dp
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = profile?.username?.let { "@$it" } ?: "@player",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "ID: ${profile?.uniqueCode ?: "HP-000000"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "${profile?.totalPoints ?: 0}",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = ElectricBlue
                                )
                                Text(
                                    text = "POINTS",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        XpProgressBar(
                            level = profile?.level ?: 1L,
                            xp = profile?.xp ?: 0L,
                            progressFraction = profile?.xpProgressFraction() ?: 0f
                        )
                    }
                }
            }

            // Daily Challenge Banner
            if (dailyGame != null) {
                item {
                    GlassCard(
                        onClick = { onOpenGame(dailyGame) },
                        borderColor = StreakOrange.copy(alpha = 0.55f),
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(StreakOrange.copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Bolt, contentDescription = null, tint = StreakOrange, modifier = Modifier.size(28.dp))
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("DAILY CHALLENGE", style = MaterialTheme.typography.labelSmall, color = StreakOrange)
                                Text(dailyGame.title, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Bonus +${settings.dailyChallengeBonusXp} XP on completion",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(Icons.Rounded.PlayArrow, contentDescription = "Start challenge", tint = StreakOrange)
                        }
                    }
                }
            }

            // Featured Games Carousel
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(title = "Featured Games", actionLabel = "See All", onAction = onNavigateGames)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(featuredGames, key = { it.gameKey }) { game ->
                            val accent = gameAccentColor(game.gameKey)
                            GlassCard(
                                onClick = { onOpenGame(game) },
                                borderColor = accent.copy(alpha = 0.4f),
                                modifier = Modifier.width(168.dp)
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(accent.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(gameIconFor(game.gameKey), contentDescription = game.title, tint = accent)
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        game.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        game.category,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = accent
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Continue Playing & Continue Learning Row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (continueGame != null) {
                        GlassCard(
                            onClick = { onOpenGame(continueGame) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text("CONTINUE PLAYING", style = MaterialTheme.typography.labelSmall, color = ElectricBlue)
                                Spacer(modifier = Modifier.height(6.dp))
                                Icon(gameIconFor(continueGame.gameKey), contentDescription = null, tint = ElectricBlue)
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(continueGame.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${profile?.gamesPlayed ?: 0} played", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    if (continueLesson != null) {
                        GlassCard(
                            onClick = { onOpenLesson(continueLesson) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text("CONTINUE LEARNING", style = MaterialTheme.typography.labelSmall, color = NeonMint)
                                Spacer(modifier = Modifier.height(6.dp))
                                Icon(subjectIconFor(continueLesson.subject), contentDescription = null, tint = NeonMint)
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(continueLesson.subject, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${profile?.lessonsCompleted ?: 0} done", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            // Leaderboard Preview
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(title = "Top Players", actionLabel = "Rankings", onAction = onNavigateCompete)
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(vertical = 8.dp)) {
                            val top = leaderboard.take(3)
                            if (top.isEmpty()) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = VictoryGold)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        "Play a game to claim the #1 spot on the global leaderboard!",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            } else {
                                top.forEachIndexed { idx, entry ->
                                    val rankColor = when (idx) {
                                        0 -> VictoryGold
                                        1 -> ElectricBlue
                                        else -> StreakOrange
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable(onClick = onNavigateCompete)
                                            .padding(horizontal = 16.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(rankColor.copy(alpha = 0.2f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text("#${idx + 1}", style = MaterialTheme.typography.labelSmall, color = rankColor)
                                        }
                                        Spacer(modifier = Modifier.width(10.dp))
                                        UserAvatarCircle(entry.photoUrl, entry.displayName, size = 34.dp)
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(entry.displayName, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                                            Text("LVL ${entry.level}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Text("${entry.totalPoints} pts", style = MaterialTheme.typography.labelLarge, color = rankColor)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Latest Announcements
            if (announcements.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionHeader(title = "Announcements", actionLabel = "All", onAction = onOpenNotifications)
                        announcements.take(2).forEach { ann ->
                            GlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                borderColor = if (ann.pinned) ElectricBlue.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                            ) {
                                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(CobaltVolt.copy(alpha = 0.18f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            if (ann.pinned) Icons.Rounded.Star else Icons.Rounded.Campaign,
                                            contentDescription = null,
                                            tint = if (ann.pinned) VictoryGold else ElectricBlue,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(ann.title, style = MaterialTheme.typography.titleSmall)
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            ann.message,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 3,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Discreet private members entry: THE VAULT
            item {
                Surface(
                    onClick = onOpenVault,
                    shape = RoundedCornerShape(18.dp),
                    color = VaultCharcoal,
                    border = BorderStroke(1.dp, VaultGold.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_vault_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(VaultGold.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.Lock,
                                contentDescription = "Open The Vault",
                                tint = VaultGold,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "THE VAULT",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    letterSpacing = 2.5.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = VaultGoldLight
                            )
                            Text(
                                text = "Private members library • Approval required (18+)",
                                style = MaterialTheme.typography.bodySmall,
                                color = VaultSlate
                            )
                        }
                        VaultBadge("PRIVATE", VaultGold)
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}
