package com.example.smartfin_app.data.mapper

import com.example.smartfin_app.data.local.entity.TransactionEntity
import com.example.smartfin_app.domain.model.Transaction
import com.example.smartfin_app.domain.model.TransactionType
import java.time.LocalDate
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class OutboxTransactionPayload(
    val id: String,
    val userId: String,
    val type: String,
    val amountMinor: Long,
    val categoryId: String,
    val title: String,
    val description: String? = null,
    val paymentMethod: String? = null,
    val transactionDate: String,
    val createdAt: Long,
    val updatedAt: Long,
    val isDeleted: Boolean = false,
    val deletedAt: Long? = null
)

object OutboxPayloadSerializer {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encode(transaction: Transaction): String = encodePayload(
        OutboxTransactionPayload(
            id = transaction.id,
            userId = transaction.userId,
            type = transaction.type.name,
            amountMinor = transaction.amountMinor,
            categoryId = transaction.categoryId,
            title = transaction.title,
            description = transaction.description,
            paymentMethod = transaction.paymentMethod,
            transactionDate = transaction.transactionDate.toString(),
            createdAt = transaction.createdAt,
            updatedAt = transaction.updatedAt,
            isDeleted = transaction.isDeleted,
            deletedAt = transaction.deletedAt
        )
    )

    fun encodeEntity(entity: TransactionEntity): String = encodePayload(
        OutboxTransactionPayload(
            id = entity.id,
            userId = entity.userId,
            type = entity.type.name,
            amountMinor = entity.amountMinor,
            categoryId = entity.categoryId,
            title = entity.title,
            description = entity.description,
            paymentMethod = entity.paymentMethod,
            transactionDate = entity.transactionDate.toString(),
            createdAt = entity.createdAt,
            updatedAt = entity.updatedAt,
            isDeleted = entity.isDeleted,
            deletedAt = entity.deletedAt
        )
    )

    fun encodePayload(payload: OutboxTransactionPayload): String =
        json.encodeToString(OutboxTransactionPayload.serializer(), payload)

    fun decode(raw: String): OutboxTransactionPayload? = runCatching {
        json.decodeFromString(OutboxTransactionPayload.serializer(), raw)
    }.getOrNull()

    fun parseType(raw: String): TransactionType =
        TransactionType.entries.find { it.name == raw } ?: TransactionType.EXPENSE

    fun parseDate(raw: String): LocalDate? = runCatching {
        LocalDate.parse(raw)
    }.getOrNull()
}
