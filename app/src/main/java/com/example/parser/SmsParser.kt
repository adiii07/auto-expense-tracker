package com.example.parser

import java.util.regex.Pattern

data class ParsedSmsResult(
    val amount: Double,
    val merchantName: String,
    val paymentMethod: String, // UPI, Card, Subscription, Net Banking, Cash, Other
    val transactionType: String, // Expense, Income
    val accountNumber: String,
    val rawText: String,
    val suggestedCategory: String,
    val isCategorized: Boolean,
    val bankName: String = "Bank"
)

object SmsParser {

    private val AMOUNT_PATTERNS = listOf(
        Pattern.compile("""(?i)(?:rs\.?|inr)\s*([\d,]+(?:\.\d{1,2})?)"""),
        Pattern.compile("""(?i)(?:debited|spent|paid|credited|received)\s+(?:by\s+)?(?:rs\.?|inr)?\s*([\d,]+(?:\.\d{1,2})?)"""),
        Pattern.compile("""(?i)(?:amt|amount)\s+(?:of\s+)?(?:rs\.?|inr)?\s*([\d,]+(?:\.\d{1,2})?)"""),
        Pattern.compile("""(?i)([\d,]+(?:\.\d{1,2})?)\s*(?:debited|credited|spent|paid)""")
    )

    private val MERCHANT_PATTERNS = listOf(
        // UPI Slash Formats (e.g. UPI/P2A/212206133709/SIVA KUMARI VALLABH or UPI/521634/RAHUL SHARMA)
        Pattern.compile("""(?i)UPI/(?:P2A|P2P|DR|CR|[A-Za-z0-9]+)?/?(?:\d+/)?([A-Za-z0-9\s\.\_\-]+?)(?:\s*\n|\s+ref|\s+not\s+you|\s+sms|\s+bal|\s+a/c|\.|\,|$|\-)"""),
        // Transfer from / Transferred from / Received from (Person or Source)
        Pattern.compile("""(?i)(?:transfer\s+from|transferred\s+from|received\s+from|remittance\s+from)\s+([A-Za-z0-9\s\&\.\-\_\@]{2,40}?)(?:\s+ref|\s+ref\s+no|\s+vpa|\s+bal|\s+a/c|\s+via|\s+on|\s*\-sbi|\s*\-axis|\s*\_|\.|\,|$|\n)"""),
        // Paid to / Transfer to / Sent to / Debited for transfer to
        Pattern.compile("""(?i)(?:paid\s+to|transfer\s+to|transferred\s+to|sent\s+to|debited\s+for\s+transfer\s+to|payment\s+to|credit\s+to|remittance\s+to)\s+([A-Za-z0-9\s\&\.\-\_\@]{2,40}?)(?:\s+via|\s+ref|\s+ref\s+no|\s+vpa|\s+bal|\s+a/c|\.|\,|$|\n)"""),
        // Credited by / Credited from
        Pattern.compile("""(?i)(?:credited\s+by|credited\s+from)\s+([A-Za-z0-9\s\&\.\-\_\@]{2,40}?)(?:\s+ref|\s+ref\s+no|\s+vpa|\s+bal|\s+a/c|\s+via|\s+on|\s*\-sbi|\s*\-axis|\s*\_|\.|\,|$|\n)"""),
        // At / To / Info / For
        Pattern.compile("""(?i)(?:at|to|info)\s+([A-Za-z0-9\s\&\.\-\_\@]{2,40}?)(?:\s+on|\s+via|\s+ref|\s+vpa|\s+bal|\s+a/c|\.|\,|$|\n)"""),
        Pattern.compile("""(?i)vpa\s+([A-Za-z0-9\.\-\@\_]{3,35})"""),
        Pattern.compile("""(?i)for\s+([A-Za-z0-9\s\&\.\-\_]{2,35}?)(?:\s+auto-debit|\s+subscr|\s+ref|\.|\,|$)""")
    )

    private val ACCOUNT_PATTERN = Pattern.compile("""(?i)(?:a/c|ac|account|card)\s*(?:no\.?|ending)?\s*[\*xX]*(\d{3,4})""")

