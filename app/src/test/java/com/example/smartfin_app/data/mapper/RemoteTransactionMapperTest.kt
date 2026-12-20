package com.example.smartfin_app.data.mapper

import com.example.smartfin_app.domain.model.Transaction
import com.example.smartfin_app.domain.model.TransactionType
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class RemoteTransactionMapperTest {

    private fun baseRemoteMap(overrides: Map<String, Any?> = emptyMap()): Map<String, Any?> {
        val base = mutableMapOf<String, Any?>(
            "id" to "tx-1",
            "userId" to "user-a",
            "type" to "EXPENSE",
            "amountMinor" to 125050L,
            "categoryId" to "exp_food",
            "title" to "Keells Groceries",
            "description" to "Weekly food",
            "paymentMethod" to "Card",
            "transactionDate" to "2026-12-20",
            "createdAt" to 1700000000000L,
            "updatedAt" to 1700000001000L,
            "revision" to 2L,
            "isDeleted" to false,
            "deletedAt" to null,
            "lastMutationId" to "op-2"
        )
        base.putAll(overrides)
        return base
    }

    @Test
    fun parseAndValidate_acceptsValidRemotePayload() {
        val result = RemoteTransactionMapper.parseAndValidate(
            expectedUserId = "user-a",
            documentId = "tx-1",
            fields = baseRemoteMap(),
            resolvedServerTimestampMillis = 1700000002000L
        )
        assertNotNull(result)
        assertEquals(125050L, result?.amountMinor)
        assertEquals(TransactionType.EXPENSE, result?.type)
        assertEquals(LocalDate.of(2026, 12, 20), result?.transactionDate)
        assertEquals(2L, result?.revision)
    }

    @Test
    fun parseAndValidate_rejectsCrossUserNegativeAmountBadTypeAndMissingTombstoneTimestamp() {
        assertNull(
            RemoteTransactionMapper.parseAndValidate(
                expectedUserId = "user-a",
                documentId = "tx-1",
                fields = baseRemoteMap(mapOf("userId" to "user-b")),
                resolvedServerTimestampMillis = 1700000002000L
            )
        )
        assertNull(
            RemoteTransactionMapper.parseAndValidate(
                expectedUserId = "user-a",
                documentId = "tx-1",
                fields = baseRemoteMap(mapOf("amountMinor" to 0L)),
                resolvedServerTimestampMillis = 1700000002000L
            )
        )
        assertNull(
            RemoteTransactionMapper.parseAndValidate(
                expectedUserId = "user-a",
                documentId = "tx-1",
                fields = baseRemoteMap(mapOf("amountMinor" to -500L)),
                resolvedServerTimestampMillis = 1700000002000L
            )
        )
        assertNull(
            RemoteTransactionMapper.parseAndValidate(
                expectedUserId = "user-a",
                documentId = "tx-1",
                fields = baseRemoteMap(mapOf("type" to "UNKNOWN")),
                resolvedServerTimestampMillis = 1700000002000L
            )
        )
        assertNull(
            RemoteTransactionMapper.parseAndValidate(
                expectedUserId = "user-a",
                documentId = "tx-1",
                fields = baseRemoteMap(mapOf("transactionDate" to "not-a-date")),
                resolvedServerTimestampMillis = 1700000002000L
            )
        )
        assertNull(
            RemoteTransactionMapper.parseAndValidate(
                expectedUserId = "user-a",
                documentId = "tx-1",
                fields = baseRemoteMap(mapOf("isDeleted" to true, "deletedAt" to null)),
                resolvedServerTimestampMillis = 1700000002000L
            )
        )
    }

    @Test
    fun outboxPayloadSerializer_roundTripsTransactionExactly() {
        val tx = Transaction(
            id = "tx-42",
            userId = "user-a",
            type = TransactionType.INCOME,
            amountMinor = 250_000_00L,
            categoryId = "inc_salary",
            title = "December Salary",
            description = "Payroll",
            paymentMethod = "Bank Transfer",
            transactionDate = LocalDate.of(2026, 12, 20),
            createdAt = 100L,
            updatedAt = 200L
        )
        val encoded = OutboxPayloadSerializer.encode(tx)
        val decoded = OutboxPayloadSerializer.decode(encoded)
        assertNotNull(decoded)
        assertEquals(tx.id, decoded?.id)
        assertEquals(tx.amountMinor, decoded?.amountMinor)
        assertEquals("2026-12-20", decoded?.transactionDate)
    }
}
