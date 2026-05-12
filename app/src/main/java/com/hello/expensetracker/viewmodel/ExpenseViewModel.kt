package com.hello.expensetracker.viewmodel

import android.app.Activity
import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.android.billingclient.api.ProductDetails
import com.hello.expensetracker.billing.BillingManager
import com.hello.expensetracker.data.AppDatabase
import com.hello.expensetracker.data.Category
import com.hello.expensetracker.data.CategorySummary
import com.hello.expensetracker.data.DailyStat
import com.hello.expensetracker.data.Expense
import com.hello.expensetracker.data.MonthlyStat
import com.hello.expensetracker.data.RecurringExpense
import com.hello.expensetracker.ui.theme.AppTheme
import com.hello.expensetracker.worker.RecurringExpenseWorker
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.concurrent.TimeUnit

class ExpenseViewModel(application: Application) : AndroidViewModel(application) {
    private val db = AppDatabase.getDatabase(application)
    private val dao = db.expenseDao()
    private val categoryDao = db.categoryDao()
    private val recurringDao = db.recurringExpenseDao()
    private val prefs = application.getSharedPreferences("expense_tracker", Context.MODE_PRIVATE)

    private val billingManager = BillingManager(application) { productId ->
        when (productId) {
            "pro_version" -> upgradeToPro()
            "lifetime_vip" -> upgradeToVip()
        }
    }

    // --- State flows ---
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _isPro = MutableStateFlow(prefs.getBoolean("is_pro", false))
    val isPro: StateFlow<Boolean> = _isPro.asStateFlow()

    private val _isVip = MutableStateFlow(prefs.getBoolean("is_vip", false))
    val isVip: StateFlow<Boolean> = _isVip.asStateFlow()

    private val _totalBudget = MutableStateFlow(prefs.getFloat("total_budget", 10000f).toDouble())
    val totalBudget: StateFlow<Double> = _totalBudget.asStateFlow()

    private val _currentTheme = MutableStateFlow(
        AppTheme.valueOf(prefs.getString("app_theme", AppTheme.BLUE.name) ?: AppTheme.BLUE.name)
    )
    val currentTheme: StateFlow<AppTheme> = _currentTheme.asStateFlow()

    private val _isDarkMode = MutableStateFlow(prefs.getBoolean("is_dark_mode", false))
    val isDarkMode: StateFlow<Boolean> = _isDarkMode.asStateFlow()

    private val _showUpgradePrompt = MutableStateFlow(false)
    val showUpgradePrompt: StateFlow<Boolean> = _showUpgradePrompt.asStateFlow()

    private val _dateFilter = MutableStateFlow("all")
    val dateFilter: StateFlow<String> = _dateFilter.asStateFlow()

    val billingProducts = billingManager.products
    val isBillingReady = billingManager.isBillingReady