    fun parse(smsBody: String, customMappings: Map<String, String> = emptyMap()): ParsedSmsResult? {
        val lowerText = smsBody.lowercase()

        // Filter out non-financial SMS
        if (!isFinancialSms(lowerText)) {
            return null
        }

        // 1. Extract Amount
        var amount = 0.0
        for (pattern in AMOUNT_PATTERNS) {
            val matcher = pattern.matcher(smsBody)
            if (matcher.find()) {
                val amtStr = matcher.group(1)?.replace(",", "") ?: ""
                val parsedAmt = amtStr.toDoubleOrNull()
                if (parsedAmt != null && parsedAmt > 0) {
                    amount = parsedAmt
                    break
                }
            }
        }

        if (amount <= 0.0) {
            return null // Ignore if no valid amount found
        }

        // 2. Transaction Type
        val isDebit = lowerText.contains("debited") || lowerText.contains("spent") || lowerText.contains("paid") || lowerText.contains("auto-debit") || lowerText.contains("sent")
        val isCredit = lowerText.contains("credited") || lowerText.contains("received") || lowerText.contains("refund") || lowerText.contains("salary") || lowerText.contains("transfer from") || lowerText.contains("transferred from")

        val transactionType = when {
            isCredit && !isDebit -> "Income"
            isDebit -> "Expense"
            isCredit -> "Income"
            else -> "Expense"
        }

        // 3. Payment Method
        val paymentMethod = when {
            lowerText.contains("auto-debit") || lowerText.contains("autodebit") || lowerText.contains("subscription") || lowerText.contains("mandate") || lowerText.contains("e-mandate") || lowerText.contains("recurring") -> "Subscription"
            lowerText.contains("upi") || lowerText.contains("vpa") || lowerText.contains("gpay") || lowerText.contains("phonepe") || lowerText.contains("paytm") || lowerText.contains("bhim") || lowerText.contains("p2a") || lowerText.contains("p2p") -> "UPI"
            lowerText.contains("card") || lowerText.contains("credit card") || lowerText.contains("debit card") || lowerText.contains("pos") || lowerText.contains("spent on card") -> "Card"
            lowerText.contains("netbanking") || lowerText.contains("neft") || lowerText.contains("imps") || lowerText.contains("rtgs") -> "Net Banking"
            else -> "UPI"
        }

        // 4. Merchant Name & Person Name Extraction
        var merchantName = ""

        // Direct check for UPI Slash format e.g. "UPI/P2A/212206133709/SIVA KUMARI VALLABH"
        if (smsBody.contains("UPI/", ignoreCase = true) || smsBody.contains("upi/", ignoreCase = true)) {
            val extractedUpiName = extractUpiSlashName(smsBody)
            if (extractedUpiName.isNotBlank()) {
                merchantName = extractedUpiName
            }
        }

        if (merchantName.isBlank()) {
            for (pattern in MERCHANT_PATTERNS) {
                val matcher = pattern.matcher(smsBody)
                if (matcher.find()) {
                    val candidate = matcher.group(1)?.trim() ?: ""
                    if (candidate.isNotBlank() && candidate.lowercase() !in listOf("rs", "inr", "upi", "your", "ref", "bank", "bal", "balance")) {
                        val sanitized = sanitizeMerchantName(candidate)
                        if (sanitized.isNotBlank()) {
                            merchantName = sanitized
                            break
                        }
                    }
                }
            }
        }

        if (merchantName.isBlank()) {
            merchantName = when {
                lowerText.contains("swiggy") -> "Swiggy"
                lowerText.contains("zomato") -> "Zomato"
                lowerText.contains("netflix") -> "Netflix"
                lowerText.contains("spotify") -> "Spotify"
                lowerText.contains("amazon") -> "Amazon"
                lowerText.contains("flipkart") -> "Flipkart"
                lowerText.contains("uber") -> "Uber"
                lowerText.contains("ola") -> "Ola"
                Regex("""\bcred\b""").containsMatchIn(lowerText) -> "CRED"
                lowerText.contains("airtel") -> "Airtel"
                lowerText.contains("jio") -> "Jio"
                paymentMethod == "Subscription" -> "Subscription Service"
                paymentMethod == "UPI" -> "UPI Payee"
                paymentMethod == "Card" -> "Card Merchant"
                paymentMethod == "Net Banking" -> "Bank Payee"
                else -> "Merchant"
            }
        }

        // 5. Account number
        var accountNumber = ""
        val accMatcher = ACCOUNT_PATTERN.matcher(smsBody)
        if (accMatcher.find()) {
            accountNumber = "A/c **${accMatcher.group(1)}"
        }

        // 6. Category Resolution
        var category = "Uncategorized"
        var isCategorized = false

        val lowerMerchant = merchantName.lowercase()

        // First check learned/custom mappings
        for ((keyword, mappedCat) in customMappings) {
            if (lowerMerchant.contains(keyword.lowercase()) || lowerText.contains(keyword.lowercase())) {
                category = mappedCat
                isCategorized = true
                break
            }
        }

        // If not categorized by custom mappings, use default heuristics
        if (!isCategorized) {
            val (defaultCat, isMatched) = matchDefaultCategory(lowerText, lowerMerchant, paymentMethod, transactionType)
            category = defaultCat
            isCategorized = isMatched
        }

        // Extract Bank Name
        val detectedBank = extractBankName(smsBody)

        return ParsedSmsResult(
            amount = amount,
            merchantName = merchantName,
            paymentMethod = paymentMethod,
            transactionType = transactionType,
            accountNumber = accountNumber,
            rawText = smsBody,
            suggestedCategory = category,
            isCategorized = isCategorized,
            bankName = detectedBank
        )
    }

