package com.hello.expensetracker.ui.screens

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hello.expensetracker.data.*
import com.hello.expensetracker.ui.components.themedGlassCard
import com.hello.expensetracker.ui.components.themedGlassEffect
import com.hello.expensetracker.ui.components.themedGlassPill
import com.hello.expensetracker.ui.theme.*
import com.hello.expensetracker.util.BackupManager
import com.hello.expensetracker.util.PdfExportUtil
import com.hello.expensetracker.viewmodel.ExpenseViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.NumberFormat
import java.time.LocalDate
import java.util.Locale

private enum class Screen { HOME, SCANNER }

private data class CategoryInfo(val color: Color, val icon: ImageVector)

private val categoryMap = mapOf(
    "Food" to CategoryInfo(Color(0xFF4285F4), Icons.Outlined.Home),
    "Transport" to CategoryInfo(Color(0xFFEA4335), Icons.Outlined.Place),
    "Shopping" to CategoryInfo(Color(0xFFFBBC04), Icons.Outlined.ShoppingCart),
    "Bills" to CategoryInfo(Color(0xFF34A853), Icons.Outlined.Notifications),
    "Others" to CategoryInfo(Color(0xFF9334E6), Icons.AutoMirrored.Outlined.List)
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MainScreen(viewModel: ExpenseViewModel = viewModel()) {
    val expenses by viewModel.expenses.collectAsState()
    val totalAmount by viewModel.totalAmount.collectAsState()
    val categorySummary by viewModel.categorySummary.collectAsState()
    val dailyStats by viewModel.dailyStats.collectAsState()
    val monthlyStats by viewModel.monthlyStats.collectAsState()
    val isPro by viewModel.isPro.collectAsState()
    val isVip by viewModel.isVip.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val totalBudget by viewModel.totalBudget.collectAsState()
    val currentTheme by viewModel.currentTheme.collectAsState()
    val isDarkMode by viewModel.isDarkMode.collectAsState()
    val billingProducts by viewModel.billingProducts.collectAsState()
    val totalCount by viewModel.totalCount.collectAsState()
    val showUpgradePrompt by viewModel.showUpgradePrompt.collectAsState()
    val dateFilter by viewModel.dateFilter.collectAsState()
    val recurringExpenses by viewModel.recurringExpenses.collectAsState()

    var currentScreen by remember { mutableStateOf(Screen.HOME) }

    var showAddDialog by remember { mutableStateOf(false) }
    var initialCategory by remember { mutableStateOf("Food") }
    var showBudgetDialog by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf<Long?>(null) }
    var showUpgradeSheet by remember { mutableStateOf(false) }
    var selectedChartType by remember { mutableStateOf("category") }
    var isSearchExpanded by remember { mutableStateOf(false) }
    var editingExpense by remember { mutableStateOf<Expense?>(null) }
    var showRecurringDialog by remember { mutableStateOf(false) }
    var showRecurringList by remember { mutableStateOf(false) }
    var showCategoryManager by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val csvLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        uri?.let {
            scope.launch {
                val allExpenses = viewModel.getAllExpensesForExport()
                val csv = buildString {
                    append("Date,Amount,Category,Note\n")
                    allExpenses.forEach { e ->
                        append("${e.date},${e.amount},${e.category},${e.note}\n")
                    }
                }
                val os = context.contentResolver.openOutputStream(uri)
                os?.use {
                    it.write(csv.toByteArray())
                    it.flush()
                }
            }
        }
    }

    val pdfLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        uri?.let {
            scope.launch {
                try {
                    withContext(Dispatchers.IO) {
                        val allExpenses = viewModel.getAllExpensesForExport()
                        val os = context.contentResolver.openOutputStream(uri)
                            ?: throw Exception("Cannot open output stream")
                        os.use { PdfExportUtil.exportToPdf(allExpenses, totalAmount, it) }
                    }
                    android.widget.Toast.makeText(context, "Đã xuất PDF thành công", android.widget.Toast.LENGTH_SHORT).show()
                } catch (e: Exception) {
                    android.widget.Toast.makeText(context, "Lỗi xuất PDF: ${e.message}", android.widget.Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    val backupLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        uri?.let {
            scope.launch {
                try {
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { os ->
                            BackupManager.backup(context, os)
                        } ?: throw Exception("Cannot open output stream")
                    }
                    android.widget.Toast.makeText(context, "Backup thành công", android.widget.Toast.LENGTH_SHORT).show()
                } catch (e: Exception) {
                    android.widget.Toast.makeText(context, "Lỗi backup: ${e.message}", android.widget.Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    val restoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let {
            scope.launch {
                try {
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.use { input ->
                            BackupManager.restore(context, input)
                        } ?: throw Exception("Cannot open file")
                    }
                    android.widget.Toast.makeText(context, "Restore thành công, khởi động lại app", android.widget.Toast.LENGTH_LONG).show()
                } catch (e: Exception) {
                    android.widget.Toast.makeText(context, "Lỗi restore: ${e.message}", android.widget.Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    val isDark = MaterialTheme.colorScheme.background == DarkBackground
    val bgGradient = if (isDark) {
        Brush.linearGradient(listOf(GlassBackgroundDark1, GlassBackgroundDark2, GlassBackgroundDark3, GlassBackgroundDark4), start = Offset(0f, 0f), end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY))
    } else {
        Brush.linearGradient(listOf(GlassBackgroundLight1, GlassBackgroundLight2, GlassBackgroundLight3, GlassBackgroundLight4), start = Offset(0f, 0f), end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY))
    }

    Scaffold(
        topBar = {
            if (currentScreen == Screen.HOME) {
                TopAppBar(
                    title = {
                        if (!isSearchExpanded) Text("Expense Tracker", fontWeight = FontWeight.ExtraBold)
                        else TextField(value = searchQuery, onValueChange = { viewModel.setSearchQuery(it) }, placeholder = { Text("Search...") }, modifier = Modifier.fillMaxWidth(), colors = TextFieldDefaults.colors(focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent, focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent), trailingIcon = { IconButton(onClick = { viewModel.setSearchQuery(""); isSearchExpanded = false }) { Icon(Icons.Default.Close, null) } })
                    },
                    actions = {
                        if (!isSearchExpanded) {
                            IconButton(onClick = { isSearchExpanded = true }) { Icon(Icons.Default.Search, "Search") }
                            IconButton(onClick = { showSettingsDialog = true }) { Icon(Icons.Default.Settings, "Settings") }
                            Box(
                                modifier = Modifier
                                    .clickable { showUpgradeSheet = true }
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        when {
                                            isVip -> Color(0xFFFFD700).copy(alpha = 0.80f)
                                            isPro -> Color(0xFF1A73E8).copy(alpha = 0.80f)
                                            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.60f)
                                        }
                                    )
                                    .border(0.5.dp, Color.White.copy(alpha = 0.30f), RoundedCornerShape(12.dp))
                            ) {
                                Text(
                                    text = when {
                                        isVip -> "VIP"
                                        isPro -> "PRO"
                                        else -> "FREE"
                                    },
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    fontSize = 10.sp, fontWeight = FontWeight.Bold,
                                    color = if (isVip || isPro) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
                )
            }
        },
        bottomBar = {
            if (currentScreen == Screen.HOME) {
                val glassStart = if (isDark) 0.10f else 0.45f
                val glassEnd = if (isDark) 0.05f else 0.20f
                val borderAlpha = if (isDark) 0.15f else 0.40f

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .height(60.dp)
                ) {
                    // Custom shaped bar: thin sides + smooth round dome center
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        val barH = 32.dp.toPx()
                        val r = 16.dp.toPx()
                        val barTop = h - barH
                        val cx = w / 2
                        val domeRadius = 38.dp.toPx()

                        val shape = Path().apply {
                            moveTo(0f, h)
                            lineTo(0f, barTop + r)
                            quadraticTo(0f, barTop, r, barTop)
                            lineTo(cx - domeRadius, barTop)
                            arcTo(
                                rect = Rect(
                                    left = cx - domeRadius,
                                    top = barTop - domeRadius,
                                    right = cx + domeRadius,
                                    bottom = barTop + domeRadius
                                ),
                                startAngleDegrees = 180f,
                                sweepAngleDegrees = -180f,
                                forceMoveTo = false
                            )
                            lineTo(w - r, barTop)
                            quadraticTo(w, barTop, w, barTop + r)
                            lineTo(w, h)
                            close()
                        }

                        drawPath(
                            shape,
                            Brush.linearGradient(
                                listOf(
                                    Color.White.copy(alpha = glassStart),
                                    Color.White.copy(alpha = glassEnd)
                                )
                            )
                        )
                        drawPath(
                            shape,
                            Color.White.copy(alpha = borderAlpha),
                            style = Stroke(width = 0.5.dp.toPx())
                        )
                    }

                    // Scan icon inside the dome
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 5.dp)
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.90f),
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.70f)
                                    )
                                )
                            )
                            .border(0.5.dp, Color.White.copy(alpha = 0.30f), CircleShape)
                            .clickable { currentScreen = Screen.SCANNER },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.CameraAlt,
                            contentDescription = "Scan Receipt",
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        },
        floatingActionButton = {
            if (currentScreen == Screen.HOME) {
                FloatingActionButton(
                    onClick = { initialCategory = "Food"; showAddDialog = true },
                    containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.80f),
                    shape = CircleShape
                ) {
                    Icon(Icons.Default.Add, "Add", tint = Color.White)
                }
            }
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().background(bgGradient).padding(padding)) {
            when (currentScreen) {
                Screen.HOME -> {
                    val groupedExpenses = remember(expenses) { expenses.groupBy { it.date } }
                    LazyColumn(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(top = 16.dp, bottom = 16.dp)) {
                        item { SummaryCard(totalAmount, totalBudget, isPro, totalCount) }
                        item { QuickAddSection { initialCategory = it; showAddDialog = true } }
                        if (!isPro) {
                            item {
                                val proProduct = billingProducts.find { it.productId == "pro_version" }
                                val price = proProduct?.oneTimePurchaseOfferDetails?.formattedPrice ?: "$1.99"
                                UpgradeCard(price = price) { showUpgradeSheet = true }
                            }
                        }
                        if (isPro) item { ChartSection(selectedChartType, { selectedChartType = it }, categorySummary, dailyStats, monthlyStats, expenses) }
                        if (isPro) item { DateFilterChips(dateFilter) { viewModel.setDateFilter(it) } }
                        item {
                            Row(modifier = Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Recent Transactions", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                if (isPro && expenses.isNotEmpty()) {
                                    Row {
                                        TextButton(onClick = { csvLauncher.launch("expenses.csv") }) { Text("CSV", fontSize = 12.sp) }
                                        if (isVip) TextButton(onClick = {
                                            try { pdfLauncher.launch("expenses.pdf") }
                                            catch (e: Exception) { android.widget.Toast.makeText(context, "Lỗi: ${e.message}", android.widget.Toast.LENGTH_LONG).show() }
                                        }) { Text("PDF", fontSize = 12.sp) }
                                    }
                                }
                            }
                        }
                        if (expenses.isEmpty()) {
                            item { Box(Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) { Text("No transactions yet", color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)) } }
                        } else {
                            groupedExpenses.forEach { (date, dailyExpenses) ->
                                item { DateHeader(date, dailyExpenses.sumOf { it.amount }) }
                                items(dailyExpenses) { expense ->
                                    TransactionItem(expense, { showDeleteConfirm = expense.id }, {
                                        if (isPro) editingExpense = expense else showUpgradeSheet = true
                                    })
                                }
                            }
                        }
                    }
                }
                Screen.SCANNER -> {
                    ScannerScreen(viewModel = viewModel, onBack = { currentScreen = Screen.HOME })
                }
            }
        }
    }

    // --- Dialogs & Sheets ---
    if (showUpgradeSheet) {
        LaunchedEffect(Unit) { viewModel.refreshProducts() }
        UpgradeBottomSheet(billingProducts, isPro, isVip, { showUpgradeSheet = false }, {
            val activity = context as? Activity
            if (activity != null) { viewModel.startPurchaseFlow(activity, it); showUpgradeSheet = false }
        }, { viewModel.refreshProducts() })
    }
    if (showUpgradePrompt) {
        AlertDialog(onDismissRequest = { viewModel.dismissUpgradePrompt() }, title = { Text("Free Limit Reached") }, text = { Text("You've reached the free limit of ${ExpenseViewModel.FREE_LIMIT} transactions. Upgrade to PRO for unlimited tracking!") }, confirmButton = { Button(onClick = { viewModel.dismissUpgradePrompt(); showUpgradeSheet = true }) { Text("Upgrade") } }, dismissButton = { TextButton(onClick = { viewModel.dismissUpgradePrompt() }) { Text("Cancel") } })
    }
    if (showSettingsDialog) SettingsDialog(
        currentTheme, isDarkMode, isPro, isVip,
        { showSettingsDialog = false }, { viewModel.setTheme(it) }, { viewModel.toggleDarkMode() },
        { showBudgetDialog = true }, { showUpgradeSheet = true }, { showCategoryManager = true },
        { showRecurringList = true }, { showRecurringDialog = true },
        { pin -> viewModel.setAppLock(pin != null, pin) },
        viewModel.isAppLockEnabled.collectAsState().value,
        onBackup = {
            try { backupLauncher.launch("expense_backup.db") }
            catch (e: Exception) { android.widget.Toast.makeText(context, "Lỗi backup: ${e.message}", android.widget.Toast.LENGTH_LONG).show() }
        },
        onRestore = {
            try { restoreLauncher.launch(arrayOf("application/octet-stream")) }
            catch (e: Exception) { android.widget.Toast.makeText(context, "Lỗi restore: ${e.message}", android.widget.Toast.LENGTH_LONG).show() }
        }
    )
    if (showAddDialog) AddExpenseDialog(isPro, initialCategory, { showAddDialog = false }, { a, c, n, d -> viewModel.addExpense(a, c, n, d); showAddDialog = false })
    editingExpense?.let { expense -> EditExpenseDialog(expense, { editingExpense = null }, { updated -> viewModel.updateExpense(updated); editingExpense = null }) }
    if (showBudgetDialog) BudgetDialog(isPro, totalBudget, { showBudgetDialog = false }, { viewModel.setTotalBudget(it); showBudgetDialog = false })
    showDeleteConfirm?.let { id -> AlertDialog(onDismissRequest = { showDeleteConfirm = null }, title = { Text("Delete Transaction") }, text = { Text("Are you sure?") }, confirmButton = { TextButton(onClick = { viewModel.deleteExpense(id); showDeleteConfirm = null }) { Text("Delete", color = Color.Red) } }, dismissButton = { TextButton(onClick = { showDeleteConfirm = null }) { Text("Cancel") } }) }
    if (showRecurringDialog) AddRecurringDialog({ showRecurringDialog = false }, { a, c, n, f -> viewModel.addRecurringExpense(a, c, n, f); showRecurringDialog = false })
    if (showRecurringList) RecurringListDialog(recurringExpenses, { showRecurringList = false }, { viewModel.deleteRecurringExpense(it) }, { viewModel.toggleRecurringExpense(it) })
    if (showCategoryManager) CategoryManagerDialog(viewModel.categories.collectAsState().value, { showCategoryManager = false }, { n, i, c -> viewModel.addCategory(n, i, c) }, { viewModel.deleteCategory(it) })
}

