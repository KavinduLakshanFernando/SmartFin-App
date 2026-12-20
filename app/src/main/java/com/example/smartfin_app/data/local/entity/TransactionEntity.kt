package com.example.smartfin_app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.smartfin_app.domain.model.SyncStatus
import com.example.smartfin_app.domain.model.TransactionType
import java.time.LocalDate

@Entity(
    tableName = "transactions",
    indices = [
        Index(value = ["userId"]),
        Index(value = ["transactionDate"]),
        Index(value = ["type"]),
        Index(value = ["categoryId"]),
        Index(value = ["userId", "transactionDate"]),
        Index(value = ["userId", "isDeleted"]),
        Index(value = ["userId", "syncStatus"])
    ]
)
data class TransactionEntity(
    @PrimaryKey
    val id: String,
    val userId: String,
    val type: TransactionType,
    val amountMinor: Long,
    val categoryId: String,
    val title: String,
    val description: String?,
    val paymentMethod: String?,
    val transactionDate: LocalDate,
    val createdAt: Long,
    val updatedAt: Long,
    @ColumnInfo(defaultValue = "PENDING")
    val syncStatus: SyncStatus = SyncStatus.PENDING,
    @ColumnInfo(defaultValue = "0")
    val remoteRevision: Long = 0L,
    @ColumnInfo(defaultValue = "1")
    val localVersion: Long = 1L,
    @ColumnInfo(defaultValue = "0")
    val isDeleted: Boolean = false,
    val deletedAt: Long? = null,
    val lastSyncedAt: Long? = null
)
