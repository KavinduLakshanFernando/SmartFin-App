package com.example.smartfin_app.data.parser

import com.example.smartfin_app.core.utils.CurrencyUtils
import com.example.smartfin_app.core.utils.TransactionValidator
import com.example.smartfin_app.domain.model.receipt.OcrTextLine
import com.example.smartfin_app.domain.model.receipt.ParsedReceipt
import com.example.smartfin_app.domain.model.receipt.ReceiptFieldUncertainty
import com.example.smartfin_app.domain.model.receipt.ReceiptOcrResult
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.format.ResolverStyle
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Pure Kotlin deterministic receipt field extractor optimized for Sri Lankan retail,
 * dining, fuel, utility, and pharmacy receipts.
 *
 * Uses explicit rule-based keyword classification for category suggestions rather than a
 * trained categorization ML model.
 */
@Singleton
class ReceiptParser @Inject constructor() {

    fun parse(ocrResult: ReceiptOcrResult): ParsedReceipt {
        val orderedLines = orderLines(ocrResult)
        if (orderedLines.isEmpty() || ocrResult.rawText.isBlank()) {
            return ParsedReceipt(
                merchantName = null,
                receiptDate = null,
                totalAmountMinor = null,
                amountInput = null,
                receiptNumber = null,
                detectedCurrency = null,
                suggestedPaymentMethod = null,
                suggestedCategoryId = null,
                categorySuggestionReason = null,
                uncertainties = setOf(
                    ReceiptFieldUncertainty.NO_TEXT_DETECTED,
                    ReceiptFieldUncertainty.MERCHANT_MISSING,
                    ReceiptFieldUncertainty.AMOUNT_MISSING,
                    ReceiptFieldUncertainty.DATE_MISSING
                )
            )
        }

        val fullText = orderedLines.joinToString("\n") { it.text }
        val uncertainties = mutableSetOf<ReceiptFieldUncertainty>()

        val merchant = extractMerchant(orderedLines)
        if (merchant == null) {
            uncertainties += ReceiptFieldUncertainty.MERCHANT_MISSING
        }

        val currencyDetection = detectCurrency(fullText)
        val (amountMinor, amountUncertainties) = if (currencyDetection.isForeignWithoutLkr) {
            null to setOf(
                ReceiptFieldUncertainty.FOREIGN_CURRENCY,
                ReceiptFieldUncertainty.AMOUNT_MISSING
            )
        } else {
            extractTotalAmount(orderedLines)
        }
        uncertainties += amountUncertainties

        val (date, dateUncertainties) = extractDate(orderedLines)
        uncertainties += dateUncertainties

        val receiptNumber = extractReceiptNumber(fullText)
        val paymentMethod = detectPaymentMethod(fullText)
        val (categoryId, categoryReason) = suggestCategory(merchant, fullText)

        return ParsedReceipt(
            merchantName = merchant,
            receiptDate = date,
            totalAmountMinor = amountMinor,
            amountInput = amountMinor?.let(CurrencyUtils::minorToInputString),
            receiptNumber = receiptNumber,
            detectedCurrency = currencyDetection.detectedCode,
            suggestedPaymentMethod = paymentMethod,
            suggestedCategoryId = categoryId,
            categorySuggestionReason = categoryReason,
            uncertainties = uncertainties
        )
    }

    private fun orderLines(ocrResult: ReceiptOcrResult): List<OcrTextLine> {
        val source = if (ocrResult.lines.isNotEmpty()) {
            ocrResult.lines
        } else {
            ocrResult.rawText
                .lines()
                .map { OcrTextLine(text = it.trim()) }
        }
        val cleaned = source.mapNotNull { line ->
            val normalized = line.text.trim().replace(Regex("\\s+"), " ")
            if (normalized.isBlank()) null else line.copy(text = normalized)
        }
        val hasBoxes = cleaned.all { it.boundingBox != null }
        return if (hasBoxes) {
            cleaned.sortedWith(
                compareBy<OcrTextLine> { it.boundingBox!!.top }
                    .thenBy { it.boundingBox!!.left }
            )
        } else {
            cleaned
        }
    }