// ============== Components ==============

@Composable
private fun SummaryCard(totalAmount: Double, totalBudget: Double, isPro: Boolean, totalCount: Int) {
    val progress = if (totalBudget > 0) (totalAmount / totalBudget).toFloat() else 0f
    val clampedProgress = progress.coerceIn(0f, 1f)
    val progressColor = when {
        isPro && progress >= 1.0f -> Color.Red
        isPro && progress >= 0.8f -> Color(0xFFFFA500)
        else -> MaterialTheme.colorScheme.primary
    }
    Box(modifier = Modifier.fillMaxWidth().themedGlassEffect()) {
        Column(modifier = Modifier.padding(24.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Total Spend", fontSize = 14.sp, color = MaterialTheme.colorScheme.primary)
                if (!isPro) Text("$totalCount/${ExpenseViewModel.FREE_LIMIT}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
            }
            Text(formatCurrency(totalAmount), style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))
            LinearProgressIndicator(progress = { clampedProgress }, modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape), color = progressColor)
            Row(modifier = Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Budget: ${formatCurrency(totalBudget)}", fontSize = 12.sp)
                if (isPro && progress >= 0.8f) Text(if (progress >= 1.0f) "Over budget!" else "Almost at limit!", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (progress >= 1.0f) Color.Red else Color(0xFFFFA500))
            }
        }
    }
}

