package com.example.smartfin_app.core.utils

import org.junit.Assert.assertTrue
import org.junit.Test

class CurrencyUtilsTest {

    @Test
    fun formatLkr_includesCurrencySymbolAndAmount() {
        val formatted = CurrencyUtils.formatLkr(1250.5)
        assertTrue(formatted.startsWith("Rs."))
        assertTrue(formatted.contains("1"))
    }
}
