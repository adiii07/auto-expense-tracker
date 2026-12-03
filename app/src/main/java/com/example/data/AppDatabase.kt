package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [ExpenseTransaction::class, Category::class, MerchantCategoryMapping::class],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun transactionDao(): TransactionDao
    abstract fun categoryDao(): CategoryDao
    abstract fun merchantMappingDao(): MerchantMappingDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "expense_tracker_database"
                )
                .fallbackToDestructiveMigration()
                .addCallback(DatabaseCallback(context.applicationContext))
                .build()
                INSTANCE = instance
                instance
            }
        }

        private class DatabaseCallback(
            private val context: Context
        ) : RoomDatabase.Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                populateAsync()
            }

            override fun onDestructiveMigration(db: SupportSQLiteDatabase) {
                super.onDestructiveMigration(db)
                populateAsync()
            }

            private fun populateAsync() {
                INSTANCE?.let { database ->
                    CoroutineScope(Dispatchers.IO).launch {
                        populateDatabase(database.categoryDao(), database.merchantMappingDao())
                    }
                }
            }

            suspend fun populateDatabase(categoryDao: CategoryDao, mappingDao: MerchantMappingDao) {
                if (categoryDao.getCategoryCount() == 0) {
                    val defaultCategories = listOf(
                        Category(name = "Food & Dining", iconName = "fastfood", colorHex = "#EF4444", monthlyBudget = 10000.0, isDefault = true),
                        Category(name = "Shopping", iconName = "shopping_bag", colorHex = "#3B82F6", monthlyBudget = 15000.0, isDefault = true),
                        Category(name = "Subscriptions", iconName = "subscriptions", colorHex = "#8B5CF6", monthlyBudget = 3000.0, isDefault = true),
                        Category(name = "Bills & Utilities", iconName = "receipt_long", colorHex = "#F59E0B", monthlyBudget = 8000.0, isDefault = true),
                        Category(name = "Transport", iconName = "directions_car", colorHex = "#10B981", monthlyBudget = 5000.0, isDefault = true),
                        Category(name = "Entertainment", iconName = "movie", colorHex = "#EC4899", monthlyBudget = 4000.0, isDefault = true),
                        Category(name = "Groceries", iconName = "shopping_cart", colorHex = "#14B8A6", monthlyBudget = 8000.0, isDefault = true),
                        Category(name = "Health & Medical", iconName = "medical_services", colorHex = "#6366F1", monthlyBudget = 5000.0, isDefault = true),
                        Category(name = "Salary & Income", iconName = "attach_money", colorHex = "#22C55E", monthlyBudget = 0.0, isDefault = true),
                        Category(name = "Uncategorized", iconName = "help_outline", colorHex = "#6B7280", monthlyBudget = 0.0, isDefault = true)
                    )
                    categoryDao.insertCategories(defaultCategories)

                    // Seed standard default Indian merchant rules
                    val defaultMappings = listOf(
                        MerchantCategoryMapping(merchantKeyword = "swiggy", assignedCategoryName = "Food & Dining"),
                        MerchantCategoryMapping(merchantKeyword = "zomato", assignedCategoryName = "Food & Dining"),
                        MerchantCategoryMapping(merchantKeyword = "dominos", assignedCategoryName = "Food & Dining"),
                        MerchantCategoryMapping(merchantKeyword = "mcdonalds", assignedCategoryName = "Food & Dining"),
                        MerchantCategoryMapping(merchantKeyword = "starbucks", assignedCategoryName = "Food & Dining"),
                        MerchantCategoryMapping(merchantKeyword = "amazon", assignedCategoryName = "Shopping"),
                        MerchantCategoryMapping(merchantKeyword = "flipkart", assignedCategoryName = "Shopping"),
                        MerchantCategoryMapping(merchantKeyword = "myntra", assignedCategoryName = "Shopping"),
                        MerchantCategoryMapping(merchantKeyword = "ajio", assignedCategoryName = "Shopping"),
                        MerchantCategoryMapping(merchantKeyword = "netflix", assignedCategoryName = "Subscriptions"),
                        MerchantCategoryMapping(merchantKeyword = "spotify", assignedCategoryName = "Subscriptions"),
                        MerchantCategoryMapping(merchantKeyword = "youtube", assignedCategoryName = "Subscriptions"),
                        MerchantCategoryMapping(merchantKeyword = "prime", assignedCategoryName = "Subscriptions"),
                        MerchantCategoryMapping(merchantKeyword = "apple", assignedCategoryName = "Subscriptions"),
                        MerchantCategoryMapping(merchantKeyword = "uber", assignedCategoryName = "Transport"),
                        MerchantCategoryMapping(merchantKeyword = "ola", assignedCategoryName = "Transport"),
                        MerchantCategoryMapping(merchantKeyword = "rapido", assignedCategoryName = "Transport"),
                        MerchantCategoryMapping(merchantKeyword = "airtel", assignedCategoryName = "Bills & Utilities"),
                        MerchantCategoryMapping(merchantKeyword = "jio", assignedCategoryName = "Bills & Utilities"),
                        MerchantCategoryMapping(merchantKeyword = "bescom", assignedCategoryName = "Bills & Utilities"),
                        MerchantCategoryMapping(merchantKeyword = "blinkit", assignedCategoryName = "Groceries"),
                        MerchantCategoryMapping(merchantKeyword = "zepto", assignedCategoryName = "Groceries"),
                        MerchantCategoryMapping(merchantKeyword = "bigbasket", assignedCategoryName = "Groceries"),
                        MerchantCategoryMapping(merchantKeyword = "instamart", assignedCategoryName = "Groceries")
                    )
                    defaultMappings.forEach { mappingDao.insertMapping(it) }
                }
            }
        }
    }
}