@Composable
private fun QuickAddSection(onCategoryClick: (String) -> Unit) {
    Box(modifier = Modifier.fillMaxWidth().themedGlassEffect()) {
        Row(modifier = Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            categoryMap.forEach { (name, info) ->
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable { onCategoryClick(name) }) {
                    Box(modifier = Modifier.size(44.dp).clip(CircleShape).background(info.color.copy(alpha = 0.15f)), contentAlignment = Alignment.Center) {
                        Icon(info.icon, null, tint = info.color, modifier = Modifier.size(20.dp))
                    }
                    Text(name, fontSize = 10.sp)
                }
            }
        }
    }
}

@Composable
private fun UpgradeCard(price: String, onUpgrade: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.linearGradient(
                    listOf(
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.60f)
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
                )
            )
            .border(
                1.dp,
                Brush.linearGradient(
                    listOf(Color.White.copy(alpha = 0.35f), Color.White.copy(alpha = 0.10f))
                ),
                RoundedCornerShape(24.dp)
            )
    ) {
        Column(modifier = Modifier.padding(24.dp)) {
            Text("Unlock Premium Features", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Text("Get more features and support development.", color = Color.White.copy(alpha = 0.85f), fontSize = 13.sp)
            Button(onClick = onUpgrade, colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.25f), contentColor = Color.White), modifier = Modifier.padding(top = 16.dp)) { Text("Upgrade Options") }
        }
    }
}

