package com.hello.expensetracker.scanner

data class ParsedReceipt(
    val totalAmount: Double? = null,
    val date: String? = null,
    val merchantName: String? = null,
    val rawText: String = ""
)

object ReceiptParser {

    private val amountPatterns = listOf(
        // Vietnamese patterns
        Regex("""(?:TỔNG|TONG|THANH TOÁN|THANH TOAN|TOTAL|GRAND\s*TOTAL|AMOUNT|SUM)[:\s]*[₫VND$]?\s*([\d.,]+)""", RegexOption.IGNORE_CASE),
        // English patterns
        Regex("""(?:TOTAL|AMOUNT DUE|BALANCE DUE|SUBTOTAL)[:\s]*[$€£]?\s*([\d.,]+)""", RegexOption.IGNORE_CASE),
        // Standalone large number (fallback)
        Regex("""[$€£₫]\s*([\d.,]+)"""),
    )

    private val datePatterns = listOf(
        Regex("""(\d{2}[/\-]\d{2}[/\-]\d{4})"""),          // DD/MM/YYYY or DD-MM-YYYY
        Regex("""(\d{4}[/\-]\d{2}[/\-]\d{2})"""),          // YYYY/MM/DD or YYYY-MM-DD
        Regex("""(\d{2}[/\-]\d{2}[/\-]\d{2})"""),          // DD/MM/YY
        Regex("""(\d{1,2}\s+(?:Jan|Feb|Mar|Apr|May|Jun|Jul|Aug|Sep|Oct|Nov|Dec)\w*\s+\d{4})""", RegexOption.IGNORE_CASE),
    )

    fun parse(text: String): ParsedReceipt {
        return ParsedReceipt(
            totalAmount = extractAmount(text),
            date = extractDate(text),
            merchantName = extractMerchant(text),
            rawText = text
        )
    }

    private fun extractAmount(text: String): Double? {
        for (pattern in amountPatterns) {
            val match = pattern.findAll(text).lastOrNull() ?: continue
            val raw = match.groupValues[1]
            val cleaned = normalizeNumber(raw)
            val value = cleaned.toDoubleOrNull() ?: continue
            if (value > 0) return value
        }
        return null
    }

    private fun normalizeNumber(raw: String): String {
        // Handle Vietnamese format: 1.000.000 or 1,000,000
        val dotCount = raw.count { it == '.' }
        val commaCount = raw.count { it == ',' }

        return when {
            // 1.000.000 → thousands separator is dot
            dotCount > 1 -> raw.replace(".", "")
            // 1,000,000 → thousands separator is comma
            commaCount > 1 -> raw.replace(",", "")
            // 1.000 or 1,000 → check if last group has 3 digits (thousands sep)
            dotCount == 1 && raw.substringAfter(".").length == 3 -> raw.replace(".", "")
            commaCount == 1 && raw.substringAfter(",").length == 3 -> raw.replace(",", "")
            // 1.5 or 1,5 → decimal separator
            commaCount == 1 -> raw.replace(",", ".")
            else -> raw
        }
    }

    private fun extractDate(text: String): String? {
        for (pattern in datePatterns) {
            val match = pattern.find(text) ?: continue
            return match.groupValues[1]
        }
        return null
    }

    private fun extractMerchant(text: String): String? {
        val lines = text.lines()
            .map { it.trim() }
            .filter { it.length in 3..60 }
            .filter { !it.matches(Regex("""^[\d\s.,/$€£₫%*-]+$""")) }

        return lines.firstOrNull()
    }
}
