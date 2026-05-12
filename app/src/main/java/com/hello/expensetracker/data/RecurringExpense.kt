package com.hello.expensetracker.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "recurring_expenses")
data class RecurringExpense(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val amount: Double,
    val category: String,
    val note: String = "",
    val frequency: String, // DAILY, WEEKLY, MONTHLY, YEARLY
    val nextDate: String,  // YYYY-MM-DD
    val isActive: Boolean = true
)