@Composable
private fun DateFilterChips(selected: String, onSelect: (String) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf("all" to "All", "week" to "Week", "month" to "Month", "3months" to "3M", "year" to "Year").forEach { (key, label) ->
            FilterChip(selected = selected == key, onClick = { onSelect(key) }, label = { Text(label, fontSize = 11.sp) }, modifier = Modifier.height(32.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChartSection(selectedType: String, onTypeChange: (String) -> Unit, summary: List<CategorySummary>, daily: List<DailyStat>, monthly: List<MonthlyStat>, allExpenses: List<Expense>) {
    Box(modifier = Modifier.fillMaxWidth().themedGlassEffect()) {
        Column(modifier = Modifier.padding(24.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                FilterChip(selected = selectedType == "category", onClick = { onTypeChange("category") }, label = { Text("Category") })
                FilterChip(selected = selectedType == "daily", onClick = { onTypeChange("daily") }, label = { Text("Daily") })
                FilterChip(selected = selectedType == "monthly", onClick = { onTypeChange("monthly") }, label = { Text("Monthly") })
                FilterChip(selected = selectedType == "top", onClick = { onTypeChange("top") }, label = { Text("Top") })
            }
            Spacer(Modifier.height(16.dp))
            when (selectedType) {
                "category" -> if (summary.isNotEmpty()) PieChart(summary) else EmptyAnalytics()
                "daily" -> if (daily.isNotEmpty()) BarChart(daily.take(7).reversed().map { it.date.takeLast(5) to it.total }) else EmptyAnalytics()
                "monthly" -> if (monthly.isNotEmpty()) BarChart(monthly.take(6).reversed().map { it.month to it.total }) else EmptyAnalytics()
                "top" -> if (allExpenses.isNotEmpty()) TopExpensesList(allExpenses) else EmptyAnalytics()
            }
        }
    }
}

@Composable
private fun BarChart(data: List<Pair<String, Double>>) {
    val maxTotal = data.maxOfOrNull { it.second }?.coerceAtLeast(1.0) ?: 1.0
    Row(modifier = Modifier.fillMaxWidth().height(120.dp).padding(horizontal = 8.dp), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.SpaceEvenly) {
        data.forEach { (label, total) ->
            val heightRatio = (total / maxTotal).toFloat().coerceIn(0.1f, 1f)
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                Text(formatCurrency(total), fontSize = 8.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                Box(Modifier.width(24.dp).fillMaxHeight(heightRatio).clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp)).background(MaterialTheme.colorScheme.primary))
                Text(label.takeLast(5), fontSize = 9.sp, modifier = Modifier.padding(top = 4.dp))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PieChart(data: List<CategorySummary>) {
    val total = data.sumOf { it.total }
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Canvas(modifier = Modifier.size(150.dp)) {
            var startAngle = -90f
            data.forEach { cat ->
                val sweepAngle = (cat.total / total * 360).toFloat()
                drawArc(color = categoryMap[cat.category]?.color ?: Color.Gray, startAngle = startAngle, sweepAngle = sweepAngle, useCenter = false, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 40f))
                startAngle += sweepAngle
            }
        }
        Spacer(Modifier.height(16.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            data.forEach { cat ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(categoryMap[cat.category]?.color ?: Color.Gray))
                    Spacer(Modifier.width(4.dp))
                    Text("${cat.category}: ${formatCurrency(cat.total)}", fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
private fun TopExpensesList(allExpenses: List<Expense>) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        allExpenses.sortedByDescending { it.amount }.take(5).forEach { expense ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text(expense.category, fontWeight = FontWeight.Medium)
                    if (expense.note.isNotEmpty()) Text(expense.note, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                }
                Text(formatCurrency(expense.amount), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
private fun EmptyAnalytics() { Box(Modifier.fillMaxWidth().height(100.dp), contentAlignment = Alignment.Center) { Text("No data available", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)) } }

@Composable
private fun DateHeader(date: String, total: Double) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(date, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f))
        Text(formatCurrency(total), color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.4f))
    }
}

@Composable
private fun TransactionItem(expense: Expense, onDelete: () -> Unit, onEdit: () -> Unit) {
    val info = categoryMap[expense.category] ?: CategoryInfo(Color.Gray, Icons.Default.Info)
    Box(modifier = Modifier.fillMaxWidth().clickable { onEdit() }.themedGlassCard()) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(40.dp).clip(CircleShape).background(info.color.copy(alpha = 0.15f)), contentAlignment = Alignment.Center) { Icon(info.icon, null, tint = info.color, modifier = Modifier.size(20.dp)) }
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(expense.category, fontWeight = FontWeight.Bold)
                if (expense.note.isNotEmpty()) Text(expense.note, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
            }
            Text(text = formatCurrency(expense.amount), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            IconButton(onClick = onDelete) { Icon(Icons.Default.Delete, null, modifier = Modifier.size(20.dp)) }
        }
    }
}

// ============== Dialogs ==============

@Composable
private fun AddExpenseDialog(isPro: Boolean, initialCategory: String, onDismiss: () -> Unit, onSave: (Double, String, String, String) -> Unit) {
    var amount by remember { mutableStateOf("") }; var note by remember { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("New Expense") }, text = {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(amount, { amount = it }, label = { Text("Amount") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.focusRequester(focusRequester))
            OutlinedTextField(note, { note = it }, label = { Text("Note") })
        }
    }, confirmButton = { Button(onClick = { amount.toDoubleOrNull()?.let { onSave(it, initialCategory, note, LocalDate.now().toString()) } }) { Text("Add") } })
}

@Composable
private fun EditExpenseDialog(expense: Expense, onDismiss: () -> Unit, onSave: (Expense) -> Unit) {
    var amount by remember { mutableStateOf(expense.amount.toString()) }
    var note by remember { mutableStateOf(expense.note) }
    var selectedCategory by remember { mutableStateOf(expense.category) }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Edit Expense") }, text = {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(amount, { amount = it }, label = { Text("Amount") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            OutlinedTextField(note, { note = it }, label = { Text("Note") })
            Text("Category", fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ExpenseViewModel.CATEGORIES.forEach { cat ->
                    FilterChip(selected = selectedCategory == cat, onClick = { selectedCategory = cat }, label = { Text(cat, fontSize = 10.sp) })
                }
            }
        }
    }, confirmButton = { Button(onClick = { amount.toDoubleOrNull()?.let { onSave(expense.copy(amount = it, note = note, category = selectedCategory)) } }) { Text("Save") } }, dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } })
}

