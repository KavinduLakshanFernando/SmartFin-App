package com.example.smartfin_app.data.parser

import com.example.smartfin_app.domain.model.receipt.OcrTextLine
import com.example.smartfin_app.domain.model.receipt.ReceiptFieldUncertainty
import com.example.smartfin_app.domain.model.receipt.ReceiptOcrResult
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReceiptParserTest {

    private val parser = ReceiptParser()

    private fun ocrFromLines(vararg lines: String): ReceiptOcrResult {
        val lineModels = lines.map { OcrTextLine(text = it) }
        return ReceiptOcrResult(
            rawText = lines.joinToString("\n"),
            blocks = emptyList(),
            lines = lineModels
        )
    }

    @Test
    fun parseSriLankanSupermarketReceipt_extractsMerchantFinalTotalDateAndCategoryIgnoringSubtotalTaxCashChange() {
        val ocr = ocrFromLines(
            "TAX INVOICE",
            "KEELLS SUPERMARKET",
            "NO 45 GALLE ROAD, COLOMBO 03",
            "TEL: 0112345678",
            "Receipt No: KS-99412",
            "Date: 18/03/2025 18:24",
            "Red Rice 5kg          1,450.00",
            "Fresh Milk 1L           650.00",
            "SUBTOTAL              4,100.00",
            "VAT 18%                 738.00",
            "DISCOUNT               -588.00",
            "NET TOTAL         LKR 4,250.00",
            "CASH TENDERED     LKR 5,000.00",
            "CHANGE            LKR   750.00"
        )

        val parsed = parser.parse(ocr)
        assertEquals("KEELLS SUPERMARKET", parsed.merchantName)
        assertEquals(425000L, parsed.totalAmountMinor)
        assertEquals("4250.00", parsed.amountInput)
        assertEquals(LocalDate.of(2025, 3, 18), parsed.receiptDate)
        assertEquals("KS-99412", parsed.receiptNumber)
        assertEquals("Cash", parsed.suggestedPaymentMethod)
        assertEquals("exp_groceries", parsed.suggestedCategoryId)
        assertEquals("LKR", parsed.detectedCurrency)
        assertTrue(parsed.uncertainties.isEmpty())
    }

    @Test
    fun parse_distinguishesMultipleTotals_andDoesNotPickLargestRandomNumber() {
        val multipleTotals = ocrFromLines(
            "CEYLON BISTRO CAFE",
            "20-12-2026",
            "TOTAL Rs. 1,800.00",
            "GRAND TOTAL Rs. 1,950.00"
        )
        val parsedMultiple = parser.parse(multipleTotals)
        assertEquals(195000L, parsedMultiple.totalAmountMinor)
        assertTrue(ReceiptFieldUncertainty.AMOUNT_MULTIPLE_CANDIDATES in parsedMultiple.uncertainties)

        val noLabelReceipt = ocrFromLines(
            "LOCAL CORNER SHOP",
            "18 Dec 2026",
            "Item A 120.00",
            "Cashier ID 998877"
        )
        val parsedMissing = parser.parse(noLabelReceipt)
        assertNull(parsedMissing.totalAmountMinor)
        assertTrue(ReceiptFieldUncertainty.AMOUNT_MISSING in parsedMissing.uncertainties)
    }

    @Test
    fun parse_handlesForeignCurrencyAndAmbiguousOrInvalidDatesSafely() {
        val foreign = ocrFromLines(
            "AIRPORT DUTY FREE SHOP",
            "2026-12-10",
            "GRAND TOTAL USD 45.00"
        )
        val parsedForeign = parser.parse(foreign)
        assertEquals("USD", parsedForeign.detectedCurrency)
        assertNull(parsedForeign.totalAmountMinor)
        assertTrue(ReceiptFieldUncertainty.FOREIGN_CURRENCY in parsedForeign.uncertainties)

        val noCommaAmount = ocrFromLines(
            "HEALTHGUARD PHARMACY",
            "2026-11-22",
            "AMOUNT DUE LKR 1280.50"
        )
        val parsedNoComma = parser.parse(noCommaAmount)
        assertEquals(128050L, parsedNoComma.totalAmountMinor)
        assertEquals("1280.50", parsedNoComma.amountInput)
        assertEquals("exp_healthcare", parsedNoComma.suggestedCategoryId)

        val invalidDate = ocrFromLines(
            "HEALTHGUARD PHARMACY",
            "32/13/2026",
            "AMOUNT DUE Rs. 920.50"
        )
        val parsedInvalidDate = parser.parse(invalidDate)
        assertNull(parsedInvalidDate.receiptDate)
        assertTrue(ReceiptFieldUncertainty.DATE_MISSING in parsedInvalidDate.uncertainties)
        assertEquals("exp_healthcare", parsedInvalidDate.suggestedCategoryId)

        val multipleDates = ocrFromLines(
            "CEYPETCO FUEL STATION",
            "Printed: 19/12/2026",
            "Invoice Date: 18/12/2026",
            "TOTAL PAYABLE LKR 3,500.00"
        )
        val parsedAmbiguous = parser.parse(multipleDates)
        assertTrue(ReceiptFieldUncertainty.DATE_AMBIGUOUS in parsedAmbiguous.uncertainties)
        assertEquals("exp_transport", parsedAmbiguous.suggestedCategoryId)
    }

    @Test
    fun parse_handlesEmptyTextAndSyntheticBenchmarkCorpus() {
        val emptyParsed = parser.parse(ReceiptOcrResult("", emptyList(), emptyList()))
        assertTrue(ReceiptFieldUncertainty.NO_TEXT_DETECTED in emptyParsed.uncertainties)

        data class LabeledCase(
            val lines: List<String>,
            val expectedMerchant: String,
            val expectedTotalMinor: Long,
            val expectedDate: LocalDate
        )

        val syntheticCorpus = listOf(
            LabeledCase(
                listOf("CARGILLS FOOD CITY", "12/11/2026", "SUBTOTAL 1,100.00", "TOTAL LKR 1,150.00"),
                "CARGILLS FOOD CITY", 115000L, LocalDate.of(2026, 11, 12)
            ),
            LabeledCase(
                listOf("CEYPETCO FILLING STATION", "05-12-2026", "NET TOTAL Rs. 4,500.00", "VISA CARD"),
                "CEYPETCO FILLING STATION", 450000L, LocalDate.of(2026, 12, 5)
            ),
            LabeledCase(
                listOf("RECEIPT", "UNION CHEMISTS PHARMACY", "2026-12-01", "AMOUNT DUE 1,280.75"),
                "UNION CHEMISTS PHARMACY", 128075L, LocalDate.of(2026, 12, 1)
            ),
            LabeledCase(
                listOf("CEYLON BAKERY & CAFE", "14 Dec 2026", "GRAND TOTAL Rs 890.00", "CASH TENDERED 1000.00", "CHANGE 110.00"),
                "CEYLON BAKERY & CAFE", 89000L, LocalDate.of(2026, 12, 14)
            ),
            LabeledCase(
                listOf("SARASAVI BOOKSHOP", "09/12/2026", "DISCOUNT 100.00", "TOTAL PAYABLE LKR 2,400.00"),
                "SARASAVI BOOKSHOP", 240000L, LocalDate.of(2026, 12, 9)
            )
        )

        var merchantHits = 0
        var totalHits = 0
        var dateHits = 0
        for (case in syntheticCorpus) {
            val result = parser.parse(ocrFromLines(*case.lines.toTypedArray()))
            if (result.merchantName == case.expectedMerchant) merchantHits++
            if (result.totalAmountMinor == case.expectedTotalMinor) totalHits++
            if (result.receiptDate == case.expectedDate) dateHits++
        }

        assertEquals(5, merchantHits)
        assertEquals(5, totalHits)
        assertEquals(5, dateHits)
    }
}
