package com.jian.nemo.core.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "sync_outbox",
    indices = [
        Index(value = ["next_retry_at", "client_timestamp"])
    ]
)
data class SyncOutboxEntity(
    @PrimaryKey
    @ColumnInfo(name = "entity_key")
    val entityKey: String,

    @ColumnInfo(name = "entity_type")
    val entityType: String,

    @ColumnInfo(name = "payload_json")
    val payloadJson: String,

    @ColumnInfo(name = "client_timestamp")
    val clientTimestamp: Long,

    @ColumnInfo(name = "retry_count")
    val retryCount: Int = 0,

    @ColumnInfo(name = "next_retry_at")
    val nextRetryAt: Long = 0L
)
