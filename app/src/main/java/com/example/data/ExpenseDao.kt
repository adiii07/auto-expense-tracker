package com.example.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions ORDER BY timestamp DESC")
    fun getAllTransactions(): Flow<List<ExpenseTransaction>>

    @Query("SELECT * FROM transactions WHERE categoryName = 'Uncategorized' ORDER BY timestamp DESC")
    fun getUncategorizedTransactions(): Flow<List<ExpenseTransaction>>

    @Query("SELECT * FROM transactions WHERE id = :id LIMIT 1")
    suspend fun getTransactionById(id: Long): ExpenseTransaction?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(transaction: ExpenseTransaction): Long

    @Update
    suspend fun updateTransaction(transaction: ExpenseTransaction)

    @Delete
    suspend fun deleteTransaction(transaction: ExpenseTransaction)

    @Query("UPDATE transactions SET categoryName = :newCategory WHERE LOWER(merchantName) LIKE '%' || LOWER(:merchantKeyword) || '%'")
    suspend fun updateCategoryForMerchant(merchantKeyword: String, newCategory: String)
}

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories ORDER BY isDefault DESC, name ASC")
    fun getAllCategories(): Flow<List<Category>>

    @Query("SELECT COUNT(*) FROM categories")
    suspend fun getCategoryCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategory(category: Category): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategories(categories: List<Category>)

    @Update
    suspend fun updateCategory(category: Category)

    @Delete
    suspend fun deleteCategory(category: Category)
}

@Dao
interface MerchantMappingDao {
    @Query("SELECT * FROM merchant_mappings ORDER BY createdAt DESC")
    fun getAllMappings(): Flow<List<MerchantCategoryMapping>>

    @Query("SELECT * FROM merchant_mappings WHERE LOWER(:merchantName) LIKE '%' || LOWER(merchantKeyword) || '%' LIMIT 1")
    suspend fun getMappingForMerchant(merchantName: String): MerchantCategoryMapping?

    @Query("SELECT * FROM merchant_mappings WHERE LOWER(merchantKeyword) = LOWER(:keyword) LIMIT 1")
    suspend fun getExactMappingForKeyword(keyword: String): MerchantCategoryMapping?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMapping(mapping: MerchantCategoryMapping): Long

    @Delete
    suspend fun deleteMapping(mapping: MerchantCategoryMapping)
}
