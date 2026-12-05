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
    fun `restoring saved session does not append extra new items when daily goal increases`() = runTest {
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
        assertFalse(restored.wasAdjusted)
        assertEquals(listOf(1, 2), restored.items.map { it.id })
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

    @Test
    fun `setting maxDailyReviews trims untouched review items to remaining review quota`() = runTest {
        val reviewItems = (1..20).map { word(it, repetitionCount = 2) }
        val itemMap = reviewItems.associateBy { it.id }

        val result = sessionLoader.loadSession(
            level = "GLOBAL",
            dailyGoal = 10,
            completedToday = 17,
            savedSession = SavedSession(
                ids = reviewItems.map { it.id },
                index = 0,
                level = "GLOBAL",
                steps = emptyMap()
            ),
            getItemsByIds = { ids -> ids.mapNotNull { itemMap[it] } },
            getDueItems = { emptyList() },
            getNewItems = { emptyList() },
            getItemId = { it.id },
            filterByLevel = { true },
            isItemNew = { it.repetitionCount == 0 && it.type == 0 },
            sessionBatchSize = 20,
            maxDailyReviews = 40,
            todayReviewedCount = 35
        )

        assertTrue(result is SessionLoadResult.Restored)
        val restored = result as SessionLoadResult.Restored
        assertTrue(restored.wasAdjusted)
        assertEquals((1..5).toList(), restored.items.map { it.id })
    }

    @Test
    fun `reaching maxDailyReviews with met new goal returns Completed when only untouched reviews remain`() = runTest {
        val review1 = word(1, repetitionCount = 2)
        val review2 = word(2, repetitionCount = 3)
        val itemMap = listOf(review1, review2).associateBy { it.id }

        val result = sessionLoader.loadSession(
            level = "GLOBAL",
            dailyGoal = 10,
            completedToday = 10,
            savedSession = SavedSession(
                ids = listOf(1, 2),
                index = 0,
                level = "GLOBAL",
                steps = emptyMap()
            ),
            getItemsByIds = { ids -> ids.mapNotNull { itemMap[it] } },
            getDueItems = { emptyList() },
            getNewItems = { emptyList() },
            getItemId = { it.id },
            filterByLevel = { true },
            isItemNew = { it.repetitionCount == 0 && it.type == 0 },
            sessionBatchSize = 20,
            maxDailyReviews = 40,
            todayReviewedCount = 40
        )

        assertTrue(result is SessionLoadResult.Completed)
    }

    @Test
    fun `shrinking maxDailyReviews preserves relearning, learning, and in-step cards`() = runTest {
        val relearnCard = word(1, repetitionCount = 2).copy(type = 3)
        val learningCard = word(2, repetitionCount = 1).copy(type = 1)
        val memoryStep0Review = word(3, repetitionCount = 2).copy(type = 2)
        val untouchedReview4 = word(4, repetitionCount = 2)
        val untouchedReview5 = word(5, repetitionCount = 2)
        val itemMap = listOf(
            relearnCard,
            learningCard,
            memoryStep0Review,
            untouchedReview4,
            untouchedReview5
        ).associateBy { it.id }

        val result = sessionLoader.loadSession(
            level = "GLOBAL",
            dailyGoal = 10,
            completedToday = 10,
            savedSession = SavedSession(
                ids = listOf(1, 2, 3, 4, 5),
                index = 0,
                level = "GLOBAL",
                steps = mapOf(3 to 0)
            ),
            getItemsByIds = { ids -> ids.mapNotNull { itemMap[it] } },
            getDueItems = { emptyList() },
            getNewItems = { emptyList() },
            getItemId = { it.id },
            filterByLevel = { true },
            isItemNew = { it.repetitionCount == 0 && it.type == 0 },
            sessionBatchSize = 20,
            maxDailyReviews = 40,
            todayReviewedCount = 39
        )

        assertTrue(result is SessionLoadResult.Restored)
        val restored = result as SessionLoadResult.Restored
        assertTrue(restored.wasAdjusted)
        assertEquals(listOf(1, 2, 3, 4), restored.items.map { it.id })
    }

    @Test
    fun `shrinking maxDailyReviews when index greater than zero prefers tail and resets isAnswerShown`() = runTest {
        val skippedReview1 = word(1, repetitionCount = 2)
        val skippedReview2 = word(2, repetitionCount = 2)
        val currentReview3 = word(3, repetitionCount = 2)
        val tailInStep4 = word(4, repetitionCount = 2).copy(type = 3)
        val itemMap = listOf(skippedReview1, skippedReview2, currentReview3, tailInStep4).associateBy { it.id }

        val result = sessionLoader.loadSession(
            level = "GLOBAL",
            dailyGoal = 10,
            completedToday = 10,
            savedSession = SavedSession(
                ids = listOf(1, 2, 3, 4),
                index = 2,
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
            sessionBatchSize = 20,
            maxDailyReviews = 40,
            todayReviewedCount = 40
        )

        assertTrue(result is SessionLoadResult.Restored)
        val restored = result as SessionLoadResult.Restored
        assertTrue(restored.wasAdjusted)
        assertEquals(listOf(4), restored.items.map { it.id })
        assertEquals(0, restored.index)
        assertFalse(restored.isAnswerShown)
    }

    @Test
    fun `restoring session with unlimited or unreached maxDailyReviews does not append extra review items`() = runTest {
        val savedReview1 = word(1, repetitionCount = 2)
        val savedReview2 = word(2, repetitionCount = 2)
        val extraDue3 = word(3, repetitionCount = 2)
        val itemMap = listOf(savedReview1, savedReview2, extraDue3).associateBy { it.id }

        val result = sessionLoader.loadSession(
            level = "GLOBAL",
            dailyGoal = 10,
            completedToday = 10,
            savedSession = SavedSession(
                ids = listOf(1, 2),
                index = 0,
                level = "GLOBAL",
                steps = emptyMap()
            ),
            getItemsByIds = { ids -> ids.mapNotNull { itemMap[it] } },
            getDueItems = { listOf(extraDue3) },
            getNewItems = { emptyList() },
            getItemId = { it.id },
            filterByLevel = { true },
            isItemNew = { it.repetitionCount == 0 && it.type == 0 },
            sessionBatchSize = 20,
            maxDailyReviews = 0,
            todayReviewedCount = 5
        )

        assertTrue(result is SessionLoadResult.Restored)
        val restored = result as SessionLoadResult.Restored
        assertFalse(restored.wasAdjusted)
        assertEquals(listOf(1, 2), restored.items.map { it.id })
    }

    @Test
    fun `bonus review session skips daily review limit trimming on restore`() = runTest {
        val review1 = word(1, repetitionCount = 2)
        val review2 = word(2, repetitionCount = 2)
        val review3 = word(3, repetitionCount = 2)
        val itemMap = listOf(review1, review2, review3).associateBy { it.id }

        val result = sessionLoader.loadSession(
            level = "GLOBAL",
            dailyGoal = 10,
            completedToday = 10,
            savedSession = SavedSession(
                ids = listOf(1, 2, 3),
                index = 0,
                level = "BONUS_REVIEW",
                steps = emptyMap()
            ),
            getItemsByIds = { ids -> ids.mapNotNull { itemMap[it] } },
            getDueItems = { emptyList() },
            getNewItems = { emptyList() },
            getItemId = { it.id },
            filterByLevel = { true },
            isItemNew = { it.repetitionCount == 0 && it.type == 0 },
            sessionBatchSize = 20,
            maxDailyReviews = 40,
            todayReviewedCount = 40
        )

        assertTrue(result is SessionLoadResult.Restored)
        val restored = result as SessionLoadResult.Restored
        assertFalse(restored.wasAdjusted)
        assertEquals(listOf(1, 2, 3), restored.items.map { it.id })
        assertEquals("BONUS_REVIEW", restored.level)
    }

    @Test
    fun `shrinking sessionBatchSize trims untouched items while preserving in-step and relearning cards`() = runTest {
        val relearn1 = word(1, repetitionCount = 2).copy(type = 3)
        val memoryStep2 = word(2, repetitionCount = 0).copy(type = 0)
        val untouchedReviews = (3..20).map { word(it, repetitionCount = 2) }
        val allItems = listOf(relearn1, memoryStep2) + untouchedReviews
        val itemMap = allItems.associateBy { it.id }

        val result = sessionLoader.loadSession(
            level = "GLOBAL",
            dailyGoal = 10,
            completedToday = 0,
            savedSession = SavedSession(
                ids = allItems.map { it.id },
                index = 0,
                level = "GLOBAL",
                steps = mapOf(2 to 0)
            ),
            getItemsByIds = { ids -> ids.mapNotNull { itemMap[it] } },
            getDueItems = { emptyList() },
            getNewItems = { emptyList() },
            getItemId = { it.id },
            filterByLevel = { true },
            isItemNew = { it.repetitionCount == 0 && it.type == 0 },
            sessionBatchSize = 10,
            maxDailyReviews = 0,
            todayReviewedCount = 0
        )

        assertTrue(result is SessionLoadResult.Restored)
        val restored = result as SessionLoadResult.Restored
        assertTrue(restored.wasAdjusted)
        assertEquals(10, restored.items.size)
        assertEquals((1..10).toList(), restored.items.map { it.id })
    }

    @Test
    fun `switching backlogStrategy to review_only trims untouched new items during backlog`() = runTest {
        val review1 = word(1, repetitionCount = 2)
        val review2 = word(2, repetitionCount = 2)
        val inStepNew3 = word(3, repetitionCount = 0).copy(type = 0)
        val untouchedNew4 = word(4, repetitionCount = 0)
        val untouchedNew5 = word(5, repetitionCount = 0)
        val allSaved = listOf(review1, review2, inStepNew3, untouchedNew4, untouchedNew5)
        val itemMap = allSaved.associateBy { it.id }
        val activeDuePool = (1..25).map { word(100 + it, repetitionCount = 2) }

        val result = sessionLoader.loadSession(
            level = "GLOBAL",
            dailyGoal = 10,
            completedToday = 0,
            savedSession = SavedSession(
                ids = allSaved.map { it.id },
                index = 0,
                level = "GLOBAL",
                steps = mapOf(3 to 0)
            ),
            getItemsByIds = { ids -> ids.mapNotNull { itemMap[it] } },
            getDueItems = { activeDuePool },
            getNewItems = { listOf(word(201, repetitionCount = 0)) },
            getItemId = { it.id },
            filterByLevel = { true },
            isItemNew = { it.repetitionCount == 0 && it.type == 0 },
            sessionBatchSize = 20,
            backlogStrategy = "review_only",
            maxDailyReviews = 0,
            todayReviewedCount = 0
        )

        assertTrue(result is SessionLoadResult.Restored)
        val restored = result as SessionLoadResult.Restored
        assertTrue(restored.wasAdjusted)
        assertEquals(listOf(1, 2, 3), restored.items.map { it.id })
    }

    @Test
    fun `switching backlogStrategy to review_only preserves new items when not in backlog`() = runTest {
        val review1 = word(1, repetitionCount = 2)
        val untouchedNew2 = word(2, repetitionCount = 0)
        val untouchedNew3 = word(3, repetitionCount = 0)
        val allSaved = listOf(review1, untouchedNew2, untouchedNew3)
        val itemMap = allSaved.associateBy { it.id }
        val smallDuePool = (1..5).map { word(100 + it, repetitionCount = 2) }

        val result = sessionLoader.loadSession(
            level = "GLOBAL",
            dailyGoal = 10,
            completedToday = 8,
            savedSession = SavedSession(
                ids = allSaved.map { it.id },
                index = 0,
                level = "GLOBAL",
                steps = emptyMap()
            ),
            getItemsByIds = { ids -> ids.mapNotNull { itemMap[it] } },
            getDueItems = { smallDuePool },
            getNewItems = { emptyList() },
            getItemId = { it.id },
            filterByLevel = { true },
            isItemNew = { it.repetitionCount == 0 && it.type == 0 },
            sessionBatchSize = 20,
            backlogStrategy = "review_only",
            maxDailyReviews = 0,
            todayReviewedCount = 0
        )

        assertTrue(result is SessionLoadResult.Restored)
        val restored = result as SessionLoadResult.Restored
        assertFalse(restored.wasAdjusted)
        assertEquals(listOf(1, 2, 3), restored.items.map { it.id })
    }

    @Test
    fun `legacy review items with type 0 and repetitionCount greater than 0 are trimmed by maxDailyReviews`() = runTest {
        val legacyReviews = (1..19).map { word(it, repetitionCount = 2).copy(type = 0) }
        val normalReview = word(20, repetitionCount = 2).copy(type = 2)
        val allSaved = legacyReviews + normalReview
        val itemMap = allSaved.associateBy { it.id }

        val trimToFive = sessionLoader.loadSession(
            level = "GLOBAL",
            dailyGoal = 10,
            completedToday = 17,
            savedSession = SavedSession(
                ids = allSaved.map { it.id },
                index = 0,
                level = "GLOBAL",
                steps = emptyMap()
            ),
            getItemsByIds = { ids -> ids.mapNotNull { itemMap[it] } },
            getDueItems = { emptyList() },
            getNewItems = { emptyList() },
            getItemId = { it.id },
            filterByLevel = { true },
            isItemNew = { it.repetitionCount == 0 && it.type == 0 },
            sessionBatchSize = 20,
            maxDailyReviews = 40,
            todayReviewedCount = 35
        )

        assertTrue(trimToFive is SessionLoadResult.Restored)
        val restoredFive = trimToFive as SessionLoadResult.Restored
        assertTrue(restoredFive.wasAdjusted)
        assertEquals((1..5).toList(), restoredFive.items.map { it.id })

        val trimToZero = sessionLoader.loadSession(
            level = "GLOBAL",
            dailyGoal = 10,
            completedToday = 17,
            savedSession = SavedSession(
                ids = allSaved.map { it.id },
                index = 0,
                level = "GLOBAL",
                steps = emptyMap()
            ),
            getItemsByIds = { ids -> ids.mapNotNull { itemMap[it] } },
            getDueItems = { emptyList() },
            getNewItems = { emptyList() },
            getItemId = { it.id },
            filterByLevel = { true },
            isItemNew = { it.repetitionCount == 0 && it.type == 0 },
            sessionBatchSize = 20,
            maxDailyReviews = 30,
            todayReviewedCount = 35
        )

        assertTrue(trimToZero is SessionLoadResult.Completed)
    }

    @Test
    fun `restoring session with in-learning card does not re-add new items back to dailyGoal`() = runTest {
        val inLearningNew = word(1, repetitionCount = 0).copy(type = 1)
        val remainingNew = (2..10).map { word(it, repetitionCount = 0) }
        val extraNew = (11..15).map { word(it, repetitionCount = 0) }
        val allSaved = listOf(inLearningNew) + remainingNew
        val itemMap = (allSaved + extraNew).associateBy { it.id }

        val result = sessionLoader.loadSession(
            level = "GLOBAL",
            dailyGoal = 10,
            completedToday = 0,
            savedSession = SavedSession(
                ids = allSaved.map { it.id },
                index = 0,
                level = "GLOBAL",
                steps = mapOf(1 to 1)
            ),
            getItemsByIds = { ids -> ids.mapNotNull { itemMap[it] } },
            getDueItems = { emptyList() },
            getNewItems = { remainingNew + extraNew },
            getItemId = { it.id },
            filterByLevel = { true },
            isItemNew = { it.repetitionCount == 0 && it.type == 0 },
            sessionBatchSize = 20
        )

        assertTrue(result is SessionLoadResult.Restored)
        val restored = result as SessionLoadResult.Restored
        assertFalse(restored.wasAdjusted)
        assertEquals(10, restored.items.size)
        assertFalse(restored.items.any { it.id >= 11 })
    }

    @Test
    fun `new session distributes new items proportionally across multiple micro-sessions`() = runTest {
        val dueItems = (1..30).map {
            word(it, repetitionCount = 3).copy(
                interval = 10,
                stability = 15f,
                lastReviewedDate = 90L,
                nextReviewDate = 100L
            )
        }
        val newItems = (101..110).map { word(it, repetitionCount = 0) }

        val result = sessionLoader.loadSession(
            level = "GLOBAL",
            dailyGoal = 10,
            completedToday = 0,
            savedSession = null,
            getItemsByIds = { emptyList() },
            getDueItems = { dueItems },
            getNewItems = { newItems },
            getItemId = { it.id },
            filterByLevel = { true },
            isItemNew = { it.repetitionCount == 0 && it.type == 0 },
            sessionBatchSize = 20,
            backlogStrategy = "taste",
            todayEpochDay = 100L
        )

        assertTrue(result is SessionLoadResult.NewSession)
        val newSession = result as SessionLoadResult.NewSession
        assertEquals(20, newSession.items.size)
        assertEquals(5, newSession.newCount)
        val newIdsInSession = newSession.items.filter { it.repetitionCount == 0 }.map { it.id }
        assertEquals(5, newIdsInSession.size)
    }
}
