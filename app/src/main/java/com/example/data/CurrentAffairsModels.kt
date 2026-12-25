package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.random.Random

object CurrentAffairsConstants {
    const val CATEGORY_NIGERIA = "Nigerian Current Affairs"
    const val CATEGORY_WORLD = "World Current Affairs"
    const val CATEGORY_MIXED = "Mixed (Nigeria & World)"

    const val SECONDS_PER_QUESTION = 30
    const val OUTDATED_DAYS_THRESHOLD = 90L
    const val DAILY_CHALLENGE_COUNT = 10
    const val DAILY_BONUS_POINTS = 50
    const val DAILY_BONUS_XP = 50

    val GAME_MODES = listOf(10, 20, 30)

    val NIGERIAN_SUBCATEGORIES = listOf(
        "Nigerian government and institutions",
        "Nigerian economy",
        "Education",
        "Science and technology",
        "Nigerian sports",
        "National events",
        "Geography and history"
    )

    val WORLD_SUBCATEGORIES = listOf(
        "International politics and diplomacy",
        "World leaders and institutions",
        "Global economy",
        "International sports",
        "Science and technology",
        "Environment and climate",
        "International events"
    )

    fun subCategoriesFor(category: String): List<String> =
        if (category == CATEGORY_NIGERIA) NIGERIAN_SUBCATEGORIES else WORLD_SUBCATEGORIES

    fun todayIsoDate(): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        fmt.timeZone = TimeZone.getTimeZone("UTC")
        return fmt.format(Date())
    }
}

@Keep
@IgnoreExtraProperties
data class CurrentAffairsQuestion(
    @DocumentId val id: String = "",
    val prompt: String = "",
    val options: List<String> = listOf("", "", "", ""),
    val correctIndex: Int = 0,
    val explanation: String = "",
    val category: String = CurrentAffairsConstants.CATEGORY_NIGERIA,
    val subCategory: String = CurrentAffairsConstants.NIGERIAN_SUBCATEGORIES.first(),
    val difficulty: String = GameDifficulty.EASY.name,
    val timeSensitive: Boolean = false,
    val publicationDate: String = "2026-01-01",
    val lastVerifiedDate: String = CurrentAffairsConstants.todayIsoDate(),
    val sourceName: String = "",
    val sourceUrl: String = "",
    val published: Boolean = true,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

object CurrentAffairsLogic {
    private val isoRegex = Regex("^\\d{4}-\\d{2}-\\d{2}$")

    fun isIsoDate(value: String): Boolean = isoRegex.matches(value.trim())

    private fun parseEpochDay(iso: String): Long? {
        if (!isIsoDate(iso)) return null
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            isLenient = false
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return runCatching {
            val ms = fmt.parse(iso.trim())?.time ?: return@runCatching null
            ms / 86_400_000L
        }.getOrNull()
    }

    /**
     * Automatically flags time-sensitive questions whose last-verified date is older
     * than [maxAgeDays] (default 90 days) for administrator review.
     * Historical / institutional questions (timeSensitive == false) are never flagged outdated.
     */
    fun isOutdated(
        question: CurrentAffairsQuestion,
        todayIso: String = CurrentAffairsConstants.todayIsoDate(),
        maxAgeDays: Long = CurrentAffairsConstants.OUTDATED_DAYS_THRESHOLD
    ): Boolean {
        if (!question.timeSensitive) return false
        val verifiedDay = parseEpochDay(question.lastVerifiedDate) ?: return true
        val todayDay = parseEpochDay(todayIso) ?: return false
        return (todayDay - verifiedDay) > maxAgeDays
    }

    fun calculateQuestionScore(
        correct: Boolean,
        timeRemainingSeconds: Int,
        newStreak: Int
    ): Int {
        if (!correct) return 0
        val speedBonus = (timeRemainingSeconds / 5).coerceIn(0, 6)
        val streakBonus = if (newStreak >= 3) 5 else 0
        return 10 + speedBonus + streakBonus
    }

    fun calculateFinalPoints(
        rawScore: Int,
        difficulty: GameDifficulty,
        isDailyChallenge: Boolean
    ): Int {
        val scaled = (rawScore * difficulty.multiplier).toInt().coerceAtLeast(10)
        return if (isDailyChallenge) scaled + CurrentAffairsConstants.DAILY_BONUS_POINTS else scaled
    }

    fun calculateFinalXp(
        rawScore: Int,
        difficulty: GameDifficulty,
        isDailyChallenge: Boolean
    ): Int {
        val base = (rawScore / 2.5f * difficulty.multiplier).toInt().coerceIn(25, 300)
        return if (isDailyChallenge) base + CurrentAffairsConstants.DAILY_BONUS_XP else base
    }

    fun selectQuestions(
        pool: List<CurrentAffairsQuestion>,
        categoryFilter: String,
        difficulty: GameDifficulty,
        targetCount: Int,
        isDailyChallenge: Boolean,
        seedDateIso: String = CurrentAffairsConstants.todayIsoDate()
    ): List<CurrentAffairsQuestion> {
        val publishedOnly = pool.filter { it.published && it.options.size == 4 }
        val byCategory = when (categoryFilter) {
            CurrentAffairsConstants.CATEGORY_NIGERIA -> publishedOnly.filter { it.category == CurrentAffairsConstants.CATEGORY_NIGERIA }
            CurrentAffairsConstants.CATEGORY_WORLD -> publishedOnly.filter { it.category == CurrentAffairsConstants.CATEGORY_WORLD }
            else -> publishedOnly
        }.ifEmpty { publishedOnly }

        if (byCategory.isEmpty()) return emptyList()

        val rng = if (isDailyChallenge) Random(seedDateIso.hashCode()) else Random.Default
        val desired = if (isDailyChallenge) CurrentAffairsConstants.DAILY_CHALLENGE_COUNT else targetCount.coerceIn(1, 30)

        val exactDiff = byCategory.filter { it.difficulty.equals(difficulty.name, ignoreCase = true) }.shuffled(rng)
        val otherDiff = byCategory.filterNot { it.difficulty.equals(difficulty.name, ignoreCase = true) }.shuffled(rng)

        val ordered = if (isDailyChallenge) byCategory.shuffled(rng) else (exactDiff + otherDiff)
        return ordered.take(desired)
    }
}
