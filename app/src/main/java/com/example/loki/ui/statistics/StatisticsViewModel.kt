package com.example.loki.ui.statistics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.loki.data.LokiRepository
import com.example.loki.data.local.TransactionEntity
import com.example.loki.domain.model.TransactionType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.util.Calendar

enum class DateFilter {
    THIS_MONTH,
    LAST_MONTH,
    LAST_3_MONTHS,
    CUSTOM
}

data class StatisticsState(
    val filter: DateFilter = DateFilter.THIS_MONTH,
    val customStartMillis: Long? = null,
    val customEndMillis: Long? = null,
    val totalIncome: Double = 0.0,
    val totalExpense: Double = 0.0,
    val netCashFlow: Double = 0.0,
    val categoryTotals: Map<String, Double> = emptyMap(),
    val topMerchants: List<Pair<String, Double>> = emptyList(),
    val spendingTrend: List<Pair<String, Double>> = emptyList(),
    val transactions: List<TransactionEntity> = emptyList()
)

class StatisticsViewModel(
    private val repository: LokiRepository
) : ViewModel() {

    private val _filter = MutableStateFlow(DateFilter.THIS_MONTH)
    private val _customStart = MutableStateFlow<Long?>(null)
    private val _customEnd = MutableStateFlow<Long?>(null)

    val uiState: StateFlow<StatisticsState> = combine(
        _filter, 
        _customStart, 
        _customEnd, 
        repository.getAllTransactions()
    ) { filter: DateFilter, customStart: Long?, customEnd: Long?, allTransactions: List<com.example.loki.domain.model.Transaction> ->
        calculateStatistics(filter, customStart, customEnd, allTransactions.map { tx ->
            TransactionEntity(
                id = tx.id,
                dateMillis = tx.dateMillis,
                description = tx.description,
                amountPaise = (tx.amount * 100).toLong(),
                type = tx.type,
                categoryId = tx.categoryId,
                merchant = tx.merchant,
                referenceNumber = tx.referenceNumber,
                balanceAfterPaise = tx.balanceAfterPaise,
                accountLabel = tx.accountLabel,
                source = tx.source,
                importReference = tx.importReference,
                statementId = tx.statementId,
                isUserEdited = tx.isUserEdited,
                confidenceScore = tx.confidenceScore,
                createdAtMillis = tx.createdAtMillis
            )
        })
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), StatisticsState())

    fun setFilter(filter: DateFilter) {
        _filter.value = filter
    }

    fun setCustomRange(start: Long, end: Long) {
        _filter.value = DateFilter.CUSTOM
        _customStart.value = start
        _customEnd.value = end
    }

    private fun calculateStatistics(
        filter: DateFilter,
        customStart: Long?,
        customEnd: Long?,
        allTransactions: List<TransactionEntity>
    ): StatisticsState {
        val calendar = Calendar.getInstance()
        var startMillis = 0L
        var endMillis = Long.MAX_VALUE

        when (filter) {
            DateFilter.THIS_MONTH -> {
                calendar.set(Calendar.DAY_OF_MONTH, 1)
                calendar.set(Calendar.HOUR_OF_DAY, 0)
                calendar.set(Calendar.MINUTE, 0)
                calendar.set(Calendar.SECOND, 0)
                calendar.set(Calendar.MILLISECOND, 0)
                startMillis = calendar.timeInMillis
            }
            DateFilter.LAST_MONTH -> {
                calendar.add(Calendar.MONTH, -1)
                calendar.set(Calendar.DAY_OF_MONTH, 1)
                calendar.set(Calendar.HOUR_OF_DAY, 0)
                calendar.set(Calendar.MINUTE, 0)
                calendar.set(Calendar.SECOND, 0)
                calendar.set(Calendar.MILLISECOND, 0)
                startMillis = calendar.timeInMillis
                
                calendar.add(Calendar.MONTH, 1)
                calendar.add(Calendar.MILLISECOND, -1)
                endMillis = calendar.timeInMillis
            }
            DateFilter.LAST_3_MONTHS -> {
                calendar.add(Calendar.MONTH, -2)
                calendar.set(Calendar.DAY_OF_MONTH, 1)
                calendar.set(Calendar.HOUR_OF_DAY, 0)
                calendar.set(Calendar.MINUTE, 0)
                calendar.set(Calendar.SECOND, 0)
                calendar.set(Calendar.MILLISECOND, 0)
                startMillis = calendar.timeInMillis
            }
            DateFilter.CUSTOM -> {
                startMillis = customStart ?: 0L
                endMillis = customEnd ?: Long.MAX_VALUE
            }
        }

        val filteredTransactions = allTransactions.filter { it.dateMillis in startMillis..endMillis }

        var totalInc = 0.0
        var totalExp = 0.0
        val categoryTotals = mutableMapOf<String, Double>()
        val merchantTotals = mutableMapOf<String, Double>()
        val trendMap = mutableMapOf<String, Double>() // Simple grouping by YYYY-MM-DD or similar, here let's group by MM-DD

        val dateFormat = java.text.SimpleDateFormat("MM-dd", java.util.Locale.getDefault())

        for (tx in filteredTransactions) {
            val amount = tx.amountPaise / 100.0
            if (tx.type == TransactionType.INCOME) {
                totalInc += amount
            } else {
                totalExp += amount
                categoryTotals["Uncategorized"] = (categoryTotals["Uncategorized"] ?: 0.0) + amount
                merchantTotals[tx.description] = (merchantTotals[tx.description] ?: 0.0) + amount
                
                val dateStr = dateFormat.format(java.util.Date(tx.dateMillis))
                trendMap[dateStr] = (trendMap[dateStr] ?: 0.0) + amount
            }
        }

        val topMerchants = merchantTotals.entries.sortedByDescending { it.value }.take(5).map { it.key to it.value }
        val spendingTrend = trendMap.entries.sortedBy { it.key }.map { it.key to it.value }

        return StatisticsState(
            filter = filter,
            customStartMillis = customStart,
            customEndMillis = customEnd,
            totalIncome = totalInc,
            totalExpense = totalExp,
            netCashFlow = totalInc - totalExp,
            categoryTotals = categoryTotals,
            topMerchants = topMerchants,
            spendingTrend = spendingTrend,
            transactions = filteredTransactions
        )
    }
}

class StatisticsViewModelFactory(
    private val repository: LokiRepository
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(StatisticsViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return StatisticsViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
