package com.example.smartfin_app.core.utils

import com.example.smartfin_app.domain.model.DefaultCategories
import com.example.smartfin_app.domain.model.TransactionType
import java.time.LocalDate
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class TransactionValidatorTest {

    @Test
    fun validateTitle_enforcesRequiredAndMaxLength() {
        assertNotNull(TransactionValidator.validateTitle(""))
        assertNotNull(TransactionValidator.validateTitle("   "))
        assertNotNull(TransactionValidator.validateTitle("a".repeat(TransactionValidator.MAX_TITLE_LENGTH + 1)))
        assertNull(TransactionValidator.validateTitle("Keells Groceries"))
    }

    @Test
    fun validateAmountInput_rejectsZeroNegativeTooManyDecimalsAndExcessiveValues() {
        assertNotNull(TransactionValidator.validateAmountInput(""))
        assertNotNull(TransactionValidator.validateAmountInput("0"))
        assertNotNull(TransactionValidator.validateAmountInput("0.00"))
        assertNotNull(TransactionValidator.validateAmountInput("-50"))
        assertNotNull(TransactionValidator.validateAmountInput("10.123"))
        assertNotNull(TransactionValidator.validateAmountInput("1000000000"))
        assertNull(TransactionValidator.validateAmountInput("1250.50"))
        assertNull(TransactionValidator.validateAmountInput("500"))
    }

    @Test
    fun validateCategory_enforcesMatchingTransactionType() {
        val food = DefaultCategories.findById("exp_food")
        val salary = DefaultCategories.findById("inc_salary")

        assertNotNull(TransactionValidator.validateCategory(null, TransactionType.EXPENSE))
        assertNotNull(TransactionValidator.validateCategory(salary, TransactionType.EXPENSE))
        assertNotNull(TransactionValidator.validateCategory(food, TransactionType.INCOME))
        assertNull(TransactionValidator.validateCategory(food, TransactionType.EXPENSE))
        assertNull(TransactionValidator.validateCategory(salary, TransactionType.INCOME))
    }

    @Test
    fun validateDate_rejectsOutOfRangeDates() {
        val today = LocalDate.of(2026, 12, 20)
        assertNotNull(TransactionValidator.validateDate(null, maxAllowedDate = today.plusYears(1)))
        assertNotNull(TransactionValidator.validateDate(LocalDate.of(1999, 12, 31), maxAllowedDate = today.plusYears(1)))
        assertNotNull(TransactionValidator.validateDate(today.plusYears(2), maxAllowedDate = today.plusYears(1)))
        assertNull(TransactionValidator.validateDate(today, maxAllowedDate = today.plusYears(1)))
    }

    @Test
    fun validateDescriptionAndPaymentMethod_enforceLengthBounds() {
        assertNull(TransactionValidator.validateDescription(""))
        assertNull(TransactionValidator.validateDescription("Weekly veggies"))
        assertNotNull(
            TransactionValidator.validateDescription("d".repeat(TransactionValidator.MAX_DESCRIPTION_LENGTH + 1))
        )
        assertNull(TransactionValidator.validatePaymentMethod("Cash"))
        assertNotNull(
            TransactionValidator.validatePaymentMethod("p".repeat(TransactionValidator.MAX_PAYMENT_METHOD_LENGTH + 1))
        )
    }
}
