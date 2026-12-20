package com.example.smartfin_app.data.mapper

import com.example.smartfin_app.core.utils.TransactionValidator
import com.example.smartfin_app.data.local.entity.TransactionConflictEntity
import com.example.smartfin_app.domain.model.RemoteTransaction
import com.example.smartfin_app.domain.model.TransactionType
import java.time.LocalDate

/**
 * Pure Kotlin validation and mapping for remote Firestore transaction payloads.
 * Rejects tampered, negative, cross-user, or malformed remote records before Room merge.
 */
object RemoteTransactionMapper {

    fun parseAndValidate(
        expectedUserId: String,
        documentId: String,
        fields: Map<String, Any?>,
        resolvedServerTimestampMillis: Long
    ): RemoteTransaction? {
        val id = (fields["id"] as? String)?.trim()?.takeIf { it == documentId && it.isNotEmpty() }
            ?: return null
        val userId = (fields["userId"] as? String)?.trim()?.takeIf { it == expectedUserId }
            ?: return null
        val rawType = (fields["type"] as? String)?.trim() ?: return null
        val type = TransactionType.entries.find { it.name == rawType } ?: return null

        val amountMinor = (fields["amountMinor"] as? Number)?.toLong() ?: return null
        if (amountMinor <= 0L || amountMinor > TransactionValidator.MAX_AMOUNT_MINOR) {
            return null
        }

        val categoryId = (fields["categoryId"] as? String)?.trim()?.takeIf { it.isNotEmpty() }
            ?: return null
        val title = (fields["title"] as? String)?.trim()?.takeIf {
            it.isNotEmpty() && it.length <= TransactionValidator.MAX_TITLE_LENGTH
        } ?: return null

        val description = (fields["description"] as? String)?.trim()?.takeIf { it.isNotEmpty() }
        if (description != null && description.length > TransactionValidator.MAX_DESCRIPTION_LENGTH) {
            return null
        }

        val paymentMethod = (fields["paymentMethod"] as? String)?.trim()?.takeIf { it.isNotEmpty() }
        if (paymentMethod != null && paymentMethod.length > TransactionValidator.MAX_PAYMENT_METHOD_LENGTH) {
            return null
        }

        val transactionDate = parseDate(fields["transactionDate"]) ?: return null
        if (transactionDate.isBefore(TransactionValidator.MIN_TRANSACTION_DATE)) {
            return null
        }

        val createdAt = (fields["createdAt"] as? Number)?.toLong()?.takeIf { it > 0L } ?: return null
        val updatedAt = (fields["updatedAt"] as? Number)?.toLong()?.takeIf { it >= createdAt } ?: return null
        val revision = (fields["revision"] as? Number)?.toLong()?.takeIf { it >= 1L } ?: return null
        val isDeleted = fields["isDeleted"] as? Boolean ?: false
        val deletedAt = (fields["deletedAt"] as? Number)?.toLong()
        if (isDeleted && (deletedAt == null || deletedAt <= 0L)) {
            return null
        }
        val lastMutationId = (fields["lastMutationId"] as? String)?.trim()?.takeIf { it.isNotEmpty() }
            ?: return null

        return RemoteTransaction(
            id = id,
            userId = userId,
            type = type,
            amountMinor = amountMinor,
            categoryId = categoryId,
            title = title,
            description = description,
            paymentMethod = paymentMethod,
            transactionDate = transactionDate,
            createdAt = createdAt,
            updatedAt = updatedAt,
            revision = revision,
            serverUpdatedAt = resolvedServerTimestampMillis,
            isDeleted = isDeleted,
            deletedAt = deletedAt,
            lastMutationId = lastMutationId
        )
    }

    fun toConflictDomain(entity: TransactionConflictEntity): RemoteTransaction = RemoteTransaction(
        id = entity.transactionId,
        userId = entity.userId,
        type = entity.remoteType,
        amountMinor = entity.remoteAmountMinor,
        categoryId = entity.remoteCategoryId,
        title = entity.remoteTitle,
        description = entity.remoteDescription,
        paymentMethod = entity.remotePaymentMethod,
        transactionDate = entity.remoteTransactionDate,
        createdAt = entity.remoteCreatedAt,
        updatedAt = entity.remoteUpdatedAt,
        revision = entity.remoteRevision,
        serverUpdatedAt = entity.remoteServerUpdatedAt,
        isDeleted = entity.remoteIsDeleted,
        deletedAt = entity.remoteDeletedAt,
        lastMutationId = entity.remoteLastMutationId
    )

    fun toConflictEntity(
        remote: RemoteTransaction,
        detectedAt: Long
    ): TransactionConflictEntity = TransactionConflictEntity(
        transactionId = remote.id,
        userId = remote.userId,
        remoteType = remote.type,
        remoteAmountMinor = remote.amountMinor,
        remoteCategoryId = remote.categoryId,
        remoteTitle = remote.title,
        remoteDescription = remote.description,
        remotePaymentMethod = remote.paymentMethod,
        remoteTransactionDate = remote.transactionDate,
        remoteCreatedAt = remote.createdAt,
        remoteUpdatedAt = remote.updatedAt,
        remoteRevision = remote.revision,
        remoteServerUpdatedAt = remote.serverUpdatedAt,
        remoteIsDeleted = remote.isDeleted,
        remoteDeletedAt = remote.deletedAt,
        remoteLastMutationId = remote.lastMutationId,
        detectedAt = detectedAt
    )

    private fun parseDate(raw: Any?): LocalDate? = when (raw) {
        is String -> runCatching { LocalDate.parse(raw.trim()) }.getOrNull()
        is Number -> runCatching { LocalDate.ofEpochDay(raw.toLong()) }.getOrNull()
        else -> null
    }
}
