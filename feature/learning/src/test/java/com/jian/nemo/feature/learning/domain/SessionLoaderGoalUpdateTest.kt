package com.jian.nemo.feature.learning.domain

import com.jian.nemo.core.domain.model.Word
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionLoaderGoalUpdateTest {

    private val sessionLoader = SessionLoader(LearningSessionPolicy())

    private fun word(id: Int, repetitionCount: Int): Word {
        return Word(
            id = id,
            rawId = "N5_$id",
            japanese = "単語$id",
            hiragana = "たんご$id",
            chinese = "词义$id",
            level = "N5",
            repetitionCount = repetitionCount,
            interval = if (repetitionCount > 0) 3 else 0,
            type = if (repetitionCount > 0) 2 else 0
        )
    }

    @Test
    fun `shrinking daily goal trims untouched new items while preserving review and active-step items`() = runTest {
        val reviewWord = word(1, repetitionCount = 2)
        val activeStepNewWord = word(2, repetitionCount = 0)
        val new3 = word(3, repetitionCount = 0)
        val new4 = word(4, repetitionCount = 0)
        val new5 = word(5, repetitionCount = 0)
        val savedIds = listOf(1, 2, 3, 4, 5)
        val itemMap = listOf(reviewWord, activeStepNewWord, new3, new4, new5).associateBy { it.id }

        val result = sessionLoader.loadSession(
            level = "GLOBAL",
            dailyGoal = 3,
            completedToday = 2,
            savedSession = SavedSession(
                ids = savedIds,
                index = 0,
                level = "GLOBAL",
                steps = mapOf(2 to 1)
            ),
            getItemsByIds = { ids -> ids.mapNotNull { itemMap[it] } },
            getDueItems = { emptyList() },
            getNewItems = { emptyList() },
            getItemId = { it.id },
            filterByLevel = { true },
            isItemNew = { it.repetitionCount == 0 },
            sessionBatchSize = 20
        )

        assertTrue(result is SessionLoadResult.Restored)
        val restored = result as SessionLoadResult.Restored
        assertTrue(restored.wasAdjusted)
        assertEquals(listOf(1, 2, 3), restored.items.map { it.id })
        assertEquals(3, restored.dailyGoal)
    }

    @Test
    fun `shrinking goal to already completed returns Completed when no review or step items remain`() = runTest {
        val new1 = word(1, repetitionCount = 0)
        val new2 = word(2, repetitionCount = 0)
        val new3 = word(3, repetitionCount = 0)
        val itemMap = listOf(new1, new2, new3).associateBy { it.id }

        val result = sessionLoader.loadSession(
            level = "GLOBAL",
            dailyGoal = 5,
            completedToday = 6,
            savedSession = SavedSession(
                ids = listOf(1, 2, 3),
                index = 1,
                level = "GLOBAL",
                steps = emptyMap()
            ),
            getItemsByIds = { ids -> ids.mapNotNull { itemMap[it] } },
            getDueItems = { emptyList() },
            getNewItems = { emptyList() },
            getItemId = { it.id },
            filterByLevel = { true },
            isItemNew = { it.repetitionCount == 0 },
            sessionBatchSize = 20
        )

        assertTrue(result is SessionLoadResult.Completed)
        val completed = result as SessionLoadResult.Completed
        assertEquals(5, completed.dailyGoal)
        assertEquals(6, completed.completedToday)
    }

    @Test
    fun `shrinking goal to already completed retains remaining review items`() = runTest {
        val reviewWord = word(10, repetitionCount = 3)
        val newWord = word(11, repetitionCount = 0)
        val itemMap = listOf(reviewWord, newWord).associateBy { it.id }

        val result = sessionLoader.loadSession(
            level = "GLOBAL",
            dailyGoal = 5,
            completedToday = 5,
            savedSession = SavedSession(
                ids = listOf(10, 11),
                index = 0,
                level = "GLOBAL",
                steps = emptyMap()
            ),
            getItemsByIds = { ids -> ids.mapNotNull { itemMap[it] } },
            getDueItems = { emptyList() },
            getNewItems = { emptyList() },
            getItemId = { it.id },
            filterByLevel = { true },
            isItemNew = { it.repetitionCount == 0 },
            sessionBatchSize = 20
        )

        assertTrue(result is SessionLoadResult.Restored)
        val restored = result as SessionLoadResult.Restored
        assertTrue(restored.wasAdjusted)
        assertEquals(listOf(10), restored.items.map { it.id })
    }

    @Test
    fun `increasing daily goal appends non-duplicate new items bounded by sessionBatchSize`() = runTest {
        val existing1 = word(1, repetitionCount = 0)
        val existing2 = word(2, repetitionCount = 0)
        val extra3 = word(3, repetitionCount = 0)
        val extra4 = word(4, repetitionCount = 0)
        val extra5 = word(5, repetitionCount = 0)
        val itemMap = listOf(existing1, existing2, extra3, extra4, extra5).associateBy { it.id }

        val result = sessionLoader.loadSession(
            level = "GLOBAL",
            dailyGoal = 10,
            completedToday = 0,
            savedSession = SavedSession(
                ids = listOf(1, 2),
                index = 0,
                level = "GLOBAL",
                steps = emptyMap()
            ),
            getItemsByIds = { ids -> ids.mapNotNull { itemMap[it] } },
            getDueItems = { emptyList() },
            getNewItems = { listOf(existing2, extra3, extra4, extra5) },
            getItemId = { it.id },
            filterByLevel = { true },
            isItemNew = { it.repetitionCount == 0 },
            sessionBatchSize = 5
        )

        assertTrue(result is SessionLoadResult.Restored)
        val restored = result as SessionLoadResult.Restored
        assertTrue(restored.wasAdjusted)
        assertEquals(listOf(1, 2, 3, 4, 5), restored.items.map { it.id })
        assertEquals(10, restored.dailyGoal)
    }

    @Test
    fun `shrinking goal below completedToday preserves step-0 in-learning cards both persisted and unpersisted`() = runTest {
        val persistedStep0Word = word(1, repetitionCount = 0).copy(type = 1)
        val memoryOnlyStep0Word = word(2, repetitionCount = 0).copy(type = 0)
        val untouchedNew3 = word(3, repetitionCount = 0)
        val untouchedNew4 = word(4, repetitionCount = 0)
        val itemMap = listOf(persistedStep0Word, memoryOnlyStep0Word, untouchedNew3, untouchedNew4).associateBy { it.id }

        val result = sessionLoader.loadSession(
            level = "GLOBAL",
            dailyGoal = 5,
            completedToday = 10,
            savedSession = SavedSession(
                ids = listOf(1, 2, 3, 4),
                index = 0,
                level = "GLOBAL",
                steps = mapOf(1 to 0, 2 to 0),
                dueTimes = mapOf(1 to 60_000L, 2 to 120_000L)
            ),
            getItemsByIds = { ids -> ids.mapNotNull { itemMap[it] } },
            getDueItems = { emptyList() },
            getNewItems = { emptyList() },
            getItemId = { it.id },
            filterByLevel = { true },
            isItemNew = { it.repetitionCount == 0 && it.type == 0 },
            sessionBatchSize = 20
        )

        assertTrue(result is SessionLoadResult.Restored)
        val restored = result as SessionLoadResult.Restored
        assertTrue(restored.wasAdjusted)
        assertEquals(listOf(1, 2), restored.items.map { it.id })
        assertEquals(mapOf(1 to 0, 2 to 0), restored.steps)
        assertEquals(mapOf(1 to 60_000L, 2 to 120_000L), restored.dueTimes)
    }

    @Test
    fun `shrinking goal when index greater than zero trims skipped untouched new items and retains prefix review item`() = runTest {
        val skippedUntouchedNew = word(1, repetitionCount = 0)
        val skippedReview = word(2, repetitionCount = 2)
        val tailUntouchedNew3 = word(3, repetitionCount = 0)
        val tailUntouchedNew4 = word(4, repetitionCount = 0)
        val itemMap = listOf(skippedUntouchedNew, skippedReview, tailUntouchedNew3, tailUntouchedNew4).associateBy { it.id }

        val result = sessionLoader.loadSession(
            level = "GLOBAL",
            dailyGoal = 5,
            completedToday = 8,
            savedSession = SavedSession(
                ids = listOf(1, 2, 3, 4),
                index = 2,
                level = "GLOBAL",
                steps = emptyMap()
            ),
            getItemsByIds = { ids -> ids.mapNotNull { itemMap[it] } },
            getDueItems = { emptyList() },
            getNewItems = { emptyList() },
            getItemId = { it.id },
            filterByLevel = { true },
            isItemNew = { it.repetitionCount == 0 && it.type == 0 },
            sessionBatchSize = 20
        )

        assertTrue(result is SessionLoadResult.Restored)
        val restored = result as SessionLoadResult.Restored
        assertTrue(restored.wasAdjusted)
        assertEquals(listOf(2), restored.items.map { it.id })
        assertEquals(0, restored.index)
    }

    @Test
    fun `shrinking goal resets isAnswerShown when active untouched new card is replaced by another card`() = runTest {
        val currentUntouchedNew = word(1, repetitionCount = 0)
        val nextReview = word(2, repetitionCount = 3)
        val itemMap = listOf(currentUntouchedNew, nextReview).associateBy { it.id }

        val result = sessionLoader.loadSession(
            level = "GLOBAL",
            dailyGoal = 5,
            completedToday = 5,
            savedSession = SavedSession(
                ids = listOf(1, 2),
                index = 0,
                level = "GLOBAL",
                steps = emptyMap(),
                isAnswerShown = true
            ),
            getItemsByIds = { ids -> ids.mapNotNull { itemMap[it] } },
            getDueItems = { emptyList() },
            getNewItems = { emptyList() },
            getItemId = { it.id },
            filterByLevel = { true },
            isItemNew = { it.repetitionCount == 0 && it.type == 0 },
            sessionBatchSize = 20
        )

        assertTrue(result is SessionLoadResult.Restored)
        val restored = result as SessionLoadResult.Restored
        assertEquals(listOf(2), restored.items.map { it.id })
        assertFalse(restored.isAnswerShown)
    }
}