    private fun extractMerchant(lines: List<OcrTextLine>): String? {
        val topCandidates = lines.take(8)
        for (line in topCandidates) {
            val text = line.text.trim()
            if (text.length !in 2..60) continue
            val lower = text.lowercase(Locale.ENGLISH)

            // Stop header scan once itemized/summary section begins.
            if (HEADER_STOP_KEYWORDS.any { lower.contains(it) }) break
            if (GENERIC_HEADER_PHRASES.any { lower == it || lower.startsWith("$it ") || lower.contains(it) }) {
                continue
            }
            if (ADDRESS_OR_CONTACT_REGEX.containsMatchIn(lower)) continue
            if (DATE_ONLY_LINE_REGEX.matches(text)) continue
            if (AMOUNT_ONLY_LINE_REGEX.matches(text)) continue

            val letterCount = text.count { it.isLetter() }
            if (letterCount < 3) continue
            val digitCount = text.count { it.isDigit() }
            if (digitCount > letterCount) continue

            val sanitized = text
                .trim('*', '-', '=', '#', ':', '.')
                .replace(Regex("\\s+"), " ")
                .take(TransactionValidator.MAX_TITLE_LENGTH)
            if (sanitized.length >= 2) {
                return sanitized
            }
        }
        return null
    }

    private data class CurrencyDetectionResult(
        val detectedCode: String?,
        val isForeignWithoutLkr: Boolean
    )

    private fun detectCurrency(fullText: String): CurrencyDetectionResult {
        val upper = fullText.uppercase(Locale.ENGLISH)
        val hasLkr = LKR_MARKER_REGEX.containsMatchIn(upper)
        val foreignMatches = FOREIGN_CURRENCY_PATTERNS.mapNotNull { (code, regex) ->
            if (regex.containsMatchIn(upper)) code else null
        }
        if (foreignMatches.isNotEmpty() && !hasLkr) {
            return CurrencyDetectionResult(
                detectedCode = foreignMatches.first(),
                isForeignWithoutLkr = true
            )
        }
        return CurrencyDetectionResult(
            detectedCode = if (hasLkr) "LKR" else "LKR",
            isForeignWithoutLkr = false
        )
    }

    private fun extractTotalAmount(lines: List<OcrTextLine>): Pair<Long?, Set<ReceiptFieldUncertainty>> {
        val strongCandidates = mutableListOf<Pair<Int, Long>>()
        val totalCandidates = mutableListOf<Pair<Int, Long>>()

        for (index in lines.indices) {
            val lineText = lines[index].text
            val upper = lineText.uppercase(Locale.ENGLISH)

            // Exclude non-payable financial lines explicitly.
            if (EXCLUDED_AMOUNT_LINE_KEYWORDS.any { upper.contains(it) }) {
                continue
            }

            val isStrong = STRONG_TOTAL_LABELS.any { upper.contains(it) }
            val isGenericTotal = !isStrong && GENERIC_TOTAL_REGEX.containsMatchIn(upper)
            if (!isStrong && !isGenericTotal) continue

            var amount = extractAmountFromLine(lineText)
            if (amount == null && index + 1 < lines.size) {
                val nextLine = lines[index + 1].text
                val nextUpper = nextLine.uppercase(Locale.ENGLISH)
                if (EXCLUDED_AMOUNT_LINE_KEYWORDS.none { nextUpper.contains(it) }) {
                    amount = extractAmountFromLine(nextLine, allowBareInteger = true)
                }
            }
            if (amount != null) {
                if (isStrong) {
                    strongCandidates += index to amount
                } else {
                    totalCandidates += index to amount
                }
            }
        }

        // Also check same-row spatial neighbors when bounding boxes exist across columns.
        if (strongCandidates.isEmpty() && totalCandidates.isEmpty()) {
            val spatial = extractSpatialLabelAmount(lines)
            if (spatial != null) {
                return spatial to emptySet()
            }
        }

        val chosenPool = when {
            strongCandidates.isNotEmpty() -> strongCandidates
            totalCandidates.isNotEmpty() -> totalCandidates
            else -> return null to setOf(ReceiptFieldUncertainty.AMOUNT_MISSING)
        }

        val distinctValues = (strongCandidates + totalCandidates).map { it.second }.distinct()
        val chosenAmount = chosenPool.last().second
        val uncertainties = if (distinctValues.size > 1) {
            setOf(ReceiptFieldUncertainty.AMOUNT_MULTIPLE_CANDIDATES)
        } else {
            emptySet()
        }
        return chosenAmount to uncertainties
    }

