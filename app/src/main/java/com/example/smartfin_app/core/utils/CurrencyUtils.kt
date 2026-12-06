package com.example.smartfin_app.core.utils

import com.example.smartfin_app.core.constants.AppConstants
import java.text.NumberFormat
import java.util.Locale

/**
 * Lightweight formatting helpers. Financial domain logic belongs in later phases.
 */
object CurrencyUtils {

    private val sriLankaLocale: Locale = Locale.Builder()
        .setLanguage("en")
        .setRegion("LK")
        .build()

    fun formatLkr(amount: Double): String {
        val formatter = NumberFormat.getNumberInstance(sriLankaLocale).apply {
            minimumFractionDigits = 2
            maximumFractionDigits = 2
        }
        return "${AppConstants.CURRENCY_SYMBOL} ${formatter.format(amount)}"
    }
}