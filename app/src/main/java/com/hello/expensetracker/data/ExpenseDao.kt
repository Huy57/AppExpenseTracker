package com.hello.expensetracker.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ExpenseDao {
    @Insert
    suspend fun insert(expense: Expense): Long

    @Update
    suspend fun update(expense: Expense)

    @Query("DELETE FROM expenses WHERE id = :id")
    suspend fun deleteById(id: Long): Int

    @Query("SELECT * FROM expenses ORDER BY date DESC, id DESC")
    fun getAllExpensesFlow(): Flow<List<Expense>>

    @Query("SELECT COALESCE(SUM(amount), 0) FROM expenses")
    fun getTotalAmount(): Flow<Double>

    @Query("SELECT category, COALESCE(SUM(amount), 0) as total FROM expenses GROUP BY category")
    fun getGlobalCategorySummary(): Flow<List<CategorySummary>>

    @Query("SELECT COUNT(*) FROM expenses")
    fun getTotalCount(): Flow<Int>

    @Query("SELECT date, COALESCE(SUM(amount), 0) as total FROM expenses GROUP BY date ORDER BY date DESC LIMIT 30")
    fun getDailyStats(): Flow<List<DailyStat>>

    @Query("SELECT substr(date, 1, 7) as month, COALESCE(SUM(amount), 0) as total FROM expenses GROUP BY substr(date, 1, 7) ORDER BY month DESC LIMIT 12")
    fun getMonthlyStats(): Flow<List<MonthlyStat>>

    @Query("SELECT * FROM expenses ORDER BY date DESC")
    suspend fun getAllExpenses(): List<Expense>
}
