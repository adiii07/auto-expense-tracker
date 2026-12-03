package com.example.data

import android.content.Context
import android.content.SharedPreferences

data class BankOption(
    val id: String,
    val displayName: String,
    val senderPrefix: String, // e.g. "SBIBNK"
    val keywords: List<String>
)

object BankFilterManager {
    private const val PREFS_NAME = "bank_filter_prefs"
    private const val KEY_FILTER_ENABLED = "bank_filter_enabled"
    private const val KEY_SELECTED_BANKS = "selected_banks"
    private const val KEY_CUSTOM_BANKS = "custom_banks"

    val DEFAULT_BANKS = listOf(
        BankOption("SBI", "State Bank of India (SBI)", "SBIBNK", listOf("SBI", "SBIBNK", "STATE BANK")),
        BankOption("AXIS", "Axis Bank", "AXISBK", listOf("AXIS", "AXISBK")),
        BankOption("HDFC", "HDFC Bank", "HDFCBK", listOf("HDFC", "HDFCBK")),
        BankOption("ICICI", "ICICI Bank", "ICICIB", listOf("ICICI", "ICICIB")),
        BankOption("KOTAK", "Kotak Mahindra Bank", "KOTAKB", listOf("KOTAK", "KOTAKB")),
        BankOption("PNB", "Punjab National Bank", "PNBSMS", listOf("PNB", "PNBSMS")),
        BankOption("BOB", "Bank of Baroda", "BOBTXN", listOf("BOB", "BOBTXN")),
        BankOption("YES", "Yes Bank", "YESBNK", listOf("YES", "YESBNK")),
        BankOption("INDUS", "IndusInd Bank", "INDUSB", listOf("INDUS", "INDUSB")),
        BankOption("IDFC", "IDFC FIRST Bank", "IDFCFB", listOf("IDFC", "IDFCFB")),
        BankOption("CANARA", "Canara Bank", "CANBNK", listOf("CANARA", "CANBNK")),
        BankOption("UNION", "Union Bank of India", "UNIONB", listOf("UNION", "UNIONB")),
        BankOption("FEDERAL", "Federal Bank", "FEDBNK", listOf("FEDERAL", "FEDBNK"))
    )

    private fun getPrefs(context: Context): SharedPreferences {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    fun isFilterEnabled(context: Context): Boolean {
        return getPrefs(context).getBoolean(KEY_FILTER_ENABLED, true)
    }

    fun setFilterEnabled(context: Context, enabled: Boolean) {
        getPrefs(context).edit().putBoolean(KEY_FILTER_ENABLED, enabled).apply()
    }

    fun getSelectedBankIds(context: Context): Set<String> {
        val defaultSet = DEFAULT_BANKS.map { it.id }.toSet()
        return getPrefs(context).getStringSet(KEY_SELECTED_BANKS, defaultSet) ?: defaultSet
    }

    fun setSelectedBankIds(context: Context, bankIds: Set<String>) {
        getPrefs(context).edit().putStringSet(KEY_SELECTED_BANKS, bankIds).apply()
    }

    fun getCustomBankKeywords(context: Context): List<String> {
        val str = getPrefs(context).getString(KEY_CUSTOM_BANKS, "") ?: ""
        return str.split(",").map { it.trim() }.filter { it.isNotBlank() }
    }

    fun setCustomBankKeywords(context: Context, keywords: List<String>) {
        getPrefs(context).edit().putString(KEY_CUSTOM_BANKS, keywords.joinToString(",")).apply()
    }

    fun isSenderOrSmsAllowed(context: Context, sender: String?, smsBody: String): Boolean {
        if (!isFilterEnabled(context)) {
            return true
        }

        val selectedIds = getSelectedBankIds(context)
        val activeKeywords = mutableSetOf<String>()

        DEFAULT_BANKS.filter { it.id in selectedIds }.forEach { bank ->
            activeKeywords.addAll(bank.keywords)
        }
        activeKeywords.addAll(getCustomBankKeywords(context))

        val senderUpper = (sender ?: "").uppercase()
        val bodyUpper = smsBody.uppercase()

        // 1. Check sender code (e.g. JX-SBIBNK-S, AX-AXISBK-S, VM-HDFCBK-S)
        if (senderUpper.isNotBlank()) {
            val matchesSender = activeKeywords.any { kw -> senderUpper.contains(kw) }
            if (matchesSender) return true
        }

        // 2. Fallback check: SMS body text contains selected bank keyword
        return activeKeywords.any { kw -> bodyUpper.contains(kw) }
    }
}
