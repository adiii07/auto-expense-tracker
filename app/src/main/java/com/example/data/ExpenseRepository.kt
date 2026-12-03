package com.example.data

import android.content.Context
import com.example.parser.SmsParser
import com.example.receiver.UncategorizedNotificationManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

class ExpenseRepository(
    private val transactionDao: TransactionDao,
    private val categoryDao: CategoryDao,
    private val merchantMappingDao: MerchantMappingDao
) {

    val allTransactions: Flow<List<ExpenseTransaction>> = transactionDao.getAllTransactions()
    val uncategorizedTransactions: Flow<List<ExpenseTransaction>> = transactionDao.getUncategorizedTransactions()
    val allCategories: Flow<List<Category>> = categoryDao.getAllCategories()
    val allMappings: Flow<List<MerchantCategoryMapping>> = merchantMappingDao.getAllMappings()

    suspend fun insertTransaction(transaction: ExpenseTransaction): Long = withContext(Dispatchers.IO) {
        transactionDao.insertTransaction(transaction)
    }

    suspend fun updateTransaction(transaction: ExpenseTransaction) = withContext(Dispatchers.IO) {
        transactionDao.updateTransaction(transaction)
    }

    suspend fun deleteTransaction(transaction: ExpenseTransaction) = withContext(Dispatchers.IO) {
        transactionDao.deleteTransaction(transaction)
    }

    suspend fun addCategory(category: Category): Long = withContext(Dispatchers.IO) {
        categoryDao.insertCategory(category)
    }

    suspend fun updateCategory(category: Category) = withContext(Dispatchers.IO) {
        categoryDao.updateCategory(category)
    }

    suspend fun deleteCategory(category: Category) = withContext(Dispatchers.IO) {
        categoryDao.deleteCategory(category)
    }

    suspend fun deleteMapping(mapping: MerchantCategoryMapping) = withContext(Dispatchers.IO) {
        merchantMappingDao.deleteMapping(mapping)
    }

    suspend fun categorizeMerchantAndSaveMapping(
        transactionId: Long?,
        merchantName: String,
        categoryName: String
    ) = withContext(Dispatchers.IO) {
        val keyword = merchantName.lowercase().trim()
        if (keyword.isNotBlank()) {
            val existingMapping = merchantMappingDao.getExactMappingForKeyword(keyword)
            if (existingMapping == null) {
                merchantMappingDao.insertMapping(
                    MerchantCategoryMapping(
                        merchantKeyword = keyword,
                        assignedCategoryName = categoryName
                    )
                )
            }

            // Batch update all past & future transactions with this merchant
            transactionDao.updateCategoryForMerchant(keyword, categoryName)
        }

        if (transactionId != null) {
            val tx = transactionDao.getTransactionById(transactionId)
            if (tx != null) {
                transactionDao.updateTransaction(
                    tx.copy(
                        categoryName = categoryName,
                        isCategorizedByRule = true
                    )
                )
            }
        }
    }

    suspend fun processAndStoreSms(
        smsBody: String,
        context: Context,
        timestamp: Long = System.currentTimeMillis(),
        sender: String? = null
    ): ExpenseTransaction? = withContext(Dispatchers.IO) {
        // 1. Bank sender filtering check
        if (!BankFilterManager.isSenderOrSmsAllowed(context, sender, smsBody)) {
            return@withContext null
        }

        val currentMappingsList = merchantMappingDao.getAllMappings().first()
        val mappingMap = currentMappingsList.associate { it.merchantKeyword to it.assignedCategoryName }

        val parsed = SmsParser.parse(smsBody, mappingMap) ?: return@withContext null

        val transaction = ExpenseTransaction(
            amount = parsed.amount,
            merchantName = parsed.merchantName,
            categoryName = parsed.suggestedCategory,
            paymentMethod = parsed.paymentMethod,
            transactionType = parsed.transactionType,
            accountNumber = parsed.accountNumber,
            bankName = parsed.bankName,
            timestamp = timestamp,
            rawSmsBody = parsed.rawText,
            isAutoParsed = true,
            isCategorizedByRule = parsed.isCategorized
        )

        val id = transactionDao.insertTransaction(transaction)
        val savedTx = transaction.copy(id = id)

        if (!parsed.isCategorized || parsed.suggestedCategory == "Uncategorized") {
            UncategorizedNotificationManager.showUncategorizedNotification(context, savedTx)
        }

        return@withContext savedTx
    }
}
