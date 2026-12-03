package com.example.viewmodel

import android.content.Context
import android.net.Uri
import android.provider.Telephony
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.Category
import com.example.data.ExpenseRepository
import com.example.data.ExpenseTransaction
import com.example.data.MerchantCategoryMapping
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ExpenseUiState(
    val selectedTab: Int = 0,
    val canGoBack: Boolean = false,
    val searchQuery: String = "",
    val selectedCategoryFilter: String? = null,
    val selectedPaymentMethodFilter: String? = null,
    val selectedTypeFilter: String? = null,
    val transactionToEdit: ExpenseTransaction? = null,
    val isAddTransactionDialogOpen: Boolean = false,
    val categoryToEdit: Category? = null,
    val isAddCategoryDialogOpen: Boolean = false,
    val transactionToCategorize: ExpenseTransaction? = null,
    val isInboxScanning: Boolean = false,
    val scanMessageCount: Int = 0,
    val lastSimulatedStatus: String? = null
)

class ExpenseViewModel(private val repository: ExpenseRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(ExpenseUiState())
    val uiState: StateFlow<ExpenseUiState> = _uiState.asStateFlow()

    val allTransactions: StateFlow<List<ExpenseTransaction>> = repository.allTransactions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val uncategorizedTransactions: StateFlow<List<ExpenseTransaction>> = repository.uncategorizedTransactions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allCategories: StateFlow<List<Category>> = repository.allCategories
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allMappings: StateFlow<List<MerchantCategoryMapping>> = repository.allMappings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredTransactions: StateFlow<List<ExpenseTransaction>> = combine(
        allTransactions,
        _uiState
    ) { transactions, state ->
        transactions.filter { tx ->
            val matchesQuery = state.searchQuery.isBlank() ||
                    tx.merchantName.contains(state.searchQuery, ignoreCase = true) ||
                    tx.categoryName.contains(state.searchQuery, ignoreCase = true) ||
                    tx.rawSmsBody.contains(state.searchQuery, ignoreCase = true) ||
                    tx.notes.contains(state.searchQuery, ignoreCase = true)

            val matchesCategory = state.selectedCategoryFilter == null || tx.categoryName == state.selectedCategoryFilter
            val matchesPaymentMethod = state.selectedPaymentMethodFilter == null || tx.paymentMethod == state.selectedPaymentMethodFilter
            val matchesType = state.selectedTypeFilter == null || tx.transactionType == state.selectedTypeFilter

            matchesQuery && matchesCategory && matchesPaymentMethod && matchesType
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val tabHistory = mutableListOf(0)

    fun setSelectedTab(tabIndex: Int) {
        if (_uiState.value.selectedTab != tabIndex) {
            tabHistory.remove(tabIndex)
            tabHistory.add(tabIndex)
            _uiState.value = _uiState.value.copy(
                selectedTab = tabIndex,
                canGoBack = tabHistory.size > 1
            )
        }
    }

    fun navigateBack(): Boolean {
        if (tabHistory.size > 1) {
            tabHistory.removeAt(tabHistory.lastIndex)
            val previousTab = tabHistory.last()
            _uiState.value = _uiState.value.copy(
                selectedTab = previousTab,
                canGoBack = tabHistory.size > 1
            )
            return true
        }
        return false
    }

    fun setSearchQuery(query: String) {
        _uiState.value = _uiState.value.copy(searchQuery = query)
    }

    fun setCategoryFilter(categoryName: String?) {
        _uiState.value = _uiState.value.copy(selectedCategoryFilter = categoryName)
    }

    fun setPaymentMethodFilter(method: String?) {
        _uiState.value = _uiState.value.copy(selectedPaymentMethodFilter = method)
    }

    fun setTypeFilter(type: String?) {
        _uiState.value = _uiState.value.copy(selectedTypeFilter = type)
    }

    fun openEditTransactionDialog(transaction: ExpenseTransaction) {
        _uiState.value = _uiState.value.copy(transactionToEdit = transaction)
    }

    fun closeEditTransactionDialog() {
        _uiState.value = _uiState.value.copy(transactionToEdit = null)
    }

    fun openAddTransactionDialog() {
        _uiState.value = _uiState.value.copy(isAddTransactionDialogOpen = true)
    }

    fun closeAddTransactionDialog() {
        _uiState.value = _uiState.value.copy(isAddTransactionDialogOpen = false)
    }

    fun openCategorizeDialog(transaction: ExpenseTransaction) {
        _uiState.value = _uiState.value.copy(transactionToCategorize = transaction)
    }

    fun closeCategorizeDialog() {
        _uiState.value = _uiState.value.copy(transactionToCategorize = null)
    }

    fun openAddCategoryDialog() {
        _uiState.value = _uiState.value.copy(isAddCategoryDialogOpen = true)
    }

    fun closeAddCategoryDialog() {
        _uiState.value = _uiState.value.copy(isAddCategoryDialogOpen = false)
    }

    fun openEditCategoryDialog(category: Category) {
        _uiState.value = _uiState.value.copy(categoryToEdit = category)
    }

    fun closeEditCategoryDialog() {
        _uiState.value = _uiState.value.copy(categoryToEdit = null)
    }

    fun addTransaction(
        amount: Double,
        merchantName: String,
        categoryName: String,
        paymentMethod: String,
        transactionType: String,
        notes: String
    ) {
        viewModelScope.launch {
            repository.insertTransaction(
                ExpenseTransaction(
                    amount = amount,
                    merchantName = merchantName,
                    categoryName = categoryName,
                    paymentMethod = paymentMethod,
                    transactionType = transactionType,
                    notes = notes,
                    isAutoParsed = false,
                    isCategorizedByRule = true
                )
            )
            closeAddTransactionDialog()
        }
    }

    fun updateTransaction(transaction: ExpenseTransaction) {
        viewModelScope.launch {
            repository.updateTransaction(transaction)
            closeEditTransactionDialog()
        }
    }

    fun deleteTransaction(transaction: ExpenseTransaction) {
        viewModelScope.launch {
            repository.deleteTransaction(transaction)
            closeEditTransactionDialog()
        }
    }

    fun categorizeMerchantAndSaveMapping(
        transactionId: Long?,
        merchantName: String,
        categoryName: String
    ) {
        viewModelScope.launch {
            repository.categorizeMerchantAndSaveMapping(transactionId, merchantName, categoryName)
            closeCategorizeDialog()
            _uiState.value = _uiState.value.copy(
                lastSimulatedStatus = "Mapped '$merchantName' -> '$categoryName' & updated all transactions!"
            )
        }
    }

    fun saveMerchantMapping(merchantName: String, categoryName: String) {
        categorizeMerchantAndSaveMapping(null, merchantName, categoryName)
    }

    fun addCategory(name: String, iconName: String, colorHex: String, budget: Double) {
        viewModelScope.launch {
            repository.addCategory(
                Category(
                    name = name,
                    iconName = iconName,
                    colorHex = colorHex,
                    monthlyBudget = budget,
                    isDefault = false
                )
            )
            closeAddCategoryDialog()
        }
    }

    fun updateCategory(category: Category) {
        viewModelScope.launch {
            repository.updateCategory(category)
            closeEditCategoryDialog()
        }
    }

    fun deleteCategory(category: Category) {
        viewModelScope.launch {
            repository.deleteCategory(category)
            closeEditCategoryDialog()
        }
    }

    fun deleteMapping(mapping: MerchantCategoryMapping) {
        viewModelScope.launch {
            repository.deleteMapping(mapping)
        }
    }

    fun parseAndSimulateSms(smsBody: String, context: Context, senderCode: String? = "JX-SBIBNK-S") {
        viewModelScope.launch {
            val result = repository.processAndStoreSms(
                smsBody = smsBody,
                context = context,
                timestamp = System.currentTimeMillis(),
                sender = senderCode
            )
            if (result != null) {
                _uiState.value = _uiState.value.copy(
                    lastSimulatedStatus = "Parsed: ₹${result.amount} at '${result.merchantName}' [${result.paymentMethod}] -> ${result.categoryName}"
                )
            } else {
                _uiState.value = _uiState.value.copy(
                    lastSimulatedStatus = "Ignored: Text did not match active bank sender filters or financial patterns."
                )
            }
        }
    }

    fun scanDeviceInbox(context: Context) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isInboxScanning = true, scanMessageCount = 0)
            var count = 0

            withContext(Dispatchers.IO) {
                try {
                    val cursor = context.contentResolver.query(
                        Uri.parse("content://sms/inbox"),
                        arrayOf("body", "date", "address"),
                        null,
                        null,
                        "date DESC LIMIT 300"
                    )

                    cursor?.use { c ->
                        val bodyIdx = c.getColumnIndex("body")
                        val dateIdx = c.getColumnIndex("date")
                        val addressIdx = c.getColumnIndex("address")

                        while (c.moveToNext()) {
                            val body = if (bodyIdx != -1) c.getString(bodyIdx) else null
                            val date = if (dateIdx != -1) c.getLong(dateIdx) else System.currentTimeMillis()
                            val address = if (addressIdx != -1) c.getString(addressIdx) else null

                            if (!body.isNullOrBlank()) {
                                val tx = repository.processAndStoreSms(
                                    smsBody = body,
                                    context = context,
                                    timestamp = date,
                                    sender = address
                                )
                                if (tx != null) {
                                    count++
                                }
                            }
                        }
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }

            _uiState.value = _uiState.value.copy(
                isInboxScanning = false,
                scanMessageCount = count,
                lastSimulatedStatus = "Inbox scan complete: Imported $count financial transactions using SMS timestamps!"
            )
        }
    }

    fun checkAndOpenTransactionFromNotification(transactionId: Long) {
        viewModelScope.launch {
            allTransactions.value.find { it.id == transactionId }?.let { tx ->
                openCategorizeDialog(tx)
            }
        }
    }
}

class ExpenseViewModelFactory(private val repository: ExpenseRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ExpenseViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return ExpenseViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
