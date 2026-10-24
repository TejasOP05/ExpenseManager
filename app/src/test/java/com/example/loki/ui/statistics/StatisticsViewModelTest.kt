package com.example.loki.ui.statistics

import com.example.loki.data.LokiRepository
import com.example.loki.domain.model.Transaction
import com.example.loki.domain.model.TransactionType
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import java.util.Calendar

@OptIn(ExperimentalCoroutinesApi::class)
class StatisticsViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var repository: LokiRepository
    private lateinit var viewModel: StatisticsViewModel

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        repository = mockk<LokiRepository>()

        val calendar = Calendar.getInstance()
        
        val thisMonth = calendar.timeInMillis
        calendar.add(Calendar.MONTH, -1)
        val lastMonth = calendar.timeInMillis

        val mockTransactions = listOf(
            Transaction(id = 1, dateMillis = thisMonth, description = "Salary", amountPaise = 5000000, type = TransactionType.INCOME, categoryId = 101, accountLabel = "Bank", source = "manual"),
            Transaction(id = 2, dateMillis = thisMonth, description = "Groceries", amountPaise = 500000, type = TransactionType.EXPENSE, categoryId = 1, accountLabel = "Bank", source = "manual"),
            Transaction(id = 3, dateMillis = lastMonth, description = "Rent", amountPaise = 2000000, type = TransactionType.EXPENSE, categoryId = 4, accountLabel = "Bank", source = "manual"),
            Transaction(id = 4, dateMillis = lastMonth, description = "Salary", amountPaise = 5000000, type = TransactionType.INCOME, categoryId = 101, accountLabel = "Bank", source = "manual")
        )

        every { repository.getAllTransactions() } returns flowOf(mockTransactions)
        
        viewModel = StatisticsViewModel(repository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `test THIS_MONTH filter calculates correct statistics`() = runTest(testDispatcher) {
        val collectJob = backgroundScope.launch(kotlinx.coroutines.test.UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect { }
        }
        
        viewModel.setFilter(DateFilter.THIS_MONTH)
        testScheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(50000.0, state.totalIncome, 0.01)
        assertEquals(5000.0, state.totalExpense, 0.01)
        assertEquals(45000.0, state.netCashFlow, 0.01)
        assertEquals(1, state.categoryTotals.size)
        assertEquals(5000.0, state.categoryTotals["Uncategorized"] ?: 0.0, 0.01)
        
        collectJob.cancel()
    }

    @Test
    fun `test LAST_MONTH filter calculates correct statistics`() = runTest(testDispatcher) {
        val collectJob = backgroundScope.launch(kotlinx.coroutines.test.UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect { }
        }

        viewModel.setFilter(DateFilter.LAST_MONTH)
        testScheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(50000.0, state.totalIncome, 0.01)
        assertEquals(20000.0, state.totalExpense, 0.01)
        assertEquals(30000.0, state.netCashFlow, 0.01)
        assertEquals(1, state.categoryTotals.size)
        assertEquals(20000.0, state.categoryTotals["Uncategorized"] ?: 0.0, 0.01)
        
        collectJob.cancel()
    }
}
