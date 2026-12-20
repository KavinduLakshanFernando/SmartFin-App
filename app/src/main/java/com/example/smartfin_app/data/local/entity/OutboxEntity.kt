package com.example.smartfin_app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.smartfin_app.domain.model.OutboxOperationType

@Entity(
    tableName = "outbox_operations",
    indices = [
        Index(value = ["userId", "createdAt"]),
        Index(value = ["userId", "transactionId"])
    ]
)
data class OutboxEntity(
    @PrimaryKey
    val operationId: String,
    val userId: String,
    val transactionId: String,
    val operationType: OutboxOperationType,
    val localVersion: Long,
    val baseRemoteRevision: Long,
    val payload: String,
    val createdAt: Long,
    @ColumnInfo(defaultValue = "0")
    val retryCount: Int = 0,
    val lastError: String? = null,
    @ColumnInfo(defaultValue = "0")
    val inProgress: Boolean = false
)
