package com.hello.expensetracker.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.hello.expensetracker.data.AppDatabase
import com.hello.expensetracker.data.Expense
import java.time.LocalDate

class RecurringExpenseWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val db = AppDatabase.getDatabase(applicationContext)
        val recurringDao = db.recurringExpenseDao()
        val expenseDao = db.expenseDao()

        val today = LocalDate.now().toString()
        val dueExpenses = recurringDao.getDueExpenses(today)

        for (recurring in dueExpenses) {
            expenseDao.insert(
                Expense(
                    amount = recurring.amount,
                    category = recurring.category,
                    note = recurring.note,
                    date = today
                )
            )

            val nextDate = calculateNextDate(recurring.nextDate, recurring.frequency)
            recurringDao.update(recurring.copy(nextDate = nextDate))
        }

        return Result.success()
    }

    private fun calculateNextDate(currentDate: String, frequency: String): String {
        val date = LocalDate.parse(currentDate)
        val next = when (frequency) {
            "DAILY" -> date.plusDays(1)
            "WEEKLY" -> date.plusWeeks(1)
            "MONTHLY" -> date.plusMonths(1)
            "YEARLY" -> date.plusYears(1)
            else -> date.plusMonths(1)
        }
        return next.toString()
    }
}
