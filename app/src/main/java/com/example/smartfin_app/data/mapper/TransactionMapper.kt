package com.example.smartfin_app.data.mapper

import com.example.smartfin_app.data.local.entity.TransactionEntity
import com.example.smartfin_app.domain.model.Transaction

object TransactionMapper {
    fun toDomain(entity: TransactionEntity): Transaction = Transaction(
        id = entity.id,
        userId = entity.userId,
        type = entity.type,
        amountMinor = entity.amountMinor,
        categoryId = entity.categoryId,
        title = entity.title,
        description = entity.description,
        paymentMethod = entity.paymentMethod,
        transactionDate = entity.transactionDate,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
        syncStatus = entity.syncStatus,
        remoteRevision = entity.remoteRevision,
        localVersion = entity.localVersion,
        isDeleted = entity.isDeleted,
        deletedAt = entity.deletedAt,
        lastSyncedAt = entity.lastSyncedAt
    )

    fun toEntity(domain: Transaction): TransactionEntity = TransactionEntity(
        id = domain.id,
        userId = domain.userId,
        type = domain.type,
        amountMinor = domain.amountMinor,
        categoryId = domain.categoryId,
        title = domain.title,
        description = domain.description,
        paymentMethod = domain.paymentMethod,
        transactionDate = domain.transactionDate,
        createdAt = domain.createdAt,
        updatedAt = domain.updatedAt,
        syncStatus = domain.syncStatus,
        remoteRevision = domain.remoteRevision,
        localVersion = domain.localVersion,
        isDeleted = domain.isDeleted,
        deletedAt = domain.deletedAt,
        lastSyncedAt = domain.lastSyncedAt
    )
}
