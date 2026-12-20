package com.example.smartfin_app.core.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CurrencyUtilsTest {

    @Test
    fun formatLkr_returnsFormattedSriLankanRupeeAmount() {
        val formatted = CurrencyUtils.formatLkr(1250.5)
        assertTrue(formatted.startsWith("Rs."))
        assertTrue(formatted.contains("1"))
    }

    @Test
    fun formatMinorLkr_formatsExactMinorUnitsWithCommas() {
        assertEquals("Rs. 0.00", CurrencyUtils.formatMinorLkr(0L))
        assertEquals("Rs. 1,250.50", CurrencyUtils.formatMinorLkr(125050L))
        assertEquals("Rs. 50.05", CurrencyUtils.formatMinorLkr(5005L))
        assertEquals("LKR 1,250.50", CurrencyUtils.formatMinorLkr(125050L, useCodePrefix = true))
    }

    @Test
    fun formatSignedMinorLkr_usesSemanticSignPrefixes() {
        assertEquals("+ Rs. 1,250.50", CurrencyUtils.formatSignedMinorLkr(125050L, isIncome = true))
        assertEquals("− Rs. 450.25", CurrencyUtils.formatSignedMinorLkr(45025L, isIncome = false))
        assertEquals("+ LKR 1,250.50", CurrencyUtils.formatSignedMinorLkr(125050L, isIncome = true, useCodePrefix = true))
    }

    @Test
    fun parseLkrToMinor_handlesValidAndInvalidInputsExactly() {
        assertEquals(125050L, CurrencyUtils.parseLkrToMinor("1250.50"))
        assertEquals(125050L, CurrencyUtils.parseLkrToMinor("1,250.5"))
        assertEquals(10000L, CurrencyUtils.parseLkrToMinor("100"))
        assertNull(CurrencyUtils.parseLkrToMinor(""))
        assertNull(CurrencyUtils.parseLkrToMinor("-10.00"))
        assertNull(CurrencyUtils.parseLkrToMinor("12.345"))
        assertNull(CurrencyUtils.parseLkrToMinor("abc"))
        assertNull(CurrencyUtils.parseLkrToMinor("1000000000.00", maxMinor = 999_999_999_99L))
    }

    @Test
    fun minorToInputString_convertsMinorUnitsWithoutFloatingPointDrift() {
        assertEquals("1250.50", CurrencyUtils.minorToInputString(125050L))
        assertEquals("0.05", CurrencyUtils.minorToInputString(5L))
    }
}
