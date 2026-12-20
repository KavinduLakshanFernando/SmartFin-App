package com.example.smartfin_app.domain.model

import java.time.LocalDate

/**
 * Pure domain representation of a user-scoped financial transaction.
 * Monetary values are stored as positive integer minor units (e.g., LKR 1,250.50 = 125050).
 */
data class Transaction(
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
    val syncStatus: SyncStatus = SyncStatus.PENDING,
    val remoteRevision: Long = 0L,
    val localVersion: Long = 1L,
    val isDeleted: Boolean = false,
    val deletedAt: Long? = null,
    val lastSyncedAt: Long? = null
)

data class TransactionWithCategory(
    val transaction: Transaction,
    val category: Category
)

data class FinancialSummary(
    val totalBalanceMinor: Long = 0L,
    val totalIncomeMinor: Long = 0L,
    val totalExpenseMinor: Long = 0L,
    val monthlyIncomeMinor: Long = 0L,
    val monthlyExpenseMinor: Long = 0L
)

data class CategoryExpenseSummary(
    val category: Category,
    val totalMinor: Long,
    val transactionCount: Int
)

data class TransactionFilter(
    val searchQuery: String = "",
    val type: TransactionType? = null,
    val categoryId: String? = null,
    val startDate: LocalDate? = null,
    val endDate: LocalDate? = null
)

object PaymentMethods {
    val defaults: List<String> = listOf(
        "Cash",
        "Bank Transfer",
        "Card",
        "Digital Wallet",
        "Other"
    )
}