    fun extractBankName(smsBody: String, sender: String? = null): String {
        val upperSender = sender?.uppercase() ?: ""
        val lowerText = smsBody.lowercase()

        return when {
            upperSender.contains("SBI") || lowerText.contains("sbi") || lowerText.contains("state bank") -> "SBI"
            upperSender.contains("AXIS") || lowerText.contains("axis bank") || lowerText.contains("axis") -> "Axis Bank"
            upperSender.contains("HDFC") || lowerText.contains("hdfc bank") || lowerText.contains("hdfc") -> "HDFC Bank"
            upperSender.contains("ICICI") || lowerText.contains("icici bank") || lowerText.contains("icici") -> "ICICI Bank"
            upperSender.contains("KOTAK") || lowerText.contains("kotak bank") || lowerText.contains("kotak") -> "Kotak Bank"
            upperSender.contains("PNB") || lowerText.contains("punjab national") || lowerText.contains("pnb") -> "PNB"
            upperSender.contains("BOB") || lowerText.contains("bank of baroda") || lowerText.contains("bob") -> "Bank of Baroda"
            upperSender.contains("IDFC") || lowerText.contains("idfc") -> "IDFC FIRST Bank"
            upperSender.contains("CANARA") || lowerText.contains("canara bank") || lowerText.contains("canara") -> "Canara Bank"
            upperSender.contains("YES") || lowerText.contains("yes bank") -> "Yes Bank"
            upperSender.contains("INDUS") || lowerText.contains("indusind") -> "IndusInd Bank"
            upperSender.contains("UNION") || lowerText.contains("union bank") -> "Union Bank"
            upperSender.contains("FED") || lowerText.contains("federal bank") -> "Federal Bank"
            upperSender.contains("PAYTM") || lowerText.contains("paytm bank") -> "Paytm Payments Bank"
            else -> "Bank"
        }
    }

    private fun isFinancialSms(text: String): Boolean {
        val keywords = listOf(
            "debited", "credited", "spent", "paid", "transferred", "auto-debit",
            "autodebit", "vpa", "upi", "received", "refund", "a/c", "acct", "card", "inr", "rs."
        )
        return keywords.any { text.contains(it) }
    }

