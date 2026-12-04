package com.jian.nemo.core.data.sync

import com.jian.nemo.core.data.local.entity.StudyRecordEntity
import com.jian.nemo.core.data.local.entity.StudyRecordShardEntity
import com.jian.nemo.core.data.local.entity.WordStudyStateEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SyncMergeRulesTest {

    @Test
    fun `shouldAcceptRemoteWord prefers strictly newer timestamp`() {
        val local = WordStudyStateEntity(wordId = 1, repetitionCount = 2, lastModifiedTime = 1000L)
        val olderRemote = RemoteWordStudyStateDto(
            userId = "u1",
            wordRawId = "N5_0001",
            repetitionCount = 1,
            lastModifiedTime = 900L
        )
        val equalRemote = olderRemote.copy(lastModifiedTime = 1000L)
        val newerRemote = olderRemote.copy(repetitionCount = 3, lastModifiedTime = 1100L)

        assertTrue(SyncMergeRules.shouldAcceptRemoteWord(null, olderRemote))
        assertFalse(SyncMergeRules.shouldAcceptRemoteWord(local, olderRemote))
        assertFalse(SyncMergeRules.shouldAcceptRemoteWord(local, equalRemote))
        assertTrue(SyncMergeRules.shouldAcceptRemoteWord(local, newerRemote))
    }

    @Test
    fun `shouldAcceptRemoteShard respects resetEpoch before timestamp`() {
        val local = StudyRecordShardEntity(
            date = 20000L,
            deviceId = "devA",
            learnedWords = 5,
            resetEpoch = 2L,
            lastModifiedTime = 5000L
        )
        val staleEpochRemote = RemoteStudyRecordShardDto(
            userId = "u1",
            date = 20000L,
            deviceId = "devA",
            learnedWords = 10,
            resetEpoch = 1L,
            lastModifiedTime = 9999L
        )
        val newerEpochRemote = staleEpochRemote.copy(resetEpoch = 3L, lastModifiedTime = 100L)

        assertFalse(SyncMergeRules.shouldAcceptRemoteShard(local, staleEpochRemote))
        assertTrue(SyncMergeRules.shouldAcceptRemoteShard(local, newerEpochRemote))
    }

    @Test
    fun `mergeLegacyStudyRecord takes max instead of summing duplicate old devices`() {
        val local = StudyRecordEntity(
            date = 19999L,
            learnedWords = 15,
            reviewedWords = 8,
            testCount = 1,
            timestamp = 3000L
        )
        val remoteShards = listOf(
            RemoteStudyRecordShardDto(
                userId = "u1",
                date = 19999L,
                deviceId = SyncEntityTypes.LEGACY_SHARD_DEVICE_ID,
                learnedWords = 12,
                reviewedWords = 20,
                testCount = 2
            )
        )

        val merged = SyncMergeRules.mergeLegacyStudyRecord(local, remoteShards, resetEpoch = 0L, timestamp = 4000L)

        assertEquals(SyncEntityTypes.LEGACY_SHARD_DEVICE_ID, merged.deviceId)
        assertEquals(15, merged.learnedWords)
        assertEquals(20, merged.reviewedWords)
        assertEquals(2, merged.testCount)
    }

    @Test
    fun `isWordCompletedOrUnavailable distinguishes graduation and favorite-only updates`() {
        val today = 20000L
        val graduatedNew = WordStudyStateEntity(
            wordId = 1,
            type = 2,
            nextReviewDate = today + 1,
            lastReviewedDate = today
        )
        val buriedToday = WordStudyStateEntity(wordId = 2, buriedUntilDay = today)
        val skipped = WordStudyStateEntity(wordId = 3, isSkipped = true)
        val favoriteOnlyRelearning = WordStudyStateEntity(
            wordId = 4,
            type = 1,
            nextReviewDate = today,
            isFavorite = true
        )

        assertTrue(SyncMergeRules.isWordCompletedOrUnavailable(graduatedNew, today))
        assertTrue(SyncMergeRules.isWordCompletedOrUnavailable(buriedToday, today))
        assertTrue(SyncMergeRules.isWordCompletedOrUnavailable(skipped, today))
        assertFalse(SyncMergeRules.isWordCompletedOrUnavailable(favoriteOnlyRelearning, today))
    }

    @Test
    fun `computeStreakSummary calculates contiguous streak up to today or yesterday`() {
        val today = 20000L
        val (streakToday, latestToday, totalToday) = SyncMergeRules.computeStreakSummary(
            activeDates = listOf(20000L, 19999L, 19998L, 19995L),
            todayEpochDay = today
        )
        assertEquals(3, streakToday)
        assertEquals(20000L, latestToday)
        assertEquals(4, totalToday)

        val (streakBroken, latestBroken, totalBroken) = SyncMergeRules.computeStreakSummary(
            activeDates = listOf(19997L, 19996L),
            todayEpochDay = today
        )
        assertEquals(0, streakBroken)
        assertEquals(19997L, latestBroken)
        assertEquals(2, totalBroken)
    }

    @Test
    fun `shouldAcceptRemoteSession enforces LWW timestamp`() {
        val older = RemoteLearningSessionDto(userId = "u1", mode = "word", lastModifiedTime = 1000L)
        val equal = older.copy(lastModifiedTime = 2000L)
        val newer = older.copy(lastModifiedTime = 2500L)

        assertFalse(SyncMergeRules.shouldAcceptRemoteSession(2000L, older))
        assertFalse(SyncMergeRules.shouldAcceptRemoteSession(2000L, equal))
        assertTrue(SyncMergeRules.shouldAcceptRemoteSession(2000L, newer))
    }

    @Test
    fun `shouldAcceptRemoteLearningPreferences enforces strict LWW and cold-start zero timestamp`() {
        val remote = RemoteLearningPreferencesDto(
            userId = "u1",
            dailyGoal = 30,
            lastModifiedTime = 1500L
        )

        assertTrue(SyncMergeRules.shouldAcceptRemoteLearningPreferences(0L, remote))
        assertTrue(SyncMergeRules.shouldAcceptRemoteLearningPreferences(1000L, remote))
        assertFalse(SyncMergeRules.shouldAcceptRemoteLearningPreferences(1500L, remote))
        assertFalse(SyncMergeRules.shouldAcceptRemoteLearningPreferences(2000L, remote))
    }

    @Test
    fun `shouldInitializeRemoteLearningPreferences returns true only when remote is missing`() {
        assertTrue(SyncMergeRules.shouldInitializeRemoteLearningPreferences(null))
        assertFalse(
            SyncMergeRules.shouldInitializeRemoteLearningPreferences(
                RemoteLearningPreferencesDto(userId = "u1")
            )
        )
    }

    @Test
    fun `learningPreferencesSnapshot normalized clamps out-of-range fields`() {
        val raw = LearningPreferencesSnapshot(
            dailyGoal = 0,
            grammarDailyGoal = -3,
            learningDayResetHour = 99,
            isRandomNewContentEnabled = false,
            targetRetention = 0.2f,
            learningSteps = "   ",
            relearningSteps = "",
            sessionBatchSize = 150,
            maxDailyReviews = -10,
            backlogNewItemStrategy = "unknown",
            leechThreshold = 0,
            leechAction = "invalid",
            learnAheadLimit = -5,
            lastModifiedTime = 1234L
        ).normalized()

        assertEquals(1, raw.dailyGoal)
        assertEquals(1, raw.grammarDailyGoal)
        assertEquals(23, raw.learningDayResetHour)
        assertFalse(raw.isRandomNewContentEnabled)
        assertEquals(0.7f, raw.targetRetention)
        assertEquals("1 10", raw.learningSteps)
        assertEquals("1 10", raw.relearningSteps)
        assertEquals(100, raw.sessionBatchSize)
        assertEquals(0, raw.maxDailyReviews)
        assertEquals("taste", raw.backlogNewItemStrategy)
        assertEquals(1, raw.leechThreshold)
        assertEquals("skip", raw.leechAction)
        assertEquals(0, raw.learnAheadLimit)

        val validCustomBatch = raw.copy(sessionBatchSize = 50).normalized()
        assertEquals(50, validCustomBatch.sessionBatchSize)
    }
}
