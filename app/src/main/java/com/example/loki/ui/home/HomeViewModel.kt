package com.example.loki.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.loki.data.LokiRepository
import com.example.loki.domain.model.FinanceOverview
import com.example.loki.domain.model.Transaction
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class HomeViewModel(
    private val repository: LokiRepository
) : ViewModel() {

    private val _overview = MutableStateFlow(FinanceOverview())
    val overview: StateFlow<FinanceOverview> = _overview.asStateFlow()

    private val _recentTransactions = MutableStateFlow<List<Transaction>>(emptyList())
    val recentTransactions: StateFlow<List<Transaction>> = _recentTransactions.asStateFlow()

    private val _currentMonthLabel = MutableStateFlow("")
    val currentMonthLabel: StateFlow<String> = _currentMonthLabel.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    init {
        loadData()
    }

    private fun loadData() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                // Get all transactions for the recent transactions list
                val allTxs = repository.getAllTransactions().first()
                _recentTransactions.value = allTxs.take(10)

                // Strictly determine current month from real calendar date
                val realNow = Calendar.getInstance()
                val currentMonthStart = (realNow.clone() as Calendar).apply {
                    set(Calendar.DAY_OF_MONTH, 1)
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }.timeInMillis

                val currentMonthEnd = (realNow.clone() as Calendar).apply {
                    set(Calendar.DAY_OF_MONTH, getActualMaximum(Calendar.DAY_OF_MONTH))
                    set(Calendar.HOUR_OF_DAY, 23)
                    set(Calendar.MINUTE, 59)
                    set(Calendar.SECOND, 59)
                    set(Calendar.MILLISECOND, 999)
                }.timeInMillis

                val currentMonthOverview = repository.getFinanceOverviewInRange(currentMonthStart, currentMonthEnd)
                _overview.value = currentMonthOverview
                _currentMonthLabel.value = SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(realNow.time)
            } catch (_: Exception) {
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun refresh() {
        loadData()
    }

    class Factory(
        private val repository: LokiRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HomeViewModel(repository) as T
        }
    }
}
