package com.example.loki.ui.statistics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.loki.data.LokiRepository
import com.example.loki.domain.model.Category
import com.example.loki.domain.model.CategorySummary
import com.example.loki.domain.model.CategoryType
import com.example.loki.domain.model.FinanceOverview
import com.example.loki.domain.model.TopMerchantResult
import com.example.loki.domain.model.Transaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class MonthYear(
    val year: Int,
    val month: Int // 0-based: 0 = January, 11 = December
) {
    val displayLabel: String
        get() {
            val cal = Calendar.getInstance().apply {
                set(Calendar.YEAR, year)
                set(Calendar.MONTH, month)
                set(Calendar.DAY_OF_MONTH, 1)
            }
            return SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(cal.time)
        }

    val shortLabel: String
        get() {
            val cal = Calendar.getInstance().apply {
                set(Calendar.YEAR, year)
                set(Calendar.MONTH, month)
                set(Calendar.DAY_OF_MONTH, 1)
            }
            return SimpleDateFormat("MMM yyyy", Locale.getDefault()).format(cal.time)
        }
}

data class DayOfWeekSpend(
    val dayName: String,
    val totalAmount: Double,
    val percentage: Float
)

data class ExtraAnalytics(
    val dailyAverageSpend: Double = 0.0,
    val savingsRatePercentage: Double = 0.0,
    val peakSpendingDay: String? = null,
    val peakSpendingAmount: Double = 0.0,
    val avgTransactionAmount: Double = 0.0,
    val dayOfWeekBreakdown: List<DayOfWeekSpend> = emptyList(),
    val highestDayOfWeek: String? = null,
    val expenseTransactionCount: Int = 0,
    val incomeTransactionCount: Int = 0,
    val totalIncome: Double = 0.0,
    val totalExpense: Double = 0.0
)