@Composable
private fun BudgetDialog(isPro: Boolean, currentBudget: Double, onDismiss: () -> Unit, onSave: (Double) -> Unit) {
    var budget by remember { mutableStateOf(currentBudget.toString()) }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Set Budget") }, text = { OutlinedTextField(budget, { budget = it }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)) }, confirmButton = { Button(onClick = { budget.toDoubleOrNull()?.let { onSave(it) } }) { Text("Save") } })
}

@Composable
private fun SettingsDialog(
    currentTheme: AppTheme, isDarkMode: Boolean, isPro: Boolean, isVip: Boolean,
    onDismiss: () -> Unit, onThemeChange: (AppTheme) -> Unit, onDarkModeToggle: () -> Unit,
    onSetBudget: () -> Unit, onUpgrade: () -> Unit, onManageCategories: () -> Unit,
    onManageRecurring: () -> Unit, onAddRecurring: () -> Unit,
    onAppLock: (String?) -> Unit, isAppLockEnabled: Boolean,
    onBackup: () -> Unit, onRestore: () -> Unit
) {
    var showPinDialog by remember { mutableStateOf(false) }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Settings") }, text = {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) { Text("Dark Mode"); Switch(isDarkMode, { onDarkModeToggle() }) }
            Text("Theme", fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                data class ThemeOption(val theme: AppTheme, val label: String, val color: Color)
                listOf(ThemeOption(AppTheme.BLUE, "Blue", Color(0xFF1A73E8)), ThemeOption(AppTheme.GREEN, "Green", Color(0xFF2E7D32)), ThemeOption(AppTheme.PURPLE, "Purple", Color(0xFF6200EE))).forEach { option ->
                    val isSelected = currentTheme == option.theme
                    Surface(shape = RoundedCornerShape(12.dp), color = if (isSelected) option.color else option.color.copy(alpha = 0.1f), modifier = Modifier.weight(1f).clickable { onThemeChange(option.theme) }) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(vertical = 10.dp)) {
                            Box(modifier = Modifier.size(24.dp).clip(CircleShape).background(option.color).then(if (isSelected) Modifier.border(2.dp, Color.White, CircleShape) else Modifier))
                            Spacer(Modifier.height(4.dp))
                            Text(option.label, fontSize = 11.sp, color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }
            HorizontalDivider()
            Button(onClick = onSetBudget, modifier = Modifier.fillMaxWidth()) { Text("Set Budget Limit") }
            if (isVip) {
                Text("VIP Features", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color(0xFFFFD700))
                OutlinedButton(onClick = onManageCategories, modifier = Modifier.fillMaxWidth()) { Text("Manage Categories") }
                OutlinedButton(onClick = onManageRecurring, modifier = Modifier.fillMaxWidth()) { Text("Recurring Expenses") }
                OutlinedButton(onClick = onAddRecurring, modifier = Modifier.fillMaxWidth()) { Text("+ Add Recurring") }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) { Text("App Lock"); Switch(isAppLockEnabled, { if (!isAppLockEnabled) showPinDialog = true else onAppLock(null) }) }
                HorizontalDivider()
                OutlinedButton(onClick = onBackup, modifier = Modifier.fillMaxWidth()) { Text("Backup Data") }
                OutlinedButton(onClick = onRestore, modifier = Modifier.fillMaxWidth()) { Text("Restore Data") }
            }
            TextButton(onClick = onUpgrade, modifier = Modifier.fillMaxWidth()) { Text("☕ Upgrade / Support Developer") }
        }
    }, confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } })
    if (showPinDialog) SetPinDialog({ showPinDialog = false }, { pin -> onAppLock(pin); showPinDialog = false })
}

