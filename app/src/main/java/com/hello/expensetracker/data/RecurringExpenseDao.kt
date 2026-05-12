package com.hello.expensetracker.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface RecurringExpenseDao {
    @Insert
    suspend fun insert(recurringExpense: RecurringExpense): Long

    @Update
    suspend fun update(recurringExpense: RecurringExpense)

    @Delete
    suspend fun delete(recurringExpense: RecurringExpense)

    @Query("SELECT * FROM recurring_expenses WHERE isActive = 1 ORDER BY nextDate ASC")
    fun getActiveRecurringFlow(): Flow<List<RecurringExpense>>

    @Query("SELECT * FROM recurring_expenses ORDER BY nextDate ASC")
    fun getAllRecurringFlow(): Flow<List<RecurringExpense>>

    @Query("SELECT * FROM recurring_expenses WHERE isActive = 1 AND nextDate <= :today")
    suspend fun getDueExpenses(today: String): List<RecurringExpense>
}