    private fun extractUpiSlashName(smsBody: String): String {
        // e.g. "UPI/P2A/212206133709/SIVA KUMARI VALLABH\nNot you?..."
        val idx = smsBody.indexOf("UPI/", ignoreCase = true)
        if (idx == -1) return ""
        val sub = smsBody.substring(idx)
        val parts = sub.split("/")
        if (parts.size >= 3) {
            // Check parts from end or part 3 onwards
            for (i in 2 until parts.size) {
                val candidatePart = parts[i]
                    .split("\n")[0]
                    .split("Not you", ignoreCase = true)[0]
                    .split("SMS BLOCK", ignoreCase = true)[0]
                    .split("Ref", ignoreCase = true)[0]
                    .split("Bal", ignoreCase = true)[0]
                    .split("A/c", ignoreCase = true)[0]
                    .trim()

                // If candidate is not purely numeric (like reference number 212206133709)
                if (candidatePart.isNotBlank() && !candidatePart.all { it.isDigit() }) {
                    val sanitized = sanitizeMerchantName(candidatePart)
                    if (sanitized.isNotBlank()) return sanitized
                }
            }
        }
        return ""
    }

    private fun sanitizeMerchantName(raw: String): String {
        var clean = raw
            .replace(Regex("""(?i)@\w+"""), "") // Remove @paytm, @okaxis etc.
            .replace(Regex("""(?i)\b(?:ref\s+no|ref|val|value|on|via|bal|avl|auth|code|\d{6,})\b.*"""), "")
            .replace(Regex("""(?i)\b(?:not\s+you|sms\s+block|cust\s+id|axis\s+bank|sbi|hdfc|icici|kotak)\b.*"""), "")
            .replace(Regex("""(?i)^(?:vpa|user|a/c holder|mr\.|mrs\.|ms\.)\s+"""), "")
            .replace(Regex("""[^A-Za-z0-9\s\.]"""), " ")
            .trim()

        if (clean.contains(".") && !clean.contains(" ")) {
            clean = clean.replace(".", " ")
        } else {
            clean = clean.replace(".", "")
        }

        val words = clean.split(Regex("""\s+""")).filter { word ->
            word.isNotBlank() && word.lowercase() !in listOf(
                "rs", "inr", "upi", "your", "ref", "bank", "bal", "balance",
                "account", "card", "paid", "sent", "to", "at", "for", "via", "the",
                "no", "dear", "user", "transfer", "credited", "debited"
            ) && !word.all { it.isDigit() }
        }

        if (words.isEmpty()) return ""

        return words.take(4).joinToString(" ") { word ->
            word.lowercase().replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
        }
    }

    private fun matchDefaultCategory(
        text: String,
        merchant: String,
        paymentMethod: String,
        type: String
    ): Pair<String, Boolean> {
        if (type == "Income") {
            return Pair("Salary & Income", true)
        }

        return when {
            merchant.contains("swiggy") || merchant.contains("zomato") || merchant.contains("dominos") || merchant.contains("mcdonald") || merchant.contains("starbucks") || text.contains("restaurant") || text.contains("cafe") || text.contains("dining") -> Pair("Food & Dining", true)
            merchant.contains("amazon") || merchant.contains("flipkart") || merchant.contains("myntra") || merchant.contains("ajio") || merchant.contains("zara") -> Pair("Shopping", true)
            merchant.contains("netflix") || merchant.contains("spotify") || merchant.contains("youtube") || merchant.contains("prime") || merchant.contains("apple") || paymentMethod == "Subscription" -> Pair("Subscriptions", true)
            merchant.contains("airtel") || merchant.contains("jio") || merchant.contains("bescom") || merchant.contains("electricity") || merchant.contains("water bill") || text.contains("bill payment") -> Pair("Bills & Utilities", true)
            merchant.contains("uber") || merchant.contains("ola") || merchant.contains("rapido") || merchant.contains("metro") || merchant.contains("irctc") || text.contains("fuel") || text.contains("petrol") -> Pair("Transport", true)
            merchant.contains("blinkit") || merchant.contains("zepto") || merchant.contains("bigbasket") || merchant.contains("instamart") || merchant.contains("grofer") || text.contains("supermarket") -> Pair("Groceries", true)
            merchant.contains("pvr") || merchant.contains("inox") || merchant.contains("bookmyshow") || merchant.contains("cinema") -> Pair("Entertainment", true)
            merchant.contains("apollo") || merchant.contains("pharmeasy") || merchant.contains("1mg") || merchant.contains("hospital") || text.contains("pharmacy") -> Pair("Health & Medical", true)
            else -> Pair("Uncategorized", false)
        }
    }
}