@Composable
private fun SetPinDialog(onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var pin by remember { mutableStateOf("") }; var confirmPin by remember { mutableStateOf("") }; var error by remember { mutableStateOf(false) }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Set PIN") }, text = {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(pin, { if (it.length <= 4) pin = it }, label = { Text("PIN (4 digits)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword))
            OutlinedTextField(confirmPin, { if (it.length <= 4) confirmPin = it }, label = { Text("Confirm PIN") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword))
            if (error) Text("PINs don't match", color = Color.Red, fontSize = 12.sp)
        }
    }, confirmButton = { Button(onClick = { if (pin.length == 4 && pin == confirmPin) onSave(pin) else error = true }) { Text("Save") } }, dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } })
}

@Composable
private fun AddRecurringDialog(onDismiss: () -> Unit, onSave: (Double, String, String, String) -> Unit) {
    var amount by remember { mutableStateOf("") }; var note by remember { mutableStateOf("") }; var selectedCategory by remember { mutableStateOf("Bills") }; var frequency by remember { mutableStateOf("MONTHLY") }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Add Recurring Expense") }, text = {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(amount, { amount = it }, label = { Text("Amount") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            OutlinedTextField(note, { note = it }, label = { Text("Note (e.g. Rent, Netflix)") })
            Text("Category", fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { ExpenseViewModel.CATEGORIES.forEach { cat -> FilterChip(selected = selectedCategory == cat, onClick = { selectedCategory = cat }, label = { Text(cat, fontSize = 10.sp) }) } }
            Text("Frequency", fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { listOf("DAILY" to "Daily", "WEEKLY" to "Weekly", "MONTHLY" to "Monthly", "YEARLY" to "Yearly").forEach { (key, label) -> FilterChip(selected = frequency == key, onClick = { frequency = key }, label = { Text(label, fontSize = 10.sp) }) } }
        }
    }, confirmButton = { Button(onClick = { amount.toDoubleOrNull()?.let { onSave(it, selectedCategory, note, frequency) } }) { Text("Add") } }, dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } })
}

