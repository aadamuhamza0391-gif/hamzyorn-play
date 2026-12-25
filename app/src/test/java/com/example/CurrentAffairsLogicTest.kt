package com.example

import com.example.data.CurrentAffairsConstants
import com.example.data.CurrentAffairsLogic
import com.example.data.CurrentAffairsQuestion
import com.example.data.CurrentAffairsStarterBank
import com.example.data.GameDifficulty
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CurrentAffairsLogicTest {

    @Test
    fun calculateQuestionScore_handlesWrongTimeoutSpeedAndStreak() {
        assertEquals(0, CurrentAffairsLogic.calculateQuestionScore(false, 25, 0))
        assertEquals(0, CurrentAffairsLogic.calculateQuestionScore(false, 0, 5))
        // Base 10 + speed floor(25/5)=5 + no streak bonus (<3)
        assertEquals(15, CurrentAffairsLogic.calculateQuestionScore(true, 25, 1))
        // Speed bonus capped at 6 even if time > 30
        assertEquals(16, CurrentAffairsLogic.calculateQuestionScore(true, 45, 2))
        // Streak bonus (+5) kicks in at 3+
        assertEquals(21, CurrentAffairsLogic.calculateQuestionScore(true, 30, 3))
        assertEquals(15, CurrentAffairsLogic.calculateQuestionScore(true, 0, 4))
    }

    @Test
    fun calculateFinalPointsAndXp_applyMultipliersAndDailyBonus() {
        assertEquals(10, CurrentAffairsLogic.calculateFinalPoints(0, GameDifficulty.EASY, false))
        assertEquals(150, CurrentAffairsLogic.calculateFinalPoints(100, GameDifficulty.MEDIUM, false))
        assertEquals(250, CurrentAffairsLogic.calculateFinalPoints(100, GameDifficulty.HARD, true))

        assertEquals(25, CurrentAffairsLogic.calculateFinalXp(10, GameDifficulty.EASY, false))
        assertEquals(60, CurrentAffairsLogic.calculateFinalXp(100, GameDifficulty.MEDIUM, false))
        assertEquals(350, CurrentAffairsLogic.calculateFinalXp(500, GameDifficulty.HARD, true))
    }

    @Test
    fun isOutdated_flagsOnlyStaleOrUnverifiedTimeSensitiveQuestions() {
        val historicalOld = CurrentAffairsQuestion(
            timeSensitive = false,
            lastVerifiedDate = "2020-01-01"
        )
        assertFalse(CurrentAffairsLogic.isOutdated(historicalOld, todayIso = "2026-12-24"))

        val timeSensitiveFresh = CurrentAffairsQuestion(
            timeSensitive = true,
            lastVerifiedDate = "2026-10-15"
        )
        assertFalse(CurrentAffairsLogic.isOutdated(timeSensitiveFresh, todayIso = "2026-12-24"))

        val timeSensitiveStale = CurrentAffairsQuestion(
            timeSensitive = true,
            lastVerifiedDate = "2026-09-01"
        )
        assertTrue(CurrentAffairsLogic.isOutdated(timeSensitiveStale, todayIso = "2026-12-24"))

        val timeSensitiveBadDate = CurrentAffairsQuestion(
            timeSensitive = true,
            lastVerifiedDate = "not-a-date"
        )
        assertTrue(CurrentAffairsLogic.isOutdated(timeSensitiveBadDate, todayIso = "2026-12-24"))
    }

    @Test
    fun selectQuestions_respectsCategoryModesAndDailySeed() {
        val bank = CurrentAffairsStarterBank.questions

        val ng10 = CurrentAffairsLogic.selectQuestions(
            pool = bank,
            categoryFilter = CurrentAffairsConstants.CATEGORY_NIGERIA,
            difficulty = GameDifficulty.EASY,
            targetCount = 10,
            isDailyChallenge = false
        )
        assertEquals(10, ng10.size)
        assertTrue(ng10.all { it.category == CurrentAffairsConstants.CATEGORY_NIGERIA })

        val world20 = CurrentAffairsLogic.selectQuestions(
            pool = bank,
            categoryFilter = CurrentAffairsConstants.CATEGORY_WORLD,
            difficulty = GameDifficulty.MEDIUM,
            targetCount = 20,
            isDailyChallenge = false
        )
        assertEquals(20, world20.size)
        assertTrue(world20.all { it.category == CurrentAffairsConstants.CATEGORY_WORLD })

        val mixed30 = CurrentAffairsLogic.selectQuestions(
            pool = bank,
            categoryFilter = CurrentAffairsConstants.CATEGORY_MIXED,
            difficulty = GameDifficulty.HARD,
            targetCount = 30,
            isDailyChallenge = false
        )
        assertEquals(30, mixed30.size)

        val dailyA = CurrentAffairsLogic.selectQuestions(
            pool = bank,
            categoryFilter = CurrentAffairsConstants.CATEGORY_MIXED,
            difficulty = GameDifficulty.MEDIUM,
            targetCount = 30,
            isDailyChallenge = true,
            seedDateIso = "2026-12-24"
        )
        val dailyB = CurrentAffairsLogic.selectQuestions(
            pool = bank,
            categoryFilter = CurrentAffairsConstants.CATEGORY_MIXED,
            difficulty = GameDifficulty.EASY,
            targetCount = 20,
            isDailyChallenge = true,
            seedDateIso = "2026-12-24"
        )
        assertEquals(10, dailyA.size)
        assertEquals(dailyA.map { it.id }, dailyB.map { it.id })

        val unpublishedHidden = listOf(
            bank.first().copy(id = "hidden_1", published = false),
            bank[1].copy(id = "pub_1", published = true)
        )
        val filtered = CurrentAffairsLogic.selectQuestions(
            pool = unpublishedHidden,
            categoryFilter = CurrentAffairsConstants.CATEGORY_MIXED,
            difficulty = GameDifficulty.EASY,
            targetCount = 10,
            isDailyChallenge = false
        )
        assertEquals(listOf("pub_1"), filtered.map { it.id })
    }

    @Test
    fun starterBank_has60VerifiedQuestionsCoveringAll14Subcategories() {
        val bank = CurrentAffairsStarterBank.questions
        assertEquals(60, bank.size)
        assertEquals(30, bank.count { it.category == CurrentAffairsConstants.CATEGORY_NIGERIA })
        assertEquals(30, bank.count { it.category == CurrentAffairsConstants.CATEGORY_WORLD })
        assertEquals(60, bank.map { it.id }.toSet().size)

        val ngSubs = bank.filter { it.category == CurrentAffairsConstants.CATEGORY_NIGERIA }.map { it.subCategory }.toSet()
        val wdSubs = bank.filter { it.category == CurrentAffairsConstants.CATEGORY_WORLD }.map { it.subCategory }.toSet()
        assertEquals(CurrentAffairsConstants.NIGERIAN_SUBCATEGORIES.toSet(), ngSubs)
        assertEquals(CurrentAffairsConstants.WORLD_SUBCATEGORIES.toSet(), wdSubs)

        bank.forEach { q ->
            assertEquals("Question ${q.id} must have 4 options", 4, q.options.size)
            assertTrue("Question ${q.id} has blank option", q.options.all { it.isNotBlank() })
            assertTrue("Question ${q.id} correctIndex invalid", q.correctIndex in 0..3)
            assertTrue("Question ${q.id} explanation blank", q.explanation.isNotBlank())
            assertTrue("Question ${q.id} sourceName blank", q.sourceName.isNotBlank())
            assertTrue("Question ${q.id} sourceUrl must be https", q.sourceUrl.startsWith("https://"))
            assertTrue("Question ${q.id} publicationDate invalid", CurrentAffairsLogic.isIsoDate(q.publicationDate))
            assertTrue("Question ${q.id} lastVerifiedDate invalid", CurrentAffairsLogic.isIsoDate(q.lastVerifiedDate))
            assertFalse("Starter historical item ${q.id} should not be timeSensitive", q.timeSensitive)
        }
    }
}
