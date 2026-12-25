package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val ADMIN_EMAIL = "aadamuhamza0391@gmail.com"

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class GameDifficulty(val label: String, val multiplier: Float, val timeSeconds: Int) {
    EASY("Easy", 1.0f, 60),
    MEDIUM("Medium", 1.5f, 45),
    HARD("Hard", 2.0f, 35);

    companion object {
        fun fromRaw(raw: String): GameDifficulty =
            entries.firstOrNull { it.name == raw.uppercase() } ?: EASY
    }
}

enum class LeaderboardPeriod(val label: String) {
    GLOBAL("Global"),
    WEEKLY("Weekly"),
    DAILY("Daily")
}

object GameKeys {
    const val MATH = "math_challenge"
    const val GENERAL_KNOWLEDGE = "general_knowledge"
    const val WORD_GUESS = "word_guessing"
    const val MEMORY_MATCH = "memory_matching"
    const val BRAIN_PUZZLE = "brain_puzzle"
    const val NUMBER_PUZZLE = "number_puzzle"
    const val REACTION_SPEED = "reaction_speed"
    const val GEOGRAPHY = "geography_challenge"
    const val SCIENCE = "science_quiz"
    const val VOCABULARY = "english_vocabulary"
    const val CURRENT_AFFAIRS = "current_affairs_challenge"
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val uniqueCode: String = "",
    val username: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String = "",
    val role: String = "USER",
    val status: String = "ACTIVE",
    val xp: Long = 0L,
    val level: Long = 1L,
    val totalPoints: Long = 0L,
    val dailyPoints: Long = 0L,
    val weeklyPoints: Long = 0L,
    val gamesPlayed: Long = 0L,
    val lessonsCompleted: Long = 0L,
    val streakDays: Long = 1L,
    val soundEnabled: Boolean = true,
    val privacyAccepted: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun isAdminUser(): Boolean = role == "ADMIN"
    fun isSuspended(): Boolean = status == "SUSPENDED"
    fun xpIntoCurrentLevel(): Long = xp % 250L
    fun xpProgressFraction(): Float = (xpIntoCurrentLevel().toFloat() / 250f).coerceIn(0f, 1f)
}

@Keep
@IgnoreExtraProperties
data class LeaderboardEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "",
    val displayName: String = "",
    val photoUrl: String = "",
    val xp: Long = 0L,
    val level: Long = 1L,
    val totalPoints: Long = 0L,
    val dailyPoints: Long = 0L,
    val weeklyPoints: Long = 0L,
    val gamesPlayed: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GameScore(
    @DocumentId val id: String = "",
    val userId: String = "",
    val gameKey: String = "",
    val gameTitle: String = "",
    val difficulty: String = "EASY",
    val score: Long = 0L,
    val pointsEarned: Long = 0L,
    val xpEarned: Long = 0L,
    val durationSeconds: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LessonProgress(
    @DocumentId val id: String = "",
    val userId: String = "",
    val lessonId: String = "",
    val subject: String = "",
    val completed: Boolean = false,
    val bestQuizScore: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AchievementRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val badgeKey: String = "",
    val title: String = "",
    val description: String = "",
    val xpReward: Long = 0L,
    @ServerTimestamp val unlockedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GameCatalogItem(
    @DocumentId val id: String = "",
    val gameKey: String = "",
    val title: String = "",
    val subtitle: String = "",
    val category: String = "",
    val instructions: String = "",
    val featured: Boolean = false,
    val active: Boolean = true,
    val hasTimer: Boolean = true,
    val orderIndex: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Lesson(
    @DocumentId val id: String = "",
    val subject: String = "",
    val title: String = "",
    val summary: String = "",
    val content: String = "",
    val practicePrompt: String = "",
    val practiceAnswer: String = "",
    val explanation: String = "",
    val difficulty: String = "BEGINNER",
    val durationMinutes: Long = 5L,
    val xpReward: Long = 50L,
    val published: Boolean = true,
    val orderIndex: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class QuizQuestion(
    @DocumentId val id: String = "",
    val subject: String = "",
    val category: String = "",
    val prompt: String = "",
    val options: List<String> = emptyList(),
    val correctIndex: Long = 0L,
    val explanation: String = "",
    val difficulty: String = "EASY",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Competition(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val gameKey: String = "",
    val targetScore: Long = 100L,
    val xpReward: Long = 150L,
    val period: String = "WEEKLY",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Announcement(
    @DocumentId val id: String = "",
    val title: String = "",
    val message: String = "",
    val category: String = "NEWS",
    val pinned: Boolean = false,
    val authorName: String = "HAMZYORN TECH",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FeedbackReport(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "",
    val category: String = "FEEDBACK",
    val message: String = "",
    val status: String = "OPEN",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PlatformSettings(
    @DocumentId val id: String = "platform",
    val welcomeMessage: String = "Play. Learn. Compete. Master every challenge.",
    val dailyChallengeGameKey: String = GameKeys.MATH,
    val dailyChallengeBonusXp: Long = 120L,
    val maintenanceMode: Boolean = false,
    val supportEmail: String = "support@hamzyorntech.com",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ActivityLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "",
    val eventType: String = "",
    val detail: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class BadgeDefinition(
    val key: String,
    val title: String,
    val description: String,
    val xpReward: Long,
    val iconKey: String
)

data class GameSessionResult(
    val gameKey: String,
    val gameTitle: String,
    val difficulty: GameDifficulty,
    val score: Int,
    val pointsEarned: Int,
    val xpEarned: Int,
    val durationSeconds: Int,
    val correctCount: Int,
    val totalCount: Int,
    val newlyUnlockedBadges: List<BadgeDefinition> = emptyList()
)

fun calculateLevelFromXp(xp: Long): Long = ((xp.coerceAtLeast(0L)) / 250L) + 1L

data class CatalogSyncResult(
    val gamesAdded: Int = 0,
    val lessonsAdded: Int = 0,
    val questionsAdded: Int = 0,
    val competitionsAdded: Int = 0,
    val announcementsAdded: Int = 0,
    val settingsInitialized: Boolean = false,
    val skippedExisting: Int = 0
) {
    val totalAdded: Int
        get() = gamesAdded + lessonsAdded + questionsAdded + competitionsAdded + announcementsAdded +
            (if (settingsInitialized) 1 else 0)

    fun toSummaryMessage(): String {
        if (totalAdded == 0) {
            return "Cloud catalog is already up to date — $skippedExisting existing records preserved (no duplicates created)."
        }
        val parts = buildList {
            if (gamesAdded > 0) add("$gamesAdded games")
            if (lessonsAdded > 0) add("$lessonsAdded lessons")
            if (questionsAdded > 0) add("$questionsAdded quizzes")
            if (competitionsAdded > 0) add("$competitionsAdded challenges")
            if (announcementsAdded > 0) add("$announcementsAdded broadcasts")
            if (settingsInitialized) add("1 settings")
        }.joinToString(", ")
        val preservedSuffix = if (skippedExisting > 0) " • $skippedExisting existing preserved" else ""
        return "Synced $totalAdded new records ($parts)$preservedSuffix."
    }
}

sealed interface SyncUiState {
    data object Idle : SyncUiState
    data class Syncing(val message: String) : SyncUiState
    data class Success(val result: CatalogSyncResult, val summary: String) : SyncUiState
    data class Error(val message: String) : SyncUiState
}