@Composable
private fun RecurringListDialog(recurringExpenses: List<RecurringExpense>, onDismiss: () -> Unit, onDelete: (RecurringExpense) -> Unit, onToggle: (RecurringExpense) -> Unit) {
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Recurring Expenses") }, text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (recurringExpenses.isEmpty()) Text("No recurring expenses yet.", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
            else recurringExpenses.forEach { r ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${r.category}: ${formatCurrency(r.amount)}", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            if (r.note.isNotEmpty()) Text(r.note, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                            Text("${r.frequency} | Next: ${r.nextDate}", fontSize = 10.sp, color = MaterialTheme.colorScheme.primary)
                        }
                        Switch(r.isActive, { onToggle(r) })
                        IconButton(onClick = { onDelete(r) }) { Icon(Icons.Default.Delete, null, modifier = Modifier.size(18.dp)) }
                    }
                }
            }
        }
    }, confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } })
}

@Composable
private fun CategoryManagerDialog(categories: List<Category>, onDismiss: () -> Unit, onAdd: (String, String, String) -> Unit, onDelete: (Category) -> Unit) {
    var newName by remember { mutableStateOf("") }; var showAddRow by remember { mutableStateOf(false) }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Manage Categories") }, text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            categories.forEach { cat ->
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(parseColor(cat.colorHex)))
                    Spacer(Modifier.width(8.dp))
                    Text(cat.name, modifier = Modifier.weight(1f), fontSize = 14.sp)
                    if (cat.isDefault) Text("Default", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f))
                    else IconButton(onClick = { onDelete(cat) }) { Icon(Icons.Default.Delete, null, modifier = Modifier.size(16.dp)) }
                }
            }
            HorizontalDivider()
            if (showAddRow) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(newName, { newName = it }, label = { Text("Name") }, modifier = Modifier.weight(1f))
                    Spacer(Modifier.width(8.dp))
                    Button(onClick = { if (newName.isNotBlank()) { onAdd(newName, "Star", "#FF5722"); newName = ""; showAddRow = false } }) { Text("Add") }
                }
            } else TextButton(onClick = { showAddRow = true }) { Text("+ Add Category") }
        }
    }, confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } })
}

private fun parseColor(hex: String): Color = try { Color(android.graphics.Color.parseColor(hex)) } catch (e: Exception) { Color.Gray }

private fun formatCurrency(a: Double) = NumberFormat.getCurrencyInstance(Locale.US).format(a)