    // --- Data flows ---
    @OptIn(ExperimentalCoroutinesApi::class)
    val expenses: StateFlow<List<Expense>> = dao.getAllExpensesFlow()
        .combine(_searchQuery) { list, query ->
            if (query.isEmpty()) list
            else list.filter { it.category.contains(query, ignoreCase = true) || it.note.contains(query, ignoreCase = true) }
        }
        .combine(_dateFilter) { list, filter ->
            val today = LocalDate.now()
            val startDate = when (filter) {
                "week" -> today.minusWeeks(1)
                "month" -> today.withDayOfMonth(1)
                "3months" -> today.minusMonths(3)
                "year" -> today.withDayOfYear(1)
                else -> null
            }
            if (startDate == null) list
            else list.filter { LocalDate.parse(it.date) >= startDate }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val totalAmount: StateFlow<Double> = dao.getTotalAmount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val categorySummary: StateFlow<List<CategorySummary>> = dao.getGlobalCategorySummary()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val dailyStats: StateFlow<List<DailyStat>> = dao.getDailyStats()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val totalCount: StateFlow<Int> = dao.getTotalCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val monthlyStats: StateFlow<List<MonthlyStat>> = dao.getMonthlyStats()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val categories: StateFlow<List<Category>> = categoryDao.getAllCategoriesFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recurringExpenses: StateFlow<List<RecurringExpense>> = recurringDao.getAllRecurringFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- App Lock ---
    private val _isAppLockEnabled = MutableStateFlow(prefs.getBoolean("app_lock_enabled", false))
    val isAppLockEnabled: StateFlow<Boolean> = _isAppLockEnabled.asStateFlow()

    private val _appLockPin = MutableStateFlow(prefs.getString("app_lock_pin", null))
    val appLockPin: StateFlow<String?> = _appLockPin.asStateFlow()

    init {
        viewModelScope.launch {
            isBillingReady.collect { ready ->
                if (ready) {
                    billingManager.queryProductDetails(listOf("tip_coffee", "pro_version", "lifetime_vip"))
                }
            }
        }
        scheduleRecurringWorker(application)
    }

    private fun scheduleRecurringWorker(application: Application) {
        val workRequest = PeriodicWorkRequestBuilder<RecurringExpenseWorker>(1, TimeUnit.DAYS)
            .build()
        WorkManager.getInstance(application).enqueueUniquePeriodicWork(
            "recurring_expenses",
            ExistingPeriodicWorkPolicy.KEEP,
            workRequest
        )
    }

    // --- Settings ---
    fun setTheme(theme: AppTheme) {
        prefs.edit().putString("app_theme", theme.name).apply()
        _currentTheme.value = theme
    }

    fun toggleDarkMode() {
        val newVal = !_isDarkMode.value
        prefs.edit().putBoolean("is_dark_mode", newVal).apply()
        _isDarkMode.value = newVal
    }

    fun setTotalBudget(amount: Double) {
        prefs.edit().putFloat("total_budget", amount.toFloat()).apply()
        _totalBudget.value = amount
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setDateFilter(filter: String) {
        _dateFilter.value = filter
    }

    // --- Expense CRUD ---
    fun addExpense(amount: Double, category: String, note: String, date: String, receiptImagePath: String? = null) {
        if (!_isPro.value && totalCount.value >= FREE_LIMIT) {
            _showUpgradePrompt.value = true
            return
        }
        viewModelScope.launch {
            dao.insert(Expense(amount = amount, category = category, note = note, date = date, receiptImagePath = receiptImagePath))
        }
    }

    fun updateExpense(expense: Expense) {
        viewModelScope.launch {
            dao.update(expense)
        }
    }

    fun deleteExpense(id: Long) {
        viewModelScope.launch {
            dao.deleteById(id)
        }
    }

    fun dismissUpgradePrompt() {
        _showUpgradePrompt.value = false
    }

    // --- Category management (VIP) ---
    fun addCategory(name: String, iconName: String, colorHex: String) {
        viewModelScope.launch {
            val count = categoryDao.getCount()
            categoryDao.insert(Category(name = name, iconName = iconName, colorHex = colorHex, sortOrder = count))
        }
    }

    fun updateCategory(category: Category) {
        viewModelScope.launch {
            categoryDao.update(category)
        }
    }

    fun deleteCategory(category: Category) {
        viewModelScope.launch {
            if (!category.isDefault) {
                categoryDao.delete(category)
            }
        }
    }

    // --- Recurring expenses (VIP) ---
    fun addRecurringExpense(amount: Double, category: String, note: String, frequency: String) {
        viewModelScope.launch {
            recurringDao.insert(
                RecurringExpense(
                    amount = amount,
                    category = category,
                    note = note,
                    frequency = frequency,
                    nextDate = LocalDate.now().toString()
                )
            )
        }
    }

    fun deleteRecurringExpense(recurring: RecurringExpense) {
        viewModelScope.launch {
            recurringDao.delete(recurring)
        }
    }

    fun toggleRecurringExpense(recurring: RecurringExpense) {
        viewModelScope.launch {
            recurringDao.update(recurring.copy(isActive = !recurring.isActive))
        }
    }

    // --- App Lock (VIP) ---
    fun setAppLock(enabled: Boolean, pin: String?) {
        prefs.edit()
            .putBoolean("app_lock_enabled", enabled)
            .putString("app_lock_pin", pin)
            .apply()
        _isAppLockEnabled.value = enabled
        _appLockPin.value = pin
    }

    // --- Billing ---
    fun refreshProducts() {
        billingManager.queryProductDetails(listOf("tip_coffee", "pro_version", "lifetime_vip"))
    }

    fun startPurchaseFlow(activity: Activity, productDetails: ProductDetails) {
        billingManager.launchBillingFlow(activity, productDetails)
    }

    fun upgradeToPro() {
        prefs.edit().putBoolean("is_pro", true).apply()
        _isPro.value = true
    }

    fun upgradeToVip() {
        prefs.edit().putBoolean("is_pro", true).putBoolean("is_vip", true).apply()
        _isPro.value = true
        _isVip.value = true
    }

    suspend fun getAllExpensesForExport(): List<Expense> {
        return dao.getAllExpenses()
    }

    companion object {
        val CATEGORIES = listOf("Food", "Transport", "Shopping", "Bills", "Others")
        const val FREE_LIMIT = 50
    }
}
