package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AppDatabase
import com.example.data.ExpenseRepository
import com.example.receiver.UncategorizedNotificationManager
import com.example.ui.dialogs.AddCategoryDialog
import com.example.ui.dialogs.CategorizeMerchantDialog
import com.example.ui.dialogs.EditTransactionDialog
import com.example.ui.screens.CategoriesScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.SmsSyncScreen
import com.example.ui.screens.TransactionsScreen
import com.example.ui.theme.ExpenseTrackerTheme
import com.example.viewmodel.ExpenseViewModel
import com.example.viewmodel.ExpenseViewModelFactory

class MainActivity : ComponentActivity() {

    private val viewModel: ExpenseViewModel by viewModels {
        val database = AppDatabase.getDatabase(this)
        val repository = ExpenseRepository(
            database.transactionDao(),
            database.categoryDao(),
            database.merchantMappingDao()
        )
        ExpenseViewModelFactory(repository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Handle notification click intent if launched from notification
        handleNotificationIntent(intent)

        setContent {
            ExpenseTrackerTheme {
                MainApp(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleNotificationIntent(intent)
    }

    private fun handleNotificationIntent(intent: Intent?) {
        val txId = intent?.getLongExtra(UncategorizedNotificationManager.EXTRA_TRANSACTION_ID, -1L) ?: -1L
        if (txId != -1L) {
            viewModel.checkAndOpenTransactionFromNotification(txId)
        }
    }
}

@Composable
fun MainApp(viewModel: ExpenseViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val transactions by viewModel.filteredTransactions.collectAsStateWithLifecycle()
    val allTransactions by viewModel.allTransactions.collectAsStateWithLifecycle()
    val uncategorizedTransactions by viewModel.uncategorizedTransactions.collectAsStateWithLifecycle()
    val categories by viewModel.allCategories.collectAsStateWithLifecycle()
    val mappings by viewModel.allMappings.collectAsStateWithLifecycle()

    val context = LocalContext.current

    BackHandler(enabled = uiState.canGoBack) {
        viewModel.navigateBack()
    }

    Scaffold(
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = uiState.selectedTab == 0,
                    onClick = { viewModel.setSelectedTab(0) },
                    icon = { Icon(Icons.Default.Dashboard, contentDescription = "Dashboard") },
                    label = { Text("Dashboard") }
                )
                NavigationBarItem(
                    selected = uiState.selectedTab == 1,
                    onClick = { viewModel.setSelectedTab(1) },
                    icon = { Icon(Icons.Default.ReceiptLong, contentDescription = "Records") },
                    label = { Text("Records") }
                )
                NavigationBarItem(
                    selected = uiState.selectedTab == 2,
                    onClick = { viewModel.setSelectedTab(2) },
                    icon = { Icon(Icons.Default.Category, contentDescription = "Categories") },
                    label = { Text("Categories") }
                )
                NavigationBarItem(
                    selected = uiState.selectedTab == 3,
                    onClick = { viewModel.setSelectedTab(3) },
                    icon = { Icon(Icons.Default.Sms, contentDescription = "SMS Sync") },
                    label = { Text("SMS Sync") }
                )
            }
        },
        modifier = Modifier.fillMaxSize()
    ) { innerPadding ->
        when (uiState.selectedTab) {
            0 -> DashboardScreen(
                transactions = allTransactions,
                categories = categories,
                uncategorizedTransactions = uncategorizedTransactions,
                onTransactionClick = { viewModel.openEditTransactionDialog(it) },
                onCategorizeClick = { viewModel.openCategorizeDialog(it) },
                onDeleteTransaction = { viewModel.deleteTransaction(it) },
                onCategoryClick = { catName ->
                    viewModel.setCategoryFilter(catName)
                    viewModel.setSelectedTab(1)
                },
                onNavigateToTransactions = { viewModel.setSelectedTab(1) },
                onNavigateToSync = { viewModel.setSelectedTab(3) },
                modifier = Modifier.padding(innerPadding)
            )

            1 -> TransactionsScreen(
                transactions = transactions,
                categories = categories,
                searchQuery = uiState.searchQuery,
                selectedCategoryFilter = uiState.selectedCategoryFilter,
                selectedPaymentMethodFilter = uiState.selectedPaymentMethodFilter,
                selectedTypeFilter = uiState.selectedTypeFilter,
                onSearchQueryChange = { viewModel.setSearchQuery(it) },
                onCategoryFilterChange = { viewModel.setCategoryFilter(it) },
                onPaymentMethodFilterChange = { viewModel.setPaymentMethodFilter(it) },
                onTypeFilterChange = { viewModel.setTypeFilter(it) },
                onTransactionClick = { viewModel.openEditTransactionDialog(it) },
                onCategorizeClick = { viewModel.openCategorizeDialog(it) },
                onAddTransactionClick = { viewModel.openAddTransactionDialog() },
                modifier = Modifier.padding(innerPadding)
            )

            2 -> CategoriesScreen(
                categories = categories,
                transactions = allTransactions,
                mappings = mappings,
                onAddCategoryClick = { viewModel.openAddCategoryDialog() },
                onEditCategoryClick = { viewModel.openEditCategoryDialog(it) },
                onDeleteMappingClick = { viewModel.deleteMapping(it) },
                modifier = Modifier.padding(innerPadding)
            )

            3 -> SmsSyncScreen(
                isScanning = uiState.isInboxScanning,
                scanCount = uiState.scanMessageCount,
                lastStatusMessage = uiState.lastSimulatedStatus,
                onScanInbox = { viewModel.scanDeviceInbox(context) },
                onSimulateSms = { viewModel.parseAndSimulateSms(it, context) },
                modifier = Modifier.padding(innerPadding)
            )
        }

        // Active Dialogs
        uiState.transactionToEdit?.let { tx ->
            EditTransactionDialog(
                transaction = tx,
                categories = categories,
                onDismiss = { viewModel.closeEditTransactionDialog() },
                onSave = { amount, merchant, category, method, type, notes, rememberRule ->
                    if (rememberRule) {
                        viewModel.categorizeMerchantAndSaveMapping(tx.id, merchant, category)
                    } else {
                        viewModel.updateTransaction(
                            tx.copy(
                                amount = amount,
                                merchantName = merchant,
                                categoryName = category,
                                paymentMethod = method,
                                transactionType = type,
                                notes = notes
                            )
                        )
                    }
                    viewModel.closeEditTransactionDialog()
                },
                onDelete = { viewModel.deleteTransaction(tx) }
            )
        }

        if (uiState.isAddTransactionDialogOpen) {
            EditTransactionDialog(
                transaction = null,
                categories = categories,
                onDismiss = { viewModel.closeAddTransactionDialog() },
                onSave = { amount, merchant, category, method, type, notes, rememberRule ->
                    viewModel.addTransaction(amount, merchant, category, method, type, notes)
                    if (rememberRule && merchant.isNotBlank()) {
                        viewModel.saveMerchantMapping(merchant, category)
                    }
                    viewModel.closeAddTransactionDialog()
                }
            )
        }

        uiState.transactionToCategorize?.let { tx ->
            CategorizeMerchantDialog(
                transaction = tx,
                categories = categories,
                onDismiss = { viewModel.closeCategorizeDialog() },
                onSaveCategory = { merchantName, categoryName ->
                    viewModel.categorizeMerchantAndSaveMapping(tx.id, merchantName, categoryName)
                },
                onDeleteTransaction = {
                    viewModel.deleteTransaction(it)
                    viewModel.closeCategorizeDialog()
                }
            )
        }

        uiState.categoryToEdit?.let { cat ->
            AddCategoryDialog(
                category = cat,
                onDismiss = { viewModel.closeEditCategoryDialog() },
                onSave = { name, iconName, colorHex, budget ->
                    viewModel.updateCategory(
                        cat.copy(
                            name = name,
                            iconName = iconName,
                            colorHex = colorHex,
                            monthlyBudget = budget
                        )
                    )
                },
                onDelete = { viewModel.deleteCategory(cat) }
            )
        }

        if (uiState.isAddCategoryDialogOpen) {
            AddCategoryDialog(
                category = null,
                onDismiss = { viewModel.closeAddCategoryDialog() },
                onSave = { name, iconName, colorHex, budget ->
                    viewModel.addCategory(name, iconName, colorHex, budget)
                }
            )
        }
    }
}
