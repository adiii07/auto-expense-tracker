package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "transactions")
data class ExpenseTransaction(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val amount: Double,
    val merchantName: String,
    val categoryName: String,
    val paymentMethod: String, // UPI, Card, Subscription, Net Banking, Cash, Other
    val transactionType: String, // Expense, Income
    val timestamp: Long = System.currentTimeMillis(),
    val rawSmsBody: String = "",
    val accountNumber: String = "", // e.g., "A/c **4321" or "Card **9876"
    val bankName: String = "Bank",
    val notes: String = "",
    val isAutoParsed: Boolean = true,
    val isCategorizedByRule: Boolean = false
) {
    val displayBankName: String
        get() = if (bankName.isNotBlank() && bankName != "Bank") bankName else com.example.parser.SmsParser.extractBankName(rawSmsBody)
}