    private fun extractSpatialLabelAmount(lines: List<OcrTextLine>): Long? {
        for (i in lines.indices) {
            val labelLine = lines[i]
            val box = labelLine.boundingBox ?: continue
            val upper = labelLine.text.uppercase(Locale.ENGLISH)
            if (EXCLUDED_AMOUNT_LINE_KEYWORDS.any { upper.contains(it) }) continue
            val hasTotalLabel = STRONG_TOTAL_LABELS.any { upper.contains(it) } ||
                GENERIC_TOTAL_REGEX.containsMatchIn(upper)
            if (!hasTotalLabel) continue

            val centerY = (box.top + box.bottom) / 2
            val tolerancePx = ((box.bottom - box.top).coerceAtLeast(18))
            val rightNeighbor = lines.firstOrNull { candidate ->
                val cBox = candidate.boundingBox ?: return@firstOrNull false
                candidate !== labelLine &&
                    cBox.left > box.left &&
                    kotlin.math.abs(((cBox.top + cBox.bottom) / 2) - centerY) <= tolerancePx &&
                    EXCLUDED_AMOUNT_LINE_KEYWORDS.none { candidate.text.uppercase(Locale.ENGLISH).contains(it) }
            }
            if (rightNeighbor != null) {
                extractAmountFromLine(rightNeighbor.text, allowBareInteger = true)?.let { return it }
            }
        }
        return null
    }

    private fun extractAmountFromLine(text: String, allowBareInteger: Boolean = false): Long? {
        val matches = AMOUNT_TOKEN_REGEX.findAll(text).toList()
        if (matches.isEmpty()) return null

        for (match in matches.asReversed()) {
            val rawNumber = match.groupValues[2]
            val hasCurrencyPrefix = match.groupValues[1].isNotBlank()
            val hasDecimal = rawNumber.contains('.')
            if (!hasDecimal && !hasCurrencyPrefix && !allowBareInteger) {
                // Skip bare integers without currency or decimals (likely invoice # or item qty).
                continue
            }
            val parsed = CurrencyUtils.parseLkrToMinor(rawNumber)
            if (parsed != null && parsed > 0L) {
                return parsed
            }
        }
        return null
    }

    private fun extractDate(lines: List<OcrTextLine>): Pair<LocalDate?, Set<ReceiptFieldUncertainty>> {
        val foundDates = linkedSetOf<LocalDate>()
        val today = LocalDate.now()
        val maxAllowed = today.plusYears(1)

        for (line in lines) {
            for (pattern in DATE_EXTRACTORS) {
                for (match in pattern.regex.findAll(line.text)) {
                    val token = match.value.trim().replace(Regex("\\s+"), " ")
                    val parsed = tryParseDate(token, pattern.formatters)
                    if (parsed != null &&
                        !parsed.isBefore(TransactionValidator.MIN_TRANSACTION_DATE) &&
                        !parsed.isAfter(maxAllowed)
                    ) {
                        foundDates += parsed
                    }
                }
            }
        }

        return when {
            foundDates.isEmpty() -> null to setOf(ReceiptFieldUncertainty.DATE_MISSING)
            foundDates.size > 1 -> foundDates.first() to setOf(ReceiptFieldUncertainty.DATE_AMBIGUOUS)
            else -> foundDates.first() to emptySet()
        }
    }

    private fun tryParseDate(token: String, formatters: List<DateTimeFormatter>): LocalDate? {
        for (formatter in formatters) {
            try {
                return LocalDate.parse(token, formatter)
            } catch (_: DateTimeParseException) {
                // Try next formatter.
            }
        }
        return null
    }

    private fun extractReceiptNumber(fullText: String): String? {
        for (regex in RECEIPT_NUMBER_REGEXES) {
            val match = regex.find(fullText) ?: continue
            val value = match.groupValues[1].trim()
            if (value.isNotEmpty() && value.length <= 32) {
                return value
            }
        }
        return null
    }

    private fun detectPaymentMethod(fullText: String): String? {
        val lower = fullText.lowercase(Locale.ENGLISH)
        return when {
            CARD_KEYWORDS.any { lower.contains(it) } -> "Card"
            WALLET_KEYWORDS.any { lower.contains(it) } -> "Digital Wallet"
            BANK_KEYWORDS.any { lower.contains(it) } -> "Bank Transfer"
            CASH_KEYWORDS.any { lower.contains(it) } -> "Cash"
            else -> null
        }
    }

