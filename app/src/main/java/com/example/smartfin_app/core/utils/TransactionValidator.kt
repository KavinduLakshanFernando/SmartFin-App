package com.example.smartfin_app.core.utils

import com.example.smartfin_app.domain.model.Category
import com.example.smartfin_app.domain.model.TransactionType
import java.time.LocalDate

/**
 * Pure Kotlin validation rules for transaction forms and domain use cases.
 */
object TransactionValidator {
    const val MAX_TITLE_LENGTH = 80
    const val MAX_DESCRIPTION_LENGTH = 240
    const val MAX_PAYMENT_METHOD_LENGTH = 40
    const val MAX_AMOUNT_MINOR = 999_999_999_99L // LKR 999,999,999.99

    val MIN_TRANSACTION_DATE: LocalDate = LocalDate.of(2000, 1, 1)

    fun validateTitle(title: String): String? {
        val trimmed = title.trim()
        return when {
            trimmed.isEmpty() -> "Transaction title is required."
            trimmed.length > MAX_TITLE_LENGTH ->
                "Title must be $MAX_TITLE_LENGTH characters or fewer."
            else -> null
        }
    }

    fun validateAmountInput(amountInput: String): String? {
        val normalized = amountInput.trim().replace(",", "").replace(" ", "")
        if (normalized.isEmpty()) {
            return "Amount is required."
        }
        val dotIndex = normalized.indexOf('.')
        if (dotIndex != -1 && normalized.length - dotIndex - 1 > 2) {
            return "Enter at most 2 decimal places."
        }
        val minor = CurrencyUtils.parseLkrToMinor(normalized, MAX_AMOUNT_MINOR)
        return when {
            minor == null -> "Enter a valid LKR amount greater than 0."
            minor <= 0L -> "Amount must be greater than zero."
            else -> null
        }
    }

    fun validateCategory(
        category: Category?,
        expectedType: TransactionType
    ): String? {
        return when {
            category == null -> "Please select a category."
            category.type != expectedType ->
                "Selected category does not match transaction type."
            else -> null
        }
    }

    fun validateDate(
        date: LocalDate?,
        maxAllowedDate: LocalDate = LocalDate.now().plusYears(1)
    ): String? {
        return when {
            date == null -> "Please select a valid date."
            date.isBefore(MIN_TRANSACTION_DATE) ->
                "Date cannot be earlier than ${MIN_TRANSACTION_DATE.year}."
            date.isAfter(maxAllowedDate) ->
                "Date cannot be more than 1 year in the future."
            else -> null
        }
    }

    fun validateDescription(description: String): String? {
        return if (description.trim().length > MAX_DESCRIPTION_LENGTH) {
            "Description must be $MAX_DESCRIPTION_LENGTH characters or fewer."
        } else {
            null
        }
    }

    fun validatePaymentMethod(paymentMethod: String): String? {
        return if (paymentMethod.trim().length > MAX_PAYMENT_METHOD_LENGTH) {
            "Payment method must be $MAX_PAYMENT_METHOD_LENGTH characters or fewer."
        } else {
            null
        }
    }
}
