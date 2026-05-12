package com.hello.expensetracker.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "expenses")
data class Expense(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val amount: Double,
    val category: String,
    val note: String = "",
    val date: String,
    val createdAt: Long = System.currentTimeMillis(),
    val receiptImagePath: String? = null
)

data class CategorySummary(
    val category: String,
    val total: Double
)

data class DailyStat(
    val date: String,
    val total: Double
)

data class MonthlyStat(
    val month: String,
    val total: Double
)
