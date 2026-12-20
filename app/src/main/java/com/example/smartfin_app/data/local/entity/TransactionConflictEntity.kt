package com.example.smartfin_app.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.smartfin_app.domain.model.TransactionType
import java.time.LocalDate

@Entity(
    tableName = "transaction_conflicts",
    indices = [
        Index(value = ["userId"])
    ]
)
data class TransactionConflictEntity(
    @PrimaryKey
    val transactionId: String,
    val userId: String,
    val remoteType: TransactionType,
    val remoteAmountMinor: Long,
    val remoteCategoryId: String,
    val remoteTitle: String,
    val remoteDescription: String?,
    val remotePaymentMethod: String?,
    val remoteTransactionDate: LocalDate,
    val remoteCreatedAt: Long,
    val remoteUpdatedAt: Long,
    val remoteRevision: Long,
    val remoteServerUpdatedAt: Long,
    val remoteIsDeleted: Boolean,
    val remoteDeletedAt: Long?,
    val remoteLastMutationId: String,
    val detectedAt: Long
)
