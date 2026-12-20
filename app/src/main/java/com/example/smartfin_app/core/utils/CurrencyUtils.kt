package com.example.smartfin_app.core.utils

import com.example.smartfin_app.core.constants.AppConstants
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.util.Locale

/**
 * Monetary formatting and exact integer minor-unit conversion helpers for LKR.
 * All financial math uses [Long] minor units (1 LKR = 100 cents) or [BigDecimal] parsing,
 * never [Float] or [Double].
 */
object CurrencyUtils {

    private val sriLankaLocale: Locale = Locale.Builder()
        .setLanguage("en")
        .setRegion("LK")
        .build()

    private val VALID_AMOUNT_REGEX = Regex("^\\d+(\\.\\d{1,2})?$")

    fun formatLkr(amount: Double): String {
        val formatter = NumberFormat.getNumberInstance(sriLankaLocale).apply {
            minimumFractionDigits = 2
            maximumFractionDigits = 2
        }
        return "${AppConstants.CURRENCY_SYMBOL} ${formatter.format(amount)}"
    }

    /**
     * Formats integer minor units (e.g., 125050L -> "Rs. 1,250.50") without floating-point math.
     */
    fun formatMinorLkr(
        amountMinor: Long,
        useCodePrefix: Boolean = false
    ): String {
        val prefix = if (useCodePrefix) AppConstants.CURRENCY_CODE else AppConstants.CURRENCY_SYMBOL
        val isNegative = amountMinor < 0L
        val absMinor = if (amountMinor == Long.MIN_VALUE) Long.MAX_VALUE else kotlin.math.abs(amountMinor)
        val major = absMinor / 100L
        val cents = (absMinor % 100L).toInt()
        val majorFormatted = NumberFormat.getIntegerInstance(sriLankaLocale).format(major)
        val centsFormatted = cents.toString().padStart(2, '0')
        val sign = if (isNegative) "− " else ""
        return "$sign$prefix $majorFormatted.$centsFormatted"
    }

    fun formatSignedMinorLkr(
        amountMinor: Long,
        isIncome: Boolean,
        useCodePrefix: Boolean = false
    ): String {
        val prefix = if (useCodePrefix) AppConstants.CURRENCY_CODE else AppConstants.CURRENCY_SYMBOL
        val absMinor = kotlin.math.abs(amountMinor)
        val major = absMinor / 100L
        val cents = (absMinor % 100L).toInt()
        val majorFormatted = NumberFormat.getIntegerInstance(sriLankaLocale).format(major)
        val centsFormatted = cents.toString().padStart(2, '0')
        val sign = if (isIncome) "+" else "−"
        return "$sign $prefix $majorFormatted.$centsFormatted"
    }

    /**
     * Parses a decimal LKR string into positive integer minor units (max 2 decimal places).
     * Returns null when invalid, non-positive, or exceeding [maxMinor].
     */
    fun parseLkrToMinor(
        rawInput: String,
        maxMinor: Long = TransactionValidator.MAX_AMOUNT_MINOR
    ): Long? {
        val normalized = rawInput.trim().replace(",", "").replace(" ", "")
        if (normalized.isEmpty() || !VALID_AMOUNT_REGEX.matches(normalized)) {
            return null
        }
        return try {
            val minorDecimal = BigDecimal(normalized)
                .movePointRight(2)
                .setScale(0, RoundingMode.UNNECESSARY)
            val minorLong = minorDecimal.longValueExact()
            if (minorLong <= 0L || minorLong > maxMinor) null else minorLong
        } catch (_: ArithmeticException) {
            null
        } catch (_: NumberFormatException) {
            null
        }
    }

    fun minorToInputString(amountMinor: Long): String {
        val absMinor = kotlin.math.abs(amountMinor)
        val major = absMinor / 100L
        val cents = (absMinor % 100L).toInt()
        return "$major.${cents.toString().padStart(2, '0')}"
    }
}
