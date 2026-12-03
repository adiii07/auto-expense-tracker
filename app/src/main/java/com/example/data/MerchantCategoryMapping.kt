package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "merchant_mappings")
data class MerchantCategoryMapping(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val merchantKeyword: String, // Normalized lowercase keyword, e.g. "swiggy", "chai point", "netflix"
    val assignedCategoryName: String,
    val createdAt: Long = System.currentTimeMillis()
)
