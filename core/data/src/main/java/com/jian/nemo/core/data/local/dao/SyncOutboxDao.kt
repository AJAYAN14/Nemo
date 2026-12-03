package com.jian.nemo.core.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.jian.nemo.core.data.local.entity.SyncOutboxEntity

@Dao
interface SyncOutboxDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: SyncOutboxEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<SyncOutboxEntity>)

    @Query(
        """
        SELECT * FROM sync_outbox
        WHERE next_retry_at <= :nowMillis
        ORDER BY client_timestamp ASC
        LIMIT :limit
        """
    )
    suspend fun getReadyItems(nowMillis: Long, limit: Int = 200): List<SyncOutboxEntity>

    @Query(
        """
        SELECT * FROM sync_outbox
        WHERE entity_type = :entityType AND next_retry_at <= :nowMillis
        ORDER BY client_timestamp ASC
        LIMIT :limit
        """
    )
    suspend fun getReadyItemsByType(entityType: String, nowMillis: Long, limit: Int = 200): List<SyncOutboxEntity>

    @Query("SELECT MIN(next_retry_at) FROM sync_outbox")
    suspend fun getMinNextRetryAt(): Long?

    @Query("SELECT COUNT(*) FROM sync_outbox")
    suspend fun getCount(): Int

    @Query(
        """
        DELETE FROM sync_outbox
        WHERE entity_key = :entityKey AND client_timestamp <= :pushedTimestamp
        """
    )
    suspend fun deleteIfNotUpdated(entityKey: String, pushedTimestamp: Long)

    @Query(
        """
        UPDATE sync_outbox
        SET retry_count = retry_count + 1, next_retry_at = :nextRetryAt
        WHERE entity_key = :entityKey AND client_timestamp <= :pushedTimestamp
        """
    )
    suspend fun markRetryIfNotUpdated(entityKey: String, pushedTimestamp: Long, nextRetryAt: Long)

    @Query("DELETE FROM sync_outbox")
    suspend fun clearAll()
}
