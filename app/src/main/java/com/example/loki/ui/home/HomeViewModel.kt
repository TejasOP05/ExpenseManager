package com.example.loki.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.loki.data.DefaultLokiRepository
import com.example.loki.data.LokiRepository
import com.example.loki.domain.model.FinanceOverview
import com.example.loki.domain.model.LokiBill
import com.example.loki.domain.model.LokiDocument
import com.example.loki.domain.model.LokiReminder
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface HomeUiState {
    data object Loading : HomeUiState
    data class Error(val message: String) : HomeUiState
    data class Success(
        val documents: List<LokiDocument>,
        val reminders: List<LokiReminder>,
        val bills: List<LokiBill>,
        val financeOverview: FinanceOverview,
        val isEmpty: Boolean = false
    ) : HomeUiState
}

class HomeViewModel(
    private val repository: LokiRepository = DefaultLokiRepository()
) : ViewModel() {

    private val _isSimulatedEmpty = MutableStateFlow(false)

    val uiState: StateFlow<HomeUiState> = combine(
        repository.getDocuments(),
        repository.getReminders(),
        repository.getBills(),
        repository.getFinanceOverview(),
        _isSimulatedEmpty
    ) { docs, rems, bills, fin, empty ->
        val state: HomeUiState = if (empty) {
            HomeUiState.Success(
                documents = emptyList(),
                reminders = emptyList(),
                bills = emptyList(),
                financeOverview = FinanceOverview(0.0, 0.0, 0, 0),
                isEmpty = true
            )
        } else {
            HomeUiState.Success(
                documents = docs,
                reminders = rems,
                bills = bills,
                financeOverview = fin,
                isEmpty = docs.isEmpty() && rems.isEmpty() && bills.isEmpty()
            )
        }
        state
    }.catch { error ->
        emit(HomeUiState.Error(error.message ?: "An unexpected error occurred."))
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HomeUiState.Loading
    )

    fun toggleEmptyState() {
        val next = !_isSimulatedEmpty.value
        _isSimulatedEmpty.value = next
        repository.toggleEmptyState(next)
    }

    class Factory(private val repository: LokiRepository) : androidx.lifecycle.ViewModelProvider.Factory {
        override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(HomeViewModel::class.java)) {
                @Suppress("UNCHECKED_CAST")
                return HomeViewModel(repository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
