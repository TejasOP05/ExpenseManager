package com.example.loki.ui.home

import com.example.loki.data.DefaultLokiRepository
import com.example.loki.data.LokiRepository
import com.example.loki.domain.model.FinanceOverview
import com.example.loki.domain.model.LokiBill
import com.example.loki.domain.model.LokiChatMessage
import com.example.loki.domain.model.LokiDocument
import com.example.loki.domain.model.LokiReminder
import com.example.loki.domain.model.LokiTransaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeViewModelTest {

    @Test
    fun homeViewModel_initialState_loadsSuccessWithData() = runTest {
        val repository = DefaultLokiRepository()
        val viewModel = HomeViewModel(repository)

        // Give the stateIn flow a chance to collect initial data
        val state = viewModel.uiState.first { it is HomeUiState.Success } as HomeUiState.Success

        assertFalse("Initial state should not be empty", state.isEmpty)
        assertTrue("Should have documents", state.documents.isNotEmpty())
        assertTrue("Should have reminders", state.reminders.isNotEmpty())
        assertTrue("Should have upcoming bills", state.bills.isNotEmpty())
        assertTrue("Monthly spend should be > 0", state.financeOverview.monthlySpendTotal > 0.0)
    }

    @Test
    fun homeViewModel_toggleEmptyState_transitionsToEmpty() = runTest {
        val repository = DefaultLokiRepository()
        val viewModel = HomeViewModel(repository)

        // Wait for initial load
        viewModel.uiState.first { it is HomeUiState.Success }

        // Toggle to empty
        viewModel.toggleEmptyState()

        val emptyState = viewModel.uiState.first { it is HomeUiState.Success && it.isEmpty } as HomeUiState.Success
        assertTrue("State must report isEmpty = true", emptyState.isEmpty)
        assertTrue("Documents must be empty", emptyState.documents.isEmpty())
        assertTrue("Reminders must be empty", emptyState.reminders.isEmpty())
        assertTrue("Bills must be empty", emptyState.bills.isEmpty())
        assertEquals(0.0, emptyState.financeOverview.monthlySpendTotal, 0.001)
    }

    @Test
    fun repository_sendChatMessage_returnsGroundedResponse() = runTest {
        val repository = DefaultLokiRepository()
        val response = repository.sendChatMessage("What bills do I have?")

        assertTrue("Response should contain bill info", response.messageText.contains("bill", ignoreCase = true))
        assertEquals("search_bills", response.toolCall?.toolName)
    }

    @Test
    fun homeViewModel_handlesRepositoryError() = runTest {
        val failingRepo = object : LokiRepository {
            override fun getDocuments(): Flow<List<LokiDocument>> = flow { throw RuntimeException("Disk Read Error") }
            override fun getReminders(): Flow<List<LokiReminder>> = flow { emit(emptyList()) }
            override fun getBills(): Flow<List<LokiBill>> = flow { emit(emptyList()) }
            override fun getFinanceOverview(): Flow<FinanceOverview> = flow { emit(FinanceOverview(0.0, 0.0, 0, 0)) }
            override fun getRecentTransactions(): Flow<List<LokiTransaction>> = flow { emit(emptyList()) }
            override fun getChatMessages(): Flow<List<LokiChatMessage>> = flow { emit(emptyList()) }
            override suspend fun sendChatMessage(userText: String): LokiChatMessage = throw NotImplementedError()
            override fun toggleEmptyState(empty: Boolean) {}
            override suspend fun importDocument(uri: android.net.Uri) {}
            override suspend fun renameDocument(id: String, newTitle: String) {}
            override suspend fun deleteDocument(id: String) {}
            override suspend fun retryExtraction(id: String) {}
            override suspend fun addTransaction(transaction: com.example.loki.data.local.TransactionEntity) {}
            override suspend fun deleteTransaction(transaction: com.example.loki.data.local.TransactionEntity) {}
            override suspend fun importTransactions(transactions: List<com.example.loki.data.local.TransactionEntity>): Int = 0
            override fun getAllEvents(): Flow<List<com.example.loki.data.local.EventEntity>> = flow { emit(emptyList()) }
            override fun getUpcomingEvents(now: Long): Flow<List<com.example.loki.data.local.EventEntity>> = flow { emit(emptyList()) }
            override fun getEventsInRange(start: Long, end: Long): Flow<List<com.example.loki.data.local.EventEntity>> = flow { emit(emptyList()) }
            override suspend fun getEventById(id: Long): com.example.loki.data.local.EventEntity? = null
            override suspend fun insertEvent(event: com.example.loki.data.local.EventEntity): Long = 0L
            override suspend fun updateEvent(event: com.example.loki.data.local.EventEntity) {}
            override suspend fun deleteEvent(event: com.example.loki.data.local.EventEntity) {}
        }

        val viewModel = HomeViewModel(failingRepo)
        val state = viewModel.uiState.first { it is HomeUiState.Error } as HomeUiState.Error

        assertTrue(state.message.contains("Disk Read Error"))
    }
}