    private fun suggestCategory(merchant: String?, fullText: String): Pair<String?, String?> {
        val searchCorpus = listOfNotNull(merchant, fullText)
            .joinToString(" ")
            .lowercase(Locale.ENGLISH)

        for ((categoryId, keywords) in CATEGORY_KEYWORD_RULES) {
            val matchedKeyword = keywords.firstOrNull { keyword -> searchCorpus.contains(keyword) }
            if (matchedKeyword != null) {
                return categoryId to "Rule-based keyword match: '$matchedKeyword'"
            }
        }
        return null to null
    }

    private data class DatePattern(
        val regex: Regex,
        val formatters: List<DateTimeFormatter>
    )

    private companion object {
        val GENERIC_HEADER_PHRASES = listOf(
            "tax invoice",
            "invoice",
            "receipt",
            "cash receipt",
            "official receipt",
            "customer copy",
            "merchant copy",
            "welcome",
            "thank you",
            "gst invoice",
            "vat invoice",
            "duplicate",
            "reprint"
        )

        val HEADER_STOP_KEYWORDS = listOf(
            "qty",
            "description",
            "item",
            "subtotal",
            "sub total",
            "grand total",
            "net total",
            "amount due",
            "total payable"
        )

        val ADDRESS_OR_CONTACT_REGEX = Regex(
            "(tel\\.?|phone|fax|hotline|mobile|vat\\s*no|tin\\s*no|reg\\.?\\s*no|www\\.|http|@|colombo|kandy|galle|sri lanka|road|rd\\.|street|lane|avenue)"
        )

        val DATE_ONLY_LINE_REGEX = Regex("^[\\d/\\-.:\\s]+$")
        val AMOUNT_ONLY_LINE_REGEX = Regex("^(LKR|RS\\.?|SLR)?\\s*[\\d,.]+$", RegexOption.IGNORE_CASE)

        val LKR_MARKER_REGEX = Regex("\\b(LKR|SLR)\\b|\\bRS\\.?\\s*\\d")

        val FOREIGN_CURRENCY_PATTERNS = listOf(
            "USD" to Regex("\\bUSD\\b|\\$\\s*\\d"),
            "EUR" to Regex("\\bEUR\\b|€\\s*\\d"),
            "GBP" to Regex("\\bGBP\\b|£\\s*\\d"),
            "AUD" to Regex("\\bAUD\\b"),
            "SGD" to Regex("\\bSGD\\b"),
            "INR" to Regex("\\bINR\\b|₹\\s*\\d"),
            "AED" to Regex("\\bAED\\b")
        )

        val STRONG_TOTAL_LABELS = listOf(
            "GRAND TOTAL",
            "NET TOTAL",
            "TOTAL PAYABLE",
            "AMOUNT DUE",
            "TOTAL DUE",
            "BALANCE DUE",
            "NET AMOUNT",
            "TOTAL AMOUNT",
            "PAYABLE AMOUNT"
        )

        val GENERIC_TOTAL_REGEX = Regex("\\bTOTAL\\b")

        val EXCLUDED_AMOUNT_LINE_KEYWORDS = listOf(
            "SUBTOTAL",
            "SUB TOTAL",
            "SUB-TOTAL",
            "VAT",
            "TAX",
            "SSCL",
            "NBT",
            "GST",
            "DISCOUNT",
            "SAVINGS",
            "TENDERED",
            "CASH PAID",
            "PAID AMOUNT",
            "AMOUNT PAID",
            "CHANGE",
            "TOTAL ITEMS",
            "TOTAL QTY"
        )

        val AMOUNT_TOKEN_REGEX = Regex(
            "(?:(LKR|RS\\.?|SLR)\\s*)?(?<![\\d.,])(\\d{1,3}(?:,\\d{3})+(?:\\.\\d{1,2})?|\\d+(?:\\.\\d{1,2})?)(?![\\d])",
            RegexOption.IGNORE_CASE
        )

        val DATE_EXTRACTORS = listOf(
            DatePattern(
                regex = Regex("\\b\\d{4}[-/]\\d{1,2}[-/]\\d{1,2}\\b"),
                formatters = listOf(
                    DateTimeFormatter.ofPattern("uuuu-M-d").withResolverStyle(ResolverStyle.STRICT),
                    DateTimeFormatter.ofPattern("uuuu/M/d").withResolverStyle(ResolverStyle.STRICT)
                )
            ),
            DatePattern(
                regex = Regex("\\b\\d{1,2}[/-]\\d{1,2}[/-]\\d{4}\\b"),
                formatters = listOf(
                    DateTimeFormatter.ofPattern("d/M/uuuu").withResolverStyle(ResolverStyle.STRICT),
                    DateTimeFormatter.ofPattern("d-M-uuuu").withResolverStyle(ResolverStyle.STRICT)
                )
            ),
            DatePattern(
                regex = Regex("\\b\\d{1,2}[/-]\\d{1,2}[/-]\\d{2}\\b"),
                formatters = listOf(
                    DateTimeFormatter.ofPattern("d/M/yy"),
                    DateTimeFormatter.ofPattern("d-M/yy"),
                    DateTimeFormatter.ofPattern("d-M-yy")
                )
            ),
            DatePattern(
                regex = Regex("\\b\\d{1,2}\\s+[A-Za-z]{3,9}\\s+\\d{4}\\b"),
                formatters = listOf(
                    DateTimeFormatter.ofPattern("d MMM uuuu", Locale.ENGLISH).withResolverStyle(ResolverStyle.STRICT),
                    DateTimeFormatter.ofPattern("d MMMM uuuu", Locale.ENGLISH).withResolverStyle(ResolverStyle.STRICT)
                )
            )
        )

        val RECEIPT_NUMBER_REGEXES = listOf(
            Regex("(?:RECEIPT|RCPT)\\s*(?:NO\\.?|#)?\\s*[:#-]?\\s*([A-Z0-9\\-/]{3,24})", RegexOption.IGNORE_CASE),
            Regex("(?:INVOICE|INV)\\s*(?:NO\\.?|#)?\\s*[:#-]?\\s*([A-Z0-9\\-/]{3,24})", RegexOption.IGNORE_CASE),
            Regex("(?:BILL)\\s*(?:NO\\.?|#)?\\s*[:#-]?\\s*([A-Z0-9\\-/]{3,24})", RegexOption.IGNORE_CASE)
        )

        val CARD_KEYWORDS = listOf("visa", "mastercard", "debit", "credit card", "card payment", "pos ", "amex")
        val WALLET_KEYWORDS = listOf("lankaqr", "frimi", "genie", "mcash", "ez cash", "digital wallet", "qr pay")
        val BANK_KEYWORDS = listOf("bank transfer", "ceft", "slips")
        val CASH_KEYWORDS = listOf("cash tendered", "cash paid", "cash")

        val CATEGORY_KEYWORD_RULES: List<Pair<String, List<String>>> = listOf(
            "exp_groceries" to listOf(
                "keells", "cargills", "arpico", "glomark", "spar ", "laugfs super",
                "food city", "supermarket", "grocery", "groceries", "hypermarket"
            ),
            "exp_food" to listOf(
                "restaurant", "cafe", "bakery", "coffee", "tea house", "kottu",
                "pizza", "burger", "kfc", "mcdonald", "domino", "bistro", "dining", "hotel"
            ),
            "exp_transport" to listOf(
                "ceypetco", "lanka ioc", "fuel", "petrol", "diesel", "filling station",
                "pickme", "uber", "taxi", "highway", "expressway", "parking"
            ),
            "exp_healthcare" to listOf(
                "pharmacy", "osusuwa", "healthguard", "union chemists", "hospital",
                "clinic", "medical", "dental", "diagnostic", "laboratory"
            ),
            "exp_bills" to listOf(
                "ceb", "leco", "water board", "nwsdb", "dialog", "mobitel",
                "slt", "electricity", "utility", "broadband", "internet bill"
            ),
            "exp_shopping" to listOf(
                "odel", "nolimit", "fashion bug", "cool planet", "abans",
                "singer", "softlogic", "bookshop", "sarasavi", "apparel", "clothing"
            ),
            "exp_education" to listOf(
                "university", "institute", "academy", "tuition", "school fee", "course"
            ),
            "exp_entertainment" to listOf(
                "cinema", "scope cinemas", "pvr", "savoy", "movie", "theatre"
            ),
            "exp_rent" to listOf(
                "monthly rent", "house rent", "apartment rent", "boarding fee"
            )
        )
    }
}
