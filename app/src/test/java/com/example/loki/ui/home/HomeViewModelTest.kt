package com.example.loki.ui.home

import com.example.loki.data.LokiRepository
import com.example.loki.domain.model.FinanceOverview
import com.example.loki.domain.model.Transaction
import com.example.loki.domain.model.TransactionType
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var repository: LokiRepository

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        repository = mockk(relaxed = true)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun homeViewModel_initialState_loadsOverviewAndRecentTransactions() = runTest(testDispatcher) {
        val mockOverview = FinanceOverview(
            totalIncome = 50000.0,
            totalExpense = 20000.0,
            netCashFlow = 30000.0,
            transactionCount = 5
        )
        val mockTransactions = listOf(
            Transaction(
                id = 1L,
                dateMillis = System.currentTimeMillis(),
                description = "Coffee",
                amountPaise = 25000L,
                type = TransactionType.EXPENSE,
                categoryId = 1L
            )
        )

        coEvery { repository.getFinanceOverviewInRange(any(), any()) } returns mockOverview
        every { repository.getAllTransactions() } returns flowOf(mockTransactions)

        val viewModel = HomeViewModel(repository)
        testScheduler.advanceUntilIdle()

        assertEquals(50000.0, viewModel.overview.value.totalIncome, 0.001)
        assertEquals(20000.0, viewModel.overview.value.totalExpense, 0.001)
        assertEquals(1, viewModel.recentTransactions.value.size)
        assertEquals("Coffee", viewModel.recentTransactions.value[0].description)
        assertFalse(viewModel.isLoading.value)
    }
}