class AnalysisViewModel(
    private val repository: LokiRepository
) : ViewModel() {

    private val _selectedMonth = MutableStateFlow(getCurrentMonthYear())
    val selectedMonth: StateFlow<MonthYear> = _selectedMonth.asStateFlow()

    private val _isAllTime = MutableStateFlow(false)
    val isAllTime: StateFlow<Boolean> = _isAllTime.asStateFlow()

    private val _availableMonths = MutableStateFlow<List<MonthYear>>(emptyList())
    val availableMonths: StateFlow<List<MonthYear>> = _availableMonths.asStateFlow()

    private val _overview = MutableStateFlow(FinanceOverview())
    val overview: StateFlow<FinanceOverview> = _overview.asStateFlow()

    private val _categoryBreakdown = MutableStateFlow<List<CategorySummary>>(emptyList())
    val categoryBreakdown: StateFlow<List<CategorySummary>> = _categoryBreakdown.asStateFlow()

    private val _monthlyTrend = MutableStateFlow<List<Pair<String, Double>>>(emptyList())
    val monthlyTrend: StateFlow<List<Pair<String, Double>>> = _monthlyTrend.asStateFlow()

    private val _topMerchants = MutableStateFlow<List<TopMerchantResult>>(emptyList())
    val topMerchants: StateFlow<List<TopMerchantResult>> = _topMerchants.asStateFlow()

    private val _largestExpenses = MutableStateFlow<List<Transaction>>(emptyList())
    val largestExpenses: StateFlow<List<Transaction>> = _largestExpenses.asStateFlow()

    private val _extraAnalytics = MutableStateFlow(ExtraAnalytics())
    val extraAnalytics: StateFlow<ExtraAnalytics> = _extraAnalytics.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private var allTransactionsCached: List<Transaction> = emptyList()
    private var allCategoriesCached: Map<Long, Category> = emptyMap()

    init {
        loadData()
    }

    private fun loadData() {
        _isLoading.value = true
        repository.getAllCategories()
            .onEach { cats ->
                allCategoriesCached = cats.associateBy { it.id }
            }
            .catch { e -> _error.value = e.message }
            .launchIn(viewModelScope)

        repository.getAllTransactions()
            .onEach { txs ->
                allTransactionsCached = txs
                extractAvailableMonths(txs)
                recalculateAnalytics()
            }
            .catch { e ->
                _error.value = e.message
                _isLoading.value = false
            }
            .launchIn(viewModelScope)
    }

    private fun extractAvailableMonths(txs: List<Transaction>) {
        val current = getCurrentMonthYear()
        val monthSet = mutableSetOf<MonthYear>()
        monthSet.add(current)

        for (tx in txs) {
            val cal = Calendar.getInstance().apply { timeInMillis = tx.dateMillis }
            monthSet.add(MonthYear(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH)))
        }

        val sorted = monthSet.sortedWith(compareBy({ it.year }, { it.month }))
        _availableMonths.value = sorted
    }

    private fun isTxInMonth(tx: Transaction, my: MonthYear): Boolean {
        val cal = Calendar.getInstance().apply { timeInMillis = tx.dateMillis }
        return cal.get(Calendar.YEAR) == my.year && cal.get(Calendar.MONTH) == my.month
    }

    fun selectNextMonth() {
        _isAllTime.value = false
        val current = _selectedMonth.value
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, current.year)
            set(Calendar.MONTH, current.month)
            add(Calendar.MONTH, 1)
        }
        _selectedMonth.value = MonthYear(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH))
        recalculateAnalytics()
    }

    fun selectPreviousMonth() {
        _isAllTime.value = false
        val current = _selectedMonth.value
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, current.year)
            set(Calendar.MONTH, current.month)
            add(Calendar.MONTH, -1)
        }
        _selectedMonth.value = MonthYear(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH))
        recalculateAnalytics()
    }

    fun selectMonth(monthYear: MonthYear) {
        _isAllTime.value = false
        _selectedMonth.value = monthYear
        recalculateAnalytics()
    }

    fun toggleAllTime() {
        _isAllTime.value = !_isAllTime.value
        recalculateAnalytics()
    }

    fun setAllTime(allTime: Boolean) {
        _isAllTime.value = allTime
        recalculateAnalytics()
    }

    private fun recalculateAnalytics() {
        viewModelScope.launch(Dispatchers.Default) {
            val allTxs = allTransactionsCached
            val isAll = _isAllTime.value
            val currentMY = _selectedMonth.value

            val filtered = if (isAll) {
                allTxs
            } else {
                allTxs.filter { isTxInMonth(it, currentMY) }
            }

            val expenseTxs = filtered.filter { it.isExpense }
            val incomeTxs = filtered.filter { !it.isExpense }

            val totalExpense = expenseTxs.sumOf { it.amount }
            val totalIncome = incomeTxs.sumOf { it.amount }
            val netCashFlow = totalIncome - totalExpense

            // Category breakdown
            val catTotals = mutableMapOf<Long, Double>()
            val catCounts = mutableMapOf<Long, Int>()
            for (tx in expenseTxs) {
                catTotals[tx.categoryId] = (catTotals[tx.categoryId] ?: 0.0) + tx.amount
                catCounts[tx.categoryId] = (catCounts[tx.categoryId] ?: 0) + 1
            }

            val breakdown = catTotals.map { (catId, amt) ->
                val category = allCategoriesCached[catId] ?: Category.create(
                    name = "Unknown",
                    color = 0xFF9E9E9E.toInt(),
                    icon = "category",
                    type = CategoryType.EXPENSE,
                    displayOrder = 99L,
                    isSystem = true,
                    createdAtMillis = 0L,
                    id = catId
                )
                val pct = if (totalExpense > 0) (amt / totalExpense) * 100.0 else 0.0
                CategorySummary(
                    category = category,
                    totalAmount = amt,
                    transactionCount = catCounts[catId] ?: 0,
                    percentage = pct
                )
            }.sortedByDescending { it.totalAmount }

            // Monthly Trend
            val monthFormatter = SimpleDateFormat("MMM yyyy", Locale.getDefault())
            val monthlyTrendMap = mutableMapOf<String, Double>()
            val targetTxsForTrend = if (isAll) allTxs else filtered
            for (tx in targetTxsForTrend.filter { it.isExpense }) {
                val mKey = monthFormatter.format(Date(tx.dateMillis))
                monthlyTrendMap[mKey] = (monthlyTrendMap[mKey] ?: 0.0) + tx.amount
            }
            val monthlyTrendList = monthlyTrendMap.entries.map { Pair(it.key, it.value) }

            // Top Merchants
            val merchantMap = mutableMapOf<String, Pair<Long, Int>>()
            for (tx in expenseTxs) {
                val rawName = tx.merchant?.ifBlank { null } ?: tx.description
                val mName = com.example.loki.domain.finance.MerchantNormalizer.cleanUpiText(rawName)
                val current = merchantMap[mName] ?: Pair(0L, 0)
                merchantMap[mName] = Pair(current.first + tx.amountPaise, current.second + 1)
            }
            val topMerchantsList = merchantMap.entries
                .map { TopMerchantResult(it.key, it.value.first, it.value.second) }
                .sortedByDescending { it.totalPaise }
                .take(10)

            // Largest Expenses
            val largestExpensesList = expenseTxs.sortedByDescending { it.amountPaise }.take(10)

            // Days in period
            val daysCount: Int = if (isAll) {
                if (allTxs.isNotEmpty()) {
                    val minDate = allTxs.minOf { it.dateMillis }
                    val maxDate = allTxs.maxOf { it.dateMillis }
                    maxOf(1, ((maxDate - minDate) / (86400000L)).toInt() + 1)
                } else 30
            } else {
                val cal = Calendar.getInstance().apply {
                    set(Calendar.YEAR, currentMY.year)
                    set(Calendar.MONTH, currentMY.month)
                }
                cal.getActualMaximum(Calendar.DAY_OF_MONTH)
            }

            val dailyAvg = if (daysCount > 0) totalExpense / daysCount else 0.0
            val savingsRate = if (totalIncome > 0) ((totalIncome - totalExpense) / totalIncome) * 100.0 else 0.0
            val avgTxAmt = if (expenseTxs.isNotEmpty()) totalExpense / expenseTxs.size else 0.0

            // Peak spending day
            val dayFormat = SimpleDateFormat("dd MMM", Locale.US)
            val dayTotals = mutableMapOf<String, Double>()
            for (tx in expenseTxs) {
                val dayKey = dayFormat.format(Date(tx.dateMillis))
                dayTotals[dayKey] = (dayTotals[dayKey] ?: 0.0) + tx.amount
            }
            val peakEntry = dayTotals.maxByOrNull { it.value }

            // Day of week spending
            val dowFormat = SimpleDateFormat("EEE", Locale.US)
            val dowTotals = mutableMapOf("Mon" to 0.0, "Tue" to 0.0, "Wed" to 0.0, "Thu" to 0.0, "Fri" to 0.0, "Sat" to 0.0, "Sun" to 0.0)
            for (tx in expenseTxs) {
                val dow = dowFormat.format(Date(tx.dateMillis))
                if (dowTotals.containsKey(dow)) {
                    dowTotals[dow] = (dowTotals[dow] ?: 0.0) + tx.amount
                }
            }
            val maxDowTotal = dowTotals.values.maxOrNull() ?: 1.0
            val dowBreakdown = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun").map { day ->
                val amt = dowTotals[day] ?: 0.0
                val pct = if (maxDowTotal > 0) (amt / maxDowTotal).toFloat() else 0f
                DayOfWeekSpend(day, amt, pct)
            }
            val highestDow = dowTotals.maxByOrNull { it.value }?.key

            _overview.value = FinanceOverview(
                totalIncome = totalIncome,
                totalExpense = totalExpense,
                netCashFlow = netCashFlow,
                monthlyAvgExpense = totalExpense,
                monthlyAvgIncome = totalIncome,
                transactionCount = filtered.size
            )
            _categoryBreakdown.value = breakdown
            _monthlyTrend.value = monthlyTrendList
            _topMerchants.value = topMerchantsList
            _largestExpenses.value = largestExpensesList

            _extraAnalytics.value = ExtraAnalytics(
                dailyAverageSpend = dailyAvg,
                savingsRatePercentage = savingsRate,
                peakSpendingDay = peakEntry?.key,
                peakSpendingAmount = peakEntry?.value ?: 0.0,
                avgTransactionAmount = avgTxAmt,
                dayOfWeekBreakdown = dowBreakdown,
                highestDayOfWeek = highestDow,
                expenseTransactionCount = expenseTxs.size,
                incomeTransactionCount = incomeTxs.size,
                totalIncome = totalIncome,
                totalExpense = totalExpense
            )
            _isLoading.value = false
        }
    }

    private fun getCurrentMonthYear(): MonthYear {
        val cal = Calendar.getInstance()
        return MonthYear(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH))
    }

    class Factory(
        private val repository: LokiRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AnalysisViewModel(repository) as T
        }
    }
}
